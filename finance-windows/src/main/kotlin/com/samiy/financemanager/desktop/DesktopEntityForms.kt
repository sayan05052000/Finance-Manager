package com.samiy.financemanager.desktop

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.samiy.financemanager.core.FinanceCoreMath
import java.awt.*
import java.util.Locale
import javax.swing.*

/**
 * Modular entity CRUD dialogs (SIPs, Credit Cards, Financial Goals, and Insurance Policies),
 * split out from [DesktopForms] for maintainability and clean compilation units.
 */
object DesktopEntityForms {

    fun showAddSip(parent: Component, db: DesktopDatabase, onSubmit: (Map<String, Any?>) -> Unit) {
        val form = DesktopForms.makeFormGrid()
        val cmbFund = JComboBox<SelectOption>().also {
            DesktopUiHelpers.makeSearchable(it, DesktopUiHelpers.buildHoldingOptions(db), allowCustom = true)
        }
        val cmbRole = JComboBox<SelectOption>().also {
            DesktopUiHelpers.makeSearchable(
                it,
                DesktopUiHelpers.stringOptions("Core", "Satellite", "Emergency Corpus Build", "Insurance Shield", "Aggressor", "Debt", "Other"),
                allowCustom = true
            )
        }
        val txtAmt = JTextField()
        val cmbBank = JComboBox<SelectOption>().also {
            DesktopUiHelpers.makeSearchable(it, DesktopUiHelpers.buildAccountOptions(db, includeBlank = true, blankLabel = ""), allowCustom = true)
        }
        val cmbPlatform = JComboBox<SelectOption>().also {
            DesktopUiHelpers.makeSearchable(it, DesktopUiHelpers.stringOptions("Groww", "Kuvera", "Zerodha Coin", "MFCentral", "Other"), allowCustom = true)
        }

        DesktopForms.addRow(form, 0, "Fund Name", cmbFund)
        DesktopForms.addRow(form, 1, "Role", cmbRole)
        DesktopForms.addRow(form, 2, "SIP Amount (₹)", txtAmt)
        DesktopForms.addRow(form, 3, "Bank Account", cmbBank)
        DesktopForms.addRow(form, 4, "Platform", cmbPlatform)

        DesktopForms.showModernModal(parent, "Add SIP", "Add a new scheme to SIP Tracer", form, "Add SIP") {
            val fund = DesktopUiHelpers.optionKey(cmbFund)
            val amt = txtAmt.text.toDoubleOrNull() ?: 0.0
            onSubmit(mapOf(
                "fundName" to fund,
                "role" to DesktopUiHelpers.optionKey(cmbRole).ifBlank { "Core" },
                "currentSip" to amt,
                "nextSip" to amt,
                "bankAccount" to DesktopUiHelpers.optionKey(cmbBank),
                "platform" to DesktopUiHelpers.optionKey(cmbPlatform).ifBlank { "Groww" }
            ))
            true
        }
    }

