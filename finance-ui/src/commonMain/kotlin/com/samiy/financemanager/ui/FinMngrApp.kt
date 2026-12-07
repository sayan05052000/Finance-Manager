package com.samiy.financemanager.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samiy.financemanager.ui.components.ConfirmActionDialog
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.dialogs.AccountTransactionsDialog
import com.samiy.financemanager.ui.dialogs.AddMfTransactionDialog
import com.samiy.financemanager.ui.dialogs.CardFormDialog
import com.samiy.financemanager.ui.dialogs.CardTransactionsDialog
import com.samiy.financemanager.ui.dialogs.CommandPaletteDialog
import com.samiy.financemanager.ui.dialogs.GoalContributionsDialog
import com.samiy.financemanager.ui.dialogs.GoalFormDialog
import com.samiy.financemanager.ui.dialogs.LoanTransactionsDialog
import com.samiy.financemanager.ui.dialogs.MfHistoryDialog
import com.samiy.financemanager.ui.dialogs.PolicyFormDialog
import com.samiy.financemanager.ui.dialogs.QueueInspectorDialog
import com.samiy.financemanager.ui.dialogs.ShortcutsHelpDialog
import com.samiy.financemanager.ui.dialogs.SipFormDialog
import com.samiy.financemanager.ui.dialogs.TransactionDetailsDialog
import com.samiy.financemanager.ui.dialogs.TransactionFormDialog
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.FinMngrTab
import com.samiy.financemanager.ui.model.FinMngrUiActions
import com.samiy.financemanager.ui.model.UiAccount
import com.samiy.financemanager.ui.model.UiCreditCard
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiGoal
import com.samiy.financemanager.ui.model.UiInsurance
import com.samiy.financemanager.ui.model.UiLoan
import com.samiy.financemanager.ui.model.UiMfTransaction
import com.samiy.financemanager.ui.model.UiSip
import com.samiy.financemanager.ui.model.UiTransaction
import com.samiy.financemanager.ui.screens.AccountsPlanningScreen
import com.samiy.financemanager.ui.screens.CycleBudgetScreen
import com.samiy.financemanager.ui.screens.HoldingsScreen
import com.samiy.financemanager.ui.screens.LedgerScreen
import com.samiy.financemanager.ui.screens.OverviewScreen
import com.samiy.financemanager.ui.screens.PlanningSection
import com.samiy.financemanager.ui.theme.FinMngrTheme
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens

