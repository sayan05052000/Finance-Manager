package com.samiy.financemanager.ui.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import com.samiy.financemanager.R
import com.samiy.financemanager.util.ThemeManager
import java.io.Serializable
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class HoldingsGrowthChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    class GrowthDataPoint(
        @JvmField var timestamp: Long,
        @JvmField var dateLabel: String,
        @JvmField var fullDate: String,
        @JvmField var invested: Double,
        @JvmField var valuation: Double
    ) : Serializable {
        @JvmField var returns: Double = valuation - invested
        @JvmField var returnsPct: Double = if (invested > 0) (returns / invested) * 100.0 else 0.0
    }

    fun interface OnGrowthPointSelectedListener {
        fun onPointSelected(point: GrowthDataPoint?)
    }

    private val points = ArrayList<GrowthDataPoint>()
    private var selectedListener: OnGrowthPointSelectedListener? = null
    private var selectedIndex = -1

    private val density = resources.displayMetrics.density
    private val rectTemp = RectF()
    private val valCurvePath = Path()
    private val valFillPath = Path()
    private val invCurvePath = Path()
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))

    private val paintValuationStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.green_mint)
        style = Paint.Style.STROKE
        strokeWidth = 2.8f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val paintValuationFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val paintInvestedStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.blue_sky)
        style = Paint.Style.STROKE
        strokeWidth = 1.8f * density
        pathEffect = DashPathEffect(floatArrayOf(4f * density, 4f * density), 0f)
    }
    private val paintGridLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.border_dark)
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
        pathEffect = DashPathEffect(floatArrayOf(3f * density, 3f * density), 0f)
    }
    private val paintGridText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text_muted)
        textSize = 9f * density
        textAlign = Paint.Align.RIGHT
    }
    private val paintAxisText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text_secondary)
        textSize = 9.5f * density
        textAlign = Paint.Align.CENTER
    }
    private val paintScrubberLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.green_mint)
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * density
    }
    private val paintScrubberPointVal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.green_mint)
        style = Paint.Style.FILL
    }
    private val paintScrubberPointInv = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.blue_sky)
        style = Paint.Style.FILL
    }
    private val paintTooltipBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.bg_card_secondary)
        style = Paint.Style.FILL
    }
    private val paintTooltipText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text_primary)
        textSize = 10f * density
        isFakeBoldText = true
        textAlign = Paint.Align.CENTER
    }
    private val paintTooltipSubtext = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.green_mint)
        textSize = 9f * density
        textAlign = Paint.Align.CENTER
    }

    fun setData(newPoints: List<GrowthDataPoint>?) {
        points.clear()
        if (newPoints != null) points.addAll(newPoints)
        selectedIndex = if (points.isEmpty()) -1 else points.lastIndex
        if (selectedIndex >= 0) {
            selectedListener?.onPointSelected(points[selectedIndex])
        }
        invalidate()
    }

    fun setOnGrowthPointSelectedListener(listener: OnGrowthPointSelectedListener?) {
        selectedListener = listener
        if (selectedIndex in points.indices) {
            selectedListener?.onPointSelected(points[selectedIndex])
        }
    }

    private fun getTimeBounds(): LongArray {
        var minTs = Long.MAX_VALUE
        var maxTs = Long.MIN_VALUE
        for (p in points) {
            if (p.timestamp > 0) {
                if (p.timestamp < minTs) minTs = p.timestamp
                if (p.timestamp > maxTs) maxTs = p.timestamp
            }
        }
        return if (minTs == Long.MAX_VALUE || maxTs == Long.MIN_VALUE) longArrayOf(0L, 0L)
        else longArrayOf(minTs, maxTs)
    }

    private fun getPointX(
        index: Int,
        paddingLeft: Float,
        plotWidth: Float,
        minTs: Long,
        maxTs: Long
    ): Float {
        val count = points.size
        if (count <= 1) return paddingLeft + plotWidth * 0.5f
        val ts = points[index].timestamp
        if (maxTs > minTs && ts > 0) {
            val ratio = ((ts - minTs).toFloat() / (maxTs - minTs).toFloat()).coerceIn(0f, 1f)
            return paddingLeft + ratio * plotWidth
        }
        return paddingLeft + index * (plotWidth / (count - 1).toFloat())
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (points.isEmpty()) return super.onTouchEvent(event)
        val action = event.action
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            val paddingLeft = PADDING_LEFT_DP * density
            val paddingRight = PADDING_RIGHT_DP * density
            val availableWidth = width - paddingLeft - paddingRight
            val x = event.x
            if (x >= paddingLeft - 12f * density && x <= width - paddingRight + 12f * density) {
                val bounds = getTimeBounds()
                var touched = 0
                var minDist = Float.MAX_VALUE
                for (i in points.indices) {
                    val px = getPointX(i, paddingLeft, availableWidth, bounds[0], bounds[1])
                    val dist = abs(x - px)
                    if (dist < minDist) {
                        minDist = dist
                        touched = i
                    }
                }
                if (touched != selectedIndex) {
                    selectedIndex = touched
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    selectedListener?.onPointSelected(points[selectedIndex])
                    invalidate()
                }
                return true
            }
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (points.isEmpty()) return

        val paddingLeft = PADDING_LEFT_DP * density
        val paddingRight = PADDING_RIGHT_DP * density
        val paddingTop = PADDING_TOP_DP * density
        val paddingBottom = PADDING_BOTTOM_DP * density
        val w = width.toFloat()
        val h = height.toFloat()
        val plotWidth = w - paddingLeft - paddingRight
        val plotHeight = h - paddingTop - paddingBottom
        val baselineY = h - paddingBottom

        var maxVal = 1000.0
        var minVal = Double.MAX_VALUE
        for (p in points) {
            maxVal = max(maxVal, max(p.valuation, p.invested))
            minVal = min(minVal, min(p.valuation, p.invested))
        }
        if (minVal == Double.MAX_VALUE) minVal = 0.0
        minVal = max(0.0, minVal * 0.85)
        maxVal *= 1.08
        val valueSpan = max(100.0, maxVal - minVal)

        val isPrivate = ThemeManager.isPrivacyMode(context)
        for (i in 0..3) {
            val y = baselineY - plotHeight * i / 3f
            canvas.drawLine(paddingLeft, y, w - paddingRight, y, paintGridLine)
            val gridAmount = minVal + valueSpan * i / 3.0
            val label = when {
                isPrivate -> "₹ •••"
                gridAmount >= 100000 -> "₹${String.format(Locale.US, "%.1fL", gridAmount / 100000.0)}"
                gridAmount >= 1000 -> "₹${String.format(Locale.US, "%.0fk", gridAmount / 1000.0)}"
                else -> "₹${gridAmount.toInt()}"
            }
            canvas.drawText(label, paddingLeft - 6f * density, y + 3f * density, paintGridText)
        }

        val count = points.size
        val bounds = getTimeBounds()
        val minTs = bounds[0]
        val maxTs = bounds[1]

        invCurvePath.reset()
        for (i in 0 until count) {
            val pt = points[i]
            val cx = getPointX(i, paddingLeft, plotWidth, minTs, maxTs)
            val cy = (baselineY - ((pt.invested - minVal) / valueSpan) * plotHeight).toFloat()
            if (i == 0) invCurvePath.moveTo(cx, cy) else invCurvePath.lineTo(cx, cy)
        }
        canvas.drawPath(invCurvePath, paintInvestedStroke)

        valCurvePath.reset()
        valFillPath.reset()
        val firstX = getPointX(0, paddingLeft, plotWidth, minTs, maxTs)
        val firstY = (baselineY - ((points[0].valuation - minVal) / valueSpan) * plotHeight).toFloat()
        valCurvePath.moveTo(firstX, firstY)
        valFillPath.moveTo(firstX, baselineY)
        valFillPath.lineTo(firstX, firstY)

        var prevX = firstX
        var prevY = firstY
        for (i in 1 until count) {
            val pt = points[i]
            val cx = getPointX(i, paddingLeft, plotWidth, minTs, maxTs)
            val cy = (baselineY - ((pt.valuation - minVal) / valueSpan) * plotHeight).toFloat()
            val midX = (prevX + cx) / 2f
            valCurvePath.cubicTo(midX, prevY, midX, cy, cx, cy)
            valFillPath.cubicTo(midX, prevY, midX, cy, cx, cy)
            prevX = cx
            prevY = cy
        }
        valFillPath.lineTo(prevX, baselineY)
        valFillPath.close()

        paintValuationFill.shader = LinearGradient(
            0f, paddingTop, 0f, baselineY,
            Color.argb(60, 45, 212, 191),
            Color.argb(4, 45, 212, 191),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(valFillPath, paintValuationFill)
        canvas.drawPath(valCurvePath, paintValuationStroke)

        val dotRadius = if (count > 35) 2.0f * density else 2.8f * density
        for (i in 0 until count) {
            if (i == selectedIndex) continue
            val pt = points[i]
            val cx = getPointX(i, paddingLeft, plotWidth, minTs, maxTs)
            val cy = (baselineY - ((pt.valuation - minVal) / valueSpan) * plotHeight).toFloat()
            canvas.drawCircle(cx, cy, dotRadius, paintScrubberPointVal)
        }

        if (maxTs > minTs && count > 1) {
            val spanDays = (maxTs - minTs) / (24L * 3600L * 1000L)
            val sdfAxis = SimpleDateFormat(if (spanDays <= 90) "dd MMM" else "MMM ''yy", Locale.US)
            val numTicks = min(5, max(2, count))
            val lastTickLabel = sdfAxis.format(Date(maxTs))
            val lastTickHalfW = paintAxisText.measureText(lastTickLabel) * 0.5f
            val lastTickDrawX = min(w - 6f * density - lastTickHalfW, paddingLeft + plotWidth)
            val lastTickLeftEdge = lastTickDrawX - lastTickHalfW

            var lastDrawnRightEdge = -Float.MAX_VALUE
            var lastDrawnLabel = ""
            for (t in 0 until numTicks) {
                val frac = t / (numTicks - 1).toFloat()
                val tickTs = minTs + ((maxTs - minTs) * frac).toLong()
                val label = if (t == numTicks - 1) lastTickLabel else sdfAxis.format(Date(tickTs))
                val halfW = paintAxisText.measureText(label) * 0.5f
                val cx = paddingLeft + frac * plotWidth
                val drawX = max(paddingLeft + halfW * 0.5f, min(w - 6f * density - halfW, cx))
                if (t == numTicks - 1) {
                    if (drawX - halfW >= lastDrawnRightEdge + 6f * density) {
                        canvas.drawText(label, drawX, baselineY + 16f * density, paintAxisText)
                    }
                } else {
                    val overlapsPrev = (drawX - halfW) < (lastDrawnRightEdge + 8f * density)
                    val overlapsLast = (drawX + halfW) > (lastTickLeftEdge - 8f * density)
                    val sameAsLast = label == lastDrawnLabel
                    if (!overlapsPrev && !overlapsLast && !sameAsLast) {
                        canvas.drawText(label, drawX, baselineY + 16f * density, paintAxisText)
                        lastDrawnRightEdge = drawX + halfW
                        lastDrawnLabel = label
                    }
                }
            }
        } else {
            canvas.drawText(points[0].dateLabel, paddingLeft + plotWidth * 0.5f, baselineY + 16f * density, paintAxisText)
        }

        if (selectedIndex in 0 until count) {
            val sel = points[selectedIndex]
            val selX = getPointX(selectedIndex, paddingLeft, plotWidth, minTs, maxTs)
            canvas.drawLine(selX, paddingTop, selX, baselineY, paintScrubberLine)

            val selYVal = (baselineY - ((sel.valuation - minVal) / valueSpan) * plotHeight).toFloat()
            val selYInv = (baselineY - ((sel.invested - minVal) / valueSpan) * plotHeight).toFloat()
            canvas.drawCircle(selX, selYInv, 4f * density, paintScrubberPointInv)
            canvas.drawCircle(selX, selYVal, 5.5f * density, paintScrubberPointVal)

            val line1 = "${sel.fullDate} • ${formatCompact(sel.valuation)}"
            val sign = if (sel.returns >= 0) "+" else "-"
            val retStr = if (isPrivate) formatCompact(sel.returns) else "$sign${formatCompact(abs(sel.returns))}"
            val line2 = "Inv: ${formatCompact(sel.invested)} • $retStr (${String.format(Locale.US, "%.1f%%", sel.returnsPct)})"
            val tw = max(paintTooltipText.measureText(line1), paintTooltipSubtext.measureText(line2)) + 18f * density
            val th = 27f * density
            val ttLeft = max(paddingLeft, min(w - paddingRight - tw, selX - tw * 0.5f))
            val ttTop = max(2f * density, min(selYVal, selYInv) - th - 10f * density)

            rectTemp.set(ttLeft, ttTop, ttLeft + tw, ttTop + th)
            canvas.drawRoundRect(rectTemp, 8f * density, 8f * density, paintTooltipBg)
            canvas.drawRoundRect(rectTemp, 8f * density, 8f * density, paintScrubberLine)

            paintTooltipSubtext.color = ContextCompat.getColor(
                context,
                if (sel.returns >= 0) R.color.green_mint else R.color.red_rose
            )
            canvas.drawText(line1, rectTemp.centerX(), ttTop + 12f * density, paintTooltipText)
            canvas.drawText(line2, rectTemp.centerX(), ttTop + 22f * density, paintTooltipSubtext)
        }
    }

    private fun formatCompact(amount: Double): String =
        ThemeManager.formatInr(context, amount, currencyFormat)

    companion object {
        private const val PADDING_LEFT_DP = 48f
        private const val PADDING_RIGHT_DP = 16f
        private const val PADDING_TOP_DP = 24f
        private const val PADDING_BOTTOM_DP = 28f
    }
}