    fun showEditSip(parent: Component, db: DesktopDatabase, sip: DesktopSip, onSubmit: (Map<String, Any?>) -> Unit) {
        val form = DesktopForms.makeFormGrid()
        val cmbRole = JComboBox<SelectOption>().also {
            DesktopUiHelpers.makeSearchable(
                it,
                DesktopUiHelpers.stringOptions("Core", "Satellite", "Emergency Corpus Build", "Insurance Shield", "Aggressor", "Debt", "Other"),
                initialKey = sip.role,
                allowCustom = true
            )
        }
        val txtCurSip = JTextField(sip.currentSip.toString())
        val cmbCurStatus = JComboBox<SelectOption>().also {
            DesktopUiHelpers.makeSearchable(it, DesktopUiHelpers.stringOptions("Not Paid", "Paid", "Skipped"), initialKey = sip.currentStatus)
        }
        val txtNextSip = JTextField(sip.nextSip.toString())
        val cmbNextStatus = JComboBox<SelectOption>().also {
            DesktopUiHelpers.makeSearchable(it, DesktopUiHelpers.stringOptions("Not Paid", "Paid", "Skipped"), initialKey = sip.nextStatus)
        }
        val cmbBank = JComboBox<SelectOption>().also {
            DesktopUiHelpers.makeSearchable(
                it,
                DesktopUiHelpers.buildAccountOptions(db, includeBlank = true, blankLabel = ""),
                initialKey = sip.bankAccount,
                allowCustom = true
            )
        }
        val cmbPlatform = JComboBox<SelectOption>().also {
            DesktopUiHelpers.makeSearchable(
                it,
                DesktopUiHelpers.stringOptions("Groww", "Kuvera", "Zerodha Coin", "MFCentral", "Other"),
                initialKey = sip.platform,
                allowCustom = true
            )
        }

        DesktopForms.addRow(form, 0, "Fund Name", JLabel(sip.fundName).apply { foreground = ThemeColors.TEXT_PRIMARY })
        DesktopForms.addRow(form, 1, "Role", cmbRole)
        DesktopForms.addRow(form, 2, "Current SIP (₹)", txtCurSip)
        DesktopForms.addRow(form, 3, "Current Status", cmbCurStatus)
        DesktopForms.addRow(form, 4, "Next SIP (₹)", txtNextSip)
        DesktopForms.addRow(form, 5, "Next Status", cmbNextStatus)
        DesktopForms.addRow(form, 6, "Bank Account", cmbBank)
        DesktopForms.addRow(form, 7, "Platform", cmbPlatform)

        DesktopForms.showModernModal(parent, "Edit SIP", "Update SIP Tracer details for ${sip.fundName}", form, "Update SIP") {
            onSubmit(mapOf(
                "fundName" to sip.fundName,
                "role" to DesktopUiHelpers.optionKey(cmbRole).ifBlank { sip.role },
                "currentSip" to (txtCurSip.text.toDoubleOrNull() ?: sip.currentSip),
                "currentStatus" to DesktopUiHelpers.optionKey(cmbCurStatus).ifBlank { sip.currentStatus },
                "nextSip" to (txtNextSip.text.toDoubleOrNull() ?: sip.nextSip),
                "nextStatus" to DesktopUiHelpers.optionKey(cmbNextStatus).ifBlank { sip.nextStatus },
                "bankAccount" to DesktopUiHelpers.optionKey(cmbBank).ifBlank { sip.bankAccount },
                "platform" to DesktopUiHelpers.optionKey(cmbPlatform).ifBlank { sip.platform }
            ))
            true
        }
    }

    fun showAddCreditCard(parent: Component, onSubmit: (Map<String, Any?>) -> Unit) {
        val form = DesktopForms.makeFormGrid()
        val txtName = JTextField()
        val txtBilled = JTextField("0")
        val txtUnbilled = JTextField("0")
        val txtDue = JTextField(DesktopForms.todayIst())
        val cmbStatus = JComboBox<SelectOption>().also {
            DesktopUiHelpers.makeSearchable(it, DesktopUiHelpers.stringOptions("Unpaid", "Paid"))
        }

        DesktopForms.addRow(form, 0, "Card Name", txtName)
        DesktopForms.addRow(form, 1, "Billed Amount (₹)", txtBilled)
        DesktopForms.addRow(form, 2, "Unbilled Amount (₹)", txtUnbilled)
        DesktopForms.addRow(form, 3, "Due Date (dd/MM/yyyy)", txtDue)
        DesktopForms.addRow(form, 4, "Status", cmbStatus)

        DesktopForms.showModernModal(parent, "Add Credit Card", "Add a new card to Credit Cards sheet", form, "Add Card") {
            onSubmit(mapOf(
                "cardName" to txtName.text.trim(),
                "billedAmount" to (txtBilled.text.toDoubleOrNull() ?: 0.0),
                "unbilledAmount" to (txtUnbilled.text.toDoubleOrNull() ?: 0.0),
                "dueDate" to txtDue.text.trim(),
                "status" to DesktopUiHelpers.optionKey(cmbStatus).ifBlank { "Unpaid" }
            ))
            true
        }
    }

