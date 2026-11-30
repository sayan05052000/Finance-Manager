package com.samiy.financemanager.desktop

import com.formdev.flatlaf.FlatDarkLaf
import java.awt.*
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import javax.imageio.ImageIO
import javax.swing.*
import javax.swing.border.EmptyBorder
import javax.swing.event.DocumentEvent
import javax.swing.event.DocumentListener
import javax.swing.table.DefaultTableCellRenderer
import javax.swing.table.DefaultTableModel

object ThemeColors {
    val BG_CANVAS = Color(0x0B, 0x11, 0x20)
    val BG_SIDEBAR = Color(0x11, 0x18, 0x27)
    val BG_CARD = Color(0x1E, 0x29, 0x3B)
    val BG_ROW_ALT = Color(0x16, 0x20, 0x32)
    val BORDER = Color(0x33, 0x41, 0x55)
    val TEXT_PRIMARY = Color(0xF8, 0xFA, 0xFC)
    val TEXT_SECONDARY = Color(0x94, 0xA3, 0xB8)
    val TEAL = Color(0x2D, 0xD4, 0xBF)
    val MINT = Color(0x34, 0xD3, 0x99)
    val SKY = Color(0x38, 0xBD, 0xF8)
    val ROSE = Color(0xFB, 0x71, 0x85)
    val AMBER = Color(0xFB, 0xBF, 0x24)
}

