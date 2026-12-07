package com.samiy.financemanager.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.samiy.financemanager.ui.model.LedgerFilterResult
import com.samiy.financemanager.ui.model.UiSnapshotBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiTransaction
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LedgerScreen(
    snapshot: UiDatabaseSnapshot,
    privacyMasked: Boolean,
    externalSearchQuery: String,
    bottomPadding: Dp = 24.dp,
    onExternalSearchChange: (String) -> Unit,
    onOpenAddTx: () -> Unit,
    onOpenEditTx: (UiTransaction) -> Unit,
    onDeleteTxWithUndo: (UiTransaction) -> Unit,
    onInspectTx: (UiTransaction) -> Unit,
    onSortByDate: () -> Unit,
    onExportCsv: (headers: List<String>, rows: List<List<String>>) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    var filtersExpanded by remember { mutableStateOf(false) }
    var cycleFilter by remember { mutableStateOf("Active Cycle") }
    var typeFilter by remember { mutableStateOf("All Types") }
    var sourceFilter by remember { mutableStateOf("All Sources") }
    var subCatFilter by remember { mutableStateOf("All Categories") }
    var selectedTx by remember { mutableStateOf<UiTransaction?>(null) }
    val listState = rememberLazyListState()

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
                query = externalSearchQuery,
                cycleFilter = cycleFilter,
                typeFilter = typeFilter,
                sourceFilter = sourceFilter,
                subCatFilter = subCatFilter,
                cycYear = cycYear,
                cycMonth = cycMonth
            )
        )
    }
    LaunchedEffect(snapshot.transactions, debouncedQuery, cycleFilter, typeFilter, sourceFilter, subCatFilter, cycYear, cycMonth) {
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
    val totalSpend = filterResult.totalSpend
    val totalCredits = filterResult.totalCredits

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isMasterDetail = maxWidth >= 760.dp

        Column(modifier = Modifier.fillMaxSize().padding(start = 16.dp, top = 16.dp, end = 16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FinMngrSearchField(
                    query = externalSearchQuery,
                    onQueryChange = onExternalSearchChange,
                    placeholder = "Search ledger...",
                    modifier = Modifier.weight(1f)
                )
                PillChip(
                    label = "Filters${if (activeFilterCount > 0) " ($activeFilterCount)" else ""} ▾",
                    textColor = if (filtersExpanded || activeFilterCount > 0) p.accentCyan else p.textSecondary,
                    containerColor = if (filtersExpanded || activeFilterCount > 0) p.greenBg else p.bgPill,
                    borderColor = if (filtersExpanded) p.accentCyan else p.border,
                    onClick = { filtersExpanded = !filtersExpanded }
                )
                Button(
                    onClick = onOpenAddTx,
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Add, "Add Transaction", tint = if (p.isDark) Color.Black else Color.White)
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
                    TnumText("Expense: ${FinMngrFormat.formatInr(totalSpend, privacyMasked, 0)}", p.rose, 11.5.sp)
                    TnumText("In: ${FinMngrFormat.formatInr(totalCredits, privacyMasked, 0)}", p.mint, 11.5.sp)
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.weight(1.25f).fillMaxHeight()) {
                    if (filtered.isEmpty()) {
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
                            itemsIndexed(filtered, key = { idx, it -> "tx_${idx}_${it.id}_${it.syncId}" }) { _, tx ->
                                val isSel = isMasterDetail && selectedTx?.id == tx.id && selectedTx?.syncId == tx.syncId
                                TransactionLedgerRow(
                                    tx = tx,
                                    privacyMasked = privacyMasked,
                                    highlighted = isSel,
                                    onClick = {
                                        selectedTx = tx
                                        if (!isMasterDetail) onInspectTx(tx)
                                    },
                                    onEdit = { onOpenEditTx(tx) },
                                    onDelete = { onDeleteTxWithUndo(tx) }
                                )
                            }
                        }
                        PlatformLazyListScrollbar(listState)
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
                                onDelete = { onDeleteTxWithUndo(activeTx) }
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
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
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
        tone = if (highlighted) CardTone.SKY else CardTone.NEUTRAL,
        contentPadding = 12.dp,
        onClick = onClick
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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
                    "${tx.formattedDate} • ${tx.displaySource}",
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
                    IconButton(onClick = onEdit, modifier = Modifier.clip(RoundedCornerShape(8.dp))) {
                        Icon(Icons.Rounded.Edit, "Edit", tint = p.sky, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.clip(RoundedCornerShape(8.dp))) {
                        Icon(Icons.Rounded.DeleteOutline, "Delete", tint = p.rose, modifier = Modifier.size(18.dp))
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
    onDelete: () -> Unit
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
        InspectorLine("Running Balance", FinMngrFormat.formatInr(tx.remainder, privacyMasked))
        if (tx.taggedCreditCard.isNotBlank()) {
            InspectorLine("Credit Card Offset", "${tx.taggedCreditCard} (${if (tx.isEffectingUnbilled) "Unbilled" else "Billed"})")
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
