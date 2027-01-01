package com.samiy.financemanager.ui.dialogs
import com.samiy.financemanager.ui.icons.FinMngrIcons

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.core.OfflineChatAction
import com.samiy.financemanager.core.OfflineChatContext
import com.samiy.financemanager.core.OfflineChatDraft
import com.samiy.financemanager.core.OfflineChatEngine
import com.samiy.financemanager.core.OfflineChatGoalSummary
import com.samiy.financemanager.core.OfflineChatHoldingSummary
import com.samiy.financemanager.core.OfflineChatPolicySummary
import com.samiy.financemanager.core.OfflineChatSipSummary
import com.samiy.financemanager.core.OfflineChatTxSummary
import com.samiy.financemanager.core.OfflineSourceOption
import com.samiy.financemanager.ui.components.AdaptiveDialogSheet
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.components.optionalFocusRequester
import com.samiy.financemanager.ui.components.platformHandPointer
import com.samiy.financemanager.ui.components.rememberAutoFocusRequester
import com.samiy.financemanager.ui.model.AccountDraft
import com.samiy.financemanager.ui.model.BudgetDraft
import com.samiy.financemanager.ui.model.CardDraft
import com.samiy.financemanager.ui.model.CategoryDraft
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.FinMngrTab
import com.samiy.financemanager.ui.model.FinMngrUiActions
import com.samiy.financemanager.ui.model.GoalDraft
import com.samiy.financemanager.ui.model.LoanDraft
import com.samiy.financemanager.ui.model.MfTxDraft
import com.samiy.financemanager.ui.model.PolicyDraft
import com.samiy.financemanager.ui.model.SipDraft
import com.samiy.financemanager.ui.model.TxDraft
import com.samiy.financemanager.ui.screens.PlanningSection
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.theme.DecorativeCardOrbs
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import kotlin.math.abs

data class OfflineChatUiMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val draft: OfflineChatDraft? = null,
    val action: OfflineChatAction? = null,
    val suggestedSources: List<OfflineSourceOption> = emptyList(),
    val followUpSuggestions: List<String> = emptyList(),
    val isSaved: Boolean = false,
    val isDismissed: Boolean = false
)

@Stable
class OfflineChatSessionState {
    val messages = mutableStateListOf<OfflineChatUiMessage>()
    private var nextId by mutableLongStateOf(1L)

    fun nextMessageId(): Long {
        val current = nextId
        nextId += 1L
        return current
    }

    fun clear() {
        messages.clear()
    }
}

