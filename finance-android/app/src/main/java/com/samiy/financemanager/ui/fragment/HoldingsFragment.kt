package com.samiy.financemanager.ui.fragment

import android.content.Context
import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.samiy.financemanager.R
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.Holding
import com.samiy.financemanager.data.model.MutualFundTransaction
import com.samiy.financemanager.data.model.PortfolioSummary
import com.samiy.financemanager.databinding.FragmentHoldingsBinding
import com.samiy.financemanager.databinding.ItemHoldingsFooterBinding
import com.samiy.financemanager.databinding.ItemHoldingsHeaderBinding
import com.samiy.financemanager.databinding.ItemSavingsTypeBinding
import com.samiy.financemanager.ui.adapter.HoldingsAdapter
import com.samiy.financemanager.ui.dialog.AddMutualFundTransactionBottomSheet
import com.samiy.financemanager.ui.dialog.SipTracerBottomSheet
import com.samiy.financemanager.ui.dialog.ViewMfTransactionsBottomSheet
import com.samiy.financemanager.ui.view.HoldingsGrowthChartView
import com.samiy.financemanager.util.DateTimeHelper
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.HapticHelper
import com.samiy.financemanager.util.KeyboardHelper
import com.samiy.financemanager.util.SwipeRefreshHelper
import com.samiy.financemanager.util.ThemeManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

class HoldingsFragment : Fragment() {

    private var _binding: FragmentHoldingsBinding? = null
    private val rootBinding get() = _binding!!
    private var _headerBinding: ItemHoldingsHeaderBinding? = null
    private val binding get() = _headerBinding!!
    private var _footerBinding: ItemHoldingsFooterBinding? = null

