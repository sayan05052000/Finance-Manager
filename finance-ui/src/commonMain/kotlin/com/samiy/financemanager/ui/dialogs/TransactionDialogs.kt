package com.samiy.financemanager.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.ui.components.ObsidianDateField
import com.samiy.financemanager.ui.components.PickerOption
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.SearchablePickerField
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.components.formatEditableNumber
import com.samiy.financemanager.ui.components.formatLedgerNumber
import com.samiy.financemanager.ui.components.isMobileTouchPlatform
import com.samiy.financemanager.ui.components.optionalFocusRequester
import com.samiy.financemanager.ui.components.rememberAutoFocusRequester
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.TxDraft
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiTransaction
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import kotlinx.coroutines.awaitCancellation
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

@Composable
internal fun ObsidianTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    focusRequester: FocusRequester? = null,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
    trailingIcon: (@Composable (() -> Unit))? = null,
    onFocusChanged: ((Boolean) -> Unit)? = null
) {
    val p = FinMngrThemeTokens.palette
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 11.5.sp) },
        placeholder = if (placeholder.isNotEmpty()) { { Text(placeholder, color = p.textMuted, fontSize = 12.sp) } } else null,
        trailingIcon = trailingIcon,
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = KeyboardActions(
            onDone = { onImeAction?.invoke() },
            onGo = { onImeAction?.invoke() },
            onSearch = { onImeAction?.invoke() }
        ),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = p.accentCyan,
            unfocusedBorderColor = p.border,
            focusedContainerColor = p.bgCardSecondary,
            unfocusedContainerColor = p.bgCardSecondary,
            focusedTextColor = p.textPrimary,
            unfocusedTextColor = p.textPrimary,
            focusedLabelColor = p.accentCyan,
            unfocusedLabelColor = p.textSecondary
        ),
    modifier = modifier
        .fillMaxWidth()
        .optionalFocusRequester(focusRequester)
        .let { m -> if (onFocusChanged != null) m.onFocusChanged { onFocusChanged(it.isFocused) } else m }
    )
}

