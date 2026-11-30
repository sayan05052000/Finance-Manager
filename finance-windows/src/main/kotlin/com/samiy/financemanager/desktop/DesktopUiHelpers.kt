package com.samiy.financemanager.desktop

import com.formdev.flatlaf.FlatDarkLaf
import com.formdev.flatlaf.FlatLightLaf
import java.awt.*
import javax.swing.*
import javax.swing.border.EmptyBorder
import javax.swing.table.DefaultTableCellRenderer
import javax.swing.table.DefaultTableModel

object ThemeColors {
    var isDark: Boolean = DesktopSecurity.isDarkTheme()
        private set

    var BG_CANVAS = Color(0x09, 0x0D, 0x16)
    var BG_SIDEBAR = Color(0x0E, 0x14, 0x22)
    var BG_CARD = Color(0x14, 0x1C, 0x2F)
    var BG_ROW_ALT = Color(0x11, 0x18, 0x28)
    var BORDER = Color(0x27, 0x34, 0x4D)
    var TEXT_PRIMARY = Color(0xF1, 0xF5, 0xF9)
    var TEXT_SECONDARY = Color(0x94, 0xA3, 0xB8)
    var TEAL = Color(0x63, 0x66, 0xF1)
    var MINT = Color(0x10, 0xB9, 0x81)
    var SKY = Color(0x38, 0xBD, 0xF8)
    var ROSE = Color(0xF4, 0x3F, 0x5E)
    var AMBER = Color(0xF5, 0x9E, 0x0B)
    var VIOLET = Color(0xA8, 0x55, 0xF7)
    var PINK = Color(0xEC, 0x48, 0x99)
    var CYAN = Color(0x06, 0xB6, 0xD4)

    fun applyTheme(dark: Boolean) {
        isDark = dark
        DesktopSecurity.setDarkTheme(dark)
        if (dark) {
            FlatDarkLaf.setup()
            BG_CANVAS = Color(0x11, 0x16, 0x25)
            BG_SIDEBAR = Color(0x15, 0x1B, 0x2D)
            BG_CARD = Color(0x1A, 0x22, 0x36)
            BG_ROW_ALT = Color(0x17, 0x1E, 0x30)
            BORDER = Color(0x2E, 0x3A, 0x59)
            TEXT_PRIMARY = Color(0xE5, 0xEA, 0xF3)
            TEXT_SECONDARY = Color(0x9C, 0xA8, 0xC7)
            TEAL = Color(0x4C, 0xC9, 0xA4)
            MINT = Color(0x22, 0xB5, 0x8A)
            SKY = Color(0x5A, 0xB4, 0xE8)
            ROSE = Color(0xE5, 0x7A, 0x8C)
            AMBER = Color(0xE0, 0xAC, 0x48)
            VIOLET = Color(0xAE, 0x8A, 0xEF)
            PINK = Color(0xD8, 0x6C, 0x9E)
            CYAN = Color(0x38, 0xB6, 0xCE)
        } else {
            FlatLightLaf.setup()
            BG_CANVAS = Color(0xF2, 0xF4, 0xF8)
            BG_SIDEBAR = Color(0xFA, 0xFB, 0xFD)
            BG_CARD = Color(0xFA, 0xFB, 0xFD)
            BG_ROW_ALT = Color(0xF3, 0xF6, 0xFA)
            BORDER = Color(0xCB, 0xD5, 0xE1)
            TEXT_PRIMARY = Color(0x1E, 0x29, 0x3B)
            TEXT_SECONDARY = Color(0x54, 0x62, 0x78)
            TEAL = Color(0x0E, 0x84, 0x60)
            MINT = Color(0x12, 0x9A, 0x70)
            SKY = Color(0x1B, 0x7E, 0xB5)
            ROSE = Color(0xC8, 0x43, 0x5E)
            AMBER = Color(0xC4, 0x7B, 0x1E)
            VIOLET = Color(0x6E, 0x4F, 0xD6)
            PINK = Color(0xC2, 0x3E, 0x7D)
            CYAN = Color(0x12, 0x82, 0x9C)
        }
        val inputBg = if (dark) Color(0x12, 0x18, 0x29) else Color(0xF6, 0xF8, 0xFC)
        UIManager.put("Panel.background", BG_CANVAS)
        UIManager.put("OptionPane.background", BG_CARD)
        UIManager.put("OptionPane.messageForeground", TEXT_PRIMARY)
        UIManager.put("ComboBox.background", inputBg)
        UIManager.put("ComboBox.foreground", TEXT_PRIMARY)
        UIManager.put("ComboBox.selectionBackground", Color(0x5B, 0x57, 0xD6))
        UIManager.put("ComboBox.selectionForeground", Color.WHITE)
        UIManager.put("TextField.background", inputBg)
        UIManager.put("TextField.foreground", TEXT_PRIMARY)
        UIManager.put("TextField.caretForeground", TEAL)
        UIManager.put("Table.background", BG_CARD)
        UIManager.put("Table.alternateRowColor", BG_ROW_ALT)
        UIManager.put("Table.foreground", TEXT_PRIMARY)
        UIManager.put("Table.selectionBackground", Color(0x5B, 0x57, 0xD6, 65))
        UIManager.put("Table.gridColor", BORDER)
        UIManager.put("TableHeader.background", BG_SIDEBAR)
        UIManager.put("TableHeader.foreground", TEXT_SECONDARY)
        UIManager.put("ScrollPane.background", BG_CANVAS)
        UIManager.put("ProgressBar.background", inputBg)
        UIManager.put("ProgressBar.selectionForeground", Color(0x09, 0x0F, 0x1D))
        UIManager.put("ProgressBar.selectionBackground", TEXT_PRIMARY)
    }
}

