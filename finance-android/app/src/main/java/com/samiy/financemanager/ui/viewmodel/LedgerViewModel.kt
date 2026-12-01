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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LedgerViewModel @Inject constructor(
    private val repository: FinanceRepository,
    transactionDao: TransactionDao,
    private val pendingMutationDao: PendingMutationDao
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _pendingSyncCount = MutableStateFlow(0)
    val pendingSyncCount: StateFlow<Int> = _pendingSyncCount.asStateFlow()

    val databaseFlow: StateFlow<FinanceDatabase?> = repository.getDatabaseFlow()

    val cachedTransactions: StateFlow<List<Transaction>> = transactionDao.observeAll()
        .map { entities -> entities.map { it.toModel() } }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun refreshPendingCount() {
        viewModelScope.launch(Dispatchers.IO) {
            _pendingSyncCount.value = pendingMutationDao.countSync()
        }
    }
}
