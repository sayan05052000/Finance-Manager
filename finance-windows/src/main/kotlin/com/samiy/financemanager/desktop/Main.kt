package com.samiy.financemanager.desktop

import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.desktop.DesktopUiHelpers.autoFitColumns
import com.samiy.financemanager.desktop.DesktopUiHelpers.readOnlyModel
import com.samiy.financemanager.desktop.DesktopUiHelpers.styledTable
import com.samiy.financemanager.desktop.panels.AccountsPanel
import com.samiy.financemanager.desktop.panels.CycleBudgetPanel
import com.samiy.financemanager.desktop.panels.GoalsInsurancePanel
import com.samiy.financemanager.desktop.panels.HoldingsPanel
import com.samiy.financemanager.desktop.panels.LedgerPanel
import com.samiy.financemanager.desktop.panels.OverviewPanel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.*
import java.awt.event.ActionEvent
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent
import java.awt.event.KeyEvent
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.io.File
import java.text.NumberFormat
import java.util.*
import javax.imageio.ImageIO
import javax.swing.*
import javax.swing.border.EmptyBorder
import javax.swing.table.DefaultTableCellRenderer

fun main() {
    ThemeColors.applyTheme(DesktopSecurity.isDarkTheme())
    UIManager.put("ScrollBar.width", 10)
    UIManager.put("ScrollBar.thumbArc", 999)
    UIManager.put("ScrollBar.thumbInsets", Insets(2, 2, 2, 2))
    UIManager.put("Component.arc", 14)
    UIManager.put("Button.arc", 14)
    UIManager.put("TextComponent.arc", 12)

    SwingUtilities.invokeLater {
        FinanceDesktopFrame().isVisible = true
    }
}

class FinanceDesktopFrame : JFrame("Finance Manager — Desktop v4.1") {
    private val uiScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val repo = DesktopRepository()
    private var db: DesktopDatabase = DesktopDatabase()
    @Volatile
    private var hasFreshSync: Boolean = false
    private val inrFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    private var privacyMasked: Boolean = DesktopSecurity.isPrivacyMode()
    private var lastNormalBounds: Rectangle? = null

    private val cardLayout = CardLayout()
    private val contentPanel = JPanel(cardLayout)
    private val navButtons = LinkedHashMap<String, JButton>()

    private val lblStatus = JLabel("Loading cached data…")
    private val lblNetWorth = JLabel("Net Worth: ₹0")
    private val lblActiveCycle = JLabel("Active Cycle")
    private val btnPrivacy = FluidPillButton(
        text = if (privacyMasked) "Show Balances" else "Hide Balances",
        icon = VectorIcon(if (privacyMasked) IconKind.EYE_OFF else IconKind.EYE, 14) { ThemeColors.TEXT_PRIMARY }
    )
    private val btnShortcuts = FluidPillButton(
        text = "? Shortcuts",
        icon = VectorIcon(IconKind.HELP, 14) { ThemeColors.TEXT_PRIMARY }
    )
    private val btnThemeToggle = FluidPillButton(
        text = if (ThemeColors.isDark) "Light Mode" else "Dark Mode",
        icon = VectorIcon(if (ThemeColors.isDark) IconKind.SUN else IconKind.MOON, 14) { ThemeColors.TEXT_PRIMARY }
    )
    private val btnSync = FluidPillButton(
        text = "Sync Now",
        tone = PillTone.PRIMARY_VIOLET,
        icon = VectorIcon(IconKind.REFRESH, 14) { Color.WHITE }
    )
    private val btnQueue = FluidPillButton(
        text = "Queue (0)",
        tone = PillTone.AMBER_ORANGE,
        icon = VectorIcon(IconKind.SORT, 13) { Color.WHITE }
    ).apply { isVisible = false }

    // Overview KPIs & Reminders
    private val kpiNetWorth = JLabel("₹0")
    private val kpiBank = JLabel("₹0")
    private val kpiHoldings = JLabel("₹0")
    private val kpiHoldingsGain = JLabel("₹0")
    private val kpiDebt = JLabel("₹0")
    private val kpiReceivables = JLabel("₹0")
    private val kpiCycleSpent = JLabel("₹0")
    private val kpiMonthlySip = JLabel("₹0")
    private val cycleProgressBar = FluidProgressBar()
    private val remindersModel = readOnlyModel("Item", "Kind", "Due Date", "Amount")

