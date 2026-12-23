package com.samiy.financemanager.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.ui.charts.CycleBarChartCard
import com.samiy.financemanager.ui.charts.DailyTrajectoryChartCard
import com.samiy.financemanager.ui.components.AnimatedLinearProgressBar
import com.samiy.financemanager.ui.components.CardTone
import com.samiy.financemanager.ui.components.GlassCard
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.PlatformLazyListScrollbar
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.components.TourTarget
import com.samiy.financemanager.ui.components.stableUniqueKeys
import com.samiy.financemanager.ui.components.tourAnchor
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.UiBudget
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CycleBudgetScreen(
    snapshot: UiDatabaseSnapshot,
    privacyMasked: Boolean,
    bottomPadding: Dp = 24.dp,
    allowBudgetEdit: Boolean = false,
    onEditBudget: () -> Unit = {},
    onOpenCategories: () -> Unit = {},
    onInspectSubCategory: (String) -> Unit = {},
    onInspectCycle: (String) -> Unit = {},
    onExportCycleCsv: ((defaultFileName: String, headers: List<String>, rows: List<List<String>>) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    val cyc = snapshot.currentCycle
    val listState = rememberLazyListState()
    var trackerFilter by rememberSaveable { mutableStateOf("All") }

    val spendFrac = if (cyc.budget > 0) (cyc.totalSpend / cyc.budget).toFloat().coerceIn(0f, 1f) else 0f
    val sortedTracker = remember(snapshot.expenseTracker, trackerFilter) {
        snapshot.expenseTracker
            .filter { item ->
                when (trackerFilter) {
                    "Non-Zero" -> item.currentMonthCost > 0.0 || item.previousMonthCost > 0.0
                    "Over" -> !item.isGood && item.currentMonthCost > 0.0
                    else -> true
                }
            }
            .sortedByDescending { it.currentMonthCost }
    }
    val sortedBudgets = remember(snapshot.budget) {
        snapshot.budget.sortedWith(
            compareByDescending<UiBudget> { it.year }.thenByDescending { it.monthNumber }
        ).take(12)
    }
    val trackerKeys = remember(sortedTracker) {
        stableUniqueKeys(sortedTracker) { "tr_${it.subCategory}_${it.expenseType}" }
    }
    val budgetKeys = remember(sortedBudgets) {
        stableUniqueKeys(sortedBudgets) { "b_${it.year}_${it.monthNumber}_${it.month}" }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 820.dp

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item("cycle_hero", contentType = "hero") {
                GlassCard(tone = if (cyc.remainder < 0) CardTone.ROSE else CardTone.NEUTRAL, contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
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
                        }
                        PillChip(
                            "${FinMngrFormat.formatDecimal((spendFrac * 100).toDouble(), 0)}% used",
                            if (cyc.remainder >= 0) p.mint else p.rose,
                            if (cyc.remainder >= 0) p.greenBg else p.redBg,
                            modifier = if (!allowBudgetEdit) Modifier.tourAnchor(TourTarget.CYCLE_ACTIONS) else Modifier
                        )
                    }
                    if (allowBudgetEdit || onExportCycleCsv != null) {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (allowBudgetEdit) {
                                PillChip(
                                    label = "Starts: ${FinanceCoreMath.ordinalDay(cyc.cycleStartDay)}",
                                    textColor = p.amber,
                                    containerColor = p.amberBg,
                                    onClick = onEditBudget
                                )
                                PillChip("Categories", p.sky, p.blueBg, onClick = onOpenCategories)
                                PillChip(
                                    "Set Budget",
                                    p.accentCyan,
                                    p.greenBg,
                                    modifier = Modifier.tourAnchor(TourTarget.CYCLE_ACTIONS),
                                    onClick = onEditBudget
                                )
                            }
                            if (onExportCycleCsv != null) {
                                PillChip(
                                    label = "Export CSV",
                                    textColor = p.mint,
                                    containerColor = p.greenBg,
                                    onClick = {
                                        val slug = cyc.cycleName.ifBlank { cyc.cycleMonth }
                                            .lowercase()
                                            .replace(Regex("[^a-z0-9]+"), "-")
                                            .trim('-')
                                            .ifBlank { "cycle" }
                                        val headers = listOf("Section", "Label", "Category", "Current", "Previous_or_Budget", "Variance_or_Surplus")
                                        val rows = buildList {
                                            add(
                                                listOf(
                                                    "Active Cycle",
                                                    cyc.cycleName.ifBlank { cyc.cycleMonth },
                                                    "${cyc.cycleStart} - ${cyc.cycleEnd}",
                                                    cyc.totalSpend.toString(),
                                                    cyc.budget.toString(),
                                                    cyc.remainder.toString()
                                                )
                                            )
                                            sortedTracker.forEach { item ->
                                                add(
                                                    listOf(
                                                        "Sub-Category",
                                                        item.subCategory,
                                                        item.expenseType,
                                                        item.currentMonthCost.toString(),
                                                        item.previousMonthCost.toString(),
                                                        (item.currentMonthCost - item.previousMonthCost).toString()
                                                    )
                                                )
                                            }
                                            sortedBudgets.forEach { b ->
                                                add(
                                                    listOf(
                                                        "Historical Cycle",
                                                        "${b.month} ${b.year}",
                                                        "Inv=${b.investment}",
                                                        b.spend.toString(),
                                                        b.budget.toString(),
                                                        b.remainder.toString()
                                                    )
                                                )
                                            }
                                        }
                                        onExportCycleCsv("finmngr-cycle-$slug.csv", headers, rows)
                                    }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    AnimatedLinearProgressBar(
                        progress = spendFrac,
                        color = if (cyc.remainder >= 0) p.accentCyan else p.rose,
                        trackColor = p.bgPill,
                        modifier = Modifier.fillMaxWidth().height(7.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Monthly Budget", color = p.textSecondary, fontSize = 11.sp)
                            TnumText(FinMngrFormat.formatInr(cyc.budget, privacyMasked, 0), p.textPrimary, 16.5.sp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Total Spent", color = p.textSecondary, fontSize = 11.sp)
                            TnumText(FinMngrFormat.formatInr(cyc.totalSpend, privacyMasked, 2), p.rose, 16.5.sp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (cyc.remainder >= 0) "Left to Spend" else "Over Budget", color = if (cyc.remainder >= 0) p.mint else p.rose, fontSize = 11.sp)
                            TnumText(
                                FinMngrFormat.formatInr(cyc.remainder, privacyMasked, 2),
                                if (cyc.remainder >= 0) p.mint else p.rose,
                                16.5.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = p.bgPill,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Safe to spend today:", color = p.textSecondary, fontSize = 12.sp)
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
                item("charts_row", contentType = "charts") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        CycleBarChartCard(snapshot.budget, cyc, privacyMasked, Modifier.weight(1f))
                        DailyTrajectoryChartCard(snapshot.transactions, cyc, privacyMasked, Modifier.weight(1f))
                    }
                }
            } else {
                item("bar_chart", contentType = "chart") {
                    CycleBarChartCard(snapshot.budget, cyc, privacyMasked)
                }
                item("daily_chart", contentType = "chart") {
                    DailyTrajectoryChartCard(snapshot.transactions, cyc, privacyMasked)
                }
            }

            item("tracker_hdr", contentType = "hdr") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Spending by Category", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Compared with last cycle", color = p.textMuted, fontSize = 10.5.sp)
                        }
                        Text("${sortedTracker.size} items • Tap to view", color = p.textMuted, fontSize = 11.sp)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("All", "Non-Zero", "Over").forEach { opt ->
                            val active = trackerFilter == opt
                            PillChip(
                                label = if (opt == "Over") "Higher than Last" else opt,
                                textColor = if (active) p.accentCyan else p.textSecondary,
                                containerColor = if (active) p.accentBg else p.bgPill,
                                borderColor = if (active) p.accentCyan else p.border,
                                onClick = { trackerFilter = opt }
                            )
                        }
                    }
                }
            }

            if (sortedTracker.isEmpty()) {
                item("tracker_empty", contentType = "empty") {
                    GlassCard(contentPadding = 12.dp, onClick = { trackerFilter = "All" }) {
                        Text(
                            text = when (trackerFilter) {
                                "Over" -> "Nice! No category is over last cycle — tap to show all."
                                "Non-Zero" -> "No spending recorded in any category yet — tap to show all."
                                else -> "No categories to track yet. Add expenses or categories to see comparisons."
                            },
                            color = p.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            itemsIndexed(sortedTracker, key = { idx, _ -> trackerKeys[idx] }, contentType = { _, _ -> "tracker" }) { _, item ->
                GlassCard(contentPadding = 12.dp, onClick = { onInspectSubCategory(item.subCategory) }) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.subCategory, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${item.expenseType.ifBlank { "Category" }} • Last cycle: ${FinMngrFormat.formatInr(item.previousMonthCost, privacyMasked, 0)}",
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

            if (sortedBudgets.isNotEmpty()) {
                item("budget_hdr", contentType = "hdr") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Historical Cycle Budgets", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("Tap to open in Ledger", color = p.textMuted, fontSize = 11.sp)
                    }
                }
                itemsIndexed(sortedBudgets, key = { idx, _ -> budgetKeys[idx] }, contentType = { _, _ -> "budget" }) { _, b ->
                    val canonicalCycleLabel = runCatching {
                        val mName = Month.of(b.monthNumber.coerceIn(1, 12)).getDisplayName(TextStyle.FULL, Locale.US)
                        "$mName ${b.year}"
                    }.getOrElse { "${b.month} ${b.year}".trim() }
                    GlassCard(contentPadding = 12.dp, onClick = { onInspectCycle(canonicalCycleLabel) }) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column {
                                Text("${b.month} ${b.year}", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("Invested: ${FinMngrFormat.formatInr(b.investment, privacyMasked, 0)}", color = p.amber, fontSize = 11.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                TnumText("${FinMngrFormat.formatInr(b.spend, privacyMasked, 0)} / ${FinMngrFormat.formatInr(b.budget, privacyMasked, 0)}", p.textPrimary, 12.5.sp)
                                Text(
                                    "${if (b.remainder >= 0) "Saved" else "Over by"}: ${FinMngrFormat.formatInr(abs(b.remainder), privacyMasked, 0)}",
                                    color = if (b.remainder >= 0) p.mint else p.rose,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }

            item("cycle_footer", contentType = "footer") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Text("FinMngr v${snapshot.appVersion}", color = p.textMuted, fontSize = 11.sp)
                }
            }
        }

        PlatformLazyListScrollbar(listState)
    }
}
