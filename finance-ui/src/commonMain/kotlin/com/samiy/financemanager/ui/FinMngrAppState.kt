package com.samiy.financemanager.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samiy.financemanager.core.PeerDiscoveryInfo
import com.samiy.financemanager.core.PeerSyncProtocol
import com.samiy.financemanager.ui.components.AnimatedLinearProgressBar
import com.samiy.financemanager.ui.components.ConfirmActionDialog
import com.samiy.financemanager.ui.components.LocalTourAnchors
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.components.TourAnchorRegistry
import com.samiy.financemanager.ui.components.TourTarget
import com.samiy.financemanager.ui.components.tourAnchor
import com.samiy.financemanager.ui.dialogs.AccountFormDialog
import com.samiy.financemanager.ui.dialogs.AccountTransactionsDialog
import com.samiy.financemanager.ui.dialogs.AddMfTransactionDialog
import com.samiy.financemanager.ui.dialogs.AppUpdateDialog
import com.samiy.financemanager.ui.dialogs.BudgetFormDialog
import com.samiy.financemanager.ui.dialogs.CardFormDialog
import com.samiy.financemanager.ui.dialogs.CardTransactionsDialog
import com.samiy.financemanager.ui.dialogs.CategoryManagerDialog
import com.samiy.financemanager.ui.dialogs.ChangePinDialog
import com.samiy.financemanager.ui.dialogs.ChatAssistantDialog
import com.samiy.financemanager.ui.dialogs.OfflineChatSessionState
import com.samiy.financemanager.ui.dialogs.CommandPaletteDialog
import com.samiy.financemanager.ui.dialogs.GoalContributionsDialog
import com.samiy.financemanager.ui.dialogs.GoalFormDialog
import com.samiy.financemanager.ui.dialogs.GuidedTourOverlay
import com.samiy.financemanager.ui.dialogs.GuidedTourStep
import com.samiy.financemanager.ui.dialogs.buildGuidedTourSteps
import com.samiy.financemanager.ui.dialogs.LoanFormDialog
import com.samiy.financemanager.ui.dialogs.LoanTransactionsDialog
import com.samiy.financemanager.ui.dialogs.MfHistoryDialog
import com.samiy.financemanager.ui.dialogs.PeerSyncDialog
import com.samiy.financemanager.ui.dialogs.PinLockGate
import com.samiy.financemanager.ui.dialogs.PolicyFormDialog
import com.samiy.financemanager.ui.dialogs.QueueInspectorDialog
import com.samiy.financemanager.ui.dialogs.ShortcutsHelpDialog
import com.samiy.financemanager.ui.dialogs.SipFormDialog
import com.samiy.financemanager.ui.dialogs.ThemePickerDialog
import com.samiy.financemanager.ui.dialogs.TransactionDetailsDialog
import com.samiy.financemanager.ui.dialogs.TransactionFormDialog
import com.samiy.financemanager.ui.dialogs.UserGuideDialog
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.FinMngrHostCallbacks
import com.samiy.financemanager.ui.model.FinMngrHostState
import com.samiy.financemanager.ui.model.FinMngrTab
import com.samiy.financemanager.ui.model.FinMngrUiActions
import com.samiy.financemanager.ui.model.TxDraft
import com.samiy.financemanager.ui.model.UiAccount
import com.samiy.financemanager.ui.model.UiCreditCard
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiGoal
import com.samiy.financemanager.ui.model.UiHolding
import com.samiy.financemanager.ui.model.UiInsurance
import com.samiy.financemanager.ui.model.UiLoan
import com.samiy.financemanager.ui.model.UiMfTransaction
import com.samiy.financemanager.ui.model.UiSip
import com.samiy.financemanager.ui.model.UiTransaction
import com.samiy.financemanager.ui.model.UiUpdateInfo
import com.samiy.financemanager.ui.screens.AccountsPlanningScreen
import com.samiy.financemanager.ui.screens.CycleBudgetScreen
import com.samiy.financemanager.ui.screens.HoldingsScreen
import com.samiy.financemanager.ui.screens.LedgerScreen
import com.samiy.financemanager.ui.screens.OverviewScreen
import com.samiy.financemanager.ui.screens.PlanningSection
import com.samiy.financemanager.ui.theme.FinMngrTheme
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens

@Stable

internal class FinMngrModalState {
    var ledgerSearch by mutableStateOf("")
    var ledgerCycleFilterReq by mutableStateOf<String?>(null)
    var ledgerSubCatFilterReq by mutableStateOf<String?>(null)
    var ledgerSourceFilterReq by mutableStateOf<String?>(null)
    var ledgerFilterTrigger by mutableIntStateOf(0)
    var accountsSectionReq by mutableStateOf<PlanningSection?>(null)
    var accountsScrollTargetReq by mutableStateOf<String?>(null)
    var accountsSectionTrigger by mutableIntStateOf(0)

