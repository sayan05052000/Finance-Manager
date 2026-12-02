package com.samiy.financemanager.desktop

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.samiy.financemanager.core.FinanceCoreMath
import java.awt.*
import java.util.*
import javax.swing.*
import javax.swing.border.EmptyBorder
import javax.swing.event.DocumentEvent
import javax.swing.event.DocumentListener

/**
 * Modern dark-themed, Android-parity modal dialogs with Folio & NAV suggestions
 * and auto-calculating Units/Amount for every Create & Update flow.
 */
object DesktopForms {

    internal fun todayIst(): String = FinanceCoreMath.todayIstString()

    private fun styleField(c: JComponent): JComponent {
        c.preferredSize = Dimension(340, 34)
        c.font = Font("Segoe UI", Font.PLAIN, 13)
        if (c is JTextField || c is JComboBox<*>) {
            c.background = Color(0x0F, 0x17, 0x2A)
            c.foreground = ThemeColors.TEXT_PRIMARY
            if (c is JComboBox<*>) {
                (c.editor?.editorComponent as? JTextField)?.apply {
                    background = Color(0x0F, 0x17, 0x2A)
                    foreground = ThemeColors.TEXT_PRIMARY
                    caretColor = ThemeColors.MINT
                }
            }
        }
        return c
    }

    internal fun makeFormGrid(): JPanel = JPanel(GridBagLayout()).apply {
        background = ThemeColors.BG_CARD
        border = EmptyBorder(12, 16, 12, 16)
    }

    internal fun addRow(panel: JPanel, row: Int, label: String, comp: JComponent): JLabel {
        val gbcL = GridBagConstraints().apply {
            gridx = 0; gridy = row; anchor = GridBagConstraints.WEST
            insets = Insets(6, 4, 6, 14)
        }
        val gbcF = GridBagConstraints().apply {
            gridx = 1; gridy = row; fill = GridBagConstraints.HORIZONTAL
            weightx = 1.0; insets = Insets(6, 4, 6, 4)
        }
        styleField(comp)
        val lbl = JLabel(label).apply {
            font = Font("Segoe UI", Font.BOLD, 12)
            foreground = ThemeColors.TEXT_SECONDARY
        }
        panel.add(lbl, gbcL)
        panel.add(comp, gbcF)
        return lbl
    }

    internal fun showModernModal(
        parent: Component,
        title: String,
        subtitle: String,
        form: JPanel,
        submitText: String = "Save",
        onValidateAndAccept: () -> Boolean
    ) {
        val owner = SwingUtilities.getWindowAncestor(parent)
        val dlg = JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL)
        dlg.contentPane.background = ThemeColors.BG_CANVAS
        dlg.layout = BorderLayout(0, 0)

