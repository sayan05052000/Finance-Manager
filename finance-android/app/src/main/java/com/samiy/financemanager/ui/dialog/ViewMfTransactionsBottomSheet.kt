package com.samiy.financemanager.ui.dialog

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import com.samiy.financemanager.R
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.MutualFundTransaction
import com.samiy.financemanager.databinding.DialogViewMfTransactionsBinding
import com.samiy.financemanager.ui.adapter.MfTransactionsAdapter
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.HapticHelper
import com.samiy.financemanager.util.SearchablePickerHelper
import com.samiy.financemanager.util.ThemeManager
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

class ViewMfTransactionsBottomSheet : BaseBottomSheetDialogFragment() {

    private var _binding: DialogViewMfTransactionsBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: MfTransactionsAdapter
    private var allTransactions: List<MutualFundTransaction> = emptyList()
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    private var onTransactionsChangedListener: Runnable? = null

    fun setOnTransactionsChangedListener(listener: Runnable?) {
        onTransactionsChangedListener = listener
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized) {
            Toast.makeText(requireContext(), "You are not authorized", Toast.LENGTH_SHORT).show()
            dismissAllowingStateLoss()
            return null
        }
        _binding = DialogViewMfTransactionsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (_binding == null) return

        binding.rvMfTransactions.layoutManager = LinearLayoutManager(context)
        adapter = MfTransactionsAdapter().apply {
            setOnDeleteClickListener(::confirmAndDeleteMfTransaction)
        }
        binding.rvMfTransactions.adapter = adapter
        binding.btnViewMfClose.setOnClickListener { dismiss() }

        loadDataAndSetupFilters()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun loadDataAndSetupFilters() {
        val b = _binding ?: return
        val ctx = requireContext()
        val db = FinanceRepository.getInstance(ctx).database
        allTransactions = db?.mutualFundTransactions ?: emptyList()

        val schemeSet = HashSet<String>()
        val categorySet = HashSet<String>()
        val subCategorySet = HashSet<String>()

        for (tx in allTransactions) {
            tx.schemeName?.trim()?.takeIf { it.isNotEmpty() }?.let { schemeSet.add(it) }
            tx.fundCategory?.trim()?.takeIf { it.isNotEmpty() }?.let { categorySet.add(it) }
            tx.fundSubCategory?.trim()?.takeIf { it.isNotEmpty() }?.let { subCategorySet.add(it) }
            tx.subCategory?.trim()?.takeIf { it.isNotEmpty() }?.let { subCategorySet.add(it) }
        }
        db?.holdings?.forEach { h ->
            h.schemeName?.trim()?.takeIf { it.isNotEmpty() }?.let { schemeSet.add(it) }
            h.category?.trim()?.takeIf { it.isNotEmpty() }?.let { categorySet.add(it) }
            h.subCategory?.trim()?.takeIf { it.isNotEmpty() }?.let { subCategorySet.add(it) }
            h.savingsType?.trim()?.takeIf { it.isNotEmpty() }?.let { subCategorySet.add(it) }
        }
        db?.categories?.forEach { c ->
            c.subCategories?.forEach { sc ->
                sc?.trim()?.takeIf { it.isNotEmpty() }?.let { subCategorySet.add(it) }
            }
        }

        val schemeNames = schemeSet.sorted()
        val schemeTotals = LinkedHashMap<String, DoubleArray>()
        db?.holdings?.forEach { h ->
            val sn = h.schemeName?.trim().orEmpty()
            if (sn.isNotEmpty()) {
                val st = schemeTotals.getOrPut(sn.lowercase(Locale.ROOT)) { DoubleArray(3) }
                st[0] += h.units
                st[1] += h.currentValue
                if (st[2] <= 0 && h.nav > 0) st[2] = h.nav
            }
        }

        val schemeOptions = ArrayList<SearchablePickerHelper.OptionItem>().apply {
            add(SearchablePickerHelper.OptionItem("All Schemes", "All Schemes"))
            for (sn in schemeNames) {
                val st = schemeTotals[sn.lowercase(Locale.ROOT)]
                val label = if (st != null) {
                    SearchablePickerHelper.formatHoldingLabel(sn, st[0], st[1], st[2])
                } else {
                    sn
                }
                add(SearchablePickerHelper.OptionItem(sn, label))
            }
        }

        val categories = ArrayList<String>().apply {
            add("All Categories")
            addAll(categorySet.sorted())
        }
        val subCategories = ArrayList<String>().apply {
            add("All Sub Categories")
            addAll(subCategorySet.sorted())
        }
        val types = arrayOf("All Types", "Buy / SIP", "Redeem")

        b.spMfFilterScheme.adapter = ArrayAdapter(ctx, R.layout.item_spinner_selected, schemeOptions).apply {
            setDropDownViewResource(R.layout.item_spinner_dropdown)
        }
        b.spMfFilterCategory.adapter = ArrayAdapter(ctx, R.layout.item_spinner_selected, categories).apply {
            setDropDownViewResource(R.layout.item_spinner_dropdown)
        }
        b.spMfFilterSubCategory.adapter = ArrayAdapter(ctx, R.layout.item_spinner_selected, subCategories).apply {
            setDropDownViewResource(R.layout.item_spinner_dropdown)
        }
        b.spMfFilterType.adapter = ArrayAdapter(ctx, R.layout.item_spinner_selected, types).apply {
            setDropDownViewResource(R.layout.item_spinner_dropdown)
        }

        arguments?.getString(ARG_INITIAL_SCHEME)?.let { initScheme ->
            val idx = schemeOptions.indexOfFirst { it.key.equals(initScheme.trim(), ignoreCase = true) }
            if (idx >= 0) b.spMfFilterScheme.setSelection(idx)
        }
        arguments?.getString(ARG_INITIAL_CATEGORY)?.let { initCat ->
            val idx = categories.indexOfFirst { it.equals(initCat.trim(), ignoreCase = true) }
            if (idx >= 0) b.spMfFilterCategory.setSelection(idx)
        }
        arguments?.getString(ARG_INITIAL_SUBCATEGORY)?.let { initSub ->
            val idx = subCategories.indexOfFirst { it.equals(initSub.trim(), ignoreCase = true) }
            if (idx >= 0) b.spMfFilterSubCategory.setSelection(idx)
        }

        val filterListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, position: Int, id: Long) =
                applyFilters()
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        b.spMfFilterScheme.onItemSelectedListener = filterListener
        b.spMfFilterCategory.onItemSelectedListener = filterListener
        b.spMfFilterSubCategory.onItemSelectedListener = filterListener
        b.spMfFilterType.onItemSelectedListener = filterListener

