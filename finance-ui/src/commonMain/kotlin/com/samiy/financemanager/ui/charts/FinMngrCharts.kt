package com.samiy.financemanager.ui.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.ui.components.GlassCard
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.UiBudget
import com.samiy.financemanager.ui.model.UiCycleSummary
import com.samiy.financemanager.ui.model.UiExpenseTracker
import com.samiy.financemanager.ui.model.UiHolding
import com.samiy.financemanager.ui.model.UiMfTransaction
import com.samiy.financemanager.ui.model.UiSavingsBreakdown
import com.samiy.financemanager.ui.model.UiTransaction
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import com.samiy.financemanager.ui.theme.FinMngrUiPrefsStore
import com.samiy.financemanager.ui.theme.playfulSeriesColors
import com.samiy.financemanager.ui.theme.resolveCategoryVisual
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

private val SHORT_MONTH_MAP = arrayOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)

@Composable
private fun RangePillRow(
    selectedRange: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    val p = FinMngrThemeTokens.palette
    Surface(
        shape = RoundedCornerShape(100.dp),
        color = p.bgPill,
        border = BorderStroke(0.8.dp, p.border)
    ) {
        Row(modifier = Modifier.padding(2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            options.forEach { opt ->
                val active = opt == selectedRange
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(if (active) p.accentCyan else Color.Transparent)
                        .clickable { onSelect(opt) }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        opt,
                        color = if (active) p.onColor(p.accentCyan) else p.textSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun Modifier.chartScrubGestures(
    key: Any?,
    padLeftPx: Float,
    padRightPx: Float,
    maxIdx: Int,
    onSelectIndex: (Int) -> Unit
): Modifier = this
    .pointerInput(key, maxIdx, padLeftPx, padRightPx) {
        detectTapGestures { offset ->
            if (maxIdx >= 0) {
                onSelectIndex(pickIndexFromX(offset.x, size.width.toFloat(), padLeftPx, padRightPx, maxIdx))
            }
        }
    }
    .pointerInput(key, maxIdx, padLeftPx, padRightPx) {
        detectHorizontalDragGestures { change, _ ->
            if (maxIdx >= 0) {
                onSelectIndex(pickIndexFromX(change.position.x, size.width.toFloat(), padLeftPx, padRightPx, maxIdx))
            }
        }
    }

private fun pickIndexFromX(xPx: Float, totalWidthPx: Float, padLeftPx: Float, padRightPx: Float, maxIdx: Int): Int {
    if (maxIdx <= 0) return 0
    val plotW = (totalWidthPx - padLeftPx - padRightPx).coerceAtLeast(1f)
    val frac = ((xPx - padLeftPx) / plotW).coerceIn(0f, 0.9999f)
    return (frac * (maxIdx + 1)).toInt().coerceIn(0, maxIdx)
}

@Composable
fun CycleBarChartCard(
    budgets: List<UiBudget>,
    currentCycle: UiCycleSummary,
    privacyMasked: Boolean,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    val textMeasurer = rememberTextMeasurer()
    var rangeMode by remember { mutableStateOf("6M") }
    var showBudget by remember { mutableStateOf(true) }
    var showExpense by remember { mutableStateOf(true) }
    var showInvestment by remember { mutableStateOf(true) }

    val displayed = remember(budgets, currentCycle, rangeMode) {
        val sorted = budgets.sortedWith(compareBy<UiBudget> { it.year }.thenBy { it.monthNumber })
        val limit = when (rangeMode) {
            "6M" -> 6
            "1Y" -> 12
            else -> sorted.size
        }
        val slice = if (sorted.size > limit && limit > 0) sorted.takeLast(limit) else sorted
        slice.ifEmpty {
            listOf(
                UiBudget(
                    year = currentCycle.cycleYear,
                    month = currentCycle.cycleMonth.substringBefore(" ").ifBlank { "Now" },
                    monthNumber = currentCycle.cycleMonthNumber,
                    budget = currentCycle.budget,
                    spend = currentCycle.totalSpend,
                    remainder = currentCycle.remainder,
                    canSpendPerDay = currentCycle.canSpendPerDay,
                    investment = 0.0
                )
            )
        }
    }

    var selectedIdx by remember(displayed) {
        val activeIdx = displayed.indexOfLast {
            it.year == currentCycle.cycleYear && it.monthNumber == currentCycle.cycleMonthNumber
        }
        mutableStateOf(if (activeIdx >= 0) activeIdx else (displayed.lastIndex.coerceAtLeast(0)))
    }
    val reducedMotion = FinMngrUiPrefsStore.reducedMotion
    val barReveal = remember(displayed, rangeMode) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(displayed, rangeMode, reducedMotion) {
        if (reducedMotion) barReveal.snapTo(1f)
        else {
            barReveal.snapTo(0f)
            barReveal.animateTo(1f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
        }
    }
    val barProgress = barReveal.value

    GlassCard(modifier = modifier, contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Cycle Expense, Budget & Investments",
                color = p.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            RangePillRow(rangeMode, listOf("6M", "1Y", "All")) { rangeMode = it }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PillChip(
                label = "Budget",
                dotColor = p.sky,
                textColor = if (showBudget) p.textPrimary else p.textMuted,
                containerColor = if (showBudget) p.blueBg else p.bgCardSecondary,
                onClick = { showBudget = !showBudget }
            )
            PillChip(
                label = "Expense",
                dotColor = p.rose,
                textColor = if (showExpense) p.textPrimary else p.textMuted,
                containerColor = if (showExpense) p.redBg else p.bgCardSecondary,
                onClick = { showExpense = !showExpense }
            )
            PillChip(
                label = "Investment",
                dotColor = p.amber,
                textColor = if (showInvestment) p.textPrimary else p.textMuted,
                containerColor = if (showInvestment) p.amberBg else p.bgCardSecondary,
                onClick = { showInvestment = !showInvestment }
            )
        }

        Spacer(Modifier.height(14.dp))
        val axisLabelStyle = remember(p) { TextStyle(color = p.textMuted, fontSize = 9.sp) }
        val monthNormalStyle = remember(p) { TextStyle(color = p.textSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.Normal) }
        val monthSelectedStyle = remember(p) { TextStyle(color = p.textPrimary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold) }
        val density = LocalDensity.current
        val padLeftPx = with(density) { 52.dp.toPx() }
        val padRightPx = with(density) { 10.dp.toPx() }
        val maxVal = remember(displayed, showBudget, showExpense, showInvestment) {
            var m = 1.0
            displayed.forEach { b ->
                if (showBudget) m = max(m, b.budget)
                if (showExpense) m = max(m, b.spend)
                if (showInvestment) m = max(m, b.investment)
            }
            m * 1.15
        }
        val yAxisMeasured = remember(maxVal, privacyMasked, axisLabelStyle) {
            (0..3).map { step ->
                val ratio = step / 3f
                textMeasurer.measure(FinMngrFormat.formatCompactInr(maxVal * ratio, privacyMasked), axisLabelStyle)
            }
        }
        val gridDash = remember(density) {
            with(density) { PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())) }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .chartScrubGestures(displayed, padLeftPx, padRightPx, displayed.lastIndex) {
                    selectedIdx = it
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        if (displayed.isEmpty()) return@drawWithCache onDrawBehind { }
                        val padLeft = padLeftPx
                        val padTop = 14.dp.toPx()
                        val padBottom = 26.dp.toPx()
                        val padRight = padRightPx
                        val plotW = (size.width - padLeft - padRight).coerceAtLeast(1f)
                        val plotH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                        val baseY = padTop + plotH
                        val slotW = plotW / displayed.size
                        val seriesCount = max(1, (if (showBudget) 1 else 0) + (if (showExpense) 1 else 0) + (if (showInvestment) 1 else 0))
                        val barW = min(14.dp.toPx(), (slotW * 0.68f) / seriesCount)
                        val gap = 2.5.dp.toPx()
                        val boxW = (slotW * 0.88f).coerceAtLeast(seriesCount * barW + 10.dp.toPx())
                        val barCorner = CornerRadius(barW / 2f, barW / 2f)
                        val selCorner = CornerRadius(10.dp.toPx())
                        val selStroke = Stroke(1.2.dp.toPx())
                        val labelStep = when {
                            displayed.size <= 8 -> 1
                            displayed.size <= 14 -> 2
                            else -> 3
                        }

                        val measuredLabels = displayed.indices.map { idx ->
                            val item = displayed[idx]
                            val mLabel = if (item.monthNumber in 1..12) SHORT_MONTH_MAP[item.monthNumber - 1] else item.month.take(3)
                            val show = idx % labelStep == 0 || idx == displayed.lastIndex
                            if (show) {
                                textMeasurer.measure(mLabel, monthNormalStyle) to textMeasurer.measure(mLabel, monthSelectedStyle)
                            } else null
                        }

                        onDrawBehind {
                            for (step in 0..3) {
                                val ratio = step / 3f
                                val y = baseY - ratio * plotH
                                drawLine(
                                    color = p.border,
                                    start = Offset(padLeft, y),
                                    end = Offset(padLeft + plotW, y),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = gridDash
                                )
                                val measured = yAxisMeasured[step]
                                drawText(
                                    measured,
                                    topLeft = Offset((padLeft - measured.size.width - 6.dp.toPx()).coerceAtLeast(0f), y - measured.size.height / 2f)
                                )
                            }

                            displayed.forEachIndexed { idx, item ->
                                val centerX = padLeft + idx * slotW + slotW * 0.5f
                                val isSelected = idx == selectedIdx
                                if (isSelected) {
                                    drawRoundRect(
                                        color = p.bgCardSecondary.copy(alpha = 0.72f),
                                        topLeft = Offset(centerX - boxW / 2f, padTop - 4.dp.toPx()),
                                        size = Size(boxW, plotH + 8.dp.toPx()),
                                        cornerRadius = selCorner
                                    )
                                    drawCircle(color = p.accentCyan, radius = 2.5.dp.toPx(), center = Offset(centerX, padTop + 2.dp.toPx()))
                                }

                                val totalBarsW = seriesCount * barW + (seriesCount - 1).coerceAtLeast(0) * gap
                                var curX = centerX - totalBarsW / 2f
                                if (showBudget) {
                                    if (item.budget > 0.0) {
                                        val bh = ((item.budget / maxVal) * plotH * barProgress).toFloat().coerceIn(2.dp.toPx(), plotH)
                                        drawRoundRect(color = p.sky, topLeft = Offset(curX, baseY - bh), size = Size(barW, bh), cornerRadius = barCorner)
                                    }
                                    curX += barW + gap
                                }
                                if (showExpense) {
                                    if (item.spend > 0.0) {
                                        val bh = ((item.spend / maxVal) * plotH * barProgress).toFloat().coerceIn(2.dp.toPx(), plotH)
                                        drawRoundRect(color = p.rose, topLeft = Offset(curX, baseY - bh), size = Size(barW, bh), cornerRadius = barCorner)
                                    }
                                    curX += barW + gap
                                }
                                if (showInvestment) {
                                    if (item.investment > 0.0) {
                                        val bh = ((item.investment / maxVal) * plotH * barProgress).toFloat().coerceIn(2.dp.toPx(), plotH)
                                        drawRoundRect(color = p.amber, topLeft = Offset(curX, baseY - bh), size = Size(barW, bh), cornerRadius = barCorner)
                                    }
                                }

                                val labelPair = measuredLabels[idx]
                                if (labelPair != null) {
                                    val mRes = if (isSelected) labelPair.second else labelPair.first
                                    drawText(
                                        mRes,
                                        topLeft = Offset(
                                            (centerX - mRes.size.width / 2f).coerceIn(padLeft, size.width - padRight - mRes.size.width),
                                            baseY + 6.dp.toPx()
                                        )
                                    )
                                }
                            }
                        }
                    }
            )
        }

        val sel = displayed.getOrNull(selectedIdx)
        if (sel != null) {
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = p.bgCardSecondary.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, p.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    val mFull = if (sel.monthNumber in 1..12) "${sel.month.ifBlank { SHORT_MONTH_MAP[sel.monthNumber - 1] }} ${sel.year}" else sel.month
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(mFull, color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        val isAct = sel.year == currentCycle.cycleYear && sel.monthNumber == currentCycle.cycleMonthNumber
                        if (isAct) {
                            Text("Active Cycle ★", color = p.mint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MiniCycleStat("Budget", FinMngrFormat.formatInr(sel.budget, privacyMasked, 0), p.sky, Modifier.weight(1f))
                        MiniCycleStat("Expense", FinMngrFormat.formatInr(sel.spend, privacyMasked, 0), p.rose, Modifier.weight(1f))
                        MiniCycleStat("Invested", FinMngrFormat.formatInr(sel.investment, privacyMasked, 0), p.amber, Modifier.weight(1f))
                        MiniCycleStat(
                            "Surplus",
                            FinMngrFormat.formatInr(sel.remainder, privacyMasked, 0),
                            if (sel.remainder >= 0) p.mint else p.rose,
                            Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniCycleStat(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, color = color.copy(alpha = 0.85f), fontSize = 10.sp, maxLines = 1)
        TnumText(value, color = color, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Immutable
private data class DayTrajectoryPoint(
    val dayNumber: Int,
    val displayDate: String,
    val dailyExpense: Double,
    val cumulativeExpense: Double,
    val isToday: Boolean,
    val isFuture: Boolean
)

@Composable
fun DailyTrajectoryChartCard(
    transactions: List<UiTransaction>,
    cycle: UiCycleSummary,
    privacyMasked: Boolean,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    val textMeasurer = rememberTextMeasurer()

    val points by produceState(initialValue = emptyList(), transactions, cycle) {
        value = withContext(Dispatchers.Default) {
            val cYear = cycle.cycleYear.takeIf { it > 1900 } ?: FinanceCoreMath.currentIstDate().year
            val cMonth = cycle.cycleMonthNumber.takeIf { it in 1..12 } ?: FinanceCoreMath.currentIstDate().monthValue
            val startDay = FinanceCoreMath.sanitizeCycleStartDay(cycle.cycleStartDay)
            val (start, end) = FinanceCoreMath.cycleBounds(cYear, cMonth, startDay)
            val today = FinanceCoreMath.currentIstDate()
            val fmt = DateTimeFormatter.ofPattern("dd MMM", Locale.US)

            val dailyTotals = HashMap<LocalDate, Double>(32)
            for (i in transactions.indices) {
                val tx = transactions[i]
                if (tx.cycleYear == cYear && tx.cycleMonth == cMonth && tx.isExpense) {
                    val parsed = FinanceCoreMath.parseFlexibleDate(tx.formattedDate)
                    if (parsed != null && !parsed.isBefore(start) && !parsed.isAfter(end)) {
                        val contrib = if (tx.debit != 0.0) -tx.debit else tx.debitWithoutSign
                        dailyTotals[parsed] = (dailyTotals[parsed] ?: 0.0) + contrib
                    }
                }
            }

            val out = ArrayList<DayTrajectoryPoint>(32)
            var cursor = start
            var dayNum = 1
            var cum = 0.0
            while (!cursor.isAfter(end)) {
                val daily = dailyTotals[cursor] ?: 0.0
                val future = cursor.isAfter(today)
                if (!future) cum += daily
                out.add(
                    DayTrajectoryPoint(
                        dayNumber = dayNum,
                        displayDate = cursor.format(fmt),
                        dailyExpense = daily,
                        cumulativeExpense = if (future) 0.0 else cum,
                        isToday = cursor == today,
                        isFuture = future
                    )
                )
                cursor = cursor.plusDays(1)
                dayNum++
            }
            out
        }
    }

    var selectedIdx by remember(points) {
        val tIdx = points.indexOfLast { it.isToday || !it.isFuture }
        mutableStateOf(tIdx.coerceAtLeast(0))
    }

    GlassCard(modifier = modifier, contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text("Daily Cycle Expense Curve", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("${FinanceCoreMath.formatCycleWindowLabel(cycle.cycleStartDay)} cumulative spend vs budget pace", color = p.textMuted, fontSize = 11.sp)
            }
            PillChip("Pace", dotColor = p.amber, textColor = p.amber, containerColor = p.amberBg)
        }

        Spacer(Modifier.height(14.dp))
        val validMaxIdx = remember(points) { points.indexOfLast { !it.isFuture }.coerceAtLeast(0) }
        val axisStyle = remember(p) { TextStyle(color = p.textMuted, fontSize = 9.sp) }
        val xLabelStyle = remember(p) { TextStyle(color = p.textSecondary, fontSize = 9.sp) }
        val tipTitleStyle = remember(p) { TextStyle(color = p.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
        val tipSubStyle = remember(p) { TextStyle(color = p.accentCyan, fontSize = 9.5.sp) }
        val density = LocalDensity.current
        val padLeftPx = with(density) { 52.dp.toPx() }
        val padRightPx = with(density) { 10.dp.toPx() }

        val selectedPoint = points.getOrNull(selectedIdx)
        val measuredDailyTooltip = remember(selectedPoint, privacyMasked, tipTitleStyle, tipSubStyle) {
            selectedPoint?.let { sel ->
                val line1 = "Day ${sel.dayNumber} (${sel.displayDate}) • ${FinMngrFormat.formatCompactInr(sel.dailyExpense, privacyMasked)}"
                val line2 = "Cumulative: ${FinMngrFormat.formatInr(sel.cumulativeExpense, privacyMasked, 0)}"
                textMeasurer.measure(line1, tipTitleStyle) to textMeasurer.measure(line2, tipSubStyle)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .chartScrubGestures(points, padLeftPx, padRightPx, points.lastIndex) { rawIdx ->
                    selectedIdx = rawIdx.coerceIn(0, validMaxIdx)
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        if (points.isEmpty()) return@drawWithCache onDrawBehind { }
                        val padLeft = padLeftPx
                        val padTop = 36.dp.toPx()
                        val padBottom = 26.dp.toPx()
                        val padRight = padRightPx
                        val plotW = (size.width - padLeft - padRight).coerceAtLeast(1f)
                        val plotH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                        val baseY = padTop + plotH

                        val validCount = points.count { !it.isFuture }.coerceAtLeast(1)
                        val latestActualCum = points[validCount - 1].cumulativeExpense
                        val projectedEndVal = if (validCount in 1 until points.size && latestActualCum > 0.0) {
                            (latestActualCum / validCount.toDouble()) * points.size.toDouble()
                        } else 0.0
                        var maxVal = max(1000.0, max(cycle.budget, projectedEndVal))
                        for (i in 0 until validCount) {
                            maxVal = max(maxVal, points[i].cumulativeExpense)
                        }
                        maxVal *= 1.12

                        val dashGrid = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))
                        val paceDash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
                        val yLabels = (0..2).map { step ->
                            val r = step / 2f
                            val y = baseY - r * plotH
                            val m = textMeasurer.measure(FinMngrFormat.formatCompactInr(maxVal * r, privacyMasked), axisStyle)
                            y to m
                        }

                        val slotW = plotW / points.size
                        val paceEndX = padLeft + (points.size - 1) * slotW + slotW * 0.5f
                        val paceEndY = (baseY - (cycle.budget / maxVal) * plotH).toFloat()

                        val curve = Path()
                        val fill = Path()
                        val fx = padLeft + slotW * 0.5f
                        val fy = (baseY - (points[0].cumulativeExpense / maxVal) * plotH).toFloat()
                        curve.moveTo(fx, fy)
                        fill.moveTo(fx, baseY)
                        fill.lineTo(fx, fy)
                        var px = fx
                        var py = fy
                        for (i in 1 until validCount) {
                            val cx = padLeft + i * slotW + slotW * 0.5f
                            val cy = (baseY - (points[i].cumulativeExpense / maxVal) * plotH).toFloat()
                            val mx = (px + cx) / 2f
                            curve.cubicTo(mx, py, mx, cy, cx, cy)
                            fill.cubicTo(mx, py, mx, cy, cx, cy)
                            px = cx
                            py = cy
                        }
                        fill.lineTo(px, baseY)
                        fill.close()

                        val fillBrush = Brush.verticalGradient(
                            listOf(p.accentCyan.copy(alpha = 0.28f), Color.Transparent),
                            startY = padTop,
                            endY = baseY
                        )
                        val curveStroke = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        val xLabels = points.indices.mapNotNull { i ->
                            val nearEnd = (points.lastIndex - i) in 1..3
                            if (i == 0 || i == points.lastIndex || (i % 6 == 0 && !nearEnd)) {
                                val cx = padLeft + i * slotW + slotW * 0.5f
                                val m = textMeasurer.measure("D${points[i].dayNumber}", xLabelStyle)
                                val tx = (cx - m.size.width / 2f).coerceIn(padLeft, size.width - padRight - m.size.width)
                                tx to m
                            } else null
                        }

                        onDrawBehind {
                            yLabels.forEach { (y, m) ->
                                drawLine(p.border, Offset(padLeft, y), Offset(padLeft + plotW, y), 1.dp.toPx(), pathEffect = dashGrid)
                                drawText(m, topLeft = Offset((padLeft - m.size.width - 6.dp.toPx()).coerceAtLeast(0f), y - m.size.height / 2f))
                            }
                            if (cycle.budget > 0) {
                                drawLine(
                                    color = p.amber,
                                    start = Offset(padLeft + slotW * 0.5f, baseY),
                                    end = Offset(paceEndX, paceEndY),
                                    strokeWidth = 1.4.dp.toPx(),
                                    pathEffect = paceDash
                                )
                            }
                            drawPath(fill, brush = fillBrush)
                            drawPath(curve, color = p.accentCyan, style = curveStroke)
                            if (projectedEndVal > 0.0 && validCount < points.size) {
                                val projColor = if (cycle.budget > 0.0 && projectedEndVal > cycle.budget) p.rose else p.mint
                                val endProjY = (baseY - (projectedEndVal / maxVal) * plotH).toFloat().coerceIn(padTop, baseY)
                                drawLine(
                                    color = projColor.copy(alpha = 0.78f),
                                    start = Offset(px, py),
                                    end = Offset(paceEndX, endProjY),
                                    strokeWidth = 1.6.dp.toPx(),
                                    pathEffect = paceDash
                                )
                                drawCircle(projColor, 3.2.dp.toPx(), Offset(paceEndX, endProjY))
                            }
                            xLabels.forEach { (tx, m) ->
                                drawText(m, topLeft = Offset(tx, baseY + 6.dp.toPx()))
                            }

                            val sel = points.getOrNull(selectedIdx) ?: return@onDrawBehind
                            val (m1, m2) = measuredDailyTooltip ?: return@onDrawBehind
                            val sx = padLeft + selectedIdx * slotW + slotW * 0.5f
                            val sy = (baseY - (sel.cumulativeExpense / maxVal) * plotH).toFloat()
                            drawLine(p.accentCyan.copy(alpha = 0.65f), Offset(sx, padTop), Offset(sx, baseY), 1.dp.toPx())
                            drawCircle(p.accentCyan, 4.5.dp.toPx(), Offset(sx, sy))

            val bw = max(m1.size.width, m2.size.width) + 18.dp.toPx()
            val bh = m1.size.height + m2.size.height + 10.dp.toPx()
            val bx = (sx - bw / 2f).coerceIn(padLeft, size.width - padRight - bw)
            val by = 2.dp.toPx()
            drawRoundRect(p.bgCardSecondary, Offset(bx, by), Size(bw, bh), CornerRadius(8.dp.toPx()))
            drawRoundRect(p.borderLuminous, Offset(bx, by), Size(bw, bh), CornerRadius(8.dp.toPx()), style = Stroke(0.8.dp.toPx()))
            drawText(m1, topLeft = Offset(bx + 9.dp.toPx(), by + 4.dp.toPx()))
            drawText(m2, topLeft = Offset(bx + 9.dp.toPx(), by + 4.dp.toPx() + m1.size.height))
                        }
                    }
            )
        }
    }
}

@Immutable
private data class PortfolioCurvePoint(
    val dateLabel: String,
    val invested: Double,
    val valuation: Double
)

@Composable
fun HoldingsGrowthChartCard(
    mfTransactions: List<UiMfTransaction>,
    holdings: List<UiHolding>,
    selectedSavingsType: String?,
    privacyMasked: Boolean,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    val textMeasurer = rememberTextMeasurer()
    var rangeMode by remember { mutableStateOf("All") }

    val curve by produceState(initialValue = emptyList(), mfTransactions, holdings, selectedSavingsType, rangeMode) {
        value = withContext(Dispatchers.Default) {
            val filteredTxs = mfTransactions.filter { tx ->
                selectedSavingsType == null || tx.subCategory.equals(selectedSavingsType, true)
            }.mapNotNull { tx ->
                val d = FinanceCoreMath.parseFlexibleDate(tx.formattedDate) ?: return@mapNotNull null
                d to tx
            }.sortedBy { it.first }

            val filteredHoldings = holdings.filter { h ->
                selectedSavingsType == null || h.savingsType.equals(selectedSavingsType, true)
            }
            val currentVal = filteredHoldings.sumOf { it.currentValue }
            val currentInv = filteredHoldings.sumOf { it.investedValue }

            if (filteredTxs.isEmpty()) {
                return@withContext if (currentVal > 0 || currentInv > 0) {
                    listOf(PortfolioCurvePoint("Current", currentInv, currentVal))
                } else emptyList()
            }

            val today = FinanceCoreMath.currentIstDate()
            val cutoff = when (rangeMode) {
                "6M" -> today.minusMonths(6)
                "1Y" -> today.minusYears(1)
                else -> LocalDate.MIN
            }
            val fmt = DateTimeFormatter.ofPattern("dd MMM yy", Locale.US)

            val grouped = filteredTxs.groupBy { it.first }
            val sortedDates = grouped.keys.sorted()
            var runningInv = 0.0
            val fullSeries = ArrayList<Triple<LocalDate, Double, Double>>()
            for (d in sortedDates) {
                grouped[d]?.forEach { (_, tx) ->
                    val delta = if (tx.isRedeem) -tx.displayAmount else (if (tx.actualInvested > 0) tx.actualInvested else tx.displayAmount)
                    runningInv = max(0.0, runningInv + delta)
                }
                fullSeries.add(Triple(d, runningInv, runningInv))
            }
            val ratio = if (runningInv > 0) currentVal / runningInv else 1.0
            val estSeries = fullSeries.mapIndexed { idx, (d, inv, _) ->
                val estVal = if (idx == fullSeries.lastIndex) currentVal else inv * (1.0 + (ratio - 1.0) * (idx.toDouble() / fullSeries.size.coerceAtLeast(1)))
                Triple(d, inv, estVal)
            }

            val baselineBeforeCutoff = estSeries.lastOrNull { it.first.isBefore(cutoff) }
            val insideCutoff = estSeries.filter { !it.first.isBefore(cutoff) }
            val windowPoints = buildList {
                if (baselineBeforeCutoff != null && insideCutoff.size < estSeries.size) {
                    add(Triple(cutoff, baselineBeforeCutoff.second, baselineBeforeCutoff.third))
                }
                addAll(insideCutoff)
                if (isEmpty() && estSeries.isNotEmpty()) add(estSeries.last())
            }

            val out = windowPoints.map { (d, inv, v) -> PortfolioCurvePoint(d.format(fmt), inv, v) }.toMutableList()
            if (currentVal > 0) {
                out.add(PortfolioCurvePoint("Today", currentInv, currentVal))
            }
            out
        }
    }

    var selectedIdx by remember(curve) { mutableStateOf(curve.lastIndex.coerceAtLeast(0)) }

    GlassCard(modifier = modifier, contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text("Portfolio Trajectory", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(selectedSavingsType ?: "All Holdings", color = p.textMuted, fontSize = 11.sp)
            }
            RangePillRow(rangeMode, listOf("6M", "1Y", "All")) { rangeMode = it }
        }

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillChip("Valuation", dotColor = p.mint, textColor = p.mint, containerColor = p.greenBg)
            PillChip("Invested", dotColor = p.amber, textColor = p.amber, containerColor = p.amberBg)
        }

        Spacer(Modifier.height(10.dp))
        val axisStyle = remember(p) { TextStyle(color = p.textMuted, fontSize = 9.sp) }
        val xLabelStyle = remember(p) { TextStyle(color = p.textMuted, fontSize = 8.5.sp) }
        val tipTitleStyle = remember(p) { TextStyle(color = p.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
        val tipSubStyle = remember(p) { TextStyle(color = p.amber, fontSize = 9.5.sp) }
        val density = LocalDensity.current
        val padLeftPx = with(density) { 52.dp.toPx() }
        val padRightPx = with(density) { 10.dp.toPx() }

        val selectedCurvePt = curve.getOrNull(selectedIdx)
        val measuredCurveTooltip = remember(selectedCurvePt, privacyMasked, tipTitleStyle, tipSubStyle) {
            selectedCurvePt?.let { sel ->
                val t1 = "${sel.dateLabel} • Val: ${FinMngrFormat.formatInr(sel.valuation, privacyMasked, 0)}"
                val t2 = "Invested: ${FinMngrFormat.formatInr(sel.invested, privacyMasked, 0)}"
                textMeasurer.measure(t1, tipTitleStyle) to textMeasurer.measure(t2, tipSubStyle)
            }
        }

        if (curve.size < 2) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.bgCardSecondary.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TnumText(
                        FinMngrFormat.formatInr(curve.firstOrNull()?.valuation ?: 0.0, privacyMasked, 0),
                        color = p.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Add more MF trades to plot growth over time",
                        color = p.textMuted,
                        fontSize = 11.5.sp
                    )
                }
            }
            return@GlassCard
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(196.dp)
                .chartScrubGestures(curve, padLeftPx, padRightPx, curve.lastIndex) {
                    selectedIdx = it
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        if (curve.isEmpty()) return@drawWithCache onDrawBehind { }
                        val padLeft = padLeftPx
                        val padTop = 36.dp.toPx()
                        val padBottom = 26.dp.toPx()
                        val padRight = padRightPx
                        val plotW = (size.width - padLeft - padRight).coerceAtLeast(1f)
                        val plotH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                        val baseY = padTop + plotH

                        var maxVal = 1.0
                        curve.forEach { pt -> maxVal = max(maxVal, max(pt.invested, pt.valuation)) }
                        maxVal *= 1.12

                        val dash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))
                        val yLabels = (0..2).map { s ->
                            val r = s / 2f
                            val y = baseY - r * plotH
                            val m = textMeasurer.measure(FinMngrFormat.formatCompactInr(maxVal * r, privacyMasked), axisStyle)
                            y to m
                        }

                        val stepX = if (curve.size > 1) plotW / (curve.size - 1) else 0f
                        val valPath = Path()
                        val invPath = Path()
                        val fill = Path()
                        var prevX = 0f
                        var prevYVal = 0f
                        var prevYInv = 0f
                        curve.forEachIndexed { idx, pt ->
                            val x = padLeft + idx * stepX
                            val yVal = (baseY - (pt.valuation / maxVal) * plotH).toFloat()
                            val yInv = (baseY - (pt.invested / maxVal) * plotH).toFloat()
                            if (idx == 0) {
                                valPath.moveTo(x, yVal)
                                invPath.moveTo(x, yInv)
                                fill.moveTo(x, baseY)
                                fill.lineTo(x, yVal)
                            } else {
                                val midX = (prevX + x) * 0.5f
                                valPath.cubicTo(midX, prevYVal, midX, yVal, x, yVal)
                                invPath.cubicTo(midX, prevYInv, midX, yInv, x, yInv)
                                fill.cubicTo(midX, prevYVal, midX, yVal, x, yVal)
                            }
                            prevX = x
                            prevYVal = yVal
                            prevYInv = yInv
                        }
                        val lastX = padLeft + (curve.size - 1) * stepX
                        fill.lineTo(lastX, baseY)
                        fill.close()

                        val fillBrush = Brush.verticalGradient(listOf(p.mint.copy(alpha = 0.25f), Color.Transparent), startY = padTop, endY = baseY)
                        val valStroke = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        val invStroke = Stroke(1.5.dp.toPx(), pathEffect = dash)
                        val tickIndices = buildList {
                            add(0)
                            if (curve.size >= 4) add(curve.lastIndex / 2)
                            if (curve.lastIndex > 0) add(curve.lastIndex)
                        }
                        val xLabels = tickIndices.map { idx ->
                            val cx = padLeft + idx * stepX
                            val m = textMeasurer.measure(curve[idx].dateLabel, xLabelStyle)
                            val tx = (cx - m.size.width / 2f).coerceIn(padLeft, size.width - padRight - m.size.width)
                            tx to m
                        }

                        onDrawBehind {
                            yLabels.forEach { (y, m) ->
                                drawLine(p.border, Offset(padLeft, y), Offset(padLeft + plotW, y), 1.dp.toPx(), pathEffect = dash)
                                drawText(m, topLeft = Offset((padLeft - m.size.width - 6.dp.toPx()).coerceAtLeast(0f), y - m.size.height / 2f))
                            }
                            drawPath(fill, brush = fillBrush)
                            drawPath(invPath, p.amber.copy(alpha = 0.85f), style = invStroke)
                            drawPath(valPath, p.mint, style = valStroke)
                            xLabels.forEach { (tx, m) ->
                                drawText(m, topLeft = Offset(tx, baseY + 6.dp.toPx()))
                            }

                            val sel = curve.getOrNull(selectedIdx) ?: return@onDrawBehind
                            val (m1, m2) = measuredCurveTooltip ?: return@onDrawBehind
                            val sx = padLeft + selectedIdx * stepX
                            val sy = (baseY - (sel.valuation / maxVal) * plotH).toFloat()
                            drawLine(p.mint.copy(alpha = 0.6f), Offset(sx, padTop), Offset(sx, baseY), 1.dp.toPx())
                            drawCircle(p.mint.copy(alpha = 0.28f), 8.dp.toPx(), Offset(sx, sy))
                            drawCircle(p.mint, 4.5.dp.toPx(), Offset(sx, sy))

                            val bw = max(m1.size.width, m2.size.width) + 18.dp.toPx()
                            val bh = m1.size.height + m2.size.height + 10.dp.toPx()
                            val bx = (sx - bw / 2f).coerceIn(padLeft, size.width - padRight - bw)
                            drawRoundRect(p.bgCard, Offset(bx, 2.dp.toPx()), Size(bw, bh), CornerRadius(8.dp.toPx()))
                            drawRoundRect(p.mint, Offset(bx, 2.dp.toPx()), Size(bw, bh), CornerRadius(8.dp.toPx()), style = Stroke(1.dp.toPx()))
                            drawText(m1, topLeft = Offset(bx + 9.dp.toPx(), 6.dp.toPx()))
                            drawText(m2, topLeft = Offset(bx + 9.dp.toPx(), 6.dp.toPx() + m1.size.height))
                        }
                    }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HoldingsAllocationCard(
    breakdown: List<UiSavingsBreakdown>,
    selectedSavingsType: String?,
    privacyMasked: Boolean,
    onSelectBucket: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    val totalVal = remember(breakdown) { breakdown.sumOf { it.currentValuation }.coerceAtLeast(0.0) }
    if (breakdown.isEmpty() || totalVal <= 0.0) return

    val bucketColors = remember(p) { playfulSeriesColors(p) }
    val sorted = remember(breakdown) { breakdown.sortedByDescending { it.currentValuation } }

    GlassCard(modifier = modifier, contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Bucket Allocation", color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            Text(
                FinMngrFormat.formatInr(totalVal, privacyMasked, 0),
                color = p.textSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(100.dp))
        ) {
            val gapPx = if (sorted.size > 1) 2.dp.toPx() else 0f
            val usableW = (size.width - gapPx * (sorted.size - 1)).coerceAtLeast(1f)
            var curX = 0f
            sorted.forEachIndexed { idx, bucket ->
                val frac = (bucket.currentValuation / totalVal).toFloat().coerceIn(0f, 1f)
                val segW = usableW * frac
                val col = bucketColors[idx % bucketColors.size]
                val dimmed = selectedSavingsType != null && !selectedSavingsType.equals(bucket.name, true)
                drawRect(
                    color = if (dimmed) col.copy(alpha = 0.28f) else col,
                    topLeft = Offset(curX, 0f),
                    size = Size(segW.coerceAtLeast(2.dp.toPx()), size.height)
                )
                curX += segW + gapPx
            }
        }
        Spacer(Modifier.height(12.dp))
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val fillRow = maxWidth >= 600.dp && sorted.size in 1..4
            val bucketCard: @Composable (Int, UiSavingsBreakdown, Modifier) -> Unit = { idx, bucket, cardMod ->
                val col = bucketColors[idx % bucketColors.size]
                val pct = (bucket.currentValuation / totalVal) * 100.0
                val active = selectedSavingsType.equals(bucket.name, true)
                Column(
                    modifier = cardMod
                        .clip(RoundedCornerShape(14.dp))
                        .background(col.copy(alpha = if (active) (if (p.isDark) 0.24f else 0.18f) else (if (p.isDark) 0.11f else 0.08f)))
                        .clickable { onSelectBucket(if (active) null else bucket.name) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(col))
                            Text(
                                bucket.name,
                                color = p.textPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text("${FinMngrFormat.formatDecimal(pct, 0)}%", color = col, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                    TnumText(FinMngrFormat.formatCompactInr(bucket.currentValuation, privacyMasked), p.textPrimary, 14.sp, FontWeight.Bold)
                    Text(
                        "${if (bucket.oneDayChange >= 0) "+" else ""}${FinMngrFormat.formatCompactInr(bucket.oneDayChange, privacyMasked)} today",
                        color = if (bucket.oneDayChange >= 0) p.mint else p.rose,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
            if (fillRow) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    sorted.forEachIndexed { idx, bucket ->
                        bucketCard(idx, bucket, Modifier.weight(1f))
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    sorted.forEachIndexed { idx, bucket ->
                        bucketCard(idx, bucket, Modifier.width(178.dp))
                    }
                }
            }
        }
    }
}

/** Compact gradient-filled spend sparkline embedded in the Overview hero card. */
@Composable
fun CycleSpendSparkline(
    transactions: List<UiTransaction>,
    currentCycle: UiCycleSummary,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    val points = remember(transactions, currentCycle.cycleYear, currentCycle.cycleMonthNumber) {
        val byDay = linkedMapOf<Long, Double>()
        transactions.forEach { tx ->
            if (tx.cycleYear == currentCycle.cycleYear &&
                tx.cycleMonth == currentCycle.cycleMonthNumber &&
                tx.isExpense
            ) {
                val spend = if (tx.debitWithoutSign > 0.0) tx.debitWithoutSign else max(0.0, -tx.effectiveAmount)
                if (spend > 0.0) {
                    byDay[tx.epochDay] = (byDay[tx.epochDay] ?: 0.0) + spend
                }
            }
        }
        val sortedDays = byDay.entries.sortedBy { it.key }.takeLast(16)
        if (sortedDays.isEmpty()) {
            emptyList()
        } else {
            var running = 0.0
            buildList {
                add(0f)
                sortedDays.forEach { entry ->
                    running += entry.value
                    add(running.toFloat())
                }
            }
        }
    }
    val p = FinMngrThemeTokens.palette
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 2f || h <= 2f) return@Canvas
        if (points.size < 2) {
            drawLine(
                color = p.border,
                start = Offset(0f, h * 0.78f),
                end = Offset(w, h * 0.78f),
                strokeWidth = 1.4.dp.toPx(),
                cap = StrokeCap.Round
            )
            return@Canvas
        }
        val maxVal = (points.maxOrNull() ?: 1f).coerceAtLeast(1f)
        val padTop = 5.dp.toPx()
        val padBot = 3.dp.toPx()
        val plotH = (h - padTop - padBot).coerceAtLeast(1f)
        val refDash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
        drawLine(p.border, Offset(0f, padTop + plotH * 0.5f), Offset(w, padTop + plotH * 0.5f), 0.75.dp.toPx(), pathEffect = refDash)
        drawLine(p.border, Offset(0f, h - padBot), Offset(w, h - padBot), 0.75.dp.toPx())
        val coords = points.mapIndexed { idx, v ->
            val x = (idx.toFloat() / (points.size - 1).coerceAtLeast(1)) * w
            val y = padTop + (1f - (v / maxVal).coerceIn(0f, 1f)) * plotH
            Offset(x, y)
        }
        val strokePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 1 until coords.size) {
                val prev = coords[i - 1]
                val curr = coords[i]
                val midX = (prev.x + curr.x) * 0.5f
                cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
            }
        }
        val fillPath = Path().apply {
            addPath(strokePath)
            lineTo(coords.last().x, h)
            lineTo(coords.first().x, h)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = if (p.isDark) 0.34f else 0.24f), Color.Transparent),
                startY = 0f,
                endY = h
            )
        )
        drawPath(
            path = strokePath,
            color = lineColor,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val tip = coords.last()
        drawCircle(color = lineColor.copy(alpha = 0.34f), radius = 6.5.dp.toPx(), center = tip)
        drawCircle(color = lineColor, radius = 3.dp.toPx(), center = tip)
    }
}

/** Circular pace gauge comparing budget spent fraction against cycle days elapsed. */
@Composable
fun CyclePaceGaugeRing(
    spendFrac: Float,
    elapsedFrac: Float,
    isOverBudget: Boolean,
    onColorHero: Boolean = false,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    val ringColor = if (onColorHero) {
        Color.White
    } else when {
        isOverBudget -> p.rose
        spendFrac > elapsedFrac + 0.12f -> p.amber
        else -> p.accentCyan
    }
    val ringEndColor = if (onColorHero) {
        Color(0xFFD9FFF5)
    } else when {
        isOverBudget -> Color(0xFFFF9B54)
        spendFrac > elapsedFrac + 0.12f -> p.rose
        else -> p.sky
    }
    val trackCol = if (onColorHero) Color.White.copy(alpha = 0.24f) else p.bgPill
    val labelColor = if (onColorHero) Color.White else p.textPrimary
    val subColor = if (onColorHero) Color.White.copy(alpha = 0.80f) else p.textMuted
    val animSpend by animateFloatAsState(
        targetValue = spendFrac.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 520),
        label = "pace_spend"
    )
    val pctLabel = "${(spendFrac * 100f).toInt().coerceAtLeast(0)}%"
    Box(modifier = modifier.size(74.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = (if (onColorHero) 8.5.dp else 7.5.dp).toPx()
            val inset = strokePx / 2f + 2.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = trackCol,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animSpend > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(ringColor, ringEndColor, ringColor)),
                    startAngle = -90f,
                    sweepAngle = animSpend * 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
            val angleRad = Math.toRadians((-90.0 + (elapsedFrac.coerceIn(0f, 1f) * 360.0)))
            val cx = size.width / 2f
            val cy = size.height / 2f
            val dotR = arcSize.width / 2f
            val dotCenter = Offset(cx + (kotlin.math.cos(angleRad) * dotR).toFloat(), cy + (kotlin.math.sin(angleRad) * dotR).toFloat())
            drawCircle(
                color = if (onColorHero) Color.Black.copy(alpha = 0.25f) else p.bgCard,
                radius = 4.6.dp.toPx(),
                center = dotCenter
            )
            drawCircle(
                color = if (onColorHero) Color(0xFFFFE57F) else p.textPrimary.copy(alpha = 0.85f),
                radius = 2.6.dp.toPx(),
                center = dotCenter
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            TnumText(pctLabel, color = labelColor, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text("used", color = subColor, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Donut chart displaying top 5 spending categories (+ Other) with tap-to-filter legend. */
@Composable
fun CategoryDonutChartCard(
    tracker: List<UiExpenseTracker>,
    privacyMasked: Boolean,
    onSelectCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    val slices = remember(tracker) {
        val positive = tracker.filter { it.currentMonthCost > 0.01 }.sortedByDescending { it.currentMonthCost }
        if (positive.isEmpty()) return@remember emptyList()
        if (positive.size <= 5) {
            positive.map { it.subCategory.ifBlank { it.expenseType } to it.currentMonthCost }
        } else {
            val top = positive.take(5).map { it.subCategory.ifBlank { it.expenseType } to it.currentMonthCost }
            val otherSum = positive.drop(5).sumOf { it.currentMonthCost }
            if (otherSum > 0.01) top + ("Other" to otherSum) else top
        }
    }
    val total = remember(slices) { slices.sumOf { it.second }.coerceAtLeast(0.0) }
    if (slices.isEmpty() || total <= 0.0) return

    val colors = remember(p) { playfulSeriesColors(p) }
    val reducedMotion = FinMngrUiPrefsStore.reducedMotion
    val donutReveal = remember(slices) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(slices, reducedMotion) {
        if (reducedMotion) donutReveal.snapTo(1f)
        else {
            donutReveal.snapTo(0f)
            donutReveal.animateTo(1f, tween(durationMillis = 560, easing = FastOutSlowInEasing))
        }
    }
    val sweepScale = donutReveal.value

    GlassCard(modifier = modifier, contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Top Spending Breakdown", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Tap a category to view entries", color = p.textMuted, fontSize = 10.5.sp)
            }
            Text("${slices.size} groups", color = p.textMuted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(14.dp))
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val stacked = maxWidth < 500.dp
            val donut: @Composable () -> Unit = {
                Box(modifier = Modifier.size(110.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 14.dp.toPx()
                        val inset = strokePx / 2f
                        val arcSize = Size(size.width - strokePx, size.height - strokePx)
                        val topLeft = Offset(inset, inset)
                        val gapDeg = if (slices.size > 1) 2.5f else 0f
                        var startDeg = -90f
                        slices.forEachIndexed { idx, (_, value) ->
                            val rawSweep = ((value / total) * 360.0).toFloat() * sweepScale
                            val drawSweep = (rawSweep - gapDeg).coerceAtLeast(if (sweepScale > 0.05f) 1.5f else 0f)
                            drawArc(
                                color = colors[idx % colors.size],
                                startAngle = startDeg,
                                sweepAngle = drawSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                            )
                            startDeg += rawSweep
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("TRACKED", color = p.textMuted, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                        TnumText(
                            FinMngrFormat.formatCompactInr(total, privacyMasked),
                            color = p.textPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
            val legend: @Composable (Modifier) -> Unit = { legendMod ->
                Column(
                    modifier = legendMod,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    slices.forEachIndexed { idx, (label, value) ->
                        val col = colors[idx % colors.size]
                        val pct = ((value / total) * 100.0).toInt()
                        val catVis = resolveCategoryVisual(label, "Expense", false, -value, p)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = label != "Other") { onSelectCategory(label) }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(col.copy(alpha = if (p.isDark) 0.18f else 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.material3.Icon(
                                    imageVector = catVis.icon,
                                    contentDescription = null,
                                    tint = col,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = label,
                                color = p.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = if (stacked) Modifier.weight(1f) else Modifier.width(120.dp)
                            )
                            Box(
                                modifier = (if (stacked) Modifier.width(56.dp) else Modifier.weight(1f))
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(p.bgCardSecondary)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((value / total).toFloat().coerceIn(0.02f, 1f))
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(col)
                                )
                            }
                            Text(
                                text = "$pct%",
                                color = p.textMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.width(34.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.End
                            )
                            TnumText(
                                text = FinMngrFormat.formatCompactInr(value, privacyMasked),
                                color = p.textPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                modifier = Modifier.width(54.dp),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            if (stacked) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    donut()
                    legend(Modifier.fillMaxWidth())
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    donut()
                    legend(Modifier.weight(1f))
                }
            }
        }
    }
}
