package com.samiy.financemanager.ui.charts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.ui.components.GlassCard
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.UiBudget
import com.samiy.financemanager.ui.model.UiCycleSummary
import com.samiy.financemanager.ui.model.UiHolding
import com.samiy.financemanager.ui.model.UiMfTransaction
import com.samiy.financemanager.ui.model.UiTransaction
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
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
        border = BorderStroke(1.dp, p.border)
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
                        color = if (active) (if (p.isDark) Color.Black else Color.White) else p.textSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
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
                textColor = if (showBudget) p.sky else p.textMuted,
                containerColor = if (showBudget) p.blueBg else p.bgPill,
                borderColor = if (showBudget) p.sky.copy(alpha = 0.45f) else p.border,
                onClick = { showBudget = !showBudget }
            )
            PillChip(
                label = "Expense",
                dotColor = p.rose,
                textColor = if (showExpense) p.rose else p.textMuted,
                containerColor = if (showExpense) p.redBg else p.bgPill,
                borderColor = if (showExpense) p.rose.copy(alpha = 0.45f) else p.border,
                onClick = { showExpense = !showExpense }
            )
            PillChip(
                label = "Investment",
                dotColor = p.amber,
                textColor = if (showInvestment) p.amber else p.textMuted,
                containerColor = if (showInvestment) p.amberBg else p.bgPill,
                borderColor = if (showInvestment) p.amber.copy(alpha = 0.45f) else p.border,
                onClick = { showInvestment = !showInvestment }
            )
        }

        Spacer(Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .pointerInput(displayed) {
                    detectTapGestures { offset ->
                        selectedIdx = pickIndexFromX(
                            offset.x,
                            size.width.toFloat(),
                            52.dp.toPx(),
                            10.dp.toPx(),
                            displayed.lastIndex
                        )
                    }
                }
                .pointerInput(displayed) {
                    detectHorizontalDragGestures { change, _ ->
                        selectedIdx = pickIndexFromX(
                            change.position.x,
                            size.width.toFloat(),
                            52.dp.toPx(),
                            10.dp.toPx(),
                            displayed.lastIndex
                        )
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (displayed.isEmpty()) return@Canvas
                val padLeft = 52.dp.toPx()
                val padTop = 14.dp.toPx()
                val padBottom = 26.dp.toPx()
                val padRight = 10.dp.toPx()
                val plotW = (size.width - padLeft - padRight).coerceAtLeast(1f)
                val plotH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                val baseY = padTop + plotH

                var maxVal = 1.0
                displayed.forEach { b ->
                    if (showBudget) maxVal = max(maxVal, b.budget)
                    if (showExpense) maxVal = max(maxVal, b.spend)
                    if (showInvestment) maxVal = max(maxVal, b.investment)
                }
                maxVal *= 1.15

                val gridDash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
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
                    val label = FinMngrFormat.formatCompactInr(maxVal * ratio, privacyMasked)
                    val measured = textMeasurer.measure(label, TextStyle(color = p.textMuted, fontSize = 9.sp))
                    drawText(
                        measured,
                        topLeft = Offset((padLeft - measured.size.width - 6.dp.toPx()).coerceAtLeast(0f), y - measured.size.height / 2f)
                    )
                }

                val slotW = plotW / displayed.size
                val seriesCount = max(1, (if (showBudget) 1 else 0) + (if (showExpense) 1 else 0) + (if (showInvestment) 1 else 0))
                val barW = min(14.dp.toPx(), (slotW * 0.68f) / seriesCount)
                val gap = 2.5.dp.toPx()

                displayed.forEachIndexed { idx, item ->
                    val centerX = padLeft + idx * slotW + slotW * 0.5f
                    val isSelected = idx == selectedIdx
                    if (isSelected) {
                        val boxW = (slotW * 0.88f).coerceAtLeast(seriesCount * barW + 10.dp.toPx())
                        drawRoundRect(
                            color = p.bgCardSecondary.copy(alpha = 0.65f),
                            topLeft = Offset(centerX - boxW / 2f, padTop - 4.dp.toPx()),
                            size = Size(boxW, plotH + 8.dp.toPx()),
                            cornerRadius = CornerRadius(10.dp.toPx())
                        )
                        drawRoundRect(
                            color = p.sky.copy(alpha = 0.65f),
                            topLeft = Offset(centerX - boxW / 2f, padTop - 4.dp.toPx()),
                            size = Size(boxW, plotH + 8.dp.toPx()),
                            cornerRadius = CornerRadius(10.dp.toPx()),
                            style = Stroke(1.2.dp.toPx())
                        )
                        drawCircle(color = p.mint, radius = 3.dp.toPx(), center = Offset(centerX, padTop + 3.dp.toPx()))
                    }

                    val bars = buildList {
                        if (showBudget) add(item.budget to p.sky)
                        if (showExpense) add(item.spend to p.rose)
                        if (showInvestment) add(item.investment to p.amber)
                    }
                    val totalBarsW = bars.size * barW + (bars.size - 1).coerceAtLeast(0) * gap
                    var curX = centerX - totalBarsW / 2f
                    bars.forEach { (value, barColor) ->
                        if (value > 0.0) {
                            val bh = ((value / maxVal) * plotH).toFloat().coerceIn(3.dp.toPx(), plotH)
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(curX, baseY - bh),
                                size = Size(barW, bh),
                                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                            )
                        }
                        curX += barW + gap
                    }

                    val mLabel = if (item.monthNumber in 1..12) SHORT_MONTH_MAP[item.monthNumber - 1]
                    else item.month.take(3)
                    val labelStep = when {
                        displayed.size <= 8 -> 1
                        displayed.size <= 14 -> 2
                        else -> 3
                    }
                    if (idx % labelStep == 0 || idx == displayed.lastIndex) {
                        val mRes = textMeasurer.measure(
                            mLabel,
                            TextStyle(
                                color = if (isSelected) p.textPrimary else p.textSecondary,
                                fontSize = 9.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        )
                        drawText(mRes, topLeft = Offset((centerX - mRes.size.width / 2f).coerceIn(padLeft, size.width - padRight - mRes.size.width), baseY + 6.dp.toPx()))
                    }
                }
            }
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

    val points = remember(transactions, cycle) {
        val cYear = cycle.cycleYear.takeIf { it > 1900 } ?: FinanceCoreMath.currentIstDate().year
        val cMonth = cycle.cycleMonthNumber.takeIf { it in 1..12 } ?: FinanceCoreMath.currentIstDate().monthValue
        val start = LocalDate.of(cYear, cMonth, 6)
        val nextMonth = if (cMonth == 12) 1 else cMonth + 1
        val nextYear = if (cMonth == 12) cYear + 1 else cYear
        val end = LocalDate.of(nextYear, nextMonth, 5)
        val today = FinanceCoreMath.currentIstDate()
        val fmt = DateTimeFormatter.ofPattern("dd MMM", Locale.US)

        val dailyTotals = HashMap<LocalDate, Double>()
        transactions.forEach { tx ->
            if (tx.cycleYear == cYear && tx.cycleMonth == cMonth && tx.isExpense) {
                val parsed = FinanceCoreMath.parseFlexibleDate(tx.formattedDate)
                if (parsed != null && !parsed.isBefore(start) && !parsed.isAfter(end)) {
                    val contrib = if (tx.debit != 0.0) -tx.debit else tx.debitWithoutSign
                    dailyTotals[parsed] = (dailyTotals[parsed] ?: 0.0) + contrib
                }
            }
        }

        val out = ArrayList<DayTrajectoryPoint>()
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
                Text("6th-to-5th cumulative spend vs budget pace", color = p.textMuted, fontSize = 11.sp)
            }
            PillChip("Pace", dotColor = p.amber, textColor = p.amber, containerColor = p.amberBg)
        }

        Spacer(Modifier.height(14.dp))
        val validMaxIdx = remember(points) { points.indexOfLast { !it.isFuture }.coerceAtLeast(0) }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .pointerInput(points, validMaxIdx) {
                    detectTapGestures { offset ->
                        val rawIdx = pickIndexFromX(offset.x, size.width.toFloat(), 52.dp.toPx(), 10.dp.toPx(), points.lastIndex)
                        selectedIdx = rawIdx.coerceIn(0, validMaxIdx)
                    }
                }
                .pointerInput(points, validMaxIdx) {
                    detectHorizontalDragGestures { change, _ ->
                        val rawIdx = pickIndexFromX(change.position.x, size.width.toFloat(), 52.dp.toPx(), 10.dp.toPx(), points.lastIndex)
                        selectedIdx = rawIdx.coerceIn(0, validMaxIdx)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (points.isEmpty()) return@Canvas
                val padLeft = 52.dp.toPx()
                val padTop = 36.dp.toPx()
                val padBottom = 26.dp.toPx()
                val padRight = 10.dp.toPx()
                val plotW = (size.width - padLeft - padRight).coerceAtLeast(1f)
                val plotH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                val baseY = padTop + plotH

                val validCount = points.count { !it.isFuture }.coerceAtLeast(1)
                var maxVal = max(1000.0, cycle.budget)
                for (i in 0 until validCount) {
                    maxVal = max(maxVal, points[i].cumulativeExpense)
                }
                maxVal *= 1.12

                val dashGrid = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))
                for (step in 0..2) {
                    val r = step / 2f
                    val y = baseY - r * plotH
                    drawLine(p.border, Offset(padLeft, y), Offset(padLeft + plotW, y), 1.dp.toPx(), pathEffect = dashGrid)
                    val label = FinMngrFormat.formatCompactInr(maxVal * r, privacyMasked)
                    val m = textMeasurer.measure(label, TextStyle(color = p.textMuted, fontSize = 9.sp))
                    drawText(m, topLeft = Offset((padLeft - m.size.width - 6.dp.toPx()).coerceAtLeast(0f), y - m.size.height / 2f))
                }

                val slotW = plotW / points.size
                if (cycle.budget > 0) {
                    val endX = padLeft + (points.size - 1) * slotW + slotW * 0.5f
                    val endY = (baseY - (cycle.budget / maxVal) * plotH).toFloat()
                    drawLine(
                        color = p.amber,
                        start = Offset(padLeft + slotW * 0.5f, baseY),
                        end = Offset(endX, endY),
                        strokeWidth = 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
                    )
                }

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

                drawPath(
                    fill,
                    brush = Brush.verticalGradient(
                        listOf(p.accentCyan.copy(alpha = 0.28f), Color.Transparent),
                        startY = padTop,
                        endY = baseY
                    )
                )
                drawPath(curve, color = p.accentCyan, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

                for (i in points.indices) {
                    val nearEnd = (points.lastIndex - i) in 1..3
                    if (i == 0 || i == points.lastIndex || (i % 6 == 0 && !nearEnd)) {
                        val cx = padLeft + i * slotW + slotW * 0.5f
                        val lbl = "D${points[i].dayNumber}"
                        val m = textMeasurer.measure(lbl, TextStyle(color = p.textSecondary, fontSize = 9.sp))
                        val tx = (cx - m.size.width / 2f).coerceIn(padLeft, size.width - padRight - m.size.width)
                        drawText(m, topLeft = Offset(tx, baseY + 6.dp.toPx()))
                    }
                }

                val sel = points.getOrNull(selectedIdx) ?: return@Canvas
                val sx = padLeft + selectedIdx * slotW + slotW * 0.5f
                val sy = (baseY - (sel.cumulativeExpense / maxVal) * plotH).toFloat()
                drawLine(p.accentCyan.copy(alpha = 0.65f), Offset(sx, padTop), Offset(sx, baseY), 1.dp.toPx())
                drawCircle(p.accentCyan, 4.5.dp.toPx(), Offset(sx, sy))

                val line1 = "Day ${sel.dayNumber} (${sel.displayDate}) • ${FinMngrFormat.formatCompactInr(sel.dailyExpense, privacyMasked)}"
                val line2 = "Cumulative: ${FinMngrFormat.formatInr(sel.cumulativeExpense, privacyMasked, 0)}"
                val m1 = textMeasurer.measure(line1, TextStyle(color = p.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                val m2 = textMeasurer.measure(line2, TextStyle(color = p.accentCyan, fontSize = 9.5.sp))
                val bw = max(m1.size.width, m2.size.width) + 18.dp.toPx()
                val bh = (m1.size.height + m2.size.height + 10.dp.toPx())
                val bx = (sx - bw / 2f).coerceIn(padLeft, size.width - padRight - bw)
                val by = 2.dp.toPx()
                drawRoundRect(p.bgCard, Offset(bx, by), Size(bw, bh), CornerRadius(8.dp.toPx()))
                drawRoundRect(p.accentCyan, Offset(bx, by), Size(bw, bh), CornerRadius(8.dp.toPx()), style = Stroke(1.dp.toPx()))
                drawText(m1, topLeft = Offset(bx + 9.dp.toPx(), by + 4.dp.toPx()))
                drawText(m2, topLeft = Offset(bx + 9.dp.toPx(), by + 4.dp.toPx() + m1.size.height))
            }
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(196.dp)
                .pointerInput(curve) {
                    detectTapGestures { offset ->
                        if (curve.isNotEmpty()) {
                            selectedIdx = pickIndexFromX(offset.x, size.width.toFloat(), 52.dp.toPx(), 10.dp.toPx(), curve.lastIndex)
                        }
                    }
                }
                .pointerInput(curve) {
                    detectHorizontalDragGestures { change, _ ->
                        if (curve.isNotEmpty()) {
                            selectedIdx = pickIndexFromX(change.position.x, size.width.toFloat(), 52.dp.toPx(), 10.dp.toPx(), curve.lastIndex)
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (curve.isEmpty()) return@Canvas
                val padLeft = 52.dp.toPx()
                val padTop = 36.dp.toPx()
                val padBottom = 26.dp.toPx()
                val padRight = 10.dp.toPx()
                val plotW = (size.width - padLeft - padRight).coerceAtLeast(1f)
                val plotH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                val baseY = padTop + plotH

                var maxVal = 1.0
                curve.forEach { pt -> maxVal = max(maxVal, max(pt.invested, pt.valuation)) }
                maxVal *= 1.12

                val dash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))
                for (s in 0..2) {
                    val r = s / 2f
                    val y = baseY - r * plotH
                    drawLine(p.border, Offset(padLeft, y), Offset(padLeft + plotW, y), 1.dp.toPx(), pathEffect = dash)
                    val m = textMeasurer.measure(
                        FinMngrFormat.formatCompactInr(maxVal * r, privacyMasked),
                        TextStyle(color = p.textMuted, fontSize = 9.sp)
                    )
                    drawText(m, topLeft = Offset((padLeft - m.size.width - 6.dp.toPx()).coerceAtLeast(0f), y - m.size.height / 2f))
                }

                val stepX = if (curve.size > 1) plotW / (curve.size - 1) else 0f
                val valPath = Path()
                val invPath = Path()
                val fill = Path()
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
                        valPath.lineTo(x, yVal)
                        invPath.lineTo(x, yInv)
                        fill.lineTo(x, yVal)
                    }
                }
                val lastX = padLeft + (curve.size - 1) * stepX
                fill.lineTo(lastX, baseY)
                fill.close()

                drawPath(
                    fill,
                    brush = Brush.verticalGradient(listOf(p.mint.copy(alpha = 0.25f), Color.Transparent), startY = padTop, endY = baseY)
                )
                drawPath(invPath, p.amber.copy(alpha = 0.85f), style = Stroke(1.5.dp.toPx(), pathEffect = dash))
                drawPath(valPath, p.mint, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

                val tickIndices = buildList {
                    add(0)
                    if (curve.size >= 4) add(curve.lastIndex / 2)
                    if (curve.lastIndex > 0) add(curve.lastIndex)
                }
                tickIndices.forEach { idx ->
                    val cx = padLeft + idx * stepX
                    val m = textMeasurer.measure(curve[idx].dateLabel, TextStyle(color = p.textMuted, fontSize = 8.5.sp))
                    val tx = (cx - m.size.width / 2f).coerceIn(padLeft, size.width - padRight - m.size.width)
                    drawText(m, topLeft = Offset(tx, baseY + 6.dp.toPx()))
                }

                val sel = curve.getOrNull(selectedIdx) ?: return@Canvas
                val sx = padLeft + selectedIdx * stepX
                val sy = (baseY - (sel.valuation / maxVal) * plotH).toFloat()
                drawLine(p.mint.copy(alpha = 0.6f), Offset(sx, padTop), Offset(sx, baseY), 1.dp.toPx())
                drawCircle(p.mint, 4.5.dp.toPx(), Offset(sx, sy))

                val t1 = "${sel.dateLabel} • Val: ${FinMngrFormat.formatInr(sel.valuation, privacyMasked, 0)}"
                val t2 = "Invested: ${FinMngrFormat.formatInr(sel.invested, privacyMasked, 0)}"
                val m1 = textMeasurer.measure(t1, TextStyle(color = p.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                val m2 = textMeasurer.measure(t2, TextStyle(color = p.amber, fontSize = 9.5.sp))
                val bw = max(m1.size.width, m2.size.width) + 18.dp.toPx()
                val bh = m1.size.height + m2.size.height + 10.dp.toPx()
                val bx = (sx - bw / 2f).coerceIn(padLeft, size.width - padRight - bw)
                drawRoundRect(p.bgCard, Offset(bx, 2.dp.toPx()), Size(bw, bh), CornerRadius(8.dp.toPx()))
                drawRoundRect(p.mint, Offset(bx, 2.dp.toPx()), Size(bw, bh), CornerRadius(8.dp.toPx()), style = Stroke(1.dp.toPx()))
                drawText(m1, topLeft = Offset(bx + 9.dp.toPx(), 6.dp.toPx()))
                drawText(m2, topLeft = Offset(bx + 9.dp.toPx(), 6.dp.toPx() + m1.size.height))
            }
        }
    }
}
