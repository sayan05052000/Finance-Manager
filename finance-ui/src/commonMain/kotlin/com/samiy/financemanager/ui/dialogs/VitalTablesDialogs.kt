package com.samiy.financemanager.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.ui.components.AmountExpressionPreview
import com.samiy.financemanager.ui.components.CardTone
import com.samiy.financemanager.ui.components.ConfirmActionDialog
import com.samiy.financemanager.ui.components.GlassCard
import com.samiy.financemanager.ui.components.PickerOption
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.SearchablePickerField
import com.samiy.financemanager.ui.components.formatEditableNumber
import com.samiy.financemanager.ui.components.rememberAutoFocusRequester
import com.samiy.financemanager.ui.model.AccountDraft
import com.samiy.financemanager.ui.model.BudgetDraft
import com.samiy.financemanager.ui.model.CategoryDraft
import com.samiy.financemanager.ui.model.LoanDraft
import com.samiy.financemanager.ui.model.UiAccount
import com.samiy.financemanager.ui.model.UiCategoryGroup
import com.samiy.financemanager.ui.model.UiLoan
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryManagerDialog(
    categories: List<UiCategoryGroup>,
    onAddCategory: (CategoryDraft) -> Unit,
    onDeleteCategory: (categoryName: String, subCategory: String) -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val defaultCats = listOf("Essential", "Luxury", "Savings", "Travel", "Health", "Family", "Income")
    val catOptions = remember(categories) {
        (categories.map { it.name } + defaultCats)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .map { PickerOption(it, it) }
    }
    var categoryName by remember { mutableStateOf(categories.firstOrNull()?.name ?: "Essential") }
    var subCategory by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf<Pair<String, String>?>(null) }
    val subCatFocus = rememberAutoFocusRequester()
    val submitCategory = {
        val cat = categoryName.trim()
        val sub = subCategory.trim()
        if (cat.isNotEmpty() && sub.isNotEmpty()) {
            onAddCategory(CategoryDraft(cat, sub))
            subCategory = ""
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(1.dp, p.borderLuminous),
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(0.92f).navigationBarsPadding().imePadding()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Category Tables", color = p.accentCyan, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Structure matching Finance Report ('Category Name' → 'SubCategory')",
                    color = p.textMuted,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(10.dp))

                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SearchablePickerField(
                        label = "Category Name",
                        selectedKey = categoryName,
                        options = catOptions,
                        allowCustom = true,
                        onSelected = { categoryName = it }
                    )
                    ObsidianTextField(
                        label = "SubCategory",
                        value = subCategory,
                        onValueChange = { subCategory = it },
                        placeholder = "e.g. Groceries, Mutual Fund, Transit",
                        focusRequester = subCatFocus,
                        imeAction = ImeAction.Done,
                        onImeAction = submitCategory
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Button(
                            enabled = categoryName.isNotBlank() && subCategory.isNotBlank(),
                            onClick = submitCategory,
                            shape = RoundedCornerShape(100.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan)
                        ) {
                            Text("+ Add SubCategory", color = p.onAccent, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (categories.isEmpty()) {
                        Text(
                            "No categories configured yet. Add a Category & SubCategory above.",
                            color = p.textMuted,
                            fontSize = 12.sp
                        )
                    } else {
                        categories.forEach { group ->
                            GlassCard(tone = CardTone.NEUTRAL, contentPadding = 10.dp) {
                                Text(group.name, color = p.sky, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    group.subCategories.forEach { sub ->
                                        PillChip(
                                            label = "$sub  ×",
                                            textColor = p.textPrimary,
                                            containerColor = p.bgPill,
                                            onClick = { confirmDelete = group.name to sub }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Close", color = p.textSecondary) }
                }
            }
        }
    }
    confirmDelete?.let { (cat, sub) ->
        ConfirmActionDialog(
            title = "Delete Subcategory?",
            message = "Remove \"$sub\" from \"$cat\"?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = { onDeleteCategory(cat, sub) },
            onDismiss = { confirmDelete = null }
        )
    }
}

@Composable
fun AccountFormDialog(
    existing: UiAccount? = null,
    onSubmit: (AccountDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val isEdit = existing != null
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var balanceText by remember(existing) { mutableStateOf(formatEditableNumber(existing?.currentBalance ?: 0.0)) }
    val primaryFocus = rememberAutoFocusRequester(key = isEdit)
    val submitAccount = {
        if (name.isNotBlank()) {
            onSubmit(
                AccountDraft(
                    oldName = existing?.name,
                    name = name.trim(),
                    openingBalance = FinanceCoreMath.evaluateAmountExpression(balanceText) ?: 0.0
                )
            )
            onDismiss()
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(1.dp, p.borderLuminous),
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(0.92f).navigationBarsPadding().imePadding()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (isEdit) "Edit Bank Account" else "Add Bank Account",
                    color = p.mint,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Table structure: 'Account Opening Balance' (Accounts, Opening Balance)",
                    color = p.textMuted,
                    fontSize = 11.sp
                )
                ObsidianTextField("Account Name", name, { name = it }, placeholder = "e.g. HDFC SAVINGS, SBI", focusRequester = if (!isEdit) primaryFocus else null)
                ObsidianTextField(
                    label = if (isEdit) "Updated Balance (₹)" else "Opening Balance (₹)",
                    value = balanceText,
                    onValueChange = { balanceText = it },
                    keyboardType = KeyboardType.Text,
                    focusRequester = if (isEdit) primaryFocus else null,
                    imeAction = ImeAction.Done,
                    onImeAction = submitAccount
                )
                AmountExpressionPreview(text = balanceText) { balanceText = it }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = p.textSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = name.isNotBlank(),
                        onClick = submitAccount,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.mint)
                    ) {
                        Text(if (isEdit) "Save Account" else "Add Account", color = p.onColor(p.mint), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun LoanFormDialog(
    existing: UiLoan? = null,
    onSubmit: (LoanDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val isEdit = existing != null
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var balText by remember(existing) { mutableStateOf(formatEditableNumber(existing?.outstanding ?: 0.0)) }
    var rateText by remember(existing) { mutableStateOf(formatEditableNumber(existing?.interestRate ?: 0.0)) }
    var isDebt by remember(existing) { mutableStateOf(existing?.isDebt ?: true) }
    var errorMsg by remember(existing) { mutableStateOf<String?>(null) }
    val primaryFocus = rememberAutoFocusRequester(key = existing?.name ?: "new_loan")

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(1.dp, p.borderLuminous),
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(0.92f).navigationBarsPadding().imePadding()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (isEdit) "Edit Loan / Ledger" else "Add Loan / Receivable Ledger",
                    color = p.sky,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Table structure: 'Loans Opening Balance' & 'Current Loan OutStanding'",
                    color = p.textMuted,
                    fontSize = 11.sp
                )
                ObsidianTextField("Loan / Ledger Name", name, { name = it }, placeholder = "e.g. CREDIT CARD, PAYMENT, HOME LOAN", focusRequester = if (!isEdit) primaryFocus else null)
                ObsidianTextField(
                    label = if (isEdit) "Outstanding Amount (₹)" else "Opening Outstanding (₹)",
                    value = balText,
                    onValueChange = { balText = it },
                    keyboardType = KeyboardType.Text,
                    focusRequester = if (isEdit) primaryFocus else null
                )
                AmountExpressionPreview(text = balText) { balText = it }
                ObsidianTextField("Interest Rate (%)", rateText, { rateText = it; errorMsg = null }, keyboardType = KeyboardType.Decimal)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = isDebt,
                        onCheckedChange = { isDebt = it },
                        colors = CheckboxDefaults.colors(checkedColor = p.rose)
                    )
                    Text("Counts as loan debt (subtracts from net worth)", color = p.textPrimary, fontSize = 12.5.sp)
                }
                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, color = p.rose, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = p.textSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = name.isNotBlank(),
                        onClick = {
                            val cleanRate = rateText.trim().removeSuffix("%").trim()
                            val parsedRate = if (cleanRate.isEmpty()) 0.0 else cleanRate.toDoubleOrNull()
                            if (parsedRate == null || parsedRate < 0.0 || parsedRate > 100.0) {
                                errorMsg = "Enter a valid interest rate (0–100%)"
                                return@Button
                            }
                            onSubmit(
                                LoanDraft(
                                    oldName = existing?.name,
                                    name = name.trim(),
                                    openingBalance = FinanceCoreMath.evaluateAmountExpression(balText) ?: 0.0,
                                    interestRate = parsedRate,
                                    isDebt = isDebt
                                )
                            )
                            onDismiss()
                        },
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan)
                    ) {
                        Text(if (isEdit) "Save Loan" else "Add Loan", color = p.onAccent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetFormDialog(
    defaultYear: Int,
    defaultMonthNumber: Int,
    currentBudget: Double,
    currentCycleStartDay: Int = FinanceCoreMath.DEFAULT_CYCLE_START_DAY,
    allowCycleDayChange: Boolean = false,
    onSubmit: (BudgetDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val initStartDay = remember(currentCycleStartDay) { FinanceCoreMath.sanitizeCycleStartDay(currentCycleStartDay) }
    var cycleStartDayText by remember(initStartDay) { mutableStateOf(initStartDay.toString()) }
    val selectedStartDay = FinanceCoreMath.sanitizeCycleStartDay(cycleStartDayText.toIntOrNull() ?: initStartDay)

    val today = remember { FinanceCoreMath.currentIstDate() }
    val (curY, curM) = remember(selectedStartDay) { FinanceCoreMath.cycleForDate(today, selectedStartDay) }
    val initY = if (defaultYear > 1900) defaultYear else curY
    val initM = if (defaultMonthNumber in 1..12) defaultMonthNumber else curM

    var yearText by remember(initY) { mutableStateOf(initY.toString()) }
    var monthNumText by remember(initM) { mutableStateOf(initM.toString()) }
    var budgetText by remember(currentBudget) { mutableStateOf(formatEditableNumber(currentBudget)) }
    var errorMsg by remember(initY, initM) { mutableStateOf<String?>(null) }
    val budgetFocus = rememberAutoFocusRequester()

    val previewBounds = remember(yearText, monthNumText, selectedStartDay) {
        val yr = yearText.toIntOrNull() ?: curY
        val mo = (monthNumText.toIntOrNull() ?: curM).coerceIn(1, 12)
        FinanceCoreMath.cycleBounds(yr, mo, selectedStartDay)
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(1.dp, p.borderLuminous),
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(0.92f).navigationBarsPadding().imePadding()
        ) {
            Column(
                modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Set Cycle Budget", color = p.amber, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Table structure: 'Budget' (Year, Month, Month Number, BUDGET)",
                    color = p.textMuted,
                    fontSize = 11.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ObsidianTextField("Year", yearText, { yearText = it.filter { c -> c.isDigit() }.take(4) }, modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
                    ObsidianTextField("Month (1–12)", monthNumText, { monthNumText = it.filter { c -> c.isDigit() }.take(2) }, modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
                }
                ObsidianTextField("Cycle Budget Amount (₹)", budgetText, { budgetText = it }, keyboardType = KeyboardType.Text, focusRequester = budgetFocus)
                AmountExpressionPreview(text = budgetText) { budgetText = it }
                if (allowCycleDayChange) {
                    Text(
                        "Budget Cycle Start Day (1–28)",
                        color = p.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(1, 5, 6, 10, 15, 20, 25).forEach { dayOption ->
                            val active = selectedStartDay == dayOption
                            val chipLabel = if (dayOption == 1) "1st (Cal)" else FinanceCoreMath.ordinalDay(dayOption)
                            PillChip(
                                label = chipLabel,
                                textColor = if (active) p.amber else p.textSecondary,
                                containerColor = if (active) p.amberBg else p.bgPill,
                                borderColor = if (active) p.amber else p.border,
                                onClick = {
                                    cycleStartDayText = dayOption.toString()
                                    val (newY, newM) = FinanceCoreMath.cycleForDate(today, dayOption)
                                    yearText = newY.toString()
                                    monthNumText = newM.toString()
                                }
                            )
                        }
                    }
                    ObsidianTextField(
                        label = "Custom Start Day (1–28)",
                        value = cycleStartDayText,
                        onValueChange = { raw ->
                            val digits = raw.filter { c -> c.isDigit() }.take(2)
                            cycleStartDayText = digits
                            digits.toIntOrNull()?.takeIf { it in 1..28 }?.let { d ->
                                val (newY, newM) = FinanceCoreMath.cycleForDate(today, d)
                                yearText = newY.toString()
                                monthNumText = newM.toString()
                            }
                        },
                        keyboardType = KeyboardType.Number
                    )
                    Text(
                        "Window: ${FinanceCoreMath.formatCycleWindowLabel(selectedStartDay)} • ${FinanceCoreMath.formatDisplayDate(previewBounds.first.toString())} to ${FinanceCoreMath.formatDisplayDate(previewBounds.second.toString())}",
                        color = p.accentCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, color = p.rose, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = p.textSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = (FinanceCoreMath.evaluateAmountExpression(budgetText) ?: -1.0) >= 0.0,
                        onClick = {
                            val yr = yearText.toIntOrNull()
                            if (yr == null || yr !in 1900..2100) {
                                errorMsg = "Enter a valid year (1900–2100)"
                                return@Button
                            }
                            val mo = monthNumText.toIntOrNull()
                            if (mo == null || mo !in 1..12) {
                                errorMsg = "Enter a valid month (1–12)"
                                return@Button
                            }
                            val moName = Month.of(mo).getDisplayName(TextStyle.FULL, Locale.US)
                            val amt = FinanceCoreMath.evaluateAmountExpression(budgetText) ?: 0.0
                            onSubmit(
                                BudgetDraft(
                                    year = yr,
                                    monthNumber = mo,
                                    monthName = moName,
                                    budget = amt,
                                    cycleStartDay = if (allowCycleDayChange) selectedStartDay else null
                                )
                            )
                            onDismiss()
                        },
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.amber)
                    ) {
                        Text("Save Budget", color = p.onColor(p.amber), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
