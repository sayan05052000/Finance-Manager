package com.samiy.financemanager.ui.dialogs
import com.samiy.financemanager.ui.icons.FinMngrIcons

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.core.QueuedMutationItem
import com.samiy.financemanager.ui.components.FinMngrSearchField
import com.samiy.financemanager.ui.components.GlassCard
import com.samiy.financemanager.ui.components.ObsidianDateField
import com.samiy.financemanager.ui.components.PickerOption
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.SearchablePickerField
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.components.formatEditableNumber
import com.samiy.financemanager.ui.components.rememberAutoFocusRequester
import com.samiy.financemanager.ui.components.stableUniqueKeys
import com.samiy.financemanager.ui.model.CardDraft
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.FinMngrLookups
import com.samiy.financemanager.ui.model.FinMngrTab
import com.samiy.financemanager.ui.model.GoalDraft
import com.samiy.financemanager.ui.model.PolicyDraft
import com.samiy.financemanager.ui.model.SipDraft
import com.samiy.financemanager.ui.model.UiAccount
import com.samiy.financemanager.ui.model.UiCreditCard
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiGoal
import com.samiy.financemanager.ui.model.UiInsurance
import com.samiy.financemanager.ui.model.UiLoan
import com.samiy.financemanager.ui.model.UiSip
import com.samiy.financemanager.ui.model.UiTransaction
import com.samiy.financemanager.ui.theme.FinMngrThemePreset
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import com.samiy.financemanager.ui.theme.paletteForPreset
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.Locale

@Composable
fun AccountTransactionsDialog(
    account: UiAccount,
    snapshot: UiDatabaseSnapshot,
    privacyMasked: Boolean,
    onLogTx: (accountName: String) -> Unit,
    onInspectTx: (UiTransaction) -> Unit = {},
    onOpenInLedger: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val list = remember(snapshot.transactions, account) {
        FinMngrLookups.transactionsForEntity(snapshot.transactions, account.name, isLoanEntity = false)
    }
    EntityTransactionsDialog(
        title = account.name,
        balanceLabel = "Balance: ${FinMngrFormat.formatInr(account.currentBalance, privacyMasked)}",
        accentColor = p.mint,
        list = list,
        privacyMasked = privacyMasked,
        onLogTx = { onLogTx(account.name) },
        onInspectTx = onInspectTx,
        onOpenInLedger = onOpenInLedger,
        onDismiss = onDismiss
    )
}