/**
 * FlowLayout that wraps components onto new rows when horizontal space is limited.
 */
class WrapLayout(align: Int = LEFT, hgap: Int = 6, vgap: Int = 6) : FlowLayout(align, hgap, vgap) {
    override fun preferredLayoutSize(target: Container): Dimension = layoutSize(target, true)
    override fun minimumLayoutSize(target: Container): Dimension = layoutSize(target, false)

    private fun layoutSize(target: Container, preferred: Boolean): Dimension {
        synchronized(target.treeLock) {
            var targetWidth = target.width
            if (targetWidth == 0) targetWidth = Int.MAX_VALUE
            val insets = target.insets
            val maxWidth = targetWidth - (insets.left + insets.right + hgap * 2)
            val dim = Dimension(0, 0)
            var rowWidth = 0
            var rowHeight = 0
            for (i in 0 until target.componentCount) {
                val m = target.getComponent(i)
                if (m.isVisible) {
                    val d = if (preferred) m.preferredSize else m.minimumSize
                    if (rowWidth + d.width > maxWidth && rowWidth > 0) {
                        dim.width = maxOf(dim.width, rowWidth)
                        dim.height += rowHeight + vgap
                        rowWidth = 0
                        rowHeight = 0
                    }
                    if (rowWidth != 0) rowWidth += hgap
                    rowWidth += d.width
                    rowHeight = maxOf(rowHeight, d.height)
                }
            }
            dim.width = maxOf(dim.width, rowWidth) + insets.left + insets.right + hgap * 2
            dim.height += rowHeight + insets.top + insets.bottom + vgap * 2
            return dim
        }
    }
}

object DesktopUiHelpers {
    fun readOnlyModel(vararg cols: String) = object : DefaultTableModel(cols, 0) {
        override fun isCellEditable(row: Int, column: Int) = false
    }

    private fun isNumericColumnHeader(header: String): Boolean {
        val h = header.trim().lowercase()
        return h == "id" || h == "year" || h == "schemes" || h == "days" ||
            h.contains("amount") || h.contains("budget") || h.contains("spent") ||
            h.contains("spend") || h.contains("remainder") || h.contains("per day") ||
            h.contains("investment") || h.contains("balance") || h.contains("billed") ||
            h.contains("value") || h.contains("invested") || h.contains("returns") ||
            h.contains("change") || h.contains("share") || h.contains("sip") ||
            h.contains("target") || h.contains("achieved") || h.contains("premium") ||
            h.contains("remaining") || h.contains("sum assured") || h.contains("units") ||
            (h.contains("nav") && !h.contains("date")) || h == "p&l" ||
            h == "current" || h == "cost" || h == "cycle spend"
    }

    private fun isNumericCellText(text: String): Boolean {
        val t = text.trim()
        if (t.isEmpty() || t == "—" || t == "-") return false
        if (t.startsWith("₹") || t.startsWith("+₹") || t.startsWith("-₹") || t.endsWith("%")) return true
        return t.replace(",", "").toDoubleOrNull() != null
    }

    private fun resolveColumnAlignment(table: JTable, col: Int, cellText: String? = null): Int {
        val header = table.columnModel.getColumn(col).headerValue?.toString() ?: ""
        if (isNumericColumnHeader(header)) return SwingConstants.RIGHT
        if (cellText != null && isNumericCellText(cellText)) return SwingConstants.RIGHT
        return SwingConstants.CENTER
    }

    fun styledTable(model: DefaultTableModel, signedAmountCol: Int = -1): JTable {
        val t = object : JTable(model) {
            override fun getScrollableTracksViewportWidth(): Boolean {
                return preferredSize.width < (parent?.width ?: 0)
            }
        }
        t.rowHeight = 28
        t.showHorizontalLines = true
        t.showVerticalLines = false
        t.autoCreateRowSorter = true
        t.autoResizeMode = JTable.AUTO_RESIZE_OFF
        t.font = Font("Segoe UI", Font.PLAIN, 12)
        t.tableHeader.font = Font("Segoe UI", Font.BOLD, 12)

        val baseHeaderRenderer = t.tableHeader.defaultRenderer
        t.tableHeader.defaultRenderer = javax.swing.table.TableCellRenderer { tbl, value, isSelected, hasFocus, row, col ->
            val comp = baseHeaderRenderer.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, col)
            if (comp is JLabel) {
                val align = resolveColumnAlignment(tbl, col)
                comp.horizontalAlignment = align
                comp.border = EmptyBorder(4, 8, 4, if (align == SwingConstants.RIGHT) 12 else 8)
            }
            comp
        }