/**
 * FlowLayout that wraps components onto new rows when horizontal space is limited,
 * preventing any button/dropdown overlap at any window size.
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
            var dim = Dimension(0, 0)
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

fun main() {
    FlatDarkLaf.setup()
    UIManager.put("Panel.background", ThemeColors.BG_CANVAS)
    UIManager.put("OptionPane.background", ThemeColors.BG_CARD)
    UIManager.put("OptionPane.messageForeground", ThemeColors.TEXT_PRIMARY)
    UIManager.put("ComboBox.background", Color(0x0F, 0x17, 0x2A))
    UIManager.put("ComboBox.foreground", ThemeColors.TEXT_PRIMARY)
    UIManager.put("ComboBox.selectionBackground", Color(0x0D, 0x94, 0x88))
    UIManager.put("ComboBox.selectionForeground", Color.WHITE)
    UIManager.put("TextField.background", Color(0x0F, 0x17, 0x2A))
    UIManager.put("TextField.foreground", ThemeColors.TEXT_PRIMARY)
    UIManager.put("TextField.caretForeground", ThemeColors.TEAL)
    UIManager.put("ScrollBar.width", 10)
    UIManager.put("ScrollBar.thumbArc", 999)
    UIManager.put("ScrollBar.thumbInsets", Insets(2, 2, 2, 2))
    UIManager.put("Table.background", ThemeColors.BG_CARD)
    UIManager.put("Table.alternateRowColor", ThemeColors.BG_ROW_ALT)
    UIManager.put("Table.foreground", ThemeColors.TEXT_PRIMARY)
    UIManager.put("Table.selectionBackground", Color(0x1D, 0x4E, 0xD8, 90))
    UIManager.put("Table.gridColor", ThemeColors.BORDER)
    UIManager.put("TableHeader.background", ThemeColors.BG_SIDEBAR)
    UIManager.put("TableHeader.foreground", ThemeColors.TEXT_SECONDARY)
    UIManager.put("ScrollPane.background", ThemeColors.BG_CANVAS)
    UIManager.put("Component.arc", 14)
    UIManager.put("Button.arc", 14)
    UIManager.put("TextComponent.arc", 12)

    SwingUtilities.invokeLater {
        FinanceDesktopFrame().isVisible = true
    }
}

class FinanceDesktopFrame : JFrame("Finance Manager — Desktop v3.4") {
    private val repo = DesktopRepository()
    private var db: DesktopDatabase = repo.loadCache()
    private val inrFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))

    private val cardLayout = CardLayout()
    private val contentPanel = JPanel(cardLayout)
    private val navButtons = LinkedHashMap<String, JButton>()

    private val lblStatus = JLabel("Cached data loaded")
    private val lblNetWorth = JLabel("Net Worth: ₹0")
    private val lblActiveCycle = JLabel("Active Cycle")
    private val btnSync = FluidPillButton("↻ Sync Now", primaryAccent = true)

    // Overview KPIs & Reminders
    private val kpiNetWorth = JLabel("₹0")
    private val kpiBank = JLabel("₹0")
    private val kpiHoldings = JLabel("₹0")
    private val kpiHoldingsGain = JLabel("₹0")
    private val kpiDebt = JLabel("₹0")
    private val kpiReceivables = JLabel("₹0")
    private val kpiCycleSpent = JLabel("₹0")
    private val kpiMonthlySip = JLabel("₹0")
    private val cycleProgressBar = JProgressBar(0, 100).apply { isStringPainted = true }
    private val remindersModel = readOnlyModel("Item", "Kind", "Due Date", "Amount")

    // Ledger
    private val txtSearch = JTextField()
    private val cmbTypeFilter = JComboBox(arrayOf("All Types", "Expense", "Income", "Transfer", "Investment", "Do not Consider"))
    private val cmbCycleFilter = JComboBox(arrayOf("All Cycles", "Active Cycle"))
    private val cmbSourceFilter = JComboBox(arrayOf("All Sources"))
    private val ledgerModel = readOnlyModel("ID", "Date", "Type", "Category", "Sub-Category", "Source", "Amount", "Notes")
    private val ledgerTable = styledTable(ledgerModel, signedAmountCol = 6)

    // Cycle & Budget
    private val budgetModel = readOnlyModel("Year", "Month", "Budget", "Spent", "Remainder", "Per Day", "Investment")
    private val budgetTable = styledTable(budgetModel, signedAmountCol = 4)
    private val cycleSubCatModel = readOnlyModel("Sub-Category", "Cycle Spend")
    private val cycleBarChart = CycleBarChartPanel()
    private val dailyTrajectoryChart = DailyExpenseTrajectoryPanel()

    // Accounts, Loans, Cards
    private val accountsModel = readOnlyModel("Bank Account", "Balance")
    private val loansModel = readOnlyModel("Loan / Ledger", "Kind", "Balance")
    private val cardsModel = readOnlyModel("Credit Card", "Billed", "Unbilled", "Due Date", "Status")
    private val cardsTable = styledTable(cardsModel)

    // Holdings & SIPs
    private val holdingsModel = readOnlyModel("Scheme", "Category", "Sub-Category", "Savings Type", "Units", "NAV", "NAV Date", "Invested", "Current", "Returns", "1D Change")
    private val holdingsTable = styledTable(holdingsModel, signedAmountCol = 9)
    private val holdingsSummaryModel = readOnlyModel("Category / Sub-Category", "Schemes", "Invested", "Current Value", "Returns", "1D Change", "Share %")
    private val holdingsSummaryTable = styledTable(holdingsSummaryModel, signedAmountCol = 4)
    private val cmbHoldingsCatFilter = JComboBox(arrayOf("All Categories"))
    private val cmbHoldingsSubCatFilter = JComboBox(arrayOf("All Sub-Categories"))
    private val sipsModel = readOnlyModel("Fund Name", "Role", "Current SIP", "Month", "Status", "Next SIP", "Bank", "Platform")
    private val sipsTable = styledTable(sipsModel)
    private val holdingsGrowthChart = HoldingsGrowthChartPanel()

    // Goals & Insurance
    private val goalsModel = readOnlyModel("Goal", "Target", "Current", "Achieved %", "Contributions")
    private val goalsTable = styledTable(goalsModel)
    private val insuranceModel = readOnlyModel("Policy #", "Sub-Category", "Premium", "Due Date", "Last Paid", "Remaining", "Sum Assured")
    private val insuranceTable = styledTable(insuranceModel)

    init {
        defaultCloseOperation = EXIT_ON_CLOSE
        setSize(1320, 820)
        minimumSize = Dimension(1060, 680)
        setLocationRelativeTo(null)
        contentPane.background = ThemeColors.BG_CANVAS
        layout = BorderLayout()

        loadAppIcon()?.let { iconImage = it }

        add(buildSidebar(), BorderLayout.WEST)

        val mainArea = JPanel(BorderLayout())
        mainArea.background = ThemeColors.BG_CANVAS
        mainArea.add(buildHeader(), BorderLayout.NORTH)

        contentPanel.background = ThemeColors.BG_CANVAS
        contentPanel.add(buildOverviewPanel(), "Overview")
        contentPanel.add(buildLedgerPanel(), "Ledger")
        contentPanel.add(buildBudgetPanel(), "Cycle & Budget")
        contentPanel.add(buildAccountsPanel(), "Accounts & Cards")
        contentPanel.add(buildHoldingsPanel(), "Holdings & SIPs")
        contentPanel.add(buildGoalsInsurancePanel(), "Goals & Insurance")
        mainArea.add(contentPanel, BorderLayout.CENTER)
        mainArea.add(buildFooter(), BorderLayout.SOUTH)

        add(mainArea, BorderLayout.CENTER)

        switchPage("Overview")
        refreshUi()
        triggerSync()
    }

    private fun loadAppIcon(): Image? = try {
        javaClass.getResourceAsStream("/logo_finmngr.png")?.use { ImageIO.read(it) }
    } catch (_: Exception) { null }

    private fun buildSidebar(): JPanel {
        val sidebar = JPanel()
        sidebar.layout = BoxLayout(sidebar, BoxLayout.Y_AXIS)
        sidebar.background = ThemeColors.BG_SIDEBAR
        sidebar.preferredSize = Dimension(225, 0)
        sidebar.border = BorderFactory.createMatteBorder(0, 0, 0, 1, ThemeColors.BORDER)

        val brandPanel = JPanel(FlowLayout(FlowLayout.LEFT, 10, 14))
        brandPanel.background = ThemeColors.BG_SIDEBAR
        brandPanel.maximumSize = Dimension(225, 68)
        loadAppIcon()?.let { img ->
            brandPanel.add(JLabel(ImageIcon(img.getScaledInstance(32, 32, Image.SCALE_SMOOTH))))
        }
        val brandTitle = JLabel("FinMngr").apply {
            font = Font("Segoe UI", Font.BOLD, 18)
            foreground = ThemeColors.TEAL
        }
        val ver = JLabel("v3.4").apply {
            font = Font("Segoe UI", Font.PLAIN, 11)
            foreground = ThemeColors.TEXT_SECONDARY
        }
        brandPanel.add(brandTitle)
        brandPanel.add(ver)
        sidebar.add(brandPanel)
        sidebar.add(Box.createVerticalStrut(10))

        val pages = listOf("Overview", "Ledger", "Cycle & Budget", "Accounts & Cards", "Holdings & SIPs", "Goals & Insurance")
        for (page in pages) {
            val btn = JButton(page).apply {
                horizontalAlignment = SwingConstants.LEFT
                font = Font("Segoe UI", Font.BOLD, 13)
                isFocusPainted = false
                isBorderPainted = false
                maximumSize = Dimension(205, 42)
                preferredSize = Dimension(205, 42)
                alignmentX = Component.CENTER_ALIGNMENT
                cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                addActionListener { switchPage(page) }
            }
            navButtons[page] = btn
            sidebar.add(btn)
            sidebar.add(Box.createVerticalStrut(6))
        }
        sidebar.add(Box.createVerticalGlue())
        return sidebar
    }

    private fun switchPage(page: String) {
        cardLayout.show(contentPanel, page)
        navButtons.forEach { (name, btn) ->
            val active = name == page
            btn.background = if (active) Color(0x1E, 0x3A, 0x4C) else ThemeColors.BG_SIDEBAR
            btn.foreground = if (active) ThemeColors.TEAL else ThemeColors.TEXT_SECONDARY
        }
    }

    private fun buildHeader(): JPanel {
        val panel = JPanel(BorderLayout(12, 0))
        panel.background = ThemeColors.BG_CANVAS
        panel.border = BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeColors.BORDER),
            EmptyBorder(14, 20, 12, 20)
        )
        val left = JPanel(FlowLayout(FlowLayout.LEFT, 12, 0)).apply { background = ThemeColors.BG_CANVAS }
        lblNetWorth.font = Font("Segoe UI", Font.BOLD, 17)
        lblNetWorth.foreground = ThemeColors.MINT
        lblActiveCycle.font = Font("Segoe UI", Font.PLAIN, 12)
        lblActiveCycle.foreground = ThemeColors.SKY
        left.add(lblNetWorth)
        left.add(lblActiveCycle)

        btnSync.apply {
            background = Color(0x0D, 0x94, 0x88)
            foreground = Color.WHITE
            font = Font("Segoe UI", Font.BOLD, 12)
            isFocusPainted = false
            addActionListener { triggerSync() }
        }
        panel.add(left, BorderLayout.WEST)
        panel.add(btnSync, BorderLayout.EAST)
        return panel
    }

    private fun buildOverviewPanel(): JComponent {
        val outer = JPanel(BorderLayout(14, 14))
        outer.background = ThemeColors.BG_CANVAS
        outer.border = EmptyBorder(18, 20, 18, 20)

        val topSection = JPanel(BorderLayout(12, 12)).apply { background = ThemeColors.BG_CANVAS }
        val grid = JPanel(GridLayout(2, 4, 14, 14)).apply { background = ThemeColors.BG_CANVAS }
        grid.add(makeKpiCard("Estimated Net Worth", kpiNetWorth, ThemeColors.TEAL))
        grid.add(makeKpiCard("Bank Balance", kpiBank, ThemeColors.MINT))
        grid.add(makeKpiCard("Holdings Market Value", kpiHoldings, ThemeColors.SKY))
        grid.add(makeKpiCard("Holdings Total Returns", kpiHoldingsGain, ThemeColors.MINT))
        grid.add(makeKpiCard("Total Loan Debt", kpiDebt, ThemeColors.ROSE))
        grid.add(makeKpiCard("Receivables", kpiReceivables, ThemeColors.MINT))
        grid.add(makeKpiCard("Active Cycle Spent (6th-5th)", kpiCycleSpent, ThemeColors.AMBER))
        grid.add(makeKpiCard("Monthly SIP Commitment", kpiMonthlySip, ThemeColors.SKY))

        val card = FluidCardPanel(BorderLayout(8, 8)).apply {
            add(JLabel("Active Cycle Budget Utilization").apply {
                font = Font("Segoe UI", Font.BOLD, 13)
                foreground = ThemeColors.TEXT_PRIMARY
            }, BorderLayout.NORTH)
            add(cycleProgressBar, BorderLayout.CENTER)
        }
        topSection.add(grid, BorderLayout.CENTER)
        topSection.add(card, BorderLayout.SOUTH)

        outer.add(topSection, BorderLayout.NORTH)
        outer.add(wrapTable("Upcoming Due Reminders (Cards & Insurance)", styledTable(remindersModel), minHeight = 240), BorderLayout.CENTER)
        return wrapPageScroll(outer)
    }

    private fun wrapPageScroll(panel: JPanel): JScrollPane {
        return JScrollPane(panel).apply {
            border = null
            verticalScrollBar.unitIncrement = 18
            horizontalScrollBarPolicy = ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
        }
    }

    private fun makeKpiCard(title: String, valueLabel: JLabel, accent: Color): JPanel {
        val card = FluidCardPanel(BorderLayout(6, 10))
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

    private fun buildLedgerPanel(): JPanel {
        val panel = JPanel(BorderLayout(10, 10))
        panel.background = ThemeColors.BG_CANVAS
        panel.border = EmptyBorder(14, 18, 14, 18)

        val toolbar = JPanel(WrapLayout(FlowLayout.LEFT, 8, 6)).apply { background = ThemeColors.BG_CANVAS }

        txtSearch.columns = 18
        txtSearch.putClientProperty("JTextField.placeholderText", "Search notes, sub-category, amount...")
        txtSearch.document.addDocumentListener(object : DocumentListener {
            override fun insertUpdate(e: DocumentEvent?) = populateLedger()
            override fun removeUpdate(e: DocumentEvent?) = populateLedger()
            override fun changedUpdate(e: DocumentEvent?) = populateLedger()
        })
        cmbTypeFilter.addActionListener { populateLedger() }
        cmbCycleFilter.addActionListener { populateLedger() }
        cmbSourceFilter.addActionListener { populateLedger() }

        val btnSort = JButton("⇅ Sort Sheet").apply { addActionListener { sortSheetByDate() } }
        val btnExport = JButton("⤓ CSV").apply { addActionListener { exportLedgerCsv() } }
        val btnDelete = JButton("Delete").apply { addActionListener { deleteSelectedTransaction() } }
        val btnAdd = JButton("+ Add Tx").apply {
            background = Color(0x0D, 0x94, 0x88)
            foreground = Color.WHITE
            font = Font("Segoe UI", Font.BOLD, 12)
            addActionListener { showAddTransactionDialog() }
        }

        toolbar.add(JLabel("Search:"))
        toolbar.add(txtSearch)
        toolbar.add(cmbCycleFilter)
        toolbar.add(cmbTypeFilter)
        toolbar.add(cmbSourceFilter)
        toolbar.add(btnSort)
        toolbar.add(btnExport)
        toolbar.add(btnDelete)
        toolbar.add(btnAdd)

        ledgerTable.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (e.clickCount == 2 && ledgerTable.selectedRow >= 0) {
                    val modelRow = ledgerTable.convertRowIndexToModel(ledgerTable.selectedRow)
                    val id = (ledgerModel.getValueAt(modelRow, 0) as? Number)?.toLong() ?: return
                    db.transactions.firstOrNull { it.id == id }?.let { showTransactionDetails(it) }
                }
            }
        })

        panel.add(toolbar, BorderLayout.NORTH)
        panel.add(JScrollPane(ledgerTable), BorderLayout.CENTER)
        return panel
    }

    private fun buildBudgetPanel(): JComponent {
        val stack = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            background = ThemeColors.BG_CANVAS
            border = EmptyBorder(14, 18, 14, 18)
        }
        val chartsRow = JPanel(GridLayout(1, 2, 12, 12)).apply {
            background = ThemeColors.BG_CANVAS
            maximumSize = Dimension(Int.MAX_VALUE, 280)
        }
        chartsRow.add(wrapComponent("Cycle Analytics (Budget vs Spent vs Invested)", cycleBarChart))
        chartsRow.add(wrapComponent("Active Cycle Cumulative Spend Trajectory", dailyTrajectoryChart))

        stack.add(chartsRow)
        stack.add(Box.createVerticalStrut(12))
        stack.add(wrapTable("Monthly Budget Cycles (6th to 5th)", budgetTable, minHeight = 260))
        stack.add(Box.createVerticalStrut(12))
        stack.add(wrapTable("Active Cycle Spending by Sub-Category", styledTable(cycleSubCatModel), minHeight = 240))
        return wrapPageScroll(stack)
    }

    private fun buildAccountsPanel(): JComponent {
        val stack = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            background = ThemeColors.BG_CANVAS
            border = EmptyBorder(14, 18, 14, 18)
        }
        val cardToolbar = JPanel(WrapLayout(FlowLayout.LEFT, 6, 4)).apply { background = ThemeColors.BG_CARD }
        cardToolbar.add(JButton("+ Card").apply { addActionListener { showAddCreditCardDialog() } })
        cardToolbar.add(JButton("Edit Card").apply { addActionListener { showEditCreditCardDialog() } })
        cardToolbar.add(JButton("Bill Gen").apply { addActionListener { markSelectedCardBillGenerated() } })
        cardToolbar.add(JButton("Mark Paid").apply {
            background = Color(0x0D, 0x94, 0x88)
            foreground = Color.WHITE
            addActionListener { markSelectedCardPaid() }
        })

        stack.add(wrapTable("Credit Cards", cardsTable, cardToolbar, minHeight = 220))
        stack.add(Box.createVerticalStrut(12))
        stack.add(wrapTable("Bank Accounts", styledTable(accountsModel, signedAmountCol = 1), minHeight = 250))
        stack.add(Box.createVerticalStrut(12))
        stack.add(wrapTable("Loans / Receivables / Ledgers", styledTable(loansModel, signedAmountCol = 2), minHeight = 280))
        return wrapPageScroll(stack)
    }

    private fun buildHoldingsPanel(): JComponent {
        val stack = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            background = ThemeColors.BG_CANVAS
            border = EmptyBorder(14, 18, 14, 18)
        }

        val holdingsToolbar = JPanel(WrapLayout(FlowLayout.LEFT, 6, 4)).apply { background = ThemeColors.BG_CARD }
        cmbHoldingsCatFilter.addActionListener { populateHoldingsTable() }
        cmbHoldingsSubCatFilter.addActionListener { populateHoldingsTable() }
        holdingsToolbar.add(cmbHoldingsCatFilter)
        holdingsToolbar.add(cmbHoldingsSubCatFilter)
        holdingsToolbar.add(JButton("View MF Tx").apply { addActionListener { showMfTransactionsDialog() } })
        holdingsToolbar.add(JButton("+ Add MF Tx").apply {
            background = Color(0x0D, 0x94, 0x88)
            foreground = Color.WHITE
            addActionListener { showAddMfTransactionDialog() }
        })

        val sipToolbar = JPanel(WrapLayout(FlowLayout.LEFT, 6, 4)).apply { background = ThemeColors.BG_CARD }
        sipToolbar.add(JButton("Toggle Current").apply { addActionListener { toggleSelectedSipStatus("current") } })
        sipToolbar.add(JButton("Toggle Next").apply { addActionListener { toggleSelectedSipStatus("next") } })
        sipToolbar.add(JButton("Edit SIP").apply { addActionListener { showEditSipDialog() } })
        sipToolbar.add(JButton("Delete SIP").apply { addActionListener { deleteSelectedSip() } })
        sipToolbar.add(JButton("+ Add SIP").apply {
            background = Color(0x0D, 0x94, 0x88)
            foreground = Color.WHITE
            addActionListener { showAddSipDialog() }
        })

        holdingsTable.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (holdingsTable.selectedRow >= 0 && e.clickCount == 1) {
                    val modelRow = holdingsTable.convertRowIndexToModel(holdingsTable.selectedRow)
                    val scheme = holdingsModel.getValueAt(modelRow, 0)?.toString() ?: return
                    val subCat = holdingsModel.getValueAt(modelRow, 2)?.toString() ?: ""
                    showHoldingTransactionsDialog(scheme, subCat)
                }
            }
        })

        stack.add(wrapComponent("Portfolio Growth Over Time", holdingsGrowthChart).apply {
            preferredSize = Dimension(0, 300)
            maximumSize = Dimension(Int.MAX_VALUE, 310)
        })
        stack.add(Box.createVerticalStrut(12))
        stack.add(wrapTable("Category & Sub-Category Summary", holdingsSummaryTable, minHeight = 250))
        stack.add(Box.createVerticalStrut(12))
        stack.add(wrapTable("Mutual Fund Holdings (Click row for transactions)", holdingsTable, holdingsToolbar, minHeight = 300))
        stack.add(Box.createVerticalStrut(12))
        stack.add(wrapTable("Systematic Investment Plans (SIPs)", sipsTable, sipToolbar, minHeight = 250))

        return wrapPageScroll(stack)
    }

    private fun buildGoalsInsurancePanel(): JComponent {
        val stack = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            background = ThemeColors.BG_CANVAS
            border = EmptyBorder(14, 18, 14, 18)
        }

        val goalToolbar = JPanel(WrapLayout(FlowLayout.LEFT, 6, 4)).apply { background = ThemeColors.BG_CARD }
        goalToolbar.add(JButton("Edit Goal").apply { addActionListener { showEditGoalDialog() } })
        goalToolbar.add(JButton("Delete Goal").apply { addActionListener { deleteSelectedGoal() } })
        goalToolbar.add(JButton("+ Add Goal").apply {
            background = Color(0x0D, 0x94, 0x88)
            foreground = Color.WHITE
            addActionListener { showAddGoalDialog() }
        })

        val insToolbar = JPanel(WrapLayout(FlowLayout.LEFT, 6, 4)).apply { background = ThemeColors.BG_CARD }
        insToolbar.add(JButton("Edit Policy").apply { addActionListener { showEditPolicyDialog() } })
        insToolbar.add(JButton("+ Add Policy").apply {
            background = Color(0x0D, 0x94, 0x88)
            foreground = Color.WHITE
            addActionListener { showAddPolicyDialog() }
        })

        stack.add(wrapTable("Financial Goals", goalsTable, goalToolbar, minHeight = 270))
        stack.add(Box.createVerticalStrut(12))
        stack.add(wrapTable("Insurance Policies (LIC / Tata AIA)", insuranceTable, insToolbar, minHeight = 270))
        return wrapPageScroll(stack)
    }

    private fun wrapComponent(title: String, comp: JComponent): JPanel {
        val card = FluidCardPanel(BorderLayout(8, 8))
        card.add(JLabel(title).apply {
            font = Font("Segoe UI", Font.BOLD, 14)
            foreground = ThemeColors.TEXT_PRIMARY
        }, BorderLayout.NORTH)
        card.add(comp, BorderLayout.CENTER)
        return card
    }

    private fun wrapTable(title: String, table: JTable, toolbar: JPanel? = null, minHeight: Int = 240): JPanel {
        val card = FluidCardPanel(BorderLayout(8, 8))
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

    private fun readOnlyModel(vararg cols: String) = object : DefaultTableModel(cols, 0) {
        override fun isCellEditable(row: Int, column: Int) = false
    }

    private fun styledTable(model: DefaultTableModel, signedAmountCol: Int = -1): JTable {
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
        if (signedAmountCol >= 0) {
            t.columnModel.getColumn(signedAmountCol).cellRenderer = object : DefaultTableCellRenderer() {
                override fun getTableCellRendererComponent(
                    table: JTable, value: Any?, isSelected: Boolean, hasFocus: Boolean, row: Int, col: Int
                ): Component {
                    val c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col)
                    val text = value?.toString() ?: ""
                    if (!isSelected) {
                        foreground = when {
                            text.startsWith("-") -> ThemeColors.ROSE
                            text.startsWith("+") || text.startsWith("₹") -> ThemeColors.MINT
                            else -> ThemeColors.TEXT_PRIMARY
                        }
                    }
                    return c
                }
            }
        }
        return t
    }

    private fun autoFitColumns(table: JTable) {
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

    private fun buildFooter(): JPanel {
        val panel = JPanel(BorderLayout())
        panel.background = ThemeColors.BG_CANVAS
        panel.border = BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, ThemeColors.BORDER),
            EmptyBorder(6, 20, 8, 20)
        )
        lblStatus.foreground = ThemeColors.TEXT_SECONDARY
        val cacheLbl = JLabel("Local Cache: ~/.financemanager/cache.json").apply { foreground = ThemeColors.TEXT_SECONDARY }
        panel.add(lblStatus, BorderLayout.WEST)
        panel.add(cacheLbl, BorderLayout.EAST)
        return panel
    }

    private fun runAsync(statusMsg: String, block: () -> DesktopDatabase) {
        btnSync.isEnabled = false
        lblStatus.text = statusMsg
        Thread {
            try {
                val fresh = block()
                SwingUtilities.invokeLater {
                    db = fresh
                    refreshUi()
                    lblStatus.text = "Synced (${db.transactions.size} transactions, ${db.sips.size} SIPs)"
                    btnSync.isEnabled = true
                }
            } catch (e: Exception) {
                SwingUtilities.invokeLater {
                    lblStatus.text = "Error: ${e.message}"
                    btnSync.isEnabled = true
                    JOptionPane.showMessageDialog(this, e.message ?: "Operation failed", "Error", JOptionPane.ERROR_MESSAGE)
                }
            }
        }.start()
    }

    private fun triggerSync() = runAsync("Syncing with Google Sheets...") { repo.syncAll() }

    private fun currentIstCycle(): Pair<Int, Int> {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata"))
        val day = cal.get(Calendar.DAY_OF_MONTH)
        var cycMonth = cal.get(Calendar.MONTH) + 1
        var cycYear = cal.get(Calendar.YEAR)
        if (day < 6) {
            cycMonth -= 1
            if (cycMonth == 0) { cycMonth = 12; cycYear -= 1 }
        }
        return cycYear to cycMonth
    }

    private fun refreshUi() {
        val nw = db.estimatedNetWorth()
        val (cycYear, cycMonth) = currentIstCycle()
        val monthNames = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        lblActiveCycle.text = "• Active Cycle: ${monthNames[cycMonth - 1]} $cycYear (6th–5th)"
        lblNetWorth.text = "Net Worth: ${fmt(nw)}"

        kpiNetWorth.text = fmt(nw)
        kpiBank.text = fmt(db.totalBankBalance())
        kpiHoldings.text = fmt(db.totalHoldingsValue())
        val totalReturns = db.totalHoldingsValue() - db.totalHoldingsInvested()
        kpiHoldingsGain.text = (if (totalReturns >= 0) "+" else "") + fmt(totalReturns)
        kpiHoldingsGain.foreground = if (totalReturns >= 0) ThemeColors.MINT else ThemeColors.ROSE
        kpiDebt.text = fmt(db.totalLoanDebt())
        kpiReceivables.text = fmt(db.totalReceivables())
        kpiMonthlySip.text = fmt(db.totalSipMonthly())

        val cycleTx = db.transactions.filter { it.type.equals("Expense", true) && it.isInCycle(cycYear, cycMonth) }
        val cycleSpent = cycleTx.sumOf { if (it.debit != 0.0) -it.debit else it.debitWithoutSign }
        kpiCycleSpent.text = fmt(cycleSpent)

        val activeBudget = db.budget.firstOrNull { it.year == cycYear && it.monthNumber == cycMonth }?.budget ?: 0.0
        val pct = if (activeBudget > 0) ((cycleSpent / activeBudget) * 100).toInt().coerceIn(0, 100) else 0
        cycleProgressBar.value = pct
        cycleProgressBar.string = if (activeBudget > 0) "${fmt(cycleSpent)} / ${fmt(activeBudget)} ($pct%)" else fmt(cycleSpent)

        remindersModel.rowCount = 0
        db.creditCards.filter { it.billedAmount > 0 && !it.status.equals("Paid", true) }.forEach {
            remindersModel.addRow(arrayOf(it.cardName, "Credit Card Bill", it.formattedDueDate(), fmt(it.billedAmount)))
        }
        db.insurance.filter { it.formattedDueDate().isNotBlank() }.forEach {
            remindersModel.addRow(arrayOf(it.subCategory.ifBlank { it.policyNumber }, "Insurance", it.formattedDueDate(), fmt(it.premiumAmount)))
        }

        val currentSource = cmbSourceFilter.selectedItem?.toString() ?: "All Sources"
        val sources = mutableListOf("All Sources")
        sources.addAll(db.accounts.map { it.name }.filter { it.isNotBlank() })
        sources.addAll(db.loans.map { it.name }.filter { it.isNotBlank() })
        cmbSourceFilter.model = DefaultComboBoxModel(sources.distinct().toTypedArray())
        if (sources.contains(currentSource)) cmbSourceFilter.selectedItem = currentSource

        populateLedger()

        budgetModel.rowCount = 0
        db.budget.sortedWith(compareByDescending<DesktopBudget> { it.year }.thenByDescending { it.monthNumber }).forEach {
            budgetModel.addRow(arrayOf(it.year, it.month, fmt(it.budget), fmt(it.spend), fmt(it.remainder), fmt(it.canSpendPerDay), fmt(it.investment)))
        }
        cycleBarChart.setData(db.budget, cycYear, cycMonth)
        dailyTrajectoryChart.setData(db.transactions, cycYear, cycMonth, activeBudget)
        holdingsGrowthChart.setData(db.mutualFundTransactions, db.holdings, db.totalHoldingsValue(), db.totalHoldingsInvested())

        cycleSubCatModel.rowCount = 0
        cycleTx.groupBy { it.subCategory.ifBlank { "Uncategorized" } }
            .mapValues { (_, list) -> list.sumOf { if (it.debit != 0.0) -it.debit else it.debitWithoutSign } }
            .entries.sortedByDescending { it.value }
            .forEach { (k, v) -> cycleSubCatModel.addRow(arrayOf(k, fmt(v))) }

        accountsModel.rowCount = 0
        db.accounts.forEach { accountsModel.addRow(arrayOf(it.name, fmt(it.currentBalance))) }

        loansModel.rowCount = 0
        db.loans.forEach {
            val kind = when {
                it.name.equals("CREDIT CARD", true) -> "Debt (Due: ${fmt(db.creditCardDueAmount())})"
                it.isDebt -> "Debt"
                it.outstanding > 0 -> "Receivable"
                else -> "Ledger"
            }
            loansModel.addRow(arrayOf(it.name, kind, fmt(it.outstanding)))
        }

        cardsModel.rowCount = 0
        db.creditCards.forEach {
            cardsModel.addRow(arrayOf(it.cardName, fmt(it.billedAmount), fmt(it.unbilledAmount), it.formattedDueDate(), it.status))
        }

        val curCat = cmbHoldingsCatFilter.selectedItem?.toString() ?: "All Categories"
        val cats = (listOf("All Categories") + db.holdings.map { it.category.trim() }.filter { it.isNotBlank() }.distinct()).toTypedArray()
        cmbHoldingsCatFilter.model = DefaultComboBoxModel(cats)
        if (cats.contains(curCat)) cmbHoldingsCatFilter.selectedItem = curCat

        val curSubCat = cmbHoldingsSubCatFilter.selectedItem?.toString() ?: "All Sub-Categories"
        val subCats = (listOf("All Sub-Categories") + db.holdings.map { it.subCategory.ifBlank { it.savingsType }.trim() }.filter { it.isNotBlank() }.distinct()).toTypedArray()
        cmbHoldingsSubCatFilter.model = DefaultComboBoxModel(subCats)
        if (subCats.contains(curSubCat)) cmbHoldingsSubCatFilter.selectedItem = curSubCat

        populateHoldingsTable()

        holdingsSummaryModel.rowCount = 0
        val totalPortVal = db.totalHoldingsValue().coerceAtLeast(1.0)
        db.holdings.groupBy {
            val c = it.category.ifBlank { "Uncategorized" }
            val sc = it.subCategory.ifBlank { it.savingsType }.ifBlank { "General" }
            "$c → $sc"
        }.entries.sortedByDescending { e -> e.value.sumOf { it.currentValue } }.forEach { (group, list) ->
            val inv = list.sumOf { it.investedValue }
            val cur = list.sumOf { it.currentValue }
            val ret = list.sumOf { it.returns }
            val oneD = list.sumOf { it.oneDayChange }
            val retPrefix = if (ret >= 0) "+" else ""
            val share = (cur / totalPortVal) * 100.0
            holdingsSummaryModel.addRow(arrayOf(
                group, list.size, fmt(inv), fmt(cur), "$retPrefix${fmt(ret)}", fmt(oneD), String.format(Locale.US, "%.1f%%", share)
            ))
        }

        sipsModel.rowCount = 0
        db.sips.forEach {
            sipsModel.addRow(arrayOf(
                it.fundName, it.role, fmt(it.currentSip), it.currentMonth,
                it.currentStatus, fmt(it.nextSip), it.bankAccount, it.platform
            ))
        }

        goalsModel.rowCount = 0
        db.goals.forEach {
            val cur = db.calculateGoalBalance(it)
            val pct = if (it.targetAmount > 0) (cur / it.targetAmount) * 100.0 else it.achievedPercent
            goalsModel.addRow(arrayOf(
                it.name, fmt(it.targetAmount), fmt(cur),
                String.format(Locale.US, "%.1f%%", pct),
                it.contributionSummary()
            ))
        }

        insuranceModel.rowCount = 0
        db.insurance.forEach {
            insuranceModel.addRow(arrayOf(
                it.policyNumber, it.subCategory, fmt(it.premiumAmount),
                it.formattedDueDate(), it.formattedLastPaid(), it.installmentsRemaining, fmt(it.sumAssured)
            ))
        }
        autoFitColumns(budgetTable)
        autoFitColumns(cardsTable)
        autoFitColumns(holdingsSummaryTable)
        autoFitColumns(sipsTable)
        autoFitColumns(goalsTable)
        autoFitColumns(insuranceTable)
    }

    private fun populateLedger() {
        val q = txtSearch.text.trim().lowercase(Locale.ROOT)
        val typeFilter = cmbTypeFilter.selectedItem?.toString() ?: "All Types"
        val cycleFilter = cmbCycleFilter.selectedItem?.toString() ?: "All Cycles"
        val sourceFilter = cmbSourceFilter.selectedItem?.toString() ?: "All Sources"
        val (cycYear, cycMonth) = currentIstCycle()

        ledgerModel.rowCount = 0
        db.transactions
            .sortedWith(compareByDescending<DesktopTransaction> { it.epochDay() }.thenByDescending { it.id })
            .filter { tx ->
                val cycleOk = cycleFilter == "All Cycles" || tx.isInCycle(cycYear, cycMonth)
                val typeOk = typeFilter == "All Types" || tx.type.equals(typeFilter, true)
                val sourceOk = sourceFilter == "All Sources" ||
                    tx.account.equals(sourceFilter, true) ||
                    tx.loans.equals(sourceFilter, true)
                val qOk = q.isEmpty() ||
                    tx.subCategory.lowercase(Locale.ROOT).contains(q) ||
                    tx.description.lowercase(Locale.ROOT).contains(q) ||
                    tx.account.lowercase(Locale.ROOT).contains(q) ||
                    tx.loans.lowercase(Locale.ROOT).contains(q) ||
                    tx.taggedCreditCard.lowercase(Locale.ROOT).contains(q) ||
                    tx.category.lowercase(Locale.ROOT).contains(q) ||
                    tx.formattedDate().contains(q) ||
                    tx.effectiveAmount().toString().contains(q)
                cycleOk && typeOk && sourceOk && qOk
            }
            .forEach { tx ->
                val amt = tx.effectiveAmount()
                val formattedAmt = (if (amt > 0) "+" else "") + fmt(amt)
                ledgerModel.addRow(arrayOf(
                    tx.id, tx.formattedDate(), tx.type, tx.category, tx.subCategory,
                    tx.displaySource(), formattedAmt, tx.description
                ))
            }
        autoFitColumns(ledgerTable)
    }

    private fun showTransactionDetails(tx: DesktopTransaction) {
        val msg = """
            ID: #${tx.id}
            Date: ${tx.formattedDate()}
            Type: ${tx.type}
            Category: ${tx.category} / ${tx.subCategory}
            Source: ${tx.displaySource()}
            Credit: ${fmt(tx.credit)}
            Debit: ${fmt(tx.debit)}
            Net: ${fmt(tx.effectiveAmount())}
            Notes: ${tx.description}
        """.trimIndent()
        JOptionPane.showMessageDialog(this, msg, "Transaction Details", JOptionPane.INFORMATION_MESSAGE)
    }

    private fun sortSheetByDate() {
        val c = JOptionPane.showConfirmDialog(this, "Sort all transactions chronologically in Google Sheets and resync?", "Sort Sheet", JOptionPane.YES_NO_OPTION)
        if (c == JOptionPane.YES_OPTION) runAsync("Sorting Google Sheet by date...") { repo.sortByDateASC() }
    }

    private fun showAddTransactionDialog() {
        DesktopForms.showAddTransaction(this, db) { txMap ->
            runAsync("Adding transaction...") { repo.addTransaction(txMap) }
        }
    }

    private fun deleteSelectedTransaction() {
        val viewRow = ledgerTable.selectedRow
        if (viewRow < 0) return
        val id = (ledgerModel.getValueAt(ledgerTable.convertRowIndexToModel(viewRow), 0) as? Number)?.toLong() ?: return
        if (JOptionPane.showConfirmDialog(this, "Delete transaction #$id?", "Confirm Delete", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            runAsync("Deleting transaction #$id...") { repo.deleteTransaction(id) }
        }
    }

    private fun showAddCreditCardDialog() {
        DesktopForms.showAddCreditCard(this) { card ->
            runAsync("Adding credit card...") { repo.addCreditCard(card) }
        }
    }

    private fun markSelectedCardBillGenerated() {
        val row = cardsTable.selectedRow
        if (row < 0) { JOptionPane.showMessageDialog(this, "Select a credit card row first."); return }
        val cardName = cardsModel.getValueAt(cardsTable.convertRowIndexToModel(row), 0).toString()
        val card = db.creditCards.firstOrNull { it.cardName == cardName } ?: return
        runAsync("Generating bill for $cardName...") { repo.markCreditCardBillGenerated(cardName, card.unbilledAmount) }
    }

    private fun markSelectedCardPaid() {
        val row = cardsTable.selectedRow
        if (row < 0) { JOptionPane.showMessageDialog(this, "Select a credit card row first."); return }
        val cardName = cardsModel.getValueAt(cardsTable.convertRowIndexToModel(row), 0).toString()
        if (JOptionPane.showConfirmDialog(this, "Mark $cardName as Paid and advance due date by 1 month?", "Mark Paid", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            runAsync("Marking $cardName paid...") { repo.markCreditCardPaid(cardName) }
        }
    }

    private fun populateHoldingsTable() {
        val catFilter = cmbHoldingsCatFilter.selectedItem?.toString() ?: "All Categories"
        val subCatFilter = cmbHoldingsSubCatFilter.selectedItem?.toString() ?: "All Sub-Categories"
        holdingsModel.rowCount = 0
        db.holdings.filter {
            val cOk = catFilter == "All Categories" || it.category.equals(catFilter, true)
            val sc = it.subCategory.ifBlank { it.savingsType }
            val scOk = subCatFilter == "All Sub-Categories" || sc.equals(subCatFilter, true)
            cOk && scOk
        }.forEach {
            val retPrefix = if (it.returns >= 0) "+" else ""
            holdingsModel.addRow(arrayOf(
                it.schemeName, it.category, it.subCategory, it.savingsType,
                String.format(Locale.US, "%.3f", it.units), fmt(it.nav), it.formattedNavDate(),
                fmt(it.investedValue), fmt(it.currentValue), "$retPrefix${fmt(it.returns)}", fmt(it.oneDayChange)
            ))
        }
        autoFitColumns(holdingsTable)
    }

    private fun showHoldingTransactionsDialog(scheme: String, subCategory: String) {
        val tabs = JTabbedPane()

        val mfModel = readOnlyModel("Date", "Scheme", "Platform", "Folio", "Units", "NAV", "Amount", "Actual Inv")
        db.mutualFundTransactions
            .filter { it.schemeName.equals(scheme, true) }
            .sortedByDescending { DesktopDateHelper.epochDay(it.formattedDate()) }
            .forEach {
                mfModel.addRow(arrayOf(
                    it.formattedDate(), it.schemeName.ifBlank { it.schemeId }, it.platform, it.folioNumber,
                    String.format(Locale.US, "%.3f", it.units), fmt(it.nav), fmt(it.amount), fmt(it.actualInvested)
                ))
            }
        tabs.addTab("MF Transactions (${mfModel.rowCount})", JScrollPane(styledTable(mfModel)))

        val ledgerTxModel = readOnlyModel("ID", "Date", "Type", "Sub-Category", "Source", "Amount", "Notes")
        db.transactions
            .filter {
                it.subCategory.equals(scheme, true) ||
                    (subCategory.isNotBlank() && it.subCategory.equals(subCategory, true)) ||
                    it.description.contains(scheme, ignoreCase = true)
            }
            .sortedWith(compareByDescending<DesktopTransaction> { it.epochDay() }.thenByDescending { it.id })
            .forEach { tx ->
                val amt = tx.effectiveAmount()
                ledgerTxModel.addRow(arrayOf(
                    tx.id, tx.formattedDate(), tx.type, tx.subCategory, tx.displaySource(),
                    (if (amt > 0) "+" else "") + fmt(amt), tx.description
                ))
            }
        tabs.addTab("Ledger Transactions (${ledgerTxModel.rowCount})", JScrollPane(styledTable(ledgerTxModel, signedAmountCol = 5)))

        val dlg = JDialog(this, "$scheme — Transactions", true)
        dlg.setSize(1000, 540)
        dlg.setLocationRelativeTo(this)
        dlg.add(tabs)
        dlg.isVisible = true
    }

    private fun showMfTransactionsDialog(filterScheme: String? = null) {
        val model = readOnlyModel("Date", "Scheme", "Platform", "Folio", "Units", "NAV", "Amount", "Actual Inv")
        val list = if (filterScheme.isNullOrBlank()) {
            db.mutualFundTransactions
        } else {
            db.mutualFundTransactions.filter { it.schemeName.equals(filterScheme, true) }
        }
        list.sortedByDescending { DesktopDateHelper.epochDay(it.formattedDate()) }.forEach {
            model.addRow(arrayOf(
                it.formattedDate(),
                it.schemeName.ifBlank { it.schemeId },
                it.platform,
                it.folioNumber,
                String.format(Locale.US, "%.3f", it.units),
                fmt(it.nav),
                fmt(it.amount),
                fmt(it.actualInvested)
            ))
        }
        val title = if (filterScheme.isNullOrBlank()) {
            "Mutual Fund Transactions (${list.size})"
        } else {
            "$filterScheme — MF Transactions (${list.size})"
        }
        val dlg = JDialog(this, title, true)
        dlg.setSize(980, 520)
        dlg.setLocationRelativeTo(this)
        dlg.add(JScrollPane(styledTable(model)))
        dlg.isVisible = true
    }

    private fun showAddMfTransactionDialog() {
        DesktopForms.showAddMfTransaction(this, db) { tx ->
            runAsync("Adding MF transaction...") { repo.addMutualFundTransaction(tx) }
        }
    }

    private fun toggleSelectedSipStatus(targetMonth: String) {
        val row = sipsTable.selectedRow
        if (row < 0) { JOptionPane.showMessageDialog(this, "Select a SIP row first."); return }
        val fundName = sipsModel.getValueAt(sipsTable.convertRowIndexToModel(row), 0).toString()
        val sip = db.sips.firstOrNull { it.fundName == fundName } ?: return
        val cur = if (targetMonth == "next") sip.nextStatus else sip.currentStatus
        val next = if (cur.equals("Paid", true)) "Not Paid" else "Paid"
        runAsync("Updating SIP status...") { repo.updateSipStatus(fundName, targetMonth, next) }
    }

    private fun showAddSipDialog() {
        DesktopForms.showAddSip(this, db) { sip ->
            runAsync("Adding SIP...") { repo.addSip(sip) }
        }
    }

    private fun deleteSelectedSip() {
        val row = sipsTable.selectedRow
        if (row < 0) return
        val fundName = sipsModel.getValueAt(sipsTable.convertRowIndexToModel(row), 0).toString()
        if (JOptionPane.showConfirmDialog(this, "Delete SIP '$fundName'?", "Delete SIP", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            runAsync("Deleting SIP...") { repo.deleteSip(fundName) }
        }
    }

    private fun showEditCreditCardDialog() {
        val row = cardsTable.selectedRow
        if (row < 0) { JOptionPane.showMessageDialog(this, "Select a credit card row first."); return }
        val cardName = cardsModel.getValueAt(cardsTable.convertRowIndexToModel(row), 0).toString()
        val card = db.creditCards.firstOrNull { it.cardName == cardName } ?: return
        DesktopForms.showEditCreditCard(this, card) { updated ->
            runAsync("Updating credit card...") { repo.updateCreditCard(updated) }
        }
    }

    private fun showEditSipDialog() {
        val row = sipsTable.selectedRow
        if (row < 0) { JOptionPane.showMessageDialog(this, "Select a SIP row first."); return }
        val fundName = sipsModel.getValueAt(sipsTable.convertRowIndexToModel(row), 0).toString()
        val sip = db.sips.firstOrNull { it.fundName == fundName } ?: return
        DesktopForms.showEditSip(this, db, sip) { updated ->
            runAsync("Updating SIP...") { repo.updateSip(updated) }
        }
    }

    private fun showEditGoalDialog() {
        val row = goalsTable.selectedRow
        if (row < 0) { JOptionPane.showMessageDialog(this, "Select a goal row first."); return }
        val oldName = goalsModel.getValueAt(goalsTable.convertRowIndexToModel(row), 0).toString()
        val goal = db.goals.firstOrNull { it.name == oldName } ?: return
        DesktopForms.showEditGoal(this, db, goal) { updated ->
            runAsync("Updating goal...") { repo.updateGoal(oldName, updated) }
        }
    }

    private fun showEditPolicyDialog() {
        val row = insuranceTable.selectedRow
        if (row < 0) { JOptionPane.showMessageDialog(this, "Select a policy row first."); return }
        val policyNumber = insuranceModel.getValueAt(insuranceTable.convertRowIndexToModel(row), 0).toString()
        val pol = db.insurance.firstOrNull { it.policyNumber == policyNumber } ?: return
        DesktopForms.showEditPolicy(this, pol) { updated ->
            runAsync("Updating policy...") { repo.updatePolicy(updated) }
        }
    }

    private fun showAddGoalDialog() {
        DesktopForms.showAddGoal(this, db) { goal ->
            runAsync("Adding goal...") { repo.addGoal(goal) }
        }
    }

    private fun deleteSelectedGoal() {
        val row = goalsTable.selectedRow
        if (row < 0) return
        val name = goalsModel.getValueAt(goalsTable.convertRowIndexToModel(row), 0).toString()
        if (JOptionPane.showConfirmDialog(this, "Delete goal '$name'?", "Delete Goal", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            runAsync("Deleting goal...") { repo.deleteGoal(name) }
        }
    }

    private fun showAddPolicyDialog() {
        DesktopForms.showAddPolicy(this) { pol ->
            runAsync("Adding policy...") { repo.addPolicy(pol) }
        }
    }

    private fun exportLedgerCsv() {
        val chooser = JFileChooser()
        chooser.selectedFile = File("finmngr_ledger_export.csv")
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return
        val out = chooser.selectedFile
        out.bufferedWriter().use { w ->
            w.write("ID,Date,Type,Category,SubCategory,Source,Amount,Notes\n")
            for (r in 0 until ledgerModel.rowCount) {
                val cols = (0 until ledgerModel.columnCount).joinToString(",") { c ->
                    "\"${ledgerModel.getValueAt(r, c)?.toString()?.replace("\"", "\"\"") ?: ""}\""
                }
                w.write("$cols\n")
            }
        }
        lblStatus.text = "Exported CSV to ${out.name}"
    }

    private fun fmt(v: Double): String = inrFormat.format(v).replace("INR", "₹").replace(".00", "").trim()
}
