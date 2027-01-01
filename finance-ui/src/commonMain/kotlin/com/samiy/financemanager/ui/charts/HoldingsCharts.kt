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
import com.samiy.financemanager.ui.theme.LocalFinMngrReducedMotion
import com.samiy.financemanager.ui.theme.playfulSeriesColors
import com.samiy.financemanager.ui.theme.resolveCategoryVisual
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

@Immutable
internal data class PortfolioCurvePoint(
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
