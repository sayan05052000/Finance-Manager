package com.samiy.financemanager.ui.fragment

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.samiy.financemanager.MainActivity
import com.samiy.financemanager.R
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.Transaction
import com.samiy.financemanager.databinding.FragmentLedgerBinding
import com.samiy.financemanager.ui.adapter.TransactionsAdapter
import com.samiy.financemanager.ui.dialog.AddTransactionBottomSheet
import com.samiy.financemanager.ui.dialog.FinMngrDialog
import com.samiy.financemanager.ui.dialog.TransactionDetailsBottomSheet
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.KeyboardHelper
import com.samiy.financemanager.util.SearchablePickerHelper
import kotlinx.coroutines.launch
import java.io.BufferedWriter
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

class LedgerFragment : Fragment() {

    private var _binding: FragmentLedgerBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: TransactionsAdapter
    private var searchQuery = ""
    private val searchDebounceHandler = Handler(Looper.getMainLooper())
    private var pendingSearchRunnable: Runnable? = null
    private var lastFilteredTransactions: List<Transaction> = emptyList()

    private var isSorting = false
    private val sortTimeoutHandler = Handler(Looper.getMainLooper())
    private val sortTimeoutRunnable = Runnable {
        if (isSorting) {
            setSortingUi(false, null)
            stopRefreshing()
            if (isAdded) {
                FinMngrToast.showInfo(context, "Sort request timed out. You can try again.")
            }
        }
    }

    private val syncStatusListener = object : FinanceRepository.SyncStatusListener {
        override fun onSyncStarted(message: String?) {
            val b = _binding ?: return
            if (isAdded && isSorting) {
                b.tvSortProgressMessage.text = message ?: "Processing in Google Sheet..."
            }
        }

        override fun onSyncFinished(message: String?, isError: Boolean) {
            stopRefreshing()
            if (isSorting) {
                setSortingUi(false, null)
            }
        }
    }

    private var savedSelectedCycle: String = "All Cycles"
    private var savedSelectedType: String = "All Types"
    private var savedSelectedAccount: String = "All Accounts"
    private var savedSelectedLoan: String = "All Loan Accounts"
    private var savedSelectedCategory: String = "All Categories"
    private var savedSelectedYear: String = "All Years"

    private var allTransactions: MutableList<Transaction> = ArrayList()
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLedgerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvLedger.layoutManager = LinearLayoutManager(context)
        adapter = TransactionsAdapter().apply {
            setOnTransactionClickListener(::showTransactionDetailsModal)
            setOnTransactionDeleteClickListener(::confirmDeleteTransaction)
            setOnTransactionLongClickListener(::showTransactionDetailsModal)
        }
        binding.rvLedger.adapter = adapter