@Composable
internal fun ObsidianTextField(
    label: String,
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    focusRequester: FocusRequester? = null,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
    trailingIcon: (@Composable (() -> Unit))? = null,
    onFocusChanged: ((Boolean) -> Unit)? = null
) {
    val p = FinMngrThemeTokens.palette
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 11.5.sp) },
        placeholder = if (placeholder.isNotEmpty()) { { Text(placeholder, color = p.textMuted, fontSize = 12.sp) } } else null,
        trailingIcon = trailingIcon,
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = KeyboardActions(
            onDone = { onImeAction?.invoke() },
            onGo = { onImeAction?.invoke() },
            onSearch = { onImeAction?.invoke() }
        ),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = p.accentCyan,
            unfocusedBorderColor = p.border,
            focusedContainerColor = p.bgCardSecondary,
            unfocusedContainerColor = p.bgCardSecondary,
            focusedTextColor = p.textPrimary,
            unfocusedTextColor = p.textPrimary,
            focusedLabelColor = p.accentCyan,
            unfocusedLabelColor = p.textSecondary
        ),
        modifier = modifier
            .fillMaxWidth()
            .optionalFocusRequester(focusRequester)
            .let { m -> if (onFocusChanged != null) m.onFocusChanged { onFocusChanged(it.isFocused) } else m }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionFormDialog(
    snapshot: UiDatabaseSnapshot,
    existing: UiTransaction?,
    privacyMasked: Boolean,
    duplicateFrom: UiTransaction? = null,
    initialDraft: TxDraft? = null,
    initialFormTitle: String? = null,
    initialAccount: String = "",
    initialLoan: String = "",
    initialTaggedCard: String = "",
    allowVitalTableManagement: Boolean = false,
    onOpenCategories: () -> Unit = {},
    onOpenAddAccount: () -> Unit = {},
    onOpenAddLoan: () -> Unit = {},
    onOpenChatAssistant: (() -> Unit)? = null,
    onSubmit: (TxDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val isEdit = existing != null
    val template = existing ?: duplicateFrom
    val today = FinanceCoreMath.todayIstString()
    val yesterday = remember {
        FinanceCoreMath.currentIstDate().minusDays(1)
            .format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US))
    }
    val cycleStartDay = FinanceCoreMath.sanitizeCycleStartDay(snapshot.currentCycle.cycleStartDay)
    val defaultCycle = FinanceCoreMath.cycleForDate(FinanceCoreMath.currentIstDate(), cycleStartDay)

    var dateText by remember { mutableStateOf(existing?.formattedDate?.ifBlank { today } ?: initialDraft?.date?.ifBlank { today } ?: today) }
    var txType by remember {
        val raw = initialDraft?.type?.ifBlank { "Expense" } ?: template?.type?.ifBlank { "Expense" } ?: "Expense"
        mutableStateOf(if (raw.equals("Transfer", true)) "Do not Consider" else raw)
    }
    var debitValue by remember {
        val initial = when {
            initialDraft != null -> when {
                initialDraft.debitWithoutSign > 0 -> formatEditableNumber(initialDraft.debitWithoutSign)
                initialDraft.debit != 0.0 -> formatEditableNumber(abs(initialDraft.debit))
                else -> ""
            }
            template == null -> ""
            template.debitWithoutSign > 0 -> formatEditableNumber(template.debitWithoutSign)
            template.debit != 0.0 -> formatEditableNumber(abs(template.debit))
            else -> ""
        }
        mutableStateOf(TextFieldValue(initial, TextRange(initial.length)))
    }
    var creditValue by remember {
        val initial = when {
            initialDraft != null && initialDraft.credit > 0 -> formatEditableNumber(initialDraft.credit)
            template != null && template.credit > 0 -> formatEditableNumber(template.credit)
            else -> ""
        }
        mutableStateOf(TextFieldValue(initial, TextRange(initial.length)))
    }
    var targetBalanceValue by remember {
        mutableStateOf(TextFieldValue("", TextRange(0)))
    }
    var subCategory by remember {
        mutableStateOf(
            initialDraft?.subCategory?.ifBlank { null }
                ?: template?.subCategory
                ?: snapshot.allSubCategories.firstOrNull().orEmpty()
        )
    }
    var account by remember { mutableStateOf(initialDraft?.account ?: template?.account ?: initialAccount) }
    var loan by remember {
        mutableStateOf(
            initialDraft?.loans ?: template?.loans ?: initialLoan.ifBlank {
                if (initialTaggedCard.isNotBlank()) "CREDIT CARD" else ""
            }
        )
    }
    var destinationAccount by remember { mutableStateOf(initialDraft?.destinationAccount ?: template?.destinationAccount.orEmpty()) }
    var destinationLoan by remember { mutableStateOf(initialDraft?.destinationLoans ?: template?.destinationLoans.orEmpty()) }
    var destinationTaggedCard by remember { mutableStateOf(initialDraft?.destinationTaggedCreditCard ?: template?.destinationTaggedCreditCard.orEmpty()) }
    var destinationOffsetUnbilled by remember { mutableStateOf(initialDraft?.destinationIsEffectingUnbilled ?: template?.destinationIsEffectingUnbilled ?: true) }
    var taggedCard by remember {
        mutableStateOf(
            FinanceCoreMath.resolveTaggedCreditCard(
                initialDraft?.loans ?: template?.loans ?: loan,
                initialDraft?.taggedCreditCard ?: template?.taggedCreditCard ?: initialTaggedCard
            )
        )
    }
    var offsetUnbilled by remember { mutableStateOf(initialDraft?.isEffectingUnbilled ?: template?.isEffectingUnbilled ?: true) }
    var description by remember { mutableStateOf(initialDraft?.description ?: template?.description ?: "") }
    var yearText by remember { mutableStateOf((existing?.year?.takeIf { it > 0 } ?: initialDraft?.year?.takeIf { it > 0 } ?: defaultCycle.first).toString()) }
    var monthText by remember { mutableStateOf((existing?.month?.takeIf { it > 0 } ?: initialDraft?.month?.takeIf { it > 0 } ?: defaultCycle.second).toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var sourceMode by remember {
        mutableStateOf(if (loan.isNotBlank() && account.isBlank()) "loan" else "account")
    }
    var destMode by remember {
        mutableStateOf(if (destinationLoan.isNotBlank() && destinationAccount.isBlank()) "loan" else "account")
    }
    var showDestination by remember {
        mutableStateOf(
            destinationAccount.isNotBlank() || destinationLoan.isNotBlank() || txType.equals("Do not Consider", true)
        )
    }
    var showCycleOverride by remember { mutableStateOf(false) }
    var showTargetBalance by remember { mutableStateOf(false) }
    var useTargetOnSubmit by remember { mutableStateOf(false) }
    var activeAmountField by remember(txType) {
        mutableStateOf(if (txType.equals("Income", true)) "credit" else "debit")
    }
    var debitFocused by remember { mutableStateOf(!txType.equals("Income", true)) }
    var creditFocused by remember { mutableStateOf(txType.equals("Income", true)) }
    var targetFocused by remember { mutableStateOf(false) }
    var showDesktopCalcPad by remember { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current

    val amountFocusKey = if (txType.equals("Income", true)) "income_amt" else "debit_amt"
    val amountFocus = rememberAutoFocusRequester(key = amountFocusKey)
    val targetFocus = remember { FocusRequester() }
    val notesFocus = remember { FocusRequester() }
    val updateTargetBalanceValue: (TextFieldValue) -> Unit = { next ->
        targetBalanceValue = next
        useTargetOnSubmit = next.text.isNotBlank()
    }
    val updateDebitValue: (TextFieldValue) -> Unit = { next ->
        debitValue = next
        useTargetOnSubmit = false
        val d = FinanceCoreMath.evaluateAmountExpression(next.text) ?: 0.0
        if (d > 0) offsetUnbilled = true
    }
    val updateCreditValue: (TextFieldValue) -> Unit = { next ->
        creditValue = next
        useTargetOnSubmit = false
        val c = FinanceCoreMath.evaluateAmountExpression(next.text) ?: 0.0
        val d = FinanceCoreMath.evaluateAmountExpression(debitValue.text) ?: 0.0
        if (c > 0 && d <= 0) offsetUnbilled = false
    }

    val historicalNotes = remember(snapshot.transactions) {
        snapshot.transactions
            .filter { it.description.isNotBlank() && it.subCategory.isNotBlank() }
            .take(150)
            .associate { it.description to it.subCategory }
    }
    val topSubCategories = remember(snapshot.transactions, snapshot.allSubCategories) {
        val freq = LinkedHashMap<String, Int>()
        snapshot.transactions.take(300).forEach { tx ->
            val sc = tx.subCategory.trim()
            if (sc.isNotEmpty()) freq[sc] = (freq[sc] ?: 0) + 1
        }
        val ranked = freq.entries.sortedByDescending { it.value }.map { it.key }.take(6)
        ranked.ifEmpty { snapshot.allSubCategories.take(6) }
    }
    val topBankSources = remember(snapshot.transactions, snapshot.accounts) {
        val available = snapshot.accounts.map { it.name }.toHashSet()
        val freq = LinkedHashMap<String, Int>()
        snapshot.transactions.take(300).forEach { tx ->
            val a = tx.account.trim()
            if (a.isNotEmpty() && a in available) freq[a] = (freq[a] ?: 0) + 1
        }
        val ranked = freq.entries.sortedByDescending { it.value }.map { it.key }.take(4)
        ranked.ifEmpty { snapshot.accounts.map { it.name }.take(4) }
    }
    val topLoanSources = remember(snapshot.transactions, snapshot.loans) {
        val available = snapshot.loans.map { it.name }.toHashSet()
        val freq = LinkedHashMap<String, Int>()
        snapshot.transactions.take(300).forEach { tx ->
            val l = tx.loans.trim()
            if (l.isNotEmpty() && l in available) freq[l] = (freq[l] ?: 0) + 1
        }
        val ranked = freq.entries.sortedByDescending { it.value }.map { it.key }.take(4)
        ranked.ifEmpty { snapshot.loans.map { it.name }.take(4) }
    }
    val suggestedSubCat = remember(description, snapshot.allSubCategories, subCategory) {
        FinanceCoreMath.suggestSubCategory(description, snapshot.allSubCategories, historicalNotes)
            ?.takeIf { !it.equals(subCategory, ignoreCase = true) }
    }

    val subCatOpts = remember(snapshot.allSubCategories) {
        snapshot.allSubCategories.map { PickerOption(it, it) }
    }
    val accOpts = remember(snapshot.accounts, privacyMasked) {
        listOf(PickerOption("", "(None)")) + snapshot.accounts.map {
            PickerOption(it.name, "${it.name} (${FinMngrFormat.formatInr(it.currentBalance, privacyMasked, 0)})")
        }
    }
    val loanOpts = remember(snapshot.loans, privacyMasked) {
        listOf(PickerOption("", "(None)")) + snapshot.loans.map {
            PickerOption(it.name, "${it.name} (${FinMngrFormat.formatInr(it.outstanding, privacyMasked, 0)})")
        }
    }
    val cardOpts = remember(snapshot.creditCards, privacyMasked) {
        listOf(PickerOption("", "(None)")) + snapshot.creditCards.map {
            PickerOption(it.cardName, "${it.cardName} (Billed: ${FinMngrFormat.formatCompactInr(it.billedAmount, privacyMasked)} / Unbilled: ${FinMngrFormat.formatCompactInr(it.unbilledAmount, privacyMasked)})")
        }
    }

    val selectedSourceBalance: Double? = when {
        account.isNotBlank() -> snapshot.accounts.firstOrNull { it.name.equals(account, ignoreCase = true) }?.currentBalance
        loan.isNotBlank() -> snapshot.loans.firstOrNull { it.name.equals(loan, ignoreCase = true) }?.outstanding
        else -> null
    }

    LaunchedEffect(showTargetBalance) {
        if (showTargetBalance) {
            runCatching { targetFocus.requestFocus() }
        }
    }

    LaunchedEffect(showTargetBalance, useTargetOnSubmit, targetBalanceValue.text, selectedSourceBalance, txType) {
        if (showTargetBalance && useTargetOnSubmit && targetBalanceValue.text.isNotBlank() && selectedSourceBalance != null) {
            runCatching {
                FinanceCoreMath.resolveTargetBalanceForType(txType, targetBalanceValue.text, selectedSourceBalance)
            }.onSuccess { (dVal, cVal) ->
                val dStr = formatLedgerNumber(dVal)
                val cStr = formatLedgerNumber(cVal)
                debitValue = TextFieldValue(dStr, TextRange(dStr.length))
                creditValue = TextFieldValue(cStr, TextRange(cStr.length))
                if (dVal > 0 && cVal <= 0) offsetUnbilled = true
                else if (cVal > 0 && dVal <= 0) offsetUnbilled = false
            }
        }
    }

    val submitTxForm: () -> Unit = submit@{
        if (dateText.isBlank() || FinanceCoreMath.parseFlexibleDate(dateText.trim()) == null) {
            errorMsg = "Enter a valid date (dd/MM/yyyy)"
            return@submit
        }
        if ((account.isBlank() && loan.isBlank()) || (account.isNotBlank() && loan.isNotBlank())) {
            errorMsg = "Select exactly one source: Bank Account or Loan"
            return@submit
        }
        if (destinationAccount.isNotBlank() && destinationLoan.isNotBlank()) {
            errorMsg = "Select either a destination Bank Account or Loan, not both"
            return@submit
        }
        val amounts = if (showTargetBalance && useTargetOnSubmit && targetBalanceValue.text.isNotBlank()) {
            val currentBal = selectedSourceBalance
            if (currentBal == null) {
                errorMsg = "Selected Bank Account or Loan not found"
                return@submit
            }
            try {
                FinanceCoreMath.resolveTargetBalanceForType(txType, targetBalanceValue.text, currentBal)
            } catch (ex: IllegalArgumentException) {
                errorMsg = ex.message ?: "Invalid target balance"
                return@submit
            }
        } else {
            try {
                FinanceCoreMath.resolveTransactionAmounts(txType, debitValue.text, creditValue.text)
            } catch (ex: IllegalArgumentException) {
                errorMsg = ex.message ?: "Invalid amount"
                return@submit
            }
        }
        val dVal = amounts.first
        val cVal = amounts.second
        val netVal = cVal - dVal
        val resolvedTaggedCard = FinanceCoreMath.resolveTaggedCreditCard(loan, taggedCard)
        onSubmit(
            TxDraft(
                existingId = existing?.id ?: 0L,
                existingSyncId = existing?.syncId.orEmpty(),
                date = dateText.trim(),
                type = txType,
                subCategory = subCategory.ifBlank { "General" },
                account = account,
                loans = loan,
                destinationAccount = destinationAccount,
                destinationLoans = destinationLoan,
                destinationTaggedCreditCard = destinationTaggedCard,
                destinationIsEffectingUnbilled = destinationOffsetUnbilled,
                credit = cVal,
                debitWithoutSign = dVal,
                debit = dVal * -1,
                net = netVal,
                description = description.trim(),
                year = yearText.toIntOrNull() ?: defaultCycle.first,
                month = (monthText.toIntOrNull() ?: defaultCycle.second).coerceIn(1, 12),
                taggedCreditCard = resolvedTaggedCard,
                isEffectingUnbilled = offsetUnbilled,
                ccOffsetTarget = if (offsetUnbilled) "unbilled" else "billed"
            )
        )
        onDismiss()
    }

    val amountInputFocused = debitFocused || creditFocused || targetFocused
    val showMobileCalcDock = isMobileTouchPlatform && amountInputFocused
    val targetField = when {
        targetFocused -> "target"
        txType.equals("Income", true) -> "credit"
        txType.equals("Expense", true) -> "debit"
        else -> activeAmountField
    }
    val activeFieldValue = when (targetField) {
        "credit" -> creditValue
        "target" -> targetBalanceValue
        else -> debitValue
    }
    val updateActiveFieldValue = when (targetField) {
        "credit" -> updateCreditValue
        "target" -> updateTargetBalanceValue
        else -> updateDebitValue
    }
    val activeTargetLabel = when (targetField) {
        "credit" -> "Credit"
        "target" -> "Target Bal"
        else -> "Debit"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onDismiss
                )
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = if (showMobileCalcDock) Arrangement.Bottom else Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = if (showMobileCalcDock) {
                        Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)
                    } else {
                        Modifier.fillMaxWidth()
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = p.bgCard,
                        border = BorderStroke(1.dp, p.borderLuminous),
                        modifier = Modifier
                            .widthIn(max = 540.dp)
                            .fillMaxWidth(if (showMobileCalcDock) 1f else if (isMobileTouchPlatform) 0.96f else 0.92f)
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                                onClick = {}
                            )
                            .onPreviewKeyEvent { ev ->
                                if (ev.type == KeyEventType.KeyDown &&
                                    (ev.isCtrlPressed || ev.isMetaPressed) &&
                                    ev.key == Key.Enter
                                ) {
                                    submitTxForm()
                                    true
                                } else false
                            }
                    ) {
                        Column(modifier = Modifier.padding(if (isMobileTouchPlatform) 14.dp else 18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            initialFormTitle ?: when {
                                isEdit -> "Edit Transaction"
                                duplicateFrom != null -> "Repeat Transaction"
                                initialDraft != null -> "Review Chat Transaction"
                                else -> "Log Transaction"
                            },
                            color = p.accentCyan,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text("${FinanceCoreMath.formatCycleWindowLabel(cycleStartDay)} IST billing cycle • Optimistic instant save", color = p.textMuted, fontSize = 11.sp)
                    }
                    if (!isEdit && onOpenChatAssistant != null) {
                        PillChip(
                            label = "Chat Log",
                            textColor = p.mint,
                            containerColor = p.greenBg,
                            borderColor = p.mint.copy(alpha = 0.45f),
                            onClick = onOpenChatAssistant
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Expense", "Income", "Do not Consider").forEach { t ->
                            val active = txType.equals(t, true)
                            PillChip(
                                label = if (t == "Do not Consider") "Transfer / DNC" else t,
                                textColor = if (active) p.accentCyan else p.textSecondary,
                                containerColor = if (active) p.accentBg else p.bgPill,
                                borderColor = if (active) p.accentCyan else p.border,
                                onClick = {
                                    txType = t
                                    if (t == "Do not Consider") showDestination = true
                                    if (t == "Income" && taggedCard.isNotBlank()) {
                                        offsetUnbilled = false
                                    } else if (t == "Expense" && taggedCard.isNotBlank()) {
                                        offsetUnbilled = true
                                    }
                                    if (showTargetBalance && targetBalanceValue.text.isNotBlank()) {
                                        useTargetOnSubmit = true
                                    }
                                    if (!targetFocused) {
                                        debitFocused = !t.equals("Income", true)
                                        creditFocused = t.equals("Income", true)
                                    }
                                }
                            )
                        }
                        PillChip(
                            label = if (showTargetBalance) "Target Bal ▲" else "Target Bal ▾",
                            textColor = if (showTargetBalance) p.mint else p.textSecondary,
                            containerColor = if (showTargetBalance) p.greenBg else p.bgPill,
                            borderColor = if (showTargetBalance) p.mint else p.border,
                            onClick = {
                                val next = !showTargetBalance
                                showTargetBalance = next
                                if (!next) {
                                    targetFocused = false
                                    useTargetOnSubmit = false
                                    runCatching { amountFocus.requestFocus() }
                                } else if (targetBalanceValue.text.isNotBlank()) {
                                    useTargetOnSubmit = true
                                }
                            }
                        )
                    }

                    @OptIn(ExperimentalComposeUiApi::class)
                    InterceptPlatformTextInput(
                        interceptor = { request, nextHandler ->
                            if (isMobileTouchPlatform) {
                                awaitCancellation()
                            } else {
                                nextHandler.startInputMethod(request)
                            }
                        }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (txType.equals("Expense", true) || txType.equals("Do not Consider", true)) {
                                ObsidianTextField(
                                    label = "Debit Amount (₹)",
                                    value = debitValue,
                                    onValueChange = updateDebitValue,
                                    placeholder = "e.g. 450, 1000+18%, (450+150)/2",
                                    keyboardType = KeyboardType.Text,
                                    focusRequester = amountFocus,
                                    onFocusChanged = { focused ->
                                        debitFocused = focused
                                        if (focused) {
                                            activeAmountField = "debit"
                                            if (isMobileTouchPlatform) keyboardController?.hide()
                                        }
                                    },
                                    trailingIcon = if (!isMobileTouchPlatform) {
                                        {
                                            IconButton(
                                                onClick = {
                                                    activeAmountField = "debit"
                                                    showDesktopCalcPad = !(showDesktopCalcPad && activeAmountField == "debit")
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Calculate,
                                                    contentDescription = "Calculator pad",
                                                    tint = if (showDesktopCalcPad && activeAmountField == "debit") p.accentCyan else p.textSecondary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    } else null
                                )
                                AmountExpressionPreview(
                                    text = debitValue.text,
                                    onApply = { applied ->
                                        updateDebitValue(TextFieldValue(applied, TextRange(applied.length)))
                                    }
                                )
                            }
                            if (txType.equals("Income", true) || txType.equals("Do not Consider", true)) {
                                ObsidianTextField(
                                    label = "Credit Amount (₹)",
                                    value = creditValue,
                                    onValueChange = updateCreditValue,
                                    placeholder = "e.g. 5000 or 5000-10%",
                                    keyboardType = KeyboardType.Text,
                                    focusRequester = if (txType.equals("Income", true)) amountFocus else null,
                                    onFocusChanged = { focused ->
                                        creditFocused = focused
                                        if (focused) {
                                            activeAmountField = "credit"
                                            if (isMobileTouchPlatform) keyboardController?.hide()
                                        }
                                    },
                                    trailingIcon = if (!isMobileTouchPlatform) {
                                        {
                                            IconButton(
                                                onClick = {
                                                    activeAmountField = "credit"
                                                    showDesktopCalcPad = !(showDesktopCalcPad && activeAmountField == "credit")
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Calculate,
                                                    contentDescription = "Calculator pad",
                                                    tint = if (showDesktopCalcPad && activeAmountField == "credit") p.accentCyan else p.textSecondary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    } else null
                                )
                                AmountExpressionPreview(
                                    text = creditValue.text,
                                    onApply = { applied ->
                                        updateCreditValue(TextFieldValue(applied, TextRange(applied.length)))
                                    }
                                )
                            }
                            if (showTargetBalance) {
                                ObsidianTextField(
                                    label = "Target Balance (₹)",
                                    value = targetBalanceValue,
                                    onValueChange = updateTargetBalanceValue,
                                    placeholder = if (selectedSourceBalance != null) {
                                        "Current: ${FinMngrFormat.formatInr(selectedSourceBalance, privacyMasked, 2)} • e.g. 5000 or -500"
                                    } else {
                                        "Select Source Bank or Loan below"
                                    },
                                    keyboardType = KeyboardType.Text,
                                    focusRequester = targetFocus,
                                    onFocusChanged = { focused ->
                                        targetFocused = focused
                                        if (focused) {
                                            activeAmountField = "target"
                                            if (isMobileTouchPlatform) keyboardController?.hide()
                                        }
                                    },
                                    trailingIcon = if (!isMobileTouchPlatform) {
                                        {
                                            IconButton(
                                                onClick = {
                                                    activeAmountField = "target"
                                                    targetFocused = true
                                                    showDesktopCalcPad = !(showDesktopCalcPad && targetField == "target")
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Calculate,
                                                    contentDescription = "Calculator pad",
                                                    tint = if (showDesktopCalcPad && targetField == "target") p.accentCyan else p.textSecondary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    } else null
                                )
                                AmountExpressionPreview(
                                    text = targetBalanceValue.text,
                                    onApply = { applied ->
                                        updateTargetBalanceValue(TextFieldValue(applied, TextRange(applied.length)))
                                    }
                                )
                                TargetBalanceDeltaPreview(
                                    txType = txType,
                                    targetText = targetBalanceValue.text,
                                    sourceLabel = account.ifBlank { loan },
                                    currentBalance = selectedSourceBalance,
                                    privacyMasked = privacyMasked,
                                    onPrefillCurrent = { cur ->
                                        val filled = formatEditableNumber(cur, maxDecimals = 2).ifBlank { "0" }
                                        updateTargetBalanceValue(TextFieldValue(filled, TextRange(filled.length)))
                                    }
                                )
                            }
                        }
                    }

                    ObsidianTextField(
                        label = "Description / Notes",
                        value = description,
                        onValueChange = { description = it },
                        placeholder = "Optional note (auto-suggests category)",
                        focusRequester = notesFocus,
                        imeAction = ImeAction.Done,
                        onImeAction = submitTxForm
                    )
                    if (suggestedSubCat != null) {
                        PillChip(
                            label = "Use suggested: $suggestedSubCat",
                            textColor = p.mint,
                            containerColor = p.greenBg,
                            borderColor = p.mint.copy(alpha = 0.5f),
                            onClick = { subCategory = suggestedSubCat }
                        )
                    }

                    if (topSubCategories.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            topSubCategories.forEach { cat ->
                                val active = subCategory.equals(cat, ignoreCase = true)
                                PillChip(
                                    label = cat,
                                    textColor = if (active) p.accentCyan else p.textSecondary,
                                    containerColor = if (active) p.accentBg else p.bgPill,
                                    borderColor = if (active) p.accentCyan else p.border,
                                    onClick = { subCategory = cat }
                                )
                            }
                        }
                    }

                    SearchablePickerField("Sub-Category", subCategory, subCatOpts, allowCustom = true, onSelected = { subCategory = it })
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PillChip(
                            label = if (snapshot.allSubCategories.isEmpty()) "+ Create Category" else "+ Manage Categories",
                            textColor = p.accentCyan,
                            containerColor = p.greenBg,
                            onClick = onOpenCategories
                        )
                        if (allowVitalTableManagement && snapshot.accounts.isEmpty()) {
                            PillChip(
                                label = "+ Add Bank Account",
                                textColor = p.mint,
                                containerColor = p.greenBg,
                                onClick = onOpenAddAccount
                            )
                        }
                        if (allowVitalTableManagement && snapshot.loans.isEmpty()) {
                            PillChip(
                                label = "+ Add Loan / Pool",
                                textColor = p.sky,
                                containerColor = p.blueBg,
                                onClick = onOpenAddLoan
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Paid From:", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        PillChip(
                            label = "Bank Account",
                            textColor = if (sourceMode == "account") p.mint else p.textSecondary,
                            containerColor = if (sourceMode == "account") p.greenBg else p.bgPill,
                            borderColor = if (sourceMode == "account") p.mint else p.border,
                            onClick = {
                                sourceMode = "account"
                                loan = ""
                                taggedCard = ""
                            }
                        )
                        PillChip(
                            label = "Loan / Card",
                            textColor = if (sourceMode == "loan") p.sky else p.textSecondary,
                            containerColor = if (sourceMode == "loan") p.blueBg else p.bgPill,
                            borderColor = if (sourceMode == "loan") p.sky else p.border,
                            onClick = {
                                sourceMode = "loan"
                                account = ""
                            }
                        )
                    }
                    if (sourceMode == "account") {
                        if (topBankSources.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                topBankSources.forEach { bankName ->
                                    val active = account.equals(bankName, ignoreCase = true)
                                    PillChip(
                                        label = bankName,
                                        textColor = if (active) p.mint else p.textSecondary,
                                        containerColor = if (active) p.greenBg else p.bgPill,
                                        borderColor = if (active) p.mint else p.border,
                                        onClick = {
                                            account = bankName
                                            loan = ""
                                            taggedCard = ""
                                        }
                                    )
                                }
                            }
                        }
                        SearchablePickerField("Source Bank Account", account, accOpts, onSelected = {
                            account = it
                            if (it.isNotBlank()) {
                                loan = ""
                                taggedCard = ""
                            }
                        })
                    } else {
                        if (topLoanSources.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                topLoanSources.forEach { loanName ->
                                    val active = loan.equals(loanName, ignoreCase = true)
                                    PillChip(
                                        label = loanName,
                                        textColor = if (active) p.sky else p.textSecondary,
                                        containerColor = if (active) p.blueBg else p.bgPill,
                                        borderColor = if (active) p.sky else p.border,
                                        onClick = {
                                            loan = loanName
                                            account = ""
                                            if (!loanName.trim().equals("CREDIT CARD", ignoreCase = true)) {
                                                taggedCard = ""
                                            }
                                        }
                                    )
                                }
                            }
                        }
                        SearchablePickerField("Source Loan / Credit Pool", loan, loanOpts, onSelected = { picked ->
                            loan = picked
                            if (picked.isNotBlank()) account = ""
                            if (!picked.trim().equals("CREDIT CARD", ignoreCase = true)) {
                                taggedCard = ""
                            }
                        })
                    }

                    val isCreditCardLoan = loan.trim().equals("CREDIT CARD", ignoreCase = true)
                    if (isCreditCardLoan) {
                        SearchablePickerField("Tagged Credit Card (Optional)", taggedCard, cardOpts, onSelected = {
                            taggedCard = it
                            if (it.isNotBlank()) {
                                val d = FinanceCoreMath.evaluateAmountExpression(debitValue.text) ?: 0.0
                                val c = FinanceCoreMath.evaluateAmountExpression(creditValue.text) ?: 0.0
                                offsetUnbilled = !(c > 0 && d <= 0)
                            }
                        })

                        if (taggedCard.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = offsetUnbilled,
                                    onCheckedChange = { offsetUnbilled = it },
                                    colors = CheckboxDefaults.colors(checkedColor = p.accentCyan)
                                )
                                Text(
                                    if (offsetUnbilled) "Impacts Card Unbilled Spend" else "Pays Down Billed Card Statement",
                                    color = p.textPrimary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillChip(
                            label = if (showDestination) "Hide Destination ▲" else "+ Add Destination / Transfer ▾",
                            textColor = if (showDestination || destinationAccount.isNotBlank() || destinationLoan.isNotBlank()) p.sky else p.textSecondary,
                            containerColor = if (showDestination) p.blueBg else p.bgPill,
                            borderColor = if (showDestination) p.sky else p.border,
                            onClick = { showDestination = !showDestination }
                        )
                    }

                    if (showDestination) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Transfer To:", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            PillChip(
                                label = "Bank Account",
                                textColor = if (destMode == "account") p.mint else p.textSecondary,
                                containerColor = if (destMode == "account") p.greenBg else p.bgPill,
                                borderColor = if (destMode == "account") p.mint else p.border,
                                onClick = {
                                    destMode = "account"
                                    destinationLoan = ""
                                    destinationTaggedCard = ""
                                }
                            )
                            PillChip(
                                label = "Loan / Card",
                                textColor = if (destMode == "loan") p.sky else p.textSecondary,
                                containerColor = if (destMode == "loan") p.blueBg else p.bgPill,
                                borderColor = if (destMode == "loan") p.sky else p.border,
                                onClick = {
                                    destMode = "loan"
                                    destinationAccount = ""
                                }
                            )
                        }
                        if (destMode == "account") {
                            SearchablePickerField("Destination Bank Account (Optional)", destinationAccount, accOpts, onSelected = {
                                destinationAccount = it
                                if (it.isNotBlank()) {
                                    destinationLoan = ""
                                    destinationTaggedCard = ""
                                }
                            })
                        } else {
                            SearchablePickerField("Destination Loan / Credit Pool (Optional)", destinationLoan, loanOpts, onSelected = {
                                destinationLoan = it
                                if (it.isNotBlank()) destinationAccount = ""
                                if (!it.trim().equals("CREDIT CARD", ignoreCase = true)) destinationTaggedCard = ""
                            })
                        }
                        if (destinationLoan.trim().equals("CREDIT CARD", ignoreCase = true)) {
                            SearchablePickerField(
                                "Destination Tagged Credit Card (Optional)",
                                destinationTaggedCard,
                                cardOpts,
                                onSelected = {
                                    destinationTaggedCard = it
                                    if (it.isNotBlank()) {
                                        destinationOffsetUnbilled = true
                                    }
                                }
                            )
                            if (destinationTaggedCard.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = destinationOffsetUnbilled,
                                        onCheckedChange = { destinationOffsetUnbilled = it },
                                        colors = CheckboxDefaults.colors(checkedColor = p.accentCyan)
                                    )
                                    Text(
                                        if (destinationOffsetUnbilled) "Destination impacts Card Unbilled Spend" else "Destination pays down Billed Card Statement",
                                        color = p.textPrimary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    ObsidianDateField("Date (dd/MM/yyyy)", dateText, {
                        dateText = it
                        FinanceCoreMath.parseFlexibleDate(it)?.let { parsed ->
                            val (cy, cm) = FinanceCoreMath.cycleForDate(parsed, cycleStartDay)
                            yearText = cy.toString()
                            monthText = cm.toString()
                        }
                    })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        PillChip("Today", p.accentCyan, p.greenBg, onClick = {
                            dateText = today
                            FinanceCoreMath.parseFlexibleDate(today)?.let { parsed ->
                                val (cy, cm) = FinanceCoreMath.cycleForDate(parsed, cycleStartDay)
                                yearText = cy.toString()
                                monthText = cm.toString()
                            }
                        })
                        PillChip("Yesterday", p.textSecondary, p.bgPill, onClick = {
                            dateText = yesterday
                            FinanceCoreMath.parseFlexibleDate(yesterday)?.let { parsed ->
                                val (cy, cm) = FinanceCoreMath.cycleForDate(parsed, cycleStartDay)
                                yearText = cy.toString()
                                monthText = cm.toString()
                            }
                        })
                        val cycleM = (monthText.toIntOrNull() ?: defaultCycle.second).coerceIn(1, 12)
                        val cycleLbl = "${Month.of(cycleM).getDisplayName(TextStyle.SHORT, Locale.US)} $yearText"
                        PillChip(
                            label = if (showCycleOverride) "Cycle: $cycleLbl ▲" else "Cycle: $cycleLbl ▾",
                            textColor = p.amber,
                            containerColor = p.amberBg,
                            onClick = { showCycleOverride = !showCycleOverride }
                        )
                    }

                    if (showCycleOverride) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ObsidianTextField("Cycle Year", yearText, { yearText = it }, modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
                            ObsidianTextField("Cycle Month (1-12)", monthText, { monthText = it }, modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
                        }
                    }

                    if (!errorMsg.isNullOrBlank()) {
                        Text(errorMsg!!, color = p.rose, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (!isMobileTouchPlatform && (amountInputFocused || showDesktopCalcPad || hasMathOperator(activeFieldValue.text))) {
                    Spacer(Modifier.height(8.dp))
                    if (showDesktopCalcPad) {
                        AppCalculatorKeyboard(
                            value = activeFieldValue,
                            targetLabel = activeTargetLabel,
                            edgeToEdge = false,
                            onValueChange = updateActiveFieldValue,
                            onNextField = { notesFocus.requestFocus() }
                        )
                    } else {
                        AmountKeyboardAccessoryBar(
                            value = activeFieldValue,
                            onValueChange = updateActiveFieldValue
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = p.textSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = submitTxForm,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan)
                    ) {
                        Text(
                            if (isEdit) "Update" else "Save",
                            color = p.onAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                        }
                    }
                }
                if (showMobileCalcDock) {
                    AppCalculatorKeyboard(
                        value = activeFieldValue,
                        targetLabel = activeTargetLabel,
                        edgeToEdge = true,
                        onValueChange = updateActiveFieldValue,
                        onNextField = { notesFocus.requestFocus() }
                    )
                }
            }
        }
    }
}

internal fun hasMathOperator(text: String): Boolean =
    text.any { it == '+' || it == '-' || it == '*' || it == '/' || it == '×' || it == '÷' || it == '−' || it == '(' || it == ')' || it == '%' }

internal fun applyAmountMathTokenWithCursor(value: TextFieldValue, token: String): TextFieldValue {
    val text = value.text
    val selStart = minOf(value.selection.start, value.selection.end).coerceIn(0, text.length)
    val selEnd = maxOf(value.selection.start, value.selection.end).coerceIn(0, text.length)

    if (token == "C") return TextFieldValue("", TextRange(0))
    if (token == "⌫") {
        return if (selStart != selEnd) {
            val next = text.removeRange(selStart, selEnd)
            TextFieldValue(next, TextRange(selStart))
        } else if (selStart > 0) {
            val next = text.removeRange(selStart - 1, selStart)
            TextFieldValue(next, TextRange(selStart - 1))
        } else {
            value
        }
    }
    if (token == "=") {
        val evaluated = FinanceCoreMath.evaluateAmountExpression(text) ?: return value
        val formatted = formatEditableNumber(evaluated)
        return TextFieldValue(formatted, TextRange(formatted.length))
    }
    if (token == "/2") {
        if (text.isBlank()) return value
        if (selStart == selEnd && selStart == text.length && text.last() in charArrayOf('+', '-', '*', '/')) {
            val next = text.dropLast(1) + "/2"
            return TextFieldValue(next, TextRange(next.length))
        }
        val next = text.substring(0, selStart) + "/2" + text.substring(selEnd)
        return TextFieldValue(next, TextRange(selStart + 2))
    }

    val binaryOps = charArrayOf('+', '*', '/', '%')
    if (token.length == 1 && token[0] in binaryOps) {
        if (selStart == 0 && selEnd == 0) return value
        if (selStart == selEnd && selStart > 0) {
            val prev = text[selStart - 1]
            if (token[0] != '%' && prev in charArrayOf('+', '-', '*', '/')) {
                val next = text.substring(0, selStart - 1) + token + text.substring(selEnd)
                return TextFieldValue(next, TextRange(selStart))
            }
        }
    }
    if (token == "-" && selStart == selEnd && selStart > 0 && text[selStart - 1] in charArrayOf('+', '-')) {
        val next = text.substring(0, selStart - 1) + "-" + text.substring(selEnd)
        return TextFieldValue(next, TextRange(selStart))
    }
    val next = text.substring(0, selStart) + token + text.substring(selEnd)
    return TextFieldValue(next, TextRange(selStart + token.length))
}

internal fun applyAmountMathToken(current: String, token: String): String =
    applyAmountMathTokenWithCursor(TextFieldValue(current, TextRange(current.length)), token).text

@Composable
private fun AmountExpressionPreview(
    text: String,
    onApply: (String) -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val hasExprOp = remember(text) { hasMathOperator(text) }
    val evaluated = remember(text, hasExprOp) {
        if (!hasExprOp) null else FinanceCoreMath.evaluateAmountExpression(text)
    }
    if (evaluated == null) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        PillChip(
            label = "= ₹${formatEditableNumber(evaluated)} • Tap to apply",
            textColor = p.accentCyan,
            containerColor = p.accentBg,
            borderColor = p.accentCyan.copy(alpha = 0.5f),
            onClick = { onApply(formatEditableNumber(evaluated)) }
        )
    }
}

@Composable
private fun TargetBalanceDeltaPreview(
    txType: String,
    targetText: String,
    sourceLabel: String,
    currentBalance: Double?,
    privacyMasked: Boolean,
    onPrefillCurrent: (Double) -> Unit
) {
    val p = FinMngrThemeTokens.palette
    if (currentBalance == null) {
        Text(
            "Select a Source Bank Account or Loan below — the app computes the Debit/Credit for your selected type.",
            color = p.amber,
            fontSize = 11.sp
        )
        return
    }
    val preview = remember(txType, targetText, currentBalance) {
        if (targetText.isBlank()) null
        else runCatching { FinanceCoreMath.resolveTargetBalanceForType(txType, targetText, currentBalance) }
    }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PillChip(
            label = "${sourceLabel.ifBlank { "Current" }}: ${FinMngrFormat.formatInr(currentBalance, privacyMasked, 2)}",
            textColor = p.textSecondary,
            containerColor = p.bgPill,
            borderColor = p.border,
            onClick = { onPrefillCurrent(currentBalance) }
        )
        preview?.onSuccess { (dVal, cVal) ->
            when {
                txType.equals("Expense", true) && dVal < 0.0 -> {
                    PillChip(
                        label = "Reversal Debit -₹${formatLedgerNumber(kotlin.math.abs(dVal))} (+Balance)",
                        textColor = p.mint,
                        containerColor = p.greenBg,
                        borderColor = p.mint.copy(alpha = 0.55f),
                        onClick = {}
                    )
                }
                dVal > 0.0 -> {
                    PillChip(
                        label = "Deduct ₹${formatLedgerNumber(dVal)}",
                        textColor = p.rose,
                        containerColor = p.redBg,
                        borderColor = p.rose.copy(alpha = 0.55f),
                        onClick = {}
                    )
                }
                else -> {
                    PillChip(
                        label = "Add ₹${formatLedgerNumber(cVal)}",
                        textColor = p.mint,
                        containerColor = p.greenBg,
                        borderColor = p.mint.copy(alpha = 0.55f),
                        onClick = {}
                    )
                }
            }
        }?.onFailure { err ->
            val msg = err.message.orEmpty()
            when {
                msg.contains("already matches", ignoreCase = true) -> {
                    PillChip(
                        label = "Already at target balance",
                        textColor = p.amber,
                        containerColor = p.amberBg,
                        borderColor = p.amber.copy(alpha = 0.45f),
                        onClick = {}
                    )
                }
                msg.contains("Income cannot be negative", ignoreCase = true) -> {
                    PillChip(
                        label = "Target < current: use Expense / DNC to deduct",
                        textColor = p.rose,
                        containerColor = p.redBg,
                        borderColor = p.rose.copy(alpha = 0.45f),
                        onClick = {}
                    )
                }
            }
        }
    }
}

@Composable
private fun AmountKeyboardAccessoryBar(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val evaluated = remember(value.text) {
        if (hasMathOperator(value.text)) FinanceCoreMath.evaluateAmountExpression(value.text) else null
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(
            "+" to "+",
            "−" to "-",
            "×" to "*",
            "÷" to "/",
            "%" to "%",
            "÷2" to "/2",
            "(" to "(",
            ")" to ")"
        ).forEach { (label, op) ->
            PillChip(
                label = label,
                textColor = p.textPrimary,
                containerColor = p.bgPill,
                borderColor = p.border,
                onClick = { onValueChange(applyAmountMathTokenWithCursor(value, op)) }
            )
        }
        if (evaluated != null) {
            PillChip(
                label = "= ${formatEditableNumber(evaluated)}",
                textColor = p.onAccent,
                containerColor = p.accentCyan,
                borderColor = p.accentCyan,
                onClick = { onValueChange(applyAmountMathTokenWithCursor(value, "=")) }
            )
        }
    }
}

@Composable
private fun AppCalculatorKeyboard(
    value: TextFieldValue,
    targetLabel: String,
    edgeToEdge: Boolean,
    onValueChange: (TextFieldValue) -> Unit,
    onNextField: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val evaluated = remember(value.text) {
        if (hasMathOperator(value.text)) FinanceCoreMath.evaluateAmountExpression(value.text) else null
    }
    val keyHeight = if (edgeToEdge) 48.dp else 42.dp
    val keyFont = if (edgeToEdge) 18.sp else 15.sp
    val keyShape = RoundedCornerShape(if (edgeToEdge) 12.dp else 10.dp)
    val surfaceShape = if (edgeToEdge) RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp) else RoundedCornerShape(16.dp)
    Surface(
        shape = surfaceShape,
        color = p.bgCardSecondary,
        border = BorderStroke(1.dp, p.borderLuminous),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (edgeToEdge) 10.dp else 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$targetLabel Calculator",
                    color = p.accentCyan,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
                PillChip(
                    label = "Notes →",
                    textColor = p.textSecondary,
                    containerColor = p.bgPill,
                    borderColor = p.border,
                    onClick = onNextField
                )
            }
            val topRows = listOf(
                listOf("C" to "C", "(" to "(", ")" to ")", "%" to "%", "⌫" to "⌫"),
                listOf("7" to "7", "8" to "8", "9" to "9", "÷" to "/", "÷2" to "/2"),
                listOf("4" to "4", "5" to "5", "6" to "6", "×" to "*", "00" to "00"),
                listOf("1" to "1", "2" to "2", "3" to "3", "−" to "-", "+" to "+")
            )
            topRows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.forEach { (label, token) ->
                        val isOp = token in listOf("+", "-", "*", "/", "/2", "(", ")", "%")
                        val isDestructive = token == "C" || token == "⌫"
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(keyHeight)
                                .clip(keyShape)
                                .background(
                                    when {
                                        isDestructive -> p.redBg
                                        isOp -> p.accentBg
                                        else -> p.bgPill
                                    }
                                )
                                .clickable { onValueChange(applyAmountMathTokenWithCursor(value, token)) }
                        ) {
                            Text(
                                text = label,
                                color = when {
                                    isDestructive -> p.rose
                                    isOp -> p.accentCyan
                                    else -> p.textPrimary
                                },
                                fontSize = if (label == "÷2" || label == "00") (keyFont.value - 2f).sp else keyFont,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1.5f)
                        .height(keyHeight)
                        .clip(keyShape)
                        .background(p.bgPill)
                        .clickable { onValueChange(applyAmountMathTokenWithCursor(value, "0")) }
                ) {
                    Text("0", color = p.textPrimary, fontSize = keyFont, fontWeight = FontWeight.Bold)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(keyHeight)
                        .clip(keyShape)
                        .background(p.bgPill)
                        .clickable { onValueChange(applyAmountMathTokenWithCursor(value, ".")) }
                ) {
                    Text(".", color = p.textPrimary, fontSize = keyFont, fontWeight = FontWeight.Bold)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(2.5f)
                        .height(keyHeight)
                        .clip(keyShape)
                        .background(if (evaluated != null) p.accentCyan else p.accentBg)
                        .clickable {
                            if (evaluated != null) {
                                onValueChange(applyAmountMathTokenWithCursor(value, "="))
                            } else {
                                onNextField()
                            }
                        }
                ) {
                    Text(
                        text = if (evaluated != null) "= ₹${formatEditableNumber(evaluated)}" else "Done →",
                        color = if (evaluated != null) p.onAccent else p.accentCyan,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
fun TransactionDetailsDialog(
    tx: UiTransaction,
    privacyMasked: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    onDuplicate: (() -> Unit)? = null
) {
    val p = FinMngrThemeTokens.palette
    val amt = tx.effectiveAmount
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(1.dp, p.borderLuminous),
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(0.92f).navigationBarsPadding()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Transaction Details", color = p.accentCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(tx.subCategory.ifBlank { tx.type }, color = p.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                TnumText(
                    (if (amt > 0) "+" else "") + FinMngrFormat.formatInr(amt, privacyMasked),
                    color = if (amt >= 0) p.mint else p.rose,
                    fontSize = 21.sp
                )
                DetailRow("Date", "${tx.formattedDate} • ${tx.cycleLabel}")
                DetailRow("Type", if (tx.isBalancingOut) "${tx.type} (Balancing Out)" else tx.type)
                DetailRow("Source", tx.displaySource)
                val destination = when {
                    tx.destinationLoans.isNotBlank() -> tx.destinationLoans
                    tx.destinationAccount.isNotBlank() -> tx.destinationAccount
                    else -> ""
                }
                if (destination.isNotBlank()) {
                    DetailRow("Destination", destination)
                    DetailRow("Destination Type", "Do not Consider")
                }
                if (destination.isNotBlank()) {
                    DetailRow(
                        "Destination Amount",
                        FinMngrFormat.formatInr(-tx.effectiveAmount, privacyMasked)
                    )
                }
                DetailRow("Running Balance", FinMngrFormat.formatInr(tx.remainder, privacyMasked))
                if (tx.taggedCreditCard.isNotBlank()) {
                    DetailRow("Card Impact", "${tx.taggedCreditCard} (${if (tx.isEffectingUnbilled) "Unbilled" else "Billed"})")
                }
                if (tx.destinationTaggedCreditCard.isNotBlank()) {
                    DetailRow(
                        "Destination Card Impact",
                        "${tx.destinationTaggedCreditCard} (${if (tx.destinationIsEffectingUnbilled) "Unbilled" else "Billed"})"
                    )
                }
                if (tx.description.isNotBlank()) DetailRow("Notes", tx.description)
                DetailRow("Sync", "#${tx.id} (${tx.syncState})")
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(100.dp)) {
                        Text("Close", color = p.textSecondary)
                    }
                    if (onDuplicate != null) {
                        OutlinedButton(
                            onClick = { onDismiss(); onDuplicate() },
                            shape = RoundedCornerShape(100.dp),
                            border = BorderStroke(1.dp, p.accentCyan)
                        ) {
                            Text("Repeat", color = p.accentCyan, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = { onDelete(); onDismiss() },
                        shape = RoundedCornerShape(100.dp),
                        border = BorderStroke(1.dp, p.rose),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Delete", color = p.rose, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { onDismiss(); onEdit() },
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.sky),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Edit", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun DetailRow(label: String, value: String) {
    val p = FinMngrThemeTokens.palette
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = p.textMuted, fontSize = 12.sp)
        Text(value, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
