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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samiy.financemanager.ui.charts.CycleBarChartCard
import com.samiy.financemanager.ui.charts.DailyTrajectoryChartCard
import com.samiy.financemanager.ui.components.CardTone
import com.samiy.financemanager.ui.components.GlassCard
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import kotlin.math.abs

@Composable
fun CycleBudgetScreen(
    snapshot: UiDatabaseSnapshot,
    privacyMasked: Boolean,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    val cyc = snapshot.currentCycle

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 820.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item("cycle_hero") {
                GlassCard(tone = CardTone.AMBER, contentPadding = 16.dp) {
                    Text(
                        cyc.cycleName.ifBlank { cyc.cycleMonth },
                        color = p.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${cyc.cycleStart} – ${cyc.cycleEnd} • ${cyc.daysLeft} days left",
                        color = p.textMuted,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Allocated Budget", color = p.textSecondary, fontSize = 11.sp)
                            TnumText(FinMngrFormat.formatInr(cyc.budget, privacyMasked, 0), p.textPrimary, 17.sp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Total Spent", color = p.textSecondary, fontSize = 11.sp)
                            TnumText(FinMngrFormat.formatInr(cyc.totalSpend, privacyMasked, 2), p.rose, 17.sp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Remainder", color = if (cyc.remainder >= 0) p.mint else p.rose, fontSize = 11.sp)
                            TnumText(
                                FinMngrFormat.formatInr(cyc.remainder, privacyMasked, 2),
                                if (cyc.remainder >= 0) p.mint else p.rose,
                                17.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(100.dp),
                        color = p.bgPill,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Remaining Daily Limit:", color = p.textSecondary, fontSize = 12.sp)
                            TnumText(
                                "${FinMngrFormat.formatInr(cyc.canSpendPerDay, privacyMasked, 2)} / day",
                                color = if (cyc.canSpendPerDay >= 0) p.accentCyan else p.rose,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            if (isWide) {
                item("charts_row") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CycleBarChartCard(
                            budgets = snapshot.budget,
                            currentCycle = cyc,
                            privacyMasked = privacyMasked,
                            modifier = Modifier.weight(1f)
                        )
                        DailyTrajectoryChartCard(
                            transactions = snapshot.transactions,
                            cycle = cyc,
                            privacyMasked = privacyMasked,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                item("bar_chart") {
                    CycleBarChartCard(budgets = snapshot.budget, currentCycle = cyc, privacyMasked = privacyMasked)
                }
                item("daily_chart") {
                    DailyTrajectoryChartCard(transactions = snapshot.transactions, cycle = cyc, privacyMasked = privacyMasked)
                }
            }

            item("tracker_hdr") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Sub-Category Tracker (vs Past Cycle)", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("${snapshot.expenseTracker.size} items", color = p.textMuted, fontSize = 12.sp)
                }
            }

            items(
                snapshot.expenseTracker.sortedByDescending { it.currentMonthCost },
                key = { "tr_${it.subCategory}_${it.expenseType}" }
            ) { item ->
                GlassCard(contentPadding = 12.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.subCategory, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "${item.expenseType.ifBlank { "Category" }} • Prev: ${FinMngrFormat.formatInr(item.previousMonthCost, privacyMasked, 0)}",
                                color = p.textMuted,
                                fontSize = 11.sp
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            TnumText(FinMngrFormat.formatInr(item.currentMonthCost, privacyMasked), p.textPrimary, 13.5.sp)
                            Spacer(Modifier.height(3.dp))
                            val diff = item.currentMonthCost - item.previousMonthCost
                            val badgeColor = if (item.isGood) p.mint else p.rose
                            val badgeBg = if (item.isGood) p.greenBg else p.redBg
                            val sign = if (diff >= 0) "+" else "-"
                            PillChip(
                                label = "$sign${FinMngrFormat.formatCompactInr(abs(diff), privacyMasked)}",
                                textColor = badgeColor,
                                containerColor = badgeBg
                            )
                        }
                    }
                }
            }

            if (snapshot.budget.isNotEmpty()) {
                item("budget_hdr") {
                    Text("Historical Cycle Budgets", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                items(
                    snapshot.budget.sortedWith(compareByDescending<com.samiy.financemanager.ui.model.UiBudget> { it.year }.thenByDescending { it.monthNumber }).take(12),
                    key = { "b_${it.year}_${it.monthNumber}_${it.month}" }
                ) { b ->
                    GlassCard(contentPadding = 12.dp) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("${b.month} ${b.year}", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("Inv: ${FinMngrFormat.formatInr(b.investment, privacyMasked, 0)}", color = p.amber, fontSize = 11.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                TnumText("${FinMngrFormat.formatInr(b.spend, privacyMasked, 0)} / ${FinMngrFormat.formatInr(b.budget, privacyMasked, 0)}", p.textPrimary, 12.5.sp)
                                Text(
                                    "Surplus: ${FinMngrFormat.formatInr(b.remainder, privacyMasked, 0)}",
                                    color = if (b.remainder >= 0) p.mint else p.rose,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }

            item("cycle_footer") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Text("FinMngr v${snapshot.appVersion}", color = p.textMuted, fontSize = 11.sp)
                }
            }
        }
    }
}
