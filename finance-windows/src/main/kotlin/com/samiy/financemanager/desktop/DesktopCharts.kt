package com.samiy.financemanager.desktop

import com.samiy.financemanager.core.FinanceCoreMath
import java.awt.*
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.event.MouseMotionAdapter
import java.awt.geom.GeneralPath
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import javax.swing.*
import javax.swing.border.EmptyBorder

private val CHART_INR: NumberFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))

private fun fmtCompact(v: Double): String {
    if (DesktopSecurity.isPrivacyMode()) return "₹ •••"
    val abs = kotlin.math.abs(v)
    val sign = if (v < 0) "-" else ""
    return when {
        abs >= 100000 -> String.format(Locale.US, "%s₹%.1fL", sign, abs / 100000.0)
        abs >= 1000 -> String.format(Locale.US, "%s₹%.0fk", sign, abs / 1000.0)
        else -> String.format(Locale.US, "%s₹%.0f", sign, abs)
    }
}

private fun fmtFull(v: Double): String {
    val raw = CHART_INR.format(v).replace("INR", "₹").replace(".00", "").trim()
    return FinanceCoreMath.maskCurrency(raw, DesktopSecurity.isPrivacyMode())
}

/**
 * 1. Grouped Bar Chart: Budget vs Spent vs Investment across billing cycles.
 */
class CycleBarChartPanel : JPanel() {
    private var items: List<DesktopBudget> = emptyList()
    private var activeYear = 0
    private var activeMonth = 0
    private var hoverIdx = -1

    init {
        isOpaque = false
        preferredSize = Dimension(0, 230)
        addMouseMotionListener(object : MouseMotionAdapter() {
            override fun mouseMoved(e: MouseEvent) {
                if (items.isEmpty()) return
                val padL = 62
                val padR = 20
                val plotW = (width - padL - padR).coerceAtLeast(1)
                val step = plotW.toDouble() / items.size
                val idx = ((e.x - padL) / step).toInt()
                hoverIdx = if (idx in items.indices && e.x >= padL) idx else -1
                repaint()
            }
        })
        addMouseListener(object : MouseAdapter() {
            override fun mouseExited(e: MouseEvent) {
                if (hoverIdx != -1) {
                    hoverIdx = -1
                    repaint()
                }
            }
        })
    }

    fun setData(budgets: List<DesktopBudget>, cycYear: Int, cycMonth: Int) {
        activeYear = cycYear
        activeMonth = cycMonth
        items = budgets.sortedWith(compareBy<DesktopBudget> { it.year }.thenBy { it.monthNumber }).takeLast(10)
        repaint()
    }

    override fun paintComponent(g: Graphics) {
        super.paintComponent(g)
        val g2 = g as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)

        if (items.isEmpty()) {
            g2.color = ThemeColors.TEXT_SECONDARY
            g2.drawString("No cycle budget data available", 20, height / 2)
            return
        }

        val padL = 62; val padR = 20; val padT = 30; val padB = 34
        val plotW = (width - padL - padR).coerceAtLeast(10)
        val plotH = (height - padT - padB).coerceAtLeast(10)
        val maxVal = items.maxOf { maxOf(it.budget, it.spend, it.investment, 1.0) } * 1.12

        // Legend
        val legend = listOf("Budget" to ThemeColors.SKY, "Spent" to ThemeColors.ROSE, "Invested" to ThemeColors.TEAL)
        var lx = padL
        g2.font = Font("Segoe UI", Font.PLAIN, 11)
        for ((label, color) in legend) {
            g2.color = color
            g2.fillRoundRect(lx, 8, 10, 10, 4, 4)
            g2.color = ThemeColors.TEXT_SECONDARY
            g2.drawString(label, lx + 14, 17)
            lx += 75
        }

        // Grid lines
        for (i in 0..3) {
            val y = padT + plotH - (plotH * i / 3.0).toInt()
            g2.color = Color(0x33, 0x41, 0x55, 110)
            g2.drawLine(padL, y, padL + plotW, y)
            g2.color = ThemeColors.TEXT_SECONDARY
            g2.font = Font("Segoe UI", Font.PLAIN, 10)
            g2.drawString(fmtCompact(maxVal * i / 3.0), 6, y + 4)
        }

        val groupW = plotW.toDouble() / items.size
        val barW = (groupW * 0.22).toInt().coerceIn(6, 22)