        val header = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            background = ThemeColors.BG_SIDEBAR
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeColors.BORDER),
                EmptyBorder(14, 18, 12, 18)
            )
            add(JLabel(title).apply {
                font = Font("Segoe UI", Font.BOLD, 16)
                foreground = ThemeColors.TEAL
            })
            add(Box.createVerticalStrut(3))
            add(JLabel(subtitle).apply {
                font = Font("Segoe UI", Font.PLAIN, 12)
                foreground = ThemeColors.TEXT_SECONDARY
            })
        }

        val bodyWrap = JPanel(BorderLayout()).apply {
            background = ThemeColors.BG_CARD
            border = EmptyBorder(8, 8, 8, 8)
            add(JScrollPane(form).apply {
                border = null
                background = ThemeColors.BG_CARD
            }, BorderLayout.CENTER)
        }

        val footer = JPanel(FlowLayout(FlowLayout.RIGHT, 10, 12)).apply {
            background = ThemeColors.BG_SIDEBAR
            border = BorderFactory.createMatteBorder(1, 0, 0, 0, ThemeColors.BORDER)
        }
        val btnCancel = FluidPillButton("Cancel", primaryAccent = false).apply {
            addActionListener { dlg.dispose() }
        }
        val btnSave = FluidPillButton(submitText, primaryAccent = true).apply {
            addActionListener {
                if (onValidateAndAccept()) {
                    dlg.dispose()
                }
            }
        }
        footer.add(btnCancel)
        footer.add(btnSave)

        dlg.add(header, BorderLayout.NORTH)
        dlg.add(bodyWrap, BorderLayout.CENTER)
        dlg.add(footer, BorderLayout.SOUTH)
        dlg.pack()
        dlg.minimumSize = Dimension(480, minOf(dlg.height + 16, 620))
        dlg.setLocationRelativeTo(parent)
        dlg.isVisible = true
    }

    /**
     * Validates and resolves (debitVal, creditVal) for Expense, Income, or Do not Consider.
     */
    internal fun resolveTransactionAmounts(
        type: String,
        debitText: String,
        creditText: String
    ): Pair<Double, Double> = FinanceCoreMath.resolveTransactionAmounts(type, debitText, creditText)

    fun showAddTransaction(parent: Component, db: DesktopDatabase, onSubmit: (Map<String, Any?>) -> Unit) =
        showTransactionForm(parent, db, null, onSubmit)

    fun showEditTransaction(parent: Component, db: DesktopDatabase, existing: DesktopTransaction, onSubmit: (Map<String, Any?>) -> Unit) =
        showTransactionForm(parent, db, existing, onSubmit)

    private fun showTransactionForm(
        parent: Component,
        db: DesktopDatabase,
        existing: DesktopTransaction?,
        onSubmit: (Map<String, Any?>) -> Unit
    ) {
        val isEdit = existing != null
        val form = makeFormGrid()
        val txtDate = JTextField(existing?.formattedDate()?.ifBlank { todayIst() } ?: todayIst())
        val cmbType = JComboBox<SelectOption>().also {
            DesktopUiHelpers.makeSearchable(it, DesktopUiHelpers.stringOptions("Expense", "Income", "Do not Consider"))
        }
        val txtDebit = JTextField()
        val txtCredit = JTextField()
        val lblTypeHint = JLabel("Expense: counted in cycle spend").apply {
            font = Font("Segoe UI", Font.ITALIC, 11)
            foreground = ThemeColors.SKY
        }

        val allSubCats = db.categories.flatMap { it.subCategories }.filter { it.isNotBlank() }.distinct().ifEmpty {
            listOf("Food", "Groceries", "Transit", "Mutual Fund", "Kuvera Surplus(Family)", "Family Mutual Fund", "Shopping", "Utilities", "Salary", "Other")
        }
        val cmbSubCat = JComboBox<SelectOption>().also {
            DesktopUiHelpers.makeSearchable(it, DesktopUiHelpers.stringOptions(allSubCats), allowCustom = true)
        }

        val accounts = DesktopUiHelpers.buildAccountOptions(db, includeBlank = true, blankLabel = "")
        val loans = DesktopUiHelpers.buildLoanOptions(db, includeBlank = true, blankLabel = "")
        val cards = DesktopUiHelpers.buildCreditCardOptions(db, includeNone = true)

        val cmbAccount = JComboBox<SelectOption>().also { DesktopUiHelpers.makeSearchable(it, accounts) }
        val cmbLoan = JComboBox<SelectOption>().also { DesktopUiHelpers.makeSearchable(it, loans) }
        val cmbCard = JComboBox<SelectOption>().also { DesktopUiHelpers.makeSearchable(it, cards) }
        val cmbOffset = JComboBox<SelectOption>().also {
            DesktopUiHelpers.makeSearchable(it, DesktopUiHelpers.stringOptions("Unbilled", "Billed"))
            it.isEnabled = false
        }
        val txtNotes = JTextField(existing?.description ?: "")

        if (existing != null) {
            val resolvedType = when {
                existing.type.equals("Income", ignoreCase = true) -> "Income"
                existing.type.equals("Do not Consider", ignoreCase = true) -> "Do not Consider"
                else -> "Expense"
            }
            DesktopUiHelpers.selectOptionByKey(cmbType, resolvedType)
            val dAmt = if (existing.debitWithoutSign > 0) existing.debitWithoutSign else if (existing.debit < 0) -existing.debit else 0.0
            if (dAmt > 0) txtDebit.text = dAmt.toString().removeSuffix(".0")
            if (existing.credit > 0) txtCredit.text = existing.credit.toString().removeSuffix(".0")
            if (existing.subCategory.isNotBlank()) DesktopUiHelpers.selectOptionByKey(cmbSubCat, existing.subCategory)
            if (existing.account.isNotBlank()) DesktopUiHelpers.selectOptionByKey(cmbAccount, existing.account)
            if (existing.loans.isNotBlank()) DesktopUiHelpers.selectOptionByKey(cmbLoan, existing.loans)
            if (existing.taggedCreditCard.isNotBlank()) DesktopUiHelpers.selectOptionByKey(cmbCard, existing.taggedCreditCard)
        }

        val historicalNotesMap = db.transactions
            .filter { it.description.isNotBlank() && it.subCategory.isNotBlank() }
            .associate { it.description to it.subCategory }
        var userPickedSubCat = isEdit
        cmbSubCat.addActionListener { userPickedSubCat = true }
        txtNotes.document.addDocumentListener(object : DocumentListener {
            private fun trySuggest() {
                if (userPickedSubCat) return
                val match = FinanceCoreMath.suggestSubCategory(txtNotes.text, allSubCats, historicalNotesMap)
                if (match != null) {
                    DesktopUiHelpers.selectOptionByKey(cmbSubCat, match)
                    userPickedSubCat = false
                }
            }
            override fun insertUpdate(e: DocumentEvent?) = trySuggest()
            override fun removeUpdate(e: DocumentEvent?) = trySuggest()
            override fun changedUpdate(e: DocumentEvent?) = trySuggest()
        })

        addRow(form, 0, "Date (dd/MM/yyyy)", txtDate)
        addRow(form, 1, "Type", cmbType)
        val gbcHint = GridBagConstraints().apply {
            gridx = 1; gridy = 2; anchor = GridBagConstraints.WEST
            insets = Insets(0, 4, 4, 4)
        }
        form.add(lblTypeHint, gbcHint)
        val lblDebit = addRow(form, 3, "Debit Amount (₹)", txtDebit)
        val lblCredit = addRow(form, 4, "Credit Amount (₹)", txtCredit)
        addRow(form, 5, "Sub-Category", cmbSubCat)
        addRow(form, 6, "Bank Account", cmbAccount)
        addRow(form, 7, "Loan (Optional)", cmbLoan)
        addRow(form, 8, "Tag Credit Card", cmbCard)
        addRow(form, 9, "CC Offset Target", cmbOffset)
        addRow(form, 10, "Notes", txtNotes)

        fun updateAmountVisibility() {
            val selected = DesktopUiHelpers.optionKey(cmbType).ifBlank { "Expense" }
            when {
                selected.equals("Expense", ignoreCase = true) -> {
                    lblDebit.isVisible = true; txtDebit.isVisible = true
                    lblCredit.isVisible = false; txtCredit.isVisible = false
                    txtCredit.text = ""
                    lblTypeHint.text = "Recorded as Debit (counts toward cycle budget spend)"
                    lblTypeHint.foreground = ThemeColors.ROSE
                }
                selected.equals("Income", ignoreCase = true) -> {
                    lblDebit.isVisible = false; txtDebit.isVisible = false
                    txtDebit.text = ""
                    lblCredit.isVisible = true; txtCredit.isVisible = true
                    lblTypeHint.text = "Recorded as Credit (not counted as cycle expense)"
                    lblTypeHint.foreground = ThemeColors.MINT
                }
                else -> {
                    lblDebit.isVisible = true; txtDebit.isVisible = true
                    lblCredit.isVisible = true; txtCredit.isVisible = true
                    lblTypeHint.text = "Enter Debit, Credit, or both (excluded from cycle spend)"
                    lblTypeHint.foreground = ThemeColors.AMBER
                }
            }
            form.revalidate()
            form.repaint()
            SwingUtilities.getWindowAncestor(form)?.pack()
        }

        fun updateOffsetState() {
            val loanSel = DesktopUiHelpers.optionKey(cmbLoan)
            val cardSel = DesktopUiHelpers.optionKey(cmbCard)
            val hasTaggedCard = cardSel.isNotBlank() && !cardSel.startsWith("None")
            cmbOffset.isEnabled = hasTaggedCard || loanSel.equals("CREDIT CARD", ignoreCase = true)
        }

        cmbType.addActionListener { updateAmountVisibility() }
        cmbLoan.addActionListener { updateOffsetState() }
        cmbCard.addActionListener { updateOffsetState() }
        updateAmountVisibility()
        updateOffsetState()

        val title = if (isEdit) "Edit Transaction #${existing!!.id}" else "Add Transaction"
        val subtitle = if (isEdit) "Updates row #${existing!!.id} directly in Google Sheets" else "Syncs directly with Google Sheets Transactions tab"
        showModernModal(parent, title, subtitle, form, if (isEdit) "Update Tx" else "Add Tx") {
            val type = DesktopUiHelpers.optionKey(cmbType).ifBlank { "Expense" }
            val (debitVal, creditVal) = try {
                resolveTransactionAmounts(type, txtDebit.text, txtCredit.text)
            } catch (ex: IllegalArgumentException) {
                JOptionPane.showMessageDialog(parent, ex.message ?: "Enter a valid positive amount.")
                return@showModernModal false
            }

            val loanSel = DesktopUiHelpers.optionKey(cmbLoan)
            val cardSel = DesktopUiHelpers.optionKey(cmbCard)
            val taggedCard = if (cardSel.startsWith("None")) "" else cardSel
            val subCat = DesktopUiHelpers.optionKey(cmbSubCat)

            val payload = linkedMapOf<String, Any?>(
                "date" to txtDate.text.trim(),
                "type" to type,
                "credit" to creditVal,
                "debit" to -debitVal,
                "debitWithoutSign" to debitVal,
                "net" to (creditVal - debitVal),
                "subCategory" to subCat,
                "account" to DesktopUiHelpers.optionKey(cmbAccount),
                "loans" to loanSel,
                "taggedCreditCard" to taggedCard,
                "description" to txtNotes.text.trim()
            )
            if (isEdit) {
                payload["id"] = existing!!.id
            }
            if (taggedCard.isNotEmpty() || loanSel.equals("CREDIT CARD", ignoreCase = true)) {
                val offsetUnbilled = DesktopUiHelpers.optionKey(cmbOffset).equals("Unbilled", true)
                payload["isEffectingUnbilled"] = offsetUnbilled
                payload["ccOffsetTarget"] = if (offsetUnbilled) "unbilled" else "billed"
            }

            onSubmit(payload)
            true
        }
    }

    fun showAddMfTransaction(parent: Component, db: DesktopDatabase, onSubmit: (Map<String, Any?>) -> Unit) {
        val form = makeFormGrid()
        val txtDate = JTextField(todayIst())
        val schemeOpts = DesktopUiHelpers.buildHoldingOptions(db)
        val cmbScheme = JComboBox<SelectOption>().also {
            DesktopUiHelpers.makeSearchable(it, schemeOpts, allowCustom = true)
        }
        val cmbAction = JComboBox<SelectOption>().also {
            DesktopUiHelpers.makeSearchable(it, DesktopUiHelpers.stringOptions("Buy", "Redeem (Sell)"))
        }
        val cmbCategory = JComboBox<SelectOption>().also {
            DesktopUiHelpers.makeSearchable(it, DesktopUiHelpers.stringOptions("Equity", "Debt", "Hybrid", "Commodity", "Other"), allowCustom = true)
        }
        val subCatOpts = db.holdings.map { it.savingsType.ifBlank { it.subCategory } }.filter { it.isNotBlank() }.distinct().ifEmpty {
            listOf("Mutual Fund", "Kuvera Surplus(Family)", "Family Mutual Fund", "Credit Mutual Fund", "Emergency Mutual Fund")
        }
        val cmbSubCat = JComboBox<SelectOption>().also {
            DesktopUiHelpers.makeSearchable(it, DesktopUiHelpers.stringOptions(subCatOpts), allowCustom = true)
        }
        val cmbPlatform = JComboBox<SelectOption>().also {
            DesktopUiHelpers.makeSearchable(it, DesktopUiHelpers.stringOptions("Groww", "Kuvera", "Zerodha Coin", "MFCentral", "Paytm Money", "Other"), allowCustom = true)
        }

        val cmbFolio = JComboBox<SelectOption>().also {
            DesktopUiHelpers.makeSearchable(it, emptyList(), allowCustom = true)
        }

        val txtNav = JTextField()
        val txtAmount = JTextField()
        val txtUnits = JTextField()
        val lblNavHint = JLabel("Select a scheme to auto-suggest Folio & Latest NAV").apply {
            font = Font("Segoe UI", Font.ITALIC, 11)
            foreground = ThemeColors.SKY
        }

        var isAutoUpdating = false
        fun syncSuggestionsForScheme(scheme: String) {
            val h = db.holdings.firstOrNull { it.schemeName.equals(scheme, true) }
            val matchingTxs = db.mutualFundTransactions
                .filter { it.schemeName.equals(scheme, true) || it.schemeId.equals(scheme, true) }
                .sortedByDescending { DesktopDateHelper.epochDay(it.formattedDate()) }

            if (h != null) {
                if (h.category.isNotBlank()) DesktopUiHelpers.selectOptionByKey(cmbCategory, h.category)
                val sc = h.savingsType.ifBlank { h.subCategory }
                if (sc.isNotBlank()) DesktopUiHelpers.selectOptionByKey(cmbSubCat, sc)
            }

            // Strictly ONLY folios that have been used before for this SAME scheme
            val schemeFolios = matchingTxs.map { it.folioNumber.trim() }.filter { it.isNotBlank() }.distinct()
            DesktopUiHelpers.updateSearchableOptions(
                cmbFolio,
                DesktopUiHelpers.stringOptions(schemeFolios),
                schemeFolios.firstOrNull().orEmpty()
            )

            val latestPlat = matchingTxs.firstOrNull { it.platform.isNotBlank() }?.platform
            if (!latestPlat.isNullOrBlank()) DesktopUiHelpers.selectOptionByKey(cmbPlatform, latestPlat)

            val suggestedNav = when {
                h != null && h.nav > 0 -> h.nav
                matchingTxs.firstOrNull { it.currentNav > 0 } != null -> matchingTxs.first { it.currentNav > 0 }.currentNav
                matchingTxs.firstOrNull { it.nav > 0 } != null -> matchingTxs.first { it.nav > 0 }.nav
                else -> 0.0
            }
            val folioHint = if (schemeFolios.isNotEmpty()) {
                "${schemeFolios.size} saved folio(s) for this scheme"
            } else {
                "No previous folio (Type new)"
            }
            if (suggestedNav > 0) {
                isAutoUpdating = true
                txtNav.text = String.format(Locale.US, "%.4f", suggestedNav).trimEnd('0').trimEnd('.')
                val amt = txtAmount.text.trim().toDoubleOrNull()
                if (amt != null && amt > 0) {
                    txtUnits.text = String.format(Locale.US, "%.4f", amt / suggestedNav)
                }
                isAutoUpdating = false
                val navDate = h?.formattedNavDate()?.ifBlank { "latest" } ?: "latest"
                lblNavHint.text = "NAV: ₹${txtNav.text} ($navDate) • $folioHint"
            } else {
                lblNavHint.text = folioHint
            }
        }

        cmbScheme.addActionListener {
            val sel = DesktopUiHelpers.optionKey(cmbScheme)
            if (sel.isNotBlank()) syncSuggestionsForScheme(sel)
        }
        if (schemeOpts.isNotEmpty()) {
            syncSuggestionsForScheme(schemeOpts.first().key)
        }

        // Auto-calc Units from Amount / NAV
        val recalcListener = object : DocumentListener {
            private fun recalc() {
                if (isAutoUpdating) return
                val nav = txtNav.text.trim().toDoubleOrNull() ?: return
                val amt = txtAmount.text.trim().toDoubleOrNull() ?: return
                if (nav > 0 && amt > 0) {
                    isAutoUpdating = true
                    txtUnits.text = String.format(Locale.US, "%.4f", amt / nav)
                    isAutoUpdating = false
                }
            }
            override fun insertUpdate(e: DocumentEvent?) = recalc()
            override fun removeUpdate(e: DocumentEvent?) = recalc()
            override fun changedUpdate(e: DocumentEvent?) = recalc()
        }
        txtAmount.document.addDocumentListener(recalcListener)
        txtNav.document.addDocumentListener(recalcListener)

        addRow(form, 0, "Date (dd/MM/yyyy)", txtDate)
        addRow(form, 1, "Action", cmbAction)
        addRow(form, 2, "Scheme Name / ID", cmbScheme)
        addRow(form, 3, "Suggestions", lblNavHint)
        addRow(form, 4, "Fund Category", cmbCategory)
        addRow(form, 5, "Savings Type", cmbSubCat)
        addRow(form, 6, "Platform", cmbPlatform)
        addRow(form, 7, "Folio Number", cmbFolio)
        addRow(form, 8, "NAV (₹)", txtNav)
        addRow(form, 9, "Amount (₹)", txtAmount)
        addRow(form, 10, "Units (Auto/Edit)", txtUnits)

        showModernModal(parent, "Add Mutual Fund Transaction", "Auto-suggests Folio & Latest NAV from your holdings", form, "Submit MF Tx") {
            val scheme = DesktopUiHelpers.optionKey(cmbScheme)
            if (scheme.isBlank()) {
                JOptionPane.showMessageDialog(parent, "Scheme name is required.")
                return@showModernModal false
            }
            val rawUnits = txtUnits.text.trim().toDoubleOrNull() ?: 0.0
            if (rawUnits == 0.0) {
                JOptionPane.showMessageDialog(parent, "Units must not be zero.")
                return@showModernModal false
            }
            val isRedeem = DesktopUiHelpers.optionKey(cmbAction).startsWith("Redeem")
            val signedUnits = if (isRedeem) -kotlin.math.abs(rawUnits) else kotlin.math.abs(rawUnits)
            val amt = txtAmount.text.trim().toDoubleOrNull() ?: 0.0
            val nav = txtNav.text.trim().toDoubleOrNull() ?: 0.0
            val folio = DesktopUiHelpers.optionKey(cmbFolio)
            val matchedTx = db.mutualFundTransactions.firstOrNull {
                it.schemeName.equals(scheme, true) || it.schemeId.equals(scheme, true)
            }
            val matchedHolding = db.holdings.firstOrNull { it.schemeName.equals(scheme, true) }
            val resolvedSchemeId = matchedTx?.schemeId?.takeIf { it.isNotBlank() } ?: ""
            val resolvedSchemeCode = matchedTx?.schemeCode?.takeIf { it.isNotBlank() } ?: ""
            val resolvedFundSubCat = matchedHolding?.subCategory?.takeIf { it.isNotBlank() } ?: "Mutual Fund"
            val savingsSubCat = DesktopUiHelpers.optionKey(cmbSubCat).ifBlank { "Mutual Fund" }

            onSubmit(mapOf(
                "date" to txtDate.text.trim(),
                "schemeName" to scheme,
                "schemeId" to resolvedSchemeId,
                "schemeCode" to resolvedSchemeCode,
                "fundCategory" to DesktopUiHelpers.optionKey(cmbCategory).ifBlank { "Equity" },
                "fundSubCategory" to resolvedFundSubCat,
                "subCategory" to savingsSubCat,
                "platform" to DesktopUiHelpers.optionKey(cmbPlatform).ifBlank { "Groww" },
                "folioNumber" to folio,
                "units" to signedUnits,
                "nav" to nav,
                "amount" to if (isRedeem) "" else (if (amt != 0.0) kotlin.math.abs(amt) else ""),
                "actualInvested" to if (isRedeem) "" else (if (amt != 0.0) kotlin.math.abs(amt) else ""),
                "isRedeem" to isRedeem
            ))
            true
        }
    }

    fun showAddSip(parent: Component, db: DesktopDatabase, onSubmit: (Map<String, Any?>) -> Unit) =
        DesktopEntityForms.showAddSip(parent, db, onSubmit)

    fun showEditSip(parent: Component, db: DesktopDatabase, sip: DesktopSip, onSubmit: (Map<String, Any?>) -> Unit) =
        DesktopEntityForms.showEditSip(parent, db, sip, onSubmit)

    fun showAddCreditCard(parent: Component, onSubmit: (Map<String, Any?>) -> Unit) =
        DesktopEntityForms.showAddCreditCard(parent, onSubmit)

    fun showEditCreditCard(parent: Component, card: DesktopCreditCard, onSubmit: (Map<String, Any?>) -> Unit) =
        DesktopEntityForms.showEditCreditCard(parent, card, onSubmit)

    fun showAddGoal(parent: Component, db: DesktopDatabase, onSubmit: (Map<String, Any?>) -> Unit) =
        DesktopEntityForms.showAddGoal(parent, db, onSubmit)

    fun showEditGoal(parent: Component, db: DesktopDatabase, goal: DesktopGoal, onSubmit: (Map<String, Any?>) -> Unit) =
        DesktopEntityForms.showEditGoal(parent, db, goal, onSubmit)

    fun showAddPolicy(parent: Component, onSubmit: (Map<String, Any?>) -> Unit) =
        DesktopEntityForms.showAddPolicy(parent, onSubmit)

    fun showEditPolicy(
        parent: Component,
        pol: DesktopInsurance,
        autoMarkPaid: Boolean = false,
        onSubmit: (Map<String, Any?>) -> Unit
    ) = DesktopEntityForms.showEditPolicy(parent, pol, autoMarkPaid, onSubmit)
}
