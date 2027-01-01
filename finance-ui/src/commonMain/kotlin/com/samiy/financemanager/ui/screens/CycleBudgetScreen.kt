package com.samiy.financemanager.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.ui.charts.CategoryDonutChartCard
import com.samiy.financemanager.ui.charts.CycleBarChartCard
import com.samiy.financemanager.ui.charts.CyclePaceGaugeRing
import com.samiy.financemanager.ui.charts.DailyTrajectoryChartCard
import com.samiy.financemanager.ui.components.AnimatedLinearProgressBar
import com.samiy.financemanager.ui.components.GlassCard
import com.samiy.financemanager.ui.components.GroupedCardContainer
import com.samiy.financemanager.ui.components.GroupedRowDivider
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.PlatformLazyListScrollbar
import com.samiy.financemanager.ui.components.SectionEyebrow
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.components.TourTarget
import com.samiy.financemanager.ui.components.tourAnchor
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.UiBudget
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.theme.CategoryBadgeSquircle
import com.samiy.financemanager.ui.theme.DecorativeCardOrbs
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import com.samiy.financemanager.ui.theme.cycleMoodGradient
import com.samiy.financemanager.ui.theme.resolveCategoryVisual
import com.samiy.financemanager.ui.theme.resolveCycleMood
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
    onOpenCashflowCalendar: (() -> Unit)? = null,
    onOpenWhatIf: (() -> Unit)? = null,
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
    val totalCycleDays = remember(cyc.cycleStart, cyc.cycleEnd) {
        val s = FinanceCoreMath.parseFlexibleDate(cyc.cycleStart)
        val e = FinanceCoreMath.parseFlexibleDate(cyc.cycleEnd)
        if (s != null && e != null && !e.isBefore(s)) {
            (java.time.temporal.ChronoUnit.DAYS.between(s, e) + 1).toInt().coerceIn(28, 31)
        } else 30
    }
    val elapsedFrac = ((totalCycleDays - cyc.daysLeft.coerceIn(0, totalCycleDays)).toFloat() / totalCycleDays.toFloat()).coerceIn(0f, 1f)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 820.dp

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = if (isWide) 24.dp else 16.dp,
                top = if (isWide) 20.dp else 16.dp,
                end = if (isWide) 24.dp else 16.dp,
                bottom = bottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item("cycle_hero", contentType = "hero") {
                val heroShape = RoundedCornerShape(28.dp)
                val cycleMood = resolveCycleMood(
                    hasBudget = cyc.budget > 0.0,
                    isOverBudget = cyc.remainder < 0,
                    spendFrac = spendFrac,
                    elapsedFrac = elapsedFrac,
                    p = p
                )
                val moodColors = cycleMoodGradient(
                    hasBudget = cyc.budget > 0.0,
                    isOverBudget = cyc.remainder < 0,
                    spendFrac = spendFrac,
                    elapsedFrac = elapsedFrac
                )
                val paceLabel = cycleMood.pillLabel
                val leftCard: @Composable (Modifier) -> Unit = { cardMod ->
                    Box(
                        modifier = cardMod
                            .fillMaxWidth()
                            .clip(heroShape)
                            .background(Brush.linearGradient(moodColors, start = Offset.Zero, end = Offset(980f, 480f)))
                            .border(
                                BorderStroke(
                                    1.dp,
                                    Brush.verticalGradient(
                                        listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.10f))
                                    )
                                ),
                                heroShape
                            )
                    ) {
                        DecorativeCardOrbs(Modifier.matchParentSize(), alpha = 0.92f)
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(22.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        cyc.cycleName.ifBlank { cyc.cycleMonth },
                                        color = Color.White,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        "${cyc.cycleStart} – ${cyc.cycleEnd} · ${cyc.daysLeft} days left",
                                        color = Color.White.copy(alpha = 0.80f),
                                        fontSize = 12.sp
                                    )
                                }
                                if (!isWide) {
                                    CyclePaceGaugeRing(
                                        spendFrac = spendFrac,
                                        elapsedFrac = elapsedFrac,
                                        isOverBudget = cyc.remainder < 0,
                                        onColorHero = true
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PillChip(
                                    label = paceLabel,
                                    textColor = Color.White,
                                    containerColor = Color.White.copy(alpha = 0.22f),
                                    borderColor = Color.White.copy(alpha = 0.30f),
                                    dotColor = Color(0xFFFFF3B0),
                                    minTouchHeight = 30.dp,
                                    modifier = if (!allowBudgetEdit) Modifier.tourAnchor(TourTarget.CYCLE_ACTIONS) else Modifier
                                )
                                if (allowBudgetEdit) {
                                    PillChip(
                                        label = "Starts: ${FinanceCoreMath.ordinalDay(cyc.cycleStartDay)}",
                                        textColor = Color.White,
                                        containerColor = Color.White.copy(alpha = 0.16f),
                                        minTouchHeight = 30.dp,
                                        onClick = onEditBudget
                                    )
                                    PillChip("Categories", Color.White, Color.White.copy(alpha = 0.16f), minTouchHeight = 30.dp, onClick = onOpenCategories)
                                    PillChip(
                                        "Set Budget",
                                        Color(0xFF0A2420),
                                        Color.White.copy(alpha = 0.92f),
                                        minTouchHeight = 30.dp,
                                        modifier = Modifier.tourAnchor(TourTarget.CYCLE_ACTIONS),
                                        onClick = onEditBudget
                                    )
                                }
                                if (onOpenCashflowCalendar != null) {
                                    PillChip(
                                        label = "Calendar",
                                        textColor = Color.White,
                                        containerColor = Color.White.copy(alpha = 0.20f),
                                        borderColor = Color.White.copy(alpha = 0.28f),
                                        minTouchHeight = 30.dp,
                                        onClick = onOpenCashflowCalendar
                                    )
                                }
                                if (onOpenWhatIf != null) {
                                    PillChip(
                                        label = "What-If",
                                        textColor = Color.White,
                                        containerColor = Color.White.copy(alpha = 0.20f),
                                        borderColor = Color.White.copy(alpha = 0.28f),
                                        minTouchHeight = 30.dp,
                                        onClick = onOpenWhatIf
                                    )
                                }
                                if (onExportCycleCsv != null) {
                                    PillChip(
                                        label = "Export CSV",
                                        textColor = Color.White,
                                        containerColor = Color.White.copy(alpha = 0.16f),
                                        minTouchHeight = 30.dp,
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
                        Spacer(Modifier.height(16.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                val heroStatSize = if (isWide) 20.sp else 16.sp
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(if (isWide) "Monthly Budget" else "Budget", color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                                    Spacer(Modifier.height(2.dp))
                                    TnumText(FinMngrFormat.formatInr(cyc.budget, privacyMasked, 0), Color.White, heroStatSize, FontWeight.ExtraBold, maxLines = 1)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(if (isWide) "Total Spent" else "Spent", color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                                    Spacer(Modifier.height(2.dp))
                                    TnumText(FinMngrFormat.formatInr(cyc.totalSpend, privacyMasked, 0), Color(0xFFFFE0E8), heroStatSize, FontWeight.ExtraBold, maxLines = 1)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (cyc.remainder >= 0) (if (isWide) "Left to Spend" else "Left")
                                        else (if (isWide) "Over Budget" else "Over"),
                                        color = Color.White.copy(alpha = 0.78f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    TnumText(
                                        FinMngrFormat.formatInr(cyc.remainder, privacyMasked, 0),
                                        if (cyc.remainder >= 0) Color(0xFFD9FFF3) else Color(0xFFFFD0DC),
                                        heroStatSize,
                                        FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                }
                            }
                            AnimatedLinearProgressBar(
                                progress = spendFrac,
                                color = Color.White,
                                trackColor = Color.White.copy(alpha = 0.24f),
                                paceMarkerFrac = if (cyc.budget > 0.0) elapsedFrac else null,
                                modifier = Modifier.fillMaxWidth().height(8.dp)
                            )
                            if (cyc.budget > 0.0) {
                                val paceElapsed = (totalCycleDays - cyc.daysLeft).coerceIn(1, totalCycleDays)
                                val projectedTotal = (cyc.totalSpend / paceElapsed.toDouble()) * totalCycleDays.toDouble()
                                val projectedDelta = cyc.budget - projectedTotal
                                val forecastText = if (projectedDelta >= 0.0) {
                                    "At this pace: ${FinMngrFormat.formatCompactInr(projectedDelta, privacyMasked)} under"
                                } else {
                                    "At this pace: ${FinMngrFormat.formatCompactInr(abs(projectedDelta), privacyMasked)} over"
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${(spendFrac * 100f).toInt()}% spent · Day $paceElapsed/$totalCycleDays",
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        forecastText,
                                        color = if (projectedDelta >= 0.0) Color(0xFFB5FFE8) else Color(0xFFFFD0DC),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        }
                    }
                }
                val safeCard: @Composable (Modifier) -> Unit = { cardMod ->
                    Box(
                        modifier = cardMod
                            .fillMaxWidth()
                            .clip(heroShape)
                            .background(Brush.linearGradient(moodColors.reversed(), start = Offset.Zero, end = Offset(520f, 520f)))
                            .border(
                                BorderStroke(
                                    1.dp,
                                    Brush.verticalGradient(
                                        listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.10f))
                                    )
                                ),
                                heroShape
                            )
                    ) {
                        DecorativeCardOrbs(Modifier.matchParentSize(), alpha = 0.85f)
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                        Text(
                            "Cycle Pace",
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(10.dp))
                        CyclePaceGaugeRing(
                            spendFrac = spendFrac,
                            elapsedFrac = elapsedFrac,
                            isOverBudget = cyc.remainder < 0,
                            onColorHero = true,
                            modifier = Modifier.size(98.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        val paceDay = (totalCycleDays - cyc.daysLeft).coerceIn(1, totalCycleDays)
                        Text(
                            "Day $paceDay/$totalCycleDays · ${(elapsedFrac * 100f).toInt()}% elapsed",
                            color = Color.White.copy(alpha = 0.80f),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.20f),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("SAFE TO SPEND TODAY", color = Color.White.copy(alpha = 0.78f), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                                Spacer(Modifier.height(2.dp))
                                TnumText(
                                    "${FinMngrFormat.formatInr(cyc.canSpendPerDay, privacyMasked, 0)} / day",
                                    color = Color.White,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        }
                    }
                }
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        leftCard(Modifier.weight(1.75f).fillMaxHeight())
                        safeCard(Modifier.weight(0.85f).fillMaxHeight())
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        leftCard(Modifier)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (cyc.canSpendPerDay >= 0) p.accentBg else p.redBg,
                            border = BorderStroke(0.7.dp, (if (cyc.canSpendPerDay >= 0) p.accentCyan else p.rose).copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Safe to spend today:", color = p.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                TnumText(
                                    "${FinMngrFormat.formatInr(cyc.canSpendPerDay, privacyMasked, 2)} / day",
                                    color = if (cyc.canSpendPerDay >= 0) p.accentCyan else p.rose,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (snapshot.expenseTracker.any { it.currentMonthCost > 0.01 }) {
                item("donut_chart", contentType = "chart") {
                    CategoryDonutChartCard(
                        tracker = snapshot.expenseTracker,
                        privacyMasked = privacyMasked,
                        onSelectCategory = onInspectSubCategory
                    )
                }
            }

            if (isWide) {
                item("charts_row", contentType = "charts") {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CycleBarChartCard(snapshot.budget, cyc, privacyMasked, Modifier.weight(1f).fillMaxHeight())
                        DailyTrajectoryChartCard(snapshot.transactions, cyc, privacyMasked, Modifier.weight(1f).fillMaxHeight())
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
                    SectionEyebrow(
                        label = "Spending by Category",
                        trailingText = "${sortedTracker.size} items • Tap to view"
                    )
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
            } else {
                item("tracker_grouped", contentType = "tracker_group") {
                    val maxCatSpend = remember(sortedTracker) {
                        sortedTracker.maxOfOrNull { it.currentMonthCost }?.coerceAtLeast(1.0) ?: 1.0
                    }
                    val bestWinSub = remember(sortedTracker) {
                        sortedTracker
                            .filter { it.previousMonthCost > 0.01 && (it.previousMonthCost - it.currentMonthCost) > 1.0 }
                            .maxByOrNull { it.previousMonthCost - it.currentMonthCost }
                            ?.subCategory
                    }
                    val biggestJumpSub = remember(sortedTracker) {
                        sortedTracker
                            .filter { it.currentMonthCost > 0.01 && (it.currentMonthCost - it.previousMonthCost) > 1.0 }
                            .maxByOrNull { it.currentMonthCost - it.previousMonthCost }
                            ?.subCategory
                    }
                    GroupedCardContainer {
                        sortedTracker.forEachIndexed { idx, item ->
                            val relFrac = (item.currentMonthCost / maxCatSpend).toFloat().coerceIn(0f, 1f)
                            val isBestWin = bestWinSub != null && item.subCategory == bestWinSub
                            val isBiggestJump = biggestJumpSub != null && item.subCategory == biggestJumpSub
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onInspectSubCategory(item.subCategory) }
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val catVis = resolveCategoryVisual(item.subCategory, "Expense", false, -item.currentMonthCost, p)
                                    CategoryBadgeSquircle(visual = catVis, size = 34.dp, cornerRadius = 10.dp)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                item.subCategory,
                                                color = p.textPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (isBestWin) {
                                                PillChip("Best Win", p.mint, p.greenBg, minTouchHeight = 20.dp)
                                            } else if (isBiggestJump) {
                                                PillChip("Biggest Jump", p.rose, p.redBg, minTouchHeight = 20.dp)
                                            }
                                        }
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
                                        val arrow = if (diff > 0.01) "↑ " else if (diff < -0.01) "↓ " else ""
                                        PillChip(
                                            label = if (abs(diff) < 1.0) "Same" else "$arrow${FinMngrFormat.formatCompactInr(abs(diff), privacyMasked)}",
                                            textColor = badgeColor,
                                            containerColor = badgeBg
                                        )
                                    }
                                }
                                if (item.currentMonthCost > 0.01) {
                                    AnimatedLinearProgressBar(
                                        progress = relFrac,
                                        color = if (item.isGood) p.accentCyan else p.rose,
                                        trackColor = p.bgPill.copy(alpha = 0.72f),
                                        modifier = Modifier.fillMaxWidth().height(5.dp)
                                    )
                                }
                            }
                            if (idx < sortedTracker.lastIndex) {
                                GroupedRowDivider(startInset = 58.dp, endInset = 14.dp)
                            }
                        }
                    }
                }
            }

            if (sortedBudgets.isNotEmpty()) {
                item("budget_hdr", contentType = "hdr") {
                    SectionEyebrow(
                        label = "Past Cycle Budgets",
                        trailingText = "Tap to open in Ledger"
                    )
                }
                item("budgets_grouped", contentType = "budget_group") {
                    GroupedCardContainer {
                        sortedBudgets.forEachIndexed { idx, b ->
                            val canonicalCycleLabel = runCatching {
                                val mName = Month.of(b.monthNumber.coerceIn(1, 12)).getDisplayName(TextStyle.FULL, Locale.US)
                                "$mName ${b.year}"
                            }.getOrElse { "${b.month} ${b.year}".trim() }
                            val budgetFrac = if (b.budget > 0.0) (b.spend / b.budget).toFloat().coerceIn(0f, 1f) else 0f
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onInspectCycle(canonicalCycleLabel) }
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("${b.month} ${b.year}", color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                        Text("Invested: ${FinMngrFormat.formatInr(b.investment, privacyMasked, 0)}", color = p.amber, fontSize = 11.sp)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        TnumText("${FinMngrFormat.formatCompactInr(b.spend, privacyMasked)} / ${FinMngrFormat.formatCompactInr(b.budget, privacyMasked)}", p.textPrimary, 12.5.sp)
                                        PillChip(
                                            label = "${if (b.remainder >= 0) "Saved " else "Over "}${FinMngrFormat.formatCompactInr(abs(b.remainder), privacyMasked)}",
                                            textColor = if (b.remainder >= 0) p.mint else p.rose,
                                            containerColor = if (b.remainder >= 0) p.greenBg else p.redBg
                                        )
                                    }
                                }
                                if (b.budget > 0.0) {
                                    AnimatedLinearProgressBar(
                                        progress = budgetFrac,
                                        color = if (b.remainder >= 0) p.mint else p.rose,
                                        trackColor = p.bgPill.copy(alpha = 0.72f),
                                        modifier = Modifier.fillMaxWidth().height(5.dp)
                                    )
                                }
                            }
                            if (idx < sortedBudgets.lastIndex) {
                                GroupedRowDivider(startInset = 14.dp, endInset = 14.dp)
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
