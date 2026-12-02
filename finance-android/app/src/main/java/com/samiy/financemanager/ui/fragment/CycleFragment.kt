package com.samiy.financemanager.ui.fragment

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.samiy.financemanager.R
import com.samiy.financemanager.data.CalculationEngine
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.model.CurrentCycle
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.databinding.FragmentCycleBinding
import com.samiy.financemanager.ui.view.CycleChartView
import com.samiy.financemanager.ui.view.CycleDailyExpenseChartView
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.HapticHelper
import com.samiy.financemanager.util.SwipeRefreshHelper
import com.samiy.financemanager.util.ThemeManager
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

class CycleFragment : Fragment() {

    private var _binding: FragmentCycleBinding? = null
    private val binding get() = _binding!!
    private var lastRenderedVersion = -1L
    private var lastRenderedPrivacy: Boolean? = null

    private var currentTrackerFilter = 0 // 0=All, 1=Savings, 2=Expenses
    private var currentRangeMode = 0 // 0=6M, 1=1Y, 2=All
    private var isBudgetVisible = true
    private var isExpenseVisible = true
    private var isInvestmentVisible = true

    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCycleBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupChartControls()
        setupDailyExpenseControls()
        setupTrackerFilterControls()

        binding.swipeRefreshCycle.setOnRefreshListener { refreshData() }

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
        SwipeRefreshHelper.stop(_binding?.swipeRefreshCycle)
        populateUI()
    }

    override fun onStop() {
        super.onStop()
        SwipeRefreshHelper.stop(_binding?.swipeRefreshCycle)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        lastRenderedVersion = -1L
        lastRenderedPrivacy = null
        _binding = null
    }

    private fun setupChartControls() {
        binding.btnRange6M.setOnClickListener {
            currentRangeMode = 0
            updateRangeButtons()
            populateChart()
        }
        binding.btnRange1Y.setOnClickListener {
            currentRangeMode = 1
            updateRangeButtons()
            populateChart()
        }
        binding.btnRangeAll.setOnClickListener {
            currentRangeMode = 2
            updateRangeButtons()
            populateChart()
        }

        binding.chipFilterBudget.setOnClickListener {
            isBudgetVisible = !isBudgetVisible
            binding.chipFilterBudget.alpha = if (isBudgetVisible) 1.0f else 0.35f
            binding.cycleChartView.setSeriesVisibility(isBudgetVisible, isExpenseVisible, isInvestmentVisible)
        }
        binding.chipFilterExpense.setOnClickListener {
            isExpenseVisible = !isExpenseVisible
            binding.chipFilterExpense.alpha = if (isExpenseVisible) 1.0f else 0.35f
            binding.cycleChartView.setSeriesVisibility(isBudgetVisible, isExpenseVisible, isInvestmentVisible)
        }
        binding.chipFilterInvestment.setOnClickListener {
            isInvestmentVisible = !isInvestmentVisible
            binding.chipFilterInvestment.alpha = if (isInvestmentVisible) 1.0f else 0.35f
            binding.cycleChartView.setSeriesVisibility(isBudgetVisible, isExpenseVisible, isInvestmentVisible)
        }

        binding.cycleChartView.setOnCycleSelectedListener(::updateSelectedCycleCard)
    }

    private fun setupDailyExpenseControls() {
        binding.cycleDailyExpenseChartView.setOnDaySelectedListener { point ->
            val b = _binding ?: return@setOnDaySelectedListener
            if (point == null || !isAdded) return@setOnDaySelectedListener
            b.tvScrubDateDay.text = "Day ${point.dayNumber} (${point.displayDate})"
            b.tvScrubDaySpend.text = "Spent: ${formatCurrency(point.dailyExpense)}"
            b.tvScrubCumulativeSpend.text = "Cum: ${formatCurrency(point.cumulativeExpense)}"
        }
    }

    private fun updateRangeButtons() {
        val b = _binding ?: return
        val ctx = context ?: return
        val activeColor = ContextCompat.getColor(ctx, R.color.text_on_primary)
        val inactiveColor = ContextCompat.getColor(ctx, R.color.text_secondary)

        b.btnRange6M.setBackgroundResource(if (currentRangeMode == 0) R.drawable.bg_pill_emerald else 0)
        b.btnRange6M.setTextColor(if (currentRangeMode == 0) activeColor else inactiveColor)

        b.btnRange1Y.setBackgroundResource(if (currentRangeMode == 1) R.drawable.bg_pill_emerald else 0)
        b.btnRange1Y.setTextColor(if (currentRangeMode == 1) activeColor else inactiveColor)

        b.btnRangeAll.setBackgroundResource(if (currentRangeMode == 2) R.drawable.bg_pill_emerald else 0)
        b.btnRangeAll.setTextColor(if (currentRangeMode == 2) activeColor else inactiveColor)
    }

    private fun updateSelectedCycleCard(item: CycleChartView.CycleBarItem?) {
        val b = _binding ?: return
        val ctx = context ?: return
        if (item == null) return

        b.tvChartSelectedTitle.text = item.fullCycle
        b.tvChartSelectedStatus.text = if (item.isActiveCycle) "Active Cycle ★" else "Completed Cycle"
        b.tvChartSelectedStatus.setTextColor(
            ContextCompat.getColor(ctx, if (item.isActiveCycle) R.color.green_mint else R.color.text_secondary)
        )

        b.tvChartDetailBudget.text = formatCurrency(item.budget)
        b.tvChartDetailExpense.text = formatCurrency(item.expense)
        b.tvChartDetailInvestment.text = formatCurrency(item.investment)

        val surplus = item.budget - item.expense
        if (surplus >= 0) {
            b.tvChartDetailSurplus.text = "+${formatCurrency(surplus)}"
            b.tvChartDetailSurplus.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
        } else {
            b.tvChartDetailSurplus.text = "-${formatCurrency(abs(surplus))}"
            b.tvChartDetailSurplus.setTextColor(ContextCompat.getColor(ctx, R.color.red_rose))
        }
    }

    fun scrollToTop() {
        _binding?.scrollCycle?.smoothScrollTo(0, 0)
    }

    fun populateUI() {
        val b = _binding ?: return
        val ctx = context ?: return
        val repo = FinanceRepository.getInstance(ctx)
        val db = repo.database ?: return
        val c = db.currentCycle ?: return

        val isPrivacy = ThemeManager.isPrivacyMode(ctx)
        val version = repo.databaseVersion
        if (lastRenderedVersion == version && lastRenderedPrivacy == isPrivacy) {
            return
        }
        lastRenderedVersion = version
        lastRenderedPrivacy = isPrivacy

        b.tvCycleDetailTitle.text = c.cycleName
        b.tvCycleDetailPeriod.text = "${c.cycleStart} – ${c.cycleEnd} • ${c.daysLeft} days left"

        b.tvAllocatedBudget.text = formatCurrency(c.budget)
        b.tvTotalCycleSpent.text = formatCurrency(c.totalSpend)
        b.tvCycleRemainderVal.text = formatCurrency(c.remainder)
        b.tvDailyLimitValueCycle.text = "${formatCurrency(c.canSpendPerDay)} / day"

        populateDailyExpenseChart(db)
        populateChart()
        populateExpenseTracker()
        b.cycleChartView.invalidate()
        b.cycleDailyExpenseChartView.invalidate()

        b.layoutCycleSubCats.removeAllViews()
        c.subCategories?.forEach { sc ->
            val item = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_card)
                setPadding(32, 24, 32, 24)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 16) }
            }
            val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            val name = TextView(ctx).apply {
                text = sc.name
                setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                textSize = 13f
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f)
            }
            val amt = TextView(ctx).apply {
                text = "${formatCurrency(sc.amount)} (${String.format(Locale.US, "%.1f", sc.percentage)}%)"
                setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                textSize = 13f
            }
            row.addView(name)
            row.addView(amt)
            item.addView(row)
            b.layoutCycleSubCats.addView(item)
        }

        b.layoutCycleReceivables.removeAllViews()
        c.receivables?.forEach { r ->
            val item = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_card)
                setPadding(32, 24, 32, 24)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 16) }
            }
            val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            val src = TextView(ctx).apply {
                text = r.source
                setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                textSize = 13f
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f)
            }
            val amt = TextView(ctx).apply {
                text = formatCurrency(r.amount)
                setTextColor(ContextCompat.getColor(ctx, R.color.blue_sky))
                textSize = 13f
            }
            row.addView(src)
            row.addView(amt)
            item.addView(row)

            if (!r.note.isNullOrEmpty()) {
                val note = TextView(ctx).apply {
                    text = r.note
                    setTextColor(ContextCompat.getColor(ctx, R.color.text_muted))
                    textSize = 11f
                    setPadding(0, 8, 0, 0)
                }
                item.addView(note)
            }
            b.layoutCycleReceivables.addView(item)
        }
    }

    private fun setupTrackerFilterControls() {
        updateTrackerFilterButtons()
        binding.btnTrackerFilterAll.setOnClickListener {
            currentTrackerFilter = 0
            updateTrackerFilterButtons()
            populateExpenseTracker()
        }
        binding.btnTrackerFilterSavings.setOnClickListener {
            currentTrackerFilter = 1
            updateTrackerFilterButtons()
            populateExpenseTracker()
        }
        binding.btnTrackerFilterExpenses.setOnClickListener {
            currentTrackerFilter = 2
            updateTrackerFilterButtons()
            populateExpenseTracker()
        }
    }

    private fun updateTrackerFilterButtons() {
        val b = _binding ?: return
        val ctx = context ?: return
        val activeColor = ContextCompat.getColor(ctx, R.color.text_on_primary)
        val inactiveColor = ContextCompat.getColor(ctx, R.color.text_secondary)

        b.btnTrackerFilterAll.setBackgroundResource(if (currentTrackerFilter == 0) R.drawable.bg_pill_emerald else 0)
        b.btnTrackerFilterAll.setTextColor(if (currentTrackerFilter == 0) activeColor else inactiveColor)

        b.btnTrackerFilterSavings.setBackgroundResource(if (currentTrackerFilter == 1) R.drawable.bg_pill_emerald else 0)
        b.btnTrackerFilterSavings.setTextColor(if (currentTrackerFilter == 1) activeColor else inactiveColor)

        b.btnTrackerFilterExpenses.setBackgroundResource(if (currentTrackerFilter == 2) R.drawable.bg_pill_emerald else 0)
        b.btnTrackerFilterExpenses.setTextColor(if (currentTrackerFilter == 2) activeColor else inactiveColor)
    }

    private fun populateExpenseTracker() {
        val b = _binding ?: return
        val ctx = context ?: return
        if (!isAdded) return
        val db = FinanceRepository.getInstance(ctx).database ?: return
        if (db.expenseTracker.isNullOrEmpty()) {
            CalculationEngine.recalculate(db)
        }
        val allItems = db.expenseTracker ?: return
        if (allItems.isEmpty()) return

        var goodCount = 0
        var alertCount = 0
        var savingsCount = 0
        var expensesCount = 0
        for (item in allItems) {
            if (item.isSaving) savingsCount++ else expensesCount++
            if (item.isGood) goodCount++ else alertCount++
        }

        b.btnTrackerFilterAll.text = "All (${allItems.size})"
        b.btnTrackerFilterSavings.text = "Savings ($savingsCount)"
        b.btnTrackerFilterExpenses.text = "Expenses ($expensesCount)"
        b.tvTrackerGoodCount.text = "$goodCount Good"
        b.tvTrackerAlertCount.text = "$alertCount Alert"

        b.layoutExpenseTrackerItems.removeAllViews()
        for (item in allItems) {
            if (currentTrackerFilter == 1 && !item.isSaving) continue
            if (currentTrackerFilter == 2 && item.isSaving) continue

            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_card)
                setPadding(32, 28, 32, 28)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 16) }
            }

            val headerRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val titleContainer = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f)
            }
            val tvName = TextView(ctx).apply {
                text = item.subCategory
                setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                textSize = 13.5f
                setTypeface(null, Typeface.BOLD)
            }
            val tvType = TextView(ctx).apply {
                text = item.expenseType?.takeIf { it.isNotEmpty() } ?: if (item.isSaving) "Savings" else "Expense"
                setTextColor(ContextCompat.getColor(ctx, if (item.isSaving) R.color.green_mint else R.color.blue_sky))
                textSize = 10.5f
            }
            titleContainer.addView(tvName)
            titleContainer.addView(tvType)

            val diff = item.costDifference
            val diffStr = formatCurrency(abs(diff))
            val tvBadge = TextView(ctx).apply {
                textSize = 10.5f
                setTypeface(null, Typeface.BOLD)
                setPadding(20, 8, 20, 8)
                if (item.isSaving) {
                    if (item.currentMonthCost >= item.previousMonthCost) {
                        text = if (diff > 0) "▲ +$diffStr (Good)" else "✓ On Track"
                        setBackgroundResource(R.drawable.bg_badge_good)
                        setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
                    } else {
                        text = "▼ -$diffStr (Less Saved)"
                        setBackgroundResource(R.drawable.bg_badge_amber)
                        setTextColor(ContextCompat.getColor(ctx, R.color.amber_gold))
                    }
                } else {
                    if (item.currentMonthCost <= item.previousMonthCost) {
                        text = if (diff < 0) "▼ -$diffStr (Better)" else "✓ On Track"
                        setBackgroundResource(R.drawable.bg_badge_good)
                        setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
                    } else {
                        text = "▲ +$diffStr (Higher)"
                        setBackgroundResource(R.drawable.bg_badge_warning)
                        setTextColor(ContextCompat.getColor(ctx, R.color.red_rose))
                    }
                }
            }
            headerRow.addView(titleContainer)
            headerRow.addView(tvBadge)
            card.addView(headerRow)

            val valuesRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setPadding(0, 18, 0, 8)
            }

            val curColor = ContextCompat.getColor(
                ctx,
                when {
                    item.isGood -> R.color.green_mint
                    item.isSaving -> R.color.amber_gold
                    else -> R.color.red_rose
                }
            )
            valuesRow.addView(makeTrackerCol(ctx, "Current Cycle", formatCurrency(item.currentMonthCost), curColor))
            valuesRow.addView(makeTrackerCol(ctx, "Past Cycle", formatCurrency(item.previousMonthCost), ContextCompat.getColor(ctx, R.color.text_primary)))
            valuesRow.addView(makeTrackerCol(ctx, "Target / Budget", formatCurrency(item.amountToBePaid), ContextCompat.getColor(ctx, R.color.blue_sky)))

            card.addView(valuesRow)
            b.layoutExpenseTrackerItems.addView(card)
        }
    }

    private fun makeTrackerCol(ctx: android.content.Context, label: String, value: String, valueColor: Int): LinearLayout {
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f)
            addView(TextView(ctx).apply {
                text = label
                textSize = 10f
                setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
            })
            addView(TextView(ctx).apply {
                text = value
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
                setTextColor(valueColor)
            })
        }
    }

    private fun populateChart() {
        val b = _binding ?: return
        val ctx = context ?: return
        if (!isAdded) return
        val db = FinanceRepository.getInstance(ctx).database ?: return
        val budgets = db.budget ?: return
        if (budgets.isEmpty()) return

        val activeCycle = db.currentCycle ?: CurrentCycle()
        val allBars = budgets.map { item ->
            val shortMonth = if (!item.month.isNullOrEmpty() && item.month.length >= 3) {
                item.month.substring(0, 3)
            } else "Mo"
            val isActive = (item.year == activeCycle.cycleYear && item.monthNumber == activeCycle.cycleMonthNumber)
            val fullTitle = "${item.month ?: ""} ${item.year}"
            var exp = item.spend
            var bud = item.budget
            if (isActive) {
                if (activeCycle.totalSpend > 0) exp = activeCycle.totalSpend
                if (activeCycle.budget > 0) bud = activeCycle.budget
            }
            CycleChartView.CycleBarItem(
                shortMonth, fullTitle, bud, exp, item.investment, item.year, item.monthNumber, isActive
            )
        }

        val count = allBars.size
        val start = when (currentRangeMode) {
            0 -> maxOf(0, count - 6)
            1 -> maxOf(0, count - 12)
            else -> 0
        }
        val filtered = ArrayList(allBars.subList(start, count))
        b.cycleChartView.setData(filtered)
        b.cycleChartView.setSeriesVisibility(isBudgetVisible, isExpenseVisible, isInvestmentVisible)
    }

    private fun populateDailyExpenseChart(db: FinanceDatabase) {
        val b = _binding ?: return
        val c = db.currentCycle ?: return
        if (!isAdded) return
        val cYear = c.cycleYear
        val cMonth = c.cycleMonthNumber
        if (cYear <= 0 || cMonth <= 0) return

        val daySpends = HashMap<String, Double>()
        db.transactions?.forEach { t ->
            if (t.isInCycle(cYear, cMonth) && t.isExpense) {
                val dateFormatted = t.formattedDate
                if (!dateFormatted.isNullOrEmpty()) {
                    daySpends[dateFormatted] = (daySpends[dateFormatted] ?: 0.0) + t.expenseContribution
                }
            }
        }

        val startCal = Calendar.getInstance().apply {
            set(cYear, cMonth - 1, 6, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nextMonth = if (cMonth == 12) 0 else cMonth
        val nextYear = if (cMonth == 12) cYear + 1 else cYear
        val endCal = Calendar.getInstance().apply {
            set(nextYear, nextMonth, 5, 23, 59, 59)
            set(Calendar.MILLISECOND, 999)
        }

        val countCal = startCal.clone() as Calendar
        var totalDays = 0
        while (!countCal.after(endCal)) {
            totalDays++
            countCal.add(Calendar.DAY_OF_MONTH, 1)
        }
        if (totalDays <= 0) totalDays = 30

        val todayCal = Calendar.getInstance()
        val todayYear = todayCal.get(Calendar.YEAR)
        val todayMonth = todayCal.get(Calendar.MONTH)
        val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)

        val sdfFull = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        val sdfDisplay = SimpleDateFormat("dd MMM", Locale.US)

        val points = ArrayList<CycleDailyExpenseChartView.DayExpensePoint>()
        val currentCal = startCal.clone() as Calendar
        var dayNum = 1
        var cumulativeExpense = 0.0

        while (!currentCal.after(endCal)) {
            val dateStr = sdfFull.format(currentCal.time)
            val displayDate = sdfDisplay.format(currentCal.time)
            val isToday = (currentCal.get(Calendar.YEAR) == todayYear &&
                currentCal.get(Calendar.MONTH) == todayMonth &&
                currentCal.get(Calendar.DAY_OF_MONTH) == todayDay)
            val isFuture = currentCal.after(todayCal) && !isToday
            val daySpend = daySpends[dateStr] ?: 0.0
            if (!isFuture) cumulativeExpense += daySpend

            val budgetBenchmark = if (c.budget > 0) (c.budget / totalDays.toDouble()) * dayNum else 0.0
            points.add(
                CycleDailyExpenseChartView.DayExpensePoint(
                    dayNum, dateStr, displayDate, daySpend, cumulativeExpense, budgetBenchmark, isToday, isFuture
                )
            )
            dayNum++
            currentCal.add(Calendar.DAY_OF_MONTH, 1)
        }

        b.cycleDailyExpenseChartView.setData(points, c.budget)
    }

    private fun refreshData() {
        FinanceRepository.getInstance(requireContext()).syncWithGoogleSheets(
            true,
            object : FinanceRepository.DataCallback {
                override fun onLoaded(db: FinanceDatabase?) {
                    SwipeRefreshHelper.stop(_binding?.swipeRefreshCycle)
                    if (isAdded) {
                        populateUI()
                        FinMngrToast.showSuccess(context, "Synced with Google Sheet")
                    }
                }

                override fun onError(error: String?) {
                    SwipeRefreshHelper.stop(_binding?.swipeRefreshCycle)
                    if (isAdded) {
                        FinMngrToast.showError(context, "Sync failed: $error")
                    }
                }
            }
        )
    }

    private fun formatCurrency(amount: Double): String =
        ThemeManager.formatInr(context, amount, currencyFormat)
}
