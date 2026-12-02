package com.samiy.financemanager.ui.fragment

import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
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
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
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
import com.samiy.financemanager.ui.viewmodel.LedgerFilterState
import com.samiy.financemanager.ui.viewmodel.LedgerUiState
import com.samiy.financemanager.ui.viewmodel.LedgerViewModel
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.HapticHelper
import com.samiy.financemanager.util.KeyboardHelper
import com.samiy.financemanager.util.SearchablePickerHelper
import com.samiy.financemanager.util.ThemeManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.io.BufferedWriter
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

@AndroidEntryPoint
class LedgerFragment : Fragment() {

    private var _binding: FragmentLedgerBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: LedgerViewModel
    private lateinit var adapter: TransactionsAdapter
    private var searchQuery = ""
    private var lastRenderedVersion = -1L
    private var lastRenderedPrivacy: Boolean? = null
    private var filtersDirty = false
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

    private var isFilterPanelExpanded = false
    private var selectedInspectorTx: Transaction? = null
    private val pendingUndoDeleteIds = HashSet<Long>()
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
        viewModel = ViewModelProvider(this)[LedgerViewModel::class.java]

        binding.rvLedger.layoutManager = LinearLayoutManager(context)
        adapter = TransactionsAdapter().apply {
            setOnTransactionClickListener { tx ->
                if (binding.layoutLedgerDetailPane != null) {
                    bindInspectorTransaction(tx)
                } else {
                    showTransactionDetailsModal(tx)
                }
            }
            setOnTransactionDeleteClickListener(::confirmDeleteTransaction)
            setOnTransactionLongClickListener(::showTransactionDetailsModal)
        }
        binding.rvLedger.adapter = adapter
        attachSwipeActions()

        binding.btnToggleFiltersLedger.setOnClickListener { v ->
            HapticHelper.tick(v)
            isFilterPanelExpanded = !isFilterPanelExpanded
            binding.layoutLedgerFilterPanel.visibility =
                if (isFilterPanelExpanded) View.VISIBLE else View.GONE
            updateFilterToggleLabel(activeFilterCount())
        }