        items.forEachIndexed { idx, b ->
            val cx = (padL + groupW * idx + groupW / 2.0).toInt()
            val isActive = b.year == activeYear && b.monthNumber == activeMonth
            if (isActive || idx == hoverIdx) {
                g2.color = if (isActive) Color(0x2D, 0xD4, 0xBF, 28) else Color(0x38, 0xBD, 0xF8, 22)
                g2.fillRoundRect((padL + groupW * idx + 2).toInt(), padT, (groupW - 4).toInt(), plotH, 8, 8)
            }

            val vals = listOf(b.budget to ThemeColors.SKY, b.spend to ThemeColors.ROSE, b.investment to ThemeColors.TEAL)
            vals.forEachIndexed { j, (v, col) ->
                val h = ((v / maxVal) * plotH).toInt().coerceAtLeast(if (v > 0) 2 else 0)
                val x = cx - (barW * 3 + 4) / 2 + j * (barW + 2)
                val y = padT + plotH - h
                g2.color = col
                g2.fillRoundRect(x, y, barW, h, 4, 4)
            }

            g2.color = if (isActive) ThemeColors.TEAL else ThemeColors.TEXT_SECONDARY
            g2.font = Font("Segoe UI", if (isActive) Font.BOLD else Font.PLAIN, 10)
            val lbl = b.month.take(3) + " '" + (b.year % 100)
            g2.drawString(lbl, cx - g2.fontMetrics.stringWidth(lbl) / 2, height - 12)
        }

        if (hoverIdx in items.indices) {
            val b = items[hoverIdx]
            val tip = "${b.month} ${b.year} • Budget: ${fmtFull(b.budget)} | Spent: ${fmtFull(b.spend)} | Inv: ${fmtFull(b.investment)}"
            g2.font = Font("Segoe UI", Font.BOLD, 11)
            val tw = g2.fontMetrics.stringWidth(tip) + 16
            val tx = (width - tw - 16).coerceAtLeast(padL)
            g2.color = Color(0x0F, 0x17, 0x2A, 230)
            g2.fillRoundRect(tx, 4, tw, 22, 10, 10)
            g2.color = ThemeColors.TEAL
            g2.drawRoundRect(tx, 4, tw, 22, 10, 10)
            g2.drawString(tip, tx + 8, 19)
        }
    }
}

/**
 * 2. Cumulative Daily Expense Trajectory vs Linear Budget Pacing.
 */
class DailyExpenseTrajectoryPanel : JPanel() {
    private var cumPoints: List<Double> = emptyList()
    private var budget: Double = 0.0
    private var totalDays: Int = 30
    private var hoverDay = -1

    init {
        isOpaque = false
        preferredSize = Dimension(0, 230)
        addMouseMotionListener(object : MouseMotionAdapter() {
            override fun mouseMoved(e: MouseEvent) {
                if (cumPoints.size <= 1) return
                val padL = 62; val padR = 20
                val plotW = (width - padL - padR).coerceAtLeast(1)
                val ratio = ((e.x - padL).toDouble() / plotW).coerceIn(0.0, 1.0)
                hoverDay = kotlin.math.round(ratio * (cumPoints.size - 1)).toInt()
                repaint()
            }
        })
        addMouseListener(object : MouseAdapter() {
            override fun mouseExited(e: MouseEvent) {
                if (hoverDay != -1) {
                    hoverDay = -1
                    repaint()
                }
            }
        })
    }

    fun setData(transactions: List<DesktopTransaction>, cycYear: Int, cycMonth: Int, cycleBudget: Double) {
        budget = cycleBudget
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata"))
        cal.set(cycYear, cycMonth - 1, 6, 0, 0, 0)
        totalDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val daily = DoubleArray(totalDays + 1)
        transactions.filter { it.type.equals("Expense", true) && it.isInCycle(cycYear, cycMonth) }.forEach { tx ->
            val clean = tx.formattedDate()
            val d = clean.split("/").firstOrNull()?.trim()?.toIntOrNull() ?: return@forEach
            val dayIdx = if (d >= 6) (d - 5) else (totalDays - 5 + d)
            if (dayIdx in 1..totalDays) {
                val amt = if (tx.debit != 0.0) -tx.debit else tx.debitWithoutSign
                daily[dayIdx] += amt
            }
        }

        val list = mutableListOf<Double>()
        var running = 0.0
        for (i in 1..totalDays) {
            running += daily[i]
            list.add(running)
        }
        cumPoints = list
        repaint()
    }

    override fun paintComponent(g: Graphics) {
        super.paintComponent(g)
        val g2 = g as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)

