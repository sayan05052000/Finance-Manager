package com.samiy.financemanager.ui
import com.samiy.financemanager.ui.icons.FinMngrIcons

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.samiy.financemanager.ui.theme.ConfettiBurstOverlay
import com.samiy.financemanager.ui.theme.FinMngrTheme
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import com.samiy.financemanager.ui.theme.LocalFinMngrReducedMotion
import com.samiy.financemanager.ui.theme.tabAccent

@Composable
fun FinMngrApp(
    hostState: FinMngrHostState,
    callbacks: FinMngrHostCallbacks,
    actions: FinMngrUiActions
) {
    FinMngrApp(
        snapshot = hostState.snapshot,
        actions = actions,
        darkTheme = hostState.darkTheme,
        themePresetId = hostState.themePresetId,
        nonZeroAccountsOnly = hostState.nonZeroAccountsOnly,
        privacyMasked = hostState.privacyMasked,
        isSyncing = hostState.isSyncing,
        toastMessage = hostState.toastMessage,
        toastIsError = hostState.toastIsError,
        authLabel = hostState.authLabel,
        isAuthorized = hostState.isAuthorized,
        unauthorizedTitle = hostState.unauthorizedTitle,
        unauthorizedReason = hostState.unauthorizedReason,
        unauthorizedButtonText = hostState.unauthorizedButtonText,
        onUnauthorizedAction = callbacks.onUnauthorizedAction,
        activeTab = hostState.activeTab,
        onSelectTab = callbacks.onSelectTab,
        showCommandPalette = hostState.showCommandPalette,
        onOpenCommandPalette = callbacks.onOpenCommandPalette,
        onDismissCommandPalette = callbacks.onDismissCommandPalette,
        showShortcutsHelp = hostState.showShortcutsHelp,
        onDismissShortcutsHelp = callbacks.onDismissShortcutsHelp,
        externalOpenAddTxTrigger = hostState.externalOpenAddTxTrigger,
        externalOpenAddMfTrigger = hostState.externalOpenAddMfTrigger,
        externalLedgerSearchFocusTrigger = hostState.externalLedgerSearchFocusTrigger,
        undoDeletedTx = hostState.undoDeletedTx,
        onUndoDeleteTx = callbacks.onUndoDeleteTx,
        onDismissUndo = callbacks.onDismissUndo,
        hasPin = hostState.hasPin,
        isPinLocked = hostState.isPinLocked,
        fingerprintAvailable = hostState.fingerprintAvailable,
        onVerifyPin = callbacks.onVerifyPin,
        onSetPin = callbacks.onSetPin,
        onRequestFingerprintUnlock = callbacks.onRequestFingerprintUnlock,
        onLockNow = callbacks.onLockNow,
        peerHostIps = hostState.peerHostIps,
        peerHostPort = hostState.peerHostPort,
        peerPairingCode = hostState.peerPairingCode,
        onRefreshPairingCode = callbacks.onRefreshPairingCode,
        onDiscoverPeers = callbacks.onDiscoverPeers,
        onIsPeerPaired = callbacks.onIsPeerPaired,
        onSyncWithPeer = callbacks.onSyncWithPeer,
        signedInEmail = hostState.signedInEmail,
        sheetSyncEnabled = hostState.sheetSyncEnabled,
        driveSyncEnabled = hostState.driveSyncEnabled,
        hasSeenUserGuide = hostState.hasSeenUserGuide,
        onToggleDriveSync = callbacks.onToggleDriveSync,
        onSyncGoogleDrive = callbacks.onSyncGoogleDrive,
        onOpenGoogleSetup = callbacks.onOpenGoogleSetup,
        onMarkUserGuideSeen = callbacks.onMarkUserGuideSeen,
        availableUpdate = hostState.availableUpdate,
        isCheckingUpdate = hostState.isCheckingUpdate,
        updateProgress = hostState.updateProgress,
        updateStatusMessage = hostState.updateStatusMessage,
        updateError = hostState.updateError,
        onCheckForUpdate = callbacks.onCheckForUpdate,
        onInstallUpdate = callbacks.onInstallUpdate,
        onDismissUpdate = callbacks.onDismissUpdate,
        onOpenUpdateFallbackUrl = callbacks.onOpenUpdateFallbackUrl
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinMngrApp(
    snapshot: UiDatabaseSnapshot,
    actions: FinMngrUiActions,
    darkTheme: Boolean,
    themePresetId: String = "",
    nonZeroAccountsOnly: Boolean = false,
    privacyMasked: Boolean,
    isSyncing: Boolean,
    toastMessage: String? = null,
    toastIsError: Boolean = false,
    authLabel: String = "Live Sheet",
    isAuthorized: Boolean = true,
    unauthorizedTitle: String = "You are not authorized",
    unauthorizedReason: String = "",
    unauthorizedButtonText: String = "Sign In",
    onUnauthorizedAction: () -> Unit = {},
    activeTab: FinMngrTab,
    onSelectTab: (FinMngrTab) -> Unit,
    showCommandPalette: Boolean = false,
    onOpenCommandPalette: () -> Unit = {},
    onDismissCommandPalette: () -> Unit = {},
    showShortcutsHelp: Boolean = false,
    onDismissShortcutsHelp: () -> Unit = {},
    externalOpenAddTxTrigger: Int = 0,
    externalOpenAddMfTrigger: Int = 0,
    externalLedgerSearchFocusTrigger: Int = 0,
    undoDeletedTx: UiTransaction? = null,
    onUndoDeleteTx: (() -> Unit)? = null,
    onDismissUndo: () -> Unit = {},
    hasPin: Boolean = false,
    isPinLocked: Boolean = false,
    fingerprintAvailable: Boolean = false,
    onVerifyPin: (String) -> Boolean = { true },
    onSetPin: (currentPin: String?, newPin: String) -> String? = { _, _ -> null },
    onRequestFingerprintUnlock: () -> Unit = {},
    onLockNow: () -> Unit = {},
    peerHostIps: List<String> = emptyList(),
    peerHostPort: Int = PeerSyncProtocol.DEFAULT_TCP_PORT,
    peerPairingCode: String = "",
    onRefreshPairingCode: () -> Unit = {},
    onDiscoverPeers: suspend () -> List<PeerDiscoveryInfo> = { emptyList() },
    onIsPeerPaired: (deviceId: String) -> Boolean = { false },
    onSyncWithPeer: suspend (hostIp: String, port: Int, pairingCode: String?) -> Result<String> = { _, _, _ -> Result.success("Synced") },
    signedInEmail: String = "",
    sheetSyncEnabled: Boolean = true,
    driveSyncEnabled: Boolean = true,
    hasSeenUserGuide: Boolean = true,
    onToggleDriveSync: ((Boolean) -> Unit)? = null,
    onSyncGoogleDrive: (suspend () -> Result<String>)? = null,
    onOpenGoogleSetup: (() -> Unit)? = null,
    onMarkUserGuideSeen: () -> Unit = {},
    availableUpdate: UiUpdateInfo? = null,
    isCheckingUpdate: Boolean = false,
    updateProgress: Int? = null,
    updateStatusMessage: String? = null,
    updateError: String? = null,
    onCheckForUpdate: (() -> Unit)? = null,
    onInstallUpdate: ((UiUpdateInfo) -> Unit)? = null,
    onDismissUpdate: ((String) -> Unit)? = null,
    onOpenUpdateFallbackUrl: ((String) -> Unit)? = null
) {
    val tourAnchors = remember { TourAnchorRegistry() }
    FinMngrTheme(darkTheme = darkTheme, themePresetId = themePresetId) {
        CompositionLocalProvider(LocalTourAnchors provides tourAnchors) {
        val p = FinMngrThemeTokens.palette
        val modal = remember { FinMngrModalState() }
        val tabStateHolder = rememberSaveableStateHolder()
        val appScope = rememberCoroutineScope()
        var driveSyncingBusy by remember { mutableStateOf(false) }
        var confettiTrigger by remember { mutableIntStateOf(0) }
        var seenFundedGoals by remember { mutableStateOf<Set<String>?>(null) }
        LaunchedEffect(snapshot.goals) {
            val fundedNow = snapshot.goals
                .filter { it.targetAmount > 0.0 && it.achievedPercent >= 100.0 }
                .mapTo(HashSet()) { it.name.trim().lowercase() }
            val previous = seenFundedGoals
            if (previous != null && (fundedNow - previous).isNotEmpty()) {
                confettiTrigger += 1
            }
            seenFundedGoals = fundedNow
        }
        val allowVitalTableManagement = !sheetSyncEnabled
        val allowHoldings = sheetSyncEnabled
        val sampleAccountName = snapshot.accounts.firstOrNull()?.name.orEmpty()
        val sampleCardName = snapshot.creditCards.firstOrNull()?.cardName.orEmpty()
        val sampleSipName = snapshot.sips.firstOrNull()?.fundName.orEmpty()
        val hasLoans = snapshot.loans.isNotEmpty()
        val tourSteps = remember(
            sheetSyncEnabled,
            allowHoldings,
            allowVitalTableManagement,
            driveSyncEnabled,
            authLabel,
            sampleAccountName,
            sampleCardName,
            sampleSipName,
            hasLoans
        ) {
            buildGuidedTourSteps(
                sheetSyncEnabled = sheetSyncEnabled,
                holdingsEnabled = allowHoldings,
                allowVitalTableManagement = allowVitalTableManagement,
                driveSyncEnabled = driveSyncEnabled,
                authLabel = authLabel,
                sampleAccount = sampleAccountName,
                sampleCard = sampleCardName,
                sampleSip = sampleSipName,
                hasLoans = hasLoans
            )
        }

        LaunchedEffect(allowHoldings, activeTab) {
            if (!allowHoldings && activeTab == FinMngrTab.HOLDINGS) {
                onSelectTab(FinMngrTab.OVERVIEW)
            }
            if (!sheetSyncEnabled) {
                modal.showQueueDialog = false
            }
        }
        var autoPromptedGuideForKey by remember { mutableStateOf<String?>(null) }
        val activeGuideUserKey = signedInEmail.trim().lowercase().ifBlank { authLabel.trim().lowercase() }

        LaunchedEffect(isAuthorized, isPinLocked) {
            if (!isAuthorized || isPinLocked) {
                modal.showChatDialog = false
                modal.showGuideDialog = false
                modal.guideMandatoryPending = false
                modal.guidedTourActive = false
                modal.chatSession.clear()
                if (!isAuthorized) {
                    autoPromptedGuideForKey = null
                }
            }
        }
        LaunchedEffect(isAuthorized, isPinLocked, hasSeenUserGuide, activeGuideUserKey) {
            if (isAuthorized && !isPinLocked && !hasSeenUserGuide) {
                if (autoPromptedGuideForKey != activeGuideUserKey && !modal.showGuideDialog && !modal.guidedTourActive) {
                    autoPromptedGuideForKey = activeGuideUserKey
                    modal.guideMandatoryPending = true
                    modal.startTour(tourSteps, onSelectTab)
                }
            } else if (hasSeenUserGuide) {
                modal.guideMandatoryPending = false
            }
        }
        LaunchedEffect(externalOpenAddTxTrigger) {
            if (externalOpenAddTxTrigger > 0 && isAuthorized) {
                modal.openAddTx()
            }
        }
        LaunchedEffect(externalOpenAddMfTrigger, allowHoldings) {
            if (externalOpenAddMfTrigger > 0 && isAuthorized && allowHoldings) {
                modal.openAddMf()
            }
        }
        LaunchedEffect(externalLedgerSearchFocusTrigger) {
            if (externalLedgerSearchFocusTrigger > 0 && isAuthorized) {
                onSelectTab(FinMngrTab.LEDGER)
            }
        }

        Surface(modifier = Modifier.fillMaxSize(), color = p.bgCanvas) {
            if (!isAuthorized) {
                UnauthorizedGate(
                    title = unauthorizedTitle,
                    reason = unauthorizedReason,
                    buttonText = unauthorizedButtonText,
                    onAction = onUnauthorizedAction
                )
            } else if (isPinLocked) {
                PinLockGate(
                    hasPin = hasPin,
                    fingerprintAvailable = fingerprintAvailable,
                    onVerifyPin = onVerifyPin,
                    onSetInitialPin = { newPin -> onSetPin(null, newPin) },
                    onRequestFingerprintUnlock = onRequestFingerprintUnlock,
                    onOpenInitialPeerSync = { modal.showPeerSyncDialog = true }
                )
                if (modal.showPeerSyncDialog) {
                    PeerSyncDialog(
                        localIps = peerHostIps,
                        hostPort = peerHostPort,
                        pairingCode = peerPairingCode,
                        hasPin = hasPin,
                        isAuthenticatedSession = false,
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
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val containerWidth = maxWidth
                    val useRail = containerWidth >= 720.dp
                    val listBottomPad = if (useRail) 24.dp else 94.dp
                    val quickAddAction: () -> Unit = remember(activeTab, allowHoldings) {
                        {
                            actions.onHapticTick()
                            if (allowHoldings && activeTab == FinMngrTab.HOLDINGS) modal.openAddMf()
                            else modal.openAddTx()
                        }
                    }

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            DesktopNavRail(
                                activeTab = activeTab,
                                appVersion = snapshot.appVersion,
                                allowVitalTableManagement = allowVitalTableManagement,
                                holdingsEnabled = allowHoldings,
                                expandedSidebar = containerWidth >= 960.dp,
                                upcomingDueCount = snapshot.reminders.size,
                                pendingQueueCount = if (sheetSyncEnabled) snapshot.pendingQueueCount else 0,
                                onSelectTab = {
                                    actions.onHapticTick()
                                    onSelectTab(it)
                                },
                                onQuickAdd = quickAddAction,
                                onOpenCategories = { modal.showCategoryManager = true },
                                onOpenCommandPalette = onOpenCommandPalette,
                                onOpenThemes = {
                                    actions.onHapticTick()
                                    modal.showThemePickerDialog = true
                                },
                                onOpenAssistant = {
                                    actions.onHapticTick()
                                    modal.showChatDialog = true
                                },
                                onOpenGuide = {
                                    actions.onHapticTick()
                                    modal.showGuideDialog = true
                                }
                            )
                        }

                        val triggerManualSync: () -> Unit = {
                            actions.onHapticTick()
                            if (sheetSyncEnabled) {
                                actions.onSync(true)
                            } else if (driveSyncEnabled && onSyncGoogleDrive != null && !driveSyncingBusy) {
                                appScope.launch {
                                    driveSyncingBusy = true
                                    val unused = onSyncGoogleDrive()
                                    if (unused.isFailure) { /* toast handled by host */ }
                                    driveSyncingBusy = false
                                }
                            } else {
                                modal.showPeerSyncDialog = true
                            }
                        }

                        val animCanvasBg by animateColorAsState(p.bgCanvas, tween(240), label = "app_canvas")
                        Scaffold(
                            containerColor = animCanvasBg,
                            contentWindowInsets = WindowInsets(0),
                            topBar = {
                                FinMngrTopBar(
                                    snapshot = snapshot,
                                    privacyMasked = privacyMasked,
                                    isSyncing = isSyncing || driveSyncingBusy,
                                    authLabel = authLabel,
                                    compactHeader = containerWidth < 500.dp,
                                    hasPin = hasPin,
                                    sheetSyncEnabled = sheetSyncEnabled,
                                    driveSyncEnabled = driveSyncEnabled,
                                    allowVitalTableManagement = allowVitalTableManagement,
                                    onSyncClick = triggerManualSync,
                                    onPeerSyncClick = {
                                        actions.onHapticTick()
                                        modal.showPeerSyncDialog = true
                                    },
                                    onCategoriesClick = {
                                        actions.onHapticTick()
                                        modal.showCategoryManager = true
                                    },
                                    onLockClick = {
                                        actions.onHapticTick()
                                        if (hasPin) onLockNow() else modal.showChangePinDialog = true
                                    },
                                    onQueueClick = { modal.showQueueDialog = true },
                                    onCyclePillClick = {
                                        actions.onHapticTick()
                                        onSelectTab(FinMngrTab.CYCLE)
                                    },
                                    onPrivacyClick = {
                                        actions.onHapticTick()
                                        actions.onTogglePrivacy()
                                    },
                                    onThemeClick = {
                                        actions.onHapticTick()
                                        actions.onToggleTheme()
                                    },
                                    onOpenThemesClick = {
                                        actions.onHapticTick()
                                        modal.showThemePickerDialog = true
                                    },
                                    onAssistantClick = {
                                        actions.onHapticTick()
                                        modal.showChatDialog = true
                                    },
                                    onOpenGuideClick = {
                                        actions.onHapticTick()
                                        modal.showGuideDialog = true
                                    },
                                    onStartTourClick = {
                                        actions.onHapticTick()
                                        modal.startTour(tourSteps, onSelectTab)
                                    },
                                    availableUpdate = availableUpdate,
                                    isCheckingUpdate = isCheckingUpdate,
                                    onInstallUpdateClick = { upd -> onInstallUpdate?.invoke(upd) },
                                    onCheckForUpdateClick = {
                                        modal.snoozedUpdatePopupVer = null
                                        onCheckForUpdate?.invoke()
                                    },
                                    showCycleStrip = (!useRail && activeTab != FinMngrTab.OVERVIEW && activeTab != FinMngrTab.CYCLE) || (!useRail && modal.guidedTourActive),
                                    showInlineCyclePill = useRail && (activeTab != FinMngrTab.OVERVIEW && activeTab != FinMngrTab.CYCLE || modal.guidedTourActive),
                                    activeTab = activeTab,
                                    showWideHeader = useRail,
                                    onAuthClick = actions::onOpenAccountDialog
                                )
                            },
                            bottomBar = {
                                if (!useRail) {
                                    MobileBottomBar(
                                        activeTab = activeTab,
                                        holdingsEnabled = allowHoldings,
                                        upcomingDueCount = snapshot.reminders.size,
                                        pendingQueueCount = if (sheetSyncEnabled) snapshot.pendingQueueCount else 0,
                                        onQuickAdd = quickAddAction,
                                        onSelectTab = {
                                            actions.onHapticTick()
                                            onSelectTab(it)
                                        }
                                    )
                                }
                            }
                        ) { innerPadding ->
                            val activeHue = tabAccent(activeTab, p)
                            val animGlowHue by animateColorAsState(activeHue, tween(340), label = "aurora_hue")
                            val glowPrimary = animGlowHue.copy(alpha = if (p.isDark) 0.13f else 0.10f)
                            val glowSecondary = p.mint.copy(alpha = if (p.isDark) 0.045f else 0.04f)
                            val glowCorner = (if (activeTab == FinMngrTab.HOLDINGS) p.sky else p.violet)
                                .copy(alpha = if (p.isDark) 0.08f else 0.06f)
                            PullToRefreshBox(
                                isRefreshing = isSyncing || driveSyncingBusy,
                                onRefresh = triggerManualSync,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                                    .drawWithCache {
                                        val topRightAurora = Brush.radialGradient(
                                            colors = listOf(glowPrimary, glowSecondary, Color.Transparent),
                                            center = Offset(size.width * 0.86f, size.height * 0.06f),
                                            radius = (size.maxDimension * 0.62f).coerceAtLeast(1f)
                                        )
                                        val bottomLeftAurora = Brush.radialGradient(
                                            colors = listOf(glowCorner, Color.Transparent),
                                            center = Offset(size.width * 0.08f, size.height * 0.92f),
                                            radius = (size.maxDimension * 0.52f).coerceAtLeast(1f)
                                        )
                                        onDrawBehind {
                                            drawRect(brush = topRightAurora)
                                            drawRect(brush = bottomLeftAurora)
                                        }
                                    }
                            ) {
                                AnimatedContent(
                                    targetState = activeTab,
                                    transitionSpec = {
                                        (fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 48 }) togetherWith
                                            fadeOut(tween(130))
                                    },
                                    label = "tab_spatial_transition"
                                ) { targetTab ->
                                    tabStateHolder.SaveableStateProvider(key = targetTab) {
                                        val renderOverview: @Composable () -> Unit = {
                                            OverviewScreen(
                                                snapshot = snapshot,
                                                privacyMasked = privacyMasked,
                                                isSyncing = isSyncing || driveSyncingBusy,
                                                allowVitalTableManagement = allowVitalTableManagement,
                                                sheetSyncEnabled = sheetSyncEnabled,
                                                driveSyncEnabled = driveSyncEnabled,
                                                bottomPadding = listBottomPad,
                                                onNavigateTab = onSelectTab,
                                                onOpenAddTx = { modal.openAddTx() },
                                                onOpenAddMf = { if (allowHoldings) modal.openAddMf() },
                                                onOpenSipTracer = {
                                                    modal.accountsSectionReq = PlanningSection.SIPS
                                                    modal.accountsScrollTargetReq = null
                                                    modal.accountsSectionTrigger += 1
                                                    onSelectTab(FinMngrTab.ACCOUNTS)
                                                },
                                                onOpenCards = {
                                                    modal.accountsSectionReq = PlanningSection.CARDS
                                                    modal.accountsScrollTargetReq = null
                                                    modal.accountsSectionTrigger += 1
                                                    onSelectTab(FinMngrTab.ACCOUNTS)
                                                },
                                                onOpenBanks = {
                                                    modal.accountsSectionReq = PlanningSection.BANKS
                                                    modal.accountsScrollTargetReq = null
                                                    modal.accountsSectionTrigger += 1
                                                    onSelectTab(FinMngrTab.ACCOUNTS)
                                                },
                                                onOpenLoans = {
                                                    modal.accountsSectionReq = PlanningSection.LOANS
                                                    modal.accountsScrollTargetReq = null
                                                    modal.accountsSectionTrigger += 1
                                                    onSelectTab(FinMngrTab.ACCOUNTS)
                                                },
                                                onOpenCategories = { modal.showCategoryManager = true },
                                                onOpenCashflowCalendar = { modal.showCashflowCalendar = true },
                                                onOpenAddAccount = { modal.editingAccount = null; modal.showAccountDialog = true },
                                                onOpenAddLoan = { modal.editingLoan = null; modal.showLoanDialog = true },
                                                onEditBudget = { modal.showBudgetDialog = true },
                                                onOpenAccountSettings = { onOpenGoogleSetup?.invoke() ?: run { modal.showPeerSyncDialog = true } },
                                                onOpenGuide = {
                                                    modal.guidedTourActive = false
                                                    modal.showGuideDialog = true
                                                },
                                                onStartTour = { modal.startTour(tourSteps, onSelectTab) },
                                                availableUpdate = availableUpdate,
                                                updateProgress = updateProgress,
                                                updateStatusMessage = updateStatusMessage,
                                                updateError = updateError,
                                                onInstallUpdate = { upd -> onInstallUpdate?.invoke(upd) },
                                                onDismissUpdate = { ver -> onDismissUpdate?.invoke(ver) },
                                                onOpenUpdateFallbackUrl = { url -> onOpenUpdateFallbackUrl?.invoke(url) },
                                                onInspectTx = { tx -> modal.inspectingTx = tx },
                                                onQuickLogTemplate = { tx -> modal.openDuplicateTx(tx) },
                                                onPayCard = { card ->
                                                    confettiTrigger += 1
                                                    actions.onMarkCardPaid(card)
                                                },
                                                onMarkPolicyPaid = { pol ->
                                                    modal.editingPolicy = pol
                                                    modal.policyAutoMarkPaid = true
                                                    modal.showPolicyDialog = true
                                                },
                                                onExportSummaryCsv = actions::onExportCsv
                                            )
                                        }
                                        when (targetTab) {
                                            FinMngrTab.OVERVIEW -> renderOverview()

                                            FinMngrTab.CYCLE -> CycleBudgetScreen(
                                                snapshot = snapshot,
                                                privacyMasked = privacyMasked,
                                                bottomPadding = listBottomPad,
                                                allowBudgetEdit = allowVitalTableManagement,
                                                onEditBudget = { modal.showBudgetDialog = true },
                                                onOpenCategories = { modal.showCategoryManager = true },
                                                onInspectSubCategory = { subCat ->
                                                    modal.openLedgerFiltered(cycle = "Active Cycle", subCategory = subCat)
                                                    onSelectTab(FinMngrTab.LEDGER)
                                                },
                                                onInspectCycle = { cycleLabel ->
                                                    modal.openLedgerFiltered(cycle = cycleLabel, subCategory = "All Categories")
                                                    onSelectTab(FinMngrTab.LEDGER)
                                                },
                                                onOpenCashflowCalendar = { modal.showCashflowCalendar = true },
                                                onOpenWhatIf = {
                                                    modal.whatIfInitialTab = 0
                                                    modal.showWhatIfSimulator = true
                                                },
                                                onExportCycleCsv = actions::onExportCsv
                                            )

                                            FinMngrTab.HOLDINGS -> if (allowHoldings) {
                                                HoldingsScreen(
                                                    snapshot = snapshot,
                                                    privacyMasked = privacyMasked,
                                                    isSyncing = isSyncing || driveSyncingBusy,
                                                    bottomPadding = listBottomPad,
                                                    onOpenAddMf = { pre -> modal.openAddMf(pre) },
                                                    onOpenMfHistory = { holding ->
                                                        modal.mfHistoryHolding = holding
                                                        modal.showMfHistoryDialog = true
                                                    },
                                                    onRefreshNav = actions::onRefreshHoldingsNav
                                                )
                                            } else {
                                                renderOverview()
                                            }

                                            FinMngrTab.LEDGER -> LedgerScreen(
                                                snapshot = snapshot,
                                                privacyMasked = privacyMasked,
                                                isSyncing = isSyncing || driveSyncingBusy,
                                                externalSearchQuery = modal.ledgerSearch,
                                                searchFocusTrigger = externalLedgerSearchFocusTrigger,
                                                requestedCycleFilter = modal.ledgerCycleFilterReq,
                                                requestedSubCatFilter = modal.ledgerSubCatFilterReq,
                                                requestedSourceFilter = modal.ledgerSourceFilterReq,
                                                requestedFilterTrigger = modal.ledgerFilterTrigger,
                                                bottomPadding = listBottomPad,
                                                onExternalSearchChange = { modal.ledgerSearch = it },
                                                onOpenAddTx = { modal.openAddTx() },
                                                onOpenEditTx = { tx -> modal.openEditTx(tx) },
                                                onDeleteTxWithUndo = { tx -> modal.confirmDeleteTx = tx },
                                                onInspectTx = { tx -> modal.inspectingTx = tx },
                                                onSortByDate = actions::onSortTransactionsByDate,
                                                onExportCsv = { headers, rows ->
                                                    actions.onExportCsv("finmngr-ledger.csv", headers, rows)
                                                },
                                                onDuplicateTx = { tx -> modal.openDuplicateTx(tx) },
                                                onSwipeDeleteTx = { tx ->
                                                    actions.onHapticConfirm()
                                                    actions.onDeleteTransaction(tx)
                                                },
                                                onBatchDeleteTx = { txs ->
                                                    actions.onHapticConfirm()
                                                    actions.onBatchDeleteTransactions(txs)
                                                }
                                            )

                                            FinMngrTab.ACCOUNTS -> AccountsPlanningScreen(
                                                snapshot = snapshot,
                                                privacyMasked = privacyMasked,
                                                bottomPadding = listBottomPad,
                                                requestedSection = modal.accountsSectionReq,
                                                requestedScrollTarget = modal.accountsScrollTargetReq,
                                                requestedSectionTrigger = modal.accountsSectionTrigger,
                                                initialNonZeroOnly = nonZeroAccountsOnly,
                                                onNonZeroOnlyChanged = actions::onSetNonZeroAccountsOnly,
                                                onOpenAccountTx = { acc -> modal.inspectingAccount = acc },
                                                onOpenLoanTx = { ln -> modal.inspectingLoan = ln },
                                                onOpenCardTx = { card -> modal.inspectingCard = card },
                                                onAddTxForAccount = { acc -> modal.openAddTx(account = acc.name) },
                                                onAddTxForLoan = { ln -> modal.openAddTx(loan = ln.name) },
                                                onAddTxForCard = { card ->
                                                    val ccLoan = snapshot.loans.firstOrNull { it.name.equals("CREDIT CARD", true) }?.name ?: "CREDIT CARD"
                                                    modal.openAddTx(loan = ccLoan, taggedCard = card.cardName)
                                                },
                                                onAddCard = { modal.editingCard = null; modal.showCardDialog = true },
                                                onEditCard = { c -> modal.editingCard = c; modal.showCardDialog = true },
                                                onMarkCardBilled = actions::onMarkCardBilled,
                                                onMarkCardPaid = { card ->
                                                    confettiTrigger += 1
                                                    actions.onMarkCardPaid(card)
                                                },
                                                onPayCardBill = { card ->
                                                    val primaryBank = snapshot.accounts.maxByOrNull { it.currentBalance }?.name.orEmpty()
                                                    val ccLoan = snapshot.loans.firstOrNull { it.name.equals("CREDIT CARD", true) }?.name ?: "CREDIT CARD"
                                                    modal.openDraftTx(
                                                        TxDraft(
                                                            date = "",
                                                            type = "Do not Consider",
                                                            subCategory = snapshot.allSubCategories.firstOrNull {
                                                                it.contains("credit card", ignoreCase = true) || it.contains("card", ignoreCase = true)
                                                            } ?: "General",
                                                            account = primaryBank,
                                                            loans = "",
                                                            destinationAccount = "",
                                                            destinationLoans = ccLoan,
                                                            destinationTaggedCreditCard = card.cardName,
                                                            destinationIsEffectingUnbilled = false,
                                                            credit = 0.0,
                                                            debitWithoutSign = card.billedAmount,
                                                            debit = -card.billedAmount,
                                                            net = -card.billedAmount,
                                                            description = "Pay ${card.cardName} billed statement",
                                                            year = snapshot.currentCycle.cycleYear,
                                                            month = snapshot.currentCycle.cycleMonthNumber,
                                                            taggedCreditCard = "",
                                                            isEffectingUnbilled = true,
                                                            ccOffsetTarget = "billed"
                                                        ),
                                                        formTitle = "Pay ${card.cardName} Bill"
                                                    )
                                                },
                                                onAddSip = { modal.editingSip = null; modal.showSipDialog = true },
                                                onEditSip = { s -> modal.editingSip = s; modal.showSipDialog = true },
                                                onDeleteSip = { s -> modal.confirmDeleteSip = s },
                                                onAdvanceSip = actions::onAdvanceSipCycle,
                                                onToggleCurrentSip = { s ->
                                                    val cur = if (s.currentStatus.equals("Paid", true)) "Not Paid" else "Paid"
                                                    actions.onUpdateSipStatus(s, "current", cur)
                                                },
                                                onToggleNextSip = { s ->
                                                    val next = if (s.nextStatus.equals("Paid", true)) "Not Paid" else "Paid"
                                                    actions.onUpdateSipStatus(s, "next", next)
                                                },
                                                onAddGoal = { modal.editingGoal = null; modal.showGoalDialog = true },
                                                onEditGoal = { g -> modal.editingGoal = g; modal.showGoalDialog = true },
                                                onDeleteGoal = { g -> modal.confirmDeleteGoal = g },
                                                onInspectGoal = { g -> modal.inspectingGoal = g },
                                                onOpenWhatIfGoal = {
                                                    modal.whatIfInitialTab = 1
                                                    modal.showWhatIfSimulator = true
                                                },
                                                onAddPolicy = {
                                                    modal.editingPolicy = null
                                                    modal.policyAutoMarkPaid = false
                                                    modal.showPolicyDialog = true
                                                },
                                                onEditPolicy = { pol, autoPay ->
                                                    modal.editingPolicy = pol
                                                    modal.policyAutoMarkPaid = autoPay
                                                    modal.showPolicyDialog = true
                                                },
                                                allowVitalTableManagement = allowVitalTableManagement,
                                                onAddAccount = { modal.editingAccount = null; modal.showAccountDialog = true },
                                                onEditAccount = { acc -> modal.editingAccount = acc; modal.showAccountDialog = true },
                                                onDeleteAccount = { acc -> modal.confirmDeleteAccount = acc },
                                                onAddLoan = { modal.editingLoan = null; modal.showLoanDialog = true },
                                                onEditLoan = { ln -> modal.editingLoan = ln; modal.showLoanDialog = true },
                                                onDeleteLoan = { ln -> modal.confirmDeleteLoan = ln },
                                                onOpenCategories = { modal.showCategoryManager = true }
                                            )
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .navigationBarsPadding()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    AnimatedVisibility(
                                        visible = undoDeletedTx != null && onUndoDeleteTx != null,
                                        enter = fadeIn() + slideInVertically { it / 2 },
                                        exit = fadeOut() + slideOutVertically { it / 2 }
                                    ) {
                                        val undoProgress = remember(undoDeletedTx?.id, undoDeletedTx?.syncId) {
                                            androidx.compose.animation.core.Animatable(1f)
                                        }
                                        val reducedMotion = LocalFinMngrReducedMotion.current
                                        LaunchedEffect(undoDeletedTx?.id, undoDeletedTx?.syncId, reducedMotion) {
                                            if (undoDeletedTx != null && !reducedMotion) {
                                                undoProgress.snapTo(1f)
                                                undoProgress.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = tween(durationMillis = 6_500, easing = androidx.compose.animation.core.LinearEasing)
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = p.bgCardSecondary,
                                            border = BorderStroke(1.dp, p.amber),
                                            shadowElevation = 6.dp
                                        ) {
                                            Column {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Icon(
                                                        FinMngrIcons.DeleteSweep,
                                                        contentDescription = null,
                                                        tint = p.amber,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        "Deleted ${undoDeletedTx?.subCategory.orEmpty().ifBlank { "transaction" }}",
                                                        color = p.textPrimary,
                                                        fontSize = 12.5.sp,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    TextButton(onClick = { onUndoDeleteTx?.invoke() }) {
                                                        Text("UNDO", color = p.accentCyan, fontWeight = FontWeight.ExtraBold)
                                                    }
                                                    TextButton(onClick = onDismissUndo) {
                                                        Text("Dismiss", color = p.textMuted, fontSize = 11.sp)
                                                    }
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(3.dp)
                                                        .background(p.bgPill)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth(undoProgress.value.coerceIn(0f, 1f))
                                                            .height(3.dp)
                                                            .background(p.amber)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    AnimatedVisibility(
                                        visible = !toastMessage.isNullOrBlank(),
                                        enter = fadeIn() + slideInVertically { it / 2 },
                                        exit = fadeOut() + slideOutVertically { it / 2 }
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (toastIsError) p.redBg else p.bgCardSecondary,
                                            border = BorderStroke(1.dp, if (toastIsError) p.rose else p.accentCyan),
                                            shadowElevation = 6.dp
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    if (toastIsError) FinMngrIcons.ErrorOutline else FinMngrIcons.CheckCircle,
                                                    contentDescription = null,
                                                    tint = if (toastIsError) p.rose else p.mint,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    toastMessage.orEmpty(),
                                                    color = if (toastIsError) p.rose else p.textPrimary,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (modal.guidedTourActive) {
                        GuidedTourOverlay(
                            steps = tourSteps,
                            stepIndex = modal.guidedTourStep,
                            isMandatory = modal.guideMandatoryPending,
                            onStepChange = { nextIdx ->
                                if (tourSteps.isNotEmpty()) {
                                    val clamped = nextIdx.coerceIn(0, tourSteps.lastIndex)
                                    val step = tourSteps[clamped]
                                    modal.guidedTourStep = clamped
                                    if (step.planningSection != null || step.scrollTarget != null) {
                                        modal.accountsSectionReq = step.planningSection ?: PlanningSection.ALL
                                        modal.accountsScrollTargetReq = step.scrollTarget
                                        modal.accountsSectionTrigger += 1
                                    }
                                    onSelectTab(step.tab)
                                }
                            },
                            onOpenGuide = {
                                modal.guidedTourActive = false
                                modal.showGuideDialog = true
                            },
                            onFinish = {
                                modal.guidedTourActive = false
                                if (modal.guideMandatoryPending) {
                                    modal.guideMandatoryPending = false
                                    onMarkUserGuideSeen()
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    FinMngrDialogsHost(
                        modal = modal,
                        snapshot = snapshot,
                        actions = actions,
                        privacyMasked = privacyMasked,
                        onSelectTab = onSelectTab,
                        showCommandPalette = showCommandPalette,
                        onDismissCommandPalette = onDismissCommandPalette,
                        showShortcutsHelp = showShortcutsHelp,
                        onDismissShortcutsHelp = onDismissShortcutsHelp,
                        hasPin = hasPin,
                        onSetPin = onSetPin,
                        onLockNow = onLockNow,
                        peerHostIps = peerHostIps,
                        peerHostPort = peerHostPort,
                        peerPairingCode = peerPairingCode,
                        onRefreshPairingCode = onRefreshPairingCode,
                        onDiscoverPeers = onDiscoverPeers,
                        onIsPeerPaired = onIsPeerPaired,
                        onSyncWithPeer = onSyncWithPeer,
                        signedInEmail = signedInEmail,
                        authLabel = authLabel,
                        sheetSyncEnabled = sheetSyncEnabled,
                        driveSyncEnabled = driveSyncEnabled,
                        allowVitalTableManagement = allowVitalTableManagement,
                        tourSteps = tourSteps,
                        onToggleDriveSync = onToggleDriveSync,
                        onSyncGoogleDrive = onSyncGoogleDrive,
                        onOpenGoogleSetup = onOpenGoogleSetup,
                        onMarkUserGuideSeen = onMarkUserGuideSeen,
                        availableUpdate = availableUpdate,
                        updateProgress = updateProgress,
                        updateStatusMessage = updateStatusMessage,
                        updateError = updateError,
                        onInstallUpdate = onInstallUpdate,
                        onOpenUpdateFallbackUrl = onOpenUpdateFallbackUrl,
                        onCheckForUpdate = onCheckForUpdate
                    )

                    ConfettiBurstOverlay(
                        trigger = confettiTrigger,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        }
    }
}