        val alignedRenderer = object : DefaultTableCellRenderer() {
            override fun getTableCellRendererComponent(
                table: JTable, value: Any?, isSelected: Boolean, hasFocus: Boolean, row: Int, col: Int
            ): Component {
                val c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col)
                val text = value?.toString() ?: ""
                val align = resolveColumnAlignment(table, col, text)
                horizontalAlignment = align
                border = EmptyBorder(0, 8, 0, if (align == SwingConstants.RIGHT) 12 else 8)
                val modelCol = table.convertColumnIndexToModel(col)
                if (!isSelected) {
                    foreground = if (signedAmountCol >= 0 && modelCol == signedAmountCol) {
                        when {
                            text.startsWith("-") -> ThemeColors.ROSE
                            text.startsWith("+") || text.startsWith("₹") -> ThemeColors.MINT
                            else -> ThemeColors.TEXT_PRIMARY
                        }
                    } else {
                        ThemeColors.TEXT_PRIMARY
                    }
                }
                return c
            }
        }
        t.setDefaultRenderer(Any::class.java, alignedRenderer)
        for (c in 0 until t.columnModel.columnCount) {
            t.columnModel.getColumn(c).cellRenderer = alignedRenderer
        }
        return t
    }

    fun autoFitColumns(table: JTable) {
        val headerRenderer = table.tableHeader.defaultRenderer
        for (col in 0 until table.columnCount) {
            val column = table.columnModel.getColumn(col)
            var maxW = headerRenderer.getTableCellRendererComponent(table, column.headerValue, false, false, -1, col).preferredSize.width + 24
            val maxRows = minOf(table.rowCount, 60)
            for (row in 0 until maxRows) {
                val comp = table.prepareRenderer(table.getCellRenderer(row, col), row, col)
                maxW = maxOf(maxW, comp.preferredSize.width + 22)
            }
            column.preferredWidth = maxW.coerceIn(70, 340)
        }
    }

    fun wrapPageScroll(panel: JPanel): JScrollPane {
        return JScrollPane(panel).apply {
            border = null
            verticalScrollBar.unitIncrement = 18
            horizontalScrollBarPolicy = ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
        }
    }

    fun makeKpiCard(title: String, valueLabel: JLabel, accent: Color): JPanel {
        val card = FluidCardPanel(BorderLayout(6, 10), accentColor = accent)
        val lblTitle = JLabel(title).apply {
            font = Font("Segoe UI", Font.PLAIN, 12)
            foreground = ThemeColors.TEXT_SECONDARY
        }
        valueLabel.font = Font("Segoe UI", Font.BOLD, 21)
        valueLabel.foreground = accent
        card.add(lblTitle, BorderLayout.NORTH)
        card.add(valueLabel, BorderLayout.CENTER)
        return card
    }

    fun wrapComponent(title: String, comp: JComponent, accentColor: Color? = null): JPanel {
        val card = FluidCardPanel(BorderLayout(8, 8), accentColor = accentColor)
        card.add(JLabel(title).apply {
            font = Font("Segoe UI", Font.BOLD, 14)
            foreground = ThemeColors.TEXT_PRIMARY
        }, BorderLayout.NORTH)
        card.add(comp, BorderLayout.CENTER)
        return card
    }

    fun wrapTable(title: String, table: JTable, toolbar: JPanel? = null, minHeight: Int = 240, accentColor: Color? = null): JPanel {
        val card = FluidCardPanel(BorderLayout(8, 8), accentColor = accentColor)
        card.preferredSize = Dimension(0, minHeight)
        card.minimumSize = Dimension(0, minHeight)
        card.maximumSize = Dimension(Int.MAX_VALUE, minHeight + 80)
        val header = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            isOpaque = false
        }
        val lbl = JLabel(title).apply {
            font = Font("Segoe UI", Font.BOLD, 14)
            foreground = ThemeColors.TEXT_PRIMARY
            alignmentX = Component.LEFT_ALIGNMENT
        }
        header.add(lbl)
        if (toolbar != null) {
            toolbar.isOpaque = false
            toolbar.alignmentX = Component.LEFT_ALIGNMENT
            header.add(Box.createVerticalStrut(6))
            header.add(toolbar)
        }

        card.add(header, BorderLayout.NORTH)
        card.add(JScrollPane(table).apply {
            border = BorderFactory.createEmptyBorder()
            viewport.background = ThemeColors.BG_CARD
        }, BorderLayout.CENTER)
        return card
    }
}
