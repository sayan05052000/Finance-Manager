package com.samiy.financemanager.ui.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import com.samiy.financemanager.R
import com.samiy.financemanager.util.ThemeManager
import java.io.Serializable
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

class CycleChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    class CycleBarItem(
        @JvmField var label: String,
        @JvmField var fullCycle: String,
        @JvmField var budget: Double,
        @JvmField var expense: Double,
        @JvmField var investment: Double,
        @JvmField var year: Int,
        @JvmField var monthNumber: Int,
        @JvmField var isActiveCycle: Boolean
    ) : Serializable

    fun interface OnCycleSelectedListener {
        fun onCycleSelected(item: CycleBarItem?)
    }

    private val items = ArrayList<CycleBarItem>()
    private var selectedListener: OnCycleSelectedListener? = null
    private var selectedIndex = -1
    private var showBudget = true
    private var showExpense = true
    private var showInvestment = true

    private val density = resources.displayMetrics.density
    private val rectTemp = RectF()

    private val paintBudget = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.blue_sky)
        style = Paint.Style.FILL
    }
    private val paintExpense = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.red_rose)
        style = Paint.Style.FILL
    }
    private val paintInvestment = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.amber_gold)
        style = Paint.Style.FILL
    }
    private val paintGrid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text_muted)
        textSize = 9f * density
        textAlign = Paint.Align.RIGHT
    }
    private val paintGridLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.border_dark)
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
        pathEffect = DashPathEffect(floatArrayOf(4f * density, 4f * density), 0f)
    }
    private val paintAxisText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text_secondary)
        textSize = 10f * density
        textAlign = Paint.Align.CENTER
    }
    private val paintSelectedText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text_primary)
        textSize = 10.5f * density
        isFakeBoldText = true
        textAlign = Paint.Align.CENTER
    }
    private val paintHighlightBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.bg_card_secondary)
        style = Paint.Style.FILL
    }
    private val paintHighlightBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.blue_sky)
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * density
    }
    private val paintActivePip = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.green_emerald)
        style = Paint.Style.FILL
    }

    fun setData(newItems: List<CycleBarItem>?) {
        items.clear()
        if (newItems != null) items.addAll(newItems)
        if (items.isNotEmpty()) {
            val activeIdx = items.indexOfFirst { it.isActiveCycle }
            selectedIndex = if (activeIdx >= 0) activeIdx else items.lastIndex
            selectedListener?.onCycleSelected(items[selectedIndex])
        } else {
            selectedIndex = -1
        }
        invalidate()
    }

    fun setSeriesVisibility(budget: Boolean, expense: Boolean, investment: Boolean) {
        showBudget = budget
        showExpense = expense
        showInvestment = investment
        invalidate()
    }

    fun setOnCycleSelectedListener(listener: OnCycleSelectedListener?) {
        selectedListener = listener
        if (selectedIndex in items.indices) {
            selectedListener?.onCycleSelected(items[selectedIndex])
        }
    }

    fun setSelectedIndex(index: Int) {
        if (index in items.indices) {
            selectedIndex = index
            selectedListener?.onCycleSelected(items[selectedIndex])
            invalidate()
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (items.isEmpty()) return super.onTouchEvent(event)
        val action = event.action
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            val paddingLeft = 40f * density
            val paddingRight = 12f * density
            val availableWidth = width - paddingLeft - paddingRight
            val x = event.x - paddingLeft
            if (x >= 0f && x <= availableWidth) {
                val slotWidth = availableWidth / items.size
                val touched = max(0, min(items.size - 1, (x / slotWidth).toInt()))
                if (touched != selectedIndex) {
                    selectedIndex = touched
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    selectedListener?.onCycleSelected(items[selectedIndex])
                    invalidate()
                }
                return true
            }
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (items.isEmpty()) return

        val paddingLeft = 40f * density
        val paddingRight = 12f * density
        val paddingTop = 18f * density
        val paddingBottom = 26f * density
        val w = width.toFloat()
        val h = height.toFloat()
        val plotWidth = w - paddingLeft - paddingRight
        val plotHeight = h - paddingTop - paddingBottom
        val baselineY = h - paddingBottom

        var maxVal = 0.0
        for (item in items) {
            if (showBudget && item.budget > maxVal) maxVal = item.budget
            if (showExpense && item.expense > maxVal) maxVal = item.expense
            if (showInvestment && item.investment > maxVal) maxVal = item.investment
        }
        if (maxVal <= 0.0) maxVal = 50000.0
        maxVal *= 1.15

        val isPrivate = ThemeManager.isPrivacyMode(context)
        val gridSteps = 3
        for (i in 0..gridSteps) {
            val fraction = i.toFloat() / gridSteps
            val lineY = baselineY - fraction * plotHeight
            val `val` = fraction * maxVal
            if (i > 0) {
                canvas.drawLine(paddingLeft, lineY, w - paddingRight, lineY, paintGridLine)
            } else {
                canvas.drawLine(paddingLeft, lineY, w - paddingRight, lineY, paintHighlightBorder)
            }
            val label = when {
                isPrivate -> "₹ •••"
                `val` >= 1000 -> "₹${(`val` / 1000.0).roundToLong()}k"
                else -> "₹${`val`.roundToLong()}"
            }
            canvas.drawText(label, paddingLeft - 6f * density, lineY + 3.5f * density, paintGrid)
        }

        val activeSeriesCount = (if (showBudget) 1 else 0) +
            (if (showExpense) 1 else 0) +
            (if (showInvestment) 1 else 0)
        if (activeSeriesCount == 0) return

        val slotWidth = plotWidth / items.size
        val barGap = 2f * density
        val barWidth = max(
            3f * density,
            min(10f * density, (slotWidth * 0.75f - (activeSeriesCount - 1) * barGap) / activeSeriesCount)
        )
        val totalGroupWidth = barWidth * activeSeriesCount + (activeSeriesCount - 1) * barGap

        for (i in items.indices) {
            val item = items[i]
            val slotCenterX = paddingLeft + i * slotWidth + slotWidth / 2f

            if (i == selectedIndex) {
                rectTemp.set(
                    slotCenterX - slotWidth * 0.46f,
                    paddingTop,
                    slotCenterX + slotWidth * 0.46f,
                    baselineY
                )
                canvas.drawRoundRect(rectTemp, 8f * density, 8f * density, paintHighlightBg)
                canvas.drawRoundRect(rectTemp, 8f * density, 8f * density, paintHighlightBorder)
                if (item.isActiveCycle) {
                    canvas.drawCircle(slotCenterX, paddingTop + 6f * density, 3f * density, paintActivePip)
                }
            }

            var currentBarX = slotCenterX - totalGroupWidth / 2f
            if (showBudget) {
                val barHeight = ((item.budget / maxVal) * plotHeight).toFloat()
                rectTemp.set(currentBarX, baselineY - barHeight, currentBarX + barWidth, baselineY)
                canvas.drawRoundRect(rectTemp, 4f * density, 4f * density, paintBudget)
                currentBarX += barWidth + barGap
            }
            if (showExpense) {
                val barHeight = ((item.expense / maxVal) * plotHeight).toFloat()
                rectTemp.set(currentBarX, baselineY - barHeight, currentBarX + barWidth, baselineY)
                canvas.drawRoundRect(rectTemp, 4f * density, 4f * density, paintExpense)
                currentBarX += barWidth + barGap
            }
            if (showInvestment) {
                val barHeight = ((item.investment / maxVal) * plotHeight).toFloat()
                rectTemp.set(currentBarX, baselineY - barHeight, currentBarX + barWidth, baselineY)
                canvas.drawRoundRect(rectTemp, 4f * density, 4f * density, paintInvestment)
            }

            val textPaint = if (i == selectedIndex) paintSelectedText else paintAxisText
            canvas.drawText(item.label, slotCenterX, baselineY + 16f * density, textPaint)
        }
    }
}