        SearchablePickerHelper.attachSpinner(b.spMfFilterScheme, "Filter by Scheme")
        SearchablePickerHelper.attachSpinner(b.spMfFilterCategory, "Filter by Category")
        SearchablePickerHelper.attachSpinner(b.spMfFilterSubCategory, "Filter by Sub-Category")
        SearchablePickerHelper.attachSpinner(b.spMfFilterType, "Filter by Action")

        applyFilters()
    }

    private fun applyFilters() {
        val b = _binding ?: return
        val ctx = context ?: return
        adapter.setPrivacyMasked(ThemeManager.isPrivacyMode(ctx))

        val selectedScheme = b.spMfFilterScheme.selectedItem?.let { SearchablePickerHelper.extractKey(it) } ?: "All Schemes"
        val selectedCategory = b.spMfFilterCategory.selectedItem?.toString() ?: "All Categories"
        val selectedSubCategory = b.spMfFilterSubCategory.selectedItem?.toString() ?: "All Sub Categories"
        val selectedType = b.spMfFilterType.selectedItem?.toString() ?: "All Types"

        val targetId = arguments?.getString(ARG_INITIAL_SCHEME_ID)
        val targetCode = arguments?.getString(ARG_INITIAL_SCHEME_CODE)

        val filtered = ArrayList<MutualFundTransaction>()
        var totalAmt = 0.0
        var totalUnits = 0.0

        for (tx in allTransactions) {
            if (!"All Schemes".equals(selectedScheme, ignoreCase = true)) {
                val matchesScheme = tx.schemeName?.trim().equals(selectedScheme, ignoreCase = true) ||
                    (!targetId.isNullOrEmpty() && targetId.equals(tx.schemeId, ignoreCase = true)) ||
                    (!targetCode.isNullOrEmpty() && targetCode.equals(tx.schemeCode, ignoreCase = true))
                if (!matchesScheme) continue
            }
            if (!"All Categories".equals(selectedCategory, ignoreCase = true) &&
                !tx.fundCategory?.trim().equals(selectedCategory, ignoreCase = true)
            ) continue

            if (!"All Sub Categories".equals(selectedSubCategory, ignoreCase = true)) {
                val matchesSub = tx.fundSubCategory?.trim().equals(selectedSubCategory, ignoreCase = true) ||
                    tx.subCategory?.trim().equals(selectedSubCategory, ignoreCase = true)
                if (!matchesSub) continue
            }

            if ("Buy / SIP".equals(selectedType, ignoreCase = true) && tx.isRedeem) continue
            if ("Redeem".equals(selectedType, ignoreCase = true) && !tx.isRedeem) continue

            filtered.add(tx)
            totalAmt += tx.displayAmount
            totalUnits += abs(tx.units)
        }

        b.tvMfFilterCount.text = filtered.size.toString()
        b.tvMfFilterTotalAmount.text = formatCurrency(totalAmt)
        b.tvMfFilterTotalUnits.text = String.format(Locale.US, "%.3f", totalUnits)

        b.tvEmptyMfTransactions.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        b.rvMfTransactions.visibility = if (filtered.isEmpty()) View.GONE else View.VISIBLE
        adapter.setItems(filtered)
    }

    private fun formatCurrency(amount: Double): String =
        ThemeManager.formatInr(context, amount, currencyFormat)

    private fun confirmAndDeleteMfTransaction(tx: MutualFundTransaction) {
        val ctx = context ?: return
        val scheme = tx.schemeName?.trim()?.takeIf { it.isNotEmpty() } ?: "this scheme"
        val actionType = if (tx.isRedeem) {
            "Redeem (will restore units to holding)"
        } else {
            "Buy / SIP (will subtract units & invested amount from holding)"
        }
        val msg = "$scheme\nDate: ${tx.formattedDate}\nUnits: ${
            String.format(Locale.US, "%.3f", abs(tx.units))
        } ($actionType)\n\nThis will reverse its holding effects locally and delete it from Google Sheets on next Sync."

        FinMngrDialog.showDestructiveConfirmation(ctx, "Delete Mutual Fund Transaction?", msg, "Delete") {
            HapticHelper.reject(view)
            FinanceRepository.getInstance(ctx).deleteMutualFundTransaction(
                tx,
                object : FinanceRepository.DataCallback {
                    override fun onLoaded(updatedDb: FinanceDatabase?) {
                        if (isAdded) {
                            FinMngrToast.show(context, "Deleted & reversed locally — Tap Sync to push", Toast.LENGTH_LONG)
                            loadDataAndSetupFilters()
                            onTransactionsChangedListener?.run()
                        }
                    }

                    override fun onError(error: String?) {
                        if (isAdded) FinMngrToast.showError(context, error)
                    }
                }
            )
        }
    }

    companion object {
        const val ARG_INITIAL_SCHEME = "initial_scheme"
        const val ARG_INITIAL_CATEGORY = "initial_category"
        const val ARG_INITIAL_SUBCATEGORY = "initial_subcategory"
        const val ARG_INITIAL_SCHEME_ID = "initial_scheme_id"
        const val ARG_INITIAL_SCHEME_CODE = "initial_scheme_code"

        @JvmStatic
        @JvmOverloads
        fun newInstance(
            initialScheme: String?,
            initialCategory: String?,
            initialSubCategory: String? = null,
            initialSchemeId: String? = null,
            initialSchemeCode: String? = null
        ): ViewMfTransactionsBottomSheet = ViewMfTransactionsBottomSheet().apply {
            arguments = Bundle().apply {
                initialScheme?.let { putString(ARG_INITIAL_SCHEME, it) }
                initialCategory?.let { putString(ARG_INITIAL_CATEGORY, it) }
                initialSubCategory?.let { putString(ARG_INITIAL_SUBCATEGORY, it) }
                initialSchemeId?.let { putString(ARG_INITIAL_SCHEME_ID, it) }
                initialSchemeCode?.let { putString(ARG_INITIAL_SCHEME_CODE, it) }
            }
        }
    }
}