        val openAddTx: (View) -> Unit = { v ->
            HapticHelper.tick(v)
            if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized) {
                FinMngrToast.showError(context, "You are not authorized")
            } else {
                AddTransactionBottomSheet().apply {
                    setListener {
                        (activity as? MainActivity)?.updateHeaderInfo()
                        stopRefreshing()
                        populateUI()
                    }
                }.show(childFragmentManager, "AddTxDialog")
            }
        }
        binding.btnAddTransactionLedger.setOnClickListener(openAddTx)
        binding.btnEmptyAddTx?.setOnClickListener(openAddTx)
        binding.btnEmptyResetFilters?.setOnClickListener { v ->
            HapticHelper.tick(v)
            resetAllFilters()
        }

        binding.btnLedgerDetailEdit?.setOnClickListener { v ->
            HapticHelper.tick(v)
            selectedInspectorTx?.let(::openEditTransactionSheet)
        }
        binding.btnLedgerDetailDelete?.setOnClickListener { v ->
            HapticHelper.tick(v)
            selectedInspectorTx?.let(::confirmDeleteTransaction)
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
                launch {
                    viewModel.databaseFlow.collect {
                        if (isAdded && _binding != null) {
                            populateUI()
                        }
                    }
                }
                launch {
                    viewModel.ledgerUiState.collect { uiState ->
                        if (isAdded && _binding != null) {
                            renderLedgerState(uiState)
                        }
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
        lastRenderedVersion = -1L
        lastRenderedPrivacy = null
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
        filtersDirty = true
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

    fun scrollToTop() {
        _binding?.rvLedger?.smoothScrollToPosition(0)
    }

    fun populateUI() {
        val b = _binding ?: return
        val ctx = context ?: return
        val repo = FinanceRepository.getInstance(ctx)
        val db = repo.database ?: return

        val isPrivacy = ThemeManager.isPrivacyMode(ctx)
        val version = repo.databaseVersion
        if (lastRenderedVersion == version && lastRenderedPrivacy == isPrivacy && !filtersDirty) {
            return
        }
        lastRenderedVersion = version
        lastRenderedPrivacy = isPrivacy
        filtersDirty = false

        val src = db.transactions
        allTransactions = if (src != null) ArrayList(src) else ArrayList()
        if (allTransactions.size > 1 && Transaction.DATE_DESC_COMPARATOR.compare(allTransactions[0], allTransactions[1]) > 0) {
            allTransactions.sortWith(Transaction.DATE_DESC_COMPARATOR)
        }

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

    private fun pushFiltersToViewModel() {
        if (!::viewModel.isInitialized) return
        val b = _binding
        val selectedCycle = b?.spCycleFilter?.selectedItem?.let { SearchablePickerHelper.extractKey(it) } ?: savedSelectedCycle
        val selectedType = b?.spTypeFilter?.selectedItem?.let { SearchablePickerHelper.extractKey(it) } ?: savedSelectedType
        val selectedAccount = b?.spAccountFilter?.selectedItem?.let { SearchablePickerHelper.extractKey(it) } ?: savedSelectedAccount
        val selectedLoan = b?.spLoanFilter?.selectedItem?.let { SearchablePickerHelper.extractKey(it) } ?: savedSelectedLoan
        val selectedCategory = b?.spCategoryFilter?.selectedItem?.let { SearchablePickerHelper.extractKey(it) } ?: savedSelectedCategory
        val selectedYear = b?.spYearFilter?.selectedItem?.let { SearchablePickerHelper.extractKey(it) } ?: savedSelectedYear

        viewModel.updateFilterState {
            LedgerFilterState(
                cycle = selectedCycle,
                type = selectedType,
                account = selectedAccount,
                loan = selectedLoan,
                category = selectedCategory,
                year = selectedYear,
                searchQuery = searchQuery
            )
        }
    }

    private fun renderLedgerState(uiState: LedgerUiState) {
        val b = _binding ?: return
        val ctx = context
        val isPrivacy = ThemeManager.isPrivacyMode(ctx)
        adapter.setPrivacyMasked(isPrivacy)

        val scrollState = b.rvLedger.layoutManager?.onSaveInstanceState()
        b.tvMatchingEntries.text = uiState.filteredTransactions.size.toString()
        b.tvTotalDebit.text = if (isPrivacy) com.samiy.financemanager.core.FinanceCoreMath.MASKED_CURRENCY else "-${formatCurrency(uiState.totalDebit)}"
        b.tvTotalCredit.text = if (isPrivacy) com.samiy.financemanager.core.FinanceCoreMath.MASKED_CURRENCY else "+${formatCurrency(uiState.totalCredit)}"
        val netSign = if (uiState.netInflow >= 0) "+" else ""
        b.tvNetInflow.text = if (isPrivacy) com.samiy.financemanager.core.FinanceCoreMath.MASKED_CURRENCY else "$netSign${formatCurrency(uiState.netInflow)}"
        b.tvCycleBudgetRemainder.text = formatCurrency(uiState.cycleRemainder)
        b.tvAccountLoanRemainder.text = formatCurrency(uiState.cycleRemainder)

        val visibleList = uiState.filteredTransactions.filter { !pendingUndoDeleteIds.contains(it.id.toLong()) }
        lastFilteredTransactions = ArrayList(visibleList)
        adapter.setItems(visibleList)
        if (scrollState != null) {
            b.rvLedger.layoutManager?.onRestoreInstanceState(scrollState)
        }

        val empty = visibleList.isEmpty()
        b.rvLedger.visibility = if (empty) View.GONE else View.VISIBLE
        b.layoutLedgerEmptyState?.visibility = if (empty) View.VISIBLE else View.GONE

        renderActiveFilterChips()

        if (b.layoutLedgerDetailPane != null) {
            val currentSelected = selectedInspectorTx?.let { cur ->
                uiState.filteredTransactions.firstOrNull { it.id == cur.id }
            } ?: uiState.filteredTransactions.firstOrNull()
            bindInspectorTransaction(currentSelected)
        }
    }

    private fun openEditTransactionSheet(tx: Transaction) {
        if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized) {
            FinMngrToast.showError(context, "You are not authorized")
            return
        }
        AddTransactionBottomSheet.newInstanceForEdit(tx).apply {
            setOnTransactionAddedListener {
                if (isAdded) {
                    (activity as? MainActivity)?.updateHeaderInfo()
                    populateUI()
                }
            }
        }.show(childFragmentManager, "EditTxModal")
    }

    private fun bindInspectorTransaction(tx: Transaction?) {
        val b = _binding ?: return
        b.layoutLedgerDetailPane ?: return
        selectedInspectorTx = tx
        if (tx == null) {
            b.tvLedgerDetailSource?.text = "No transaction selected"
            b.tvLedgerDetailDate?.text = "Tap any transaction to inspect"
            b.tvLedgerDetailAmount?.text = "—"
            b.tvLedgerDetailCategory?.text = ""
            b.tvLedgerDetailNotes?.text = ""
            b.btnLedgerDetailEdit?.isEnabled = false
            b.btnLedgerDetailDelete?.isEnabled = false
            return
        }
        b.tvLedgerDetailSource?.text = tx.displaySource.ifBlank { "Transaction" }
        val cardSuffix = tx.taggedCreditCard?.trim()?.takeIf { it.isNotEmpty() }?.let { " • 💳 $it" } ?: ""
        b.tvLedgerDetailDate?.text = "${tx.formattedDate}$cardSuffix"
        var net = tx.net
        if (net == 0.0 && !tx.isBalancingOut) {
            net = (if (tx.credit > 0) tx.credit else 0.0) +
                (if (tx.debit != 0.0) tx.debit else if (tx.debitWithoutSign > 0) -tx.debitWithoutSign else 0.0)
        }
        val amtText = when {
            ThemeManager.isPrivacyMode(context) -> com.samiy.financemanager.core.FinanceCoreMath.MASKED_CURRENCY
            tx.isBalancingOut -> "+${formatCurrency(tx.debit)}"
            net < 0 -> "-${formatCurrency(abs(net))}"
            net > 0 -> "+${formatCurrency(net)}"
            else -> formatCurrency(0.0)
        }
        b.tvLedgerDetailAmount?.text = amtText
        val ctx = context
        if (ctx != null) {
            val color = when {
                tx.isBalancingOut || net > 0 -> R.color.green_mint
                net < 0 -> R.color.red_rose
                else -> R.color.text_muted
            }
            b.tvLedgerDetailAmount?.setTextColor(ContextCompat.getColor(ctx, color))
        }
        val catText = listOfNotNull(
            tx.type?.takeIf { it.isNotBlank() },
            tx.category?.takeIf { it.isNotBlank() },
            tx.subCategory?.takeIf { it.isNotBlank() }
        ).joinToString(" • ")
        b.tvLedgerDetailCategory?.text = catText
        b.tvLedgerDetailNotes?.text = tx.description?.takeIf { it.isNotBlank() } ?: "No additional description"
        b.btnLedgerDetailEdit?.isEnabled = true
        b.btnLedgerDetailDelete?.isEnabled = true
    }

    private fun activeFilterCount(): Int {
        var count = 0
        if (!savedSelectedCycle.equals("All Cycles", ignoreCase = true)) count++
        if (!savedSelectedYear.equals("All Years", ignoreCase = true)) count++
        if (!savedSelectedType.equals("All Types", ignoreCase = true)) count++
        if (!savedSelectedCategory.equals("All Categories", ignoreCase = true)) count++
        if (!savedSelectedAccount.equals("All Accounts", ignoreCase = true)) count++
        if (!savedSelectedLoan.equals("All Loan Accounts", ignoreCase = true)) count++
        if (searchQuery.isNotBlank()) count++
        return count
    }

    private fun updateFilterToggleLabel(activeCount: Int) {
        val b = _binding ?: return
        val arrow = if (isFilterPanelExpanded) "▴" else "▾"
        b.btnToggleFiltersLedger.text = if (activeCount > 0) {
            "Filters ($activeCount) $arrow"
        } else {
            "Filters $arrow"
        }
    }

    private fun renderActiveFilterChips() {
        val b = _binding ?: return
        val ctx = context ?: return
        val container = b.layoutActiveFilterChips
        container.removeAllViews()

        val active = ArrayList<Pair<String, () -> Unit>>()
        if (searchQuery.isNotBlank()) {
            active.add("\"$searchQuery\" ×" to {
                searchQuery = ""
                b.etLedgerSearch.setText("")
                applyFilters()
            })
        }
        if (!savedSelectedCycle.equals("All Cycles", ignoreCase = true)) {
            val shortLabel = savedSelectedCycle.replace(" (Active)", " ★")
            active.add("$shortLabel ×" to {
                savedSelectedCycle = "All Cycles"
                if (b.spCycleFilter.adapter?.count ?: 0 > 0) b.spCycleFilter.setSelection(0, false)
                applyFilters()
            })
        }
        if (!savedSelectedYear.equals("All Years", ignoreCase = true)) {
            active.add("$savedSelectedYear ×" to {
                savedSelectedYear = "All Years"
                if (b.spYearFilter.adapter?.count ?: 0 > 0) b.spYearFilter.setSelection(0, false)
                applyFilters()
            })
        }
        if (!savedSelectedType.equals("All Types", ignoreCase = true)) {
            active.add("$savedSelectedType ×" to {
                savedSelectedType = "All Types"
                if (b.spTypeFilter.adapter?.count ?: 0 > 0) b.spTypeFilter.setSelection(0, false)
                applyFilters()
            })
        }
        if (!savedSelectedCategory.equals("All Categories", ignoreCase = true)) {
            active.add("$savedSelectedCategory ×" to {
                savedSelectedCategory = "All Categories"
                if (b.spCategoryFilter.adapter?.count ?: 0 > 0) b.spCategoryFilter.setSelection(0, false)
                applyFilters()
            })
        }
        if (!savedSelectedAccount.equals("All Accounts", ignoreCase = true)) {
            active.add("$savedSelectedAccount ×" to {
                savedSelectedAccount = "All Accounts"
                if (b.spAccountFilter.adapter?.count ?: 0 > 0) b.spAccountFilter.setSelection(0, false)
                applyFilters()
            })
        }
        if (!savedSelectedLoan.equals("All Loan Accounts", ignoreCase = true)) {
            active.add("$savedSelectedLoan ×" to {
                savedSelectedLoan = "All Loan Accounts"
                if (b.spLoanFilter.adapter?.count ?: 0 > 0) b.spLoanFilter.setSelection(0, false)
                applyFilters()
            })
        }

        updateFilterToggleLabel(active.size)
        b.svActiveFilterChips.visibility = if (active.isEmpty()) View.GONE else View.VISIBLE

        val density = resources.displayMetrics.density
        val padH = (10 * density).toInt()
        val padV = (5 * density).toInt()
        val marginEnd = (6 * density).toInt()

        for ((label, onRemove) in active) {
            val pill = TextView(ctx).apply {
                text = label
                textSize = 11f
                setTextColor(ContextCompat.getColor(ctx, R.color.blue_sky))
                setBackgroundResource(R.drawable.bg_chip_blue)
                setPadding(padH, padV, padH, padV)
                minHeight = (36 * density).toInt()
                gravity = android.view.Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, marginEnd, 0) }
                isClickable = true
                isFocusable = true
                setOnClickListener { v ->
                    HapticHelper.tick(v)
                    onRemove()
                }
            }
            container.addView(pill)
        }
    }

    private fun attachSwipeActions() {
        val callback = object : ItemTouchHelper.SimpleCallback(
            0,
            ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textSize = 13f * resources.displayMetrics.scaledDensity
                isFakeBoldText = true
            }

            override fun onMove(
                rv: RecyclerView,
                vh: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(vh: RecyclerView.ViewHolder, direction: Int) {
                val pos = vh.bindingAdapterPosition
                val tx = adapter.getTransactionAt(pos)
                if (pos != RecyclerView.NO_POSITION) {
                    adapter.notifyItemChanged(pos)
                }
                if (tx == null) return
                HapticHelper.tick(vh.itemView)
                if (direction == ItemTouchHelper.RIGHT) {
                    openEditTransactionSheet(tx)
                } else if (direction == ItemTouchHelper.LEFT) {
                    deleteTransactionWithUndo(tx)
                }
            }

            override fun onChildDraw(
                c: Canvas,
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                dX: Float,
                dY: Float,
                actionState: Int,
                isCurrentlyActive: Boolean
            ) {
                val ctx = context
                if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE && dX != 0f && ctx != null) {
                    val itemView = viewHolder.itemView
                    val radius = 14f * resources.displayMetrics.density
                    val pad = 16f * resources.displayMetrics.density
                    if (dX > 0f) {
                        bgPaint.color = ContextCompat.getColor(ctx, R.color.colorPrimary)
                        val rect = RectF(
                            itemView.left.toFloat(),
                            itemView.top.toFloat(),
                            itemView.left + dX,
                            itemView.bottom.toFloat()
                        )
                        c.drawRoundRect(rect, radius, radius, bgPaint)
                        val textY = itemView.top + (itemView.height / 2f) + (labelPaint.textSize / 3f)
                        if (dX > pad * 2) c.drawText("✎ Edit", itemView.left + pad, textY, labelPaint)
                    } else {
                        bgPaint.color = ContextCompat.getColor(ctx, R.color.red_rose)
                        val rect = RectF(
                            itemView.right + dX,
                            itemView.top.toFloat(),
                            itemView.right.toFloat(),
                            itemView.bottom.toFloat()
                        )
                        c.drawRoundRect(rect, radius, radius, bgPaint)
                        val label = "🗑 Delete"
                        val tw = labelPaint.measureText(label)
                        val textY = itemView.top + (itemView.height / 2f) + (labelPaint.textSize / 3f)
                        if (-dX > tw + pad * 1.5f) {
                            c.drawText(label, itemView.right - pad - tw, textY, labelPaint)
                        }
                    }
                }
                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
            }
        }
        ItemTouchHelper(callback).attachToRecyclerView(binding.rvLedger)
    }

    private fun applyFilters() {
        pushFiltersToViewModel()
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
            executeDeleteTransaction(tx)
        }
    }

    private fun deleteTransactionWithUndo(tx: Transaction) {
        if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized) {
            FinMngrToast.showError(context, "You are not authorized")
            return
        }
        val b = _binding ?: return
        val idLong = tx.id.toLong()
        pendingUndoDeleteIds.add(idLong)
        val updated = lastFilteredTransactions.filter { it.id.toLong() != idLong }
        lastFilteredTransactions = ArrayList(updated)
        adapter.setItems(updated)
        val empty = updated.isEmpty()
        b.rvLedger.visibility = if (empty) View.GONE else View.VISIBLE
        b.layoutLedgerEmptyState.visibility = if (empty) View.VISIBLE else View.GONE

        val label = tx.subCategory?.takeIf { it.isNotBlank() } ?: tx.displaySource
        Snackbar.make(b.root, "Deleted $label", Snackbar.LENGTH_LONG)
            .setAction("UNDO") {
                pendingUndoDeleteIds.remove(idLong)
                if (isAdded && _binding != null) applyFilters()
            }
            .addCallback(object : Snackbar.Callback() {
                override fun onDismissed(transientBottomBar: Snackbar?, event: Int) {
                    if (event != DISMISS_EVENT_ACTION) {
                        pendingUndoDeleteIds.remove(idLong)
                        if (isAdded) executeDeleteTransaction(tx)
                    }
                }
            })
            .show()
    }

    private fun executeDeleteTransaction(tx: Transaction) {
        val ctx = context ?: return
        adapter.markDeleting(tx.id.toLong())
        _binding?.swipeRefreshLedger?.isRefreshing = true

        FinanceRepository.getInstance(ctx).deleteTransaction(
            tx.id,
            object : FinanceRepository.DataCallback {
                override fun onLoaded(updatedDb: FinanceDatabase?) {
                    adapter.unmarkDeleting(tx.id.toLong())
                    stopRefreshing()
                    if (isAdded) {
                        HapticHelper.confirm(_binding?.rvLedger)
                        (activity as? MainActivity)?.updateHeaderInfo()
                        populateUI()
                    }
                }

                override fun onError(error: String?) {
                    adapter.unmarkDeleting(tx.id.toLong())
                    stopRefreshing()
                    if (isAdded) {
                        FinMngrToast.showError(context, "Delete failed: $error")
                        applyFilters()
                    }
                }
            }
        )
    }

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

    private fun formatCurrency(amount: Double): String =
        ThemeManager.formatInr(context, amount, currencyFormat)
}