    // Ledger
    private val txtSearch = JTextField()
    private val cmbTypeFilter = JComboBox<SelectOption>().also {
        DesktopUiHelpers.makeSearchable(it, DesktopUiHelpers.stringOptions("All Types", "Expense", "Income", "Do not Consider"))
    }
    private val cmbCycleFilter = JComboBox<SelectOption>().also {
        DesktopUiHelpers.makeSearchable(it, DesktopUiHelpers.stringOptions("All Cycles", "Active Cycle"))
    }
    private val cmbSourceFilter = JComboBox<SelectOption>().also {
        DesktopUiHelpers.makeSearchable(it, listOf(SelectOption("All Sources", "All Sources")))
    }
    private val ledgerModel = readOnlyModel("ID", "Date", "Type", "Category", "Sub-Category", "Source", "Amount", "Notes")
    private val ledgerTable = styledTable(ledgerModel, signedAmountCol = 6).apply {
        columnModel.getColumn(2).cellRenderer = object : DefaultTableCellRenderer() {
            override fun getTableCellRendererComponent(
                table: JTable, value: Any?, isSelected: Boolean, hasFocus: Boolean, row: Int, col: Int
            ): Component {
                val c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col)
                horizontalAlignment = SwingConstants.CENTER
                val v = value?.toString() ?: ""
                if (!isSelected) {
                    foreground = when {
                        v.equals("Expense", true) -> ThemeColors.ROSE
                        v.equals("Income", true) -> ThemeColors.MINT
                        v.equals("Investment", true) -> ThemeColors.VIOLET
                        v.equals("Transfer", true) -> ThemeColors.SKY
                        else -> ThemeColors.AMBER
                    }
                    font = Font("Segoe UI", Font.BOLD, 12)
                }
                return c
            }
        }
    }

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
    private val cardsTable = styledTable(cardsModel).apply {
        addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (e.clickCount == 2 && selectedRow >= 0) {
                    showEditCreditCardDialog()
                }
            }
        })
    }

    // Holdings & SIPs
    private val txtHoldingsSearch = JTextField()
    private val holdingsModel = readOnlyModel("Scheme", "Category", "Sub-Category", "Savings Type", "Units", "NAV", "NAV Date", "Invested", "Current", "Returns", "1D Change")
    private val holdingsTable = styledTable(holdingsModel, signedAmountCol = 9)
    private val holdingsSummaryModel = readOnlyModel("Category / Sub-Category", "Schemes", "Invested", "Current Value", "Returns", "1D Change", "Share %")
    private val holdingsSummaryTable = styledTable(holdingsSummaryModel, signedAmountCol = 4)
    private val cmbHoldingsCatFilter = JComboBox<SelectOption>().also {
        DesktopUiHelpers.makeSearchable(it, listOf(SelectOption("All Categories", "All Categories")))
    }
    private val cmbHoldingsSubCatFilter = JComboBox<SelectOption>().also {
        DesktopUiHelpers.makeSearchable(it, listOf(SelectOption("All Sub-Categories", "All Sub-Categories")))
    }
    private val sipsModel = readOnlyModel("Fund Name", "Role", "Current SIP", "Month", "Status", "Next SIP", "Bank", "Platform")
    private val sipsTable = styledTable(sipsModel).apply {
        addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (e.clickCount == 2 && selectedRow >= 0) {
                    showEditSipDialog()
                }
            }
        })
    }
    private val holdingsGrowthChart = HoldingsGrowthChartPanel()

    // Goals & Insurance
    private val goalsModel = readOnlyModel("Goal", "Target", "Current", "Achieved %", "Contributions")
    private val goalsTable = styledTable(goalsModel).apply {
        addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (e.clickCount == 2 && selectedRow >= 0) {
                    showEditGoalDialog()
                }
            }
        })
    }
    private val lblInsAnnualPremium = JLabel("₹0")
    private val lblInsGoalFunded = JLabel("₹0")
    private val lblInsGoalTarget = JLabel("₹0")
    private val lblInsPctBadge = JLabel("0.0% Funded")
    private val lblInsRemainingNote = JLabel("Health & Life Insurance goal coverage")
    private val insProgressBar = FluidProgressBar()
    private val insuranceModel = readOnlyModel(
        "Policy #", "Sub-Category", "Category", "Premium",
        "Due Date / Status", "Last Paid", "Maturity", "Remaining", "Sum Assured", "Notes"
    )
    private val insuranceTable = styledTable(insuranceModel).apply {
        addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (e.clickCount == 2 && selectedRow >= 0) {
                    showEditPolicyDialog(autoMarkPaid = false)
                }
            }
        })
    }

    init {
        defaultCloseOperation = EXIT_ON_CLOSE
        minimumSize = Dimension(1060, 680)
        val savedBounds = DesktopSecurity.readWindowBounds()
        if (savedBounds != null) {
            lastNormalBounds = Rectangle(savedBounds.x, savedBounds.y, savedBounds.width, savedBounds.height)
            setBounds(savedBounds.x, savedBounds.y, savedBounds.width, savedBounds.height)
            if (savedBounds.maximized) {
                extendedState = extendedState or Frame.MAXIMIZED_BOTH
            }
        } else {
            setSize(1320, 820)
            setLocationRelativeTo(null)
            lastNormalBounds = bounds
        }
        addComponentListener(object : ComponentAdapter() {
            override fun componentMoved(e: ComponentEvent?) {
                if ((extendedState and Frame.MAXIMIZED_BOTH) == 0) lastNormalBounds = bounds
            }

            override fun componentResized(e: ComponentEvent?) {
                if ((extendedState and Frame.MAXIMIZED_BOTH) == 0) lastNormalBounds = bounds
            }
        })
        addWindowListener(object : WindowAdapter() {
            override fun windowClosing(e: WindowEvent?) {
                persistWindowState()
            }
        })
        contentPane.background = ThemeColors.BG_CANVAS
        layout = BorderLayout()

        loadAppIcon()?.let { img ->
            iconImages = listOf(16, 24, 32, 48, 64, 128, 256).map { sz ->
                img.getScaledInstance(sz, sz, Image.SCALE_SMOOTH)
            }
            try {
                if (Taskbar.isTaskbarSupported()) {
                    val tb = Taskbar.getTaskbar()
                    if (tb.isSupported(Taskbar.Feature.ICON_IMAGE)) {
                        tb.iconImage = img
                    }
                }
            } catch (_: Exception) {}
        }

        add(buildSidebar(), BorderLayout.WEST)

        val mainArea = JPanel(BorderLayout())
        mainArea.background = ThemeColors.BG_CANVAS
        mainArea.add(buildHeader(), BorderLayout.NORTH)

        contentPanel.background = ThemeColors.BG_CANVAS
        contentPanel.add(
            OverviewPanel.build(
                kpiNetWorth, kpiBank, kpiHoldings, kpiHoldingsGain,
                kpiDebt, kpiReceivables, kpiCycleSpent, kpiMonthlySip,
                cycleProgressBar, remindersModel
            ),
            "Overview"
        )
        contentPanel.add(
            LedgerPanel.build(
                txtSearch, cmbCycleFilter, cmbTypeFilter, cmbSourceFilter,
                ledgerTable, ledgerModel,
                onFilterChanged = ::populateLedger,
                onResetFilters = ::resetLedgerFilters,
                onSortSheet = ::sortSheetByDate,
                onExportCsv = ::exportLedgerCsv,
                onEditTx = ::editSelectedTransaction,
                onDeleteTx = ::deleteSelectedTransaction,
                onAddTx = ::showAddTransactionDialog,
                onDoubleClickTxId = { id -> db.transactions.firstOrNull { it.id == id }?.let { showTransactionDetails(it) } }
            ),
            "Ledger"
        )
        contentPanel.add(
            CycleBudgetPanel.build(cycleBarChart, dailyTrajectoryChart, budgetTable, cycleSubCatModel),
            "Cycle & Budget"
        )
        contentPanel.add(
            AccountsPanel.build(
                cardsTable, accountsModel, loansModel,
                onAddCard = ::showAddCreditCardDialog,
                onEditCard = ::showEditCreditCardDialog,
                onMarkBillGenerated = ::markSelectedCardBillGenerated,
                onMarkPaid = ::markSelectedCardPaid
            ),
            "Accounts & Cards"
        )
        contentPanel.add(
            HoldingsPanel.build(
                txtHoldingsSearch, cmbHoldingsCatFilter, cmbHoldingsSubCatFilter,
                holdingsGrowthChart, holdingsSummaryTable, holdingsTable, holdingsModel, sipsTable,
                onHoldingsChanged = ::populateHoldingsTable,
                onViewMfTx = ::showMfTransactionsDialog,
                onAddMfTx = ::showAddMfTransactionDialog,
                onToggleSipStatus = ::toggleSelectedSipStatus,
                onEditSip = ::showEditSipDialog,
                onDeleteSip = ::deleteSelectedSip,
                onAddSip = ::showAddSipDialog,
                onHoldingRowClick = ::showHoldingTransactionsDialog
            ),
            "Holdings & SIPs"
        )
        contentPanel.add(
            GoalsInsurancePanel.build(
                goalsTable, insuranceTable,
                lblInsAnnualPremium, lblInsGoalFunded, lblInsGoalTarget,
                lblInsPctBadge, lblInsRemainingNote, insProgressBar,
                onEditGoal = ::showEditGoalDialog,
                onDeleteGoal = ::deleteSelectedGoal,
                onAddGoal = ::showAddGoalDialog,
                onMarkPolicyPaid = { showEditPolicyDialog(autoMarkPaid = true) },
                onEditPolicy = { showEditPolicyDialog(autoMarkPaid = false) },
                onAddPolicy = ::showAddPolicyDialog
            ),
            "Goals & Insurance"
        )
        mainArea.add(contentPanel, BorderLayout.CENTER)
        mainArea.add(buildFooter(), BorderLayout.SOUTH)

        add(mainArea, BorderLayout.CENTER)

        val initialTab = DesktopSecurity.readLastTab().takeIf { navButtons.containsKey(it) } ?: "Overview"
        switchPage(initialTab)
        registerKeyboardShortcuts()
        installContextMenus()
        uiScope.launch {
            val cached = withContext(Dispatchers.IO) { repo.loadCache() }
            if (!hasFreshSync) {
                db = cached
                refreshUi()
                lblStatus.text = "Cached data loaded (${db.transactions.size} txs)"
            }
            triggerSync()
        }
    }

    private fun persistWindowState() {
        val maximized = (extendedState and Frame.MAXIMIZED_BOTH) != 0
        val b = lastNormalBounds ?: bounds
        DesktopSecurity.saveWindowBounds(b.x, b.y, b.width, b.height, maximized)
    }

    override fun dispose() {
        persistWindowState()
        uiScope.cancel()
        super.dispose()
    }

    private fun registerKeyboardShortcuts() {
        val root = rootPane
        val imap = root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
        val amap = root.actionMap

        fun bind(stroke: KeyStroke, name: String, action: () -> Unit) {
            imap.put(stroke, name)
            amap.put(name, object : AbstractAction() {
                override fun actionPerformed(e: ActionEvent?) = action()
            })
        }

        val ctrl = Toolkit.getDefaultToolkit().menuShortcutKeyMaskEx
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_K, ctrl), "commandPalette") { showCommandPalette() }
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_N, ctrl), "addTransaction") { showAddTransactionDialog() }
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F, ctrl), "focusLedgerSearch") {
            switchPage("Ledger")
            txtSearch.requestFocusInWindow()
            txtSearch.selectAll()
        }
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_E, ctrl), "exportCsv") { exportLedgerCsv() }
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_T, ctrl), "toggleTheme") { btnThemeToggle.doClick() }
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_H, ctrl), "togglePrivacy") { btnPrivacy.doClick() }
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0), "showShortcuts") { showShortcutsDialog() }
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "syncNowF5") { triggerSync(force = true) }
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_R, ctrl), "syncNowCtrlR") { triggerSync(force = true) }
    }

    private fun installContextMenus() {
        fun copyItem(table: JTable, row: Int, col: Int): JMenuItem = JMenuItem("Copy Cell Value").apply {
            addActionListener {
                val copied = DesktopUiHelpers.copyTableCellToClipboard(table, row, col)
                if (copied != null) lblStatus.text = "Copied: $copied"
            }
        }

        DesktopUiHelpers.attachPopupMenu(ledgerTable) { row, col ->
            val id = (ledgerModel.getValueAt(ledgerTable.convertRowIndexToModel(row), 0) as? Number)?.toLong() ?: return@attachPopupMenu null
            val tx = db.transactions.firstOrNull { it.id == id } ?: return@attachPopupMenu null
            JPopupMenu().apply {
                add(JMenuItem("Inspect Transaction").apply { addActionListener { showTransactionDetails(tx) } })
                add(JMenuItem("Edit Transaction").apply { addActionListener { showEditTransactionDialog(tx) } })
                add(JMenuItem("Delete Transaction").apply { addActionListener { deleteSelectedTransaction() } })
                addSeparator()
                add(copyItem(ledgerTable, row, col))
                add(JMenuItem("Export Filtered CSV (Ctrl+E)").apply { addActionListener { exportLedgerCsv() } })
            }
        }

        DesktopUiHelpers.attachPopupMenu(cardsTable) { row, col ->
            JPopupMenu().apply {
                add(JMenuItem("Edit Credit Card").apply { addActionListener { showEditCreditCardDialog() } })
                add(JMenuItem("Mark Bill Generated").apply { addActionListener { markSelectedCardBillGenerated() } })
                add(JMenuItem("Mark Bill Paid").apply { addActionListener { markSelectedCardPaid() } })
                addSeparator()
                add(copyItem(cardsTable, row, col))
            }
        }

        DesktopUiHelpers.attachPopupMenu(holdingsTable) { row, col ->
            val mRow = holdingsTable.convertRowIndexToModel(row)
            val scheme = holdingsModel.getValueAt(mRow, 0).toString()
            val subCat = holdingsModel.getValueAt(mRow, 3).toString().ifBlank {
                holdingsModel.getValueAt(mRow, 2).toString()
            }
            JPopupMenu().apply {
                add(JMenuItem("Inspect Holding Transactions").apply { addActionListener { showHoldingTransactionsDialog(scheme, subCat) } })
                add(JMenuItem("+ Add MF Transaction").apply { addActionListener { showAddMfTransactionDialog() } })
                addSeparator()
                add(copyItem(holdingsTable, row, col))
            }
        }

        DesktopUiHelpers.attachPopupMenu(sipsTable) { row, col ->
            JPopupMenu().apply {
                add(JMenuItem("Edit SIP").apply { addActionListener { showEditSipDialog() } })
                add(JMenuItem("Toggle Current Month Status").apply { addActionListener { toggleSelectedSipStatus("current") } })
                add(JMenuItem("Toggle Next Month Status").apply { addActionListener { toggleSelectedSipStatus("next") } })
                add(JMenuItem("Delete SIP").apply { addActionListener { deleteSelectedSip() } })
                addSeparator()
                add(copyItem(sipsTable, row, col))
            }
        }

        DesktopUiHelpers.attachPopupMenu(goalsTable) { row, col ->
            JPopupMenu().apply {
                add(JMenuItem("Edit Goal").apply { addActionListener { showEditGoalDialog() } })
                add(JMenuItem("Delete Goal").apply { addActionListener { deleteSelectedGoal() } })
                addSeparator()
                add(copyItem(goalsTable, row, col))
            }
        }

        DesktopUiHelpers.attachPopupMenu(insuranceTable) { row, col ->
            JPopupMenu().apply {
                add(JMenuItem("Edit Policy").apply { addActionListener { showEditPolicyDialog(autoMarkPaid = false) } })
                add(JMenuItem("Mark Premium Paid (+1 Yr)").apply { addActionListener { showEditPolicyDialog(autoMarkPaid = true) } })
                addSeparator()
                add(copyItem(insuranceTable, row, col))
            }
        }
    }

    private fun showCommandPalette() {
        val commands = mutableListOf(
            PaletteCommand("Go to Overview", "Switch to net worth & reminders summary tab", "TAB") { switchPage("Overview") },
            PaletteCommand("Go to Ledger", "Switch to searchable transaction ledger", "TAB") { switchPage("Ledger") },
            PaletteCommand("Go to Cycle & Budget", "Switch to 6th-to-5th cycle charts & tracker", "TAB") { switchPage("Cycle & Budget") },
            PaletteCommand("Go to Accounts & Cards", "Switch to bank balances, loans & credit cards", "TAB") { switchPage("Accounts & Cards") },
            PaletteCommand("Go to Holdings & SIPs", "Switch to Mutual Fund holdings & SIP tracker", "TAB") { switchPage("Holdings & SIPs") },
            PaletteCommand("Go to Goals & Insurance", "Switch to financial goals & insurance policies", "TAB") { switchPage("Goals & Insurance") },
            PaletteCommand("Add New Transaction", "Log a new bank, loan, or credit card transaction", "Ctrl + N") { showAddTransactionDialog() },
            PaletteCommand("Add Mutual Fund Transaction", "Record a Mutual Fund buy or redeem entry", "MF") { showAddMfTransactionDialog() },
            PaletteCommand("Add Credit Card", "Add a new credit card statement tracker", "CARD") { showAddCreditCardDialog() },
            PaletteCommand("Add SIP Entry", "Create a new Mutual Fund SIP tracker item", "SIP") { showAddSipDialog() },
            PaletteCommand("Add Financial Goal", "Create a goal linked to accounts or holdings", "GOAL") { showAddGoalDialog() },
            PaletteCommand("Add Insurance Policy", "Add an LIC / health policy reminder", "POLICY") { showAddPolicyDialog() },
            PaletteCommand("Search Ledger", "Jump to Ledger and focus search bar", "Ctrl + F") {
                switchPage("Ledger")
                txtSearch.requestFocusInWindow()
                txtSearch.selectAll()
            },
            PaletteCommand("Export Filtered Ledger CSV", "Save current ledger view as CSV file", "Ctrl + E") { exportLedgerCsv() },
            PaletteCommand("Sync Push & Pull Now", "Synchronize encrypted cache with Google Sheets", "F5") { triggerSync(force = true) },
            PaletteCommand("Inspect Offline Queue", "View or discard pending offline mutations", "QUEUE") { showQueueInspectorDialog() },
            PaletteCommand("Toggle Privacy Mode", "Hide or reveal monetary amounts across UI & charts", "Ctrl + H") { btnPrivacy.doClick() },
            PaletteCommand("Toggle Dark / Light Theme", "Switch between Dark Slate and Light Pastel theme", "Ctrl + T") { btnThemeToggle.doClick() },
            PaletteCommand("Keyboard & Mouse Shortcuts", "Open full shortcut reference table", "F1") { showShortcutsDialog() }
        )

        db.creditCards.forEach { card ->
            if (card.cardName.isNotBlank()) {
                commands.add(PaletteCommand("Card: ${card.cardName}", "Open Accounts & Cards • Due ${card.dueDate}", "CARD") {
                    switchPage("Accounts & Cards")
                    for (r in 0 until cardsModel.rowCount) {
                        if (cardsModel.getValueAt(r, 0).toString().equals(card.cardName, ignoreCase = true)) {
                            val vRow = cardsTable.convertRowIndexToView(r)
                            if (vRow >= 0) cardsTable.setRowSelectionInterval(vRow, vRow)
                            break
                        }
                    }
                })
            }
        }

        db.holdings.forEach { h ->
            if (h.schemeName.isNotBlank()) {
                commands.add(PaletteCommand("Fund: ${h.schemeName}", "${h.category} • ${h.subCategory.ifBlank { h.savingsType }}", "HOLDING") {
                    switchPage("Holdings & SIPs")
                    txtHoldingsSearch.text = h.schemeName
                    populateHoldingsTable()
                })
            }
        }

        db.goals.forEach { g ->
            if (g.name.isNotBlank()) {
                commands.add(PaletteCommand("Goal: ${g.name}", "Open Goals & Insurance", "GOAL") {
                    switchPage("Goals & Insurance")
                    for (r in 0 until goalsModel.rowCount) {
                        if (goalsModel.getValueAt(r, 0).toString().equals(g.name, ignoreCase = true)) {
                            val vRow = goalsTable.convertRowIndexToView(r)
                            if (vRow >= 0) goalsTable.setRowSelectionInterval(vRow, vRow)
                            break
                        }
                    }
                })
            }
        }

        DesktopCommandPalette.show(this, commands)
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
        val ver = JLabel("v4.1").apply {
            font = Font("Segoe UI", Font.PLAIN, 11)
            foreground = ThemeColors.TEXT_SECONDARY
        }
        brandPanel.add(brandTitle)
        brandPanel.add(ver)
        sidebar.add(brandPanel)
        sidebar.add(Box.createVerticalStrut(10))

        val pages = listOf(
            Triple("Overview", IconKind.NAV_OVERVIEW, ThemeColors.VIOLET),
            Triple("Ledger", IconKind.NAV_LEDGER, ThemeColors.CYAN),
            Triple("Cycle & Budget", IconKind.NAV_CYCLE, ThemeColors.AMBER),
            Triple("Accounts & Cards", IconKind.NAV_ACCOUNTS, ThemeColors.MINT),
            Triple("Holdings & SIPs", IconKind.NAV_HOLDINGS, ThemeColors.SKY),
            Triple("Goals & Insurance", IconKind.NAV_GOALS, ThemeColors.PINK)
        )
        for ((page, iconKind, accent) in pages) {
            val btn = JButton(page).apply {
                horizontalAlignment = SwingConstants.LEFT
                iconTextGap = 10
                font = Font("Segoe UI", Font.BOLD, 13)
                isFocusPainted = false
                isBorderPainted = false
                maximumSize = Dimension(205, 42)
                preferredSize = Dimension(205, 42)
                alignmentX = Component.CENTER_ALIGNMENT
                cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                putClientProperty("tabAccent", accent)
                icon = VectorIcon(iconKind, 15) {
                    if (foreground == ThemeColors.TEXT_SECONDARY) accent else foreground
                }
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
        DesktopSecurity.saveLastTab(page)
        cardLayout.show(contentPanel, page)
        navButtons.forEach { (name, btn) ->
            val active = name == page
            val accent = (btn.getClientProperty("tabAccent") as? Color) ?: ThemeColors.TEAL
            btn.background = if (active) {
                Color(accent.red, accent.green, accent.blue, if (ThemeColors.isDark) 48 else 34)
            } else ThemeColors.BG_SIDEBAR
            btn.foreground = if (active) accent else ThemeColors.TEXT_SECONDARY
        }
    }

    private fun buildHeader(): JPanel {
        val panel = object : JPanel(BorderLayout(12, 0)) {
            override fun paintComponent(g: Graphics) {
                val g2 = g as Graphics2D
                val c1 = if (ThemeColors.isDark) Color(0x0E, 0x15, 0x2B) else Color(0xEE, 0xF2, 0xFF)
                val c2 = if (ThemeColors.isDark) Color(0x1A, 0x17, 0x3B) else Color(0xE0, 0xF2, 0xFE)
                g2.paint = GradientPaint(0f, 0f, c1, width.toFloat(), 0f, c2)
                g2.fillRect(0, 0, width, height)
            }
        }
        panel.border = BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeColors.BORDER),
            EmptyBorder(14, 20, 12, 20)
        )
        val left = JPanel(FlowLayout(FlowLayout.LEFT, 12, 0)).apply { isOpaque = false }
        lblNetWorth.font = Font("Segoe UI", Font.BOLD, 18)
        lblNetWorth.foreground = ThemeColors.MINT
        lblActiveCycle.font = Font("Segoe UI", Font.BOLD, 12)
        lblActiveCycle.foreground = ThemeColors.AMBER
        left.add(lblNetWorth)
        left.add(lblActiveCycle)

        val rightActions = JPanel(FlowLayout(FlowLayout.RIGHT, 8, 0)).apply { isOpaque = false }
        btnPrivacy.addActionListener {
            privacyMasked = !privacyMasked
            DesktopSecurity.setPrivacyMode(privacyMasked)
            btnPrivacy.text = if (privacyMasked) "Show Balances" else "Hide Balances"
            btnPrivacy.icon = VectorIcon(
                if (privacyMasked) IconKind.EYE_OFF else IconKind.EYE,
                14
            ) { ThemeColors.TEXT_PRIMARY }
            refreshUi()
            cycleBarChart.repaint()
            dailyTrajectoryChart.repaint()
            holdingsGrowthChart.repaint()
            lblStatus.text = if (privacyMasked) {
                "Privacy Mode ON — monetary balances masked"
            } else {
                "Privacy Mode OFF — balances visible"
            }
        }
        btnShortcuts.addActionListener { showShortcutsDialog() }
        btnThemeToggle.addActionListener {
            persistWindowState()
            ThemeColors.applyTheme(!ThemeColors.isDark)
            dispose()
            FinanceDesktopFrame().isVisible = true
        }
        btnQueue.addActionListener { showQueueInspectorDialog() }
        btnSync.addActionListener { triggerSync(force = true) }
        rightActions.add(btnPrivacy)
        rightActions.add(btnShortcuts)
        rightActions.add(btnThemeToggle)
        rightActions.add(btnQueue)
        rightActions.add(btnSync)
        panel.add(left, BorderLayout.WEST)
        panel.add(rightActions, BorderLayout.EAST)
        return panel
    }

    private fun showShortcutsDialog() {
        val shortcuts = arrayOf(
            arrayOf("Ctrl + K", "Open Quick Command Palette (jump tabs, cards, holdings, actions)"),
            arrayOf("Ctrl + N", "Add new Transaction"),
            arrayOf("Ctrl + F", "Jump to Ledger & focus Search"),
            arrayOf("Ctrl + E", "Export filtered Ledger CSV"),
            arrayOf("Ctrl + H", "Toggle Privacy Mode (Hide/Show Balances)"),
            arrayOf("Ctrl + T", "Toggle Dark / Light Pastel Theme"),
            arrayOf("F5 / Ctrl + R", "Sync Push & Pull with Google Sheets"),
            arrayOf("F1", "Open this Keyboard Shortcuts reference"),
            arrayOf("Double-Click Row", "Inspect/Edit Transaction, Card, SIP, Goal, Holding, or Policy"),
            arrayOf("Right-Click Row", "Open Context Menu (Edit, Mark Paid, Copy Cell, Delete)")
        )
        val table = JTable(shortcuts, arrayOf("Shortcut", "Action")).apply {
            isEnabled = false
            rowHeight = 30
            font = Font("Segoe UI", Font.PLAIN, 13)
            tableHeader.font = Font("Segoe UI", Font.BOLD, 12)
        }
        table.columnModel.getColumn(0).preferredWidth = 150
        table.columnModel.getColumn(1).preferredWidth = 370
        val dlg = JDialog(this, "Keyboard & Mouse Shortcuts", true)
        dlg.setSize(580, 360)
        dlg.setLocationRelativeTo(this)
        dlg.contentPane = JPanel(BorderLayout(0, 10)).apply {
            background = ThemeColors.BG_CANVAS
            border = EmptyBorder(14, 16, 14, 16)
            add(JLabel("FinMngr Desktop Shortcuts").apply {
                font = Font("Segoe UI", Font.BOLD, 15)
                foreground = ThemeColors.TEXT_PRIMARY
            }, BorderLayout.NORTH)
            add(JScrollPane(table), BorderLayout.CENTER)
            val closeBtn = FluidPillButton("Close", PillTone.PRIMARY_VIOLET).apply {
                addActionListener { dlg.dispose() }
            }
            add(JPanel(FlowLayout(FlowLayout.RIGHT)).apply {
                isOpaque = false
                add(closeBtn)
            }, BorderLayout.SOUTH)
        }
        dlg.isVisible = true
    }

    private fun buildFooter(): JPanel {
        val panel = JPanel(BorderLayout())
        panel.background = ThemeColors.BG_CANVAS
        panel.border = BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, ThemeColors.BORDER),
            EmptyBorder(6, 20, 8, 20)
        )
        lblStatus.foreground = ThemeColors.TEXT_SECONDARY
        val cacheLbl = JLabel("Encrypted Cache: ~/.financemanager/cache.enc  •  Ctrl+K Palette | Ctrl+N Add | Ctrl+F Search | Ctrl+H Privacy | F1 Shortcuts | F5 Sync").apply {
            foreground = ThemeColors.TEXT_SECONDARY
        }
        panel.add(lblStatus, BorderLayout.WEST)
        panel.add(cacheLbl, BorderLayout.EAST)
        return panel
    }

    private fun updateSyncBadge() {
        val qCount = repo.pendingMutationCount()
        btnSync.text = if (qCount > 0) "Sync ($qCount)" else "Sync Now"
        btnQueue.text = "Queue ($qCount)"
        btnQueue.isVisible = qCount > 0
    }

    private fun showQueueInspectorDialog() {
        val qModel = readOnlyModel("Type", "Summary", "Details")
        var items = repo.getQueuedItems()
        fun reload() {
            qModel.rowCount = 0
            items = repo.getQueuedItems()
            items.forEach { qModel.addRow(arrayOf(it.category.uppercase(), it.summary, it.detail)) }
            updateSyncBadge()
        }
        reload()

        val table = styledTable(qModel)
        val dlg = JDialog(this, "Queued Local Changes (${items.size})", true)
        dlg.setSize(760, 420)
        dlg.setLocationRelativeTo(this)

        val btnDiscard = FluidPillButton("Discard Selected", PillTone.ROSE_PINK, VectorIcon(IconKind.TRASH, 13) { Color.WHITE }).apply {
            addActionListener {
                val r = table.selectedRow
                if (r < 0) return@addActionListener
                val item = items.getOrNull(table.convertRowIndexToModel(r)) ?: return@addActionListener
                repo.discardQueuedItem(item.category, item.index)
                reload()
                dlg.title = "Queued Local Changes (${items.size})"
                lblStatus.text = "Discarded queued item — click Sync Now to reload sheet snapshot"
            }
        }
        val btnClear = FluidPillButton("Clear All", PillTone.AMBER_ORANGE).apply {
            addActionListener {
                repo.clearAllQueued()
                reload()
                dlg.title = "Queued Local Changes (0)"
                lblStatus.text = "Queue cleared — click Sync Now to refresh sheet state"
            }
        }
        val btnSyncNow = FluidPillButton("Sync Now", PillTone.EMERALD_TEAL, VectorIcon(IconKind.REFRESH, 13) { Color.WHITE }).apply {
            addActionListener {
                dlg.dispose()
                triggerSync(force = true)
            }
        }

        val topBar = JPanel(FlowLayout(FlowLayout.RIGHT, 8, 6)).apply {
            background = ThemeColors.BG_CANVAS
            add(btnDiscard)
            add(btnClear)
            add(btnSyncNow)
        }
        val wrap = JPanel(BorderLayout()).apply {
            background = ThemeColors.BG_CANVAS
            border = EmptyBorder(10, 14, 14, 14)
            add(topBar, BorderLayout.NORTH)
            add(JScrollPane(table), BorderLayout.CENTER)
        }
        dlg.contentPane = wrap
        dlg.isVisible = true
    }

    private fun stageMutation(label: String, mutator: (DesktopDatabase) -> DesktopDatabase) {
        try {
            hasFreshSync = true
            db = mutator(db)
            refreshUi()
            val qCount = repo.pendingMutationCount()
            updateSyncBadge()
            lblStatus.text = "$label (Saved locally • $qCount pending — Click Sync / F5 to push to Sheet)"
        } catch (e: Exception) {
            JOptionPane.showMessageDialog(this, e.message ?: "Local save failed", "Error", JOptionPane.ERROR_MESSAGE)
        }
    }

    private fun runAsync(statusMsg: String, block: () -> DesktopDatabase) {
        btnSync.isEnabled = false
        lblStatus.text = statusMsg
        uiScope.launch {
            try {
                val fresh = withContext(Dispatchers.IO) { block() }
                hasFreshSync = true
                db = fresh
                refreshUi()
                val qCount = repo.pendingMutationCount()
                updateSyncBadge()
                lblStatus.text = if (qCount > 0) {
                    "Synced (${db.transactions.size} tx, ${db.sips.size} SIPs) • $qCount pending"
                } else {
                    "Synced (${db.transactions.size} transactions, ${db.sips.size} SIPs)"
                }
            } catch (e: Exception) {
                updateSyncBadge()
                lblStatus.text = "Sync paused: ${e.message}"
                JOptionPane.showMessageDialog(
                    this@FinanceDesktopFrame,
                    e.message ?: "Operation failed",
                    "Sync Error",
                    JOptionPane.ERROR_MESSAGE
                )
            } finally {
                btnSync.isEnabled = true
            }
        }
    }

    private fun triggerSync(force: Boolean = false) =
        runAsync("Syncing Push & Pull with Google Sheets...") { repo.syncAll(force = force) }

    private fun currentIstCycle(): Pair<Int, Int> =
        FinanceCoreMath.currentIstCycleYear() to FinanceCoreMath.currentIstCycleMonth()

    private fun refreshUi() {
        updateSyncBadge()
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
        val rawPct = if (activeBudget > 0) kotlin.math.round((cycleSpent / activeBudget) * 100.0).toInt() else 0
        cycleProgressBar.value = rawPct.coerceIn(0, 100)
        cycleProgressBar.foreground = when {
            rawPct > 100 -> ThemeColors.ROSE
            rawPct >= 85 -> ThemeColors.AMBER
            else -> ThemeColors.MINT
        }
        cycleProgressBar.string = if (activeBudget > 0) "${fmt(cycleSpent)} / ${fmt(activeBudget)} ($rawPct%)" else fmt(cycleSpent)

        remindersModel.rowCount = 0
        db.creditCards.filter { it.billedAmount > 0 && !it.status.equals("Paid", true) }.forEach {
            remindersModel.addRow(arrayOf(it.cardName, "Credit Card Bill", it.formattedDueDate(), fmt(it.billedAmount)))
        }
        db.insurance
            .filter { it.isLicOrTataAia() && !it.isFullyPaidOrMatured() }
            .forEach {
                val days = it.daysRemaining()
                if (days != null && days in 0..14) {
                    val dueInfo = when (days) {
                        0L -> "${it.formattedDueDate()} (DUE TODAY)"
                        1L -> "${it.formattedDueDate()} (1 day left)"
                        else -> "${it.formattedDueDate()} ($days days left)"
                    }
                    remindersModel.addRow(arrayOf(
                        "${it.subCategory.ifBlank { "Policy" }} (${it.policyNumber})",
                        "Policy Premium",
                        dueInfo,
                        fmt(it.premiumAmount)
                    ))
                }
            }

        val currentSource = DesktopUiHelpers.optionKey(cmbSourceFilter).ifBlank { "All Sources" }
        val sources = mutableListOf(SelectOption("All Sources", "All Sources"))
        sources.addAll(DesktopUiHelpers.buildAccountOptions(db))
        sources.addAll(DesktopUiHelpers.buildLoanOptions(db))
        DesktopUiHelpers.updateSearchableOptions(cmbSourceFilter, sources.distinctBy { it.key }, currentSource)

        populateLedger()

        val budgetRows = db.budget
            .sortedWith(compareByDescending<DesktopBudget> { it.year }.thenByDescending { it.monthNumber })
            .map { arrayOf<Any?>(it.year, it.month, fmt(it.budget), fmt(it.spend), fmt(it.remainder), fmt(it.canSpendPerDay), fmt(it.investment)) }
        DesktopUiHelpers.replaceTableRows(budgetTable, budgetModel, budgetRows)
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

        val cardRows = db.creditCards.map {
            arrayOf<Any?>(it.cardName, fmt(it.billedAmount), fmt(it.unbilledAmount), it.formattedDueDate(), it.status)
        }
        DesktopUiHelpers.replaceTableRows(cardsTable, cardsModel, cardRows)

        val curCat = DesktopUiHelpers.optionKey(cmbHoldingsCatFilter).ifBlank { "All Categories" }
        val cats = listOf("All Categories") + db.holdings.map { it.category.trim() }.filter { it.isNotBlank() }.distinct()
        DesktopUiHelpers.updateSearchableOptions(cmbHoldingsCatFilter, DesktopUiHelpers.stringOptions(cats), curCat)

        val curSubCat = DesktopUiHelpers.optionKey(cmbHoldingsSubCatFilter).ifBlank { "All Sub-Categories" }
        val subCats = listOf("All Sub-Categories") + db.holdings.map { it.subCategory.ifBlank { it.savingsType }.trim() }.filter { it.isNotBlank() }.distinct()
        DesktopUiHelpers.updateSearchableOptions(cmbHoldingsSubCatFilter, DesktopUiHelpers.stringOptions(subCats), curSubCat)

        populateHoldingsTable()

        val totalPortVal = db.totalHoldingsValue().coerceAtLeast(1.0)
        val holdingsSummaryRows = db.holdings.groupBy {
            val c = it.category.ifBlank { "Uncategorized" }
            val sc = it.subCategory.ifBlank { it.savingsType }.ifBlank { "General" }
            "$c → $sc"
        }.entries.sortedByDescending { e -> e.value.sumOf { it.currentValue } }.map { (group, list) ->
            val inv = list.sumOf { it.investedValue }
            val cur = list.sumOf { it.currentValue }
            val ret = list.sumOf { it.returns }
            val oneD = list.sumOf { it.oneDayChange }
            val retPrefix = if (ret >= 0) "+" else ""
            val share = (cur / totalPortVal) * 100.0
            arrayOf<Any?>(
                group, list.size, fmt(inv), fmt(cur), "$retPrefix${fmt(ret)}", fmt(oneD), String.format(Locale.US, "%.1f%%", share)
            )
        }
        DesktopUiHelpers.replaceTableRows(holdingsSummaryTable, holdingsSummaryModel, holdingsSummaryRows)

        val sipRows = db.sips.map {
            arrayOf<Any?>(
                it.fundName, it.role, fmt(it.currentSip), it.currentMonth,
                it.currentStatus, fmt(it.nextSip), it.bankAccount, it.platform
            )
        }
        DesktopUiHelpers.replaceTableRows(sipsTable, sipsModel, sipRows)

        val goalRows = db.goals.map {
            val cur = db.calculateGoalBalance(it)
            val goalPct = if (it.targetAmount > 0) (cur / it.targetAmount) * 100.0 else it.achievedPercent
            arrayOf<Any?>(
                it.name, fmt(it.targetAmount), fmt(cur),
                String.format(Locale.US, "%.1f%%", goalPct),
                it.contributionSummary()
            )
        }
        DesktopUiHelpers.replaceTableRows(goalsTable, goalsModel, goalRows)

        // Insurance Financing Summary (matches Android AccountsFragment)
        val totalPremiums = db.totalAnnualInsurancePremiums()
        val healthGoal = db.healthAndLifeInsuranceGoal()
        val goalFunded = healthGoal?.let { db.calculateGoalBalance(it) } ?: 0.0
        val goalTarget = healthGoal?.targetAmount ?: 0.0
        val pctFunded = if (totalPremiums > 0) (goalFunded / totalPremiums) * 100.0 else 0.0
        lblInsAnnualPremium.text = fmt(totalPremiums)
        lblInsGoalFunded.text = fmt(goalFunded)
        lblInsGoalTarget.text = fmt(goalTarget)
        insProgressBar.value = pctFunded.toInt().coerceIn(0, 100)
        insProgressBar.string = String.format(Locale.US, "%.1f%% Funded", pctFunded)
        lblInsPctBadge.text = String.format(Locale.US, "%.1f%% Funded", pctFunded)
        if (pctFunded >= 100.0) {
            lblInsPctBadge.foreground = ThemeColors.MINT
            lblInsRemainingNote.text = "Annual insurance premiums are 100% funded by your Health & Life Goal!"
            lblInsRemainingNote.foreground = ThemeColors.MINT
        } else {
            lblInsPctBadge.foreground = ThemeColors.AMBER
            val remaining = maxOf(0.0, totalPremiums - goalFunded)
            lblInsRemainingNote.text = "${fmt(remaining)} remaining in goal to fully fund annual premiums"
            lblInsRemainingNote.foreground = ThemeColors.TEXT_SECONDARY
        }

        val insuranceRows = db.insurance.map {
            val isMatured = it.isFullyPaidOrMatured()
            val catDisplay = if (it.category.isNotBlank() && !it.category.equals("Insurance", true) && !it.category.equals(it.subCategory, true)) it.category else "—"
            val dueOrStatus = if (isMatured) "Stopped / Fully Paid" else it.formattedDueDate().ifBlank { "No Due Date" }
            arrayOf<Any?>(
                it.policyNumber,
                it.subCategory.ifBlank { "Insurance" },
                catDisplay,
                fmt(it.premiumAmount),
                dueOrStatus,
                it.formattedLastPaid().ifBlank { "N/A" },
                it.formattedLastDate().ifBlank { "—" },
                it.installmentsRemaining.ifBlank { "—" },
                if (it.sumAssured > 0) fmt(it.sumAssured) else "—",
                it.notes.ifBlank { "—" }
            )
        }
        DesktopUiHelpers.replaceTableRows(insuranceTable, insuranceModel, insuranceRows)
    }

    private fun populateLedger() {
        val q = txtSearch.text.trim().lowercase(Locale.ROOT)
        val typeFilter = DesktopUiHelpers.optionKey(cmbTypeFilter).ifBlank { "All Types" }
        val cycleFilter = DesktopUiHelpers.optionKey(cmbCycleFilter).ifBlank { "All Cycles" }
        val sourceFilter = DesktopUiHelpers.optionKey(cmbSourceFilter).ifBlank { "All Sources" }
        val (cycYear, cycMonth) = currentIstCycle()

        val rows = db.transactions
            .sortedWith(DesktopTransaction.DESC_COMPARATOR)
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
            .map { tx ->
                val amt = tx.effectiveAmount()
                val formattedAmt = (if (amt > 0) "+" else "") + fmt(amt)
                arrayOf<Any?>(
                    tx.id, tx.formattedDate(), tx.type, tx.category, tx.subCategory,
                    tx.displaySource(), formattedAmt, tx.description
                )
            }
        DesktopUiHelpers.replaceTableRows(ledgerTable, ledgerModel, rows)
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
        val choices = arrayOf("Edit", "Delete", "Close")
        val picked = JOptionPane.showOptionDialog(
            this, msg, "Transaction Details",
            JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE,
            null, choices, choices[2]
        )
        when (picked) {
            0 -> showEditTransactionDialog(tx)
            1 -> if (JOptionPane.showConfirmDialog(this, "Delete transaction #${tx.id}?", "Confirm Delete", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                stageMutation("Deleted transaction") { cur -> repo.stageDeleteTransaction(cur, tx) }
            }
        }
    }

    private fun sortSheetByDate() {
        val c = JOptionPane.showConfirmDialog(this, "Sort all transactions chronologically in Google Sheets and resync?", "Sort Sheet", JOptionPane.YES_NO_OPTION)
        if (c == JOptionPane.YES_OPTION) runAsync("Sorting Google Sheet by date...") { repo.sortByDateASC() }
    }

    private fun showAddTransactionDialog() {
        DesktopForms.showAddTransaction(this, db) { txMap ->
            stageMutation("Added transaction") { cur -> repo.stageAddTransaction(cur, txMap) }
        }
    }

    private fun showEditTransactionDialog(tx: DesktopTransaction) {
        DesktopForms.showEditTransaction(this, db, tx) { txMap ->
            stageMutation("Updated transaction") { cur -> repo.stageEditTransaction(cur, tx, txMap) }
        }
    }

    private fun editSelectedTransaction() {
        val viewRow = ledgerTable.selectedRow
        if (viewRow < 0) { JOptionPane.showMessageDialog(this, "Select a transaction row first."); return }
        val id = (ledgerModel.getValueAt(ledgerTable.convertRowIndexToModel(viewRow), 0) as? Number)?.toLong() ?: return
        val tx = db.transactions.firstOrNull { it.id == id } ?: return
        showEditTransactionDialog(tx)
    }

    private fun deleteSelectedTransaction() {
        val viewRow = ledgerTable.selectedRow
        if (viewRow < 0) return
        val id = (ledgerModel.getValueAt(ledgerTable.convertRowIndexToModel(viewRow), 0) as? Number)?.toLong() ?: return
        val tx = db.transactions.firstOrNull { it.id == id } ?: return
        if (JOptionPane.showConfirmDialog(this, "Delete transaction #$id?", "Confirm Delete", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            stageMutation("Deleted transaction") { cur -> repo.stageDeleteTransaction(cur, tx) }
        }
    }

    private fun showAddCreditCardDialog() {
        DesktopForms.showAddCreditCard(this) { card ->
            stageMutation("Added card") { cur ->
                repo.stageRawAction(cur, mapOf("action" to "addCreditCard", "card" to card)) { d ->
                    val cc = DesktopCreditCard(
                        cardName = card["cardName"]?.toString() ?: "",
                        billedAmount = (card["billedAmount"] as? Number)?.toDouble() ?: 0.0,
                        dueDate = card["dueDate"]?.toString() ?: ""
                    )
                    d.copy(creditCards = d.creditCards + cc)
                }
            }
        }
    }

    private fun markSelectedCardBillGenerated() {
        val row = cardsTable.selectedRow
        if (row < 0) { JOptionPane.showMessageDialog(this, "Select a credit card row first."); return }
        val cardName = cardsModel.getValueAt(cardsTable.convertRowIndexToModel(row), 0).toString()
        val card = db.creditCards.firstOrNull { it.cardName == cardName } ?: return
        stageMutation("Generated bill for $cardName") { cur ->
            repo.stageRawAction(cur, mapOf("action" to "markCreditCardBillGenerated", "card" to mapOf("cardName" to cardName, "unbilledAmount" to card.unbilledAmount))) { d ->
                d.copy(creditCards = d.creditCards.map { c ->
                    if (c.cardName == cardName) c.copy(billedAmount = c.billedAmount + c.unbilledAmount, unbilledAmount = 0.0, status = "Unpaid") else c
                })
            }
        }
    }

    private fun markSelectedCardPaid() {
        val row = cardsTable.selectedRow
        if (row < 0) { JOptionPane.showMessageDialog(this, "Select a credit card row first."); return }
        val cardName = cardsModel.getValueAt(cardsTable.convertRowIndexToModel(row), 0).toString()
        if (JOptionPane.showConfirmDialog(this, "Mark $cardName as Paid and advance due date by 1 month?", "Mark Paid", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            stageMutation("Marked $cardName Paid") { cur ->
                repo.stageRawAction(cur, mapOf("action" to "markCreditCardPaid", "card" to mapOf("cardName" to cardName))) { d ->
                    d.copy(creditCards = d.creditCards.map { c ->
                        if (c.cardName == cardName) c.copy(billedAmount = 0.0, status = "Paid") else c
                    })
                }
            }
        }
    }

    private fun resetLedgerFilters() {
        txtSearch.text = ""
        DesktopUiHelpers.selectOptionByKey(cmbCycleFilter, "All Cycles")
        DesktopUiHelpers.selectOptionByKey(cmbTypeFilter, "All Types")
        DesktopUiHelpers.selectOptionByKey(cmbSourceFilter, "All Sources")
        populateLedger()
    }

    private fun populateHoldingsTable() {
        val q = txtHoldingsSearch.text.trim().lowercase(Locale.ROOT)
        val catFilter = DesktopUiHelpers.optionKey(cmbHoldingsCatFilter).ifBlank { "All Categories" }
        val subCatFilter = DesktopUiHelpers.optionKey(cmbHoldingsSubCatFilter).ifBlank { "All Sub-Categories" }
        val rows = db.holdings.filter {
            val cOk = catFilter == "All Categories" || it.category.equals(catFilter, true)
            val sc = it.subCategory.ifBlank { it.savingsType }
            val scOk = subCatFilter == "All Sub-Categories" || sc.equals(subCatFilter, true)
            val qOk = q.isEmpty() ||
                it.schemeName.lowercase(Locale.ROOT).contains(q) ||
                it.category.lowercase(Locale.ROOT).contains(q) ||
                it.subCategory.lowercase(Locale.ROOT).contains(q) ||
                it.savingsType.lowercase(Locale.ROOT).contains(q)
            cOk && scOk && qOk
        }.map {
            val retPrefix = if (it.returns >= 0) "+" else ""
            arrayOf<Any?>(
                it.schemeName, it.category, it.subCategory, it.savingsType,
                String.format(Locale.US, "%.3f", it.units), fmt(it.nav), it.formattedNavDate(),
                fmt(it.investedValue), fmt(it.currentValue), "$retPrefix${fmt(it.returns)}", fmt(it.oneDayChange)
            )
        }
        DesktopUiHelpers.replaceTableRows(holdingsTable, holdingsModel, rows)
    }

    private fun createMfTransactionsPanel(filterScheme: String? = null, onDeleted: () -> Unit = {}): JPanel {
        val mfModel = readOnlyModel("Date", "Scheme", "Platform", "Folio", "Units", "NAV", "Amount", "Actual Inv")
        var displayedTxs: List<DesktopMfTransaction> = emptyList()

        fun reloadTable() {
            mfModel.rowCount = 0
            displayedTxs = (if (filterScheme.isNullOrBlank()) {
                db.mutualFundTransactions
            } else {
                db.mutualFundTransactions.filter { it.schemeName.equals(filterScheme, true) }
            }).sortedByDescending { DesktopDateHelper.epochDay(it.formattedDate()) }

            displayedTxs.forEach {
                mfModel.addRow(arrayOf(
                    it.formattedDate(),
                    it.schemeName.ifBlank { it.schemeId },
                    it.platform,
                    it.folioNumber,
                    String.format(Locale.US, "%.3f", it.units),
                    fmt(it.nav),
                    fmt(it.amount),
                    if (it.actualInvested != 0.0) fmt(it.actualInvested) else "—"
                ))
            }
        }
        reloadTable()

        val table = styledTable(mfModel)
        val btnDelete = FluidPillButton(
            "Delete Selected",
            dangerAccent = true,
            icon = VectorIcon(IconKind.TRASH, 13) { ThemeColors.ROSE }
        ).apply {
            addActionListener {
                val viewRow = table.selectedRow
                if (viewRow < 0) {
                    JOptionPane.showMessageDialog(this, "Select a Mutual Fund transaction row first.")
                    return@addActionListener
                }
                val modelRow = table.convertRowIndexToModel(viewRow)
                val tx = displayedTxs.getOrNull(modelRow) ?: return@addActionListener
                val effectDesc = if (tx.isRedeem()) {
                    "Redeem — restores ${String.format(Locale.US, "%.3f", kotlin.math.abs(tx.units))} units to holdings"
                } else {
                    "Buy / SIP — subtracts ${String.format(Locale.US, "%.3f", kotlin.math.abs(tx.units))} units & invested amount from holdings"
                }
                val msg = "Delete MF Transaction?\n\nScheme: ${tx.schemeName.ifBlank { tx.schemeId }}\nDate: ${tx.formattedDate()}\nEffect: $effectDesc\n\nStaged locally until Sync."
                if (JOptionPane.showConfirmDialog(this, msg, "Delete MF Transaction", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                    stageMutation("Deleted & reversed MF tx") { cur -> repo.stageDeleteMfTransaction(cur, tx) }
                    reloadTable()
                    onDeleted()
                }
            }
        }

        val topBar = JPanel(BorderLayout()).apply {
            isOpaque = false
            border = EmptyBorder(6, 10, 6, 10)
            add(JLabel("Select a row to reverse its holding effect & stage deletion until Sync").apply {
                foreground = ThemeColors.TEXT_SECONDARY
                font = Font("Segoe UI", Font.PLAIN, 11)
            }, BorderLayout.WEST)
            add(btnDelete, BorderLayout.EAST)
        }

        return JPanel(BorderLayout()).apply {
            isOpaque = false
            add(topBar, BorderLayout.NORTH)
            add(JScrollPane(table), BorderLayout.CENTER)
        }
    }

    private fun showHoldingTransactionsDialog(scheme: String, subCategory: String) {
        val tabs = JTabbedPane()
        val mfPanel = createMfTransactionsPanel(filterScheme = scheme)
        val mfCount = db.mutualFundTransactions.count { it.schemeName.equals(scheme, true) }
        tabs.addTab("MF Transactions ($mfCount)", mfPanel)

        val ledgerTxModel = readOnlyModel("ID", "Date", "Type", "Sub-Category", "Source", "Amount", "Notes")
        db.transactions
            .filter {
                it.subCategory.equals(scheme, true) ||
                    (subCategory.isNotBlank() && it.subCategory.equals(subCategory, true)) ||
                    it.description.contains(scheme, ignoreCase = true)
            }
            .sortedWith(DesktopTransaction.DESC_COMPARATOR)
            .forEach { tx ->
                val amt = tx.effectiveAmount()
                ledgerTxModel.addRow(arrayOf(
                    tx.id, tx.formattedDate(), tx.type, tx.subCategory, tx.displaySource(),
                    (if (amt > 0) "+" else "") + fmt(amt), tx.description
                ))
            }
        tabs.addTab("Ledger Transactions (${ledgerTxModel.rowCount})", JScrollPane(styledTable(ledgerTxModel, signedAmountCol = 5)))

        val dlg = JDialog(this, "$scheme — Transactions", true)
        dlg.setSize(1020, 560)
        dlg.setLocationRelativeTo(this)
        dlg.add(tabs)
        dlg.isVisible = true
    }

    private fun showMfTransactionsDialog(filterScheme: String? = null) {
        val count = if (filterScheme.isNullOrBlank()) {
            db.mutualFundTransactions.size
        } else {
            db.mutualFundTransactions.count { it.schemeName.equals(filterScheme, true) }
        }
        val title = if (filterScheme.isNullOrBlank()) {
            "Mutual Fund Transactions ($count)"
        } else {
            "$filterScheme — MF Transactions ($count)"
        }
        val dlg = JDialog(this, title, true)
        dlg.setSize(1000, 540)
        dlg.setLocationRelativeTo(this)
        dlg.add(createMfTransactionsPanel(filterScheme))
        dlg.isVisible = true
    }

    private fun showAddMfTransactionDialog() {
        DesktopForms.showAddMfTransaction(this, db) { tx ->
            stageMutation("Added MF transaction") { cur -> repo.stageAddMfTransaction(cur, tx) }
        }
    }

    private fun toggleSelectedSipStatus(targetMonth: String) {
        val row = sipsTable.selectedRow
        if (row < 0) { JOptionPane.showMessageDialog(this, "Select a SIP row first."); return }
        val fundName = sipsModel.getValueAt(sipsTable.convertRowIndexToModel(row), 0).toString()
        val sip = db.sips.firstOrNull { it.fundName == fundName } ?: return
        val cur = if (targetMonth == "next") sip.nextStatus else sip.currentStatus
        val next = if (cur.equals("Paid", true)) "Not Paid" else "Paid"
        stageMutation("Updated SIP $fundName") { d ->
            repo.stageRawAction(d, mapOf("action" to "updateSipStatus", "fundName" to fundName, "targetMonth" to targetMonth, "status" to next)) { db2 ->
                db2.copy(sips = db2.sips.map { s ->
                    if (s.fundName == fundName) {
                        if (targetMonth == "next") s.copy(nextStatus = next) else s.copy(currentStatus = next)
                    } else s
                })
            }
        }
    }

    private fun showAddSipDialog() {
        DesktopForms.showAddSip(this, db) { sip ->
            stageMutation("Added SIP") { cur ->
                repo.stageRawAction(cur, mapOf("action" to "addSip", "sip" to sip)) { d ->
                    val created = DesktopSip(
                        fundName = sip["fundName"]?.toString() ?: "",
                        role = sip["role"]?.toString() ?: "Core",
                        currentSip = (sip["currentSip"] as? Number)?.toDouble() ?: 0.0,
                        currentStatus = "Not Paid",
                        nextSip = (sip["nextSip"] as? Number)?.toDouble() ?: 0.0,
                        nextStatus = "Not Paid",
                        bankAccount = sip["bankAccount"]?.toString() ?: "",
                        platform = sip["platform"]?.toString() ?: "Groww"
                    )
                    d.copy(sips = d.sips + created)
                }
            }
        }
    }

    private fun deleteSelectedSip() {
        val row = sipsTable.selectedRow
        if (row < 0) return
        val fundName = sipsModel.getValueAt(sipsTable.convertRowIndexToModel(row), 0).toString()
        if (JOptionPane.showConfirmDialog(this, "Delete SIP '$fundName'?", "Delete SIP", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            stageMutation("Deleted SIP $fundName") { cur ->
                repo.stageRawAction(cur, mapOf("action" to "deleteSip", "fundName" to fundName)) { d ->
                    d.copy(sips = d.sips.filterNot { it.fundName == fundName })
                }
            }
        }
    }

    private fun showEditCreditCardDialog() {
        val row = cardsTable.selectedRow
        if (row < 0) { JOptionPane.showMessageDialog(this, "Select a credit card row first."); return }
        val cardName = cardsModel.getValueAt(cardsTable.convertRowIndexToModel(row), 0).toString()
        val card = db.creditCards.firstOrNull { it.cardName == cardName } ?: return
        DesktopForms.showEditCreditCard(this, card) { updated ->
            stageMutation("Updated card $cardName") { cur ->
                repo.stageRawAction(cur, mapOf("action" to "updateCreditCard", "card" to updated)) { d ->
                    val newBilled = (updated["billedAmount"] as? Number)?.toDouble() ?: card.billedAmount
                    val newDue = updated["dueDate"]?.toString() ?: card.dueDate
                    d.copy(creditCards = d.creditCards.map { c ->
                        if (c.cardName == cardName) c.copy(billedAmount = newBilled, dueDate = newDue, status = if (newBilled > 0.01) "Unpaid" else "Paid")
                        else c
                    })
                }
            }
        }
    }

    private fun showEditSipDialog() {
        val row = sipsTable.selectedRow
        if (row < 0) { JOptionPane.showMessageDialog(this, "Select a SIP row first."); return }
        val fundName = sipsModel.getValueAt(sipsTable.convertRowIndexToModel(row), 0).toString()
        val sip = db.sips.firstOrNull { it.fundName == fundName } ?: return
        DesktopForms.showEditSip(this, db, sip) { updated ->
            stageMutation("Updated SIP $fundName") { cur ->
                repo.stageRawAction(cur, mapOf("action" to "updateSip", "sip" to updated)) { d ->
                    d.copy(sips = d.sips.map { s ->
                        if (s.fundName == fundName) {
                            s.copy(
                                role = updated["role"]?.toString() ?: s.role,
                                currentSip = (updated["currentSip"] as? Number)?.toDouble() ?: s.currentSip,
                                currentStatus = updated["currentStatus"]?.toString() ?: s.currentStatus,
                                nextSip = (updated["nextSip"] as? Number)?.toDouble() ?: s.nextSip,
                                nextStatus = updated["nextStatus"]?.toString() ?: s.nextStatus,
                                bankAccount = updated["bankAccount"]?.toString() ?: s.bankAccount,
                                platform = updated["platform"]?.toString() ?: s.platform
                            )
                        } else s
                    })
                }
            }
        }
    }

    private fun showEditGoalDialog() {
        val row = goalsTable.selectedRow
        if (row < 0) { JOptionPane.showMessageDialog(this, "Select a goal row first."); return }
        val oldName = goalsModel.getValueAt(goalsTable.convertRowIndexToModel(row), 0).toString()
        val goal = db.goals.firstOrNull { it.name == oldName } ?: return
        DesktopForms.showEditGoal(this, db, goal) { updated ->
            stageMutation("Updated goal $oldName") { cur ->
                repo.stageRawAction(cur, mapOf("action" to "updateGoal", "oldName" to oldName, "goal" to updated)) { d ->
                    d.copy(goals = d.goals.map { g ->
                        if (g.name == oldName) {
                            g.copy(
                                name = updated["name"]?.toString() ?: g.name,
                                targetAmount = (updated["targetAmount"] as? Number)?.toDouble() ?: g.targetAmount,
                                currentAmount = (updated["currentAmount"] as? Number)?.toDouble() ?: g.currentAmount,
                                contributionJson = updated["contributionJson"]?.toString() ?: g.contributionJson
                            )
                        } else g
                    })
                }
            }
        }
    }

    private fun showEditPolicyDialog(autoMarkPaid: Boolean = false) {
        val row = insuranceTable.selectedRow
        if (row < 0) { JOptionPane.showMessageDialog(this, "Select a policy row first."); return }
        val policyNumber = insuranceModel.getValueAt(insuranceTable.convertRowIndexToModel(row), 0).toString()
        val pol = db.insurance.firstOrNull { it.policyNumber == policyNumber } ?: return
        DesktopForms.showEditPolicy(this, pol, autoMarkPaid = autoMarkPaid) { updated ->
            val label = if (autoMarkPaid) "Marked policy $policyNumber paid" else "Updated policy $policyNumber"
            stageMutation(label) { cur ->
                repo.stageRawAction(cur, mapOf("action" to "updatePolicy", "policy" to updated)) { d ->
                    d.copy(insurance = d.insurance.map { existing ->
                        if (existing.policyNumber == policyNumber) {
                            val nextRem = updated["installmentsRemaining"]?.toString()?.takeIf { it.isNotBlank() } ?: existing.installmentsRemaining
                            existing.copy(
                                lastPaid = updated["lastPaid"]?.toString() ?: existing.lastPaid,
                                dueDate = updated["dueDate"]?.toString() ?: existing.dueDate,
                                installmentsRemaining = nextRem
                            )
                        } else existing
                    })
                }
            }
        }
    }

    private fun showAddGoalDialog() {
        DesktopForms.showAddGoal(this, db) { goal ->
            stageMutation("Added goal") { cur ->
                repo.stageRawAction(cur, mapOf("action" to "addGoal", "goal" to goal)) { d ->
                    val created = DesktopGoal(
                        name = goal["name"]?.toString() ?: "",
                        targetAmount = (goal["targetAmount"] as? Number)?.toDouble() ?: 0.0,
                        currentAmount = (goal["currentAmount"] as? Number)?.toDouble() ?: 0.0,
                        contributionJson = goal["contributionJson"]?.toString() ?: "{}"
                    )
                    d.copy(goals = d.goals + created)
                }
            }
        }
    }

    private fun deleteSelectedGoal() {
        val row = goalsTable.selectedRow
        if (row < 0) return
        val name = goalsModel.getValueAt(goalsTable.convertRowIndexToModel(row), 0).toString()
        if (JOptionPane.showConfirmDialog(this, "Delete goal '$name'?", "Delete Goal", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            stageMutation("Deleted goal $name") { cur ->
                repo.stageRawAction(cur, mapOf("action" to "deleteGoal", "name" to name)) { d ->
                    d.copy(goals = d.goals.filterNot { it.name == name })
                }
            }
        }
    }

    private fun showAddPolicyDialog() {
        DesktopForms.showAddPolicy(this) { pol ->
            stageMutation("Added policy") { cur ->
                repo.stageRawAction(cur, mapOf("action" to "addPolicy", "policy" to pol)) { d ->
                    val created = DesktopInsurance(
                        policyNumber = pol["policyNumber"]?.toString() ?: "",
                        birthDate = pol["birthDate"]?.toString() ?: "05/05/2000",
                        subCategory = pol["subCategory"]?.toString() ?: "LIC Policies",
                        category = pol["category"]?.toString() ?: "Savings",
                        premiumAmount = (pol["premiumAmount"] as? Number)?.toDouble() ?: 0.0,
                        dueDate = pol["dueDate"]?.toString() ?: "",
                        lastPaid = pol["lastPaid"]?.toString() ?: "",
                        lastDate = pol["lastDate"]?.toString() ?: "",
                        sumAssured = (pol["sumAssured"] as? Number)?.toDouble() ?: 0.0,
                        notes = pol["notes"]?.toString() ?: ""
                    )
                    d.copy(insurance = d.insurance + created)
                }
            }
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

    private fun fmt(v: Double): String {
        val raw = inrFormat.format(v).replace("INR", "₹").replace(".00", "").trim()
        return FinanceCoreMath.maskCurrency(raw, privacyMasked)
    }
}
