package com.samiy.financemanager.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samiy.financemanager.ui.components.CardTone
import com.samiy.financemanager.ui.components.EmptyStatePanel
import com.samiy.financemanager.ui.components.GlassCard
import com.samiy.financemanager.ui.components.MetricKpiCard
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.FinMngrTab
import com.samiy.financemanager.ui.model.UiCreditCard
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiInsurance
import com.samiy.financemanager.ui.model.UiReminderItem
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens

@Composable
fun OverviewScreen(
    snapshot: UiDatabaseSnapshot,
    privacyMasked: Boolean,
    isSyncing: Boolean,
    onNavigateTab: (FinMngrTab) -> Unit,
    onOpenAddTx: () -> Unit,
    onOpenAddMf: () -> Unit,
    onOpenSipTracer: () -> Unit,
    onPayCard: (UiCreditCard) -> Unit,
    onMarkPolicyPaid: (UiInsurance) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    val cyc = snapshot.currentCycle

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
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
                                fontSize = 24.sp,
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
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "${cyc.cycleName.ifBlank { cyc.cycleMonth }} • ${cyc.cycleStart} – ${cyc.cycleEnd}",
                        color = p.textMuted,
                        fontSize = 11.5.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onOpenAddTx,
                            shape = RoundedCornerShape(100.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = if (p.isDark) Color.Black else Color.White)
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
                            Icon(Icons.Rounded.ShowChart, null, tint = p.mint)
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
                val cards = listOf(
                    KpiSpec("Bank Balance", FinMngrFormat.formatInr(snapshot.totalBankBalance, privacyMasked), "${snapshot.accounts.size} accounts", p.mint, CardTone.EMERALD) { onNavigateTab(FinMngrTab.ACCOUNTS) },
                    KpiSpec("Holdings Value", FinMngrFormat.formatInr(snapshot.totalHoldingsCurrent, privacyMasked), "1D: ${FinMngrFormat.formatInr(snapshot.totalHoldingsOneDayChange, privacyMasked)}", p.sky, CardTone.SKY) { onNavigateTab(FinMngrTab.HOLDINGS) },
                    KpiSpec("Cycle Spent", FinMngrFormat.formatInr(cyc.totalSpend, privacyMasked), "Rem: ${FinMngrFormat.formatInr(cyc.remainder, privacyMasked)}", p.rose, CardTone.ROSE) { onNavigateTab(FinMngrTab.CYCLE) },
                    KpiSpec("Credit Card Due", FinMngrFormat.formatInr(snapshot.creditCardDueAmount, privacyMasked), "Daily limit: ${FinMngrFormat.formatInr(cyc.canSpendPerDay, privacyMasked)}", p.amber, CardTone.AMBER) { onNavigateTab(FinMngrTab.ACCOUNTS) }
                )
                if (isWide) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        cards.forEach { spec ->
                            MetricKpiCard(
                                title = spec.title,
                                value = spec.value,
                                subtitle = spec.sub,
                                valueColor = spec.color,
                                tone = spec.tone,
                                onClick = spec.onClick,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            cards.take(2).forEach { spec ->
                                MetricKpiCard(spec.title, spec.value, spec.sub, spec.color, spec.tone, Modifier.weight(1f), spec.onClick)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            cards.drop(2).forEach { spec ->
                                MetricKpiCard(spec.title, spec.value, spec.sub, spec.color, spec.tone, Modifier.weight(1f), spec.onClick)
                            }
                        }
                    }
                }
            }

            item("reminders_header") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Upcoming Due Dates (Next 14d)", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("${snapshot.reminders.size} due", color = p.amber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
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
                items(snapshot.reminders, key = { it.id }) { rem ->
                    ReminderRowCard(
                        item = rem,
                        privacyMasked = privacyMasked,
                        onPayCard = onPayCard,
                        onMarkPolicyPaid = onMarkPolicyPaid
                    )
                }
            }

            item("recent_header") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent Activity", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    PillChip("Open Ledger →", textColor = p.accentCyan, containerColor = p.bgPill) {
                        onNavigateTab(FinMngrTab.LEDGER)
                    }
                }
            }

            val recent = snapshot.transactions.take(6)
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
                items(recent, key = { "ov_${it.id}_${it.syncId}" }) { tx ->
                    val amt = tx.effectiveAmount
                    val amtColor = when {
                        tx.isBalancingOut -> p.sky
                        amt > 0 -> p.mint
                        else -> p.rose
                    }
                    GlassCard(contentPadding = 12.dp, onClick = { onNavigateTab(FinMngrTab.LEDGER) }) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.subCategory.ifBlank { tx.type }, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "${tx.formattedDate} • ${tx.displaySource}${if (tx.description.isNotBlank()) " • ${tx.description}" else ""}",
                                    color = p.textMuted,
                                    fontSize = 11.sp
                                )
                            }
                            TnumText(
                                text = (if (amt > 0) "+" else "") + FinMngrFormat.formatInr(amt, privacyMasked),
                                color = amtColor,
                                fontSize = 13.5.sp
                            )
                        }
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
    GlassCard(tone = CardTone.AMBER, contentPadding = 12.dp) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                Text(item.subtitle, color = p.amber, fontSize = 11.sp)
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
