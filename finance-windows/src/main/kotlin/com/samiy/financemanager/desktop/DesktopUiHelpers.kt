package com.samiy.financemanager.desktop

import com.formdev.flatlaf.FlatDarkLaf
import com.formdev.flatlaf.FlatLightLaf
import com.samiy.financemanager.core.FinanceCoreMath
import java.awt.*
import java.awt.datatransfer.StringSelection
import java.awt.event.FocusAdapter
import java.awt.event.FocusEvent
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import javax.swing.*
import javax.swing.border.EmptyBorder
import javax.swing.event.DocumentEvent
import javax.swing.event.DocumentListener
import javax.swing.event.PopupMenuEvent
import javax.swing.event.PopupMenuListener
import javax.swing.table.DefaultTableCellRenderer
import javax.swing.table.DefaultTableModel
import javax.swing.table.TableRowSorter

/** Represents a selectable item preserving a clean storage key while displaying rich contextual text. */
data class SelectOption(val key: String, val label: String) {
    override fun toString(): String = label
}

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
        t.autoResizeMode = JTable.AUTO_RESIZE_OFF
        t.rowSorter = createSmartSorter(model)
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

    /**
     * Builds a TableRowSorter that compares dd/MM/yyyy dates chronologically and ₹/% numbers numerically
     * instead of falling back to lexicographic string ordering.
     */
    fun createSmartSorter(model: DefaultTableModel): TableRowSorter<DefaultTableModel> {
        val sorter = TableRowSorter(model)
        val smartComparator = Comparator<Any?> { a, b -> compareTableCells(a, b) }
        for (c in 0 until model.columnCount) {
            sorter.setComparator(c, smartComparator)
        }
        return sorter
    }

    fun compareTableCells(a: Any?, b: Any?): Int {
        val sa = a?.toString()?.trim().orEmpty()
        val sb = b?.toString()?.trim().orEmpty()
        val da = FinanceCoreMath.parseSortableDateEpoch(sa)
        val dbVal = FinanceCoreMath.parseSortableDateEpoch(sb)
        if (da != null && dbVal != null) return da.compareTo(dbVal)
        val na = FinanceCoreMath.parseSortableNumber(sa)
        val nb = FinanceCoreMath.parseSortableNumber(sb)
        if (na != null && nb != null) return na.compareTo(nb)
        return sa.compareTo(sb, ignoreCase = true)
    }

    fun attachPopupMenu(
        table: JTable,
        menuBuilder: (viewRow: Int, viewCol: Int) -> JPopupMenu?
    ) {
        table.addMouseListener(object : MouseAdapter() {
            private fun handlePopup(e: MouseEvent) {
                if (!e.isPopupTrigger) return
                val row = table.rowAtPoint(e.point)
                val col = table.columnAtPoint(e.point)
                if (row >= 0 && row < table.rowCount && !table.isRowSelected(row)) {
                    table.setRowSelectionInterval(row, row)
                }
                if (row < 0) return
                val menu = menuBuilder(row, col) ?: return
                menu.show(e.component, e.x, e.y)
            }

            override fun mousePressed(e: MouseEvent) = handlePopup(e)
            override fun mouseReleased(e: MouseEvent) = handlePopup(e)
        })
    }

    fun copyTableCellToClipboard(table: JTable, viewRow: Int, viewCol: Int): String? {
        if (viewRow < 0 || viewCol < 0 || viewRow >= table.rowCount || viewCol >= table.columnCount) return null
        val value = table.getValueAt(viewRow, viewCol)?.toString()?.trim().orEmpty()
        if (value.isEmpty()) return null
        runCatching {
            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(value), null)
        }
        return value
    }

    /**
     * Replaces all rows in a sorted JTable without triggering O(N^2) intermediate TableRowSorter
     * re-evaluations, while preserving custom column renderers and active sort keys.
     */
    fun replaceTableRows(
        table: JTable,
        model: DefaultTableModel,
        rows: List<Array<Any?>>,
        autoFit: Boolean = true
    ) {
        val existingSorter = table.rowSorter
        val sortKeys = existingSorter?.sortKeys?.toList()
        if (existingSorter != null) {
            table.rowSorter = null
        }
        try {
            model.rowCount = 0
            for (row in rows) {
                model.addRow(row)
            }
        } finally {
            if (existingSorter != null) {
                (existingSorter as? DefaultRowSorter<*, *>)?.allRowsChanged()
                table.rowSorter = existingSorter
                if (!sortKeys.isNullOrEmpty()) {
                    runCatching { existingSorter.sortKeys = sortKeys }
                }
            }
        }
        if (autoFit) {
            autoFitColumns(table)
        }
    }

    fun autoFitColumns(table: JTable) {
        val cellFm = table.getFontMetrics(table.font)
        val headerFm = table.getFontMetrics(table.tableHeader.font)
        val maxRows = minOf(table.rowCount, 60)
        for (col in 0 until table.columnCount) {
            val column = table.columnModel.getColumn(col)
            val headerText = column.headerValue?.toString().orEmpty()
            var maxW = headerFm.stringWidth(headerText) + 28
            for (row in 0 until maxRows) {
                val valueStr = table.getValueAt(row, col)?.toString().orEmpty()
                if (valueStr.isNotEmpty()) {
                    maxW = maxOf(maxW, cellFm.stringWidth(valueStr) + 24)
                }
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

    fun fmtInrCompact(amount: Double): String = FinanceCoreMath.formatInrCompact(amount)

    fun fmtUnitsCompact(units: Double): String = FinanceCoreMath.formatUnitsCompact(units)

    fun stringOptions(items: Iterable<String>): List<SelectOption> =
        items.distinct().map { SelectOption(it, it) }

    fun stringOptions(vararg items: String): List<SelectOption> =
        items.distinct().map { SelectOption(it, it) }

    fun buildAccountOptions(
        db: DesktopDatabase,
        includeBlank: Boolean = false,
        blankLabel: String = ""
    ): List<SelectOption> {
        val out = mutableListOf<SelectOption>()
        if (includeBlank) out += SelectOption("", blankLabel)
        db.accounts.filter { it.name.isNotBlank() }.distinctBy { it.name.trim() }.forEach { acc ->
            val name = acc.name.trim()
            out += SelectOption(name, "$name • ${fmtInrCompact(acc.currentBalance)}")
        }
        return out
    }

    fun buildLoanOptions(
        db: DesktopDatabase,
        includeBlank: Boolean = false,
        blankLabel: String = ""
    ): List<SelectOption> {
        val out = mutableListOf<SelectOption>()
        if (includeBlank) out += SelectOption("", blankLabel)
        val ccDue = db.creditCardDueAmount()
        val ccPay = db.creditCardPaymentBalance()
        db.loans.filter { it.name.isNotBlank() }.distinctBy { it.name.trim() }.forEach { loan ->
            val name = loan.name.trim()
            val label = if (name.equals("CREDIT CARD", true)) {
                "$name • Due: ${fmtInrCompact(ccDue)} • Pay: ${fmtInrCompact(ccPay)}"
            } else {
                "$name • ${fmtInrCompact(loan.outstanding)}"
            }
            out += SelectOption(name, label)
        }
        return out
    }

    fun buildCreditCardOptions(
        db: DesktopDatabase,
        includeNone: Boolean = true,
        noneLabel: String = "None (Optional)"
    ): List<SelectOption> {
        val out = mutableListOf<SelectOption>()
        if (includeNone) out += SelectOption("", noneLabel)
        db.creditCards.filter { it.cardName.isNotBlank() }.distinctBy { it.cardName.trim() }.forEach { cc ->
            val name = cc.cardName.trim()
            out += SelectOption(
                name,
                "$name • Billed: ${fmtInrCompact(cc.billedAmount)} • Unbilled: ${fmtInrCompact(cc.unbilledAmount)}"
            )
        }
        return out
    }

    fun buildHoldingOptions(db: DesktopDatabase): List<SelectOption> {
        val unitsByScheme = linkedMapOf<String, Double>()
        val valByScheme = linkedMapOf<String, Double>()
        val navByScheme = linkedMapOf<String, Double>()
        db.holdings.filter { it.schemeName.isNotBlank() }.forEach { h ->
            val name = h.schemeName.trim()
            unitsByScheme[name] = (unitsByScheme[name] ?: 0.0) + h.units
            valByScheme[name] = (valByScheme[name] ?: 0.0) + h.currentValue
            if (h.nav > 0 && (navByScheme[name] ?: 0.0) <= 0.0) navByScheme[name] = h.nav
        }
        db.mutualFundTransactions.filter { it.schemeName.isNotBlank() }.forEach { tx ->
            val name = tx.schemeName.trim()
            if (!unitsByScheme.containsKey(name)) {
                unitsByScheme[name] = 0.0
                valByScheme[name] = 0.0
                val txNav = if (tx.currentNav > 0) tx.currentNav else tx.nav
                if (txNav > 0) navByScheme[name] = txNav
            }
        }
        return unitsByScheme.keys.map { name ->
            val u = unitsByScheme[name] ?: 0.0
            val v = valByScheme[name] ?: 0.0
            val nav = navByScheme[name] ?: 0.0
            val label = when {
                u > 0.0001 || kotlin.math.abs(v) > 0.01 -> "$name • ${fmtUnitsCompact(u).ifEmpty { "0u" }} • ${fmtInrCompact(v)}"
                nav > 0 -> "$name • NAV: ${fmtInrCompact(nav)}"
                else -> name
            }
            SelectOption(name, label)
        }
    }

    fun buildMfBucketOptions(db: DesktopDatabase): List<SelectOption> {
        val valByBucket = linkedMapOf<String, Double>()
        db.holdings.forEach { h ->
            val keys = listOf(h.savingsType.trim(), h.savingsCategory.trim()).filter { it.isNotBlank() }.distinct()
            keys.forEach { k ->
                valByBucket[k] = (valByBucket[k] ?: 0.0) + h.currentValue
            }
        }
        val fallback = if (valByBucket.isEmpty()) {
            listOf("Mutual Fund", "Emergency Mutual Fund", "Family Savings", "Kuvera Surplus(Family)")
        } else emptyList()
        return if (fallback.isNotEmpty()) {
            fallback.map { SelectOption(it, it) }
        } else {
            valByBucket.entries.map { (k, v) -> SelectOption(k, "$k • ${fmtInrCompact(v)}") }
        }
    }

    fun filterSelectOptions(allOptions: List<SelectOption>, query: String): List<SelectOption> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return allOptions
        return allOptions.filter { opt ->
            opt.label.lowercase(Locale.ROOT).contains(q) || opt.key.lowercase(Locale.ROOT).contains(q)
        }
    }

    private class SearchableComboState(
        var allOptions: List<SelectOption>,
        val allowCustom: Boolean,
        val isUpdating: AtomicBoolean = AtomicBoolean(false),
        var userTyping: Boolean = false,
        var lastCommittedLabel: String = ""
    )

    private const val SEARCHABLE_PROP = "finmngr.searchableComboState"

    /** Installs live substring type-to-search filtering on any JComboBox<SelectOption>. */
    fun makeSearchable(
        combo: JComboBox<SelectOption>,
        options: List<SelectOption>,
        initialKey: String? = null,
        allowCustom: Boolean = false
    ): JComboBox<SelectOption> {
        val state = SearchableComboState(options.toList(), allowCustom)
        combo.putClientProperty(SEARCHABLE_PROP, state)
        combo.isEditable = true
        combo.maximumRowCount = 12
        combo.font = Font("Segoe UI", Font.PLAIN, 13)

        val editorField = combo.editor.editorComponent as? JTextField
        if (editorField != null) {
            editorField.background = ThemeColors.BG_CARD
            editorField.foreground = ThemeColors.TEXT_PRIMARY
            editorField.caretColor = ThemeColors.MINT
            editorField.font = Font("Segoe UI", Font.PLAIN, 13)
            editorField.border = EmptyBorder(2, 6, 2, 6)
        }

        combo.model = DefaultComboBoxModel(state.allOptions.toTypedArray())
        selectOptionByKey(combo, initialKey ?: state.allOptions.firstOrNull()?.key.orEmpty())

        combo.addActionListener {
            if (state.isUpdating.get()) return@addActionListener
            val sel = combo.selectedItem as? SelectOption
            if (sel != null) {
                state.lastCommittedLabel = sel.label
            }
        }

        combo.addPopupMenuListener(object : PopupMenuListener {
            override fun popupMenuWillBecomeVisible(e: PopupMenuEvent?) {
                if (state.isUpdating.get() || editorField == null) return
                val curText = editorField.text ?: ""
                // When user clicks arrow after an item was committed (or empty), show full unfiltered list
                val isCommittedExact = state.allOptions.any { it.label == curText }
                if (isCommittedExact && combo.model.size < state.allOptions.size) {
                    state.isUpdating.set(true)
                    val curKey = optionKey(combo)
                    combo.model = DefaultComboBoxModel(state.allOptions.toTypedArray())
                    val match = state.allOptions.firstOrNull { it.key.equals(curKey, true) }
                        ?: state.allOptions.firstOrNull { it.label == curText }
                    combo.selectedItem = match
                    editorField.text = curText
                    state.isUpdating.set(false)
                }
            }
            override fun popupMenuWillBecomeInvisible(e: PopupMenuEvent?) {}
            override fun popupMenuCanceled(e: PopupMenuEvent?) {}
        })

        if (editorField != null) {
            editorField.addKeyListener(object : KeyAdapter() {
                override fun keyPressed(e: KeyEvent) {
                    val code = e.keyCode
                    if (code != KeyEvent.VK_UP && code != KeyEvent.VK_DOWN &&
                        code != KeyEvent.VK_ENTER && code != KeyEvent.VK_ESCAPE &&
                        code != KeyEvent.VK_TAB && !e.isActionKey
                    ) {
                        state.userTyping = true
                    }
                    if (code == KeyEvent.VK_ENTER) {
                        val cur = editorField.text.trim()
                        val exact = state.allOptions.firstOrNull {
                            it.label.equals(cur, true) || it.key.equals(cur, true)
                        }
                        if (exact != null) {
                            state.isUpdating.set(true)
                            combo.selectedItem = exact
                            state.lastCommittedLabel = exact.label
                            editorField.text = exact.label
                            state.isUpdating.set(false)
                        } else if (!state.allowCustom && combo.model.size > 0) {
                            val first = combo.model.getElementAt(0)
                            state.isUpdating.set(true)
                            combo.selectedItem = first
                            state.lastCommittedLabel = first.label
                            editorField.text = first.label
                            state.isUpdating.set(false)
                        }
                        combo.isPopupVisible = false
                    }
                }

                override fun keyTyped(e: KeyEvent) {
                    if (e.keyChar != KeyEvent.CHAR_UNDEFINED && !e.isActionKey) {
                        state.userTyping = true
                    }
                }
            })

            editorField.addFocusListener(object : FocusAdapter() {
                override fun focusLost(e: FocusEvent?) {
                    if (state.isUpdating.get() || state.allowCustom) return
                    val typed = editorField.text?.trim() ?: ""
                    val exact = state.allOptions.firstOrNull {
                        it.label.equals(typed, true) || it.key.equals(typed, true)
                    }
                    if (exact != null) {
                        state.isUpdating.set(true)
                        combo.selectedItem = exact
                        state.lastCommittedLabel = exact.label
                        editorField.text = exact.label
                        state.isUpdating.set(false)
                    } else if (combo.selectedItem is SelectOption) {
                        val sel = combo.selectedItem as SelectOption
                        state.isUpdating.set(true)
                        editorField.text = sel.label
                        state.lastCommittedLabel = sel.label
                        state.isUpdating.set(false)
                    }
                }
            })

            editorField.document.addDocumentListener(object : DocumentListener {
                private fun onDocChange() {
                    if (state.isUpdating.get()) return
                    SwingUtilities.invokeLater {
                        if (state.isUpdating.get()) return@invokeLater
                        val typed = editorField.text ?: ""
                        if (!state.userTyping && typed == state.lastCommittedLabel) return@invokeLater
                        state.userTyping = false
                        val matches = filterSelectOptions(state.allOptions, typed)
                        val caret = editorField.caretPosition
                        state.isUpdating.set(true)
                        try {
                            if (combo.isPopupVisible) combo.isPopupVisible = false
                            val newModel = DefaultComboBoxModel(matches.toTypedArray())
                            newModel.selectedItem = null
                            combo.model = newModel
                            editorField.text = typed
                            editorField.caretPosition = caret.coerceIn(0, typed.length)
                            if (editorField.hasFocus() || combo.hasFocus()) {
                                combo.isPopupVisible = matches.isNotEmpty()
                            }
                        } finally {
                            state.isUpdating.set(false)
                        }
                    }
                }

                override fun insertUpdate(e: DocumentEvent?) = onDocChange()
                override fun removeUpdate(e: DocumentEvent?) = onDocChange()
                override fun changedUpdate(e: DocumentEvent?) = onDocChange()
            })
        }
        return combo
    }

    fun updateSearchableOptions(
        combo: JComboBox<SelectOption>,
        newOptions: List<SelectOption>,
        targetKey: String? = null
    ) {
        val state = combo.getClientProperty(SEARCHABLE_PROP) as? SearchableComboState
        if (state == null) {
            makeSearchable(combo, newOptions, targetKey)
            return
        }
        val preserveKey = targetKey ?: optionKey(combo)
        state.isUpdating.set(true)
        try {
            state.allOptions = newOptions.toList()
            combo.model = DefaultComboBoxModel(state.allOptions.toTypedArray())
            val match = state.allOptions.firstOrNull { it.key.equals(preserveKey, true) }
                ?: state.allOptions.firstOrNull { it.label.equals(preserveKey, true) }
                ?: if (state.allowCustom && preserveKey.isNotBlank()) SelectOption(preserveKey, preserveKey) else state.allOptions.firstOrNull()
            combo.selectedItem = match
            val txt = match?.label ?: ""
            state.lastCommittedLabel = txt
            (combo.editor.editorComponent as? JTextField)?.text = txt
        } finally {
            state.isUpdating.set(false)
        }
    }

    fun selectOptionByKey(combo: JComboBox<SelectOption>, keyOrLabel: String) {
        val state = combo.getClientProperty(SEARCHABLE_PROP) as? SearchableComboState
        val target = keyOrLabel.trim()
        val match = state?.allOptions?.firstOrNull { it.key.equals(target, true) }
            ?: state?.allOptions?.firstOrNull { it.label.equals(target, true) }
            ?: run {
                val m = combo.model
                (0 until m.size).mapNotNull { m.getElementAt(it) }.firstOrNull {
                    it.key.equals(target, true) || it.label.equals(target, true)
                }
            }
        val editorField = combo.editor.editorComponent as? JTextField
        state?.isUpdating?.set(true)
        try {
            if (match != null) {
                if (state != null && combo.model.size < state.allOptions.size) {
                    combo.model = DefaultComboBoxModel(state.allOptions.toTypedArray())
                }
                combo.selectedItem = match
                state?.lastCommittedLabel = match.label
                editorField?.text = match.label
            } else if (state?.allowCustom == true || target.isNotEmpty()) {
                val customOpt = SelectOption(target, target)
                combo.selectedItem = customOpt
                state?.lastCommittedLabel = target
                editorField?.text = target
            } else {
                combo.selectedItem = null
                state?.lastCommittedLabel = ""
                editorField?.text = ""
            }
        } finally {
            state?.isUpdating?.set(false)
        }
    }

    fun optionKey(combo: JComboBox<*>): String {
        val state = combo.getClientProperty(SEARCHABLE_PROP) as? SearchableComboState
        val sel = combo.selectedItem
        val editorText = (combo.editor?.editorComponent as? JTextField)?.text?.trim() ?: ""
        if (sel is SelectOption && (editorText.isEmpty() || editorText == sel.label)) {
            return sel.key
        }
        val query = editorText.ifBlank { (sel as? SelectOption)?.label ?: sel?.toString()?.trim() ?: "" }
        if (state != null) {
            val match = state.allOptions.firstOrNull {
                it.label.equals(query, true) || it.key.equals(query, true)
            }
            if (match != null) return match.key
            return if (state.allowCustom) query else ""
        }
        return if (sel is SelectOption) sel.key else query
    }
}
