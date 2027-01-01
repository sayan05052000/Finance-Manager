package com.samiy.financemanager.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.isTraySupported
import androidx.compose.ui.window.rememberTrayState
import androidx.compose.ui.window.rememberWindowState
import com.samiy.financemanager.core.AppPinSecurity
import com.samiy.financemanager.core.AppUpdateChecker
import com.samiy.financemanager.core.DriveLockBusyException
import com.samiy.financemanager.core.PeerSyncProtocol
import com.samiy.financemanager.core.PinCredential
import com.samiy.financemanager.core.SyncProtocol
import java.awt.Desktop
import java.io.File
import java.net.URI
import java.util.concurrent.atomic.AtomicBoolean
import com.samiy.financemanager.ui.FinMngrApp
import com.samiy.financemanager.ui.model.FinMngrHostCallbacks
import com.samiy.financemanager.ui.model.FinMngrHostState
import com.samiy.financemanager.ui.model.FinMngrTab
import com.samiy.financemanager.ui.model.UiTransaction
import com.samiy.financemanager.ui.model.UiUpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.AWTEvent
import java.awt.Frame
import java.awt.Toolkit
import java.awt.event.AWTEventListener
import javax.imageio.ImageIO
import javax.swing.SwingUtilities

fun main() {
    application {
        val repo = remember { DesktopRepository() }
        remember {
            val prefs = java.util.prefs.Preferences.userNodeForPackage(DesktopRepository::class.java)
            val initialScope = DesktopSecurity.readGoogleSession()?.email?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
                ?.let { SyncProtocol.sha256Hex(it).take(12) } ?: "default"
            fun scopedKey(base: String) = if (initialScope == "default") base else "${base}_$initialScope"
            val iconRaw = prefs.get(scopedKey("category_icon_overrides"), null)
                ?: prefs.get("category_icon_overrides", null)
            com.samiy.financemanager.ui.theme.CategoryIconStore.loadEncoded(iconRaw, scopeKey = initialScope)
            com.samiy.financemanager.ui.theme.CategoryIconStore.onPersist = { encoded ->
                prefs.put(scopedKey("category_icon_overrides"), encoded)
            }
            com.samiy.financemanager.ui.theme.FinMngrUiPrefsStore.load(
                fontVibeId = prefs.get(scopedKey("font_vibe"), null) ?: prefs.get("font_vibe", null),
                swipeHintDismissed = prefs.getBoolean(scopedKey("ledger_swipe_hint_dismissed"), prefs.getBoolean("ledger_swipe_hint_dismissed", false)),
                reducedMotionEnabled = prefs.getBoolean(scopedKey("reduced_motion"), prefs.getBoolean("reduced_motion", false)),
                highContrastEnabled = prefs.getBoolean(scopedKey("high_contrast"), prefs.getBoolean("high_contrast", false)),
                scopeKey = initialScope
            )
            com.samiy.financemanager.ui.theme.FinMngrUiPrefsStore.onPersistFontVibe = { id ->
                prefs.put(scopedKey("font_vibe"), id)
            }
            com.samiy.financemanager.ui.theme.FinMngrUiPrefsStore.onPersistLedgerSwipeHintDismissed = { dismissed ->
                prefs.putBoolean(scopedKey("ledger_swipe_hint_dismissed"), dismissed)
            }
            com.samiy.financemanager.ui.theme.FinMngrUiPrefsStore.onPersistReducedMotion = { enabled ->
                prefs.putBoolean(scopedKey("reduced_motion"), enabled)
            }
            com.samiy.financemanager.ui.theme.FinMngrUiPrefsStore.onPersistHighContrast = { enabled ->
                prefs.putBoolean(scopedKey("high_contrast"), enabled)
            }
            true
        }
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
        var themePresetId by remember { mutableStateOf(DesktopSecurity.getThemePreset(darkTheme)) }
        var nonZeroAccountsOnly by remember { mutableStateOf(DesktopSecurity.isNonZeroAccountsOnly()) }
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
        var undoDesktopDestinationTx by remember { mutableStateOf<DesktopTransaction?>(null) }
        var undoUiTx by remember { mutableStateOf<UiTransaction?>(null) }
        var hasFreshSync by remember { mutableStateOf(false) }
        var windowVisible by remember { mutableStateOf(true) }

        var googleSession by remember { mutableStateOf(DesktopSecurity.readGoogleSession()) }
        val oauthClientId = remember { DesktopSecurity.readGoogleOAuthClientId() }
        val oauthClientSecret = remember { DesktopSecurity.readGoogleOAuthClientSecret() }
        var showGoogleAccountDialog by remember { mutableStateOf(false) }
        var googleSignInBusy by remember { mutableStateOf(false) }

        val signedInEmail = googleSession?.email?.trim().orEmpty()
        val isSignedIn = signedInEmail.isNotBlank()
        val sheetSyncEnabled = DesktopSecurity.isSheetSyncAllowed(signedInEmail)
        var driveSyncEnabled by remember(signedInEmail) {
            mutableStateOf(sheetSyncEnabled || DesktopSecurity.isDriveSyncEnabled(signedInEmail))
        }
        var hasSeenUserGuide by remember(signedInEmail) {
            mutableStateOf(if (signedInEmail.isBlank()) true else DesktopSecurity.hasSeenUserGuide(signedInEmail))
        }

        var pinCredential by remember { mutableStateOf<PinCredential?>(null) }
        var pinUnlocked by remember { mutableStateOf(false) }
        var lastActivityMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
        var localWriteSeq by remember { mutableLongStateOf(0L) }
        val driveSyncBusy = remember { AtomicBoolean(false) }
        var pairingCode by remember { mutableStateOf(AppPinSecurity.generatePairingCode()) }
        var peerHostPort by remember { mutableIntStateOf(PeerSyncProtocol.DEFAULT_TCP_PORT) }
        val peerHostIps = remember { PeerSyncProtocol.getLocalLanAddresses() }

        var availableUpdate by remember { mutableStateOf<UiUpdateInfo?>(null) }
        var dismissedUpdateVer by remember { mutableStateOf<String?>(null) }
        var isCheckingUpdate by remember { mutableStateOf(false) }
        var updateProgress by remember { mutableStateOf<Int?>(null) }
        var updateStatusMessage by remember { mutableStateOf<String?>(null) }
        var updateError by remember { mutableStateOf<String?>(null) }

        val scope = rememberCoroutineScope()

        fun showToast(msg: String, isError: Boolean = false) {
            toastMessage = msg
            toastIsError = isError
        }

        fun checkForUpdates(manual: Boolean) {
            if (isCheckingUpdate) return
            scope.launch {
                isCheckingUpdate = true
                if (manual) updateError = null
                val checkResult = withContext(Dispatchers.IO) {
                    DesktopAppUpdater.checkLatest(DesktopUiMapper.APP_VERSION)
                }
                isCheckingUpdate = false
                checkResult.onSuccess { found ->
                    if (found != null) {
                        availableUpdate = found
                        if (manual) dismissedUpdateVer = null
                    } else if (manual) {
                        showToast("You're already on the latest version (v${DesktopUiMapper.APP_VERSION})", false)
                    }
                }.onFailure { err ->
                    if (manual) {
                        showToast("Update check failed: ${err.message ?: "Check internet connection"}", true)
                    }
                }
            }
        }

        fun downloadAndInstallWindowsUpdate(upd: UiUpdateInfo) {
            if (updateProgress != null) return
            scope.launch {
                updateError = null
                updateProgress = 0
                updateStatusMessage = "Downloading v${upd.latestVersion}…"
                val res = withContext(Dispatchers.IO) {
                    DesktopAppUpdater.downloadInstaller(upd) { pct -> updateProgress = pct }
                }
                updateProgress = null
                res.onSuccess { exeFile ->
                    updateStatusMessage = "Opening installer and closing Finance Manager…"
                    runCatching {
                        ProcessBuilder(exeFile.absolutePath).start()
                    }.onSuccess {
                        delay(350L)
                        exitApplication()
                    }.onFailure { err ->
                        updateError = "Could not launch installer: ${err.message}"
                    }
                }.onFailure { err ->
                    updateStatusMessage = null
                    updateError = err.message ?: "Download failed — click Open Download Page below"
                }
            }
        }

        LaunchedEffect(Unit) {
            checkForUpdates(manual = false)
            delay(5_000L)
            if (availableUpdate == null && !isCheckingUpdate) {
                checkForUpdates(manual = false)
            }
            while (true) {
                delay(15 * 60 * 1000L)
                if (availableUpdate == null && !isCheckingUpdate) {
                    checkForUpdates(manual = false)
                }
            }
        }

        fun startGoogleSignIn() {
            if (googleSignInBusy) return
            if (oauthClientId.isBlank()) {
                showToast("Desktop Google Sign-In is not bundled in this build.", true)
                return
            }
            scope.launch {
                googleSignInBusy = true
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        DesktopGoogleAuthManager.signInWithBrowserPkce(
                            oauthClientId,
                            oauthClientSecret
                        )
                    }
                }
                googleSignInBusy = false
                res.onSuccess { session ->
                    val switched = DesktopSecurity.resetAccountCacheIfEmailChanged(session.email)
                    googleSession = session
                    if (switched) {
                        db = DesktopDatabase()
                        dbVersion += 1L
                        hasFreshSync = false
                        undoDesktopTx = null
                        undoDesktopDestinationTx = null
                        undoDesktopDestinationTx = null
                    }
                    pinCredential = DesktopSecurity.readPinCredential(session.email)
                    pinUnlocked = false
                    showGoogleAccountDialog = false
                    showToast("Signed in as ${session.email}", false)
                }.onFailure { err ->
                    showToast(err.message ?: "Google sign-in failed", true)
                }
            }
        }

        val peerServer = remember(repo) {
            PeerSyncProtocol.HostServer(
                pairingCodeProvider = { pairingCode },
                lookupPeerKey = { devId -> DesktopSecurity.readPeerKey(devId) },
                savePeerKey = { devId, keyB64 -> DesktopSecurity.savePeerKey(devId, keyB64) },
                onBundleExchange = { remoteBundle ->
                    if (googleSession?.email.isNullOrBlank()) {
                        throw IllegalStateException("Windows app must be signed into Google before syncing.")
                    }
                    val currentSnapshotDb = db
                    val replyBundle = repo.buildPeerBundle(currentSnapshotDb)
                    val (mergedDb, merge) = repo.applyPeerBundle(currentSnapshotDb, remoteBundle)
                    SwingUtilities.invokeLater {
                        db = mergedDb
                        dbVersion += 1L
                        merge.resolvedPin?.let {
                            pinCredential = it
                            if (!pinUnlocked) pinUnlocked = false
                        }
                        val incCount = merge.incomingNewPendingState.totalPendingCount()
                        showToast(
                            "Peer synced with ${remoteBundle.deviceName.ifBlank { "Android" }} ($incCount new)",
                            false
                        )
                    }
                    replyBundle
                }
            ).apply {
                setPreviewProvider {
                    if (googleSession?.email.isNullOrBlank()) {
                        throw IllegalStateException("Sign in on Windows first.")
                    }
                    repo.buildPeerBundle(db)
                }
            }
        }

        DisposableEffect(peerServer) {
            try {
                peerServer.start()
                peerHostPort = peerServer.boundPort
            } catch (_: Exception) {}
            val awtListener = AWTEventListener { _ ->
                lastActivityMs = System.currentTimeMillis()
            }
            try {
                Toolkit.getDefaultToolkit().addAWTEventListener(
                    awtListener,
                    AWTEvent.MOUSE_EVENT_MASK or AWTEvent.KEY_EVENT_MASK
                )
            } catch (_: Exception) {}
            onDispose {
                try { Toolkit.getDefaultToolkit().removeAWTEventListener(awtListener) } catch (_: Exception) {}
                peerServer.stop()
            }
        }

        // Auto-lock after 2 minutes of inactivity
        LaunchedEffect(pinUnlocked, pinCredential) {
            if (pinUnlocked && pinCredential?.isConfigured == true) {
                while (pinUnlocked) {
                    delay(5_000L)
                    if (System.currentTimeMillis() - lastActivityMs >= 120_000L) {
                        pinUnlocked = false
                        break
                    }
                }
            }
        }

        suspend fun syncViaGoogleDrive(
            silent: Boolean = false,
            forceUpload: Boolean = !silent,
            overwriteRemote: Boolean = false
        ): Result<String> {
            if (!isSignedIn) {
                return Result.failure(IllegalStateException("Sign in with a Google account first"))
            }
            if (silent && !driveSyncBusy.compareAndSet(false, true)) {
                return Result.success("Background Drive sync already running")
            }
            if (!silent) {
                while (!driveSyncBusy.compareAndSet(false, true)) {
                    delay(80L)
                }
            }
            return try {
                withContext(Dispatchers.IO) {
                    runCatching {
                        val (email, token) = DesktopGoogleAuthManager.ensureFreshAccessToken(
                            clientId = oauthClientId,
                            clientSecret = oauthClientSecret
                        )
                        val snapshotDb = db
                        val (mergedDb, outcome) = repo.syncWithGoogleDrive(
                            currentDb = snapshotDb,
                            accessToken = token,
                            expectedEmail = email,
                            forceUpload = forceUpload,
                            overwriteRemote = overwriteRemote
                        )
                        val reloadedPin = DesktopSecurity.readPinCredential(email)
                        if (outcome.remoteHadChanges || forceUpload || overwriteRemote || reloadedPin != pinCredential) {
                            SwingUtilities.invokeLater {
                                if (outcome.remoteHadChanges || overwriteRemote) {
                                    db = mergedDb
                                    dbVersion += 1L
                                }
                                reloadedPin?.let { pinCredential = it }
                            }
                        }
                        val msg = when {
                            overwriteRemote -> "Workspace wiped cleanly on device & Google Drive (${outcome.accountEmail})"
                            outcome.remoteBundle != null -> "Google Drive synced (${outcome.accountEmail})"
                            else -> "Uploaded local state to Google Drive (${outcome.accountEmail})"
                        }
                        if (!silent) {
                            SwingUtilities.invokeLater { showToast(msg, false) }
                        } else if (outcome.remoteHadChanges) {
                            SwingUtilities.invokeLater { showToast("Updated from Google Drive", false) }
                        }
                        msg
                    }.onFailure { err ->
                        if (!silent) {
                            val errMsg = if (err is DriveLockBusyException) {
                                "Another device is syncing via Drive right now; try again shortly"
                            } else {
                                err.message ?: "Google Drive sync failed"
                            }
                            SwingUtilities.invokeLater { showToast(errMsg, err !is DriveLockBusyException) }
                        }
                    }
                }
            } finally {
                driveSyncBusy.set(false)
            }
        }

        fun triggerSync(force: Boolean) {
            if (!DesktopSecurity.isSheetSyncAllowed(googleSession?.email)) {
                if (!driveSyncEnabled) {
                    showToast("Google Drive sync is off — enable it in Account or Peer Sync settings if needed", false)
                    return
                }
                if (isSyncing) return
                scope.launch {
                    isSyncing = true
                    try {
                        syncViaGoogleDrive(silent = false, forceUpload = force)
                    } finally {
                        isSyncing = false
                    }
                }
                return
            }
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
                    localWriteSeq += 1L
                    showToast(msg, false)
                },
                onSyncRequested = { force -> triggerSync(force) },
                onToggleDark = {
                    val nextDark = !darkTheme
                    darkTheme = nextDark
                    DesktopSecurity.setDarkTheme(nextDark)
                    themePresetId = DesktopSecurity.getThemePreset(nextDark)
                    val preset = com.samiy.financemanager.ui.theme.FinMngrThemePreset.resolve(themePresetId, nextDark)
                    showToast("${preset.label} theme active", false)
                },
                onSelectThemePresetUi = { id ->
                    val preset = com.samiy.financemanager.ui.theme.FinMngrThemePreset.fromId(id)
                    if (preset != null) {
                        darkTheme = preset.isDark
                        themePresetId = preset.id
                        DesktopSecurity.setThemePreset(preset.id, preset.isDark)
                        showToast("${preset.label} theme active", false)
                    }
                },
                onSetNonZeroAccountsOnlyUi = { enabled ->
                    nonZeroAccountsOnly = enabled
                    DesktopSecurity.setNonZeroAccountsOnly(enabled)
                },
                onTogglePrivacy = {
                    privacyMasked = !privacyMasked
                    DesktopSecurity.setPrivacyMode(privacyMasked)
                },
                onOpenAuthDialogUi = { showGoogleAccountDialog = true },
                onShowToast = { m, err -> showToast(m, err) },
                onStageUndoTx = { deleted, destination ->
                    undoDesktopTx = deleted
                    undoDesktopDestinationTx = destination
                },
                repo = repo
            )
        }

        var snapshot by remember {
            mutableStateOf(
                DesktopUiMapper.toSnapshot(db, emptyList(), dbVersion, holdingsEnabled = sheetSyncEnabled)
            )
        }
        LaunchedEffect(db, dbVersion, sheetSyncEnabled) {
            val next = withContext(Dispatchers.Default) {
                val queued = if (sheetSyncEnabled) repo.getQueuedItems() else emptyList()
                DesktopUiMapper.toSnapshot(db, queued, dbVersion, holdingsEnabled = sheetSyncEnabled)
            }
            snapshot = next
        }

        LaunchedEffect(snapshot.transactions, undoDesktopTx, undoDesktopDestinationTx) {
            val pending = undoDesktopTx
            val pendingDestination = undoDesktopDestinationTx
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
                    syncState = pending.syncState,
                    destinationAccount = pendingDestination?.account.orEmpty(),
                    destinationLoans = pendingDestination?.loans.orEmpty(),
                    destinationTaggedCreditCard = pendingDestination?.taggedCreditCard.orEmpty(),
                    destinationIsEffectingUnbilled = pendingDestination?.isEffectingUnbilled ?: true
                )
            } else null
        }

        fun toggleDriveSyncOptIn(enabled: Boolean) {
            if (signedInEmail.isBlank()) return
            val effective = sheetSyncEnabled || enabled
            DesktopSecurity.setDriveSyncEnabled(effective, signedInEmail)
            driveSyncEnabled = effective
            if (effective) {
                scope.launch { syncViaGoogleDrive(silent = false, forceUpload = false) }
            } else {
                showToast("Google Drive sync turned off (local & LAN mode)", false)
            }
        }

        // Load encrypted cache & PIN only when signed into a Google account; start initial Drive sync only if enabled
        LaunchedEffect(signedInEmail) {
            if (signedInEmail.isBlank()) {
                db = DesktopDatabase()
                dbVersion += 1L
                localWriteSeq = 0L
                pinCredential = null
                pinUnlocked = false
                hasFreshSync = false
                undoDesktopTx = null
                undoDesktopDestinationTx = null
                undoDesktopDestinationTx = null
            } else {
                withContext(Dispatchers.IO) {
                    DesktopSecurity.resetAccountCacheIfEmailChanged(signedInEmail)
                }
                pinCredential = DesktopSecurity.readPinCredential(signedInEmail)
                val cached = withContext(Dispatchers.IO) { repo.loadCache() }
                if (cached.accounts.isNotEmpty() || cached.transactions.isNotEmpty() || cached.holdings.isNotEmpty() || cached.loans.isNotEmpty() || cached.creditCards.isNotEmpty()) {
                    db = cached
                    dbVersion += 1L
                }
                if (DesktopSecurity.isSheetSyncAllowed(signedInEmail)) {
                    triggerSync(false)
                }
                if (driveSyncEnabled) {
                    syncViaGoogleDrive(silent = true, forceUpload = false)
                }
            }
        }

        // Periodic background Google Drive sync every 45s (only when enabled)
        LaunchedEffect(isSignedIn, driveSyncEnabled) {
            if (isSignedIn && driveSyncEnabled) {
                while (true) {
                    delay(45_000L)
                    syncViaGoogleDrive(silent = true, forceUpload = false)
                }
            }
        }

        // Debounced background push whenever local data or PIN changes (only when enabled)
        LaunchedEffect(localWriteSeq, isSignedIn, driveSyncEnabled) {
            if (isSignedIn && driveSyncEnabled && localWriteSeq > 0L) {
                delay(1_500L)
                syncViaGoogleDrive(silent = true, forceUpload = true)
            }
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
                undoDesktopDestinationTx = null
            }
        }

        if (appIcon != null && isTraySupported) {
            val trayState = rememberTrayState()
            Tray(
                icon = appIcon,
                state = trayState,
                tooltip = if (signedInEmail.isNotBlank()) "FinMngr ($signedInEmail)" else "FinMngr Desktop",
                onAction = {
                    windowVisible = true
                    windowState.isMinimized = false
                },
                menu = {
                    Item(if (windowVisible) "Hide to Tray" else "Open FinMngr") {
                        windowVisible = !windowVisible
                        if (windowVisible) windowState.isMinimized = false
                    }
                    if (isSignedIn) {
                        if (sheetSyncEnabled || driveSyncEnabled) {
                            Item("Sync Google Drive Now") {
                                scope.launch { syncViaGoogleDrive(silent = false, forceUpload = false) }
                            }
                        }
                        if (sheetSyncEnabled) {
                            Item("Refresh Holdings NAV") {
                                actions.onRefreshHoldingsNav()
                            }
                        }
                        if (pinCredential?.isConfigured == true) {
                            Item("Lock Workspace") {
                                pinUnlocked = false
                            }
                        }
                    }
                    Separator()
                    Item("Exit") { exitApplication() }
                }
            )
        }

        Window(
            state = windowState,
            visible = windowVisible,
            title = "Finance Manager — Desktop",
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
                if (ev.type == KeyEventType.KeyDown && isSignedIn && pinUnlocked) {
                    when {
                        ev.isCtrlPressed && ev.key == Key.K -> {
                            showCommandPalette = !showCommandPalette
                            true
                        }
                        ev.isCtrlPressed && ev.key == Key.One -> {
                            activeTab = FinMngrTab.OVERVIEW
                            true
                        }
                        ev.isCtrlPressed && ev.key == Key.Two -> {
                            activeTab = FinMngrTab.CYCLE
                            true
                        }
                        ev.isCtrlPressed && ev.key == Key.Three -> {
                            activeTab = if (sheetSyncEnabled) FinMngrTab.HOLDINGS else FinMngrTab.LEDGER
                            true
                        }
                        ev.isCtrlPressed && ev.key == Key.Four -> {
                            activeTab = if (sheetSyncEnabled) FinMngrTab.LEDGER else FinMngrTab.ACCOUNTS
                            true
                        }
                        ev.isCtrlPressed && ev.key == Key.Five && sheetSyncEnabled -> {
                            activeTab = FinMngrTab.ACCOUNTS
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
            val resolvedPreset = com.samiy.financemanager.ui.theme.FinMngrThemePreset.resolve(themePresetId, darkTheme)
            val activePal = com.samiy.financemanager.ui.theme.paletteForPreset(resolvedPreset)
            fun androidx.compose.ui.graphics.Color.toRgb24(): Int =
                (((red * 255f).toInt() and 0xFF) shl 16) or
                    (((green * 255f).toInt() and 0xFF) shl 8) or
                    ((blue * 255f).toInt() and 0xFF)
            LaunchedEffect(awtWindow, darkTheme, themePresetId) {
                val cBg = activePal.bgCanvas.toRgb24()
                val cCap = activePal.headerStart.toRgb24()
                val cTxt = activePal.textPrimary.toRgb24()
                val cBrd = activePal.border.toRgb24()
                WindowsTitleBarTheme.apply(awtWindow, darkTheme, cBg, cCap, cTxt, cBrd)
                delay(40)
                WindowsTitleBarTheme.apply(awtWindow, darkTheme, cBg, cCap, cTxt, cBrd)
            }

            FinMngrApp(
                hostState = FinMngrHostState(
                    snapshot = snapshot,
                    darkTheme = darkTheme,
                    themePresetId = themePresetId,
                    nonZeroAccountsOnly = nonZeroAccountsOnly,
                    privacyMasked = privacyMasked,
                    isSyncing = isSyncing,
                    toastMessage = toastMessage,
                    toastIsError = toastIsError,
                    authLabel = when {
                        signedInEmail.isNotBlank() -> googleSession?.displayName?.trim()?.substringBefore(" ")
                            ?.takeIf { it.isNotEmpty() } ?: signedInEmail.substringBefore("@")
                        else -> "Sign In"
                    },
                    isAuthorized = isSignedIn,
                    unauthorizedTitle = "Sign In Required",
                    unauthorizedReason = "Sign in with a Google account to access your financial data, manage your account PIN, or sync across devices.\n\n" +
                        "• Sheet owner account: Live Google Sheet sync + Google Drive & LAN sync.\n" +
                        "• Any other Google email: Full offline & multi-device Google Drive / LAN sync + vital tables setup (Google Sheet sync disabled).",
                    unauthorizedButtonText = if (googleSignInBusy) "Waiting for browser login…" else "Sign In with Google",
                    activeTab = activeTab,
                    showCommandPalette = showCommandPalette,
                    showShortcutsHelp = showShortcutsHelp,
                    externalOpenAddTxTrigger = addTxTrigger,
                    externalLedgerSearchFocusTrigger = ledgerSearchTrigger,
                    undoDeletedTx = undoUiTx,
                    hasPin = pinCredential?.isConfigured == true,
                    isPinLocked = !pinUnlocked,
                    fingerprintAvailable = false,
                    peerHostIps = peerHostIps,
                    peerHostPort = peerHostPort,
                    peerPairingCode = pairingCode,
                    signedInEmail = signedInEmail,
                    sheetSyncEnabled = sheetSyncEnabled,
                    driveSyncEnabled = driveSyncEnabled,
                    hasSeenUserGuide = hasSeenUserGuide,
                    availableUpdate = availableUpdate?.takeUnless { it.latestVersion == dismissedUpdateVer },
                    isCheckingUpdate = isCheckingUpdate,
                    updateProgress = updateProgress,
                    updateStatusMessage = updateStatusMessage,
                    updateError = updateError
                ),
                callbacks = FinMngrHostCallbacks(
                    onUnauthorizedAction = { startGoogleSignIn() },
                    onSelectTab = { tab ->
                        activeTab = tab
                        DesktopSecurity.saveLastTab(tab.label)
                    },
                    onOpenCommandPalette = { showCommandPalette = true },
                    onDismissCommandPalette = { showCommandPalette = false },
                    onDismissShortcutsHelp = { showShortcutsHelp = false },
                    onUndoDeleteTx = {
                        val del = undoDesktopTx ?: return@FinMngrHostCallbacks
                        val destination = undoDesktopDestinationTx
                        undoDesktopTx = null
                        undoDesktopDestinationTx = null
                        val restoredSyncId = if (destination != null) SyncProtocol.newSyncId() else ""
                        fun restoreMap(tx: DesktopTransaction, syncId: String): Map<String, Any?> = mapOf(
                            "date" to tx.formattedDate(),
                            "type" to tx.type,
                            "subCategory" to tx.subCategory,
                            "account" to tx.account,
                            "loans" to tx.loans,
                            "credit" to tx.credit,
                            "debitWithoutSign" to tx.debitWithoutSign,
                            "debit" to tx.debit,
                            "net" to tx.net,
                            "description" to tx.description,
                            "year" to tx.year,
                            "month" to tx.month,
                            "taggedCreditCard" to tx.taggedCreditCard,
                            "isEffectingUnbilled" to tx.isEffectingUnbilled,
                            "ccOffsetTarget" to tx.ccOffsetTarget,
                            "syncId" to syncId
                        )
                        var restored = repo.stageAddTransaction(db, restoreMap(del, restoredSyncId))
                        if (destination != null) {
                            restored = repo.stageAddTransaction(
                                restored,
                                restoreMap(destination, SyncProtocol.destinationSyncId(restoredSyncId))
                            )
                        }
                        db = restored
                        dbVersion += 1L
                        localWriteSeq += 1L
                        showToast("Restored ${del.subCategory.ifBlank { del.type }}", false)
                    },
                    onDismissUndo = {
                        undoDesktopTx = null
                        undoDesktopDestinationTx = null
                    },
                    onVerifyPin = { entered ->
                        if (!isSignedIn) {
                            false
                        } else {
                            val ok = AppPinSecurity.verifyPin(entered, pinCredential)
                            if (ok) {
                                pinUnlocked = true
                                lastActivityMs = System.currentTimeMillis()
                            }
                            ok
                        }
                    },
                    onSetPin = { currentPin, newPin ->
                        val existing = pinCredential
                        if (!isSignedIn) {
                            "Sign in with a Google account before changing your PIN"
                        } else if (existing != null && existing.isConfigured && !AppPinSecurity.verifyPin(currentPin.orEmpty(), existing)) {
                            "Current PIN is incorrect"
                        } else if (!AppPinSecurity.isValidPinFormat(newPin)) {
                            "PIN must be 4 to 8 digits"
                        } else {
                            val cred = AppPinSecurity.createCredential(newPin)
                            DesktopSecurity.writePinCredential(signedInEmail, cred)
                            pinCredential = cred
                            pinUnlocked = true
                            localWriteSeq += 1L
                            lastActivityMs = System.currentTimeMillis()
                            showToast("Account Security PIN saved", false)
                            null
                        }
                    },
                    onLockNow = {
                        if (pinCredential?.isConfigured == true) {
                            pinUnlocked = false
                        }
                    },
                    onRefreshPairingCode = { pairingCode = AppPinSecurity.generatePairingCode() },
                    onDiscoverPeers = {
                        withContext(Dispatchers.IO) {
                            val myId = DesktopSecurity.getOrCreateDeviceId()
                            PeerSyncProtocol.discoverPeers().filterNot { it.deviceId == myId }
                        }
                    },
                    onIsPeerPaired = { devId -> DesktopSecurity.readPeerKey(devId) != null },
                    onSyncWithPeer = { hostIp, port, code ->
                        withContext(Dispatchers.IO) {
                            runCatching {
                                val localBundle = repo.buildPeerBundle(db)
                                val foundKey = PeerSyncProtocol.discoverPeers(timeoutMs = 500)
                                    .firstOrNull { it.hostIp == hostIp && it.port == port }
                                    ?.let { DesktopSecurity.readPeerKey(it.deviceId) }
                                    ?: DesktopSecurity.readPeerKey("addr:$hostIp:$port")
                                val outcome = PeerSyncProtocol.syncWithPeer(
                                    hostIp = hostIp,
                                    port = port,
                                    localBundle = localBundle,
                                    pairingCode = code,
                                    storedSharedKeyBase64 = foundKey
                                )
                                outcome.assignedSharedKeyBase64?.let { assigned ->
                                    if (outcome.remoteBundle.deviceId.isNotBlank()) {
                                        DesktopSecurity.savePeerKey(outcome.remoteBundle.deviceId, assigned)
                                    }
                                    DesktopSecurity.savePeerKey("addr:$hostIp:$port", assigned)
                                }
                                val (mergedDb, merge) = repo.applyPeerBundle(db, outcome.remoteBundle)
                                SwingUtilities.invokeLater {
                                    db = mergedDb
                                    dbVersion += 1L
                                    merge.resolvedPin?.let {
                                        pinCredential = it
                                        if (!pinUnlocked && localBundle.pinCredential == null) {
                                            pinUnlocked = true
                                            lastActivityMs = System.currentTimeMillis()
                                        }
                                    }
                                }
                                val inc = merge.incomingNewPendingState.totalPendingCount()
                                val msg = "Synced with ${outcome.remoteBundle.deviceName.ifBlank { hostIp }} ($inc incoming changes)"
                                SwingUtilities.invokeLater { showToast(msg, false) }
                                msg
                            }
                        }
                    },
                    onSyncGoogleDrive = { syncViaGoogleDrive() },
                    onOpenGoogleSetup = { showGoogleAccountDialog = true },
                    onToggleDriveSync = { toggleDriveSyncOptIn(it) },
                    onMarkUserGuideSeen = {
                        if (signedInEmail.isNotBlank()) {
                            DesktopSecurity.markUserGuideSeen(signedInEmail)
                            hasSeenUserGuide = true
                        }
                    },
                    onCheckForUpdate = { checkForUpdates(manual = true) },
                    onInstallUpdate = { upd -> downloadAndInstallWindowsUpdate(upd) },
                    onDismissUpdate = { ver -> dismissedUpdateVer = ver },
                    onOpenUpdateFallbackUrl = { url ->
                        runCatching { Desktop.getDesktop().browse(URI(url)) }
                            .onFailure { showToast("Could not open browser: ${it.message}", true) }
                    }
                ),
                actions = actions
            )

            if (showGoogleAccountDialog) {
                com.samiy.financemanager.ui.theme.FinMngrTheme(
                    darkTheme = darkTheme,
                    themePresetId = themePresetId
                ) {
                    val p = com.samiy.financemanager.ui.theme.FinMngrThemeTokens.palette
                    com.samiy.financemanager.ui.components.AdaptiveDialogSheet(
                        onDismissRequest = { if (!googleSignInBusy) showGoogleAccountDialog = false },
                        maxWidth = 460.dp,
                        maxHeight = 580.dp,
                        dismissOnBackPress = !googleSignInBusy,
                        dismissOnClickOutside = !googleSignInBusy
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            com.samiy.financemanager.ui.components.AuroraDialogHeader(
                                icon = com.samiy.financemanager.ui.icons.FinMngrIcons.AccountCircle,
                                title = googleSession?.displayName?.ifBlank { "Google Account" } ?: "Google Account",
                                subtitle = signedInEmail.ifBlank { "Sign in to sync across devices" },
                                gradientColors = listOf(Color(0xFF059669), Color(0xFF0284C7), Color(0xFF4F46E5)),
                                onClose = if (!googleSignInBusy) ({ showGoogleAccountDialog = false }) else null
                            )
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    if (sheetSyncEnabled) {
                                        "Google Sheet Sync: Active ($signedInEmail)"
                                    } else if (driveSyncEnabled) {
                                        "Google Sheet Sync: Disabled for this account.\nGoogle Drive (Optional): ON • LAN Sync + Vital Tables active."
                                    } else {
                                        "Google Sheet Sync: Disabled for this account.\nLocal-only mode • Google Drive: OFF (Optional) • LAN Sync active."
                                    },
                                    color = if (sheetSyncEnabled || driveSyncEnabled) p.mint else p.amber,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (signedInEmail.isNotBlank() && !sheetSyncEnabled) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Google Drive Backup & Sync",
                                            color = p.textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Switch(
                                            checked = driveSyncEnabled,
                                            onCheckedChange = { toggleDriveSyncOptIn(it) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = p.onColor(p.accentCyan),
                                                checkedTrackColor = p.accentCyan
                                            )
                                        )
                                    }
                                }
                                if (oauthClientId.isBlank()) {
                                    Text(
                                        "Desktop Google Sign-In is not bundled in this build.",
                                        color = p.rose,
                                        fontSize = 11.5.sp
                                    )
                                }
                                Button(
                                    enabled = !googleSignInBusy && oauthClientId.isNotBlank(),
                                    onClick = { startGoogleSignIn() },
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(100.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan)
                                ) {
                                    Text(
                                        if (googleSignInBusy) "Waiting for browser login…"
                                        else if (signedInEmail.isNotBlank()) "Switch Google Account"
                                        else "Sign In with Google",
                                        color = p.onColor(p.accentCyan),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (signedInEmail.isNotBlank()) {
                                    if (sheetSyncEnabled || driveSyncEnabled) {
                                        OutlinedButton(
                                            enabled = !googleSignInBusy,
                                            shape = androidx.compose.foundation.shape.RoundedCornerShape(100.dp),
                                            onClick = {
                                                scope.launch {
                                                    googleSignInBusy = true
                                                    syncViaGoogleDrive()
                                                    googleSignInBusy = false
                                                    showGoogleAccountDialog = false
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Sync Now via Google Drive", color = p.mint, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (!sheetSyncEnabled) {
                                        OutlinedButton(
                                            enabled = !googleSignInBusy,
                                            shape = androidx.compose.foundation.shape.RoundedCornerShape(100.dp),
                                            onClick = {
                                                DesktopSecurity.clearWorkspaceForAccount(signedInEmail)
                                                db = DesktopDatabase()
                                                dbVersion += 1L
                                                hasFreshSync = false
                                                undoDesktopTx = null
                                                showGoogleAccountDialog = false
                                                if (driveSyncEnabled) {
                                                    scope.launch {
                                                        syncViaGoogleDrive(
                                                            silent = false,
                                                            forceUpload = true,
                                                            overwriteRemote = true
                                                        )
                                                    }
                                                } else {
                                                    showToast("Workspace reset cleanly on this device", false)
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                if (driveSyncEnabled) "Reset Device & Drive Workspace (Start Fresh)"
                                                else "Reset Local Workspace (Start Fresh)",
                                                color = p.amber,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    if (signedInEmail.isNotBlank()) {
                                        OutlinedButton(
                                            shape = androidx.compose.foundation.shape.RoundedCornerShape(100.dp),
                                            onClick = {
                                                DesktopSecurity.writeGoogleSession(null)
                                                googleSession = null
                                                db = DesktopDatabase()
                                                dbVersion += 1L
                                                localWriteSeq = 0L
                                                pinCredential = null
                                                pinUnlocked = false
                                                hasFreshSync = false
                                                undoDesktopTx = null
                                                showGoogleAccountDialog = false
                                                showToast("Signed out of Google", false)
                                            }
                                        ) {
                                            Text("Sign Out", color = p.rose)
                                        }
                                    } else {
                                        Spacer(Modifier.height(1.dp))
                                    }
                                    TextButton(
                                        enabled = !googleSignInBusy,
                                        onClick = { showGoogleAccountDialog = false }
                                    ) {
                                        Text("Close", color = p.textSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