    private class SingleViewAdapter(private val view: View) :
        RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
            object : RecyclerView.ViewHolder(view) {}
        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
        override fun getItemCount(): Int = 1
    }

    private lateinit var adapter: HoldingsAdapter
    private var currentSortIndex = 0 // 0: Current Value, 1: Invested Amount, 2: Day Change, 3: Name, 4: NAV Date
    private var currentGrowthRangeMode = 3 // 0=3M, 1=6M, 2=1Y, 3=All
    private var selectedGrowthSavingsType = "All"
    private var lastRenderedVersion = -1L
    private var lastRenderedPrivacy: Boolean? = null
    private var growthChartJob: Job? = null
    private val growthCurveCache = HashMap<String, List<HoldingsGrowthChartView.GrowthDataPoint>>()
    private var growthCurveCacheVersion = -1L

    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHoldingsBinding.inflate(inflater, container, false)
        rootBinding.rvHoldings.layoutManager = LinearLayoutManager(inflater.context)
        _headerBinding = ItemHoldingsHeaderBinding.inflate(inflater, rootBinding.rvHoldings, false)
        _footerBinding = ItemHoldingsFooterBinding.inflate(inflater, rootBinding.rvHoldings, false)
        return rootBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val sortOptions = arrayOf("Current Value", "Invested Amount", "Day Change", "Name", "NAV Date")
        val sortAdapter = ArrayAdapter(requireContext(), R.layout.item_spinner_selected, sortOptions).apply {
            setDropDownViewResource(R.layout.item_spinner_dropdown)
        }
        binding.spHoldingsSort.adapter = sortAdapter
        binding.spHoldingsSort.setSelection(currentSortIndex)
        binding.spHoldingsSort.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, position: Int, id: Long) {
                KeyboardHelper.hideKeyboard(parent)
                if (currentSortIndex != position) {
                    currentSortIndex = position
                    applySortingAndSubmit()
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        adapter = HoldingsAdapter()
        rootBinding.rvHoldings.adapter = ConcatAdapter(
            SingleViewAdapter(_headerBinding!!.root),
            adapter,
            SingleViewAdapter(_footerBinding!!.root)
        )

        binding.btnSipTracer.setOnClickListener { v ->
            HapticHelper.tick(v)
            SipTracerBottomSheet().show(parentFragmentManager, "SipTracerDialog")
        }

        binding.btnAddMfTx.setOnClickListener { v ->
            HapticHelper.tick(v)
            AddMutualFundTransactionBottomSheet().apply {
                setListener(::populateUI)
            }.show(parentFragmentManager, "AddMfTxDialog")
        }

        binding.btnViewMfTransactions.setOnClickListener { v ->
            HapticHelper.tick(v)
            ViewMfTransactionsBottomSheet.newInstance(null, null).apply {
                setOnTransactionsChangedListener(::populateUI)
            }.show(parentFragmentManager, "ViewMfTxDialog")
        }

        adapter.setOnHoldingActionListener(object : HoldingsAdapter.OnHoldingActionListener {
            override fun onViewTransactions(h: Holding?) {
                if (h == null) return
                val subCat = h.savingsType?.trim()?.takeIf { it.isNotEmpty() } ?: h.subCategory
                ViewMfTransactionsBottomSheet.newInstance(h.schemeName, null, subCat, h.schemeId, h.schemeCode)
                    .apply { setOnTransactionsChangedListener(::populateUI) }
                    .show(parentFragmentManager, "ViewMfTxDialog")
            }

            override fun onAddTransaction(h: Holding?) {
                if (h == null) return
                AddMutualFundTransactionBottomSheet.newInstanceForHolding(h).apply {
                    setListener(::populateUI)
                }.show(parentFragmentManager, "AddMfTxDialog")
            }
        })

        binding.btnRefreshHoldings.setOnClickListener { v ->
            HapticHelper.tick(v)
            refreshData()
        }
        rootBinding.swipeRefreshHoldings.setOnRefreshListener { refreshData() }

        setupGrowthChartControls()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                FinanceRepository.getInstance(requireContext()).databaseFlow.collect {
                    if (isAdded && _binding != null) {
                        populateUI()
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        SwipeRefreshHelper.stop(_binding?.swipeRefreshHoldings)
        populateUI()
    }

    override fun onStop() {
        super.onStop()
        SwipeRefreshHelper.stop(_binding?.swipeRefreshHoldings)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        growthChartJob?.cancel()
        growthChartJob = null
        lastRenderedVersion = -1L
        lastRenderedPrivacy = null
        _binding?.rvHoldings?.adapter = null
        _headerBinding = null
        _footerBinding = null
        _binding = null
    }

    fun scrollToTop() {
        _binding?.rvHoldings?.smoothScrollToPosition(0)
    }

    fun populateUI() {
        val b = _headerBinding ?: return
        val ctx = context ?: return
        val repo = FinanceRepository.getInstance(ctx)
        val db = repo.database ?: return
        val isPrivacy = ThemeManager.isPrivacyMode(ctx)
        val version = repo.databaseVersion
        if (lastRenderedVersion == version && lastRenderedPrivacy == isPrivacy) {
            return
        }
        lastRenderedVersion = version
        lastRenderedPrivacy = isPrivacy
        adapter.setPrivacyMasked(isPrivacy)
        val ps = db.portfolioSummary ?: PortfolioSummary()

        b.tvTotalInvested.text = formatCurrency(ps.totalInvested)
        b.tvMarketValue.text = formatCurrency(ps.currentValuation)

        val latestNavDate = ps.latestNavDate?.takeIf { it.isNotEmpty() } ?: getLatestNavDate(db.holdings)
        if (latestNavDate.isNotEmpty()) {
            b.tvMarketValueNavDate.text = "Latest NAV: $latestNavDate"
            b.tvMarketValueNavDate.visibility = View.VISIBLE
        } else {
            b.tvMarketValueNavDate.visibility = View.GONE
        }

        val inLoss = ps.totalReturns < 0 || (ps.totalInvested > 0 && ps.currentValuation < ps.totalInvested)
        b.tvMarketValue.setTextColor(
            ContextCompat.getColor(ctx, if (inLoss) R.color.red_rose else R.color.green_mint)
        )

        when {
            ps.oneDayGain < 0 -> {
                b.tvOneDayChange.text = "-${formatCurrency(abs(ps.oneDayGain))}"
                b.tvOneDayChange.setTextColor(ContextCompat.getColor(ctx, R.color.red_rose))
                b.tvOneDayChangePercent.text = "${String.format(Locale.US, "%.2f", ps.oneDayGainPercent)}% today"
                b.tvOneDayChangePercent.setTextColor(ContextCompat.getColor(ctx, R.color.red_rose))
            }
            ps.oneDayGain > 0 -> {
                b.tvOneDayChange.text = "+${formatCurrency(ps.oneDayGain)}"
                b.tvOneDayChange.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
                b.tvOneDayChangePercent.text = "+${String.format(Locale.US, "%.2f", ps.oneDayGainPercent)}% today"
                b.tvOneDayChangePercent.setTextColor(ContextCompat.getColor(ctx, R.color.green_emerald))
            }
            else -> {
                b.tvOneDayChange.text = formatCurrency(0.0)
                b.tvOneDayChange.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                b.tvOneDayChangePercent.text = "0.00% today"
                b.tvOneDayChangePercent.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
            }
        }

        when {
            ps.totalReturns < 0 || ps.totalReturnsRoi < 0 -> {
                b.tvTotalReturns.text = "-${formatCurrency(abs(ps.totalReturns))}"
                b.tvTotalReturns.setTextColor(ContextCompat.getColor(ctx, R.color.red_rose))
                b.tvTotalReturnsRoi.text = "${String.format(Locale.US, "%.2f", ps.totalReturnsRoi)}% ROI"
                b.tvTotalReturnsRoi.setTextColor(ContextCompat.getColor(ctx, R.color.red_rose))
            }
            ps.totalReturns > 0 || ps.totalReturnsRoi > 0 -> {
                b.tvTotalReturns.text = "+${formatCurrency(ps.totalReturns)}"
                b.tvTotalReturns.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
                b.tvTotalReturnsRoi.text = "+${String.format(Locale.US, "%.2f", ps.totalReturnsRoi)}% ROI"
                b.tvTotalReturnsRoi.setTextColor(ContextCompat.getColor(ctx, R.color.green_emerald))
            }
            else -> {
                b.tvTotalReturns.text = formatCurrency(0.0)
                b.tvTotalReturns.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                b.tvTotalReturnsRoi.text = "0.00% ROI"
                b.tvTotalReturnsRoi.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
            }
        }

        if (ps.afterTaxApprox < 0) {
            b.tvPostTaxEstimate.text = "-${formatCurrency(abs(ps.afterTaxApprox))}"
            b.tvPostTaxEstimate.setTextColor(ContextCompat.getColor(ctx, R.color.red_rose))
        } else {
            b.tvPostTaxEstimate.text = "+${formatCurrency(ps.afterTaxApprox)}"
            b.tvPostTaxEstimate.setTextColor(ContextCompat.getColor(ctx, R.color.blue_sky))
        }
        b.tvActiveSchemes.text = "${ps.totalAssetsCount} Assets"

        b.layoutSavingsTypeBreakdown.removeAllViews()
        ps.savingsTypeBreakdown?.let { list ->
            val inflater = LayoutInflater.from(ctx)
            for (sts in list) {
                val itemBinding = ItemSavingsTypeBinding.inflate(inflater, b.layoutSavingsTypeBreakdown, false)
                itemBinding.tvSavingsTypeName.text = sts.name
                itemBinding.tvSavingsTypeHoldingsCount.text = "${sts.holdingsCount} holdings"
                when {
                    sts.oneDayChange < 0 -> {
                        itemBinding.tvSavingsType1DChange.text = "-${formatCurrency(abs(sts.oneDayChange))}"
                        itemBinding.tvSavingsType1DChange.setTextColor(ContextCompat.getColor(ctx, R.color.red_rose))
                    }
                    sts.oneDayChange > 0 -> {
                        itemBinding.tvSavingsType1DChange.text = "+${formatCurrency(sts.oneDayChange)}"
                        itemBinding.tvSavingsType1DChange.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
                    }
                    else -> {
                        itemBinding.tvSavingsType1DChange.text = formatCurrency(0.0)
                        itemBinding.tvSavingsType1DChange.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                    }
                }
                itemBinding.tvSavingsTypeValuation.text = formatCurrency(sts.currentValuation)
                b.layoutSavingsTypeBreakdown.addView(itemBinding.root)
            }
        }

        if (db.holdings != null) {
            b.tvHoldingsHeader.text = if (latestNavDate.isNotEmpty()) {
                "Holdings Portfolio (${db.holdings.size}) • $latestNavDate"
            } else {
                "Holdings Portfolio (${db.holdings.size})"
            }
            applySortingAndSubmit()
            adapter.setMutualFundTransactions(db.mutualFundTransactions)
        }

        populateGrowthSavingsTypeChips(db)
        populateGrowthChart()
        b.holdingsGrowthChartView.invalidate()
    }

    private fun applySortingAndSubmit() {
        val ctx = context ?: return
        if (!isAdded) return
        val db = FinanceRepository.getInstance(ctx).database ?: return
        val holdings = db.holdings ?: return

        val sortedList = ArrayList(holdings)
        sortedList.sortWith { h1, h2 ->
            var cmp = when (currentSortIndex) {
                0 -> h2.currentValue.compareTo(h1.currentValue)
                1 -> h2.investedValue.compareTo(h1.investedValue)
                2 -> h2.oneDayChange.compareTo(h1.oneDayChange)
                3 -> (h1.schemeName?.trim() ?: "").compareTo(h2.schemeName?.trim() ?: "", ignoreCase = true)
                4 -> h2.navEpochDay.compareTo(h1.navEpochDay)
                else -> 0
            }
            if (cmp == 0 && currentSortIndex != 3) {
                cmp = (h1.schemeName?.trim() ?: "").compareTo(h2.schemeName?.trim() ?: "", ignoreCase = true)
            }
            cmp
        }
        adapter.setItems(sortedList)
        _footerBinding?.layoutHoldingsEmptyState?.visibility =
            if (sortedList.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun refreshData() {
        FinanceRepository.getInstance(requireContext()).syncWithGoogleSheets(
            true,
            object : FinanceRepository.DataCallback {
                override fun onLoaded(db: FinanceDatabase?) {
                    SwipeRefreshHelper.stop(_binding?.swipeRefreshHoldings)
                    if (isAdded) {
                        populateUI()
                        FinMngrToast.showSuccess(context, "Synced with Google Sheet")
                    }
                }

                override fun onError(error: String?) {
                    SwipeRefreshHelper.stop(_binding?.swipeRefreshHoldings)
                    if (isAdded) {
                        FinMngrToast.showError(context, "Sync failed: $error")
                    }
                }
            }
        )
    }

    private fun formatCurrency(amount: Double): String =
        ThemeManager.formatInr(context, amount, currencyFormat)

    private fun setupGrowthChartControls() {
        updateGrowthRangeButtons()
        binding.btnGrowthRange3M.setOnClickListener {
            currentGrowthRangeMode = 0
            updateGrowthRangeButtons()
            populateGrowthChart()
        }
        binding.btnGrowthRange6M.setOnClickListener {
            currentGrowthRangeMode = 1
            updateGrowthRangeButtons()
            populateGrowthChart()
        }
        binding.btnGrowthRange1Y.setOnClickListener {
            currentGrowthRangeMode = 2
            updateGrowthRangeButtons()
            populateGrowthChart()
        }
        binding.btnGrowthRangeAll.setOnClickListener {
            currentGrowthRangeMode = 3
            updateGrowthRangeButtons()
            populateGrowthChart()
        }

        binding.holdingsGrowthChartView.setOnGrowthPointSelectedListener { point ->
            val b = _headerBinding ?: return@setOnGrowthPointSelectedListener
            val ctx = context ?: return@setOnGrowthPointSelectedListener
            if (point == null || !isAdded) return@setOnGrowthPointSelectedListener
            b.tvGrowthScrubDate.text = point.fullDate?.takeIf { it.isNotEmpty() } ?: point.dateLabel
            b.tvGrowthScrubInvested.text = "Inv: ${formatCurrency(point.invested)}"
            b.tvGrowthScrubValuation.text = "Val: ${formatCurrency(point.valuation)}"

            val ret = point.returns
            val sign = if (ret >= 0) "+" else "-"
            b.tvGrowthReturnsBadge.text =
                "$sign${formatCurrency(abs(ret))} (${String.format(Locale.US, "%.2f", point.returnsPct)}%)"
            b.tvGrowthReturnsBadge.setTextColor(
                ContextCompat.getColor(ctx, if (ret >= 0) R.color.green_mint else R.color.red_rose)
            )
        }
    }

    private fun updateGrowthRangeButtons() {
        val b = _headerBinding ?: return
        val ctx = context ?: return
        if (!isAdded) return
        val activeColor = ContextCompat.getColor(ctx, R.color.text_on_primary)
        val inactiveColor = ContextCompat.getColor(ctx, R.color.text_secondary)

        val buttons = listOf(
            b.btnGrowthRange3M to 0,
            b.btnGrowthRange6M to 1,
            b.btnGrowthRange1Y to 2,
            b.btnGrowthRangeAll to 3
        )
        for ((btn, idx) in buttons) {
            btn.setBackgroundResource(if (currentGrowthRangeMode == idx) R.drawable.bg_pill_emerald else 0)
            btn.setTextColor(if (currentGrowthRangeMode == idx) activeColor else inactiveColor)
        }
    }

    private fun populateGrowthSavingsTypeChips(db: FinanceDatabase) {
        val b = _headerBinding ?: return
        val ctx = context ?: return
        if (!isAdded) return
        b.layoutGrowthSavingsTypeChips.removeAllViews()

        val categories = LinkedHashSet<String>()
        categories.add("All")
        db.portfolioSummary?.savingsTypeBreakdown?.forEach { sts ->
            sts.name?.trim()?.takeIf { it.isNotEmpty() }?.let { categories.add(it) }
        }
        db.holdings?.forEach { h ->
            val st = h.savingsType?.trim()?.takeIf { it.isNotEmpty() } ?: h.subCategory
            st?.trim()?.takeIf { it.isNotEmpty() }?.let { categories.add(it) }
        }
        db.mutualFundTransactions?.forEach { tx ->
            tx.subCategory?.trim()?.takeIf { it.isNotEmpty() }?.let { categories.add(it) }
        }

        val density = resources.displayMetrics.density
        val dp8 = (8 * density).toInt()
        val dp12 = (12 * density).toInt()
        val dp4 = (4 * density).toInt()

        for (cat in categories) {
            val isSelected = cat.equals(selectedGrowthSavingsType, ignoreCase = true)
            val chip = TextView(ctx).apply {
                text = cat
                textSize = 11f
                setPadding(dp12, dp4, dp12, dp4)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, dp8, 0) }
                setBackgroundResource(if (isSelected) R.drawable.bg_pill_emerald else R.drawable.bg_pill_dark)
                setTextColor(ContextCompat.getColor(ctx, if (isSelected) R.color.text_on_primary else R.color.text_secondary))
                if (isSelected) setTypeface(null, Typeface.BOLD)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    selectedGrowthSavingsType = cat
                    populateGrowthSavingsTypeChips(db)
                    populateGrowthChart()
                }
            }
            b.layoutGrowthSavingsTypeChips.addView(chip)
        }
    }

    private fun populateGrowthChart() {
        val b = _headerBinding ?: return
        val ctx = context ?: return
        if (!isAdded) return
        val repo = FinanceRepository.getInstance(ctx)
        val db = repo.database ?: return
        val mfTxs = db.mutualFundTransactions ?: return
        if (mfTxs.isEmpty()) return

        val dbVersion = repo.databaseVersion
        if (growthCurveCacheVersion != dbVersion) {
            growthCurveCache.clear()
            growthCurveCacheVersion = dbVersion
        }

        val savingsType = selectedGrowthSavingsType
        val rangeMode = currentGrowthRangeMode
        val cacheKey = "${savingsType.lowercase(Locale.ROOT)}|$rangeMode"
        growthCurveCache[cacheKey]?.let { cached ->
            b.holdingsGrowthChartView.setData(cached)
            return
        }

        val txSnapshot = ArrayList(mfTxs)
        val holdingsSnapshot = db.holdings?.let { ArrayList(it) } ?: emptyList()
        val summarySnapshot = db.portfolioSummary

        growthChartJob?.cancel()
        growthChartJob = viewLifecycleOwner.lifecycleScope.launch {
            val points = withContext(Dispatchers.Default) {
                computeGrowthPoints(txSnapshot, holdingsSnapshot, summarySnapshot, savingsType, rangeMode)
            }
            if (!isAdded || _headerBinding == null) return@launch
            growthCurveCache[cacheKey] = points
            if (selectedGrowthSavingsType == savingsType && currentGrowthRangeMode == rangeMode) {
                _headerBinding?.holdingsGrowthChartView?.setData(points)
            }
        }
    }

    private fun computeGrowthPoints(
        mfTxs: List<MutualFundTransaction>,
        holdings: List<Holding>,
        portfolioSummary: PortfolioSummary?,
        savingsType: String,
        rangeMode: Int
    ): List<HoldingsGrowthChartView.GrowthDataPoint> {
        val isAll = "All".equals(savingsType, ignoreCase = true)
        val filteredTx = mfTxs.filter { tx ->
            isAll || (tx.subCategory != null && tx.subCategory.equals(savingsType, ignoreCase = true))
        }.sortedWith { t1, t2 ->
            parseTxTimestamp(t1.date).compareTo(parseTxTimestamp(t2.date))
        }

        val dateGroupMap = LinkedHashMap<String, MutableList<MutualFundTransaction>>()
        for (tx in filteredTx) {
            val cleanDate = DateTimeHelper.formatDisplayDate(tx.date)
            if (cleanDate.isEmpty()) continue
            dateGroupMap.getOrPut(cleanDate) { mutableListOf() }.add(tx)
        }

        val allPoints = ArrayList<HoldingsGrowthChartView.GrowthDataPoint>(dateGroupMap.size + 1)
        val unitsByScheme = HashMap<String, Double>()
        val investedByScheme = HashMap<String, Double>()
        val navByScheme = HashMap<String, Double>()

        for ((dateStr, dayTxs) in dateGroupMap) {
            for (tx in dayTxs) {
                val scheme = tx.schemeName?.trim()?.takeIf { it.isNotEmpty() } ?: "Unknown"
                unitsByScheme[scheme] = (unitsByScheme[scheme] ?: 0.0) + tx.units

                val inv = if (tx.actualInvested > 0) tx.actualInvested else if (tx.amount > 0) tx.amount else 0.0
                if (tx.isRedeem) {
                    val curInv = investedByScheme[scheme] ?: 0.0
                    investedByScheme[scheme] = maxOf(0.0, curInv - abs(tx.amount))
                } else {
                    investedByScheme[scheme] = (investedByScheme[scheme] ?: 0.0) + inv
                }

                if (tx.nav > 0) {
                    navByScheme[scheme] = tx.nav
                } else if (tx.currentNav > 0) {
                    navByScheme[scheme] = tx.currentNav
                }
            }

            var totalInv = 0.0
            var totalVal = 0.0
            for ((scheme, u) in unitsByScheme) {
                if (u > 0.0001) {
                    totalInv += investedByScheme[scheme] ?: 0.0
                    totalVal += u * (navByScheme[scheme] ?: 1.0)
                }
            }

            val parsedDate = parseLocalDate(dateStr)
            val ts = parsedDate?.atStartOfDay(IST_ZONE)?.toInstant()?.toEpochMilli() ?: 0L
            val label = parsedDate?.format(AXIS_LABEL_FMT) ?: dateStr

            allPoints.add(
                HoldingsGrowthChartView.GrowthDataPoint(
                    ts, label, dateStr, totalInv.roundToLong().toDouble(), totalVal.roundToLong().toDouble()
                )
            )
        }

        var currentVal = 0.0
        var currentInv = 0.0
        if (!isAll) {
            portfolioSummary?.savingsTypeBreakdown?.firstOrNull {
                it.name != null && it.name.equals(savingsType, ignoreCase = true)
            }?.let {
                currentVal = it.currentValuation
                currentInv = it.investedValue
            }
            if (currentVal == 0.0) {
                for (h in holdings) {
                    val st = h.savingsType?.trim()?.takeIf { it.isNotEmpty() } ?: h.subCategory
                    if (st != null && st.equals(savingsType, ignoreCase = true)) {
                        currentVal += h.currentValue
                        currentInv += h.investedValue
                    }
                }
            }
        } else if (portfolioSummary != null) {
            currentVal = portfolioSummary.currentValuation
            currentInv = portfolioSummary.totalInvested
        }

        val todayIst = LocalDate.now(IST_ZONE)
        val nowTs = System.currentTimeMillis()
        val todayStr = todayIst.format(DISPLAY_DATE_FMT)
        val todayLabel = todayIst.format(AXIS_LABEL_FMT)

        if (currentVal > 0 || currentInv > 0) {
            if (allPoints.isNotEmpty() && todayStr == allPoints.last().fullDate) {
                allPoints.removeAt(allPoints.lastIndex)
            }
            allPoints.add(
                HoldingsGrowthChartView.GrowthDataPoint(
                    nowTs,
                    todayLabel,
                    "$todayStr (Live)",
                    currentInv.roundToLong().toDouble(),
                    currentVal.roundToLong().toDouble()
                )
            )
        }

        if (allPoints.isEmpty()) return emptyList()

        val maxTs = allPoints.last().timestamp
        val cutoffTs = when (rangeMode) {
            0 -> maxTs - 90L * 24L * 3600L * 1000L
            1 -> maxTs - 180L * 24L * 3600L * 1000L
            2 -> maxTs - 365L * 24L * 3600L * 1000L
            else -> 0L
        }

        return if (cutoffTs > 0L) {
            val sub = allPoints.filter { it.timestamp >= cutoffTs }.toMutableList()
            if (sub.size < 2 && allPoints.size >= 2) {
                listOf(allPoints[allPoints.size - 2], allPoints.last())
            } else {
                sub
            }
        } else {
            allPoints
        }
    }

    private fun parseLocalDate(dateStr: String?): LocalDate? {
        if (dateStr.isNullOrBlank()) return null
        val clean = DateTimeHelper.formatDisplayDate(dateStr)
        if (!clean.contains("/")) return null
        return runCatching { LocalDate.parse(clean, DISPLAY_DATE_FMT) }.getOrNull()
    }

    private fun parseTxTimestamp(dateStr: String?): Long =
        parseLocalDate(dateStr)?.atStartOfDay(IST_ZONE)?.toInstant()?.toEpochMilli() ?: 0L

    companion object {
        private val IST_ZONE = ZoneId.of("Asia/Kolkata")
        private val DISPLAY_DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US)
        private val AXIS_LABEL_FMT = DateTimeFormatter.ofPattern("MMM ''yy", Locale.US)
        @JvmStatic
        fun getLatestNavDate(holdings: List<Holding>?): String {
            if (holdings.isNullOrEmpty()) return ""
            var latestDate = ""
            var maxEpoch = 0L
            for (h in holdings) {
                val epoch = h.navEpochDay
                if (epoch > maxEpoch) {
                    maxEpoch = epoch
                    latestDate = h.formattedNavDate
                }
            }
            return latestDate
        }
    }
}