        if (cumPoints.isEmpty()) return

        val padL = 62; val padR = 20; val padT = 30; val padB = 34
        val plotW = (width - padL - padR).coerceAtLeast(10)
        val plotH = (height - padT - padB).coerceAtLeast(10)
        val maxVal = maxOf(cumPoints.maxOrNull() ?: 0.0, budget, 1.0) * 1.12

        // Grid
        for (i in 0..3) {
            val y = padT + plotH - (plotH * i / 3.0).toInt()
            g2.color = Color(0x33, 0x41, 0x55, 110)
            g2.drawLine(padL, y, padL + plotW, y)
            g2.color = ThemeColors.TEXT_SECONDARY
            g2.font = Font("Segoe UI", Font.PLAIN, 10)
            g2.drawString(fmtCompact(maxVal * i / 3.0), 6, y + 4)
        }

        // Linear pacing benchmark line
        if (budget > 0) {
            val endY = padT + plotH - ((budget / maxVal) * plotH).toInt()
            val oldStroke = g2.stroke
            g2.stroke = BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0f, floatArrayOf(6f, 6f), 0f)
            g2.color = ThemeColors.SKY
            g2.drawLine(padL, padT + plotH, padL + plotW, endY)
            g2.stroke = oldStroke
        }

        // Cumulative curve + fill
        val linePath = GeneralPath()
        val fillPath = GeneralPath()
        val n = cumPoints.size
        cumPoints.forEachIndexed { idx, v ->
            val x = padL + (plotW.toDouble() * idx / (n - 1).coerceAtLeast(1)).toFloat()
            val y = padT + plotH - ((v / maxVal) * plotH).toFloat()
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, (padT + plotH).toFloat())
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo((padL + plotW).toFloat(), (padT + plotH).toFloat())
        fillPath.closePath()

        g2.paint = GradientPaint(0f, padT.toFloat(), Color(0x2D, 0xD4, 0xBF, 85), 0f, (padT + plotH).toFloat(), Color(0x2D, 0xD4, 0xBF, 5))
        g2.fill(fillPath)

        g2.color = ThemeColors.TEAL
        g2.stroke = BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g2.draw(linePath)

        // Legend
        g2.font = Font("Segoe UI", Font.PLAIN, 11)
        g2.color = ThemeColors.TEAL
        g2.drawString("● Cumulative Spend", padL, 17)
        g2.color = ThemeColors.SKY
        g2.drawString("--- Budget Pace", padL + 130, 17)

        if (hoverDay in cumPoints.indices) {
            val v = cumPoints[hoverDay]
            val hx = padL + (plotW.toDouble() * hoverDay / (n - 1).coerceAtLeast(1)).toFloat()
            val hy = padT + plotH - ((v / maxVal) * plotH).toFloat()

            // Vertical crosshair scrubber
            val prevStroke = g2.stroke
            g2.stroke = BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0f, floatArrayOf(4f, 4f), 0f)
            g2.color = Color(0x94, 0xA3, 0xB8, 170)
            g2.drawLine(hx.toInt(), padT, hx.toInt(), padT + plotH)
            g2.stroke = prevStroke

            if (budget > 0) {
                val paceY = padT + plotH - (((budget * (hoverDay + 1) / totalDays) / maxVal) * plotH).toFloat()
                g2.color = ThemeColors.SKY
                g2.fillOval((hx - 4f).toInt(), (paceY - 4f).toInt(), 8, 8)
            }
            g2.color = Color(0x2D, 0xD4, 0xBF, 85)
            g2.fillOval((hx - 8f).toInt(), (hy - 8f).toInt(), 16, 16)
            g2.color = ThemeColors.TEAL
            g2.fillOval((hx - 4.5f).toInt(), (hy - 4.5f).toInt(), 9, 9)

            val pace = if (budget > 0) budget * (hoverDay + 1) / totalDays else 0.0
            val diff = pace - v
            val paceInfo = if (budget > 0) " | Pace: ${fmtFull(pace)} (${if (diff >= 0) "+" else ""}${fmtFull(diff)})" else ""
            val tip = "Day ${hoverDay + 1}/$totalDays • Spent: ${fmtFull(v)}$paceInfo"
            g2.font = Font("Segoe UI", Font.BOLD, 11)
            val tw = g2.fontMetrics.stringWidth(tip) + 16
            val tx = (hx.toInt() - tw / 2).coerceIn(padL, (width - tw - 12).coerceAtLeast(padL))
            g2.color = Color(0x0F, 0x17, 0x2A, 235)
            g2.fillRoundRect(tx, 4, tw, 22, 10, 10)
            g2.color = ThemeColors.TEAL
            g2.drawRoundRect(tx, 4, tw, 22, 10, 10)
            g2.drawString(tip, tx + 8, 19)
        }
    }
}