        binding.btnAddTransactionLedger.setOnClickListener {
            if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized) {
                FinMngrToast.showError(context, "You are not authorized")
                return@setOnClickListener
            }
            AddTransactionBottomSheet().apply {
                setListener {
                    (activity as? MainActivity)?.updateHeaderInfo()
                    stopRefreshing()
                    populateUI()
                }
            }.show(childFragmentManager, "AddTxDialog")
        }

        binding.etLedgerSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim()?.lowercase(Locale.ROOT) ?: ""
                pendingSearchRunnable?.let { searchDebounceHandler.removeCallbacks(it) }
                pendingSearchRunnable = Runnable {
                    searchQuery = q
                    if (isAdded && _binding != null) applyFilters()
                }.also { searchDebounceHandler.postDelayed(it, 120L) }
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        binding.btnResetFiltersLedger.setOnClickListener { resetAllFilters() }
        binding.btnExportCsvLedger.setOnClickListener { exportFilteredToCsv() }

        binding.btnSortByDateLedger.setOnClickListener {
            if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized) {
                FinMngrToast.showError(context, "You are not authorized")
                return@setOnClickListener
            }
            if (isSorting) {
                FinMngrDialog.showConfirmation(
                    requireContext(),
                    "Reset Sorting State?",
                    "A sort operation was previously started. Would you like to reset the state and try sorting again?",
                    "Reset & Sort Again"
                ) {
                    setSortingUi(false, null)
                    executeSortByDate()
                }
                return@setOnClickListener
            }
            FinMngrDialog.showConfirmation(
                requireContext(),
                "Sort Transactions by Date",
                "This will call sortByDateASC in Google Sheets to order all transactions chronologically (oldest to newest) and sync your database. Proceed?",
                "Sort & Sync",
                ::executeSortByDate
            )
        }

        setupFilters()

        binding.swipeRefreshLedger.setColorSchemeResources(R.color.colorPrimary, R.color.green_mint, R.color.blue_sky)
        binding.swipeRefreshLedger.setOnRefreshListener { refreshData() }
        binding.swipeRefreshLedger.setOnChildScrollUpCallback { _, _ ->
            _binding?.rvLedger?.canScrollVertically(-1) == true
        }
        stopRefreshing()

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

    private fun setSortingUi(sorting: Boolean, message: String?) {
        isSorting = sorting
        if (sorting) {
            sortTimeoutHandler.removeCallbacks(sortTimeoutRunnable)
            sortTimeoutHandler.postDelayed(sortTimeoutRunnable, 60000L)
        } else {
            sortTimeoutHandler.removeCallbacks(sortTimeoutRunnable)
        }

        val b = _binding ?: return
        b.btnSortByDateLedger.isEnabled = !sorting
        b.btnSortByDateLedger.text = if (sorting) "⏳ Sorting..." else "⇅ Sort Date"
        b.btnSortByDateLedger.alpha = if (sorting) 0.6f else 1.0f
        b.layoutSortProgressLedger.visibility = if (sorting) View.VISIBLE else View.GONE
        if (message != null) {
            b.tvSortProgressMessage.text = message
        }
    }

    private fun stopRefreshing() {
        val sr = _binding?.swipeRefreshLedger ?: return
        sr.post {
            _binding?.swipeRefreshLedger?.let {
                it.isRefreshing = false
                it.clearAnimation()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        context?.let { FinanceRepository.getInstance(it).addSyncStatusListener(syncStatusListener) }
    }

    override fun onResume() {
        super.onResume()
        stopRefreshing()
        if (!isSorting) setSortingUi(false, null)
        populateUI()
    }

    override fun onStop() {
        super.onStop()
        sortTimeoutHandler.removeCallbacks(sortTimeoutRunnable)
        pendingSearchRunnable?.let { searchDebounceHandler.removeCallbacks(it) }
        stopRefreshing()
        context?.let { FinanceRepository.getInstance(it).removeSyncStatusListener(syncStatusListener) }
    }

    override fun onDestroyView() {
        sortTimeoutHandler.removeCallbacks(sortTimeoutRunnable)
        pendingSearchRunnable?.let { searchDebounceHandler.removeCallbacks(it) }
        stopRefreshing()
        context?.let { FinanceRepository.getInstance(it).removeSyncStatusListener(syncStatusListener) }
        super.onDestroyView()
        _binding = null
    }

    private fun resetAllFilters() {
        val b = _binding ?: return
        pendingSearchRunnable?.let { searchDebounceHandler.removeCallbacks(it) }
        searchQuery = ""
        b.etLedgerSearch.setText("")
        KeyboardHelper.hideKeyboard(b.etLedgerSearch)

        savedSelectedCycle = "All Cycles"
        savedSelectedType = "All Types"
        savedSelectedAccount = "All Accounts"
        savedSelectedLoan = "All Loan Accounts"
        savedSelectedCategory = "All Categories"
        savedSelectedYear = "All Years"

        listOf(
            b.spCycleFilter, b.spTypeFilter, b.spAccountFilter,
            b.spLoanFilter, b.spCategoryFilter, b.spYearFilter
        ).forEach { sp ->
            if (sp.adapter != null && sp.adapter.count > 0) {
                sp.setSelection(0, false)
            }
        }
        applyFilters()
        FinMngrToast.showInfo(context, "Filters reset")
    }

    private fun executeSortByDate() {
        if (!isAdded) return
        setSortingUi(true, "Calling sortByDateASC in Google Sheet...")
        _binding?.swipeRefreshLedger?.isRefreshing = true
        FinMngrToast.showUpdating(context, "Sorting transactions by date in Google Sheet...")

        if (allTransactions.isNotEmpty()) {
            allTransactions.sortWith(Transaction.DATE_DESC_COMPARATOR)
            applyFilters()
        }

        FinanceRepository.getInstance(requireContext()).sortTransactionsByDate(
            object : FinanceRepository.DataCallback {
                override fun onLoaded(db: FinanceDatabase?) {
                    stopRefreshing()
                    setSortingUi(false, null)
                    if (isAdded) {
                        (activity as? MainActivity)?.updateHeaderInfo()
                        populateUI()
                        FinMngrToast.showSuccess(context, "Transactions sorted by date & synced!")
                    }
                }

                override fun onError(error: String?) {
                    stopRefreshing()
                    setSortingUi(false, null)
                    if (isAdded) {
                        FinMngrToast.showError(context, "Sort failed: $error")
                    }
                }
            }
        )
    }

    private fun setupFilters() {
        val b = _binding ?: return
        val typeAdapter = ArrayAdapter(
            requireContext(),
            R.layout.item_spinner_selected,
            arrayOf("All Types", "Expense", "Income", "Do not Consider")
        ).apply { setDropDownViewResource(R.layout.item_spinner_dropdown) }
        b.spTypeFilter.adapter = typeAdapter

        val filterListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, position: Int, id: Long) {
                val cur = _binding ?: return
                val item = parent?.selectedItem ?: return
                val key = SearchablePickerHelper.extractKey(item)
                when (parent) {
                    cur.spCycleFilter -> savedSelectedCycle = key
                    cur.spTypeFilter -> savedSelectedType = key
                    cur.spAccountFilter -> savedSelectedAccount = key
                    cur.spLoanFilter -> savedSelectedLoan = key
                    cur.spCategoryFilter -> savedSelectedCategory = key
                    cur.spYearFilter -> savedSelectedYear = key
                }
                applyFilters()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        listOf(
            b.spCycleFilter, b.spTypeFilter, b.spAccountFilter,
            b.spLoanFilter, b.spCategoryFilter, b.spYearFilter
        ).forEach { it.onItemSelectedListener = filterListener }

        SearchablePickerHelper.attachSpinner(b.spCycleFilter, "Filter by Cycle")
        SearchablePickerHelper.attachSpinner(b.spTypeFilter, "Filter by Type")
        SearchablePickerHelper.attachSpinner(b.spAccountFilter, "Filter by Account")
        SearchablePickerHelper.attachSpinner(b.spLoanFilter, "Filter by Loan Account")
        SearchablePickerHelper.attachSpinner(b.spCategoryFilter, "Filter by Category")
        SearchablePickerHelper.attachSpinner(b.spYearFilter, "Filter by Year")
    }

    private fun updateSpinnerSafely(spinner: Spinner, newItems: List<Any>, targetSelection: String?) {
        if (!isAdded) return
        val currentAdapter = spinner.adapter
        var needsNewAdapter = true

        if (currentAdapter is ArrayAdapter<*> && currentAdapter.count == newItems.size) {
            var allMatch = true
            for (i in newItems.indices) {
                if (currentAdapter.getItem(i)?.toString() != newItems[i].toString()) {
                    allMatch = false
                    break
                }
            }
            if (allMatch) needsNewAdapter = false
        }

        if (needsNewAdapter) {
            val adapter = ArrayAdapter(requireContext(), R.layout.item_spinner_selected, ArrayList(newItems)).apply {
                setDropDownViewResource(R.layout.item_spinner_dropdown)
            }
            spinner.adapter = adapter
        }

        if (targetSelection != null) {
            for (i in newItems.indices) {
                if (SearchablePickerHelper.extractKey(newItems[i]).equals(targetSelection, ignoreCase = true)) {
                    if (spinner.selectedItemPosition != i) {
                        spinner.setSelection(i, false)
                    }
                    break
                }
            }
        }
    }

    fun setInitialFilter(accountName: String?, loanName: String?) {
        if (!accountName.isNullOrBlank()) {
            savedSelectedAccount = accountName.trim()
            savedSelectedLoan = "All Loan Accounts"
        } else if (!loanName.isNullOrBlank()) {
            savedSelectedLoan = loanName.trim()
            savedSelectedAccount = "All Accounts"
        }
        if (isAdded && _binding != null) {
            populateUI()
        }
    }

    fun populateUI() {
        val b = _binding ?: return
        val ctx = context ?: return
        val db = FinanceRepository.getInstance(ctx).database ?: return

        allTransactions = if (db.transactions != null) ArrayList(db.transactions) else ArrayList()
        allTransactions.sortWith(Transaction.DATE_DESC_COMPARATOR)

        val cycles = ArrayList<Any>().apply { add("All Cycles") }
        val activeCycleMonth = db.currentCycle?.cycleMonth?.takeIf { it.isNotEmpty() } ?: "November 2026"
        cycles.add("$activeCycleMonth (Active)")
        val pastCycles = LinkedHashSet<String>()
        for (t in allTransactions) {
            val label = t.cycleLabel
            if (!label.isNullOrEmpty() && !label.equals(activeCycleMonth, ignoreCase = true)) {
                pastCycles.add(label)
            }
        }
        cycles.addAll(pastCycles)
        updateSpinnerSafely(b.spCycleFilter, cycles, savedSelectedCycle)

        val accounts = ArrayList<Any>().apply {
            add(SearchablePickerHelper.OptionItem("All Accounts", "All Accounts"))
        }
        db.accounts?.forEach { a ->
            val nm = a?.name?.trim()
            if (!nm.isNullOrEmpty()) {
                accounts.add(
                    SearchablePickerHelper.OptionItem(
                        nm,
                        SearchablePickerHelper.formatBankAccountLabel(nm, a.currentBalance)
                    )
                )
            }
        }
        updateSpinnerSafely(b.spAccountFilter, accounts, savedSelectedAccount)

        val loans = ArrayList<Any>().apply {
            add(SearchablePickerHelper.OptionItem("All Loan Accounts", "All Loan Accounts"))
        }
        val ccDue = db.creditCardDueAmount
        val ccPay = db.creditCardPaymentBalance
        db.loans?.forEach { l ->
            val nm = l?.name?.trim()
            if (!nm.isNullOrEmpty()) {
                val label = if ("CREDIT CARD".equals(nm, ignoreCase = true)) {
                    "$nm • Due: ${SearchablePickerHelper.formatInrCompact(ccDue)} • Pay: ${SearchablePickerHelper.formatInrCompact(ccPay)}"
                } else {
                    SearchablePickerHelper.formatBankAccountLabel(nm, l.outstanding)
                }
                loans.add(SearchablePickerHelper.OptionItem(nm, label))
            }
        }
        updateSpinnerSafely(b.spLoanFilter, loans, savedSelectedLoan)

        val categoriesSet = HashSet<String>()
        val yearsSet = HashSet<String>()
        for (t in allTransactions) {
            t.category?.trim()?.takeIf { it.isNotEmpty() }?.let { categoriesSet.add(it) }
            val y = t.resolvedYear
            if (y > 0) yearsSet.add(y.toString())
        }
        val categories = ArrayList<Any>().apply {
            add("All Categories")
            addAll(categoriesSet)
        }
        updateSpinnerSafely(b.spCategoryFilter, categories, savedSelectedCategory)

        val years = ArrayList<Any>().apply {
            add("All Years")
            addAll(yearsSet)
        }
        updateSpinnerSafely(b.spYearFilter, years, savedSelectedYear)

        applyFilters()
    }

    private fun applyFilters() {
        val b = _binding ?: return
        val ctx = context ?: return

        val selectedCycle = b.spCycleFilter.selectedItem?.let { SearchablePickerHelper.extractKey(it) } ?: savedSelectedCycle
        val selectedType = b.spTypeFilter.selectedItem?.let { SearchablePickerHelper.extractKey(it) } ?: savedSelectedType
        val selectedAccount = b.spAccountFilter.selectedItem?.let { SearchablePickerHelper.extractKey(it) } ?: savedSelectedAccount
        val selectedLoan = b.spLoanFilter.selectedItem?.let { SearchablePickerHelper.extractKey(it) } ?: savedSelectedLoan
        val selectedCategory = b.spCategoryFilter.selectedItem?.let { SearchablePickerHelper.extractKey(it) } ?: savedSelectedCategory
        val selectedYear = b.spYearFilter.selectedItem?.let { SearchablePickerHelper.extractKey(it) } ?: savedSelectedYear

        val scrollState = b.rvLedger.layoutManager?.onSaveInstanceState()
        val currentDb = FinanceRepository.getInstance(ctx).database
        val cYear = currentDb?.currentCycle?.cycleYear ?: 2026
        val cMonth = currentDb?.currentCycle?.cycleMonthNumber ?: 11

        val filtered = ArrayList<Transaction>()
        var totalDebit = 0.0
        var totalCredit = 0.0

        for (t in allTransactions) {
            if ("All Cycles" != selectedCycle) {
                if (selectedCycle.contains("Active")) {
                    if (!t.isInCycle(cYear, cMonth)) continue
                } else {
                    if (!selectedCycle.equals(t.cycleLabel, ignoreCase = true)) continue
                }
            }
            if ("All Types" != selectedType && !selectedType.equals(t.type, ignoreCase = true)) continue
            if ("All Accounts" != selectedAccount && !selectedAccount.equals(t.account, ignoreCase = true)) continue
            if ("All Loan Accounts" != selectedLoan && !selectedLoan.equals(t.loans, ignoreCase = true)) continue
            if ("All Categories" != selectedCategory && !selectedCategory.equals(t.category, ignoreCase = true)) continue
            if ("All Years" != selectedYear && selectedYear != t.resolvedYear.toString()) continue
            if (searchQuery.isNotEmpty() && !matchesSearchQuery(t, searchQuery)) continue

            filtered.add(t)
            val debitAmount = when {
                t.debit != 0.0 -> t.debit
                t.debitWithoutSign != 0.0 -> -t.debitWithoutSign
                else -> 0.0
            }
            if (debitAmount < 0) {
                totalDebit += abs(debitAmount)
            } else if (debitAmount > 0 && t.isExpense) {
                totalDebit -= debitAmount
            }
            totalCredit += t.credit
        }

        b.tvMatchingEntries.text = filtered.size.toString()
        b.tvTotalDebit.text = "-${formatCurrency(totalDebit)}"
        b.tvTotalCredit.text = "+${formatCurrency(totalCredit)}"

        val netInflow = totalCredit - totalDebit
        val netSign = if (netInflow >= 0) "+" else ""
        b.tvNetInflow.text = "$netSign${formatCurrency(netInflow)}"

        val cycleRemainder = currentDb?.currentCycle?.remainder ?: 30209.72
        b.tvCycleBudgetRemainder.text = formatCurrency(cycleRemainder)
        b.tvAccountLoanRemainder.text = formatCurrency(cycleRemainder)

        filtered.sortWith(Transaction.DATE_DESC_COMPARATOR)
        lastFilteredTransactions = ArrayList(filtered)
        adapter.setItems(filtered)

        if (scrollState != null) {
            b.rvLedger.layoutManager?.onRestoreInstanceState(scrollState)
        }
    }

    private fun refreshData() {
        _binding?.swipeRefreshLedger?.isRefreshing = true
        FinanceRepository.getInstance(requireContext()).syncWithGoogleSheets(
            true,
            object : FinanceRepository.DataCallback {
                override fun onLoaded(db: FinanceDatabase?) {
                    stopRefreshing()
                    if (isAdded) {
                        populateUI()
                        FinMngrToast.showSuccess(context, "Synced with Google Sheet")
                    }
                }

                override fun onError(error: String?) {
                    stopRefreshing()
                    if (isAdded) {
                        FinMngrToast.showError(context, "Sync failed: $error")
                    }
                }
            }
        )
    }

    private fun showTransactionDetailsModal(tx: Transaction) {
        if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized) {
            FinMngrToast.showError(context, "You are not authorized")
            return
        }
        TransactionDetailsBottomSheet.newInstance(tx).apply {
            setOnTransactionDeleteRequestedListener(::confirmDeleteTransaction)
            setOnTransactionEditRequestedListener { editTx ->
                AddTransactionBottomSheet.newInstanceForEdit(editTx).apply {
                    setOnTransactionAddedListener {
                        if (isAdded) {
                            (activity as? MainActivity)?.updateHeaderInfo()
                            populateUI()
                        }
                    }
                }.show(this@LedgerFragment.childFragmentManager, "EditTxModal")
            }
        }.show(childFragmentManager, "TxDetailsModal")
    }

    private fun confirmDeleteTransaction(tx: Transaction) {
        if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized) {
            FinMngrToast.showError(context, "You are not authorized")
            return
        }

        val taggedCard = tx.taggedCreditCard?.trim() ?: ""
        val details = (tx.displaySource ?: "") +
            (if (!tx.date.isNullOrEmpty()) " • ${tx.date}" else "") +
            (if (!tx.subCategory.isNullOrEmpty()) "\n${tx.subCategory}" else "")

        var message = "Are you sure you want to permanently delete this transaction from your Google Sheet?\n\n$details"
        if (taggedCard.isNotEmpty()) {
            var delta = if (tx.debitWithoutSign > 0) (tx.debitWithoutSign - tx.credit) else -tx.credit
            if (delta == 0.0 && tx.net != 0.0) delta = abs(tx.net)
            message += "\n\n💳 $taggedCard unbilled spend (${formatCurrency(delta)}) will be reversed."
        }

        FinMngrDialog.showDestructiveConfirmation(
            requireContext(),
            "Delete Transaction",
            message,
            "Delete"
        ) {
            adapter.markDeleting(tx.id)
            _binding?.swipeRefreshLedger?.isRefreshing = true

            FinanceRepository.getInstance(requireContext()).deleteTransaction(
                tx.id,
                object : FinanceRepository.DataCallback {
                    override fun onLoaded(updatedDb: FinanceDatabase?) {
                        adapter.unmarkDeleting(tx.id)
                        stopRefreshing()
                        if (isAdded) {
                            (activity as? MainActivity)?.updateHeaderInfo()
                            populateUI()
                        }
                    }

                    override fun onError(error: String?) {
                        adapter.unmarkDeleting(tx.id)
                        stopRefreshing()
                        if (isAdded) {
                            FinMngrToast.showError(context, "Delete failed: $error")
                        }
                    }
                }
            )
        }
    }

    private fun matchesSearchQuery(t: Transaction?, query: String): Boolean {
        if (t == null) return false
        return containsIgnoreCase(t.subCategory, query) ||
            containsIgnoreCase(t.description, query) ||
            containsIgnoreCase(t.account, query) ||
            containsIgnoreCase(t.loans, query) ||
            containsIgnoreCase(t.taggedCreditCard, query) ||
            containsIgnoreCase(t.category, query) ||
            containsIgnoreCase(t.type, query) ||
            containsIgnoreCase(t.formattedDate, query) ||
            t.credit.toString().contains(query) ||
            t.debit.toString().contains(query) ||
            t.debitWithoutSign.toString().contains(query)
    }

    private fun containsIgnoreCase(value: String?, lowerQuery: String): Boolean =
        value != null && value.lowercase(Locale.ROOT).contains(lowerQuery)

    private fun exportFilteredToCsv() {
        val ctx = context ?: return
        if (!isAdded) return
        if (lastFilteredTransactions.isEmpty()) {
            FinMngrToast.showInfo(ctx, "No matching transactions to export.")
            return
        }
        try {
            val exportFile = File(ctx.cacheDir, "finmngr_ledger_export.csv")
            BufferedWriter(OutputStreamWriter(FileOutputStream(exportFile), StandardCharsets.UTF_8)).use { writer ->
                writer.write("ID,Date,Type,Category,SubCategory,Account,Loan,CreditCard,Credit,Debit,Net,Description\n")
                for (t in lastFilteredTransactions) {
                    writer.write(
                        "${t.id},${escapeCsv(t.formattedDate)},${escapeCsv(t.type)},${escapeCsv(t.category)}," +
                            "${escapeCsv(t.subCategory)},${escapeCsv(t.account)},${escapeCsv(t.loans)}," +
                            "${escapeCsv(t.taggedCreditCard)},${t.credit},${t.debit},${t.net},${escapeCsv(t.description)}\n"
                    )
                }
            }
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", exportFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Finance Manager Ledger Export")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, "Export Ledger CSV"))
        } catch (e: Exception) {
            FinMngrToast.showError(ctx, "Export failed: ${e.message}")
        }
    }

    private fun escapeCsv(value: String?): String =
        if (value == null) "\"\"" else "\"${value.replace("\"", "\"\"")}\""

    private fun formatCurrency(amount: Double): String {
        var formatted = currencyFormat.format(amount).replace("INR", "₹").replace(".00", "").trim()
        while (formatted.startsWith("₹₹")) {
            formatted = formatted.substring(1)
        }
        if (!formatted.startsWith("₹") && !formatted.startsWith("-₹") && !formatted.startsWith("+₹")) {
            formatted = "₹$formatted"
        }
        return formatted
    }
}