fun OfflineChatDraft.toTxDraft(): TxDraft = TxDraft(
    date = date,
    type = type,
    subCategory = subCategory.ifBlank { "General" },
    account = account,
    loans = loans,
    credit = credit,
    debitWithoutSign = debitWithoutSign,
    debit = debit,
    net = net,
    description = description,
    year = year,
    month = month,
    taggedCreditCard = FinanceCoreMath.resolveTaggedCreditCard(loans, taggedCreditCard),
    isEffectingUnbilled = isEffectingUnbilled,
    ccOffsetTarget = if (isEffectingUnbilled) "unbilled" else "billed",
    destinationAccount = destinationAccount,
    destinationLoans = destinationLoans,
    destinationTaggedCreditCard = FinanceCoreMath.resolveTaggedCreditCard(destinationLoans, destinationTaggedCreditCard),
    destinationIsEffectingUnbilled = destinationIsEffectingUnbilled
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatAssistantDialog(
    snapshot: UiDatabaseSnapshot,
    privacyMasked: Boolean,
    sheetSyncEnabled: Boolean,
    holdingsEnabled: Boolean,
    allowVitalTableManagement: Boolean,
    session: OfflineChatSessionState,
    actions: FinMngrUiActions,
    initialPrompt: String? = null,
    onConsumeInitialPrompt: () -> Unit = {},
    onEditDraftInForm: (TxDraft) -> Unit,
    onNavigateTab: (FinMngrTab) -> Unit,
    onNavigateAccountsSection: (PlanningSection) -> Unit = { onNavigateTab(FinMngrTab.ACCOUNTS) },
    onOpenQueue: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenPeerSync: () -> Unit,
    onOpenThemes: () -> Unit = {},
    onOpenGuide: () -> Unit = {},
    onStartTour: () -> Unit = {},
    onLockNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val inputFocus = rememberAutoFocusRequester(key = "offline_chat_input")

    val chatContext = remember(snapshot, privacyMasked, sheetSyncEnabled, holdingsEnabled, allowVitalTableManagement) {
        val historicalNotes = snapshot.transactions
            .filter { it.description.isNotBlank() && it.subCategory.isNotBlank() }
            .take(150)
            .associate { it.description to it.subCategory }
        val cycleYear = snapshot.currentCycle.cycleYear
        val cycleMonth = snapshot.currentCycle.cycleMonthNumber
        val toSummary: (com.samiy.financemanager.ui.model.UiTransaction) -> OfflineChatTxSummary = { tx ->
            OfflineChatTxSummary(
                formattedDate = tx.formattedDate,
                cycleYear = tx.cycleYear,
                cycleMonth = tx.cycleMonth,
                type = tx.type,
                subCategory = tx.subCategory,
                description = tx.description,
                effectiveAmount = tx.effectiveAmount,
                account = tx.account,
                loans = tx.loans,
                taggedCreditCard = tx.taggedCreditCard,
                id = tx.id,
                syncId = tx.syncId
            )
        }
        val nonPairedTxs = snapshot.transactions.filter { !it.isPairedDestination }
        val currentCycleTxs = nonPairedTxs
            .filter { cycleYear <= 0 || cycleMonth <= 0 || (it.cycleYear == cycleYear && it.cycleMonth == cycleMonth) }
            .map(toSummary)
        val recentTxs = nonPairedTxs.take(60).map(toSummary)

        OfflineChatContext(
            accountNames = snapshot.accounts.map { it.name },
            loanNames = snapshot.loans.map { it.name },
            creditCardNames = snapshot.creditCards.map { it.cardName },
            subCategories = snapshot.allSubCategories,
            categoryGroups = snapshot.categories.associate { it.name to it.subCategories },
            historicalNotesToSubCat = historicalNotes,
            cycleStartDay = snapshot.currentCycle.cycleStartDay,
            privacyMasked = privacyMasked,
            sheetSyncEnabled = sheetSyncEnabled,
            holdingsEnabled = holdingsEnabled,
            allowVitalTableManagement = allowVitalTableManagement,
            estimatedNetWorth = snapshot.estimatedNetWorth,
            totalBankBalance = snapshot.totalBankBalance,
            creditCardDueAmount = snapshot.creditCardDueAmount,
            totalLoanDebt = snapshot.totalLoanDebt,
            totalHoldingsInvested = snapshot.totalHoldingsInvested,
            totalHoldingsCurrent = snapshot.totalHoldingsCurrent,
            totalHoldingsReturns = snapshot.totalHoldingsReturns,
            totalHoldingsOneDayChange = snapshot.totalHoldingsOneDayChange,
            totalSipMonthly = snapshot.totalSipMonthly,
            cycleLabel = snapshot.currentCycle.cycleMonth,
            cycleYear = cycleYear,
            cycleMonthNumber = cycleMonth,
            cycleBudget = snapshot.currentCycle.budget,
            cycleSpend = snapshot.currentCycle.totalSpend,
            cycleRemainder = snapshot.currentCycle.remainder,
            canSpendPerDay = snapshot.currentCycle.canSpendPerDay,
            daysLeft = snapshot.currentCycle.daysLeft,
            accountBalances = snapshot.accounts.associate { it.name to it.currentBalance },
            loanBalances = snapshot.loans.associate { it.name to it.outstanding },
            cardDues = snapshot.creditCards.associate { it.cardName to (it.billedAmount to it.unbilledAmount) },
            currentCycleTransactions = currentCycleTxs,
            recentTransactions = recentTxs,
            expenseTracker = snapshot.expenseTracker.associate { it.subCategory to it.currentMonthCost },
            sips = snapshot.sips.map {
                OfflineChatSipSummary(
                    fundName = it.fundName,
                    role = it.role,
                    currentSip = it.currentSip,
                    currentMonth = it.currentMonth,
                    currentStatus = it.currentStatus,
                    nextSip = it.nextSip,
                    nextMonth = it.nextMonth,
                    nextStatus = it.nextStatus,
                    bankAccount = it.bankAccount,
                    platform = it.platform
                )
            },
            goals = snapshot.goals.map {
                OfflineChatGoalSummary(
                    name = it.name,
                    targetAmount = it.targetAmount,
                    currentAmount = it.currentAmount,
                    resolvedCurrent = it.resolvedCurrent,
                    achievedPercent = it.achievedPercent,
                    contributionJson = it.contributionJson
                )
            },
            policies = snapshot.insurance.map {
                OfflineChatPolicySummary(
                    policyNumber = it.policyNumber,
                    subCategory = it.subCategory,
                    category = it.category,
                    premiumAmount = it.premiumAmount,
                    sumAssured = it.sumAssured,
                    formattedDueDate = it.formattedDueDate,
                    dueDate = it.dueDate,
                    lastPaid = it.lastPaid,
                    installmentsRemaining = it.installmentsRemaining,
                    daysRemaining = it.daysRemaining,
                    isMatured = it.isMatured
                )
            },
            holdings = snapshot.holdings.map {
                OfflineChatHoldingSummary(
                    schemeName = it.schemeName,
                    schemeCode = it.schemeCode,
                    schemeId = it.schemeId,
                    units = it.units,
                    investedValue = it.investedValue,
                    currentValue = it.currentValue,
                    returns = it.returns,
                    absReturn = it.absReturn,
                    oneDayChange = it.oneDayChange
                )
            }
        )
    }

    LaunchedEffect(session.messages.size) {
        if (session.messages.isNotEmpty()) {
            listState.animateScrollToItem(session.messages.lastIndex)
        }
    }

    fun executeAction(act: OfflineChatAction) {
        actions.onHapticConfirm()
        when (act) {
            is OfflineChatAction.DeleteTransaction -> {
                val tx = snapshot.transactions.firstOrNull {
                    (act.txSyncId.isNotBlank() && it.syncId == act.txSyncId) || (act.txId != 0L && it.id == act.txId)
                }
                if (tx != null) actions.onDeleteTransaction(tx)
            }
            is OfflineChatAction.UpdateSipStatus -> {
                val sip = snapshot.sips.firstOrNull { it.fundName.equals(act.fundName, true) }
                if (sip != null) actions.onUpdateSipStatus(sip, act.whichMonth, act.status)
            }
            is OfflineChatAction.AdvanceSipCycle -> {
                val sip = snapshot.sips.firstOrNull { it.fundName.equals(act.fundName, true) }
                if (sip != null) actions.onAdvanceSipCycle(sip)
            }
            is OfflineChatAction.AddSip -> {
                actions.onSaveSip(
                    SipDraft(
                        fundName = act.fundName,
                        role = act.role,
                        currentSip = act.monthlyAmount,
                        currentMonth = snapshot.currentCycle.cycleMonth.ifBlank { "Current" },
                        currentStatus = "Not Paid",
                        nextSip = act.monthlyAmount,
                        nextMonth = "",
                        nextStatus = "Not Paid",
                        bankAccount = act.bankAccount,
                        platform = act.platform
                    ),
                    isEdit = false
                )
            }
            is OfflineChatAction.DeleteSip -> actions.onDeleteSip(act.fundName)
            is OfflineChatAction.MarkCardPaid -> {
                val card = snapshot.creditCards.firstOrNull { it.cardName.equals(act.cardName, true) }
                if (card != null) actions.onMarkCardPaid(card)
            }
            is OfflineChatAction.MarkCardBilled -> {
                val card = snapshot.creditCards.firstOrNull { it.cardName.equals(act.cardName, true) }
                if (card != null) actions.onMarkCardBilled(card)
            }
            is OfflineChatAction.SaveCreditCard -> {
                val existing = snapshot.creditCards.firstOrNull { it.cardName.equals(act.cardName, true) }
                val draft = CardDraft(
                    cardName = existing?.cardName ?: act.cardName,
                    billedAmount = if (act.billedAmount > 0 || !act.isEdit) act.billedAmount else (existing?.billedAmount ?: 0.0),
                    unbilledAmount = existing?.unbilledAmount ?: act.unbilledAmount,
                    dueDate = act.dueDate.ifBlank { existing?.dueDate.orEmpty() },
                    status = if (act.billedAmount <= 0.01 && !act.isEdit) "Paid" else "Unpaid"
                )
                if (existing != null || act.isEdit) actions.onUpdateCreditCard(draft)
                else actions.onAddCreditCard(draft)
            }
            is OfflineChatAction.SaveGoal -> {
                actions.onSaveGoal(
                    GoalDraft(
                        oldName = act.oldName,
                        name = act.name,
                        targetAmount = act.targetAmount,
                        currentAmount = act.currentAmount,
                        contributionJson = act.contributionJson
                    )
                )
            }
            is OfflineChatAction.DeleteGoal -> actions.onDeleteGoal(act.goalName)
            is OfflineChatAction.MarkPolicyPaid -> {
                val pol = snapshot.insurance.firstOrNull { it.policyNumber.equals(act.policyNumber, true) }
                val curRem = pol?.installmentsRemaining?.trim()?.toIntOrNull()
                val nextRem = if (curRem != null && curRem > 0) (curRem - 1).toString() else pol?.installmentsRemaining.orEmpty()
                actions.onUpdatePolicy(
                    PolicyDraft(
                        policyNumber = act.policyNumber,
                        birthDate = pol?.birthDate.orEmpty(),
                        subCategory = pol?.subCategory ?: act.policyTitle,
                        category = pol?.category.orEmpty(),
                        premiumAmount = pol?.premiumAmount ?: act.premiumAmount,
                        sumAssured = pol?.sumAssured ?: 0.0,
                        dueDate = act.nextDueDate,
                        lastPaid = FinanceCoreMath.todayIstString(),
                        lastDate = pol?.lastDate.orEmpty(),
                        installmentsRemaining = nextRem,
                        notes = pol?.notes.orEmpty()
                    )
                )
            }
            is OfflineChatAction.AddPolicy -> {
                actions.onAddPolicy(
                    PolicyDraft(
                        policyNumber = act.policyNumber,
                        birthDate = "",
                        subCategory = act.subCategory,
                        category = act.category,
                        premiumAmount = act.premiumAmount,
                        sumAssured = act.sumAssured,
                        dueDate = act.dueDate,
                        lastPaid = "",
                        lastDate = "",
                        installmentsRemaining = "",
                        notes = ""
                    )
                )
            }
            is OfflineChatAction.AddCategory -> actions.onAddCategory(CategoryDraft(act.categoryName, act.subCategory))
            is OfflineChatAction.DeleteCategory -> actions.onDeleteCategory(act.categoryName, act.subCategory)
            is OfflineChatAction.SaveAccount -> actions.onSaveAccount(AccountDraft(act.oldName, act.name, act.openingBalance))
            is OfflineChatAction.DeleteAccount -> actions.onDeleteAccount(act.name)
            is OfflineChatAction.SaveLoan -> actions.onSaveLoan(LoanDraft(act.oldName, act.name, act.openingBalance, act.interestRate, act.isDebt))
            is OfflineChatAction.DeleteLoan -> actions.onDeleteLoan(act.name)
            is OfflineChatAction.SaveCycleBudget -> {
                actions.onSaveCycleBudget(BudgetDraft(act.year, act.monthNumber, act.monthName, act.budget, act.cycleStartDay))
            }
            is OfflineChatAction.AddMfTrade -> {
                actions.onAddMfTransaction(
                    MfTxDraft(
                        schemeName = act.schemeName,
                        schemeCode = act.schemeCode,
                        schemeId = act.schemeId,
                        date = act.date,
                        fundCategory = "Equity",
                        fundSubCategory = "",
                        platform = act.platform,
                        subCategory = "Mutual Fund",
                        folioNumber = "",
                        amount = act.amount,
                        actualInvested = if (act.units < 0) 0.0 else act.amount,
                        units = act.units,
                        nav = act.nav
                    )
                )
            }
            is OfflineChatAction.AppUtility -> {
                when (act.command) {
                    "SYNC" -> {
                        if (sheetSyncEnabled) actions.onSync(true)
                        else { onDismiss(); onOpenPeerSync() }
                    }
                    "PRIVACY" -> actions.onTogglePrivacy()
                    "THEME" -> actions.onToggleTheme()
                    "LOCK" -> { onDismiss(); onLockNow() }
                    "TAB_OVERVIEW" -> { onDismiss(); onNavigateTab(FinMngrTab.OVERVIEW) }
                    "TAB_CYCLE" -> { onDismiss(); onNavigateTab(FinMngrTab.CYCLE) }
                    "TAB_HOLDINGS" -> { onDismiss(); onNavigateTab(if (holdingsEnabled) FinMngrTab.HOLDINGS else FinMngrTab.OVERVIEW) }
                    "TAB_LEDGER" -> { onDismiss(); onNavigateTab(FinMngrTab.LEDGER) }
                    "TAB_ACCOUNTS" -> { onDismiss(); onNavigateAccountsSection(PlanningSection.ALL) }
                    "TAB_BANKS" -> { onDismiss(); onNavigateAccountsSection(PlanningSection.BANKS) }
                    "TAB_LOANS" -> { onDismiss(); onNavigateAccountsSection(PlanningSection.LOANS) }
                    "TAB_CARDS" -> { onDismiss(); onNavigateAccountsSection(PlanningSection.CARDS) }
                    "TAB_SIPS" -> { onDismiss(); onNavigateAccountsSection(PlanningSection.SIPS) }
                    "TAB_GOALS" -> { onDismiss(); onNavigateAccountsSection(PlanningSection.GOALS) }
                    "TAB_INSURANCE" -> { onDismiss(); onNavigateAccountsSection(PlanningSection.INSURANCE) }
                    "OPEN_QUEUE" -> { onDismiss(); onOpenQueue() }
                    "OPEN_CATEGORIES" -> { onDismiss(); onOpenCategories() }
                    "OPEN_PEER_SYNC" -> { onDismiss(); onOpenPeerSync() }
                    "OPEN_THEMES" -> { onDismiss(); onOpenThemes() }
                    "OPEN_GUIDE" -> { onDismiss(); onOpenGuide() }
                    "START_TOUR" -> { onDismiss(); onStartTour() }
                }
            }
        }
    }

    fun sendText(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        session.messages.add(
            OfflineChatUiMessage(
                id = session.nextMessageId(),
                isUser = true,
                text = trimmed
            )
        )
        val reply = OfflineChatEngine.parseAndRespond(trimmed, chatContext)
        val nextSuggestions = OfflineChatEngine.followUpSuggestions(reply, chatContext)
        session.messages.add(
            OfflineChatUiMessage(
                id = session.nextMessageId(),
                isUser = false,
                text = reply.message,
                draft = reply.draft,
                action = reply.action,
                suggestedSources = reply.suggestedSources,
                followUpSuggestions = nextSuggestions
            )
        )
        input = ""
    }

    LaunchedEffect(initialPrompt) {
        val prompt = initialPrompt?.trim().orEmpty()
        if (prompt.isNotEmpty()) {
            sendText(prompt)
            onConsumeInitialPrompt()
        }
    }

    AdaptiveDialogSheet(
        onDismissRequest = onDismiss,
        maxWidth = 600.dp,
        maxHeight = 760.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF0D9488), Color(0xFF4F46E5), Color(0xFF7E22CE)),
                            start = Offset.Zero,
                            end = Offset(980f, 220f)
                        )
                    )
            ) {
                DecorativeCardOrbs(Modifier.matchParentSize(), alpha = 0.90f)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Color.White.copy(alpha = 0.20f))
                                .border(0.9.dp, Color.White.copy(alpha = 0.36f), RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(FinMngrIcons.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text("Private Chat Assistant", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(FinMngrIcons.Lock, contentDescription = null, tint = Color(0xFFB5FFE8), modifier = Modifier.size(11.dp))
                                Text("100% Offline • Zero data leaves device", color = Color(0xFFD9FFF3), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (session.messages.isNotEmpty()) {
                            IconButton(
                                onClick = { session.clear() },
                                modifier = Modifier.size(34.dp).platformHandPointer()
                            ) {
                                Icon(FinMngrIcons.DeleteSweep, contentDescription = "Clear chat", tint = Color.White.copy(alpha = 0.88f), modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(34.dp).platformHandPointer()
                        ) {
                            Icon(FinMngrIcons.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Column(modifier = Modifier.padding(16.dp)) {

                if (session.messages.isEmpty()) {
                    val sampleAcc = snapshot.accounts.firstOrNull()?.name ?: "HDFC"
                    val secondAcc = snapshot.accounts.getOrNull(1)?.name ?: "SBI"
                    val firstSip = snapshot.sips.firstOrNull()?.fundName?.split(" ")?.take(2)?.joinToString(" ")
                    val dueCard = snapshot.creditCards.firstOrNull { it.isOverdue || it.isDueSoon || it.billedAmount > 0.01 }?.cardName
                    val duePolicy = snapshot.reminders.firstOrNull { it.kind != "CARD" }?.policyRef?.policyNumber
                    val starters = remember(sampleAcc, secondAcc, firstSip, dueCard, duePolicy, holdingsEnabled) {
                        buildList {
                            if (!dueCard.isNullOrBlank()) add("Mark $dueCard card paid")
                            if (!duePolicy.isNullOrBlank()) add("Mark policy $duePolicy paid")
                            add("450 swiggy $sampleAcc")
                            add("Transfer 5k from $sampleAcc to $secondAcc")
                            if (!firstSip.isNullOrBlank()) add("Mark $firstSip sip paid")
                            if (holdingsEnabled) add("Holdings summary?")
                            add("Top spending?")
                            add("Choose theme")
                        }.take(6)
                    }
                    val welcomeGlow = p.accentCyan.copy(alpha = if (p.isDark) 0.11f else 0.09f)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(p.bgCardSecondary.copy(alpha = if (p.isDark) 0.65f else 0.85f))
                            .drawWithCache {
                                val radial = Brush.radialGradient(
                                    colors = listOf(welcomeGlow, Color.Transparent),
                                    center = Offset(size.width * 0.85f, size.height * 0.15f),
                                    radius = (size.width * 0.72f).coerceAtLeast(1f)
                                )
                                onDrawBehind { drawRect(radial) }
                            }
                            .border(BorderStroke(0.75.dp, p.border), RoundedCornerShape(16.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                "Ask or log anything offline",
                                color = p.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "Add entries, mark cards or SIPs paid, or check budget — zero cloud or external AI calls.",
                                color = p.textSecondary,
                                fontSize = 11.5.sp
                            )
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            starters.forEach { sample ->
                                PillChip(
                                    label = sample,
                                    textColor = p.accentCyan,
                                    containerColor = p.bgCard,
                                    borderColor = p.borderLuminous,
                                    onClick = { sendText(sample) }
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(session.messages, key = { _, m -> m.id }) { idx, msg ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
                            ) {
                                val bubbleShape = if (msg.isUser) {
                                    RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 5.dp)
                                } else {
                                    RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 5.dp, bottomEnd = 20.dp)
                                }
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    if (!msg.isUser) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(Brush.linearGradient(listOf(p.violet, p.sky))),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(FinMngrIcons.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .widthIn(max = 460.dp)
                                            .clip(bubbleShape)
                                            .then(
                                                if (msg.isUser) {
                                                    Modifier.background(
                                                        Brush.linearGradient(listOf(Color(0xFF0284C7), Color(0xFF4F46E5)))
                                                    )
                                                } else {
                                                    Modifier
                                                        .background(p.bgCardSecondary)
                                                        .border(0.8.dp, p.borderLuminous.copy(alpha = 0.65f), bubbleShape)
                                                }
                                            )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = msg.text,
                                                color = if (msg.isUser) Color.White else p.textPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = if (msg.isUser) FontWeight.SemiBold else FontWeight.Normal
                                            )

                                        val draft = msg.draft
                                        if (draft != null && !msg.isDismissed) {
                                            ChatDraftPreviewCard(
                                                draft = draft,
                                                privacyMasked = privacyMasked,
                                                isSaved = msg.isSaved,
                                                suggestedSources = msg.suggestedSources,
                                                onPickSource = { opt ->
                                                    val updatedDraft = draft.copy(
                                                        account = opt.account,
                                                        loans = opt.loan,
                                                        taggedCreditCard = opt.taggedCard
                                                    )
                                                    val updatedMsg = if (updatedDraft.hasDestination) {
                                                        "Ready to log ${updatedDraft.type}: ${FinanceCoreMath.formatInrCompact(updatedDraft.amount)} from ${updatedDraft.sourceDisplay} → ${updatedDraft.destinationDisplay}."
                                                    } else {
                                                        "Ready to log ${updatedDraft.type}: ${FinanceCoreMath.formatInrCompact(updatedDraft.amount)} (${updatedDraft.subCategory}) via ${updatedDraft.sourceDisplay}."
                                                    }
                                                    session.messages[idx] = msg.copy(
                                                        text = updatedMsg,
                                                        draft = updatedDraft,
                                                        suggestedSources = emptyList()
                                                    )
                                                },
                                                onConfirmSave = {
                                                    actions.onHapticConfirm()
                                                    actions.onSaveTransaction(draft.toTxDraft())
                                                    session.messages[idx] = msg.copy(
                                                        isSaved = true,
                                                        suggestedSources = emptyList()
                                                    )
                                                },
                                                onEditInForm = {
                                                    onDismiss()
                                                    onEditDraftInForm(draft.toTxDraft())
                                                },
                                                onDismissDraft = {
                                                    session.messages[idx] = msg.copy(isDismissed = true)
                                                }
                                            )
                                        }

                                        val act = msg.action
                                        if (act != null && !msg.isDismissed) {
                                            ChatActionConfirmCard(
                                                action = act,
                                                isApplied = msg.isSaved,
                                                onConfirm = {
                                                    executeAction(act)
                                                    session.messages[idx] = msg.copy(isSaved = true)
                                                },
                                                onDismissAction = {
                                                    session.messages[idx] = msg.copy(isDismissed = true)
                                                }
                                            )
                                        }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val latestSuggestions = remember(session.messages.size, chatContext) {
                        session.messages.lastOrNull { !it.isUser }?.followUpSuggestions
                            ?.takeIf { it.isNotEmpty() }
                            ?: OfflineChatEngine.followUpSuggestions(null, chatContext)
                    }
                    if (latestSuggestions.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                "Suggested next",
                                color = p.textMuted,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(latestSuggestions, key = { it }) { sample ->
                                    PillChip(
                                        label = sample,
                                        textColor = p.accentCyan,
                                        containerColor = p.bgPill,
                                        borderColor = p.borderLuminous,
                                        onClick = { sendText(sample) }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    var chatFocused by remember { mutableStateOf(false) }
                    val fontFamily = FinMngrThemeTokens.fontFamily
                    val inputState = rememberTextFieldState(initialText = input)
                    var lastEmitted by remember { mutableStateOf(input) }
                    val latestInput by rememberUpdatedState(input)
                    LaunchedEffect(input) {
                        if (input != lastEmitted && inputState.text.toString() != input) {
                            lastEmitted = input
                            inputState.setTextAndPlaceCursorAtEnd(input)
                        } else if (input == inputState.text.toString()) {
                            lastEmitted = input
                        }
                    }
                    LaunchedEffect(inputState) {
                        snapshotFlow { inputState.text.toString() }.collect { current ->
                            if (current != lastEmitted && current != latestInput) {
                                lastEmitted = current
                                input = current
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = p.bgCardSecondary,
                        border = BorderStroke(
                            if (chatFocused) 1.25.dp else 0.75.dp,
                            if (chatFocused) p.accentCyan.copy(alpha = 0.75f) else p.border
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (inputState.text.isEmpty()) {
                                Text(
                                    "e.g. \"320 coffee hdfc\" or \"budget left?\"",
                                    color = p.textMuted,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                state = inputState,
                                lineLimits = TextFieldLineLimits.SingleLine,
                                textStyle = TextStyle(
                                    color = p.textPrimary,
                                    fontSize = 13.sp,
                                    fontFamily = fontFamily,
                                    fontWeight = FontWeight.Normal
                                ),
                                cursorBrush = SolidColor(p.accentCyan),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                onKeyboardAction = { sendText(inputState.text.toString()) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .optionalFocusRequester(inputFocus)
                                    .onFocusChanged { chatFocused = it.isFocused }
                                    .onPreviewKeyEvent { ev ->
                                        if (ev.type == KeyEventType.KeyDown && ev.key == Key.Enter) {
                                            sendText(inputState.text.toString())
                                            true
                                        } else {
                                            false
                                        }
                                    }
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (input.isNotBlank()) p.accentCyan else p.bgPill,
                        border = BorderStroke(0.8.dp, if (input.isNotBlank()) p.accentCyan else p.border),
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .platformHandPointer()
                            .clickable(enabled = input.isNotBlank()) { sendText(input) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                FinMngrIcons.Send,
                                contentDescription = "Send",
                                tint = if (input.isNotBlank()) p.onColor(p.accentCyan) else p.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatDraftPreviewCard(
    draft: OfflineChatDraft,
    privacyMasked: Boolean,
    isSaved: Boolean,
    suggestedSources: List<OfflineSourceOption>,
    onPickSource: (OfflineSourceOption) -> Unit,
    onConfirmSave: () -> Unit,
    onEditInForm: () -> Unit,
    onDismissDraft: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val typeColor = when (draft.type) {
        "Income" -> p.mint
        "Do not Consider" -> p.sky
        else -> p.rose
    }
    val typeBg = when (draft.type) {
        "Income" -> p.greenBg
        "Do not Consider" -> p.blueBg
        else -> p.redBg
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = p.bgCard,
        border = BorderStroke(1.dp, if (isSaved) p.mint.copy(alpha = 0.55f) else p.borderLuminous),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    PillChip(
                        label = if (draft.type == "Do not Consider") "Transfer" else draft.type,
                        textColor = typeColor,
                        containerColor = typeBg
                    )
                    PillChip(
                        label = draft.subCategory,
                        textColor = p.textPrimary,
                        containerColor = p.bgPill
                    )
                }
                TnumText(
                    text = FinMngrFormat.formatInr(abs(draft.amount), privacyMasked),
                    color = typeColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (draft.hasDestination) {
                        "From ${draft.sourceDisplay} → ${draft.destinationDisplay}"
                    } else {
                        "Source: ${draft.sourceDisplay}"
                    },
                    color = if (draft.hasSource) p.textPrimary else p.amber,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${draft.date} • Cycle ${draft.month}/${draft.year} • ${draft.description}",
                    color = p.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!isSaved && suggestedSources.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    suggestedSources.forEach { opt ->
                        PillChip(
                            label = opt.label,
                            textColor = p.sky,
                            containerColor = p.blueBg,
                            borderColor = p.sky.copy(alpha = 0.4f),
                            onClick = { onPickSource(opt) }
                        )
                    }
                }
            }

            if (isSaved) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(FinMngrIcons.CheckCircle, contentDescription = null, tint = p.mint, modifier = Modifier.size(16.dp))
                    Text("Saved to ledger", color = p.mint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        enabled = draft.hasSource,
                        onClick = onConfirmSave,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan)
                    ) {
                        Text("Save", color = p.onColor(p.accentCyan), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onEditInForm,
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Icon(FinMngrIcons.Edit, contentDescription = null, tint = p.sky, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit in Form", color = p.sky, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onDismissDraft,
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Text("Dismiss", color = p.textMuted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatActionConfirmCard(
    action: OfflineChatAction,
    isApplied: Boolean,
    onConfirm: () -> Unit,
    onDismissAction: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val accent = if (action.isDestructive) p.rose else p.mint
    val badgeBg = if (action.isDestructive) p.redBg else p.greenBg

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = p.bgCard,
        border = BorderStroke(1.dp, if (isApplied) p.mint.copy(alpha = 0.55f) else p.borderLuminous),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PillChip(
                    label = action.badge,
                    textColor = accent,
                    containerColor = badgeBg
                )
            }
            Text(action.title, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            if (action.subtitle.isNotBlank()) {
                Text(action.subtitle, color = p.textSecondary, fontSize = 11.5.sp)
            }
            if (isApplied) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(FinMngrIcons.CheckCircle, contentDescription = null, tint = p.mint, modifier = Modifier.size(16.dp))
                    Text("Applied", color = p.mint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = onConfirm,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (action.isDestructive) p.rose else p.accentCyan
                        )
                    ) {
                        Text(
                            text = if (action.isDestructive) "Confirm Delete" else "Confirm",
                            color = if (action.isDestructive) p.onColor(p.rose) else p.onColor(p.accentCyan),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = onDismissAction,
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Text("Dismiss", color = p.textMuted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
