package com.samiy.financemanager.desktop

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.samiy.financemanager.ui.FinMngrApp
import com.samiy.financemanager.ui.model.FinMngrTab
import com.samiy.financemanager.ui.model.UiTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.Frame
import javax.imageio.ImageIO

fun main() {
    application {
        val repo = remember { DesktopRepository() }
        val savedBounds = remember { DesktopSecurity.readWindowBounds() }
        val windowState = rememberWindowState(
            placement = if (savedBounds?.maximized == true) WindowPlacement.Maximized else WindowPlacement.Floating,
            position = savedBounds?.let { WindowPosition(it.x.dp, it.y.dp) } ?: WindowPosition(80.dp, 40.dp),
            size = DpSize((savedBounds?.width ?: 1280).dp, (savedBounds?.height ?: 820).dp)
        )
        val appIcon = remember {
            runCatching {
                DesktopRepository::class.java.getResourceAsStream("/logo_finmngr.png")?.use {
                    ImageIO.read(it)?.toPainter()
                }
            }.getOrNull()
        }

        val initialTab = remember {
            val savedName = DesktopSecurity.readLastTab()
            FinMngrTab.entries.firstOrNull { it.label.equals(savedName, true) || it.name.equals(savedName, true) }
                ?: FinMngrTab.OVERVIEW
        }

        var db by remember { mutableStateOf(DesktopDatabase()) }
        var dbVersion by remember { mutableLongStateOf(1L) }
        var darkTheme by remember { mutableStateOf(DesktopSecurity.isDarkTheme()) }
        var privacyMasked by remember { mutableStateOf(DesktopSecurity.isPrivacyMode()) }
        var isSyncing by remember { mutableStateOf(false) }
        var activeTab by remember { mutableStateOf(initialTab) }
        var toastMessage by remember { mutableStateOf<String?>(null) }
        var toastIsError by remember { mutableStateOf(false) }
        var showCommandPalette by remember { mutableStateOf(false) }
        var showShortcutsHelp by remember { mutableStateOf(false) }
        var addTxTrigger by remember { mutableIntStateOf(0) }
        var ledgerSearchTrigger by remember { mutableIntStateOf(0) }
        var undoDesktopTx by remember { mutableStateOf<DesktopTransaction?>(null) }
        var undoUiTx by remember { mutableStateOf<UiTransaction?>(null) }
        var hasFreshSync by remember { mutableStateOf(false) }

        val scope = rememberCoroutineScope()

        fun showToast(msg: String, isError: Boolean = false) {
            toastMessage = msg
            toastIsError = isError
        }

        fun triggerSync(force: Boolean) {
            if (isSyncing) return
            scope.launch {
                isSyncing = true
                try {
                    val fresh = withContext(Dispatchers.IO) { repo.syncAll(force) }
                    db = fresh
                    dbVersion += 1L
                    hasFreshSync = true
                    val qCount = repo.pendingMutationCount()
                    showToast(if (qCount > 0) "Synced ($qCount queued)" else "Live Google Sheets synced", false)
                } catch (e: Exception) {
                    showToast("Sync offline/failed: ${e.message}", true)
                } finally {
                    isSyncing = false
                }
            }
        }

        val actions = remember(repo) {
            DesktopUiActions(
                getDb = { db },
                applyDb = { nextDb, msg ->
                    db = nextDb
                    dbVersion += 1L
                    showToast(msg, false)
                },
                onSyncRequested = { force -> triggerSync(force) },
                onToggleDark = {
                    darkTheme = !darkTheme
                    DesktopSecurity.setDarkTheme(darkTheme)
                },
                onTogglePrivacy = {
                    privacyMasked = !privacyMasked
                    DesktopSecurity.setPrivacyMode(privacyMasked)
                },
                onShowToast = { m, err -> showToast(m, err) },
                onStageUndoTx = { deleted -> undoDesktopTx = deleted },
                repo = repo
            )
        }

        var snapshot by remember {
            mutableStateOf(DesktopUiMapper.toSnapshot(db, emptyList(), dbVersion, appVersion = "6.0"))
        }
        LaunchedEffect(db, dbVersion) {
            val next = withContext(Dispatchers.Default) {
                val queued = repo.getQueuedItems()
                DesktopUiMapper.toSnapshot(db, queued, dbVersion, appVersion = "6.0")
            }
            snapshot = next
        }

        LaunchedEffect(snapshot.transactions, undoDesktopTx) {
            val pending = undoDesktopTx
            undoUiTx = if (pending != null) {
                UiTransaction(
                    id = pending.id,
                    syncId = pending.syncId,
                    date = pending.date,
                    formattedDate = pending.formattedDate(),
                    epochDay = pending.epochDay(),
                    credit = pending.credit,
                    debit = pending.debit,
                    net = pending.net,
                    remainder = pending.remainder,
                    debitWithoutSign = pending.debitWithoutSign,
                    category = pending.category,
                    subCategory = pending.subCategory,
                    type = pending.type,
                    account = pending.account,
                    loans = pending.loans,
                    year = pending.year,
                    month = pending.month,
                    cycleYear = pending.year,
                    cycleMonth = pending.month,
                    cycleLabel = "",
                    description = pending.description,
                    taggedCreditCard = pending.taggedCreditCard,
                    isEffectingUnbilled = pending.isEffectingUnbilled,
                    ccOffsetTarget = pending.ccOffsetTarget,
                    syncState = pending.syncState
                )
            } else null
        }

        // Fast startup from encrypted cache + immediate background sheet sync
        LaunchedEffect(Unit) {
            val cached = withContext(Dispatchers.IO) { repo.loadCache() }
            if (cached.accounts.isNotEmpty() || cached.transactions.isNotEmpty() || cached.holdings.isNotEmpty() || cached.loans.isNotEmpty() || cached.creditCards.isNotEmpty()) {
                db = cached
                dbVersion += 1L
            }
            triggerSync(false)
        }

        // Auto-clear toast & undo banners
        LaunchedEffect(toastMessage) {
            if (!toastMessage.isNullOrBlank()) {
                delay(3500)
                toastMessage = null
            }
        }
        LaunchedEffect(undoDesktopTx) {
            if (undoDesktopTx != null) {
                delay(7000)
                undoDesktopTx = null
            }
        }

        Window(
            state = windowState,
            title = "Finance Manager — Desktop v6.0",
            icon = appIcon,
            onCloseRequest = {
                val awtPos = windowState.position
                val isMax = windowState.placement == WindowPlacement.Maximized
                DesktopSecurity.saveWindowBounds(
                    x = awtPos.x.value.toInt(),
                    y = awtPos.y.value.toInt(),
                    width = windowState.size.width.value.toInt(),
                    height = windowState.size.height.value.toInt(),
                    maximized = isMax
                )
                DesktopSecurity.saveLastTab(activeTab.label)
                exitApplication()
            },
            onPreviewKeyEvent = { ev ->
                if (ev.type == KeyEventType.KeyDown) {
                    when {
                        ev.isCtrlPressed && ev.key == Key.K -> {
                            showCommandPalette = !showCommandPalette
                            true
                        }
                        ev.isCtrlPressed && ev.key == Key.N -> {
                            addTxTrigger += 1
                            true
                        }
                        ev.isCtrlPressed && ev.key == Key.F -> {
                            activeTab = FinMngrTab.LEDGER
                            ledgerSearchTrigger += 1
                            true
                        }
                        ev.isCtrlPressed && ev.key == Key.H -> {
                            actions.onTogglePrivacy()
                            true
                        }
                        ev.isCtrlPressed && ev.key == Key.T -> {
                            actions.onToggleTheme()
                            true
                        }
                        ev.key == Key.F5 -> {
                            triggerSync(true)
                            true
                        }
                        ev.key == Key.F1 -> {
                            showShortcutsHelp = !showShortcutsHelp
                            true
                        }
                        else -> false
                    }
                } else false
            }
        ) {
            val awtWindow = window
            LaunchedEffect(Unit) {
                awtWindow.minimumSize = java.awt.Dimension(860, 560)
                if (savedBounds?.maximized == true) {
                    awtWindow.extendedState = Frame.MAXIMIZED_BOTH
                }
            }
            LaunchedEffect(awtWindow, darkTheme) {
                WindowsTitleBarTheme.apply(awtWindow, darkTheme)
                delay(40)
                WindowsTitleBarTheme.apply(awtWindow, darkTheme)
            }

            FinMngrApp(
                snapshot = snapshot,
                actions = actions,
                darkTheme = darkTheme,
                privacyMasked = privacyMasked,
                isSyncing = isSyncing,
                toastMessage = toastMessage,
                toastIsError = toastIsError,
                authLabel = if (hasFreshSync) "Live Sheet" else "Offline Cache",
                isAuthorized = true,
                activeTab = activeTab,
                onSelectTab = { tab ->
                    activeTab = tab
                    DesktopSecurity.saveLastTab(tab.label)
                },
                showCommandPalette = showCommandPalette,
                onOpenCommandPalette = { showCommandPalette = true },
                onDismissCommandPalette = { showCommandPalette = false },
                showShortcutsHelp = showShortcutsHelp,
                onDismissShortcutsHelp = { showShortcutsHelp = false },
                externalOpenAddTxTrigger = addTxTrigger,
                externalLedgerSearchFocusTrigger = ledgerSearchTrigger,
                undoDeletedTx = undoUiTx,
                onUndoDeleteTx = {
                    val del = undoDesktopTx ?: return@FinMngrApp
                    undoDesktopTx = null
                    val restored = repo.stageAddTransaction(
                        db,
                        mapOf(
                            "date" to del.formattedDate(),
                            "type" to del.type,
                            "subCategory" to del.subCategory,
                            "account" to del.account,
                            "loans" to del.loans,
                            "credit" to del.credit,
                            "debitWithoutSign" to del.debitWithoutSign,
                            "debit" to del.debit,
                            "net" to del.net,
                            "description" to del.description,
                            "year" to del.year,
                            "month" to del.month,
                            "taggedCreditCard" to del.taggedCreditCard,
                            "isEffectingUnbilled" to del.isEffectingUnbilled,
                            "ccOffsetTarget" to del.ccOffsetTarget
                        )
                    )
                    db = restored
                    dbVersion += 1L
                    showToast("Restored ${del.subCategory.ifBlank { del.type }}", false)
                },
                onDismissUndo = { undoDesktopTx = null }
            )
        }
    }
}
