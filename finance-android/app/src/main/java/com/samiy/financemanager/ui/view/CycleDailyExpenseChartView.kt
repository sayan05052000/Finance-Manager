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
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class CycleDailyExpenseChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    class DayExpensePoint(
        @JvmField var dayNumber: Int,
        @JvmField var dateStr: String,
        @JvmField var displayDate: String,
        @JvmField var dailyExpense: Double,
        @JvmField var cumulativeExpense: Double,
        @JvmField var budgetBenchmark: Double,
        @JvmField var isToday: Boolean,
        @JvmField var isFuture: Boolean
    ) : Serializable

    fun interface OnDaySelectedListener {
        fun onDaySelected(point: DayExpensePoint?)
    }

    private val points = ArrayList<DayExpensePoint>()
    private var selectedListener: OnDaySelectedListener? = null
    private var selectedIndex = -1
    private var totalCycleBudget = 0.0

    private val density = resources.displayMetrics.density
    private val rectTemp = RectF()
    private val curvePath = Path()
    private val fillPath = Path()
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))

    private val paintCumulativeStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.colorPrimary)
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val paintCumulativeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val paintBenchmarkLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.amber_gold)
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * density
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
        color = ContextCompat.getColor(context, R.color.colorPrimary)
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * density
    }
    private val paintScrubberPoint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.colorPrimary)
        style = Paint.Style.FILL
    }
    private val paintTodayMarker = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.green_mint)
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * density
        pathEffect = DashPathEffect(floatArrayOf(2f * density, 2f * density), 0f)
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
        color = ContextCompat.getColor(context, R.color.text_secondary)
        textSize = 8.5f * density
        textAlign = Paint.Align.CENTER
    }

    fun setData(newPoints: List<DayExpensePoint>?, budget: Double) {
        points.clear()
        totalCycleBudget = budget
        if (newPoints != null) points.addAll(newPoints)

        if (points.isNotEmpty()) {
            var targetIdx = points.indexOfFirst { it.isToday }
            if (targetIdx == -1) {
                targetIdx = points.indexOfLast { !it.isFuture }
            }
            selectedIndex = if (targetIdx != -1) targetIdx else 0
            if (selectedIndex in points.indices) {
                selectedListener?.onDaySelected(points[selectedIndex])
            }
        } else {
            selectedIndex = -1
        }
        invalidate()
    }

    @Suppress("UNUSED_PARAMETER")
    fun setDisplayModes(showDaily: Boolean, showCumulative: Boolean) {
        invalidate()
    }

    fun setOnDaySelectedListener(listener: OnDaySelectedListener?) {
        selectedListener = listener
        if (selectedIndex in points.indices) {
            selectedListener?.onDaySelected(points[selectedIndex])
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (points.isEmpty()) return super.onTouchEvent(event)
        val action = event.action
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            val paddingLeft = 44f * density
            val paddingRight = 14f * density
            val availableWidth = width - paddingLeft - paddingRight
            val x = event.x - paddingLeft
            if (x >= 0f && x <= availableWidth) {
                val slotWidth = availableWidth / points.size.toFloat()
                val touched = max(0, min(points.size - 1, (x / slotWidth).toInt()))
                if (touched != selectedIndex) {
                    selectedIndex = touched
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    selectedListener?.onDaySelected(points[selectedIndex])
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

        val paddingLeft = 46f * density
        val paddingRight = 14f * density
        val paddingTop = 24f * density
        val paddingBottom = 28f * density
        val w = width.toFloat()
        val h = height.toFloat()
        val plotWidth = w - paddingLeft - paddingRight
        val plotHeight = h - paddingTop - paddingBottom
        val baselineY = h - paddingBottom

        var maxVal = if (totalCycleBudget > 0) totalCycleBudget else 10000.0
        for (p in points) {
            if (p.cumulativeExpense > maxVal) maxVal = p.cumulativeExpense
        }
        maxVal = max(maxVal * 1.08, 1000.0)

        val isPrivate = ThemeManager.isPrivacyMode(context)
        for (i in 0..3) {
            val y = baselineY - plotHeight * i / 3f
            canvas.drawLine(paddingLeft, y, w - paddingRight, y, paintGridLine)
            val gridAmount = maxVal * i / 3.0
            val label = when {
                isPrivate -> "₹ •••"
                gridAmount >= 100000 -> "₹${String.format(Locale.US, "%.1fL", gridAmount / 100000.0)}"
                gridAmount >= 1000 -> "₹${String.format(Locale.US, "%.0fk", gridAmount / 1000.0)}"
                else -> "₹${gridAmount.toInt()}"
            }
            canvas.drawText(label, paddingLeft - 6f * density, y + 3f * density, paintGridText)
        }

        val count = points.size
        val slotWidth = plotWidth / count.toFloat()

        curvePath.reset()
        fillPath.reset()
        val validCount = points.count { !it.isFuture }
        if (validCount > 0) {
            val firstX = paddingLeft + slotWidth * 0.5f
            val firstY = (baselineY - (points[0].cumulativeExpense / maxVal) * plotHeight).toFloat()
            curvePath.moveTo(firstX, firstY)
            fillPath.moveTo(firstX, baselineY)
            fillPath.lineTo(firstX, firstY)

            var prevX = firstX
            var prevY = firstY
            for (i in 1 until validCount) {
                val pt = points[i]
                val curX = paddingLeft + i * slotWidth + slotWidth * 0.5f
                val curY = (baselineY - (pt.cumulativeExpense / maxVal) * plotHeight).toFloat()
                val midX = (prevX + curX) / 2f
                curvePath.cubicTo(midX, prevY, midX, curY, curX, curY)
                fillPath.cubicTo(midX, prevY, midX, curY, curX, curY)
                prevX = curX
                prevY = curY
            }
            fillPath.lineTo(prevX, baselineY)
            fillPath.close()

            val startColor = Color.argb(65, 45, 212, 191)
            val endColor = Color.argb(5, 45, 212, 191)
            paintCumulativeFill.shader = LinearGradient(
                0f, paddingTop, 0f, baselineY, startColor, endColor, Shader.TileMode.CLAMP
            )
            canvas.drawPath(fillPath, paintCumulativeFill)
            canvas.drawPath(curvePath, paintCumulativeStroke)
        }

        if (totalCycleBudget > 0) {
            val bStartX = paddingLeft + slotWidth * 0.5f
            val bEndX = paddingLeft + (count - 1) * slotWidth + slotWidth * 0.5f
            val bEndY = (baselineY - (totalCycleBudget / maxVal) * plotHeight).toFloat()
            canvas.drawLine(bStartX, baselineY, bEndX, bEndY, paintBenchmarkLine)
        }

        var lastLabelRight = -Float.MAX_VALUE
        val lastSlotCenter = paddingLeft + (count - 1) * slotWidth + slotWidth * 0.5f
        for (i in 0 until count) {
            val pt = points[i]
            val shouldLabel = i == 0 || i == count - 1 || (i % 5 == 4 && i < count - 2)
            val cx = paddingLeft + i * slotWidth + slotWidth * 0.5f
            if (pt.isToday) {
                canvas.drawLine(cx, paddingTop, cx, baselineY, paintTodayMarker)
            }
            if (shouldLabel) {
                val dayLabel = "D${pt.dayNumber}"
                val dtPart = if (pt.displayDate.length > 5) pt.displayDate.substring(0, 6) else pt.displayDate
                val halfW = max(paintAxisText.measureText(dayLabel), paintGridText.measureText(dtPart)) * 0.5f
                val drawX = max(paddingLeft + halfW * 0.5f, min(w - 4f * density - halfW, cx))
                val overlapsPrev = (drawX - halfW) < (lastLabelRight + 6f * density)
                val overlapsLast = i != count - 1 && (drawX + halfW) > (lastSlotCenter - halfW - 6f * density)
                if (!overlapsPrev && !overlapsLast) {
                    canvas.drawText(dayLabel, drawX, baselineY + 14f * density, paintAxisText)
                    canvas.drawText(dtPart, drawX, baselineY + 23f * density, paintGridText)
                    lastLabelRight = drawX + halfW
                }
            }
        }

        if (selectedIndex in 0 until count) {
            val sel = points[selectedIndex]
            val selX = paddingLeft + selectedIndex * slotWidth + slotWidth * 0.5f
            canvas.drawLine(selX, paddingTop, selX, baselineY, paintScrubberLine)
            val selY = (baselineY - (sel.cumulativeExpense / maxVal) * plotHeight).toFloat()
            canvas.drawCircle(selX, selY, 4.5f * density, paintScrubberPoint)

            val text = "Day ${sel.dayNumber} (${sel.displayDate}) • Spent: ${formatCompact(sel.dailyExpense)}"
            val subtext = "Cumulative: ${formatCompact(sel.cumulativeExpense)}"
            val tw = max(paintTooltipText.measureText(text), paintTooltipSubtext.measureText(subtext)) + 16f * density
            val th = 26f * density
            val ttLeft = max(paddingLeft, min(w - paddingRight - tw, selX - tw * 0.5f))
            val ttTop = max(2f * density, selY - th - 8f * density)

            rectTemp.set(ttLeft, ttTop, ttLeft + tw, ttTop + th)
            canvas.drawRoundRect(rectTemp, 8f * density, 8f * density, paintTooltipBg)
            canvas.drawRoundRect(rectTemp, 8f * density, 8f * density, paintScrubberLine)
            canvas.drawText(text, rectTemp.centerX(), ttTop + 11.5f * density, paintTooltipText)
            canvas.drawText(subtext, rectTemp.centerX(), ttTop + 21f * density, paintTooltipSubtext)
        }
    }

    private fun formatCompact(amount: Double): String =
        ThemeManager.formatInr(context, amount, currencyFormat)
}
