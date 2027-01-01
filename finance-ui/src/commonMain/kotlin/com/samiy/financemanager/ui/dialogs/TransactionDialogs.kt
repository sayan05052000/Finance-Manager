package com.samiy.financemanager.ui.dialogs
import com.samiy.financemanager.ui.icons.FinMngrIcons

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.samiy.financemanager.ui.components.AmountExpressionPreview
import com.samiy.financemanager.ui.components.AmountKeyboardAccessoryBar
import com.samiy.financemanager.ui.components.AppCalculatorKeyboard
import com.samiy.financemanager.ui.components.ObsidianDateField
import com.samiy.financemanager.ui.components.PickerOption
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.SearchablePickerField
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.components.formatEditableNumber
import com.samiy.financemanager.ui.components.formatLedgerNumber
import com.samiy.financemanager.ui.components.hasMathOperator
import com.samiy.financemanager.ui.components.isMobileTouchPlatform
import com.samiy.financemanager.ui.components.optionalFocusRequester
import com.samiy.financemanager.ui.components.rememberAutoFocusRequester
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.TxDraft
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiTransaction
import com.samiy.financemanager.ui.theme.CategoryBadgeSquircle
import com.samiy.financemanager.ui.theme.EntityMonogramBadge
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import com.samiy.financemanager.ui.theme.LocalFinMngrReducedMotion
import com.samiy.financemanager.ui.theme.resolveCategoryVisual
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs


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
    var showMoreOptions by remember {
        mutableStateOf(
            destinationAccount.isNotBlank() ||
                destinationLoan.isNotBlank() ||
                txType.equals("Do not Consider", true)
        )
    }
    var useTargetOnSubmit by remember { mutableStateOf(false) }
    var activeAmountField by remember(txType) {
        mutableStateOf(if (txType.equals("Income", true)) "credit" else "debit")
    }
    var debitFocused by remember { mutableStateOf(!txType.equals("Income", true)) }
    var creditFocused by remember { mutableStateOf(txType.equals("Income", true)) }
    var targetFocused by remember { mutableStateOf(false) }
    var showDesktopCalcPad by remember { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current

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
            try { targetFocus.requestFocus() } catch (_: Exception) {}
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
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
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

    val reducedMotion = LocalFinMngrReducedMotion.current
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 96.dp.toPx() }
    val sheetEntrance = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val sheetDragPx = remember { Animatable(0f) }
    var sheetDragging by remember { mutableStateOf(false) }
    val sheetScope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            sheetEntrance.animateTo(1f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
        }
    }
    val sheetT = sheetEntrance.value
    val sheetDragState = rememberDraggableState { delta ->
        if (!isMobileTouchPlatform) return@rememberDraggableState
        val next = (sheetDragPx.value + delta).coerceAtLeast(0f)
        sheetScope.launch { sheetDragPx.snapTo(next) }
    }
    val sheetDragMod = if (isMobileTouchPlatform) {
        Modifier.draggable(
            orientation = Orientation.Vertical,
            state = sheetDragState,
            onDragStarted = { sheetDragging = true },
            onDragStopped = { velocity ->
                sheetDragging = false
                if (sheetDragPx.value >= dismissThresholdPx || velocity > 900f) {
                    onDismiss()
                } else {
                    sheetScope.launch { sheetDragPx.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 480f)) }
                }
            }
        )
    } else Modifier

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
                        shape = RoundedCornerShape(if (isMobileTouchPlatform) 26.dp else 22.dp),
                        color = p.bgCard,
                        border = BorderStroke(
                            width = 0.85.dp,
                            brush = Brush.verticalGradient(
                                listOf(p.borderLuminous, p.border)
                            )
                        ),
                        shadowElevation = 18.dp,
                        modifier = Modifier
                            .widthIn(max = 540.dp)
                            .fillMaxWidth(if (showMobileCalcDock) 1f else if (isMobileTouchPlatform) 0.96f else 0.92f)
                            .graphicsLayer {
                                alpha = if (sheetDragging) (1f - (sheetDragPx.value / (dismissThresholdPx * 4f))).coerceIn(0.65f, 1f) else sheetT
                                if (isMobileTouchPlatform) {
                                    translationY = (1f - sheetT) * 72f + sheetDragPx.value
                                } else {
                                    val s = 0.94f + 0.06f * sheetT
                                    scaleX = s
                                    scaleY = s
                                }
                            }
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
                        val hdrGrad = when {
                            txType.equals("Income", true) -> listOf(Color(0xFF0D9488), Color(0xFF059669))
                            txType.equals("Do not Consider", true) -> listOf(Color(0xFF0284C7), Color(0xFF4F46E5))
                            else -> listOf(Color(0xFFE11D48), Color(0xFFEA580C))
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.horizontalGradient(hdrGrad))
                                .then(sheetDragMod)
                        ) {
                            if (isMobileTouchPlatform) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = 6.dp)
                                        .width(38.dp)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(Color(0x99FFFFFF))
                                        .border(0.4.dp, Color(0x330F172A), RoundedCornerShape(100.dp))
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = if (isMobileTouchPlatform) 14.dp else 18.dp,
                                        end = if (isMobileTouchPlatform) 14.dp else 18.dp,
                                        top = if (isMobileTouchPlatform) 18.dp else 11.dp,
                                        bottom = 11.dp
                                    ),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    initialFormTitle ?: when {
                                        isEdit -> "Edit Transaction"
                                        duplicateFrom != null -> "Repeat Transaction"
                                        initialDraft != null -> "Review Chat Transaction"
                                        else -> "Log ${if (txType == "Do not Consider") "Transfer" else txType}"
                                    },
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                PillChip(
                                    label = if (txType == "Do not Consider") "Transfer" else txType,
                                    textColor = Color.White,
                                    containerColor = Color.White.copy(alpha = 0.22f),
                                    borderColor = Color.White.copy(alpha = 0.30f)
                                )
                            }
                        }
                        Column(modifier = Modifier.padding(if (isMobileTouchPlatform) 14.dp else 18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${FinanceCoreMath.formatCycleWindowLabel(cycleStartDay)} IST cycle • Saves instantly on this device", color = p.textMuted, fontSize = 11.sp)
                    }
                    if (!isEdit && onOpenChatAssistant != null) {
                        PillChip(
                            label = "Type in Chat",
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
                        .heightIn(max = if (isMobileTouchPlatform) 500.dp else 720.dp)
                        .animateContentSize(animationSpec = tween(durationMillis = 180))
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = p.bgCardSecondary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            listOf("Expense", "Income", "Do not Consider").forEach { t ->
                                val active = txType.equals(t, true)
                                val activeTint = when (t) {
                                    "Income" -> p.mint
                                    "Do not Consider" -> p.sky
                                    else -> p.rose
                                }
                                val animBg by animateColorAsState(
                                    targetValue = if (active) p.bgPill else Color.Transparent,
                                    animationSpec = tween(160),
                                    label = "tx_seg_bg_$t"
                                )
                                val animFg by animateColorAsState(
                                    targetValue = if (active) activeTint else p.textSecondary,
                                    animationSpec = tween(160),
                                    label = "tx_seg_fg_$t"
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(animBg)
                                        .clickable {
                                            txType = t
                                            if (t == "Do not Consider") {
                                                showDestination = true
                                                showMoreOptions = true
                                            }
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
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = if (t == "Do not Consider") "Transfer" else t,
                                        color = animFg,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (txType.equals("Do not Consider", true)) {
                                "Updates balances without affecting budget"
                            } else {
                                "AMOUNT & MATH"
                            },
                            color = if (txType.equals("Do not Consider", true)) p.sky else p.textMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = if (txType.equals("Do not Consider", true)) 0.sp else 0.8.sp,
                            modifier = Modifier.weight(1f)
                        )
                        PillChip(
                            label = if (showTargetBalance) "Target Bal ▲" else "Target Bal ▾",
                            textColor = if (showTargetBalance) p.mint else p.textSecondary,
                            containerColor = if (showTargetBalance) p.greenBg else p.bgPill,
                            borderColor = if (showTargetBalance) p.mint.copy(alpha = 0.55f) else p.border,
                            onClick = {
                                val next = !showTargetBalance
                                showTargetBalance = next
                                if (!next) {
                                    targetFocused = false
                                    useTargetOnSubmit = false
                                    try { amountFocus.requestFocus() } catch (_: Exception) {}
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
                                                    val wasOpenHere = showDesktopCalcPad && activeAmountField == "debit"
                                                    activeAmountField = "debit"
                                                    showDesktopCalcPad = !wasOpenHere
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    FinMngrIcons.Calculate,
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
                                                    val wasOpenHere = showDesktopCalcPad && activeAmountField == "credit"
                                                    activeAmountField = "credit"
                                                    showDesktopCalcPad = !wasOpenHere
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    FinMngrIcons.Calculate,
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
                                                    val wasOpenHere = showDesktopCalcPad && targetField == "target"
                                                    activeAmountField = "target"
                                                    targetFocused = true
                                                    showDesktopCalcPad = !wasOpenHere
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    FinMngrIcons.Calculate,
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
                            if (!isMobileTouchPlatform && !showDesktopCalcPad && (amountInputFocused || hasMathOperator(activeFieldValue.text))) {
                                AmountKeyboardAccessoryBar(
                                    value = activeFieldValue,
                                    onValueChange = updateActiveFieldValue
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

                    Text(
                        "CATEGORY",
                        color = p.textMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    if (topSubCategories.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            topSubCategories.forEach { cat ->
                                val active = subCategory.equals(cat, ignoreCase = true)
                                val vis = resolveCategoryVisual(cat, txType, txType.equals("Do not Consider", true), if (txType.equals("Income", true)) 1.0 else -1.0, p)
                                Surface(
                                    shape = RoundedCornerShape(100.dp),
                                    color = if (active) p.accentBg else p.bgCardSecondary,
                                    border = if (active) BorderStroke(1.dp, p.accentCyan.copy(alpha = 0.55f)) else null,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(100.dp))
                                        .clickable { subCategory = cat }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 5.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        CategoryBadgeSquircle(visual = vis, size = 22.dp, cornerRadius = 7.dp)
                                        Text(
                                            text = cat,
                                            color = if (active) p.accentCyan else p.textSecondary,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SearchablePickerField(
                            label = "Sub-Category",
                            selectedKey = subCategory,
                            options = subCatOpts,
                            allowCustom = true,
                            onSelected = { subCategory = it },
                            selectedLeadingIcon = {
                                val vis = resolveCategoryVisual(subCategory, txType, txType.equals("Do not Consider", true), if (txType.equals("Income", true)) 1.0 else -1.0, p)
                                CategoryBadgeSquircle(visual = vis, size = 20.dp, cornerRadius = 6.dp)
                            },
                            optionLeadingIcon = { opt ->
                                val vis = resolveCategoryVisual(opt.key, txType, txType.equals("Do not Consider", true), if (txType.equals("Income", true)) 1.0 else -1.0, p)
                                CategoryBadgeSquircle(visual = vis, size = 24.dp, cornerRadius = 8.dp)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = p.accentBg,
                            border = BorderStroke(0.75.dp, p.accentCyan.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .height(52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenCategories)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Text(
                                    text = if (snapshot.allSubCategories.isEmpty()) "+ Create" else "+ Manage",
                                    color = p.accentCyan,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (allowVitalTableManagement && (snapshot.accounts.isEmpty() || snapshot.loans.isEmpty())) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (snapshot.accounts.isEmpty()) {
                                PillChip(
                                    label = "+ Add Bank Account",
                                    textColor = p.mint,
                                    containerColor = p.greenBg,
                                    onClick = onOpenAddAccount
                                )
                            }
                            if (snapshot.loans.isEmpty()) {
                                PillChip(
                                    label = "+ Add Loan",
                                    textColor = p.sky,
                                    containerColor = p.blueBg,
                                    onClick = onOpenAddLoan
                                )
                            }
                        }
                    }

                    Text(
                        "SOURCE ACCOUNT",
                        color = p.textMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = p.bgCardSecondary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            listOf("account" to "Bank Account", "loan" to "Loan / Card").forEach { (modeKey, modeLabel) ->
                                val active = sourceMode == modeKey
                                val activeTint = if (modeKey == "account") p.mint else p.sky
                                val animBg by animateColorAsState(
                                    targetValue = if (active) p.bgPill else Color.Transparent,
                                    animationSpec = tween(160),
                                    label = "src_seg_bg_$modeKey"
                                )
                                val animFg by animateColorAsState(
                                    targetValue = if (active) activeTint else p.textSecondary,
                                    animationSpec = tween(160),
                                    label = "src_seg_fg_$modeKey"
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(animBg)
                                        .clickable {
                                            sourceMode = modeKey
                                            if (modeKey == "account") {
                                                loan = ""
                                                taggedCard = ""
                                            } else {
                                                account = ""
                                            }
                                        }
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = modeLabel,
                                        color = animFg,
                                        fontSize = 12.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                    if (sourceMode == "account") {
                        if (topBankSources.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                topBankSources.forEach { bankName ->
                                    val active = account.equals(bankName, ignoreCase = true)
                                    Surface(
                                        shape = RoundedCornerShape(100.dp),
                                        color = if (active) p.greenBg else p.bgCardSecondary,
                                        border = if (active) BorderStroke(1.dp, p.mint.copy(alpha = 0.55f)) else null,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(100.dp))
                                            .clickable {
                                                account = bankName
                                                loan = ""
                                                taggedCard = ""
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 5.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            EntityMonogramBadge(name = bankName, size = 22.dp, cornerRadius = 7.dp)
                                            Text(
                                                text = bankName,
                                                color = if (active) p.mint else p.textSecondary,
                                                fontSize = 11.5.sp,
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        SearchablePickerField(
                            "Source Bank Account",
                            account,
                            accOpts,
                            selectedLeadingIcon = { EntityMonogramBadge(name = account, size = 20.dp, cornerRadius = 6.dp) },
                            optionLeadingIcon = { opt -> EntityMonogramBadge(name = opt.key, size = 24.dp, cornerRadius = 7.dp) },
                            onSelected = {
                                account = it
                                if (it.isNotBlank()) {
                                    loan = ""
                                    taggedCard = ""
                                }
                            }
                        )
                    } else {
                        if (topLoanSources.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                topLoanSources.forEach { loanName ->
                                    val active = loan.equals(loanName, ignoreCase = true)
                                    PillChip(
                                        label = loanName,
                                        textColor = if (active) p.sky else p.textSecondary,
                                        containerColor = if (active) p.blueBg else p.bgCardSecondary,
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

                    ObsidianDateField("Date (dd/MM/yyyy)", dateText, {
                        dateText = it
                        FinanceCoreMath.parseFlexibleDate(it)?.let { parsed ->
                            val (cy, cm) = FinanceCoreMath.cycleForDate(parsed, cycleStartDay)
                            yearText = cy.toString()
                            monthText = cm.toString()
                        }
                    })
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                            label = if (showMoreOptions) "Hide More Options ▲" else "More ($cycleLbl / Transfer) ▾",
                            textColor = if (showMoreOptions || destinationAccount.isNotBlank() || destinationLoan.isNotBlank()) p.sky else p.textSecondary,
                            containerColor = if (showMoreOptions) p.blueBg else p.bgPill,
                            borderColor = if (showMoreOptions) p.sky else p.border,
                            onClick = { showMoreOptions = !showMoreOptions }
                        )
                    }

                    if (showMoreOptions) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            PillChip(
                                label = if (showDestination) "Hide Destination ▲" else "+ Add Destination / Transfer ▾",
                                textColor = if (showDestination || destinationAccount.isNotBlank() || destinationLoan.isNotBlank()) p.sky else p.textSecondary,
                                containerColor = if (showDestination) p.blueBg else p.bgPill,
                                borderColor = if (showDestination) p.sky else p.border,
                                onClick = { showDestination = !showDestination }
                            )
                            val cycleM = (monthText.toIntOrNull() ?: defaultCycle.second).coerceIn(1, 12)
                            val cycleLbl = "${Month.of(cycleM).getDisplayName(TextStyle.SHORT, Locale.US)} $yearText"
                            PillChip(
                                label = if (showCycleOverride) "Cycle: $cycleLbl ▲" else "Cycle: $cycleLbl ▾",
                                textColor = p.amber,
                                containerColor = p.amberBg,
                                onClick = { showCycleOverride = !showCycleOverride }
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
                        if (showCycleOverride) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ObsidianTextField("Cycle Year", yearText, { yearText = it }, modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
                                ObsidianTextField("Cycle Month (1-12)", monthText, { monthText = it }, modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
                            }
                        }
                    }

                    if (!errorMsg.isNullOrBlank()) {
                        Text(errorMsg!!, color = p.rose, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (!isMobileTouchPlatform && showDesktopCalcPad) {
                    Spacer(Modifier.height(8.dp))
                    AppCalculatorKeyboard(
                        value = activeFieldValue,
                        targetLabel = activeTargetLabel,
                        edgeToEdge = false,
                        onValueChange = updateActiveFieldValue,
                        onNextField = { notesFocus.requestFocus() }
                    )
                }

                Spacer(Modifier.height(10.dp))
                Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(p.border))
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = p.textSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = submitTxForm,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan)
                    ) {
                        Text(
                            if (isEdit) "Update Entry" else "Save Entry",
                            color = p.onColor(p.accentCyan),
                            fontWeight = FontWeight.Bold
                        )
                    }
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

