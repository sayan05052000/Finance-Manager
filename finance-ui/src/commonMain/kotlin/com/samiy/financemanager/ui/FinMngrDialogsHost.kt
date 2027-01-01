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
import com.samiy.financemanager.ui.dialogs.CashflowCalendarDialog
import com.samiy.financemanager.ui.dialogs.CategoryManagerDialog
import com.samiy.financemanager.ui.dialogs.WhatIfSimulatorDialog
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

@Composable
internal fun FinMngrDialogsHost(
    modal: FinMngrModalState,
    snapshot: UiDatabaseSnapshot,
    actions: FinMngrUiActions,
    privacyMasked: Boolean,
    onSelectTab: (FinMngrTab) -> Unit,
    showCommandPalette: Boolean,
    onDismissCommandPalette: () -> Unit,
    showShortcutsHelp: Boolean,
    onDismissShortcutsHelp: () -> Unit,
    hasPin: Boolean,
    onSetPin: (currentPin: String?, newPin: String) -> String?,
    onLockNow: () -> Unit,
    peerHostIps: List<String>,
    peerHostPort: Int,
    peerPairingCode: String,
    onRefreshPairingCode: () -> Unit,
    onDiscoverPeers: suspend () -> List<PeerDiscoveryInfo>,
    onIsPeerPaired: (deviceId: String) -> Boolean,
    onSyncWithPeer: suspend (hostIp: String, port: Int, pairingCode: String?) -> Result<String>,
    signedInEmail: String,
    authLabel: String,
    sheetSyncEnabled: Boolean,
    driveSyncEnabled: Boolean,
    allowVitalTableManagement: Boolean,
    tourSteps: List<GuidedTourStep>,
    onToggleDriveSync: ((Boolean) -> Unit)?,
    onSyncGoogleDrive: (suspend () -> Result<String>)?,
    onOpenGoogleSetup: (() -> Unit)?,
    onMarkUserGuideSeen: () -> Unit = {},
    availableUpdate: UiUpdateInfo? = null,
    updateProgress: Int? = null,
    updateStatusMessage: String? = null,
    updateError: String? = null,
    onInstallUpdate: ((UiUpdateInfo) -> Unit)? = null,
    onOpenUpdateFallbackUrl: ((String) -> Unit)? = null,
    onCheckForUpdate: (() -> Unit)? = null
) {
    if (modal.showTxDialog) {
        TransactionFormDialog(
            snapshot = snapshot,
            existing = modal.editingTx,
            privacyMasked = privacyMasked,
            duplicateFrom = modal.duplicateTx,
            initialDraft = modal.chatInitialDraft,
            initialFormTitle = modal.txFormTitle,
            initialAccount = modal.txInitialAccount,
            initialLoan = modal.txInitialLoan,
            initialTaggedCard = modal.txInitialTaggedCard,
            allowVitalTableManagement = allowVitalTableManagement,
            onOpenCategories = {
                modal.showTxDialog = false
                modal.showCategoryManager = true
            },
            onOpenAddAccount = {
                modal.showTxDialog = false
                modal.editingAccount = null
                modal.showAccountDialog = true
            },
            onOpenAddLoan = {
                modal.showTxDialog = false
                modal.editingLoan = null
                modal.showLoanDialog = true
            },
            onOpenChatAssistant = {
                modal.showTxDialog = false
                modal.chatInitialDraft = null
                modal.showChatDialog = true
            },
            onSubmit = { draft ->
                actions.onHapticConfirm()
                actions.onSaveTransaction(draft)
            },
            onDismiss = {
                modal.showTxDialog = false
                modal.duplicateTx = null
                modal.chatInitialDraft = null
                modal.txFormTitle = null
            }
        )
    }

    if (modal.showChatDialog) {
        ChatAssistantDialog(
            snapshot = snapshot,
            privacyMasked = privacyMasked,
            sheetSyncEnabled = sheetSyncEnabled,
            holdingsEnabled = sheetSyncEnabled,
            allowVitalTableManagement = allowVitalTableManagement,
            session = modal.chatSession,
            actions = actions,
            initialPrompt = modal.chatInitialPrompt,
            onConsumeInitialPrompt = { modal.chatInitialPrompt = null },
            onEditDraftInForm = { draft ->
                modal.openDraftTx(draft)
            },
            onNavigateTab = { tab ->
                onSelectTab(tab)
            },
            onNavigateAccountsSection = { section ->
                modal.accountsSectionReq = section
                modal.accountsScrollTargetReq = null
                modal.accountsSectionTrigger += 1
                onSelectTab(FinMngrTab.ACCOUNTS)
            },
            onOpenQueue = { modal.showQueueDialog = true },
            onOpenCategories = { modal.showCategoryManager = true },
            onOpenPeerSync = { modal.showPeerSyncDialog = true },
            onOpenThemes = { modal.showThemePickerDialog = true },
            onOpenGuide = { modal.showGuideDialog = true },
            onStartTour = { modal.startTour(tourSteps, onSelectTab) },
            onLockNow = onLockNow,
            onDismiss = { modal.showChatDialog = false }
        )
    }

    if (
        availableUpdate != null &&
        availableUpdate.latestVersion != modal.snoozedUpdatePopupVer &&
        !modal.showGuideDialog &&
        !modal.guidedTourActive
    ) {
        AppUpdateDialog(
            update = availableUpdate,
            currentVersion = snapshot.appVersion,
            updateProgress = updateProgress,
            updateStatusMessage = updateStatusMessage,
            updateError = updateError,
            onInstallUpdate = { upd -> onInstallUpdate?.invoke(upd) },
            onOpenFallbackUrl = { url -> onOpenUpdateFallbackUrl?.invoke(url) },
            onSnooze = { modal.snoozedUpdatePopupVer = availableUpdate.latestVersion }
        )
    }

    if (modal.showGuideDialog) {
        val completeMandatory: () -> Unit = {
            if (modal.guideMandatoryPending) {
                modal.guideMandatoryPending = false
                onMarkUserGuideSeen()
            }
        }
        UserGuideDialog(
            sheetSyncEnabled = sheetSyncEnabled,
            holdingsEnabled = sheetSyncEnabled,
            allowVitalTableManagement = allowVitalTableManagement,
            driveSyncEnabled = driveSyncEnabled,
            authLabel = authLabel,
            tourSteps = tourSteps,
            sampleAccount = snapshot.accounts.firstOrNull()?.name.orEmpty(),
            sampleCard = snapshot.creditCards.firstOrNull()?.cardName.orEmpty(),
            sampleSip = snapshot.sips.firstOrNull()?.fundName.orEmpty(),
            isMandatoryWelcome = modal.guideMandatoryPending,
            onStartInteractiveTour = { stepIdx -> modal.startTour(tourSteps, onSelectTab, stepIdx) },
            onTryInChat = { prompt ->
                completeMandatory()
                modal.chatInitialPrompt = prompt
                modal.showChatDialog = true
            },
            onOpenTab = { tab ->
                completeMandatory()
                onSelectTab(tab)
            },
            onCheckForUpdate = onCheckForUpdate?.let { checker ->
                {
                    completeMandatory()
                    checker()
                }
            },
            onCompleteMandatoryGuide = {
                modal.guideMandatoryPending = false
                modal.showGuideDialog = false
                onMarkUserGuideSeen()
            },
            onDismiss = { modal.showGuideDialog = false }
        )
    }

    modal.inspectingTx?.let { tx ->
        TransactionDetailsDialog(
            tx = tx,
            privacyMasked = privacyMasked,
            onEdit = { modal.openEditTx(tx) },
            onDelete = { modal.confirmDeleteTx = tx },
            onDismiss = { modal.inspectingTx = null },
            onDuplicate = { modal.openDuplicateTx(tx) }
        )
    }

    modal.confirmDeleteTx?.let { tx ->
        ConfirmActionDialog(
            title = "Delete Transaction?",
            message = "Remove ${tx.subCategory.ifBlank { tx.type }} (${FinMngrFormat.formatInr(tx.effectiveAmount, privacyMasked)}) from ${tx.formattedDate}?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                actions.onHapticConfirm()
                actions.onDeleteTransaction(tx)
            },
            onDismiss = { modal.confirmDeleteTx = null }
        )
    }

    if (sheetSyncEnabled && modal.showAddMfDialog) {
        AddMfTransactionDialog(
            snapshot = snapshot,
            preselectedScheme = modal.mfPreselectScheme,
            preselectedSubCategory = modal.mfPreselectSubCategory,
            onSubmit = { draft ->
                actions.onHapticConfirm()
                actions.onAddMfTransaction(draft)
            },
            onDismiss = {
                modal.showAddMfDialog = false
                modal.mfPreselectScheme = null
                modal.mfPreselectSubCategory = null
            }
        )
    }

    if (sheetSyncEnabled && modal.showMfHistoryDialog) {
        MfHistoryDialog(
            snapshot = snapshot,
            holdingFilter = modal.mfHistoryHolding,
            privacyMasked = privacyMasked,
            onAddTrade = { pre, subCategory -> modal.openAddMf(pre, subCategory) },
            onDeleteTrade = { mfTx -> modal.confirmDeleteMf = mfTx },
            onDismiss = {
                modal.showMfHistoryDialog = false
                modal.mfHistoryHolding = null
            }
        )
    }

    if (sheetSyncEnabled) {
        modal.confirmDeleteMf?.let { mfTx ->
            ConfirmActionDialog(
                title = "Delete MF Trade?",
                message = "Remove ${mfTx.schemeName} (${FinMngrFormat.formatDecimal(mfTx.units, 3)} units) on ${mfTx.formattedDate}?",
                confirmLabel = "Delete",
                isDestructive = true,
                onConfirm = {
                    actions.onHapticConfirm()
                    actions.onDeleteMfTransaction(mfTx)
                },
                onDismiss = { modal.confirmDeleteMf = null }
            )
        }
    }

    if (modal.showSipDialog) {
        SipFormDialog(
            snapshot = snapshot,
            existing = modal.editingSip,
            onSubmit = { draft, isEdit ->
                actions.onHapticConfirm()
                actions.onSaveSip(draft, isEdit)
            },
            onDismiss = { modal.showSipDialog = false }
        )
    }

    modal.confirmDeleteSip?.let { sip ->
        ConfirmActionDialog(
            title = "Remove SIP?",
            message = "Remove ${sip.fundName} from Monthly SIPs?",
            confirmLabel = "Remove",
            isDestructive = true,
            onConfirm = {
                actions.onHapticConfirm()
                actions.onDeleteSip(sip.fundName)
            },
            onDismiss = { modal.confirmDeleteSip = null }
        )
    }

    if (modal.showCardDialog) {
        CardFormDialog(
            existing = modal.editingCard,
            onSubmit = { draft ->
                actions.onHapticConfirm()
                if (modal.editingCard != null) actions.onUpdateCreditCard(draft)
                else actions.onAddCreditCard(draft)
            },
            onDismiss = { modal.showCardDialog = false }
        )
    }

    if (modal.showGoalDialog) {
        GoalFormDialog(
            snapshot = snapshot,
            existing = modal.editingGoal,
            onSubmit = { draft ->
                actions.onHapticConfirm()
                actions.onSaveGoal(draft)
            },
            onDismiss = { modal.showGoalDialog = false }
        )
    }

    modal.inspectingGoal?.let { g ->
        GoalContributionsDialog(
            goal = g,
            snapshot = snapshot,
            privacyMasked = privacyMasked,
            onEdit = {
                modal.editingGoal = g
                modal.showGoalDialog = true
            },
            onDismiss = { modal.inspectingGoal = null }
        )
    }

    modal.confirmDeleteGoal?.let { g ->
        ConfirmActionDialog(
            title = "Delete Goal?",
            message = "Remove goal \"${g.name}\"?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                actions.onHapticConfirm()
                actions.onDeleteGoal(g.name)
            },
            onDismiss = { modal.confirmDeleteGoal = null }
        )
    }

    if (modal.showPolicyDialog) {
        PolicyFormDialog(
            existing = modal.editingPolicy,
            autoMarkPaid = modal.policyAutoMarkPaid,
            onSubmit = { draft ->
                actions.onHapticConfirm()
                if (modal.editingPolicy != null) actions.onUpdatePolicy(draft)
                else actions.onAddPolicy(draft)
            },
            onDismiss = { modal.showPolicyDialog = false }
        )
    }

    modal.inspectingAccount?.let { acc ->
        AccountTransactionsDialog(
            account = acc,
            snapshot = snapshot,
            privacyMasked = privacyMasked,
            onLogTx = { accName -> modal.openAddTx(account = accName) },
            onInspectTx = { tx -> modal.inspectingTx = tx },
            onOpenInLedger = {
                modal.ledgerSearch = ""
                modal.openLedgerFiltered(cycle = "All Cycles", subCategory = "All Categories", source = acc.name)
                onSelectTab(FinMngrTab.LEDGER)
            },
            onDismiss = { modal.inspectingAccount = null }
        )
    }

    modal.inspectingLoan?.let { ln ->
        LoanTransactionsDialog(
            loan = ln,
            snapshot = snapshot,
            privacyMasked = privacyMasked,
            onLogTx = { loanName -> modal.openAddTx(loan = loanName) },
            onInspectTx = { tx -> modal.inspectingTx = tx },
            onOpenInLedger = {
                modal.ledgerSearch = ""
                modal.openLedgerFiltered(cycle = "All Cycles", subCategory = "All Categories", source = ln.name)
                onSelectTab(FinMngrTab.LEDGER)
            },
            onDismiss = { modal.inspectingLoan = null }
        )
    }

    modal.inspectingCard?.let { card ->
        CardTransactionsDialog(
            card = card,
            snapshot = snapshot,
            privacyMasked = privacyMasked,
            onLogTx = { cardName ->
                val ccLoan = snapshot.loans.firstOrNull { it.name.equals("CREDIT CARD", true) }?.name ?: "CREDIT CARD"
                modal.openAddTx(loan = ccLoan, taggedCard = cardName)
            },
            onInspectTx = { tx -> modal.inspectingTx = tx },
            onOpenInLedger = {
                modal.ledgerSearch = card.cardName
                modal.openLedgerFiltered(cycle = "All Cycles", subCategory = "All Categories", source = "All Sources")
                onSelectTab(FinMngrTab.LEDGER)
            },
            onDismiss = { modal.inspectingCard = null }
        )
    }

    if (sheetSyncEnabled && modal.showQueueDialog) {
        QueueInspectorDialog(
            items = snapshot.pendingQueueItems,
            onSyncNow = { actions.onSync(true) },
            onDiscard = actions::onDiscardQueueItem,
            onClearAll = actions::onClearQueue,
            onDismiss = { modal.showQueueDialog = false }
        )
    }

    if (showCommandPalette) {
        CommandPaletteDialog(
            snapshot = snapshot,
            onNavigateTab = onSelectTab,
            onOpenAddTx = { modal.openAddTx() },
            onOpenAddMf = { modal.openAddMf() },
            onOpenAddSip = { modal.editingSip = null; modal.showSipDialog = true },
            onOpenAddGoal = { modal.editingGoal = null; modal.showGoalDialog = true },
            onSync = { actions.onSync(true) },
            sheetSyncEnabled = sheetSyncEnabled,
            driveSyncEnabled = driveSyncEnabled,
            allowVitalTableManagement = allowVitalTableManagement,
            onOpenManageCategories = { modal.showCategoryManager = true },
            onOpenAddAccount = { modal.editingAccount = null; modal.showAccountDialog = true },
            onOpenAddLoan = { modal.editingLoan = null; modal.showLoanDialog = true },
            onOpenSetBudget = { modal.showBudgetDialog = true },
            onOpenPeerSync = { modal.showPeerSyncDialog = true },
            onOpenChangePin = { modal.showChangePinDialog = true },
            onLockNow = onLockNow,
            onOpenAssistant = { modal.showChatDialog = true },
            onOpenCashflowCalendar = { modal.showCashflowCalendar = true },
            onOpenWhatIf = { modal.whatIfInitialTab = 0; modal.showWhatIfSimulator = true },
            onOpenThemes = { modal.showThemePickerDialog = true },
            onTogglePrivacy = actions::onTogglePrivacy,
            onToggleTheme = actions::onToggleTheme,
            onDismiss = onDismissCommandPalette
        )
    }

    if (modal.showPeerSyncDialog) {
        PeerSyncDialog(
            localIps = peerHostIps,
            hostPort = peerHostPort,
            pairingCode = peerPairingCode,
            hasPin = hasPin,
            isAuthenticatedSession = true,
            signedInEmail = signedInEmail,
            sheetSyncEnabled = sheetSyncEnabled,
            driveSyncEnabled = driveSyncEnabled,
            onToggleDriveSync = onToggleDriveSync,
            onSyncGoogleDrive = onSyncGoogleDrive,
            onOpenGoogleSetup = onOpenGoogleSetup,
            onRefreshPairingCode = onRefreshPairingCode,
            onDiscoverPeers = onDiscoverPeers,
            onIsPeerPaired = onIsPeerPaired,
            onSyncWithPeer = onSyncWithPeer,
            onOpenChangePin = { modal.showChangePinDialog = true },
            onLockNow = onLockNow,
            onDismiss = { modal.showPeerSyncDialog = false }
        )
    }

    if (modal.showCategoryManager) {
        CategoryManagerDialog(
            categories = snapshot.categories,
            onAddCategory = { draft ->
                actions.onHapticConfirm()
                actions.onAddCategory(draft)
            },
            onDeleteCategory = { cat, sub ->
                actions.onHapticConfirm()
                actions.onDeleteCategory(cat, sub)
            },
            onDismiss = { modal.showCategoryManager = false }
        )
    }

    if (modal.showAccountDialog) {
        AccountFormDialog(
            existing = modal.editingAccount,
            onSubmit = { draft ->
                actions.onHapticConfirm()
                actions.onSaveAccount(draft)
            },
            onDismiss = { modal.showAccountDialog = false }
        )
    }

    modal.confirmDeleteAccount?.let { acc ->
        ConfirmActionDialog(
            title = "Delete Bank Account?",
            message = "Remove account \"${acc.name}\" from Accounts?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                actions.onHapticConfirm()
                actions.onDeleteAccount(acc.name)
            },
            onDismiss = { modal.confirmDeleteAccount = null }
        )
    }

    if (modal.showLoanDialog) {
        LoanFormDialog(
            existing = modal.editingLoan,
            onSubmit = { draft ->
                actions.onHapticConfirm()
                actions.onSaveLoan(draft)
            },
            onDismiss = { modal.showLoanDialog = false }
        )
    }

    modal.confirmDeleteLoan?.let { ln ->
        ConfirmActionDialog(
            title = "Delete Loan?",
            message = "Remove \"${ln.name}\" from Loans?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                actions.onHapticConfirm()
                actions.onDeleteLoan(ln.name)
            },
            onDismiss = { modal.confirmDeleteLoan = null }
        )
    }

    if (modal.showBudgetDialog) {
        BudgetFormDialog(
            defaultYear = snapshot.currentCycle.cycleYear,
            defaultMonthNumber = snapshot.currentCycle.cycleMonthNumber,
            currentBudget = snapshot.currentCycle.budget,
            currentCycleStartDay = snapshot.currentCycle.cycleStartDay,
            allowCycleDayChange = allowVitalTableManagement,
            onSubmit = { draft ->
                actions.onHapticConfirm()
                actions.onSaveCycleBudget(draft)
            },
            onDismiss = { modal.showBudgetDialog = false }
        )
    }

    if (modal.showChangePinDialog) {
        ChangePinDialog(
            hasExistingPin = hasPin,
            onSubmit = onSetPin,
            onDismiss = { modal.showChangePinDialog = false }
        )
    }

    if (modal.showThemePickerDialog) {
        ThemePickerDialog(
            currentPreset = FinMngrThemeTokens.preset,
            onSelectPreset = { preset ->
                actions.onHapticConfirm()
                actions.onSelectThemePreset(preset.id)
            },
            onToggleDarkLight = {
                actions.onHapticTick()
                actions.onToggleTheme()
            },
            onDismiss = { modal.showThemePickerDialog = false }
        )
    }

    if (showShortcutsHelp) {
        ShortcutsHelpDialog(onDismiss = onDismissShortcutsHelp)
    }

    if (modal.showCashflowCalendar) {
        CashflowCalendarDialog(
            snapshot = snapshot,
            privacyMasked = privacyMasked,
            onQuickLogExpense = { modal.openAddTx() },
            onDismiss = { modal.showCashflowCalendar = false }
        )
    }

    if (modal.showWhatIfSimulator) {
        WhatIfSimulatorDialog(
            snapshot = snapshot,
            privacyMasked = privacyMasked,
            initialTab = modal.whatIfInitialTab,
            onDismiss = { modal.showWhatIfSimulator = false }
        )
    }
}
