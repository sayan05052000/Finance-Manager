package com.samiy.financemanager.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samiy.financemanager.ui.components.CardTone
import com.samiy.financemanager.ui.components.EmptyStatePanel
import com.samiy.financemanager.ui.components.EntityBadgeIcon
import com.samiy.financemanager.ui.components.GlassCard
import com.samiy.financemanager.ui.components.MetricKpiCard
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.PlatformLazyListScrollbar
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.FinMngrTab
import com.samiy.financemanager.ui.model.UiCreditCard
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiInsurance
import com.samiy.financemanager.ui.model.UiReminderItem
import com.samiy.financemanager.ui.model.UiTransaction
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OverviewScreen(
    snapshot: UiDatabaseSnapshot,
    privacyMasked: Boolean,
    isSyncing: Boolean,
    bottomPadding: Dp = 24.dp,
    onNavigateTab: (FinMngrTab) -> Unit,
    onOpenAddTx: () -> Unit,
    onOpenAddMf: () -> Unit,
    onOpenSipTracer: () -> Unit,
    onOpenCards: () -> Unit = { onNavigateTab(FinMngrTab.ACCOUNTS) },
    onInspectTx: (UiTransaction) -> Unit = { onNavigateTab(FinMngrTab.LEDGER) },
    onPayCard: (UiCreditCard) -> Unit,
    onMarkPolicyPaid: (UiInsurance) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    val cyc = snapshot.currentCycle
    val listState = rememberLazyListState()
    val recent = remember(snapshot.transactions) { snapshot.transactions.take(7) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp
        val isTwoCol = maxWidth >= 900.dp

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item("hero") {
                GlassCard(tone = CardTone.VIOLET, contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Estimated Net Worth", color = p.textSecondary, fontSize = 11.5.sp)
                            Spacer(Modifier.height(4.dp))
                            TnumText(
                                text = FinMngrFormat.formatInr(snapshot.estimatedNetWorth, privacyMasked),
                                color = p.textPrimary,
                                fontSize = 25.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        PillChip(
                            label = if (isSyncing) "Syncing…" else "${cyc.daysLeft}d left",
                            textColor = p.mint,
                            containerColor = p.greenBg,
                            borderColor = p.mint.copy(alpha = 0.4f),
                            onClick = { onNavigateTab(FinMngrTab.CYCLE) }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${cyc.cycleName.ifBlank { cyc.cycleMonth }} • ${cyc.cycleStart} – ${cyc.cycleEnd}",
                        color = p.textMuted,
                        fontSize = 11.5.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenAddTx,
                            shape = RoundedCornerShape(100.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = if (p.isDark) Color.Black else Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "Log Tx",
                                color = if (p.isDark) Color.Black else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenAddMf,
                            shape = RoundedCornerShape(100.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ShowChart, null, tint = p.mint, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("MF Trade", color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = onOpenSipTracer,
                            shape = RoundedCornerShape(100.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("SIPs (${snapshot.sips.size})", color = p.amber, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            item("kpis") {
                val grossCc = snapshot.totalCardBilled + snapshot.totalCardUnbilled
                val ccSub = if (grossCc > 0.0 || snapshot.creditCardPaymentBalance > 0.0) {
                    "Unb+Bill: ${FinMngrFormat.formatCompactInr(grossCc, privacyMasked)} • Pay: ${FinMngrFormat.formatCompactInr(snapshot.creditCardPaymentBalance, privacyMasked)}"
                } else {
                    "Daily: ${FinMngrFormat.formatInr(cyc.canSpendPerDay, privacyMasked)}/d"
                }
                val cards = listOf(
                    KpiSpec("Bank Balance", FinMngrFormat.formatInr(snapshot.totalBankBalance, privacyMasked), "${snapshot.accounts.size} accounts", p.mint, CardTone.EMERALD) { onNavigateTab(FinMngrTab.ACCOUNTS) },
                    KpiSpec("Holdings Value", FinMngrFormat.formatInr(snapshot.totalHoldingsCurrent, privacyMasked), "1D: ${FinMngrFormat.formatInr(snapshot.totalHoldingsOneDayChange, privacyMasked)}", p.sky, CardTone.SKY) { onNavigateTab(FinMngrTab.HOLDINGS) },
                    KpiSpec("Cycle Spent", FinMngrFormat.formatInr(cyc.totalSpend, privacyMasked), "Rem: ${FinMngrFormat.formatInr(cyc.remainder, privacyMasked)}", p.rose, CardTone.ROSE) { onNavigateTab(FinMngrTab.CYCLE) },
                    KpiSpec("Credit Card Due", FinMngrFormat.formatInr(snapshot.creditCardDueAmount, privacyMasked), ccSub, p.amber, CardTone.AMBER) { onOpenCards() }
                )
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        cards.forEach { spec ->
                            MetricKpiCard(spec.title, spec.value, spec.sub, spec.color, spec.tone, Modifier.weight(1f).fillMaxHeight(), spec.onClick)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            cards.take(2).forEach { spec ->
                                MetricKpiCard(spec.title, spec.value, spec.sub, spec.color, spec.tone, Modifier.weight(1f).fillMaxHeight(), spec.onClick)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            cards.drop(2).forEach { spec ->
                                MetricKpiCard(spec.title, spec.value, spec.sub, spec.color, spec.tone, Modifier.weight(1f).fillMaxHeight(), spec.onClick)
                            }
                        }
                    }
                }
            }

            if (isTwoCol) {
                item("two_col_body") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            RemindersHeaderRow(snapshot.reminders.size)
                            if (snapshot.reminders.isEmpty()) {
                                EmptyStatePanel(
                                    icon = Icons.Rounded.EventAvailable,
                                    title = "All Clear for the Next 14 Days",
                                    subtitle = "No unpaid card bills or urgent policy premiums."
                                )
                            } else {
                                snapshot.reminders.forEach { rem ->
                                    ReminderRowCard(rem, privacyMasked, onPayCard, onMarkPolicyPaid)
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1.15f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            RecentActivityHeaderRow { onNavigateTab(FinMngrTab.LEDGER) }
                            if (recent.isEmpty()) {
                                EmptyStatePanel(
                                    icon = Icons.Rounded.SwapHoriz,
                                    title = "No Transactions Yet",
                                    subtitle = "Sync with Google Sheets or log your first transaction.",
                                    primaryLabel = "+ Log Transaction",
                                    onPrimaryClick = onOpenAddTx
                                )
                            } else {
                                recent.forEach { tx ->
                                    RecentTxCard(tx, privacyMasked) { onInspectTx(tx) }
                                }
                            }
                        }
                    }
                }
            } else {
                item("reminders_header") {
                    RemindersHeaderRow(snapshot.reminders.size)
                }
                if (snapshot.reminders.isEmpty()) {
                    item("no_reminders") {
                        EmptyStatePanel(
                            icon = Icons.Rounded.EventAvailable,
                            title = "All Clear for the Next 14 Days",
                            subtitle = "No unpaid credit card bills or urgent policy premiums due soon."
                        )
                    }
                } else {
                    itemsIndexed(snapshot.reminders, key = { idx, rem -> "rem_${idx}_${rem.id}" }) { _, rem ->
                        ReminderRowCard(rem, privacyMasked, onPayCard, onMarkPolicyPaid)
                    }
                }

                item("recent_header") {
                    RecentActivityHeaderRow { onNavigateTab(FinMngrTab.LEDGER) }
                }
                if (recent.isEmpty()) {
                    item("no_recent") {
                        EmptyStatePanel(
                            icon = Icons.Rounded.SwapHoriz,
                            title = "No Transactions Yet",
                            subtitle = "Sync with Google Sheets or log your first transaction.",
                            primaryLabel = "+ Log Transaction",
                            onPrimaryClick = onOpenAddTx
                        )
                    }
                } else {
                    itemsIndexed(recent, key = { idx, it -> "ov_${idx}_${it.id}_${it.syncId}" }) { _, tx ->
                        RecentTxCard(tx, privacyMasked) { onInspectTx(tx) }
                    }
                }
            }

            item("footer") {
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Text("FinMngr v${snapshot.appVersion}", color = p.textMuted, fontSize = 11.sp)
                }
            }
        }

        PlatformLazyListScrollbar(listState)
    }
}

@Composable
private fun RemindersHeaderRow(count: Int) {
    val p = FinMngrThemeTokens.palette
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Upcoming Due Dates (Next 14d)", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text("$count due", color = p.amber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun RecentActivityHeaderRow(onOpenLedger: () -> Unit) {
    val p = FinMngrThemeTokens.palette
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Recent Activity", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        PillChip("Open Ledger →", textColor = p.accentCyan, containerColor = p.bgPill, onClick = onOpenLedger)
    }
}

@Composable
private fun RecentTxCard(tx: UiTransaction, privacyMasked: Boolean, onClick: () -> Unit) {
    val p = FinMngrThemeTokens.palette
    val amt = tx.effectiveAmount
    val (amtColor, badgeBg, icon) = when {
        tx.isBalancingOut -> Triple(p.sky, p.blueBg, Icons.Rounded.SwapHoriz)
        amt > 0 -> Triple(p.mint, p.greenBg, Icons.Rounded.ArrowDownward)
        else -> Triple(p.rose, p.redBg, Icons.Rounded.ArrowUpward)
    }
    GlassCard(contentPadding = 12.dp, onClick = onClick) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            EntityBadgeIcon(icon = icon, tint = amtColor, containerColor = badgeBg, size = 34.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    tx.subCategory.ifBlank { tx.type },
                    color = p.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${tx.formattedDate} • ${tx.displaySource}${if (tx.description.isNotBlank()) " • ${tx.description}" else ""}",
                    color = p.textMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            TnumText(
                text = (if (amt > 0) "+" else "") + FinMngrFormat.formatInr(amt, privacyMasked),
                color = amtColor,
                fontSize = 13.5.sp
            )
        }
    }
}

private data class KpiSpec(
    val title: String,
    val value: String,
    val sub: String,
    val color: Color,
    val tone: CardTone,
    val onClick: () -> Unit
)

@Composable
private fun ReminderRowCard(
    item: UiReminderItem,
    privacyMasked: Boolean,
    onPayCard: (UiCreditCard) -> Unit,
    onMarkPolicyPaid: (UiInsurance) -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val icon = if (item.kind == "CARD") Icons.Rounded.CreditCard else Icons.Rounded.Shield
    GlassCard(tone = CardTone.AMBER, contentPadding = 12.dp) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            EntityBadgeIcon(icon = icon, tint = p.amber, containerColor = p.amberBg, size = 34.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item.subtitle, color = p.amber, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                TnumText(FinMngrFormat.formatInr(item.amount, privacyMasked), color = p.textPrimary, fontSize = 13.5.sp)
                Spacer(Modifier.height(4.dp))
                if (item.cardRef != null) {
                    PillChip("Mark Paid", textColor = p.mint, containerColor = p.greenBg) {
                        onPayCard(item.cardRef)
                    }
                } else if (item.policyRef != null) {
                    PillChip("Pay +1 Yr", textColor = p.mint, containerColor = p.greenBg) {
                        onMarkPolicyPaid(item.policyRef)
                    }
                }
            }
        }
    }
}