/**
 * 3. Holdings Portfolio Growth Over Time (Valuation vs Invested Capital),
 * matching Android HoldingsFragment.populateGrowthChart() chronology & unit-NAV math.
 */
class HoldingsGrowthChartPanel : JPanel() {
    data class GrowthPoint(val timestamp: Long, val label: String, val invested: Double, val valuation: Double)

    private var allPoints: List<GrowthPoint> = emptyList()
    private var visiblePoints: List<GrowthPoint> = emptyList()
    private var rangeDays: Int = Int.MAX_VALUE
    private var hoverIdx = -1

    private var cachedMfTx: List<DesktopMfTransaction> = emptyList()
    private var cachedHoldings: List<DesktopHolding> = emptyList()
    private var cachedTotalVal: Double = 0.0
    private var cachedTotalInv: Double = 0.0

    private val cmbSavingsType = JComboBox(arrayOf("All"))
    private val rangeButtons = LinkedHashMap<String, JButton>()

    init {
        layout = BorderLayout()
        isOpaque = false
        preferredSize = Dimension(0, 250)

        val topBar = JPanel(WrapLayout(FlowLayout.LEFT, 8, 4)).apply { isOpaque = false }
        val ranges = listOf("3M" to 90, "6M" to 180, "1Y" to 365, "All" to Int.MAX_VALUE)
        cmbSavingsType.addActionListener { recomputePoints() }
        topBar.add(JLabel("Type:"))
        topBar.add(cmbSavingsType)

        for ((lbl, days) in ranges) {
            val btn = JButton(lbl).apply {
                font = Font("Segoe UI", Font.BOLD, 11)
                isFocusPainted = false
                cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                addActionListener {
                    rangeDays = days
                    updateRangeButtons(lbl)
                    applyRange()
                }
            }
            rangeButtons[lbl] = btn
            topBar.add(btn)
        }
        updateRangeButtons("All")
        add(topBar, BorderLayout.NORTH)

        val canvas = object : JPanel() {
            init {
                isOpaque = false
                addMouseMotionListener(object : MouseMotionAdapter() {
                    override fun mouseMoved(e: MouseEvent) {
                        if (visiblePoints.size <= 1) return
                        val padL = 64; val padR = 20
                        val plotW = (width - padL - padR).coerceAtLeast(1)
                        val ratio = ((e.x - padL).toDouble() / plotW).coerceIn(0.0, 1.0)
                        hoverIdx = kotlin.math.round(ratio * (visiblePoints.size - 1)).toInt()
                        repaint()
                    }
                })
                addMouseListener(object : MouseAdapter() {
                    override fun mouseExited(e: MouseEvent) {
                        if (hoverIdx != -1) {
                            hoverIdx = -1
                            repaint()
                        }
                    }
                })
            }

            override fun paintComponent(g: Graphics) {
                super.paintComponent(g)
                drawChart(g as Graphics2D, width, height)
            }
        }
        add(canvas, BorderLayout.CENTER)
    }

    private fun updateRangeButtons(active: String) {
        rangeButtons.forEach { (k, b) ->
            b.background = if (k == active) Color(0x4F, 0x46, 0xE5) else ThemeColors.BG_SIDEBAR
            b.foreground = if (k == active) Color.WHITE else ThemeColors.TEXT_SECONDARY
        }
    }

    fun setData(mfTx: List<DesktopMfTransaction>, holdings: List<DesktopHolding>, totalMarketValue: Double, totalInvested: Double) {
        cachedMfTx = mfTx
        cachedHoldings = holdings
        cachedTotalVal = totalMarketValue
        cachedTotalInv = totalInvested

        val selected = cmbSavingsType.selectedItem?.toString() ?: "All"
        val types = (listOf("All") + mfTx.map { it.subCategory.trim() }.filter { it.isNotBlank() }.distinct()).toTypedArray()
        cmbSavingsType.model = DefaultComboBoxModel(types)
        if (types.contains(selected)) cmbSavingsType.selectedItem = selected

        recomputePoints()
    }