    var showTxDialog by mutableStateOf(false)
    var editingTx by mutableStateOf<UiTransaction?>(null)
    var duplicateTx by mutableStateOf<UiTransaction?>(null)
    var chatInitialDraft by mutableStateOf<TxDraft?>(null)
    var txFormTitle by mutableStateOf<String?>(null)
    var txInitialAccount by mutableStateOf("")
    var txInitialLoan by mutableStateOf("")
    var txInitialTaggedCard by mutableStateOf("")
    var inspectingTx by mutableStateOf<UiTransaction?>(null)
    var confirmDeleteTx by mutableStateOf<UiTransaction?>(null)
    var showChatDialog by mutableStateOf(false)
    var chatInitialPrompt by mutableStateOf<String?>(null)
    val chatSession = OfflineChatSessionState()
    var showGuideDialog by mutableStateOf(false)
    var guideMandatoryPending by mutableStateOf(false)
    var guidedTourActive by mutableStateOf(false)
    var snoozedUpdatePopupVer by mutableStateOf<String?>(null)
    var guidedTourStep by mutableIntStateOf(0)

    fun startTour(
        steps: List<GuidedTourStep>,
        onSelectTab: (FinMngrTab) -> Unit,
        startStep: Int = 0
    ) {
        if (steps.isEmpty()) return
        val clamped = startStep.coerceIn(0, steps.lastIndex)
        val step = steps[clamped]
        guidedTourStep = clamped
        guidedTourActive = true
        if (step.planningSection != null || step.scrollTarget != null) {
            accountsSectionReq = step.planningSection ?: PlanningSection.ALL
            accountsScrollTargetReq = step.scrollTarget
            accountsSectionTrigger += 1
        }
        onSelectTab(step.tab)
    }

    var showAddMfDialog by mutableStateOf(false)
    var mfPreselectScheme by mutableStateOf<String?>(null)
    var mfPreselectSubCategory by mutableStateOf<String?>(null)
    var showMfHistoryDialog by mutableStateOf(false)
    var mfHistoryHolding by mutableStateOf<UiHolding?>(null)
    var confirmDeleteMf by mutableStateOf<UiMfTransaction?>(null)

    var showSipDialog by mutableStateOf(false)
    var editingSip by mutableStateOf<UiSip?>(null)
    var confirmDeleteSip by mutableStateOf<UiSip?>(null)

    var showCardDialog by mutableStateOf(false)
    var editingCard by mutableStateOf<UiCreditCard?>(null)

    var showGoalDialog by mutableStateOf(false)
    var editingGoal by mutableStateOf<UiGoal?>(null)
    var inspectingGoal by mutableStateOf<UiGoal?>(null)
    var confirmDeleteGoal by mutableStateOf<UiGoal?>(null)

    var showPolicyDialog by mutableStateOf(false)
    var editingPolicy by mutableStateOf<UiInsurance?>(null)
    var policyAutoMarkPaid by mutableStateOf(false)

    var inspectingAccount by mutableStateOf<UiAccount?>(null)
    var inspectingLoan by mutableStateOf<UiLoan?>(null)
    var inspectingCard by mutableStateOf<UiCreditCard?>(null)
    var showQueueDialog by mutableStateOf(false)
    var showPeerSyncDialog by mutableStateOf(false)
    var showChangePinDialog by mutableStateOf(false)
    var showThemePickerDialog by mutableStateOf(false)
    var showCategoryManager by mutableStateOf(false)
    var showAccountDialog by mutableStateOf(false)
    var editingAccount by mutableStateOf<UiAccount?>(null)
    var confirmDeleteAccount by mutableStateOf<UiAccount?>(null)
    var showLoanDialog by mutableStateOf(false)
    var editingLoan by mutableStateOf<UiLoan?>(null)
    var confirmDeleteLoan by mutableStateOf<UiLoan?>(null)
    var showBudgetDialog by mutableStateOf(false)

    fun openAddTx(account: String = "", loan: String = "", taggedCard: String = "") {
        editingTx = null
        duplicateTx = null
        chatInitialDraft = null
        txFormTitle = null
        txInitialAccount = account
        txInitialLoan = loan
        txInitialTaggedCard = taggedCard
        showTxDialog = true
    }

    fun openEditTx(tx: UiTransaction) {
        editingTx = tx
        duplicateTx = null
        chatInitialDraft = null
        txFormTitle = null
        txInitialAccount = ""
        txInitialLoan = ""
        txInitialTaggedCard = ""
        showTxDialog = true
    }

    fun openDuplicateTx(tx: UiTransaction) {
        editingTx = null
        duplicateTx = tx
        chatInitialDraft = null
        txFormTitle = null
        txInitialAccount = ""
        txInitialLoan = ""
        txInitialTaggedCard = ""
        showTxDialog = true
    }

    fun openDraftTx(draft: TxDraft, formTitle: String? = null) {
        editingTx = null
        duplicateTx = null
        chatInitialDraft = draft
        txFormTitle = formTitle
        txInitialAccount = ""
        txInitialLoan = ""
        txInitialTaggedCard = ""
        showTxDialog = true
    }

    fun openLedgerFiltered(
        cycle: String? = null,
        subCategory: String? = null,
        source: String? = null
    ) {
        ledgerCycleFilterReq = cycle
        ledgerSubCatFilterReq = subCategory
        ledgerSourceFilterReq = source
        ledgerFilterTrigger += 1
    }

    fun openAddMf(preselect: String? = null, preselectSubCategory: String? = null) {
        mfPreselectScheme = preselect
        mfPreselectSubCategory = preselectSubCategory
        showAddMfDialog = true
    }
}