@Composable
fun LoanTransactionsDialog(
    loan: UiLoan,
    snapshot: UiDatabaseSnapshot,
    privacyMasked: Boolean,
    onLogTx: (loanName: String) -> Unit,
    onInspectTx: (UiTransaction) -> Unit = {},
    onOpenInLedger: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val list = remember(snapshot.transactions, loan) {
        FinMngrLookups.transactionsForEntity(snapshot.transactions, loan.name, isLoanEntity = true)
    }
    val kindLabel = when {
        loan.isDebt -> "Debt"
        loan.outstanding > 0 -> "Owed to You"
        else -> "Account"
    }
    EntityTransactionsDialog(
        title = loan.name,
        balanceLabel = "$kindLabel: ${FinMngrFormat.formatInr(loan.outstanding, privacyMasked)}",
        accentColor = if (loan.isDebt) p.rose else p.sky,
        list = list,
        privacyMasked = privacyMasked,
        onLogTx = { onLogTx(loan.name) },
        onInspectTx = onInspectTx,
        onOpenInLedger = onOpenInLedger,
        onDismiss = onDismiss
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EntityTransactionsDialog(
    title: String,
    balanceLabel: String,
    accentColor: Color,
    list: List<UiTransaction>,
    privacyMasked: Boolean,
    onLogTx: () -> Unit,
    onInspectTx: (UiTransaction) -> Unit,
    onOpenInLedger: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    var query by remember { mutableStateOf("") }
    val filteredList = remember(list, query) {
        val q = query.trim().lowercase()
        val matched = if (q.isEmpty()) list else list.filter { tx ->
            tx.subCategory.lowercase().contains(q) ||
                tx.description.lowercase().contains(q) ||
                tx.formattedDate.lowercase().contains(q) ||
                tx.type.lowercase().contains(q) ||
                tx.displaySource.lowercase().contains(q) ||
                tx.displayDestination.lowercase().contains(q)
        }
        matched.take(150)
    }
    val totalOut = remember(filteredList) { filteredList.filter { it.effectiveAmount < 0 }.sumOf { -it.effectiveAmount } }
    val totalIn = remember(filteredList) { filteredList.filter { it.effectiveAmount > 0 }.sumOf { it.effectiveAmount } }
    val listKeys = remember(filteredList) {
        stableUniqueKeys(filteredList) { "ent_tx_${it.id}_${it.syncId}" }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(0.6.dp, p.border.copy(alpha = if (p.isDark) 0.72f else 0.9f)),
            shadowElevation = 18.dp,
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(0.92f).navigationBarsPadding().imePadding()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(title, color = accentColor, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        TnumText(balanceLabel, p.textPrimary, 13.sp)
                    }
                    PillChip("+ Add Entry", p.accentCyan, p.greenBg) {
                        onDismiss()
                        onLogTx()
                    }
                }
                if (list.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    FinMngrSearchField(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = "Filter ${list.size} transactions…"
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PillChip("${filteredList.size} shown", p.textSecondary, p.bgPill)
                        PillChip("Out: ${FinMngrFormat.formatCompactInr(totalOut, privacyMasked)}", p.rose, p.redBg)
                        PillChip("In: ${FinMngrFormat.formatCompactInr(totalIn, privacyMasked)}", p.mint, p.greenBg)
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (filteredList.isEmpty()) {
                    GlassCard(contentPadding = 16.dp) {
                        Text(
                            if (list.isEmpty()) "No Transactions Recorded Yet" else "No Matching Transactions",
                            color = p.textPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (list.isEmpty()) "Tap + Add Entry above to log the first entry for $title." else "Clear the search filter to see all entries.",
                            color = p.textMuted,
                            fontSize = 11.5.sp
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(filteredList, key = { idx, _ -> listKeys[idx] }) { _, tx ->
                            val amt = tx.effectiveAmount
                            GlassCard(contentPadding = 10.dp, onClick = {
                                onDismiss()
                                onInspectTx(tx)
                            }) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(tx.subCategory.ifBlank { tx.type }, color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            listOf(tx.formattedDate, tx.description.ifBlank { tx.type }).filter { it.isNotBlank() }.joinToString(" • "),
                                            color = p.textMuted,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        TnumText((if (amt > 0) "+" else "") + FinMngrFormat.formatInr(amt, privacyMasked), if (amt >= 0) p.mint else p.rose, 12.5.sp)
                                        if (tx.remainder != 0.0) {
                                            Text("Balance: ${FinMngrFormat.formatInr(tx.remainder, privacyMasked, 0)}", color = p.textMuted, fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onOpenInLedger != null) {
                        PillChip("Open in Ledger →", p.sky, p.blueBg) {
                            onDismiss()
                            onOpenInLedger()
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    TextButton(onClick = onDismiss) { Text("Close", color = p.textSecondary) }
                }
            }
        }
    }
}

@Composable
fun QueueInspectorDialog(
    items: List<QueuedMutationItem>,
    onSyncNow: () -> Unit,
    onDiscard: (category: String, index: Int) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val qKeys = remember(items) {
        stableUniqueKeys(items) { "q_${it.category}_${it.index}_${it.summary}" }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(0.6.dp, p.border.copy(alpha = if (p.isDark) 0.72f else 0.9f)),
            shadowElevation = 18.dp,
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(0.92f).navigationBarsPadding()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Pending Updates (${items.size})", color = p.amber, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("Saved safely — uploads automatically on your next Sync", color = p.textMuted, fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(items, key = { idx, _ -> qKeys[idx] }) { _, item ->
                        GlassCard(contentPadding = 10.dp) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.summary, color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    Text(item.detail, color = p.textMuted, fontSize = 10.5.sp)
                                }
                                IconButton(onClick = { onDiscard(item.category, item.index) }) {
                                    Icon(FinMngrIcons.DeleteOutline, "Discard", tint = p.rose)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onClearAll(); onDismiss() }, shape = RoundedCornerShape(100.dp), border = BorderStroke(1.dp, p.rose)) {
                        Text("Clear All", color = p.rose, fontSize = 12.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("Close", color = p.textSecondary) }
                    Button(onClick = { onDismiss(); onSyncNow() }, shape = RoundedCornerShape(100.dp), colors = ButtonDefaults.buttonColors(containerColor = p.mint)) {
                        Text("Sync Now", color = p.onColor(p.mint), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun CommandPaletteDialog(
    snapshot: UiDatabaseSnapshot,
    onNavigateTab: (FinMngrTab) -> Unit,
    onOpenAddTx: () -> Unit,
    onOpenAddMf: () -> Unit,
    onOpenAddSip: () -> Unit,
    onOpenAddGoal: () -> Unit,
    onSync: () -> Unit,
    sheetSyncEnabled: Boolean = true,
    driveSyncEnabled: Boolean = true,
    allowVitalTableManagement: Boolean = false,
    onOpenManageCategories: () -> Unit = {},
    onOpenAddAccount: () -> Unit = {},
    onOpenAddLoan: () -> Unit = {},
    onOpenSetBudget: () -> Unit = {},
    onOpenPeerSync: () -> Unit = {},
    onOpenChangePin: () -> Unit = {},
    onLockNow: () -> Unit = {},
    onOpenAssistant: () -> Unit = {},
    onOpenThemes: () -> Unit = {},
    onTogglePrivacy: () -> Unit,
    onToggleTheme: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val currentPreset = FinMngrThemeTokens.preset
    var q by remember { mutableStateOf("") }
    val searchFocus = rememberAutoFocusRequester()
    data class Cmd(val title: String, val subtitle: String, val run: () -> Unit)
    val allCmds = remember(snapshot, sheetSyncEnabled, driveSyncEnabled, allowVitalTableManagement, currentPreset) {
        buildList {
            FinMngrTab.entries
                .filter { sheetSyncEnabled || it != FinMngrTab.HOLDINGS }
                .forEach { t -> add(Cmd("Go to ${t.label}", "Switch tab") { onNavigateTab(t) }) }
            add(Cmd("Log Transaction", "Add Expense, Income, or Transfer") { onOpenAddTx() })
            add(Cmd("Private Offline Chat Assistant", "Log by chat or ask local spend Q&A (100% offline)") { onOpenAssistant() })
            if (sheetSyncEnabled) {
                add(Cmd("Add MF Trade", "Buy, SIP, or Redeem Units") { onOpenAddMf() })
            }
            add(Cmd("Add SIP", "Add a monthly SIP plan") { onOpenAddSip() })
            add(Cmd("Add Goal", "Create Financial Goal") { onOpenAddGoal() })
            add(Cmd("Manage Categories", "Add or remove categories & subcategories") { onOpenManageCategories() })
            if (allowVitalTableManagement) {
                add(Cmd("Add Bank Account", "Add bank with starting balance") { onOpenAddAccount() })
                add(Cmd("Add Loan", "Add loan or person with starting balance") { onOpenAddLoan() })
                add(Cmd("Set Cycle Budget", "Set spending limit for this cycle") { onOpenSetBudget() })
            }
            if (sheetSyncEnabled) {
                add(Cmd("Sync Live Google Sheets", "Pull/Push latest balances") { onSync() })
            } else if (driveSyncEnabled) {
                add(Cmd("Sync Google Drive", "Back up & sync data via Google Drive") { onSync() })
            }
            add(Cmd("Google Drive & Wi-Fi Sync", "Sync Android ↔ Windows without Sheets") { onOpenPeerSync() })
            add(Cmd("Change Shared Security PIN", "Update 4–8 digit PIN") { onOpenChangePin() })
            add(Cmd("Lock App Now", "Require PIN / Fingerprint to unlock") { onLockNow() })
            add(Cmd("Toggle Privacy Mode", "Mask or reveal rupee balances") { onTogglePrivacy() })
            add(Cmd("Choose App Theme", "Current: ${currentPreset.label} (5 Dark & Light presets)") { onOpenThemes() })
            add(Cmd("Toggle Dark / Light Theme", "Quick flip between Dark & Light presets") { onToggleTheme() })
            snapshot.creditCards.forEach { c -> add(Cmd("Card: ${c.cardName}", "View credit cards") { onNavigateTab(FinMngrTab.ACCOUNTS) }) }
            if (sheetSyncEnabled) {
                snapshot.holdings.take(12).forEach { h -> add(Cmd("Holding: ${h.schemeName}", h.savingsType) { onNavigateTab(FinMngrTab.HOLDINGS) }) }
            }
        }
    }
    val matches = remember(q, allCmds) {
        val term = q.trim().lowercase()
        if (term.isEmpty()) allCmds.take(12) else allCmds.filter { it.title.lowercase().contains(term) || it.subtitle.lowercase().contains(term) }.take(15)
    }

    val matchKeys = remember(matches) {
        stableUniqueKeys(matches) { "cmd_${it.title}" }
    }

    val runTopMatch = {
        val top = matches.firstOrNull()
        if (top != null) {
            onDismiss()
            top.run()
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(0.6.dp, p.border.copy(alpha = if (p.isDark) 0.72f else 0.9f)),
            shadowElevation = 18.dp,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(0.92f)
                .navigationBarsPadding()
                .imePadding()
                .onPreviewKeyEvent { ev ->
                    if (ev.type == KeyEventType.KeyDown && ev.key == Key.Enter) {
                        runTopMatch()
                        true
                    } else {
                        false
                    }
                }
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Quick Command Palette", color = p.accentCyan, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                FinMngrSearchField(
                    query = q,
                    onQueryChange = { q = it },
                    placeholder = "Jump to tab, action, card, or fund...",
                    focusRequester = searchFocus,
                    imeAction = ImeAction.Go,
                    onImeAction = runTopMatch
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(matches, key = { idx, _ -> matchKeys[idx] }) { _, cmd ->
                        val cmdShape = RoundedCornerShape(12.dp)
                        Surface(
                            shape = cmdShape,
                            color = p.bgCardSecondary,
                            modifier = Modifier.fillMaxWidth().clip(cmdShape).clickable {
                                onDismiss()
                                cmd.run()
                            }
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(cmd.title, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(cmd.subtitle, color = p.textMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable

fun ShortcutsHelpDialog(onDismiss: () -> Unit) {
    val p = FinMngrThemeTokens.palette
    val items = listOf(
        "Ctrl + K" to "Open Quick Command Palette",
        "Ctrl + N" to "Log New Transaction",
        "Ctrl + F" to "Jump to Ledger & Search",
        "Ctrl + H" to "Toggle Privacy Mode (Mask ₹)",
        "Ctrl + T" to "Toggle Dark / Light Theme",
        "F5" to "Sync Live Google Sheets",
        "F1" to "Show Keyboard Shortcuts"
    )
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(0.6.dp, p.border.copy(alpha = if (p.isDark) 0.72f else 0.9f)),
            shadowElevation = 18.dp,
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(0.92f)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Keyboard Shortcuts", color = p.accentCyan, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                items.forEach { (k, desc) -> DetailRow(k, desc) }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Close", color = p.textSecondary) }
                }
            }
        }
    }
}

@Composable
fun ThemePickerDialog(
    currentPreset: FinMngrThemePreset,
    onSelectPreset: (FinMngrThemePreset) -> Unit,
    onToggleDarkLight: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(0.6.dp, p.border.copy(alpha = if (p.isDark) 0.72f else 0.9f)),
            shadowElevation = 18.dp,
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxWidth(0.92f)
                .heightIn(max = 640.dp)
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Themes & Appearance", color = p.accentCyan, fontSize = 16.5.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Active: ${currentPreset.label}", color = p.textSecondary, fontSize = 11.5.sp)
                    }
                    PillChip(
                        label = if (currentPreset.isDark) "Switch Light" else "Switch Dark",
                        textColor = p.sky,
                        containerColor = p.blueBg,
                        onClick = onToggleDarkLight
                    )
                }

                FinMngrThemePreset.entries.forEach { preset ->
                    val pal = paletteForPreset(preset)
                    val selected = preset == currentPreset
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) p.bgCardSecondary else p.bgCardSecondary.copy(alpha = 0.42f),
                        border = BorderStroke(
                            if (selected) 1.dp else 0.55.dp,
                            if (selected) p.accentCyan.copy(alpha = 0.65f) else p.border.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onSelectPreset(preset)
                                onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Live mini UI thumbnail previewing actual theme surface, card, accent & chart bar.
                            Column(
                                modifier = Modifier
                                    .width(68.dp)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(pal.bgCanvas)
                                    .border(0.8.dp, pal.borderLuminous, RoundedCornerShape(10.dp))
                                    .padding(5.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(20.dp)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(100.dp))
                                            .background(pal.textPrimary.copy(alpha = 0.7f))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(pal.accentCyan)
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(pal.bgCard)
                                        .border(0.5.dp, pal.border, RoundedCornerShape(5.dp))
                                        .padding(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1.4f)
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(100.dp))
                                                .background(pal.accentCyan)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(0.9f)
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(100.dp))
                                                .background(pal.violet)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(28.dp)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(100.dp))
                                            .background(pal.textMuted.copy(alpha = 0.55f))
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        preset.label,
                                        color = p.textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    PillChip(
                                        label = if (preset.isDark) "Dark" else "Light",
                                        textColor = pal.accentCyan,
                                        containerColor = pal.accentBg
                                    )
                                }
                                Text(preset.subtitle, color = p.textMuted, fontSize = 11.sp)
                            }
                            if (selected) {
                                Icon(
                                    imageVector = FinMngrIcons.CheckCircle,
                                    contentDescription = "Active theme",
                                    tint = p.accentCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Close", color = p.textSecondary) }
                }
            }
        }
    }
}