    fun showEditCreditCard(parent: Component, card: DesktopCreditCard, onSubmit: (Map<String, Any?>) -> Unit) {
        val form = DesktopForms.makeFormGrid()
        val txtBilled = JTextField(card.billedAmount.toString())
        val txtDue = JTextField(card.formattedDueDate())

        DesktopForms.addRow(form, 0, "Card Name", JLabel(card.cardName).apply { foreground = ThemeColors.TEXT_PRIMARY })
        DesktopForms.addRow(form, 1, "Billed Amount (₹)", txtBilled)
        DesktopForms.addRow(form, 2, "Due Date (dd/MM/yyyy)", txtDue)

        DesktopForms.showModernModal(parent, "Edit Credit Card", "Update billed amount and due date", form, "Update Card") {
            onSubmit(mapOf(
                "cardName" to card.cardName,
                "billedAmount" to (txtBilled.text.toDoubleOrNull() ?: card.billedAmount),
                "dueDate" to txtDue.text.trim()
            ))
            true
        }
    }

    private data class ContribRow(val combo: JComboBox<SelectOption>, val pctField: JTextField, val rowPanel: JPanel)

    private fun showGoalForm(
        parent: Component,
        db: DesktopDatabase,
        existing: DesktopGoal?,
        onSubmit: (Map<String, Any?>) -> Unit
    ) {
        val isEdit = existing != null
        val form = DesktopForms.makeFormGrid()
        val txtName = JTextField(existing?.name ?: "")
        val txtTarget = JTextField(existing?.targetAmount?.toString() ?: "")
        val txtCurrent = JTextField(existing?.currentAmount?.toString() ?: "0")

        val isInitiallyManual = existing == null || existing.contributionJson.isBlank() || existing.contributionJson.trim() == "{}"
        val cmbMode = JComboBox<SelectOption>().also {
            DesktopUiHelpers.makeSearchable(
                it,
                DesktopUiHelpers.stringOptions("Dynamic Asset Contributions", "Manual Tracking"),
                initialKey = if (isInitiallyManual) "Manual Tracking" else "Dynamic Asset Contributions"
            )
        }

        val accountOptions = DesktopUiHelpers.buildAccountOptions(db)
        val mfOptions = DesktopUiHelpers.buildMfBucketOptions(db)

        val accRows = mutableListOf<ContribRow>()
        val mfRows = mutableListOf<ContribRow>()

        val accListPanel = JPanel().apply { layout = BoxLayout(this, BoxLayout.Y_AXIS); isOpaque = false }
        val mfListPanel = JPanel().apply { layout = BoxLayout(this, BoxLayout.Y_AXIS); isOpaque = false }

        fun addContribRow(
            container: JPanel,
            rows: MutableList<ContribRow>,
            options: List<SelectOption>,
            selectedKey: String? = null,
            pctVal: String = "50"
        ) {
            val rowPanel = JPanel(FlowLayout(FlowLayout.LEFT, 6, 3)).apply { isOpaque = false }
            val cmb = JComboBox<SelectOption>().apply {
                preferredSize = Dimension(235, 30)
                DesktopUiHelpers.makeSearchable(this, options, initialKey = selectedKey)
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

        if (existing != null && !isInitiallyManual) {
            try {
                val obj = JsonParser.parseString(existing.contributionJson).asJsonObject
                if (obj.has("accounts") && obj.get("accounts").isJsonObject) {
                    obj.getAsJsonObject("accounts").entrySet().forEach { (k, v) ->
                        val pctStr = String.format(Locale.US, "%.0f", v.asDouble * 100.0)
                        addContribRow(accListPanel, accRows, accountOptions, k, pctStr)
                    }
                }
                val mfKey = if (obj.has("mutual_funds")) "mutual_funds" else "mutualFunds"
                if (obj.has(mfKey) && obj.get(mfKey).isJsonArray) {
                    obj.getAsJsonArray(mfKey).forEach { el ->
                        val r = el.asJsonObject
                        val v = r.get("value")?.asString ?: ""
                        val p = (r.get("percentage")?.asDouble ?: 0.0) * 100.0
                        addContribRow(mfListPanel, mfRows, mfOptions, v, String.format(Locale.US, "%.0f", p))
                    }
                }
            } catch (_: Exception) {}
        }

        val btnAddAcc = FluidPillButton("Account %", icon = VectorIcon(IconKind.PLUS, 12) { ThemeColors.TEXT_PRIMARY }).apply {
            addActionListener {
                if (accountOptions.isNotEmpty()) addContribRow(accListPanel, accRows, accountOptions)
            }
        }
        val btnAddMf = FluidPillButton("Mutual Fund %", icon = VectorIcon(IconKind.PLUS, 12) { ThemeColors.TEXT_PRIMARY }).apply {
            addActionListener {
                if (mfOptions.isNotEmpty()) addContribRow(mfListPanel, mfRows, mfOptions)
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
            val dynamic = DesktopUiHelpers.optionKey(cmbMode) == "Dynamic Asset Contributions"
            contribSection.isVisible = dynamic
            txtCurrent.isEnabled = !dynamic
        }
        cmbMode.addActionListener { updateModeVisibility() }
        updateModeVisibility()

        DesktopForms.addRow(form, 0, "Goal Name", txtName)
        DesktopForms.addRow(form, 1, "Target Amount (₹)", txtTarget)
        DesktopForms.addRow(form, 2, "Tracking Mode", cmbMode)
        DesktopForms.addRow(form, 3, "Manual Current (₹)", txtCurrent)

        val gbcContrib = GridBagConstraints().apply {
            gridx = 0; gridy = 4; gridwidth = 2; fill = GridBagConstraints.HORIZONTAL
            weightx = 1.0; insets = Insets(8, 4, 4, 4)
        }
        form.add(contribSection, gbcContrib)

        val title = if (isEdit) "Edit Financial Goal" else "Add Financial Goal"
        val sub = if (isEdit) "Update target or linked asset contributions" else "Link bank accounts & mutual funds or track manually"
        DesktopForms.showModernModal(parent, title, sub, form, if (isEdit) "Update Goal" else "Add Goal") {
            val name = txtName.text.trim()
            if (name.isBlank()) {
                JOptionPane.showMessageDialog(parent, "Goal name is required.")
                return@showModernModal false
            }
            var contribJson = "{}"
            if (DesktopUiHelpers.optionKey(cmbMode) == "Dynamic Asset Contributions") {
                val root = JsonObject()
                val accObj = JsonObject()
                accRows.forEach { r ->
                    val k = DesktopUiHelpers.optionKey(r.combo)
                    val p = r.pctField.text.trim().toDoubleOrNull() ?: 0.0
                    if (k.isNotBlank() && p > 0) accObj.addProperty(k, p / 100.0)
                }
                val mfArr = JsonArray()
                mfRows.forEach { r ->
                    val v = DesktopUiHelpers.optionKey(r.combo)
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
        val form = DesktopForms.makeFormGrid()
        val txtNum = JTextField()
        val cmbSub = JComboBox<SelectOption>().also {
            DesktopUiHelpers.makeSearchable(
                it,
                DesktopUiHelpers.stringOptions(
                    "LIC Policies",
                    "Tata AIA Policy",
                    "Health Insurance",
                    "Term Insurance",
                    "Brother LIC Policies",
                    "Sister LIC Policies"
                ),
                allowCustom = true
            )
        }
        val txtBirth = JTextField("05/05/2000")
        val txtPrem = JTextField()
        val txtSum = JTextField("0")
        val txtDue = JTextField(DesktopForms.todayIst())
        val txtLastPaid = JTextField(DesktopForms.todayIst())
        val txtMaturity = JTextField()
        val txtNotes = JTextField()

        DesktopForms.addRow(form, 0, "Policy Number", txtNum)
        DesktopForms.addRow(form, 1, "Sub-Category / Provider", cmbSub)
        DesktopForms.addRow(form, 2, "Birth Date (dd/MM/yyyy)", txtBirth)
        DesktopForms.addRow(form, 3, "Premium Amount (₹)", txtPrem)
        DesktopForms.addRow(form, 4, "Sum Assured (₹)", txtSum)
        DesktopForms.addRow(form, 5, "Due Date (dd/MM/yyyy)", txtDue)
        DesktopForms.addRow(form, 6, "Last Paid (dd/MM/yyyy)", txtLastPaid)
        DesktopForms.addRow(form, 7, "Maturity Date (dd/MM/yyyy)", txtMaturity)
        DesktopForms.addRow(form, 8, "Notes / Status", txtNotes)

        DesktopForms.showModernModal(parent, "Add Insurance Policy", "Add policy to LIC AND TATA AIA sheet", form, "Add Policy") {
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
            val subCat = DesktopUiHelpers.optionKey(cmbSub).ifEmpty { "LIC Policies" }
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
        val form = DesktopForms.makeFormGrid()
        val isMatured = pol.isFullyPaidOrMatured()
        val origDue = pol.formattedDueDate()
        val origLastPaid = pol.formattedLastPaid()
        val calculatedDue = computeNextPolicyDueDate(origDue, pol.formattedLastDate())

        val headerText = "${pol.subCategory.ifBlank { "Insurance" }}  •  #${pol.policyNumber}  •  ₹${"%,.0f".format(pol.premiumAmount)}"
        DesktopForms.addRow(form, 0, "Policy", JLabel(headerText).apply {
            font = Font("Segoe UI", Font.BOLD, 12)
            foreground = ThemeColors.CYAN
        })

        val chkMarkPaid = JCheckBox("Mark Paid Today (${DesktopForms.todayIst()}) & shift Due Date +1 Year")
        chkMarkPaid.isOpaque = false
        chkMarkPaid.foreground = ThemeColors.MINT

        val txtLastPaid = JTextField(origLastPaid)
        val txtDue = JTextField(origDue)
        val txtRem = JTextField(pol.installmentsRemaining)

        fun syncMarkPaidState(checked: Boolean) {
            if (checked) {
                txtLastPaid.text = DesktopForms.todayIst()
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
            DesktopForms.addRow(form, rowIdx++, "Status", JLabel("Stopped / Fully Paid / Matured").apply {
                font = Font("Segoe UI", Font.BOLD, 12)
                foreground = ThemeColors.MINT
            })
        } else {
            DesktopForms.addRow(form, rowIdx++, "Quick Action", chkMarkPaid)
            chkMarkPaid.addActionListener { syncMarkPaidState(chkMarkPaid.isSelected) }
        }

        DesktopForms.addRow(form, rowIdx++, "Last Paid (dd/MM/yyyy)", txtLastPaid)
        DesktopForms.addRow(form, rowIdx++, "Due Date (dd/MM/yyyy)", txtDue)
        if (pol.formattedLastDate().isNotBlank()) {
            DesktopForms.addRow(form, rowIdx++, "Maturity Date", JLabel(pol.formattedLastDate()).apply { foreground = ThemeColors.TEXT_SECONDARY })
        }
        DesktopForms.addRow(form, rowIdx, "Installments Remaining", txtRem)

        if (!isMatured && autoMarkPaid) {
            chkMarkPaid.isSelected = true
            syncMarkPaidState(true)
        }

        val title = if (!isMatured && autoMarkPaid) "Mark Policy Paid" else "Edit Insurance Policy"
        val sub = if (isMatured) "Matured / Stopped policy — manual date adjustments only"
            else "Matches Android: Mark Paid sets Last Paid=Today & shifts Due Date +1 yr (capped at maturity)"

        DesktopForms.showModernModal(parent, title, sub, form, if (!isMatured && autoMarkPaid) "Mark Paid & Update" else "Update Policy") {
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
