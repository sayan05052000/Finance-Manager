package com.samiy.financemanager.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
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
    var selectedTx by remember { mutableStateOf<UiTransaction?>(null) }
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedBatchKeys by remember { mutableStateOf(setOf<String>()) }
    var confirmBatchDelete by remember { mutableStateOf(false) }
    var keyboardScrollTrigger by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(searchFocusTrigger) {
        if (searchFocusTrigger > 0) {
            runCatching { searchFocusRequester.requestFocus() }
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
        listOf("All Types", "Expense", "Income", "Do not Consider").map { PickerOption(it, it) }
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

    val filtered = filterResult.transactions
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
            runCatching { listState.animateScrollToItem(flatPos) }
        }
    }
    val totalSpend = filterResult.totalSpend
    val totalCredits = filterResult.totalCredits
    val showLoadingSkeleton = isSyncing && snapshot.transactions.isEmpty()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown || filtered.isEmpty()) return@onPreviewKeyEvent false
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

        Column(modifier = Modifier.fillMaxSize().padding(start = 16.dp, top = 16.dp, end = 16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FinMngrSearchField(
                    query = externalSearchQuery,
                    onQueryChange = onExternalSearchChange,
                    placeholder = "Search ledger...",
                    modifier = Modifier.weight(1f).focusRequester(searchFocusRequester)
                )
                PillChip(
                    label = "Filters${if (activeFilterCount > 0) " ($activeFilterCount)" else ""} ▾",
                    textColor = if (filtersExpanded || activeFilterCount > 0) p.accentCyan else p.textSecondary,
                    containerColor = if (filtersExpanded || activeFilterCount > 0) p.accentBg else p.bgPill,
                    borderColor = if (filtersExpanded) p.accentCyan else p.border,
                    onClick = { filtersExpanded = !filtersExpanded }
                )
                Button(
                    onClick = onOpenAddTx,
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Add, "Add Transaction", tint = p.onAccent)
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("All Types" to "All", "Expense" to "Expense", "Income" to "Income", "Do not Consider" to "Transfer").forEach { (value, label) ->
                    val active = typeFilter == value
                    val color = when {
                        !active -> p.textSecondary
                        value == "Expense" -> p.rose
                        value == "Income" -> p.mint
                        value == "Do not Consider" -> p.sky
                        else -> p.accentCyan
                    }
                    val bg = when {
                        !active -> p.bgPill
                        value == "Expense" -> p.redBg
                        value == "Income" -> p.greenBg
                        value == "Do not Consider" -> p.blueBg
                        else -> p.accentBg
                    }
                    PillChip(
                        label = label,
                        textColor = color,
                        containerColor = bg,
                        borderColor = if (active) color else p.border,
                        onClick = { typeFilter = value }
                    )
                }
                PillChip(
                    label = if (selectionMode) "Done (${selectedBatchKeys.size})" else "Select",
                    textColor = if (selectionMode) p.onAccent else p.textSecondary,
                    containerColor = if (selectionMode) p.accentCyan else p.bgPill,
                    borderColor = if (selectionMode) p.accentCyan else p.border,
                    onClick = {
                        selectionMode = !selectionMode
                        confirmBatchDelete = false
                        if (!selectionMode) selectedBatchKeys = emptySet()
                    }
                )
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
                                    textColor = Color.White,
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

            if (activeFilterCount > 0) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (cycleFilter != "All Cycles") {
                        PillChip("$cycleFilter ×", p.accentCyan, p.greenBg) { cycleFilter = "All Cycles" }
                    }
                    if (typeFilter != "All Types") {
                        PillChip("$typeFilter ×", p.sky, p.blueBg) { typeFilter = "All Types" }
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
                                Icon(Icons.Rounded.SwapVert, null, tint = p.sky, modifier = Modifier.size(16.dp))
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
                                Icon(Icons.Rounded.Download, null, tint = p.mint, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("CSV", color = p.textPrimary, fontSize = 11.5.sp)
                            }
                            PillChip("Reset All", p.rose, p.redBg) {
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

            Spacer(Modifier.height(8.dp))
            val netFiltered = totalCredits - totalSpend
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = p.bgCard,
                border = BorderStroke(1.dp, p.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${filtered.size} txs", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    TnumText("Exp: ${FinMngrFormat.formatInr(totalSpend, privacyMasked, 0)}", p.rose, 11.5.sp)
                    TnumText("In: ${FinMngrFormat.formatInr(totalCredits, privacyMasked, 0)}", p.mint, 11.5.sp)
                    TnumText(
                        "Net: ${if (netFiltered >= 0) "+" else ""}${FinMngrFormat.formatCompactInr(netFiltered, privacyMasked)}",
                        if (netFiltered >= 0) p.accentCyan else p.amber,
                        11.5.sp
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            val listScope = rememberCoroutineScope()
            val showScrollTop by remember { derivedStateOf { listState.firstVisibleItemIndex > 4 } }
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.weight(1.25f).fillMaxHeight()) {
                    if (showLoadingSkeleton) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            repeat(4) { ShimmerPlaceholderCard() }
                        }
                    } else if (filtered.isEmpty()) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.FilterList,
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
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = bottomPadding),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            groupedByDate.forEach { (dateLabel, dateEntries) ->
                                stickyHeader(key = "hdr_$dateLabel", contentType = "date_hdr") {
                                    val dayNet = dateEntries.sumOf { (tx, _) -> tx.effectiveAmount }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(p.bgCanvas.copy(alpha = 0.94f))
                                            .padding(vertical = 4.dp, horizontal = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "$dateLabel • ${dateEntries.size} tx",
                                            color = p.textSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        TnumText(
                                            text = (if (dayNet > 0) "+" else "") + FinMngrFormat.formatInr(dayNet, privacyMasked, 0),
                                            color = if (dayNet > 0) p.mint else if (dayNet < 0) p.rose else p.textMuted,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                itemsIndexed(
                                    items = dateEntries,
                                    key = { _, (_, k) -> k },
                                    contentType = { _, _ -> "tx_row" }
                                ) { _, (tx, rowKey) ->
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
                                            selectionMode = true,
                                            selectedForBatch = isChecked,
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
                                                            .clip(RoundedCornerShape(18.dp))
                                                            .background(bgColor)
                                                            .padding(horizontal = 18.dp),
                                                        contentAlignment = if (isRepeatSwipe) Alignment.CenterStart else Alignment.CenterEnd
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = if (isRepeatSwipe) Icons.Rounded.Repeat else Icons.Rounded.DeleteOutline,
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

                if (isMasterDetail) {
                    Box(modifier = Modifier.weight(0.95f).fillMaxHeight()) {
                        val activeTx = selectedTx ?: filtered.firstOrNull()
                        if (activeTx == null) {
                            EmptyStatePanel(
                                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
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
private fun TransactionLedgerRow(
    tx: UiTransaction,
    privacyMasked: Boolean,
    highlighted: Boolean,
    selectionMode: Boolean = false,
    selectedForBatch: Boolean = false,
    onToggleSelect: () -> Unit = {},
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: (() -> Unit)? = null
) {
    val p = FinMngrThemeTokens.palette
    val amt = tx.effectiveAmount
    val (amtColor, badgeBg, icon) = when {
        tx.isBalancingOut -> Triple(p.sky, p.blueBg, Icons.Rounded.SwapHoriz)
        amt > 0 -> Triple(p.mint, p.greenBg, Icons.Rounded.ArrowDownward)
        tx.isExpense -> Triple(p.rose, p.redBg, Icons.Rounded.ArrowUpward)
        else -> Triple(p.textSecondary, p.bgPill, Icons.Rounded.SwapHoriz)
    }
    GlassCard(
        modifier = modifier,
        tone = if (highlighted) CardTone.SKY else CardTone.NEUTRAL,
        contentPadding = 12.dp,
        onClick = onClick
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (selectionMode) {
                Checkbox(
                    checked = selectedForBatch,
                    onCheckedChange = { onToggleSelect() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = p.accentCyan,
                        uncheckedColor = p.textMuted,
                        checkmarkColor = p.onAccent
                    )
                )
                Spacer(Modifier.width(4.dp))
            }
            EntityBadgeIcon(icon = icon, tint = amtColor, containerColor = badgeBg, size = 34.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        tx.subCategory.ifBlank { tx.type },
                        color = p.textPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (tx.syncState == "DIRTY") {
                        PillChip("Pending", p.amber, p.amberBg)
                    }
                }
                Text(
                    "${tx.formattedDate} • ${tx.displaySource}" +
                        tx.displayDestination.takeIf { it.isNotBlank() }?.let { " → $it" }.orEmpty(),
                    color = p.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (tx.description.isNotBlank()) {
                    Text(tx.description, color = p.textMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(6.dp))
            Column(horizontalAlignment = Alignment.End) {
                TnumText(
                    text = (if (amt > 0) "+" else "") + FinMngrFormat.formatInr(amt, privacyMasked),
                    color = amtColor,
                    fontSize = 13.5.sp
                )
                Row {
                    if (onDuplicate != null) {
                        IconButton(onClick = onDuplicate, modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))) {
                            Icon(Icons.Rounded.Repeat, "Repeat", tint = p.accentCyan, modifier = Modifier.size(17.dp))
                        }
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))) {
                        Icon(Icons.Rounded.Edit, "Edit", tint = p.sky, modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))) {
                        Icon(Icons.Rounded.DeleteOutline, "Delete", tint = p.rose, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerInspectorPane(
    tx: UiTransaction,
    privacyMasked: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: (() -> Unit)? = null
) {
    val p = FinMngrThemeTokens.palette
    val amt = tx.effectiveAmount
    GlassCard(tone = CardTone.VIOLET, contentPadding = 18.dp, modifier = Modifier.fillMaxWidth()) {
        Text("Transaction Inspector", color = p.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(tx.subCategory.ifBlank { tx.type }, color = p.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(4.dp))
        TnumText(
            (if (amt > 0) "+" else "") + FinMngrFormat.formatInr(amt, privacyMasked),
            color = if (amt >= 0) p.mint else p.rose,
            fontSize = 22.sp
        )
        Spacer(Modifier.height(14.dp))
        InspectorLine("Date", "${tx.formattedDate} (${tx.cycleLabel})")
        InspectorLine("Type", if (tx.isBalancingOut) "${tx.type} (Balancing Out)" else tx.type)
        InspectorLine("Source", tx.displaySource)
        if (tx.displayDestination.isNotBlank()) {
            InspectorLine("Destination", tx.displayDestination)
            InspectorLine("Destination Type", "Do not Consider")
            InspectorLine("Destination Amount", FinMngrFormat.formatInr(-amt, privacyMasked))
        }
        InspectorLine("Running Balance", FinMngrFormat.formatInr(tx.remainder, privacyMasked))
        if (tx.taggedCreditCard.isNotBlank()) {
            InspectorLine("Credit Card Offset", "${tx.taggedCreditCard} (${if (tx.isEffectingUnbilled) "Unbilled" else "Billed"})")
        }
        if (tx.destinationTaggedCreditCard.isNotBlank()) {
            InspectorLine(
                "Destination Card Offset",
                "${tx.destinationTaggedCreditCard} (${if (tx.destinationIsEffectingUnbilled) "Unbilled" else "Billed"})"
            )
        }
        if (tx.description.isNotBlank()) {
            InspectorLine("Notes", tx.description)
        }
        InspectorLine("Row / Sync", "#${tx.id} • ${tx.syncState}")
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onEdit,
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(containerColor = p.sky),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Edit, null, tint = Color.Black)
                Spacer(Modifier.width(4.dp))
                Text("Edit", color = Color.Black, fontWeight = FontWeight.Bold)
            }
            if (onDuplicate != null) {
                OutlinedButton(
                    onClick = onDuplicate,
                    shape = RoundedCornerShape(100.dp),
                    border = BorderStroke(1.dp, p.accentCyan)
                ) {
                    Icon(Icons.Rounded.Repeat, null, tint = p.accentCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Repeat", color = p.accentCyan, fontWeight = FontWeight.Bold)
                }
            }
            OutlinedButton(
                onClick = onDelete,
                shape = RoundedCornerShape(100.dp),
                border = BorderStroke(1.dp, p.rose),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.DeleteOutline, null, tint = p.rose)
                Spacer(Modifier.width(4.dp))
                Text("Delete", color = p.rose, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun InspectorLine(label: String, value: String) {
    val p = FinMngrThemeTokens.palette
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = p.textMuted, fontSize = 12.sp)
        Text(value, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 12.dp))
    }
}
