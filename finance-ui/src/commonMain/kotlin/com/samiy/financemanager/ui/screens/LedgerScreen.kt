package com.samiy.financemanager.ui.screens
import com.samiy.financemanager.ui.icons.FinMngrIcons

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samiy.financemanager.ui.components.CardTone
import com.samiy.financemanager.ui.components.EmptyStatePanel
import com.samiy.financemanager.ui.components.EntityBadgeIcon
import com.samiy.financemanager.ui.components.FinMngrSearchField
import com.samiy.financemanager.ui.components.GlassCard
import com.samiy.financemanager.ui.components.PickerOption
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.PlatformLazyListScrollbar
import com.samiy.financemanager.ui.components.SearchablePickerField
import com.samiy.financemanager.ui.components.ShimmerPlaceholderCard
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.components.stableUniqueKeys
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiSnapshotBuilder
import com.samiy.financemanager.ui.model.UiTransaction
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import com.samiy.financemanager.ui.theme.LocalFinMngrUiPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LedgerScreen(
    snapshot: UiDatabaseSnapshot,
    privacyMasked: Boolean,
    isSyncing: Boolean = false,
    externalSearchQuery: String,
    searchFocusTrigger: Int = 0,
    requestedCycleFilter: String? = null,
    requestedSubCatFilter: String? = null,
    requestedSourceFilter: String? = null,
    requestedFilterTrigger: Int = 0,
    bottomPadding: Dp = 24.dp,
    onExternalSearchChange: (String) -> Unit,
    onOpenAddTx: () -> Unit,
    onOpenEditTx: (UiTransaction) -> Unit,
    onDeleteTxWithUndo: (UiTransaction) -> Unit,
    onInspectTx: (UiTransaction) -> Unit,
    onSortByDate: () -> Unit,
    onExportCsv: (headers: List<String>, rows: List<List<String>>) -> Unit,
    onDuplicateTx: ((UiTransaction) -> Unit)? = null,
    onSwipeDeleteTx: ((UiTransaction) -> Unit)? = null,
    onBatchDeleteTx: ((List<UiTransaction>) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }
    var cycleFilter by rememberSaveable { mutableStateOf("Active Cycle") }
    var typeFilter by rememberSaveable { mutableStateOf("All Types") }
    var sourceFilter by rememberSaveable { mutableStateOf("All Sources") }
    var subCatFilter by rememberSaveable { mutableStateOf("All Categories") }
    var dateRangePreset by rememberSaveable { mutableStateOf("ALL") }
    var selectedTx by remember { mutableStateOf<UiTransaction?>(null) }
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedBatchKeys by remember { mutableStateOf(setOf<String>()) }
    var confirmBatchDelete by remember { mutableStateOf(false) }
    var searchFocused by remember { mutableStateOf(false) }
    var keyboardScrollTrigger by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(searchFocusTrigger) {
        if (searchFocusTrigger > 0) {
            try { searchFocusRequester.requestFocus() } catch (_: Exception) {}
        }
    }

    LaunchedEffect(requestedFilterTrigger) {
        if (requestedFilterTrigger > 0) {
            if (requestedCycleFilter != null) cycleFilter = requestedCycleFilter
            if (requestedSubCatFilter != null) subCatFilter = requestedSubCatFilter
            typeFilter = "All Types"
            sourceFilter = requestedSourceFilter ?: "All Sources"
        }
    }

    val cycYear = snapshot.currentCycle.cycleYear
    val cycMonth = snapshot.currentCycle.cycleMonthNumber

    val cycleOptions = remember(snapshot.transactions, snapshot.currentCycle) {
        val unique = snapshot.transactions.mapNotNull { tx ->
            if (tx.cycleLabel.isNotBlank()) tx.cycleLabel else null
        }.distinct()
        listOf(
            PickerOption("Active Cycle", "Active Cycle (${snapshot.currentCycle.cycleMonth.ifBlank { "Now" }})"),
            PickerOption("All Cycles", "All Cycles")
        ) + unique.map { PickerOption(it, it) }
    }
    val typeOptions = remember {
        listOf(
            PickerOption("All Types", "All Types"),
            PickerOption("Expense", "Expense"),
            PickerOption("Income", "Income"),
            PickerOption("Do not Consider", "Transfer / Excluded")
        )
    }
    val sourceOptions = remember(snapshot.accounts, snapshot.loans, privacyMasked) {
        listOf(PickerOption("All Sources", "All Sources")) +
            snapshot.accounts.map { PickerOption(it.name, "${it.name} (${FinMngrFormat.formatCompactInr(it.currentBalance, privacyMasked)})") } +
            snapshot.loans.map { PickerOption(it.name, it.name) }
    }
    val subCatOptions = remember(snapshot.allSubCategories) {
        listOf(PickerOption("All Categories", "All Categories")) + snapshot.allSubCategories.map { PickerOption(it, it) }
    }

    val activeFilterCount = listOf(
        cycleFilter != "All Cycles",
        typeFilter != "All Types",
        sourceFilter != "All Sources",
        subCatFilter != "All Categories"
    ).count { it }

    var debouncedQuery by remember { mutableStateOf(externalSearchQuery) }
    LaunchedEffect(externalSearchQuery) {
        if (externalSearchQuery.isBlank()) {
            debouncedQuery = ""
        } else {
            delay(130)
            debouncedQuery = externalSearchQuery
        }
    }

    var filterResult by remember {
        mutableStateOf(
            UiSnapshotBuilder.filterLedgerTransactions(
                transactions = snapshot.transactions,
                query = debouncedQuery,
                cycleFilter = cycleFilter,
                typeFilter = typeFilter,
                sourceFilter = sourceFilter,
                subCatFilter = subCatFilter,
                cycYear = cycYear,
                cycMonth = cycMonth
            )
        )
    }
    var lastFilterKey by remember {
        mutableStateOf(
            listOf(snapshot.transactions, debouncedQuery, cycleFilter, typeFilter, sourceFilter, subCatFilter, cycYear, cycMonth)
        )
    }
    LaunchedEffect(snapshot.transactions, debouncedQuery, cycleFilter, typeFilter, sourceFilter, subCatFilter, cycYear, cycMonth) {
        val nextKey = listOf(snapshot.transactions, debouncedQuery, cycleFilter, typeFilter, sourceFilter, subCatFilter, cycYear, cycMonth)
        if (nextKey == lastFilterKey) return@LaunchedEffect
        lastFilterKey = nextKey
        filterResult = withContext(Dispatchers.Default) {
            UiSnapshotBuilder.filterLedgerTransactions(
                transactions = snapshot.transactions,
                query = debouncedQuery,
                cycleFilter = cycleFilter,
                typeFilter = typeFilter,
                sourceFilter = sourceFilter,
                subCatFilter = subCatFilter,
                cycYear = cycYear,
                cycMonth = cycMonth
            )
        }
    }

    val todayEpoch = remember { java.time.LocalDate.now().toEpochDay() }
    val filtered = remember(filterResult.transactions, dateRangePreset, todayEpoch) {
        when (dateRangePreset) {
            "TODAY" -> filterResult.transactions.filter { it.epochDay == todayEpoch }
            "7D" -> filterResult.transactions.filter { it.epochDay >= todayEpoch - 6L }
            "30D" -> filterResult.transactions.filter { it.epochDay >= todayEpoch - 29L }
            else -> filterResult.transactions
        }
    }
    val top3Categories = remember(filtered) {
        filtered
            .filter { it.effectiveAmount < -0.01 && !it.type.equals("Do not Consider", true) }
            .groupBy { it.subCategory.ifBlank { it.category.ifBlank { "General" } } }
            .mapValues { (_, list) -> list.sumOf { -it.effectiveAmount } }
            .entries
            .sortedByDescending { it.value }
            .take(3)
    }
    val filteredKeys = remember(filtered) {
        stableUniqueKeys(filtered) { "tx_${it.id}_${it.syncId}" }
    }
    val (groupedByDate, txFlatIndexByKey) = remember(filtered, filteredKeys) {
        val map = LinkedHashMap<String, MutableList<Pair<UiTransaction, String>>>()
        for (i in filtered.indices) {
            val tx = filtered[i]
            val key = filteredKeys[i]
            val dateLabel = tx.formattedDate.ifBlank { "Undated" }
            map.getOrPut(dateLabel) { ArrayList() }.add(tx to key)
        }
        val flatIdx = HashMap<String, Int>(filtered.size)
        var cursor = 0
        map.values.forEach { entries ->
            cursor += 1 // stickyHeader
            entries.forEach { (_, k) ->
                flatIdx[k] = cursor
                cursor += 1
            }
        }
        map.entries.toList() to flatIdx
    }
    LaunchedEffect(keyboardScrollTrigger) {
        if (keyboardScrollTrigger <= 0) return@LaunchedEffect
        val sel = selectedTx ?: return@LaunchedEffect
        val selIdx = filtered.indexOfFirst { it.id == sel.id && it.syncId == sel.syncId }
        val flatPos = if (selIdx >= 0) txFlatIndexByKey[filteredKeys[selIdx]] else null
        if (flatPos != null) {
            try { listState.animateScrollToItem(flatPos) } catch (_: Exception) {}
        }
    }
    val totalSpend = filterResult.totalSpend
    val totalCredits = filterResult.totalCredits
    val showLoadingSkeleton = isSyncing && snapshot.transactions.isEmpty()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown || searchFocused || filtered.isEmpty()) return@onPreviewKeyEvent false
                val curIdx = selectedTx?.let { sel ->
                    filtered.indexOfFirst { it.id == sel.id && it.syncId == sel.syncId }
                } ?: -1
                when (ev.key) {
                    Key.DirectionDown -> {
                        val nextIdx = (curIdx + 1).coerceIn(0, filtered.lastIndex)
                        selectedTx = filtered[nextIdx]
                        keyboardScrollTrigger += 1
                        true
                    }
                    Key.DirectionUp -> {
                        val prevIdx = if (curIdx <= 0) 0 else curIdx - 1
                        selectedTx = filtered[prevIdx]
                        keyboardScrollTrigger += 1
                        true
                    }
                    Key.Enter -> {
                        val target = selectedTx ?: filtered.firstOrNull()
                        if (target != null) {
                            onOpenEditTx(target)
                            true
                        } else false
                    }
                    Key.Delete -> {
                        val target = selectedTx ?: filtered.firstOrNull()
                        if (target != null) {
                            onDeleteTxWithUndo(target)
                            true
                        } else false
                    }
                    else -> false
                }
            }
    ) {
        val isMasterDetail = maxWidth >= 760.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (isMasterDetail) 24.dp else 16.dp,
                    top = if (isMasterDetail) 20.dp else 16.dp,
                    end = if (isMasterDetail) 24.dp else 16.dp
                )
        ) {
            if (isMasterDetail) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FinMngrSearchField(
                        query = externalSearchQuery,
                        onQueryChange = onExternalSearchChange,
                        placeholder = "Search ledger...",
                        modifier = Modifier.width(240.dp).focusRequester(searchFocusRequester),
                        onFocusChanged = { searchFocused = it }
                    )
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = p.bgCardSecondary,
                        modifier = Modifier.height(40.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxHeight().horizontalScroll(rememberScrollState()).padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("All Types" to "All", "Expense" to "Expense", "Income" to "Income", "Do not Consider" to "Transfer").forEach { (value, label) ->
                                val active = typeFilter == value
                                val activeText = when {
                                    value == "Expense" -> p.rose
                                    value == "Income" -> p.mint
                                    value == "Do not Consider" -> p.sky
                                    else -> p.textPrimary
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(if (active) p.bgPill else Color.Transparent)
                                        .clickable { typeFilter = value }
                                        .padding(horizontal = 13.dp)
                                ) {
                                    Text(
                                        text = label,
                                        color = if (active) activeText else p.textSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    if (cycleFilter != "All Cycles") {
                        PillChip("$cycleFilter ×", p.accentCyan, p.accentBg, minTouchHeight = 40.dp) { cycleFilter = "All Cycles" }
                    }
                    Spacer(Modifier.weight(1f))
                    PillChip(
                        label = "Filters${if (activeFilterCount > 0) " ($activeFilterCount)" else ""} ▾",
                        textColor = if (filtersExpanded || activeFilterCount > 0) p.accentCyan else p.textSecondary,
                        containerColor = if (filtersExpanded || activeFilterCount > 0) p.accentBg else p.bgCardSecondary,
                        minTouchHeight = 40.dp,
                        onClick = { filtersExpanded = !filtersExpanded }
                    )
                    PillChip(
                        label = "CSV",
                        textColor = p.textSecondary,
                        containerColor = p.bgCardSecondary,
                        minTouchHeight = 40.dp,
                        onClick = {
                            val headers = listOf("ID", "Date", "Type", "SubCategory", "Source", "Amount", "Description")
                            val rows = filtered.map { tx ->
                                listOf(
                                    tx.id.toString(),
                                    tx.formattedDate,
                                    tx.type,
                                    tx.subCategory,
                                    tx.displaySource,
                                    tx.effectiveAmount.toString(),
                                    tx.description
                                )
                            }
                            onExportCsv(headers, rows)
                        }
                    )
                    PillChip(
                        label = if (selectionMode) "Done (${selectedBatchKeys.size})" else "Select",
                        textColor = if (selectionMode) p.onColor(p.accentCyan) else p.textSecondary,
                        containerColor = if (selectionMode) p.accentCyan else p.bgCardSecondary,
                        minTouchHeight = 40.dp,
                        onClick = {
                            selectionMode = !selectionMode
                            confirmBatchDelete = false
                            if (!selectionMode) selectedBatchKeys = emptySet()
                        }
                    )
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    FinMngrSearchField(
                        query = externalSearchQuery,
                        onQueryChange = onExternalSearchChange,
                        placeholder = "Search ledger...",
                        modifier = Modifier.weight(1f).focusRequester(searchFocusRequester),
                        onFocusChanged = { searchFocused = it }
                    )
                    PillChip(
                        label = if (activeFilterCount > 0) "Filter ($activeFilterCount)" else "Filter",
                        textColor = if (filtersExpanded || activeFilterCount > 0) p.accentCyan else p.textSecondary,
                        containerColor = if (filtersExpanded || activeFilterCount > 0) p.accentBg else p.bgCardSecondary,
                        minTouchHeight = 40.dp,
                        onClick = { filtersExpanded = !filtersExpanded }
                    )
                    PillChip(
                        label = if (selectionMode) "Done (${selectedBatchKeys.size})" else "Select",
                        textColor = if (selectionMode) p.onColor(p.accentCyan) else p.textSecondary,
                        containerColor = if (selectionMode) p.accentCyan else p.bgCardSecondary,
                        minTouchHeight = 40.dp,
                        onClick = {
                            selectionMode = !selectionMode
                            confirmBatchDelete = false
                            if (!selectionMode) selectedBatchKeys = emptySet()
                        }
                    )
                }
                Spacer(Modifier.height(7.dp))
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = p.bgCardSecondary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        listOf("All Types" to "All", "Expense" to "Expense", "Income" to "Income", "Do not Consider" to "Transfer").forEach { (value, label) ->
                            val active = typeFilter == value
                            val activeText = when {
                                value == "Expense" -> p.rose
                                value == "Income" -> p.mint
                                value == "Do not Consider" -> p.sky
                                else -> p.textPrimary
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(if (active) p.bgPill else Color.Transparent)
                                    .clickable { typeFilter = value }
                                    .padding(horizontal = 6.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (active) activeText else p.textSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                if (cycleFilter != "All Cycles") {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PillChip("$cycleFilter ×", p.accentCyan, p.accentBg) { cycleFilter = "All Cycles" }
                        Spacer(Modifier.weight(1f))
                        PillChip(
                            label = "CSV",
                            textColor = p.textSecondary,
                            containerColor = p.bgCardSecondary,
                            onClick = {
                                val headers = listOf("ID", "Date", "Type", "SubCategory", "Source", "Amount", "Description")
                                val rows = filtered.map { tx ->
                                    listOf(
                                        tx.id.toString(),
                                        tx.formattedDate,
                                        tx.type,
                                        tx.subCategory,
                                        tx.displaySource,
                                        tx.effectiveAmount.toString(),
                                        tx.description
                                    )
                                }
                                onExportCsv(headers, rows)
                            }
                        )
                    }
                }
            }

            if (selectionMode) {
                Spacer(Modifier.height(8.dp))
                val selectedTxs = remember(filtered, filteredKeys, selectedBatchKeys) {
                    filtered.filterIndexed { idx, _ -> filteredKeys[idx] in selectedBatchKeys }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = p.accentBg,
                    border = BorderStroke(1.dp, p.accentCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FlowRow(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PillChip(
                            label = "${selectedTxs.size} selected",
                            textColor = p.accentCyan,
                            containerColor = p.bgCard,
                            borderColor = p.accentCyan.copy(alpha = 0.4f)
                        )
                        PillChip(
                            label = "All (${filtered.size})",
                            textColor = p.sky,
                            containerColor = p.blueBg,
                            onClick = { selectedBatchKeys = filteredKeys.toSet(); confirmBatchDelete = false }
                        )
                        if (selectedTxs.isNotEmpty()) {
                            PillChip(
                                label = "Clear",
                                textColor = p.textSecondary,
                                containerColor = p.bgPill,
                                onClick = { selectedBatchKeys = emptySet(); confirmBatchDelete = false }
                            )
                            PillChip(
                                label = "CSV (${selectedTxs.size})",
                                textColor = p.mint,
                                containerColor = p.greenBg,
                                onClick = {
                                    val headers = listOf("ID", "Date", "Type", "SubCategory", "Source", "Amount", "Description")
                                    val rows = selectedTxs.map { tx ->
                                        listOf(
                                            tx.id.toString(),
                                            tx.formattedDate,
                                            tx.type,
                                            tx.subCategory,
                                            tx.displaySource,
                                            tx.effectiveAmount.toString(),
                                            tx.description
                                        )
                                    }
                                    onExportCsv(headers, rows)
                                }
                            )
                            if (!confirmBatchDelete) {
                                PillChip(
                                    label = "Delete (${selectedTxs.size})",
                                    textColor = p.rose,
                                    containerColor = p.redBg,
                                    borderColor = p.rose.copy(alpha = 0.5f),
                                    onClick = { confirmBatchDelete = true }
                                )
                            } else {
                                PillChip(
                                    label = "Confirm Delete ${selectedTxs.size}",
                                    textColor = p.onColor(p.rose),
                                    containerColor = p.rose,
                                    borderColor = p.rose,
                                    onClick = {
                                        (onBatchDeleteTx ?: { list -> list.forEach(onDeleteTxWithUndo) })(selectedTxs)
                                        selectedBatchKeys = emptySet()
                                        confirmBatchDelete = false
                                        selectionMode = false
                                    }
                                )
                                PillChip(
                                    label = "Keep",
                                    textColor = p.textSecondary,
                                    containerColor = p.bgPill,
                                    onClick = { confirmBatchDelete = false }
                                )
                            }
                        }
                    }
                }
            }

            val extraFiltersActive = typeFilter != "All Types" || sourceFilter != "All Sources" || subCatFilter != "All Categories" || dateRangePreset != "ALL"
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("ALL" to "All Dates", "TODAY" to "Today", "7D" to "7D", "30D" to "30D").forEach { (key, label) ->
                    val active = dateRangePreset == key
                    PillChip(
                        label = label,
                        textColor = if (active) p.onColor(p.sky) else p.textSecondary,
                        containerColor = if (active) p.sky else p.bgCardSecondary,
                        minTouchHeight = 28.dp,
                        onClick = { dateRangePreset = if (active && key != "ALL") "ALL" else key }
                    )
                }
                top3Categories.forEach { (cat, sumAmt) ->
                    val active = subCatFilter.equals(cat, true)
                    PillChip(
                        label = "$cat ${FinMngrFormat.formatCompactInr(sumAmt, privacyMasked)}",
                        textColor = if (active) p.onColor(p.violet) else p.violet,
                        containerColor = if (active) p.violet else p.purpleBg.copy(alpha = if (p.isDark) 0.72f else 0.90f),
                        minTouchHeight = 28.dp,
                        onClick = { subCatFilter = if (active) "All Categories" else cat }
                    )
                }
            }
            if (extraFiltersActive) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (dateRangePreset != "ALL") {
                        PillChip("$dateRangePreset ×", p.sky, p.blueBg) { dateRangePreset = "ALL" }
                    }
                    if (typeFilter != "All Types") {
                        val prettyType = if (typeFilter == "Do not Consider") "Transfer" else typeFilter
                        PillChip("$prettyType ×", p.sky, p.blueBg) { typeFilter = "All Types" }
                    }
                    if (sourceFilter != "All Sources") {
                        PillChip("$sourceFilter ×", p.amber, p.amberBg) { sourceFilter = "All Sources" }
                    }
                    if (subCatFilter != "All Categories") {
                        PillChip("$subCatFilter ×", p.violet, p.purpleBg) { subCatFilter = "All Categories" }
                    }
                }
            }

            AnimatedVisibility(visible = filtersExpanded) {
                GlassCard(modifier = Modifier.padding(top = 8.dp), contentPadding = 12.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SearchablePickerField("Cycle", cycleFilter, cycleOptions, onSelected = { cycleFilter = it }, modifier = Modifier.weight(1f))
                            SearchablePickerField("Type", typeFilter, typeOptions, onSelected = { typeFilter = it }, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SearchablePickerField("Account / Loan", sourceFilter, sourceOptions, onSelected = { sourceFilter = it }, modifier = Modifier.weight(1f))
                            SearchablePickerField("Sub-Category", subCatFilter, subCatOptions, onSelected = { subCatFilter = it }, modifier = Modifier.weight(1f))
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(onClick = onSortByDate, shape = RoundedCornerShape(100.dp)) {
                                Icon(FinMngrIcons.SwapVert, null, tint = p.sky, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Sort Sheet", color = p.textPrimary, fontSize = 11.5.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    val headers = listOf("ID", "Date", "Type", "SubCategory", "Source", "Amount", "Description")
                                    val rows = filtered.map { tx ->
                                        listOf(
                                            tx.id.toString(),
                                            tx.formattedDate,
                                            tx.type,
                                            tx.subCategory,
                                            tx.displaySource,
                                            tx.effectiveAmount.toString(),
                                            tx.description
                                        )
                                    }
                                    onExportCsv(headers, rows)
                                },
                                shape = RoundedCornerShape(100.dp)
                            ) {
                                Icon(FinMngrIcons.Download, null, tint = p.mint, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("CSV", color = p.textPrimary, fontSize = 11.5.sp)
                            }
                            PillChip("Reset All", p.rose, p.redBg) {
                                dateRangePreset = "ALL"
                                cycleFilter = "All Cycles"
                                typeFilter = "All Types"
                                sourceFilter = "All Sources"
                                subCatFilter = "All Categories"
                                onExternalSearchChange("")
                            }
                        }
                    }
                }
            }

            val netFiltered = totalCredits - totalSpend
            val summaryStrip: @Composable () -> Unit = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SummaryMiniWell(
                        label = "ENTRIES",
                        value = "${filtered.size}",
                        valueColor = p.violet,
                        bgColor = p.purpleBg.copy(alpha = if (p.isDark) 0.72f else 0.90f),
                        modifier = Modifier.weight(0.95f).clip(RoundedCornerShape(14.dp)).padding(vertical = 8.dp, horizontal = 4.dp)
                    )
                    SummaryMiniWell(
                        label = "SPENT",
                        value = FinMngrFormat.formatCompactInr(totalSpend, privacyMasked),
                        valueColor = p.rose,
                        bgColor = p.redBg.copy(alpha = if (p.isDark) 0.72f else 0.90f),
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).padding(vertical = 8.dp, horizontal = 4.dp)
                    )
                    SummaryMiniWell(
                        label = "EARNED",
                        value = FinMngrFormat.formatCompactInr(totalCredits, privacyMasked),
                        valueColor = p.mint,
                        bgColor = p.greenBg.copy(alpha = if (p.isDark) 0.72f else 0.90f),
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).padding(vertical = 8.dp, horizontal = 4.dp)
                    )
                    SummaryMiniWell(
                        label = "NET",
                        value = "${if (netFiltered >= 0) "+" else ""}${FinMngrFormat.formatCompactInr(netFiltered, privacyMasked)}",
                        valueColor = if (netFiltered >= 0) p.sky else p.rose,
                        bgColor = (if (netFiltered >= 0) p.blueBg else p.redBg).copy(alpha = if (p.isDark) 0.72f else 0.90f),
                        modifier = Modifier.weight(1.05f).clip(RoundedCornerShape(14.dp)).padding(vertical = 8.dp, horizontal = 4.dp)
                    )
                }
            }

            val uiPrefs = LocalFinMngrUiPrefs.current
            if (!isMasterDetail) {
                summaryStrip()
                if (!uiPrefs.ledgerSwipeHintDismissed && filtered.isNotEmpty() && !selectionMode) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = p.purpleBg.copy(alpha = if (p.isDark) 0.72f else 0.90f),
                        border = BorderStroke(0.75.dp, p.violet.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(FinMngrIcons.SwapHoriz, null, tint = p.violet, modifier = Modifier.size(14.dp))
                                Text(
                                    "Tip: swipe a row right to Repeat, left to Delete",
                                    color = p.textPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { uiPrefs.dismissLedgerSwipeHint() },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(FinMngrIcons.Close, "Dismiss tip", tint = p.textSecondary, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            } else {
                Spacer(Modifier.height(12.dp))
            }

            val listScope = rememberCoroutineScope()
            val showScrollTop by remember { derivedStateOf { listState.firstVisibleItemIndex > 4 } }
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (isMasterDetail) {
                        summaryStrip()
                        Spacer(Modifier.height(10.dp))
                    }
                    Box(modifier = Modifier.fillMaxSize()) {
                    if (showLoadingSkeleton) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            repeat(4) { ShimmerPlaceholderCard() }
                        }
                    } else if (filtered.isEmpty()) {
                        EmptyStatePanel(
                            icon = FinMngrIcons.FilterList,
                            title = "No Matching Transactions",
                            subtitle = "Try resetting active filters or add a new entry.",
                            primaryLabel = "+ Add Transaction",
                            onPrimaryClick = onOpenAddTx,
                            secondaryLabel = "Reset Filters",
                            onSecondaryClick = {
                                cycleFilter = "All Cycles"
                                typeFilter = "All Types"
                                sourceFilter = "All Sources"
                                subCatFilter = "All Categories"
                                onExternalSearchChange("")
                            }
                        )
                    } else {
                        val todayIst = remember { java.time.LocalDate.now() }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(end = 10.dp, bottom = bottomPadding),
                            verticalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            groupedByDate.forEach { (dateLabel, dateEntries) ->
                                stickyHeader(key = "hdr_$dateLabel", contentType = "date_hdr") {
                                    val dayNet = dateEntries
                                        .filterNot { (tx, _) -> tx.type.trim().equals("Do not Consider", ignoreCase = true) }
                                        .sumOf { (tx, _) -> tx.effectiveAmount }
                                    val prettyDate = remember(dateLabel, todayIst) {
                                        UiSnapshotBuilder.humanDateHeading(dateLabel, todayIst)
                                    }
                                    val netColor = if (dayNet > 0.01) p.mint else if (dayNet < -0.01) p.rose else p.textMuted
                                    val netBg = if (dayNet > 0.01) p.greenBg else if (dayNet < -0.01) p.redBg else p.bgPill
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        p.bgCanvas.copy(alpha = 0.94f),
                                                        p.bgCanvas.copy(alpha = 0.72f),
                                                        Color.Transparent
                                                    )
                                                )
                                            )
                                            .padding(
                                                top = 10.dp,
                                                bottom = 6.dp,
                                                start = 2.dp,
                                                end = if (isMasterDetail) 12.dp else 4.dp
                                            ),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(100.dp),
                                            color = p.bgCardSecondary,
                                            border = BorderStroke(0.7.dp, p.border)
                                        ) {
                                            Text(
                                                text = "$prettyDate · ${dateEntries.size} ${if (dateEntries.size == 1) "entry" else "entries"}",
                                                color = p.textPrimary,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        PillChip(
                                            label = (if (dayNet > 0.01) "+" else "") + FinMngrFormat.formatCompactInr(dayNet, privacyMasked),
                                            textColor = netColor,
                                            containerColor = netBg,
                                            minTouchHeight = 22.dp
                                        )
                                    }
                                }
                                itemsIndexed(
                                    items = dateEntries,
                                    key = { _, (_, k) -> k },
                                    contentType = { _, _ -> "tx_row" }
                                ) { entryIdx, (tx, rowKey) ->
                                    val isFirst = entryIdx == 0
                                    val isLast = entryIdx == dateEntries.lastIndex
                                    val rowShape = RoundedCornerShape(
                                        topStart = if (isFirst) 16.dp else 4.dp,
                                        topEnd = if (isFirst) 16.dp else 4.dp,
                                        bottomStart = if (isLast) 16.dp else 4.dp,
                                        bottomEnd = if (isLast) 16.dp else 4.dp
                                    )
                                    val isSel = isMasterDetail && selectedTx?.id == tx.id && selectedTx?.syncId == tx.syncId
                                    val isChecked = rowKey in selectedBatchKeys
                                    val toggleBatchSelect = {
                                        confirmBatchDelete = false
                                        selectedBatchKeys = if (isChecked) selectedBatchKeys - rowKey else selectedBatchKeys + rowKey
                                    }
                                    if (selectionMode) {
                                        TransactionLedgerRow(
                                            tx = tx,
                                            privacyMasked = privacyMasked,
                                            highlighted = isSel || isChecked,
                                            compactActions = !isMasterDetail,
                                            selectionMode = true,
                                            selectedForBatch = isChecked,
                                            shape = rowShape,
                                            searchQuery = debouncedQuery,
                                            onToggleSelect = toggleBatchSelect,
                                            onClick = toggleBatchSelect,
                                            onEdit = { onOpenEditTx(tx) },
                                            onDelete = { onDeleteTxWithUndo(tx) },
                                            onDuplicate = onDuplicateTx?.let { dup -> { dup(tx) } }
                                        )
                                    } else {
                                        val dismissState = rememberSwipeToDismissBoxState()
                                        val swipeHaptic = LocalHapticFeedback.current
                                        SwipeToDismissBox(
                                            state = dismissState,
                                            modifier = Modifier.animateItem(),
                                            enableDismissFromStartToEnd = onDuplicateTx != null,
                                            enableDismissFromEndToStart = true,
                                            onDismiss = { direction ->
                                                when (direction) {
                                                    SwipeToDismissBoxValue.EndToStart -> {
                                                        swipeHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        (onSwipeDeleteTx ?: onDeleteTxWithUndo)(tx)
                                                    }
                                                    SwipeToDismissBoxValue.StartToEnd -> {
                                                        swipeHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onDuplicateTx?.invoke(tx)
                                                    }
                                                    SwipeToDismissBoxValue.Settled -> Unit
                                                }
                                                listScope.launch { dismissState.snapTo(SwipeToDismissBoxValue.Settled) }
                                            },
                                            backgroundContent = {
                                                val dir = dismissState.dismissDirection
                                                if (dir != SwipeToDismissBoxValue.Settled) {
                                                    val isRepeatSwipe = dir == SwipeToDismissBoxValue.StartToEnd
                                                    val bgColor = if (isRepeatSwipe) p.accentBg else p.redBg
                                                    val fgColor = if (isRepeatSwipe) p.accentCyan else p.rose
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .clip(rowShape)
                                                            .background(bgColor)
                                                            .padding(horizontal = 18.dp),
                                                        contentAlignment = if (isRepeatSwipe) Alignment.CenterStart else Alignment.CenterEnd
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = if (isRepeatSwipe) FinMngrIcons.Repeat else FinMngrIcons.DeleteOutline,
                                                                contentDescription = null,
                                                                tint = fgColor,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                            Text(
                                                                text = if (isRepeatSwipe) "Repeat Today" else "Delete",
                                                                color = fgColor,
                                                                fontSize = 12.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        ) {
                                            TransactionLedgerRow(
                                                tx = tx,
                                                privacyMasked = privacyMasked,
                                                highlighted = isSel,
                                                compactActions = !isMasterDetail,
                                                shape = rowShape,
                                                searchQuery = debouncedQuery,
                                                onClick = {
                                                    selectedTx = tx
                                                    if (!isMasterDetail) onInspectTx(tx)
                                                },
                                                onEdit = { onOpenEditTx(tx) },
                                                onDelete = { onDeleteTxWithUndo(tx) },
                                                onDuplicate = onDuplicateTx?.let { dup -> { dup(tx) } }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        PlatformLazyListScrollbar(listState)
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showScrollTop,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 10.dp, bottom = bottomPadding + 6.dp)
                        ) {
                            PillChip(
                                label = "↑ Top",
                                textColor = p.onAccent,
                                containerColor = p.accentCyan,
                                borderColor = p.accentCyan,
                                onClick = {
                                    listScope.launch { listState.animateScrollToItem(0) }
                                }
                            )
                        }
                    }
                }
                }

                if (isMasterDetail) {
                    Box(modifier = Modifier.width(370.dp).fillMaxHeight()) {
                        val activeTx = selectedTx ?: filtered.firstOrNull()
                        if (activeTx == null) {
                            EmptyStatePanel(
                                icon = FinMngrIcons.ReceiptLong,
                                title = "Select a Transaction",
                                subtitle = "Click any row on the left to inspect or edit."
                            )
                        } else {
                            LedgerInspectorPane(
                                tx = activeTx,
                                privacyMasked = privacyMasked,
                                onEdit = { onOpenEditTx(activeTx) },
                                onDelete = { onDeleteTxWithUndo(activeTx) },
                                onDuplicate = onDuplicateTx?.let { dup -> { dup(activeTx) } }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMiniWell(
    label: String,
    value: String,
    valueColor: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = p.textMuted,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.55.sp,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        TnumText(value, color = valueColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

