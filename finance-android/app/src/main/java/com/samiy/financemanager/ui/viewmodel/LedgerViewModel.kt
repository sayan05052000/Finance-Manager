package com.samiy.financemanager.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.local.PendingMutationDao
import com.samiy.financemanager.data.local.TransactionDao
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.Transaction
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs

data class LedgerFilterState(
    val cycle: String = "All Cycles",
    val type: String = "All Types",
    val account: String = "All Accounts",
    val loan: String = "All Loan Accounts",
    val category: String = "All Categories",
    val year: String = "All Years",
    val searchQuery: String = ""
)

data class LedgerUiState(
    val filteredTransactions: List<Transaction> = emptyList(),
    val totalDebit: Double = 0.0,
    val totalCredit: Double = 0.0,
    val netInflow: Double = 0.0,
    val cycleRemainder: Double = 30209.72
)

@HiltViewModel
class LedgerViewModel @Inject constructor(
    private val repository: FinanceRepository,
    private val transactionDao: TransactionDao,
    private val pendingMutationDao: PendingMutationDao
) : ViewModel() {

    private val _filterState = MutableStateFlow(LedgerFilterState())
    val filterState: StateFlow<LedgerFilterState> = _filterState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _pendingSyncCount = MutableStateFlow(0)
    val pendingSyncCount: StateFlow<Int> = _pendingSyncCount.asStateFlow()

    val databaseFlow: StateFlow<FinanceDatabase?> = repository.getDatabaseFlow()

    val cachedTransactions: StateFlow<List<Transaction>> = transactionDao.observeAll()
        .map { entities -> entities.map { it.toModel() } }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val ledgerUiState: StateFlow<LedgerUiState> = combine(
        databaseFlow,
        _filterState
    ) { db, filters ->
        computeFilteredState(db, filters)
    }.flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.Lazily, LedgerUiState())

    fun updateSearchQuery(query: String) {
        val clean = query.trim().lowercase(Locale.ROOT)
        _searchQuery.value = clean
        _filterState.value = _filterState.value.copy(searchQuery = clean)
    }

    fun updateFilterState(transform: (LedgerFilterState) -> LedgerFilterState) {
        _filterState.value = transform(_filterState.value)
    }

    fun resetFilters() {
        _searchQuery.value = ""
        _filterState.value = LedgerFilterState()
    }

    fun refreshPendingCount() {
        viewModelScope.launch(Dispatchers.IO) {
            _pendingSyncCount.value = pendingMutationDao.countSync()
        }
    }

    private fun computeFilteredState(db: FinanceDatabase?, filters: LedgerFilterState): LedgerUiState {
        if (db == null) return LedgerUiState()

        val sqlType = if (filters.type == "All Types") "" else filters.type
        val baseList: List<Transaction> = try {
            if (transactionDao.countSync() > 0 && filters.searchQuery.isNotEmpty()) {
                transactionDao.queryFilteredSync(
                    year = 0,
                    month = 0,
                    typeFilter = sqlType,
                    query = filters.searchQuery
                ).map { it.toModel() }
            } else {
                db.transactions ?: emptyList()
            }
        } catch (_: Exception) {
            db.transactions ?: emptyList()
        }

        val cYear = db.currentCycle?.cycleYear ?: 2026
        val cMonth = db.currentCycle?.cycleMonthNumber ?: 11

        val filtered = ArrayList<Transaction>()
        var totalDebit = 0.0
        var totalCredit = 0.0

        for (t in baseList) {
            if ("All Cycles" != filters.cycle) {
                if (filters.cycle.contains("Active")) {
                    if (!t.isInCycle(cYear, cMonth)) continue
                } else if (!filters.cycle.equals(t.cycleLabel, ignoreCase = true)) {
                    continue
                }
            }
            if ("All Types" != filters.type && !filters.type.equals(t.type, ignoreCase = true)) continue
            if ("All Accounts" != filters.account && !filters.account.equals(t.account, ignoreCase = true)) continue
            if ("All Loan Accounts" != filters.loan && !filters.loan.equals(t.loans, ignoreCase = true)) continue
            if ("All Categories" != filters.category && !filters.category.equals(t.category, ignoreCase = true)) continue
            if ("All Years" != filters.year && filters.year != t.resolvedYear.toString()) continue
            if (filters.searchQuery.isNotEmpty() && !matchesSearchQuery(t, filters.searchQuery)) continue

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

        filtered.sortWith(Transaction.DATE_DESC_COMPARATOR)
        val remainder = db.currentCycle?.remainder ?: 30209.72
        return LedgerUiState(
            filteredTransactions = filtered,
            totalDebit = totalDebit,
            totalCredit = totalCredit,
            netInflow = totalCredit - totalDebit,
            cycleRemainder = remainder
        )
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
}