    private fun parseTxTimestamp(dateStr: String): Long {
        val clean = DesktopDateHelper.formatDisplayDate(dateStr)
        if (clean.isBlank()) return 0L
        return try {
            SimpleDateFormat("dd/MM/yyyy", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("Asia/Kolkata")
            }.parse(clean)?.time ?: 0L
        } catch (_: Exception) { 0L }
    }

    private fun recomputePoints() {
        val selectedType = cmbSavingsType.selectedItem?.toString() ?: "All"
        val isAll = selectedType.equals("All", true)
        val filtered = cachedMfTx
            .filter { isAll || it.subCategory.equals(selectedType, true) }
            .sortedBy { parseTxTimestamp(it.date) }

        val dateGroups = LinkedHashMap<String, MutableList<DesktopMfTransaction>>()
        for (tx in filtered) {
            val cleanDate = tx.formattedDate()
            if (cleanDate.isBlank()) continue
            dateGroups.getOrPut(cleanDate) { mutableListOf() }.add(tx)
        }

        val pts = mutableListOf<GrowthPoint>()
        val unitsByScheme = HashMap<String, Double>()
        val investedByScheme = HashMap<String, Double>()
        val navByScheme = HashMap<String, Double>()

        for ((dateStr, dayTxs) in dateGroups) {
            for (tx in dayTxs) {
                val scheme = tx.schemeName.trim().ifBlank { "Unknown" }
                unitsByScheme[scheme] = (unitsByScheme[scheme] ?: 0.0) + tx.units

                val inv = if (tx.actualInvested > 0) tx.actualInvested else if (tx.amount > 0) tx.amount else 0.0
                if (tx.isRedeem()) {
                    val curInv = investedByScheme[scheme] ?: 0.0
                    investedByScheme[scheme] = maxOf(0.0, curInv - kotlin.math.abs(tx.amount))
                } else {
                    investedByScheme[scheme] = (investedByScheme[scheme] ?: 0.0) + inv
                }

                if (tx.nav > 0) {
                    navByScheme[scheme] = tx.nav
                } else if (tx.currentNav > 0) {
                    navByScheme[scheme] = tx.currentNav
                }
            }

            var totalInv = 0.0
            var totalVal = 0.0
            for ((scheme, u) in unitsByScheme) {
                if (u > 0.0001) {
                    totalInv += investedByScheme[scheme] ?: 0.0
                    totalVal += u * (navByScheme[scheme] ?: 1.0)
                }
            }
            pts.add(GrowthPoint(parseTxTimestamp(dateStr), dateStr, totalInv, totalVal))
        }

        // Anchor live point
        val liveVal = if (isAll) cachedTotalVal else cachedHoldings
            .filter { it.savingsType.equals(selectedType, true) }
            .sumOf { it.currentValue }
        val liveInv = if (isAll) cachedTotalInv else cachedHoldings
            .filter { it.savingsType.equals(selectedType, true) }
            .sumOf { it.investedValue }

        if (liveVal > 0 || liveInv > 0) {
            val nowTs = System.currentTimeMillis()
            val today = SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date(nowTs))
            if (pts.isNotEmpty() && pts.last().label == today) {
                pts.removeAt(pts.lastIndex)
            }
            pts.add(GrowthPoint(nowTs, "$today (Live)", liveInv, liveVal))
        }