@Composable
fun FinMngrApp(
    snapshot: UiDatabaseSnapshot,
    actions: FinMngrUiActions,
    darkTheme: Boolean,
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
    onDismissUndo: () -> Unit = {}
) {
    FinMngrTheme(darkTheme = darkTheme) {
        val p = FinMngrThemeTokens.palette

        var ledgerSearch by remember { mutableStateOf("") }
        var accountsSectionReq by remember { mutableStateOf<PlanningSection?>(null) }
        var accountsSectionTrigger by remember { mutableIntStateOf(0) }

        var showTxDialog by remember { mutableStateOf(false) }
        var editingTx by remember { mutableStateOf<UiTransaction?>(null) }
        var txInitialAccount by remember { mutableStateOf("") }
        var txInitialLoan by remember { mutableStateOf("") }
        var txInitialTaggedCard by remember { mutableStateOf("") }
        var inspectingTx by remember { mutableStateOf<UiTransaction?>(null) }
        var confirmDeleteTx by remember { mutableStateOf<UiTransaction?>(null) }

        var showAddMfDialog by remember { mutableStateOf(false) }
        var mfPreselectScheme by remember { mutableStateOf<String?>(null) }
        var showMfHistoryDialog by remember { mutableStateOf(false) }
        var mfHistoryScheme by remember { mutableStateOf<String?>(null) }
        var confirmDeleteMf by remember { mutableStateOf<UiMfTransaction?>(null) }

        var showSipDialog by remember { mutableStateOf(false) }
        var editingSip by remember { mutableStateOf<UiSip?>(null) }
        var confirmDeleteSip by remember { mutableStateOf<UiSip?>(null) }

        var showCardDialog by remember { mutableStateOf(false) }
        var editingCard by remember { mutableStateOf<UiCreditCard?>(null) }

        var showGoalDialog by remember { mutableStateOf(false) }
        var editingGoal by remember { mutableStateOf<UiGoal?>(null) }
        var inspectingGoal by remember { mutableStateOf<UiGoal?>(null) }
        var confirmDeleteGoal by remember { mutableStateOf<UiGoal?>(null) }

        var showPolicyDialog by remember { mutableStateOf(false) }
        var editingPolicy by remember { mutableStateOf<UiInsurance?>(null) }
        var policyAutoMarkPaid by remember { mutableStateOf(false) }

        var inspectingAccount by remember { mutableStateOf<UiAccount?>(null) }
        var inspectingLoan by remember { mutableStateOf<UiLoan?>(null) }
        var inspectingCard by remember { mutableStateOf<UiCreditCard?>(null) }
        var showQueueDialog by remember { mutableStateOf(false) }

        LaunchedEffect(externalOpenAddTxTrigger) {
            if (externalOpenAddTxTrigger > 0 && isAuthorized) {
                editingTx = null
                txInitialAccount = ""
                txInitialLoan = ""
                txInitialTaggedCard = ""
                showTxDialog = true
            }
        }
        LaunchedEffect(externalOpenAddMfTrigger) {
            if (externalOpenAddMfTrigger > 0 && isAuthorized) {
                mfPreselectScheme = null
                showAddMfDialog = true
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
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val containerWidth = maxWidth
                    val useRail = containerWidth >= 720.dp
                    val listBottomPad = if (useRail) 24.dp else 92.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            DesktopNavRail(
                                activeTab = activeTab,
                                appVersion = snapshot.appVersion,
                                onSelectTab = {
                                    actions.onHapticTick()
                                    onSelectTab(it)
                                },
                                onOpenCommandPalette = onOpenCommandPalette
                            )
                        }

                        Scaffold(
                            containerColor = p.bgCanvas,
                            contentWindowInsets = WindowInsets(0),
                            topBar = {
                                FinMngrTopBar(
                                    snapshot = snapshot,
                                    privacyMasked = privacyMasked,
                                    isSyncing = isSyncing,
                                    authLabel = authLabel,
                                    compactHeader = containerWidth < 500.dp,
                                    onSyncClick = {
                                        actions.onHapticTick()
                                        actions.onSync(true)
                                    },
                                    onQueueClick = { showQueueDialog = true },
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
                                    onAuthClick = actions::onOpenAccountDialog
                                )
                            },
                            bottomBar = {
                                if (!useRail) {
                                    MobileBottomBar(
                                        activeTab = activeTab,
                                        onSelectTab = {
                                            actions.onHapticTick()
                                            onSelectTab(it)
                                        }
                                    )
                                }
                            },
                            floatingActionButton = {
                                if (!useRail) {
                                    FloatingActionButton(
                                        onClick = {
                                            actions.onHapticTick()
                                            if (activeTab == FinMngrTab.HOLDINGS) {
                                                mfPreselectScheme = null
                                                showAddMfDialog = true
                                            } else {
                                                editingTx = null
                                                txInitialAccount = ""
                                                txInitialLoan = ""
                                                txInitialTaggedCard = ""
                                                showTxDialog = true
                                            }
                                        },
                                        containerColor = p.accentCyan,
                                        contentColor = if (p.isDark) Color.Black else Color.White,
                                        shape = CircleShape,
                                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, "Quick Add")
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                when (activeTab) {
                                    FinMngrTab.OVERVIEW -> OverviewScreen(
                                        snapshot = snapshot,
                                        privacyMasked = privacyMasked,
                                        isSyncing = isSyncing,
                                        bottomPadding = listBottomPad,
                                        onNavigateTab = onSelectTab,
                                        onOpenAddTx = {
                                            editingTx = null
                                            txInitialAccount = ""
                                            txInitialLoan = ""
                                            txInitialTaggedCard = ""
                                            showTxDialog = true
                                        },
                                        onOpenAddMf = {
                                            mfPreselectScheme = null
                                            showAddMfDialog = true
                                        },
                                        onOpenSipTracer = {
                                            accountsSectionReq = PlanningSection.SIPS
                                            accountsSectionTrigger += 1
                                            onSelectTab(FinMngrTab.ACCOUNTS)
                                        },
                                        onOpenCards = {
                                            accountsSectionReq = PlanningSection.CARDS
                                            accountsSectionTrigger += 1
                                            onSelectTab(FinMngrTab.ACCOUNTS)
                                        },
                                        onInspectTx = { tx -> inspectingTx = tx },
                                        onPayCard = { card -> actions.onMarkCardPaid(card) },
                                        onMarkPolicyPaid = { pol ->
                                            editingPolicy = pol
                                            policyAutoMarkPaid = true
                                            showPolicyDialog = true
                                        }
                                    )

                                    FinMngrTab.CYCLE -> CycleBudgetScreen(
                                        snapshot = snapshot,
                                        privacyMasked = privacyMasked,
                                        bottomPadding = listBottomPad
                                    )

                                    FinMngrTab.HOLDINGS -> HoldingsScreen(
                                        snapshot = snapshot,
                                        privacyMasked = privacyMasked,
                                        bottomPadding = listBottomPad,
                                        onOpenAddMf = { pre ->
                                            mfPreselectScheme = pre
                                            showAddMfDialog = true
                                        },
                                        onOpenMfHistory = { filter ->
                                            mfHistoryScheme = filter
                                            showMfHistoryDialog = true
                                        }
                                    )

                                    FinMngrTab.LEDGER -> LedgerScreen(
                                        snapshot = snapshot,
                                        privacyMasked = privacyMasked,
                                        externalSearchQuery = ledgerSearch,
                                        bottomPadding = listBottomPad,
                                        onExternalSearchChange = { ledgerSearch = it },
                                        onOpenAddTx = {
                                            editingTx = null
                                            txInitialAccount = ""
                                            txInitialLoan = ""
                                            txInitialTaggedCard = ""
                                            showTxDialog = true
                                        },
                                        onOpenEditTx = { tx ->
                                            editingTx = tx
                                            txInitialAccount = ""
                                            txInitialLoan = ""
                                            txInitialTaggedCard = ""
                                            showTxDialog = true
                                        },
                                        onDeleteTxWithUndo = { tx ->
                                            confirmDeleteTx = tx
                                        },
                                        onInspectTx = { tx -> inspectingTx = tx },
                                        onSortByDate = actions::onSortTransactionsByDate,
                                        onExportCsv = { headers, rows ->
                                            actions.onExportCsv("finmngr-ledger.csv", headers, rows)
                                        }
                                    )

                                    FinMngrTab.ACCOUNTS -> AccountsPlanningScreen(
                                        snapshot = snapshot,
                                        privacyMasked = privacyMasked,
                                        bottomPadding = listBottomPad,
                                        requestedSection = accountsSectionReq,
                                        requestedSectionTrigger = accountsSectionTrigger,
                                        onOpenAccountTx = { acc -> inspectingAccount = acc },
                                        onOpenLoanTx = { ln -> inspectingLoan = ln },
                                        onOpenCardTx = { card -> inspectingCard = card },
                                        onAddTxForAccount = { acc ->
                                            editingTx = null
                                            txInitialAccount = acc.name
                                            txInitialLoan = ""
                                            txInitialTaggedCard = ""
                                            showTxDialog = true
                                        },
                                        onAddTxForLoan = { ln ->
                                            editingTx = null
                                            txInitialAccount = ""
                                            txInitialLoan = ln.name
                                            txInitialTaggedCard = ""
                                            showTxDialog = true
                                        },
                                        onAddTxForCard = { card ->
                                            editingTx = null
                                            txInitialAccount = ""
                                            txInitialLoan = snapshot.loans.firstOrNull { it.name.equals("CREDIT CARD", true) }?.name ?: "CREDIT CARD"
                                            txInitialTaggedCard = card.cardName
                                            showTxDialog = true
                                        },
                                        onAddCard = { editingCard = null; showCardDialog = true },
                                        onEditCard = { c -> editingCard = c; showCardDialog = true },
                                        onMarkCardBilled = actions::onMarkCardBilled,
                                        onMarkCardPaid = actions::onMarkCardPaid,
                                        onAddSip = { editingSip = null; showSipDialog = true },
                                        onEditSip = { s -> editingSip = s; showSipDialog = true },
                                        onDeleteSip = { s -> confirmDeleteSip = s },
                                        onAdvanceSip = actions::onAdvanceSipCycle,
                                        onToggleCurrentSip = { s ->
                                            val cur = if (s.currentStatus.equals("Paid", true)) "Not Paid" else "Paid"
                                            actions.onUpdateSipStatus(s, "current", cur)
                                        },
                                        onToggleNextSip = { s ->
                                            val next = if (s.nextStatus.equals("Paid", true)) "Not Paid" else "Paid"
                                            actions.onUpdateSipStatus(s, "next", next)
                                        },
                                        onAddGoal = { editingGoal = null; showGoalDialog = true },
                                        onEditGoal = { g -> editingGoal = g; showGoalDialog = true },
                                        onDeleteGoal = { g -> confirmDeleteGoal = g },
                                        onInspectGoal = { g -> inspectingGoal = g },
                                        onAddPolicy = {
                                            editingPolicy = null
                                            policyAutoMarkPaid = false
                                            showPolicyDialog = true
                                        },
                                        onEditPolicy = { pol, autoPay ->
                                            editingPolicy = pol
                                            policyAutoMarkPaid = autoPay
                                            showPolicyDialog = true
                                        }
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    AnimatedVisibility(visible = undoDeletedTx != null && onUndoDeleteTx != null) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = p.bgCardSecondary,
                                            border = BorderStroke(1.dp, p.amber)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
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
                                        }
                                    }

                                    AnimatedVisibility(visible = !toastMessage.isNullOrBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (toastIsError) p.redBg else p.bgCardSecondary,
                                            border = BorderStroke(1.dp, if (toastIsError) p.rose else p.accentCyan)
                                        ) {
                                            Text(
                                                toastMessage.orEmpty(),
                                                color = if (toastIsError) p.rose else p.textPrimary,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showTxDialog) {
                        TransactionFormDialog(
                            snapshot = snapshot,
                            existing = editingTx,
                            privacyMasked = privacyMasked,
                            initialAccount = txInitialAccount,
                            initialLoan = txInitialLoan,
                            initialTaggedCard = txInitialTaggedCard,
                            onSubmit = { draft ->
                                actions.onHapticConfirm()
                                actions.onSaveTransaction(draft)
                            },
                            onDismiss = { showTxDialog = false }
                        )
                    }

                    inspectingTx?.let { tx ->
                        TransactionDetailsDialog(
                            tx = tx,
                            privacyMasked = privacyMasked,
                            onEdit = {
                                editingTx = tx
                                txInitialAccount = ""
                                txInitialLoan = ""
                                txInitialTaggedCard = ""
                                showTxDialog = true
                            },
                            onDelete = { confirmDeleteTx = tx },
                            onDismiss = { inspectingTx = null }
                        )
                    }

                    confirmDeleteTx?.let { tx ->
                        ConfirmActionDialog(
                            title = "Delete Transaction?",
                            message = "Remove ${tx.subCategory.ifBlank { tx.type }} (${FinMngrFormat.formatInr(tx.effectiveAmount, privacyMasked)}) from ${tx.formattedDate}?",
                            confirmLabel = "Delete",
                            isDestructive = true,
                            onConfirm = {
                                actions.onHapticConfirm()
                                actions.onDeleteTransaction(tx)
                            },
                            onDismiss = { confirmDeleteTx = null }
                        )
                    }

                    if (showAddMfDialog) {
                        AddMfTransactionDialog(
                            snapshot = snapshot,
                            preselectedScheme = mfPreselectScheme,
                            onSubmit = { draft ->
                                actions.onHapticConfirm()
                                actions.onAddMfTransaction(draft)
                            },
                            onDismiss = { showAddMfDialog = false }
                        )
                    }

                    if (showMfHistoryDialog) {
                        MfHistoryDialog(
                            snapshot = snapshot,
                            schemeFilter = mfHistoryScheme,
                            privacyMasked = privacyMasked,
                            onAddTrade = { pre ->
                                mfPreselectScheme = pre
                                showAddMfDialog = true
                            },
                            onDeleteTrade = { mfTx -> confirmDeleteMf = mfTx },
                            onDismiss = { showMfHistoryDialog = false }
                        )
                    }

                    confirmDeleteMf?.let { mfTx ->
                        ConfirmActionDialog(
                            title = "Delete MF Trade?",
                            message = "Remove ${mfTx.schemeName} (${FinMngrFormat.formatDecimal(mfTx.units, 3)} units) on ${mfTx.formattedDate}?",
                            confirmLabel = "Delete",
                            isDestructive = true,
                            onConfirm = {
                                actions.onHapticConfirm()
                                actions.onDeleteMfTransaction(mfTx)
                            },
                            onDismiss = { confirmDeleteMf = null }
                        )
                    }

                    if (showSipDialog) {
                        SipFormDialog(
                            snapshot = snapshot,
                            existing = editingSip,
                            onSubmit = { draft, isEdit ->
                                actions.onHapticConfirm()
                                actions.onSaveSip(draft, isEdit)
                            },
                            onDismiss = { showSipDialog = false }
                        )
                    }

                    confirmDeleteSip?.let { sip ->
                        ConfirmActionDialog(
                            title = "Remove SIP?",
                            message = "Remove ${sip.fundName} from SIP Tracer?",
                            confirmLabel = "Remove",
                            isDestructive = true,
                            onConfirm = {
                                actions.onHapticConfirm()
                                actions.onDeleteSip(sip.fundName)
                            },
                            onDismiss = { confirmDeleteSip = null }
                        )
                    }

                    if (showCardDialog) {
                        CardFormDialog(
                            existing = editingCard,
                            onSubmit = { draft ->
                                actions.onHapticConfirm()
                                if (editingCard != null) actions.onUpdateCreditCard(draft)
                                else actions.onAddCreditCard(draft)
                            },
                            onDismiss = { showCardDialog = false }
                        )
                    }

                    if (showGoalDialog) {
                        GoalFormDialog(
                            snapshot = snapshot,
                            existing = editingGoal,
                            onSubmit = { draft ->
                                actions.onHapticConfirm()
                                actions.onSaveGoal(draft)
                            },
                            onDismiss = { showGoalDialog = false }
                        )
                    }

                    inspectingGoal?.let { g ->
                        GoalContributionsDialog(
                            goal = g,
                            snapshot = snapshot,
                            privacyMasked = privacyMasked,
                            onEdit = {
                                editingGoal = g
                                showGoalDialog = true
                            },
                            onDismiss = { inspectingGoal = null }
                        )
                    }

                    confirmDeleteGoal?.let { g ->
                        ConfirmActionDialog(
                            title = "Delete Goal?",
                            message = "Remove goal \"${g.name}\"?",
                            confirmLabel = "Delete",
                            isDestructive = true,
                            onConfirm = {
                                actions.onHapticConfirm()
                                actions.onDeleteGoal(g.name)
                            },
                            onDismiss = { confirmDeleteGoal = null }
                        )
                    }

                    if (showPolicyDialog) {
                        PolicyFormDialog(
                            existing = editingPolicy,
                            autoMarkPaid = policyAutoMarkPaid,
                            onSubmit = { draft ->
                                actions.onHapticConfirm()
                                if (editingPolicy != null) actions.onUpdatePolicy(draft)
                                else actions.onAddPolicy(draft)
                            },
                            onDismiss = { showPolicyDialog = false }
                        )
                    }

                    inspectingAccount?.let { acc ->
                        AccountTransactionsDialog(
                            account = acc,
                            snapshot = snapshot,
                            privacyMasked = privacyMasked,
                            onLogTx = { accName ->
                                editingTx = null
                                txInitialAccount = accName
                                txInitialLoan = ""
                                txInitialTaggedCard = ""
                                showTxDialog = true
                            },
                            onInspectTx = { tx -> inspectingTx = tx },
                            onDismiss = { inspectingAccount = null }
                        )
                    }

                    inspectingLoan?.let { ln ->
                        LoanTransactionsDialog(
                            loan = ln,
                            snapshot = snapshot,
                            privacyMasked = privacyMasked,
                            onLogTx = { loanName ->
                                editingTx = null
                                txInitialAccount = ""
                                txInitialLoan = loanName
                                txInitialTaggedCard = ""
                                showTxDialog = true
                            },
                            onInspectTx = { tx -> inspectingTx = tx },
                            onDismiss = { inspectingLoan = null }
                        )
                    }

                    inspectingCard?.let { card ->
                        CardTransactionsDialog(
                            card = card,
                            snapshot = snapshot,
                            privacyMasked = privacyMasked,
                            onLogTx = { cardName ->
                                editingTx = null
                                txInitialAccount = ""
                                txInitialLoan = snapshot.loans.firstOrNull { it.name.equals("CREDIT CARD", true) }?.name ?: "CREDIT CARD"
                                txInitialTaggedCard = cardName
                                showTxDialog = true
                            },
                            onInspectTx = { tx -> inspectingTx = tx },
                            onDismiss = { inspectingCard = null }
                        )
                    }

                    if (showQueueDialog) {
                        QueueInspectorDialog(
                            items = snapshot.pendingQueueItems,
                            onSyncNow = { actions.onSync(true) },
                            onDiscard = actions::onDiscardQueueItem,
                            onClearAll = actions::onClearQueue,
                            onDismiss = { showQueueDialog = false }
                        )
                    }

                    if (showCommandPalette) {
                        CommandPaletteDialog(
                            snapshot = snapshot,
                            onNavigateTab = onSelectTab,
                            onOpenAddTx = { editingTx = null; txInitialAccount = ""; txInitialLoan = ""; txInitialTaggedCard = ""; showTxDialog = true },
                            onOpenAddMf = { mfPreselectScheme = null; showAddMfDialog = true },
                            onOpenAddSip = { editingSip = null; showSipDialog = true },
                            onOpenAddGoal = { editingGoal = null; showGoalDialog = true },
                            onSync = { actions.onSync(true) },
                            onTogglePrivacy = actions::onTogglePrivacy,
                            onToggleTheme = actions::onToggleTheme,
                            onDismiss = onDismissCommandPalette
                        )
                    }

                    if (showShortcutsHelp) {
                        ShortcutsHelpDialog(onDismiss = onDismissShortcutsHelp)
                    }
                }
            }
        }
    }
}

@Composable
private fun FinMngrTopBar(
    snapshot: UiDatabaseSnapshot,
    privacyMasked: Boolean,
    isSyncing: Boolean,
    authLabel: String,
    compactHeader: Boolean,
    onSyncClick: () -> Unit,
    onQueueClick: () -> Unit,
    onCyclePillClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    onThemeClick: () -> Unit,
    onAuthClick: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val cyc = snapshot.currentCycle
    val spendFrac = if (cyc.budget > 0) (cyc.totalSpend / cyc.budget).toFloat().coerceIn(0f, 1f) else 0f

    Surface(
        color = p.headerStart,
        border = BorderStroke(0.8.dp, p.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = if (compactHeader) 12.dp else 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Brush.linearGradient(listOf(p.accentCyan, p.mint))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("₹", color = Color.Black, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("FinMngr", color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                            Text("v${snapshot.appVersion}", color = p.textMuted, fontSize = 10.sp, maxLines = 1)
                        }
                        TnumText(
                            text = FinMngrFormat.formatInr(snapshot.estimatedNetWorth, privacyMasked, 0),
                            color = p.mint,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (snapshot.pendingQueueCount > 0) {
                        PillChip(
                            label = "${snapshot.pendingQueueCount}Q",
                            textColor = p.amber,
                            containerColor = p.amberBg,
                            onClick = onQueueClick,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                    val iconBtnSize = if (compactHeader) 36.dp else 38.dp
                    IconButton(onClick = onSyncClick, modifier = Modifier.size(iconBtnSize)) {
                        SyncSpinningIcon(isSyncing = isSyncing, p = p)
                    }
                    IconButton(onClick = onPrivacyClick, modifier = Modifier.size(iconBtnSize)) {
                        Icon(
                            imageVector = if (privacyMasked) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "Privacy Mask",
                            tint = if (privacyMasked) p.amber else p.textSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onThemeClick, modifier = Modifier.size(iconBtnSize)) {
                        Icon(
                            imageVector = Icons.Rounded.Brightness6,
                            contentDescription = "Toggle Theme",
                            tint = p.textSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = p.bgPill,
                        border = BorderStroke(1.dp, p.mint.copy(alpha = 0.65f)),
                        modifier = Modifier.clickable(onClick = onAuthClick)
                    ) {
                        Text(
                            text = authLabel.take(if (compactHeader) 6 else 14),
                            color = p.mint,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = p.bgCard,
                border = BorderStroke(0.8.dp, p.border),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onCyclePillClick)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${cyc.cycleMonth.ifBlank { "Active Cycle" }} • ${cyc.daysLeft}d left",
                            color = p.amber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TnumText(
                            text = "${FinMngrFormat.formatInr(cyc.canSpendPerDay, privacyMasked, 0)}/day",
                            color = if (cyc.canSpendPerDay >= 0) p.accentCyan else p.rose,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { spendFrac },
                        color = if (cyc.remainder >= 0) p.accentCyan else p.rose,
                        trackColor = p.bgPill,
                        modifier = Modifier.fillMaxWidth().height(3.5.dp).clip(RoundedCornerShape(100.dp))
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncSpinningIcon(
    isSyncing: Boolean,
    p: com.samiy.financemanager.ui.theme.FinMngrPalette
) {
    if (isSyncing) {
        val rotation by rememberInfiniteTransition(label = "sync_spin").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sync_deg"
        )
        Icon(
            imageVector = Icons.Rounded.Sync,
            contentDescription = "Sync",
            tint = p.accentCyan,
            modifier = Modifier.size(19.dp).rotate(rotation)
        )
    } else {
        Icon(
            imageVector = Icons.Rounded.Sync,
            contentDescription = "Sync",
            tint = p.textSecondary,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun MobileBottomBar(
    activeTab: FinMngrTab,
    onSelectTab: (FinMngrTab) -> Unit
) {
    val p = FinMngrThemeTokens.palette
    NavigationBar(
        containerColor = p.headerStart,
        tonalElevation = 0.dp
    ) {
        FinMngrTab.entries.forEach { tab ->
            val selected = tab == activeTab
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = { Icon(tabIcon(tab), contentDescription = tab.label, modifier = Modifier.size(20.dp)) },
                label = { Text(tab.label, fontSize = 10.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = p.accentCyan,
                    selectedTextColor = p.accentCyan,
                    indicatorColor = p.greenBg,
                    unselectedIconColor = p.textMuted,
                    unselectedTextColor = p.textMuted
                )
            )
        }
    }
}

@Composable
private fun DesktopNavRail(
    activeTab: FinMngrTab,
    appVersion: String,
    onSelectTab: (FinMngrTab) -> Unit,
    onOpenCommandPalette: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    NavigationRail(
        containerColor = p.headerStart,
        modifier = Modifier.fillMaxHeight().width(86.dp),
        header = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(p.accentCyan, p.mint))),
                    contentAlignment = Alignment.Center
                ) {
                    Text("₹", color = Color.Black, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.height(4.dp))
                Text("v$appVersion", color = p.textMuted, fontSize = 10.sp)
                Spacer(Modifier.height(8.dp))
                IconButton(onClick = onOpenCommandPalette) {
                    Icon(Icons.Rounded.Search, "Command Palette (Ctrl+K)", tint = p.accentCyan)
                }
            }
        }
    ) {
        FinMngrTab.entries.forEach { tab ->
            val selected = tab == activeTab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = { Icon(tabIcon(tab), contentDescription = tab.label) },
                label = { Text(tab.label, fontSize = 10.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = p.accentCyan,
                    selectedTextColor = p.accentCyan,
                    indicatorColor = p.greenBg,
                    unselectedIconColor = p.textMuted,
                    unselectedTextColor = p.textMuted
                )
            )
        }
    }
}

private fun tabIcon(tab: FinMngrTab) = when (tab) {
    FinMngrTab.OVERVIEW -> Icons.Rounded.Dashboard
    FinMngrTab.CYCLE -> Icons.Rounded.Schedule
    FinMngrTab.HOLDINGS -> Icons.AutoMirrored.Rounded.ShowChart
    FinMngrTab.LEDGER -> Icons.AutoMirrored.Rounded.ReceiptLong
    FinMngrTab.ACCOUNTS -> Icons.Rounded.AccountBalance
}

@Composable
private fun UnauthorizedGate(
    title: String,
    reason: String,
    buttonText: String,
    onAction: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    Box(modifier = Modifier.fillMaxSize().background(p.bgCanvas), contentAlignment = Alignment.Center) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = p.bgCard,
            border = BorderStroke(1.dp, p.borderLuminous),
            modifier = Modifier.padding(24.dp).fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Rounded.Lock, null, tint = p.accentCyan, modifier = Modifier.size(42.dp))
                Text(title, color = p.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                if (reason.isNotBlank()) {
                    Text(reason, color = p.textSecondary, fontSize = 13.sp)
                }
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan)
                ) {
                    Text(buttonText, color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
