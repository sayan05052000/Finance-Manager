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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.samiy.financemanager.ui.components.AdaptiveDialogSheet
import com.samiy.financemanager.ui.components.AuroraDialogHeader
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
import com.samiy.financemanager.ui.theme.CategoryBadgeSquircle
import com.samiy.financemanager.ui.theme.EntityMonogramBadge
import com.samiy.financemanager.ui.theme.FinMngrFontVibe
import com.samiy.financemanager.ui.theme.FinMngrThemePreset
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import com.samiy.financemanager.ui.theme.LocalFinMngrUiPrefs
import com.samiy.financemanager.ui.components.highlightSearchMatch
import com.samiy.financemanager.ui.theme.paletteForPreset
import com.samiy.financemanager.ui.theme.resolveCategoryVisual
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
        loan.outstanding < 0 -> "Advance / Credit"
        else -> "Balance"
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
    val allMatched = remember(list, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) list else list.filter { tx ->
            tx.subCategory.lowercase().contains(q) ||
                tx.description.lowercase().contains(q) ||
                tx.formattedDate.lowercase().contains(q) ||
                tx.type.lowercase().contains(q) ||
                tx.displaySource.lowercase().contains(q) ||
                tx.displayDestination.lowercase().contains(q)
        }
    }
    val filteredList = remember(allMatched) { allMatched.take(150) }
    val totalOut = remember(allMatched) { allMatched.filter { it.effectiveAmount < 0 }.sumOf { -it.effectiveAmount } }
    val totalIn = remember(allMatched) { allMatched.filter { it.effectiveAmount > 0 }.sumOf { it.effectiveAmount } }
    val listKeys = remember(filteredList) {
        stableUniqueKeys(filteredList) { "ent_tx_${it.id}_${it.syncId}" }
    }
    AdaptiveDialogSheet(onDismissRequest = onDismiss, maxWidth = 560.dp) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EntityMonogramBadge(name = title, size = 38.dp, cornerRadius = 11.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, color = accentColor, fontSize = 16.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TnumText(balanceLabel, p.textPrimary, 12.5.sp)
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
                        PillChip(
                            if (allMatched.size > filteredList.size) "${filteredList.size} of ${allMatched.size} shown" else "${allMatched.size} shown",
                            p.textSecondary,
                            p.bgPill
                        )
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
                            val visual = resolveCategoryVisual(tx.subCategory, tx.type, tx.isBalancingOut, amt, p)
                            GlassCard(contentPadding = 10.dp, onClick = {
                                onDismiss()
                                onInspectTx(tx)
                            }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CategoryBadgeSquircle(visual = visual, size = 34.dp, cornerRadius = 10.dp)
                                    Column(modifier = Modifier.weight(1f)) {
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
                                        if (tx.remainder != 0.0 || tx.syncState != "DIRTY") {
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
    AdaptiveDialogSheet(onDismissRequest = onDismiss, maxWidth = 520.dp, maxHeight = 640.dp) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AuroraDialogHeader(
                icon = FinMngrIcons.Sync,
                title = "Pending Updates (${items.size})",
                subtitle = "Saved safely — uploads automatically on your next Sync",
                gradientColors = listOf(Color(0xFFD97706), Color(0xFFEA580C), Color(0xFFBE123C)),
                onClose = onDismiss
            )
            Column(modifier = Modifier.padding(18.dp)) {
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
    onOpenCashflowCalendar: () -> Unit = {},
    onOpenWhatIf: () -> Unit = {},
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
            add(Cmd("Cashflow & Bill Calendar", "Upcoming cards, SIPs, insurance & daily spend") { onOpenCashflowCalendar() })
            add(Cmd("What-If Simulator", "Preview budget cuts & goal boost dates") { onOpenWhatIf() })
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
            add(Cmd("Choose App Theme", "Current: ${currentPreset.label} (6 Dark & Light presets)") { onOpenThemes() })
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

    AdaptiveDialogSheet(
        onDismissRequest = onDismiss,
        maxWidth = 520.dp,
        maxHeight = 560.dp,
        modifier = Modifier.onPreviewKeyEvent { ev ->
            if (ev.type == KeyEventType.KeyDown && ev.key == Key.Enter) {
                runTopMatch()
                true
            } else {
                false
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AuroraDialogHeader(
                icon = FinMngrIcons.Search,
                title = "Quick Command Palette",
                subtitle = "Jump anywhere or run an action instantly (Ctrl+K)",
                gradientColors = listOf(Color(0xFF0284C7), Color(0xFF4F46E5), Color(0xFF7E22CE)),
                onClose = onDismiss
            )
            Column(modifier = Modifier.padding(18.dp)) {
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
                                val hlBg = p.accentCyan.copy(alpha = 0.24f)
                                Text(
                                    highlightSearchMatch(cmd.title, q, hlBg, p.accentCyan),
                                    color = p.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    highlightSearchMatch(cmd.subtitle, q, hlBg, p.accentCyan),
                                    color = p.textMuted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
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
        "Ctrl + 1–5" to "Switch Tabs (Overview to Accounts)",
        "Ctrl + N" to "Log New Transaction",
        "Ctrl + F" to "Jump to Ledger & Search",
        "Ctrl + H" to "Toggle Privacy Mode (Mask ₹)",
        "Ctrl + T" to "Toggle Dark / Light Theme",
        "F5" to "Sync Live Google Sheets",
        "F1" to "Show Keyboard Shortcuts"
    )
    AdaptiveDialogSheet(onDismissRequest = onDismiss, maxWidth = 460.dp, maxHeight = 520.dp) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AuroraDialogHeader(
                icon = FinMngrIcons.Explore,
                title = "Keyboard Shortcuts",
                subtitle = "Navigate Finance Manager without lifting your hands",
                gradientColors = listOf(Color(0xFF0D9488), Color(0xFF0284C7), Color(0xFF4F46E5)),
                onClose = onDismiss
            )
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
    AdaptiveDialogSheet(onDismissRequest = onDismiss, maxWidth = 520.dp, maxHeight = 680.dp) {
        Column(
            modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(p.accentBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(FinMngrIcons.Palette, null, tint = p.accentCyan, modifier = Modifier.size(18.dp))
                    }
                    Column {
                        Text("Themes & Mood", color = p.textPrimary, fontSize = 16.5.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Active: ${currentPreset.label}", color = p.textSecondary, fontSize = 11.5.sp)
                    }
                }
                PillChip(
                    label = if (currentPreset.isDark) "Switch Light" else "Switch Dark",
                    textColor = p.sky,
                    containerColor = p.blueBg,
                    onClick = onToggleDarkLight
                )
            }

            // Font Vibe toggle (zero extra font asset bloat — tunes tracking & weights)
            val uiPrefs = LocalFinMngrUiPrefs.current
            val activeVibe = uiPrefs.fontVibe
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = p.bgCardSecondary.copy(alpha = 0.72f),
                border = BorderStroke(0.85.dp, p.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Text Style", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        Text("Spacing & weight", color = p.textMuted, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FinMngrFontVibe.entries.forEach { vibe ->
                            val selected = vibe == activeVibe
                            PillChip(
                                label = vibe.label,
                                textColor = if (selected) p.onColor(p.accentCyan) else p.textSecondary,
                                containerColor = if (selected) p.accentCyan else p.bgPill,
                                minTouchHeight = 30.dp,
                                onClick = { uiPrefs.updateFontVibe(vibe) }
                            )
                        }
                    }
                }
            }

            // Accessibility toggles (zero extra asset bloat)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = p.bgCardSecondary.copy(alpha = 0.72f),
                border = BorderStroke(0.85.dp, p.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Reduced Motion", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            Text("Skip confetti, rolls, and chart animations", color = p.textMuted, fontSize = 10.5.sp)
                        }
                        Switch(
                            checked = uiPrefs.reducedMotion,
                            onCheckedChange = { uiPrefs.updateReducedMotion(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = p.onColor(p.accentCyan),
                                checkedTrackColor = p.accentCyan
                            )
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("High Contrast Borders", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            Text("Crisper card rims and darker muted labels", color = p.textMuted, fontSize = 10.5.sp)
                        }
                        Switch(
                            checked = uiPrefs.highContrast,
                            onCheckedChange = { uiPrefs.updateHighContrast(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = p.onColor(p.accentCyan),
                                checkedTrackColor = p.accentCyan
                            )
                        )
                    }
                }
            }

            FinMngrThemePreset.entries.forEach { preset ->
                val pal = paletteForPreset(preset)
                val selected = preset == currentPreset
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (selected) p.accentBg else p.bgCardSecondary.copy(alpha = 0.72f),
                    border = BorderStroke(
                        if (selected) 1.5.dp else 0.9.dp,
                        if (selected) p.accentCyan else p.border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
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
                        Column(
                            modifier = Modifier
                                .width(84.dp)
                                .height(58.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(pal.bgCanvas)
                                .border(0.9.dp, pal.borderLuminous, RoundedCornerShape(12.dp))
                                .padding(6.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(22.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                                            listOf(pal.accentBg, pal.purpleBg)
                                        )
                                    )
                                    .border(0.5.dp, pal.accentCyan.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(24.dp)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(pal.textPrimary.copy(alpha = 0.85f))
                                )
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(pal.accentCyan)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Box(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(pal.amber.copy(alpha = 0.88f)))
                                    Box(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(pal.sky.copy(alpha = 0.88f)))
                                    Box(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(pal.rose.copy(alpha = 0.88f)))
                                }
                                Box(
                                    modifier = Modifier
                                        .width(20.dp)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(pal.accentCyan)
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
                            Spacer(Modifier.height(2.dp))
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