        allPoints = pts
        applyRange()
    }

    private fun applyRange() {
        if (rangeDays == Int.MAX_VALUE || allPoints.size <= 2) {
            visiblePoints = allPoints
        } else {
            val maxTs = allPoints.last().timestamp
            val cutoff = maxTs - (rangeDays.toLong() * 86_400_000L)
            val filtered = allPoints.filter { it.timestamp >= cutoff }
            visiblePoints = if (filtered.size >= 2) filtered else allPoints.takeLast(2)
        }
        hoverIdx = -1
        repaint()
    }

    private fun drawChart(g2: Graphics2D, w: Int, h: Int) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        if (visiblePoints.size < 2) {
            g2.color = ThemeColors.TEXT_SECONDARY
            g2.drawString("No mutual fund transaction history available", 20, h / 2)
            return
        }

        val padL = 64; val padR = 20; val padT = 26; val padB = 30
        val plotW = (w - padL - padR).coerceAtLeast(10)
        val plotH = (h - padT - padB).coerceAtLeast(10)
        val maxVal = visiblePoints.maxOf { maxOf(it.valuation, it.invested, 1.0) } * 1.1

        for (i in 0..3) {
            val y = padT + plotH - (plotH * i / 3.0).toInt()
            g2.color = Color(0x33, 0x41, 0x55, 110)
            g2.drawLine(padL, y, padL + plotW, y)
            g2.color = ThemeColors.TEXT_SECONDARY
            g2.font = Font("Segoe UI", Font.PLAIN, 10)
            g2.drawString(fmtCompact(maxVal * i / 3.0), 6, y + 4)
        }

        val n = visiblePoints.size
        val valLine = GeneralPath()
        val valFill = GeneralPath()
        val invLine = GeneralPath()

        visiblePoints.forEachIndexed { idx, p ->
            val x = padL + (plotW.toDouble() * idx / (n - 1)).toFloat()
            val yVal = padT + plotH - ((p.valuation / maxVal) * plotH).toFloat()
            val yInv = padT + plotH - ((p.invested / maxVal) * plotH).toFloat()
            if (idx == 0) {
                valLine.moveTo(x, yVal)
                valFill.moveTo(x, (padT + plotH).toFloat())
                valFill.lineTo(x, yVal)
                invLine.moveTo(x, yInv)
            } else {
                valLine.lineTo(x, yVal)
                valFill.lineTo(x, yVal)
                invLine.lineTo(x, yInv)
            }
        }
        valFill.lineTo((padL + plotW).toFloat(), (padT + plotH).toFloat())
        valFill.closePath()

        g2.paint = GradientPaint(0f, padT.toFloat(), Color(0x34, 0xD3, 0x99, 85), 0f, (padT + plotH).toFloat(), Color(0x34, 0xD3, 0x99, 5))
        g2.fill(valFill)

        val oldStroke = g2.stroke
        g2.stroke = BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0f, floatArrayOf(6f, 6f), 0f)
        g2.color = ThemeColors.SKY
        g2.draw(invLine)

        g2.stroke = BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g2.color = ThemeColors.MINT
        g2.draw(valLine)
        g2.stroke = oldStroke

        g2.font = Font("Segoe UI", Font.PLAIN, 11)
        g2.color = ThemeColors.MINT
        g2.drawString("● Market Value", padL, 16)
        g2.color = ThemeColors.SKY
        g2.drawString("--- Invested Capital", padL + 110, 16)

        val activeIdx = if (hoverIdx in visiblePoints.indices) hoverIdx else visiblePoints.lastIndex
        val p = visiblePoints[activeIdx]
        if (hoverIdx in visiblePoints.indices) {
            val hx = padL + (plotW.toDouble() * activeIdx / (n - 1).coerceAtLeast(1)).toFloat()
            val hyVal = padT + plotH - ((p.valuation / maxVal) * plotH).toFloat()
            val hyInv = padT + plotH - ((p.invested / maxVal) * plotH).toFloat()

            val dashStroke = BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0f, floatArrayOf(4f, 4f), 0f)
            g2.stroke = dashStroke
            g2.color = Color(0x94, 0xA3, 0xB8, 170)
            g2.drawLine(hx.toInt(), padT, hx.toInt(), padT + plotH)
            g2.stroke = oldStroke

            g2.color = ThemeColors.SKY
            g2.fillOval((hx - 4f).toInt(), (hyInv - 4f).toInt(), 8, 8)
            g2.color = Color(0x34, 0xD3, 0x99, 85)
            g2.fillOval((hx - 8f).toInt(), (hyVal - 8f).toInt(), 16, 16)
            g2.color = ThemeColors.MINT
            g2.fillOval((hx - 4.5f).toInt(), (hyVal - 4.5f).toInt(), 9, 9)
        }

        val pnl = p.valuation - p.invested
        val roi = if (p.invested > 0) (pnl / p.invested) * 100.0 else 0.0
        val sign = if (pnl >= 0) "+" else ""
        val tip = "${p.label} • Value: ${fmtFull(p.valuation)} | Inv: ${fmtFull(p.invested)} | $sign${fmtFull(pnl)} (${String.format(Locale.US, "%.1f%%", roi)})"
        g2.font = Font("Segoe UI", Font.BOLD, 11)
        val tw = g2.fontMetrics.stringWidth(tip) + 16
        val tx = (w - tw - 16).coerceAtLeast(padL)
        g2.color = Color(0x0F, 0x17, 0x2A, 235)
        g2.fillRoundRect(tx, 2, tw, 22, 10, 10)
        g2.color = ThemeColors.MINT
        g2.drawRoundRect(tx, 2, tw, 22, 10, 10)
        g2.drawString(tip, tx + 8, 17)
    }
}
