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

    private fun todayIst(): String = FinanceCoreMath.todayIstString()

    private fun styleField(c: JComponent): JComponent {
        c.preferredSize = Dimension(300, 34)
        c.font = Font("Segoe UI", Font.PLAIN, 13)
        if (c is JTextField || c is JComboBox<*>) {
            c.background = Color(0x0F, 0x17, 0x2A)
            c.foreground = ThemeColors.TEXT_PRIMARY
        }
        return c
    }

    private fun makeFormGrid(): JPanel = JPanel(GridBagLayout()).apply {
        background = ThemeColors.BG_CARD
        border = EmptyBorder(12, 16, 12, 16)
    }

    private fun addRow(panel: JPanel, row: Int, label: String, comp: JComponent): JLabel {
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

    private fun showModernModal(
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
        val cmbType = JComboBox(arrayOf("Expense", "Income", "Do not Consider"))
        val txtDebit = JTextField()
        val txtCredit = JTextField()
        val lblTypeHint = JLabel("Expense: counted in cycle spend").apply {
            font = Font("Segoe UI", Font.ITALIC, 11)
            foreground = ThemeColors.SKY
        }

        val allSubCats = db.categories.flatMap { it.subCategories }.filter { it.isNotBlank() }.distinct().ifEmpty {
            listOf("Food", "Groceries", "Transit", "Mutual Fund", "Kuvera Surplus(Family)", "Family Mutual Fund", "Shopping", "Utilities", "Salary", "Other")
        }
        val cmbSubCat = JComboBox(allSubCats.toTypedArray()).apply { isEditable = true }

        val accounts = (listOf("") + db.accounts.map { it.name }.filter { it.isNotBlank() }).toTypedArray()
        val loans = (listOf("") + db.loans.map { it.name }.filter { it.isNotBlank() }).toTypedArray()
        val cards = (listOf("None (Optional)") + db.creditCards.map { it.cardName }.filter { it.isNotBlank() }).toTypedArray()

        val cmbAccount = JComboBox(accounts)
        val cmbLoan = JComboBox(loans)
        val cmbCard = JComboBox(cards)
        val cmbOffset = JComboBox(arrayOf("Unbilled", "Billed")).apply { isEnabled = false }
        val txtNotes = JTextField(existing?.description ?: "")

        if (existing != null) {
            cmbType.selectedItem = when {
                existing.type.equals("Income", ignoreCase = true) -> "Income"
                existing.type.equals("Do not Consider", ignoreCase = true) -> "Do not Consider"
                else -> "Expense"
            }
            val dAmt = if (existing.debitWithoutSign > 0) existing.debitWithoutSign else if (existing.debit < 0) -existing.debit else 0.0
            if (dAmt > 0) txtDebit.text = dAmt.toString().removeSuffix(".0")
            if (existing.credit > 0) txtCredit.text = existing.credit.toString().removeSuffix(".0")
            if (existing.subCategory.isNotBlank()) cmbSubCat.selectedItem = existing.subCategory
            if (existing.account.isNotBlank()) cmbAccount.selectedItem = existing.account
            if (existing.loans.isNotBlank()) cmbLoan.selectedItem = existing.loans
            if (existing.taggedCreditCard.isNotBlank()) cmbCard.selectedItem = existing.taggedCreditCard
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
                    cmbSubCat.selectedItem = match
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
            val selected = cmbType.selectedItem?.toString() ?: "Expense"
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
            val loanSel = cmbLoan.selectedItem?.toString()?.trim() ?: ""
            val cardSel = cmbCard.selectedItem?.toString()?.trim() ?: ""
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
            val type = cmbType.selectedItem?.toString() ?: "Expense"
            val (debitVal, creditVal) = try {
                resolveTransactionAmounts(type, txtDebit.text, txtCredit.text)
            } catch (ex: IllegalArgumentException) {
                JOptionPane.showMessageDialog(parent, ex.message ?: "Enter a valid positive amount.")
                return@showModernModal false
            }

            val loanSel = cmbLoan.selectedItem?.toString()?.trim() ?: ""
            val cardSel = cmbCard.selectedItem?.toString()?.trim() ?: ""
            val taggedCard = if (cardSel.startsWith("None")) "" else cardSel
            val subCat = cmbSubCat.editor.item?.toString()?.trim().orEmpty().ifBlank { cmbSubCat.selectedItem?.toString() ?: "" }

            val payload = linkedMapOf<String, Any?>(
                "date" to txtDate.text.trim(),
                "type" to type,
                "credit" to creditVal,
                "debit" to -debitVal,
                "debitWithoutSign" to debitVal,
                "net" to (creditVal - debitVal),
                "subCategory" to subCat,
                "account" to (cmbAccount.selectedItem?.toString() ?: ""),
                "loans" to loanSel,
                "taggedCreditCard" to taggedCard,
                "description" to txtNotes.text.trim()
            )
            if (isEdit) {
                payload["id"] = existing!!.id
            }
            if (taggedCard.isNotEmpty() || loanSel.equals("CREDIT CARD", ignoreCase = true)) {
                val offsetUnbilled = cmbOffset.selectedItem?.toString() == "Unbilled"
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
        val schemeNames = db.holdings.map { it.schemeName }.filter { it.isNotBlank() }.distinct().toTypedArray()
        val cmbScheme = JComboBox(schemeNames).apply { isEditable = true }
        val cmbAction = JComboBox(arrayOf("Buy", "Redeem (Sell)"))
        val cmbCategory = JComboBox(arrayOf("Equity", "Debt", "Hybrid", "Commodity", "Other")).apply { isEditable = true }
        val subCatOpts = db.holdings.map { it.savingsType.ifBlank { it.subCategory } }.filter { it.isNotBlank() }.distinct().ifEmpty {
            listOf("Mutual Fund", "Kuvera Surplus(Family)", "Family Mutual Fund", "Credit Mutual Fund", "Emergency Mutual Fund")
        }
        val cmbSubCat = JComboBox(subCatOpts.toTypedArray()).apply { isEditable = true }
        val cmbPlatform = JComboBox(arrayOf("Groww", "Kuvera", "Zerodha Coin", "MFCentral", "Paytm Money", "Other")).apply { isEditable = true }

        val cmbFolio = JComboBox(emptyArray<String>()).apply { isEditable = true }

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
                if (h.category.isNotBlank()) cmbCategory.selectedItem = h.category
                val sc = h.savingsType.ifBlank { h.subCategory }
                if (sc.isNotBlank()) cmbSubCat.selectedItem = sc
            }

            // Strictly ONLY folios that have been used before for this SAME scheme
            val schemeFolios = matchingTxs.map { it.folioNumber.trim() }.filter { it.isNotBlank() }.distinct()
            cmbFolio.model = DefaultComboBoxModel(schemeFolios.toTypedArray())
            if (schemeFolios.isNotEmpty()) {
                cmbFolio.selectedItem = schemeFolios.first()
            } else {
                cmbFolio.selectedItem = null
                cmbFolio.editor.item = ""
            }

            val latestPlat = matchingTxs.firstOrNull { it.platform.isNotBlank() }?.platform
            if (!latestPlat.isNullOrBlank()) cmbPlatform.selectedItem = latestPlat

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
            val sel = cmbScheme.selectedItem?.toString()?.trim() ?: return@addActionListener
            if (sel.isNotBlank()) syncSuggestionsForScheme(sel)
        }
        if (schemeNames.isNotEmpty()) {
            syncSuggestionsForScheme(schemeNames.first())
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
            val scheme = cmbScheme.editor.item?.toString()?.trim().orEmpty().ifBlank { cmbScheme.selectedItem?.toString()?.trim() ?: "" }
            if (scheme.isBlank()) {
                JOptionPane.showMessageDialog(parent, "Scheme name is required.")
                return@showModernModal false
            }
            val rawUnits = txtUnits.text.trim().toDoubleOrNull() ?: 0.0
            if (rawUnits == 0.0) {
                JOptionPane.showMessageDialog(parent, "Units must not be zero.")
                return@showModernModal false
            }
            val isRedeem = cmbAction.selectedItem?.toString()?.startsWith("Redeem") == true
            val signedUnits = if (isRedeem) -kotlin.math.abs(rawUnits) else kotlin.math.abs(rawUnits)
            val amt = txtAmount.text.trim().toDoubleOrNull() ?: 0.0
            val nav = txtNav.text.trim().toDoubleOrNull() ?: 0.0
            val folio = cmbFolio.editor.item?.toString()?.trim().orEmpty().ifBlank { cmbFolio.selectedItem?.toString()?.trim() ?: "" }
            val matchedTx = db.mutualFundTransactions.firstOrNull {
                it.schemeName.equals(scheme, true) || it.schemeId.equals(scheme, true)
            }
            val matchedHolding = db.holdings.firstOrNull { it.schemeName.equals(scheme, true) }
            val resolvedSchemeId = matchedTx?.schemeId?.takeIf { it.isNotBlank() } ?: ""
            val resolvedSchemeCode = matchedTx?.schemeCode?.takeIf { it.isNotBlank() } ?: ""
            val resolvedFundSubCat = matchedHolding?.subCategory?.takeIf { it.isNotBlank() } ?: "Mutual Fund"
            val savingsSubCat = (cmbSubCat.selectedItem?.toString() ?: "Mutual Fund").trim().ifBlank { "Mutual Fund" }

            onSubmit(mapOf(
                "date" to txtDate.text.trim(),
                "schemeName" to scheme,
                "schemeId" to resolvedSchemeId,
                "schemeCode" to resolvedSchemeCode,
                "fundCategory" to (cmbCategory.selectedItem?.toString() ?: "Equity"),
                "fundSubCategory" to resolvedFundSubCat,
                "subCategory" to savingsSubCat,
                "platform" to (cmbPlatform.selectedItem?.toString() ?: "Groww"),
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

    fun showAddSip(parent: Component, db: DesktopDatabase, onSubmit: (Map<String, Any?>) -> Unit) {
        val form = makeFormGrid()
        val schemes = db.holdings.map { it.schemeName }.filter { it.isNotBlank() }.distinct().toTypedArray()
        val cmbFund = JComboBox(schemes).apply { isEditable = true }
        val cmbRole = JComboBox(arrayOf("Core", "Satellite", "Emergency Corpus Build", "Insurance Shield", "Aggressor", "Debt", "Other")).apply { isEditable = true }
        val txtAmt = JTextField()
        val accounts = (listOf("") + db.accounts.map { it.name }.filter { it.isNotBlank() }).toTypedArray()
        val cmbBank = JComboBox(accounts).apply { isEditable = true }
        val cmbPlatform = JComboBox(arrayOf("Groww", "Kuvera", "Zerodha Coin", "MFCentral", "Other")).apply { isEditable = true }

        addRow(form, 0, "Fund Name", cmbFund)
        addRow(form, 1, "Role", cmbRole)
        addRow(form, 2, "SIP Amount (₹)", txtAmt)
        addRow(form, 3, "Bank Account", cmbBank)
        addRow(form, 4, "Platform", cmbPlatform)

        showModernModal(parent, "Add SIP", "Add a new scheme to SIP Tracer", form, "Add SIP") {
            val fund = cmbFund.editor.item?.toString()?.trim().orEmpty().ifBlank { cmbFund.selectedItem?.toString() ?: "" }
            val amt = txtAmt.text.toDoubleOrNull() ?: 0.0
            onSubmit(mapOf(
                "fundName" to fund,
                "role" to (cmbRole.selectedItem?.toString() ?: "Core"),
                "currentSip" to amt,
                "nextSip" to amt,
                "bankAccount" to (cmbBank.selectedItem?.toString() ?: ""),
                "platform" to (cmbPlatform.selectedItem?.toString() ?: "Groww")
            ))
            true
        }
    }

    fun showEditSip(parent: Component, db: DesktopDatabase, sip: DesktopSip, onSubmit: (Map<String, Any?>) -> Unit) {
        val form = makeFormGrid()
        val cmbRole = JComboBox(arrayOf("Core", "Satellite", "Emergency Corpus Build", "Insurance Shield", "Aggressor", "Debt", "Other")).apply {
            isEditable = true; selectedItem = sip.role
        }
        val txtCurSip = JTextField(sip.currentSip.toString())
        val cmbCurStatus = JComboBox(arrayOf("Not Paid", "Paid", "Skipped")).apply { selectedItem = sip.currentStatus }
        val txtNextSip = JTextField(sip.nextSip.toString())
        val cmbNextStatus = JComboBox(arrayOf("Not Paid", "Paid", "Skipped")).apply { selectedItem = sip.nextStatus }
        val accounts = (listOf("") + db.accounts.map { it.name }.filter { it.isNotBlank() }).toTypedArray()
        val cmbBank = JComboBox(accounts).apply { isEditable = true; selectedItem = sip.bankAccount }
        val cmbPlatform = JComboBox(arrayOf("Groww", "Kuvera", "Zerodha Coin", "MFCentral", "Other")).apply {
            isEditable = true; selectedItem = sip.platform
        }

        addRow(form, 0, "Fund Name", JLabel(sip.fundName).apply { foreground = ThemeColors.TEXT_PRIMARY })
        addRow(form, 1, "Role", cmbRole)
        addRow(form, 2, "Current SIP (₹)", txtCurSip)
        addRow(form, 3, "Current Status", cmbCurStatus)
        addRow(form, 4, "Next SIP (₹)", txtNextSip)
        addRow(form, 5, "Next Status", cmbNextStatus)
        addRow(form, 6, "Bank Account", cmbBank)
        addRow(form, 7, "Platform", cmbPlatform)

        showModernModal(parent, "Edit SIP", "Update SIP Tracer details for ${sip.fundName}", form, "Update SIP") {
            onSubmit(mapOf(
                "fundName" to sip.fundName,
                "role" to (cmbRole.selectedItem?.toString() ?: sip.role),
                "currentSip" to (txtCurSip.text.toDoubleOrNull() ?: sip.currentSip),
                "currentStatus" to (cmbCurStatus.selectedItem?.toString() ?: sip.currentStatus),
                "nextSip" to (txtNextSip.text.toDoubleOrNull() ?: sip.nextSip),
                "nextStatus" to (cmbNextStatus.selectedItem?.toString() ?: sip.nextStatus),
                "bankAccount" to (cmbBank.selectedItem?.toString() ?: sip.bankAccount),
                "platform" to (cmbPlatform.selectedItem?.toString() ?: sip.platform)
            ))
            true
        }
    }

    fun showAddCreditCard(parent: Component, onSubmit: (Map<String, Any?>) -> Unit) {
        val form = makeFormGrid()
        val txtName = JTextField()
        val txtBilled = JTextField("0")
        val txtUnbilled = JTextField("0")
        val txtDue = JTextField(todayIst())
        val cmbStatus = JComboBox(arrayOf("Unpaid", "Paid"))

        addRow(form, 0, "Card Name", txtName)
        addRow(form, 1, "Billed Amount (₹)", txtBilled)
        addRow(form, 2, "Unbilled Amount (₹)", txtUnbilled)
        addRow(form, 3, "Due Date (dd/MM/yyyy)", txtDue)
        addRow(form, 4, "Status", cmbStatus)

        showModernModal(parent, "Add Credit Card", "Add a new card to Credit Cards sheet", form, "Add Card") {
            onSubmit(mapOf(
                "cardName" to txtName.text.trim(),
                "billedAmount" to (txtBilled.text.toDoubleOrNull() ?: 0.0),
                "unbilledAmount" to (txtUnbilled.text.toDoubleOrNull() ?: 0.0),
                "dueDate" to txtDue.text.trim(),
                "status" to (cmbStatus.selectedItem?.toString() ?: "Unpaid")
            ))
            true
        }
    }

    fun showEditCreditCard(parent: Component, card: DesktopCreditCard, onSubmit: (Map<String, Any?>) -> Unit) {
        val form = makeFormGrid()
        val txtBilled = JTextField(card.billedAmount.toString())
        val txtDue = JTextField(card.formattedDueDate())

        addRow(form, 0, "Card Name", JLabel(card.cardName).apply { foreground = ThemeColors.TEXT_PRIMARY })
        addRow(form, 1, "Billed Amount (₹)", txtBilled)
        addRow(form, 2, "Due Date (dd/MM/yyyy)", txtDue)

        showModernModal(parent, "Edit Credit Card", "Update billed amount and due date", form, "Update Card") {
            onSubmit(mapOf(
                "cardName" to card.cardName,
                "billedAmount" to (txtBilled.text.toDoubleOrNull() ?: card.billedAmount),
                "dueDate" to txtDue.text.trim()
            ))
            true
        }
    }

    private data class ContribRow(val combo: JComboBox<String>, val pctField: JTextField, val rowPanel: JPanel)

    private fun showGoalForm(
        parent: Component,
        db: DesktopDatabase,
        existing: DesktopGoal?,
        onSubmit: (Map<String, Any?>) -> Unit
    ) {
        val isEdit = existing != null
        val form = makeFormGrid()
        val txtName = JTextField(existing?.name ?: "")
        val txtTarget = JTextField(existing?.targetAmount?.toString() ?: "")
        val txtCurrent = JTextField(existing?.currentAmount?.toString() ?: "0")

        val isInitiallyManual = existing == null || existing.contributionJson.isBlank() || existing.contributionJson.trim() == "{}"
        val cmbMode = JComboBox(arrayOf("Dynamic Asset Contributions", "Manual Tracking")).apply {
            selectedIndex = if (isInitiallyManual) 1 else 0
        }

        val accountNames = db.accounts.map { it.name }.filter { it.isNotBlank() }.distinct().toTypedArray()
        val mfNames = db.holdings.map { it.savingsType.ifBlank { it.subCategory }.ifBlank { it.category } }
            .filter { it.isNotBlank() }.distinct().ifEmpty {
                listOf("Mutual Fund", "Kuvera Surplus(Family)", "Family Mutual Fund", "Credit Mutual Fund", "Emergency Mutual Fund")
            }.toTypedArray()

        val accRows = mutableListOf<ContribRow>()
        val mfRows = mutableListOf<ContribRow>()

        val accListPanel = JPanel().apply { layout = BoxLayout(this, BoxLayout.Y_AXIS); isOpaque = false }
        val mfListPanel = JPanel().apply { layout = BoxLayout(this, BoxLayout.Y_AXIS); isOpaque = false }

        fun addContribRow(
            container: JPanel,
            rows: MutableList<ContribRow>,
            options: Array<String>,
            selectedVal: String? = null,
            pctVal: String = "50"
        ) {
            val rowPanel = JPanel(FlowLayout(FlowLayout.LEFT, 6, 3)).apply { isOpaque = false }
            val cmb = JComboBox(options).apply {
                preferredSize = Dimension(190, 30)
                background = Color(0x0F, 0x17, 0x2A)
                foreground = ThemeColors.TEXT_PRIMARY
                if (selectedVal != null) selectedItem = selectedVal
            }
            val pct = JTextField(pctVal).apply {
                preferredSize = Dimension(64, 30)
                background = Color(0x0F, 0x17, 0x2A)
                foreground = ThemeColors.TEXT_PRIMARY
            }
            val btnRm = FluidPillButton("", dangerAccent = true, icon = VectorIcon(IconKind.TRASH, 12) { ThemeColors.ROSE }).apply {
                preferredSize = Dimension(38, 30)
            }
            val holder = ContribRow(cmb, pct, rowPanel)
            btnRm.addActionListener {
                rows.remove(holder)
                container.remove(rowPanel)
                container.revalidate()
                container.repaint()
            }
            rowPanel.add(cmb)
            rowPanel.add(pct)
            rowPanel.add(JLabel("%").apply { foreground = ThemeColors.TEXT_SECONDARY })
            rowPanel.add(btnRm)
            rows.add(holder)
            container.add(rowPanel)
            container.revalidate()
            container.repaint()
        }

        // Pre-populate existing contributions when editing
        if (existing != null && !isInitiallyManual) {
            try {
                val obj = JsonParser.parseString(existing.contributionJson).asJsonObject
                if (obj.has("accounts") && obj.get("accounts").isJsonObject) {
                    obj.getAsJsonObject("accounts").entrySet().forEach { (k, v) ->
                        val pctStr = String.format(Locale.US, "%.0f", v.asDouble * 100.0)
                        addContribRow(accListPanel, accRows, accountNames, k, pctStr)
                    }
                }
                val mfKey = if (obj.has("mutual_funds")) "mutual_funds" else "mutualFunds"
                if (obj.has(mfKey) && obj.get(mfKey).isJsonArray) {
                    obj.getAsJsonArray(mfKey).forEach { el ->
                        val r = el.asJsonObject
                        val v = r.get("value")?.asString ?: ""
                        val p = (r.get("percentage")?.asDouble ?: 0.0) * 100.0
                        addContribRow(mfListPanel, mfRows, mfNames, v, String.format(Locale.US, "%.0f", p))
                    }
                }
            } catch (_: Exception) {}
        }

        val btnAddAcc = FluidPillButton("Account %", icon = VectorIcon(IconKind.PLUS, 12) { ThemeColors.TEXT_PRIMARY }).apply {
            addActionListener {
                if (accountNames.isNotEmpty()) addContribRow(accListPanel, accRows, accountNames)
            }
        }
        val btnAddMf = FluidPillButton("Mutual Fund %", icon = VectorIcon(IconKind.PLUS, 12) { ThemeColors.TEXT_PRIMARY }).apply {
            addActionListener {
                if (mfNames.isNotEmpty()) addContribRow(mfListPanel, mfRows, mfNames)
            }
        }

        val contribSection = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            isOpaque = false
            add(JPanel(FlowLayout(FlowLayout.LEFT, 6, 4)).apply {
                isOpaque = false
                add(JLabel("Linked Bank Accounts").apply { foreground = ThemeColors.MINT; font = Font("Segoe UI", Font.BOLD, 12) })
                add(btnAddAcc)
            })
            add(accListPanel)
            add(Box.createVerticalStrut(6))
            add(JPanel(FlowLayout(FlowLayout.LEFT, 6, 4)).apply {
                isOpaque = false
                add(JLabel("Linked Mutual Funds").apply { foreground = ThemeColors.SKY; font = Font("Segoe UI", Font.BOLD, 12) })
                add(btnAddMf)
            })
            add(mfListPanel)
        }

        fun updateModeVisibility() {
            val dynamic = cmbMode.selectedIndex == 0
            contribSection.isVisible = dynamic
            txtCurrent.isEnabled = !dynamic
        }
        cmbMode.addActionListener { updateModeVisibility() }
        updateModeVisibility()

        addRow(form, 0, "Goal Name", txtName)
        addRow(form, 1, "Target Amount (₹)", txtTarget)
        addRow(form, 2, "Tracking Mode", cmbMode)
        addRow(form, 3, "Manual Current (₹)", txtCurrent)

        val gbcContrib = GridBagConstraints().apply {
            gridx = 0; gridy = 4; gridwidth = 2; fill = GridBagConstraints.HORIZONTAL
            weightx = 1.0; insets = Insets(8, 4, 4, 4)
        }
        form.add(contribSection, gbcContrib)

        val title = if (isEdit) "Edit Financial Goal" else "Add Financial Goal"
        val sub = if (isEdit) "Update target or linked asset contributions" else "Link bank accounts & mutual funds or track manually"
        showModernModal(parent, title, sub, form, if (isEdit) "Update Goal" else "Add Goal") {
            val name = txtName.text.trim()
            if (name.isBlank()) {
                JOptionPane.showMessageDialog(parent, "Goal name is required.")
                return@showModernModal false
            }
            var contribJson = "{}"
            if (cmbMode.selectedIndex == 0) {
                val root = JsonObject()
                val accObj = JsonObject()
                accRows.forEach { r ->
                    val k = r.combo.selectedItem?.toString()?.trim() ?: ""
                    val p = r.pctField.text.trim().toDoubleOrNull() ?: 0.0
                    if (k.isNotBlank() && p > 0) accObj.addProperty(k, p / 100.0)
                }
                val mfArr = JsonArray()
                mfRows.forEach { r ->
                    val v = r.combo.selectedItem?.toString()?.trim() ?: ""
                    val p = r.pctField.text.trim().toDoubleOrNull() ?: 0.0
                    if (v.isNotBlank() && p > 0) {
                        mfArr.add(JsonObject().apply {
                            addProperty("column", "catgory")
                            addProperty("value", v)
                            addProperty("percentage", p / 100.0)
                        })
                    }
                }
                if (accObj.size() > 0) root.add("accounts", accObj)
                if (mfArr.size() > 0) root.add("mutual_funds", mfArr)
                contribJson = root.toString()
            }
            onSubmit(mapOf(
                "name" to name,
                "targetAmount" to (txtTarget.text.toDoubleOrNull() ?: 0.0),
                "currentAmount" to (txtCurrent.text.toDoubleOrNull() ?: 0.0),
                "contributionJson" to contribJson
            ))
            true
        }
    }

    fun showAddGoal(parent: Component, db: DesktopDatabase, onSubmit: (Map<String, Any?>) -> Unit) =
        showGoalForm(parent, db, null, onSubmit)

    fun showEditGoal(parent: Component, db: DesktopDatabase, goal: DesktopGoal, onSubmit: (Map<String, Any?>) -> Unit) =
        showGoalForm(parent, db, goal, onSubmit)

    fun showAddPolicy(parent: Component, onSubmit: (Map<String, Any?>) -> Unit) {
        val form = makeFormGrid()
        val txtNum = JTextField()
        val cmbSub = JComboBox(
            arrayOf(
                "LIC Policies",
                "Tata AIA Policy",
                "Health Insurance",
                "Term Insurance",
                "Brother LIC Policies",
                "Sister LIC Policies"
            )
        ).apply { isEditable = true }
        val txtBirth = JTextField("05/05/2000")
        val txtPrem = JTextField()
        val txtSum = JTextField("0")
        val txtDue = JTextField(todayIst())
        val txtLastPaid = JTextField(todayIst())
        val txtMaturity = JTextField()
        val txtNotes = JTextField()

        addRow(form, 0, "Policy Number", txtNum)
        addRow(form, 1, "Sub-Category / Provider", cmbSub)
        addRow(form, 2, "Birth Date (dd/MM/yyyy)", txtBirth)
        addRow(form, 3, "Premium Amount (₹)", txtPrem)
        addRow(form, 4, "Sum Assured (₹)", txtSum)
        addRow(form, 5, "Due Date (dd/MM/yyyy)", txtDue)
        addRow(form, 6, "Last Paid (dd/MM/yyyy)", txtLastPaid)
        addRow(form, 7, "Maturity Date (dd/MM/yyyy)", txtMaturity)
        addRow(form, 8, "Notes / Status", txtNotes)

        showModernModal(parent, "Add Insurance Policy", "Add policy to LIC AND TATA AIA sheet", form, "Add Policy") {
            val policyNum = txtNum.text.trim()
            if (policyNum.isEmpty()) {
                JOptionPane.showMessageDialog(parent, "Please enter a Policy Number.")
                return@showModernModal false
            }
            val prem = txtPrem.text.trim().toDoubleOrNull()
            if (prem == null || prem <= 0.0) {
                JOptionPane.showMessageDialog(parent, "Please enter a valid Premium Amount > 0.")
                return@showModernModal false
            }
            val dueStr = txtDue.text.trim()
            if (dueStr.isEmpty()) {
                JOptionPane.showMessageDialog(parent, "Please enter a Due Date.")
                return@showModernModal false
            }
            val matStr = txtMaturity.text.trim()
            val dDue = FinanceCoreMath.parseFlexibleDate(dueStr)
            val dMat = FinanceCoreMath.parseFlexibleDate(matStr)
            if (dDue != null && dMat != null && dDue.isAfter(dMat)) {
                JOptionPane.showMessageDialog(parent, "Due date cannot be after maturity date.")
                return@showModernModal false
            }
            val subCat = (cmbSub.selectedItem?.toString() ?: "LIC Policies").trim().ifEmpty { "LIC Policies" }
            val derivedCategory = when {
                subCat.contains("Brother", ignoreCase = true) -> "Brother Savings"
                subCat.contains("Sister", ignoreCase = true) -> "Sister Savings"
                subCat.contains("Insurance", ignoreCase = true) -> "Insurance"
                else -> "Savings"
            }
            onSubmit(mapOf(
                "policyNumber" to policyNum,
                "birthDate" to txtBirth.text.trim().ifEmpty { "05/05/2000" },
                "subCategory" to subCat,
                "category" to derivedCategory,
                "premiumAmount" to prem,
                "sumAssured" to (txtSum.text.trim().toDoubleOrNull() ?: 0.0),
                "dueDate" to dueStr,
                "lastPaid" to txtLastPaid.text.trim(),
                "lastDate" to matStr,
                "notes" to txtNotes.text.trim()
            ))
            true
        }
    }

    private fun computeNextPolicyDueDate(currentDue: String, maturity: String): String {
        val base = FinanceCoreMath.parseFlexibleDate(currentDue) ?: FinanceCoreMath.currentIstDate()
        val shifted = base.plusYears(1)
        val mat = FinanceCoreMath.parseFlexibleDate(maturity)
        val capped = if (mat != null && shifted.isAfter(mat)) mat else shifted
        return String.format(Locale.US, "%02d/%02d/%04d", capped.dayOfMonth, capped.monthValue, capped.year)
    }

    fun showEditPolicy(
        parent: Component,
        pol: DesktopInsurance,
        autoMarkPaid: Boolean = false,
        onSubmit: (Map<String, Any?>) -> Unit
    ) {
        val form = makeFormGrid()
        val isMatured = pol.isFullyPaidOrMatured()
        val origDue = pol.formattedDueDate()
        val origLastPaid = pol.formattedLastPaid()
        val calculatedDue = computeNextPolicyDueDate(origDue, pol.formattedLastDate())

        val headerText = "${pol.subCategory.ifBlank { "Insurance" }}  •  #${pol.policyNumber}  •  ₹${"%,.0f".format(pol.premiumAmount)}"
        addRow(form, 0, "Policy", JLabel(headerText).apply {
            font = Font("Segoe UI", Font.BOLD, 12)
            foreground = ThemeColors.CYAN
        })

        val chkMarkPaid = JCheckBox("Mark Paid Today (${todayIst()}) & shift Due Date +1 Year")
        chkMarkPaid.isOpaque = false
        chkMarkPaid.foreground = ThemeColors.MINT

        val txtLastPaid = JTextField(origLastPaid)
        val txtDue = JTextField(origDue)
        val txtRem = JTextField(pol.installmentsRemaining)

        fun syncMarkPaidState(checked: Boolean) {
            if (checked) {
                txtLastPaid.text = todayIst()
                txtDue.text = calculatedDue
                txtDue.isEditable = false
                txtDue.toolTipText = "Auto-shifted +1 year (capped at maturity ${pol.formattedLastDate().ifBlank { "N/A" }})"
            } else {
                txtLastPaid.text = origLastPaid
                txtDue.text = origDue
                txtDue.isEditable = true
                txtDue.toolTipText = null
            }
        }

        var rowIdx = 1
        if (isMatured) {
            addRow(form, rowIdx++, "Status", JLabel("Stopped / Fully Paid / Matured").apply {
                font = Font("Segoe UI", Font.BOLD, 12)
                foreground = ThemeColors.MINT
            })
        } else {
            addRow(form, rowIdx++, "Quick Action", chkMarkPaid)
            chkMarkPaid.addActionListener { syncMarkPaidState(chkMarkPaid.isSelected) }
        }

        addRow(form, rowIdx++, "Last Paid (dd/MM/yyyy)", txtLastPaid)
        addRow(form, rowIdx++, "Due Date (dd/MM/yyyy)", txtDue)
        if (pol.formattedLastDate().isNotBlank()) {
            addRow(form, rowIdx++, "Maturity Date", JLabel(pol.formattedLastDate()).apply { foreground = ThemeColors.TEXT_SECONDARY })
        }
        addRow(form, rowIdx, "Installments Remaining", txtRem)

        if (!isMatured && autoMarkPaid) {
            chkMarkPaid.isSelected = true
            syncMarkPaidState(true)
        }

        val title = if (!isMatured && autoMarkPaid) "Mark Policy Paid" else "Edit Insurance Policy"
        val sub = if (isMatured) "Matured / Stopped policy — manual date adjustments only"
            else "Matches Android: Mark Paid sets Last Paid=Today & shifts Due Date +1 yr (capped at maturity)"

        showModernModal(parent, title, sub, form, if (!isMatured && autoMarkPaid) "Mark Paid & Update" else "Update Policy") {
            val newDue = txtDue.text.trim()
            if (newDue.isEmpty()) {
                JOptionPane.showMessageDialog(parent, "Due date is required.")
                return@showModernModal false
            }
            var remOut = txtRem.text.trim()
            if (chkMarkPaid.isSelected && pol.formattedLastDate().isNotBlank()) {
                val matClean = pol.formattedLastDate()
                val dueClean = DesktopDateHelper.formatDisplayDate(newDue)
                if (dueClean == matClean || origDue == matClean) {
                    remOut = "0"
                }
            }
            onSubmit(mapOf(
                "policyNumber" to pol.policyNumber,
                "lastPaid" to txtLastPaid.text.trim(),
                "dueDate" to newDue,
                "installmentsRemaining" to remOut
            ))
            true
        }
    }
}
