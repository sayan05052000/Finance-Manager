package com.samiy.financemanager

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.net.toUri
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import com.samiy.financemanager.ui.theme.LocalFinMngrFontFamily
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.content.FileProvider
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.samiy.financemanager.auth.BiometricLockHelper
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.core.AppPinSecurity
import com.samiy.financemanager.core.AppUpdateChecker
import com.samiy.financemanager.core.PeerSyncProtocol
import com.samiy.financemanager.core.SyncProtocol
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.local.EncryptedCacheHelper
import com.samiy.financemanager.data.local.OfflineSyncBridge
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.ui.FinMngrApp
import com.samiy.financemanager.ui.FinMngrMainViewModel
import com.samiy.financemanager.ui.compose.AndroidUiActions
import com.samiy.financemanager.ui.compose.AndroidUiMapper
import com.samiy.financemanager.ui.model.FinMngrHostCallbacks
import com.samiy.financemanager.ui.model.FinMngrHostState
import com.samiy.financemanager.ui.model.FinMngrTab
import com.samiy.financemanager.ui.model.UiTransaction
import com.samiy.financemanager.ui.model.UiUpdateInfo
import java.io.File
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.HapticHelper
import com.samiy.financemanager.util.ReminderNotificationManager
import com.samiy.financemanager.util.ThemeManager
import com.samiy.financemanager.widget.BudgetWidgetProvider
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AndroidEntryPoint
class MainActivity : AppCompatActivity(), GoogleAuthManager.AuthListener {

    private lateinit var authManager: GoogleAuthManager
    private val viewModel: FinMngrMainViewModel by viewModels()

    private val repository: FinanceRepository
        get() = viewModel.repository

    private var pendingCsvContent: String? = null
    private var peerHostServer: PeerSyncProtocol.HostServer? = null
    private var pendingInstallApkFile: File? = null

    private val installPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val apk = pendingInstallApkFile
        if (apk != null && apk.exists() && packageManager.canRequestPackageInstalls()) {
            pendingInstallApkFile = null
            launchApkInstaller(apk)
        }
    }

    private fun launchApkInstaller(apkFile: File) {
        if (!packageManager.canRequestPackageInstalls()) {
            pendingInstallApkFile = apkFile
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                "package:$packageName".toUri()
            )
            installPermissionLauncher.launch(permIntent)
            viewModel.showToast("Turn on 'Allow from this source' once, then come back to finish updating!", FinMngrToast.Type.INFO)
            return
        }
        val contentUri = FileProvider.getUriForFile(this, "$packageName.fileprovider", apkFile)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(installIntent)
    }

    private val signInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (authManager.handleSignInIntentResult(result.data)) {
            viewModel.applyAuthorizationState()
        }
    }

    private var retryDriveSyncAfterConsent: (() -> Unit)? = null
    private val driveConsentSenderLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val pending = retryDriveSyncAfterConsent
        retryDriveSyncAfterConsent = null
        if (result.resultCode == RESULT_OK) {
            pending?.invoke()
        } else {
            viewModel.showToast("Google Drive permission cancelled", FinMngrToast.Type.INFO)
        }
    }

    private val driveConsentLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val pending = retryDriveSyncAfterConsent
        retryDriveSyncAfterConsent = null
        if (result.resultCode == RESULT_OK) {
            pending?.invoke()
        } else {
            viewModel.showToast("Google Drive permission cancelled", FinMngrToast.Type.INFO)
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    private val csvCreateLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val content = pendingCsvContent
        pendingCsvContent = null
        if (uri != null && content != null) {
            runCatching {
                contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray(Charsets.UTF_8)) }
                viewModel.showToast("Exported ledger CSV", FinMngrToast.Type.SUCCESS)
            }.onFailure { err ->
                viewModel.showToast("CSV export failed: ${err.message}", FinMngrToast.Type.ERROR)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applyTheme(this)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        authManager = GoogleAuthManager.getInstance(this)
        instance = this
        val uiPrefs = getSharedPreferences("finmngr_ui_prefs", MODE_PRIVATE)
        val initialScope = authManager.currentEmail?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
            ?.let { SyncProtocol.sha256Hex(it).take(12) } ?: "default"
        fun scopedKey(base: String) = if (initialScope == "default") base else "${base}_$initialScope"
        val iconRaw = uiPrefs.getString(scopedKey("category_icon_overrides"), null)
            ?: uiPrefs.getString("category_icon_overrides", null)
        com.samiy.financemanager.ui.theme.CategoryIconStore.loadEncoded(iconRaw, scopeKey = initialScope)
        com.samiy.financemanager.ui.theme.CategoryIconStore.onPersist = { encoded ->
            uiPrefs.edit { putString(scopedKey("category_icon_overrides"), encoded) }
        }
        com.samiy.financemanager.ui.theme.FinMngrUiPrefsStore.load(
            fontVibeId = uiPrefs.getString(scopedKey("font_vibe"), null) ?: uiPrefs.getString("font_vibe", null),
            swipeHintDismissed = uiPrefs.getBoolean(scopedKey("ledger_swipe_hint_dismissed"), uiPrefs.getBoolean("ledger_swipe_hint_dismissed", false)),
            reducedMotionEnabled = uiPrefs.getBoolean(scopedKey("reduced_motion"), uiPrefs.getBoolean("reduced_motion", false)),
            highContrastEnabled = uiPrefs.getBoolean(scopedKey("high_contrast"), uiPrefs.getBoolean("high_contrast", false)),
            scopeKey = initialScope
        )
        com.samiy.financemanager.ui.theme.FinMngrUiPrefsStore.onPersistFontVibe = { id ->
            uiPrefs.edit { putString(scopedKey("font_vibe"), id) }
        }
        com.samiy.financemanager.ui.theme.FinMngrUiPrefsStore.onPersistLedgerSwipeHintDismissed = { dismissed ->
            uiPrefs.edit { putBoolean(scopedKey("ledger_swipe_hint_dismissed"), dismissed) }
        }
        com.samiy.financemanager.ui.theme.FinMngrUiPrefsStore.onPersistReducedMotion = { enabled ->
            uiPrefs.edit { putBoolean(scopedKey("reduced_motion"), enabled) }
        }
        com.samiy.financemanager.ui.theme.FinMngrUiPrefsStore.onPersistHighContrast = { enabled ->
            uiPrefs.edit { putBoolean(scopedKey("high_contrast"), enabled) }
        }

        if (savedInstanceState != null) {
            viewModel.restoreSavedUiState(
                tabOrdinal = savedInstanceState.getInt("saved_tab_ordinal", 0),
                unlocked = savedInstanceState.getBoolean("pin_unlocked", false),
                loadedEmail = savedInstanceState.getString("pin_loaded_email")
            )
        }

        peerHostServer = PeerSyncProtocol.HostServer(
            pairingCodeProvider = { viewModel.uiState.value.peerPairingCode },
            lookupPeerKey = { devId -> EncryptedCacheHelper.readPeerKey(this, devId) },
            savePeerKey = { devId, keyB64 -> EncryptedCacheHelper.savePeerKey(this, devId, keyB64) },
            onBundleExchange = { remoteBundle ->
                val activeEmail = viewModel.uiState.value.currentAccountEmail
                if (!authManager.isSignedIn || activeEmail.isNullOrBlank()) {
                    throw IllegalStateException("Android device must be signed into Google before syncing.")
                }
                val reply = repository.buildPeerBundle(activeEmail)
                val merge = repository.applyPeerBundle(remoteBundle, activeEmail)
                val inc = merge.incomingNewPendingState.totalPendingCount()
                runOnUiThread {
                    viewModel.applyPeerSyncMergeResult(
                        mergedPin = merge.resolvedPin,
                        localHadPin = reply.pinCredential != null,
                        msg = "Peer synced with ${remoteBundle.deviceName.ifBlank { "Windows" }} ($inc incoming)",
                        expectedAccountEmail = activeEmail
                    )
                }
                reply
            }
        ).apply {
            setPreviewProvider {
                val activeEmail = viewModel.uiState.value.currentAccountEmail
                if (!authManager.isSignedIn || activeEmail.isNullOrBlank()) {
                    throw IllegalStateException("Android device must be signed into Google first.")
                }
                repository.buildPeerBundle(activeEmail)
            }
            runCatching {
                start()
                viewModel.setPeerHostPort(boundPort)
            }.onFailure { Log.w("MainActivity", "Peer HostServer start failed: ${it.message}") }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.driveConsentRequests.collect { consentIntent ->
                    retryDriveSyncAfterConsent = {
                        lifecycleScope.launch { viewModel.performGoogleDriveSync(silent = false, forceUpload = true) }
                    }
                    val pendingIntent: PendingIntent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        consentIntent.getParcelableExtra(GoogleAuthManager.EXTRA_PENDING_INTENT, PendingIntent::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        consentIntent.getParcelableExtra(GoogleAuthManager.EXTRA_PENDING_INTENT)
                    }
                    if (pendingIntent != null) {
                        driveConsentSenderLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
                    } else {
                        driveConsentLauncher.launch(consentIntent)
                    }
                }
            }
        }

        val uiActions = AndroidUiActions(
            context = this,
            repository = repository,
            onSyncRequested = { force ->
                if (!authManager.isSheetAuthorized) {
                    if (viewModel.uiState.value.driveSyncEnabled) {
                        lifecycleScope.launch {
                            viewModel.performGoogleDriveSync(silent = false, forceUpload = force)
                        }
                    } else {
                        viewModel.showToast(
                            "Google Drive sync is off — enable it in Account or Peer Sync settings if needed",
                            FinMngrToast.Type.INFO
                        )
                    }
                } else {
                    viewModel.startAutoSheetSync()
                    viewModel.performAutoSheetSync(force = force)
                }
            },
            onToggleThemeUi = {
                val dark = viewModel.toggleTheme()
                updateSystemBarAppearance(dark)
            },
            onSelectThemePresetUi = { presetId ->
                val dark = viewModel.selectThemePreset(presetId)
                updateSystemBarAppearance(dark)
            },
            onSetNonZeroAccountsOnlyUi = { enabled ->
                viewModel.setNonZeroAccountsOnly(enabled)
            },
            onTogglePrivacyUi = {
                viewModel.togglePrivacy()
            },
            onOpenAuthDialogUi = {
                if (authManager.isSignedIn) {
                    viewModel.setShowAccountModal(true)
                } else {
                    if (authManager.isCredentialManagerConfigured()) {
                        authManager.signInWithCredentialManager(this@MainActivity, forceAccountPicker = true) { res ->
                            if (res.isFailure) {
                                signInLauncher.launch(authManager.signInIntent)
                            }
                        }
                    } else {
                        Toast.makeText(this, "Select your Google account...", Toast.LENGTH_SHORT).show()
                        signInLauncher.launch(authManager.signInIntent)
                    }
                }
            },
            onShowToast = { msg, isErr ->
                viewModel.showToast(msg, if (isErr) FinMngrToast.Type.ERROR else FinMngrToast.Type.SUCCESS)
            },
            onDatabaseMutated = { db ->
                viewModel.onDatabaseMutatedFromUi(db)
            },
            onRefreshQueueUi = { viewModel.bumpQueueVersion() },
            onStageUndoTx = { tx, destination -> viewModel.stageUndoTransaction(tx, destination) },
            onRequestHapticTick = { HapticHelper.tick(window?.decorView) },
            onRequestHapticConfirm = { HapticHelper.confirm(window?.decorView) },
            onLaunchCsvSave = { fileName, csv ->
                pendingCsvContent = csv
                csvCreateLauncher.launch(fileName)
            }
        )

        setContent {
            val brandFont = remember {
                @OptIn(ExperimentalTextApi::class)
                runCatching {
                    FontFamily(
                        Font(R.font.plus_jakarta_sans, FontWeight.Normal, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
                        Font(R.font.plus_jakarta_sans, FontWeight.Medium, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
                        Font(R.font.plus_jakarta_sans, FontWeight.SemiBold, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
                        Font(R.font.plus_jakarta_sans, FontWeight.Bold, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
                        Font(R.font.plus_jakarta_sans, FontWeight.ExtraBold, FontStyle.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(800)))
                    )
                }.getOrDefault(FontFamily.SansSerif)
            }
            CompositionLocalProvider(LocalFinMngrFontFamily provides brandFont) {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            var availableUpdate by remember { mutableStateOf<UiUpdateInfo?>(null) }
            var dismissedUpdateVer by remember { mutableStateOf<String?>(null) }
            var isCheckingUpdate by remember { mutableStateOf(false) }
            var lastUpdateCheckAtMs by remember { mutableLongStateOf(0L) }
            var updateProgress by remember { mutableStateOf<Int?>(null) }
            var updateStatusMessage by remember { mutableStateOf<String?>(null) }
            var updateError by remember { mutableStateOf<String?>(null) }

            fun checkForUpdates(manual: Boolean) {
                if (isCheckingUpdate) return
                lastUpdateCheckAtMs = System.currentTimeMillis()
                lifecycleScope.launch {
                    isCheckingUpdate = true
                    if (manual) updateError = null
                    val checkResult = withContext(Dispatchers.IO) {
                        runCatching {
                            AppUpdateChecker.fetchLatestUpdate(
                                currentVersion = BuildConfig.VERSION_NAME,
                                currentAndroidCode = BuildConfig.VERSION_CODE,
                                isAndroid = true
                            )
                        }
                    }
                    isCheckingUpdate = false
                    checkResult.onSuccess { found ->
                        if (found != null) {
                            availableUpdate = UiUpdateInfo(
                                latestVersion = found.latestVersion,
                                releaseNotes = found.releaseNotes,
                                downloadUrl = found.downloadUrl,
                                fallbackUrl = found.fallbackUrl,
                                isWindows = false
                            )
                            if (manual) dismissedUpdateVer = null
                        } else if (manual) {
                            viewModel.showToast("You're on the latest version (v${BuildConfig.VERSION_NAME})", FinMngrToast.Type.SUCCESS)
                        }
                    }.onFailure { err ->
                        if (manual) {
                            viewModel.showToast("Update check failed: ${err.message ?: "Check internet connection"}", FinMngrToast.Type.ERROR)
                        }
                    }
                }
            }

            fun downloadAndInstallUpdate(upd: UiUpdateInfo) {
                if (updateProgress != null) return
                lifecycleScope.launch {
                    updateError = null
                    updateProgress = 0
                    updateStatusMessage = "Downloading v${upd.latestVersion}…"
                    val targetFile = File(cacheDir, "updates/FinanceManager-${upd.latestVersion}.apk")
                    val res = withContext(Dispatchers.IO) {
                        runCatching {
                            AppUpdateChecker.downloadInstallerFile(
                                primaryUrl = upd.downloadUrl,
                                fallbackUrl = upd.fallbackUrl,
                                destFile = targetFile,
                                expectedMinBytes = 1_000_000L,
                                onProgress = { pct ->
                                    runOnUiThread { updateProgress = pct }
                                }
                            )
                        }
                    }
                    updateProgress = null
                    res.onSuccess { file ->
                        updateStatusMessage = "Tap Install when Android prompts you"
                        runCatching { launchApkInstaller(file) }.onFailure { err ->
                            updateError = "Could not open installer: ${err.message}"
                        }
                    }.onFailure { err ->
                        updateStatusMessage = null
                        updateError = err.message ?: "Download failed — use browser download below"
                    }
                }
            }

            LaunchedEffect(Unit) {
                checkForUpdates(manual = false)
                delay(5_000L)
                if (availableUpdate == null && !isCheckingUpdate) {
                    checkForUpdates(manual = false)
                }
            }

            DisposableEffect(this@MainActivity) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME &&
                        availableUpdate == null &&
                        !isCheckingUpdate &&
                        System.currentTimeMillis() - lastUpdateCheckAtMs >= 10 * 60 * 1000L
                    ) {
                        checkForUpdates(manual = false)
                    }
                }
                lifecycle.addObserver(observer)
                onDispose { lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(uiState.darkTheme) {
                updateSystemBarAppearance(uiState.darkTheme)
            }

            // Shield financial figures from screenshots & Recents previews when privacy mask or PIN lock is configured
            LaunchedEffect(uiState.privacyMasked, uiState.pinCredential?.isConfigured) {
                val protectScreen = uiState.privacyMasked || (uiState.pinCredential?.isConfigured == true)
                if (protectScreen) {
                    window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            var snapshot by remember {
                mutableStateOf(
                    AndroidUiMapper.toSnapshot(
                        db = uiState.db,
                        queuedItems = emptyList(),
                        version = uiState.dbVersion,
                        holdingsEnabled = uiState.isSheetSyncEnabled
                    )
                )
            }
            LaunchedEffect(uiState.db, uiState.dbVersion, uiState.queueVersion, uiState.isSheetSyncEnabled) {
                val next = withContext(Dispatchers.Default) {
                    val queuedItems = if (uiState.isSheetSyncEnabled) {
                        OfflineSyncBridge.getQueuedItems(this@MainActivity)
                    } else {
                        emptyList()
                    }
                    AndroidUiMapper.toSnapshot(
                        db = uiState.db,
                        queuedItems = queuedItems,
                        version = uiState.dbVersion,
                        holdingsEnabled = uiState.isSheetSyncEnabled
                    )
                }
                snapshot = next
            }

            // Auto-prompt fingerprint unlock when locked with an enrolled PIN & fingerprint sensor
            LaunchedEffect(
                uiState.isAuthorized,
                uiState.pinUnlocked,
                uiState.pinCredential,
                uiState.fingerprintAvailable
            ) {
                if (viewModel.shouldPromptBiometricOnLock()) {
                    BiometricLockHelper.authenticateFingerprint(
                        this@MainActivity,
                        onUnlocked = {
                            viewModel.unlockViaFingerprint()
                            viewModel.dispatchPendingShortcut(intent?.action)
                        }
                    )
                }
            }

            // Auto-lock after 2 minutes of idle inactivity
            LaunchedEffect(uiState.pinUnlocked, uiState.pinCredential) {
                if (uiState.pinUnlocked && uiState.pinCredential?.isConfigured == true) {
                    while (true) {
                        delay(5_000L)
                        viewModel.checkInactivityTimeout()
                        if (!viewModel.uiState.value.pinUnlocked) break
                    }
                }
            }

            val unauthReason = "Sign in with any Google account to use Finance Manager.\n\n" +
                "• ${GoogleAuthManager.AUTHORIZED_EMAIL}: Live Google Sheet sync + Google Drive & LAN sync.\n" +
                "• Any other Google email: Full offline & multi-device Google Drive / LAN sync + vital tables setup (Google Sheet sync disabled)."

            val pendingUndo = uiState.undoAndroidTx
            val pendingUndoDestination = uiState.undoAndroidDestinationTx
            val undoUiTx = remember(pendingUndo, pendingUndoDestination) {
                pendingUndo?.let { tx ->
                    UiTransaction(
                        id = tx.id,
                        syncId = tx.syncId,
                        date = tx.date,
                        formattedDate = tx.formattedDate,
                        epochDay = tx.epochDay,
                        credit = tx.credit,
                        debit = tx.debit,
                        net = tx.net,
                        remainder = tx.remainder,
                        debitWithoutSign = tx.debitWithoutSign,
                        category = tx.category,
                        subCategory = tx.subCategory,
                        type = tx.type,
                        account = tx.account,
                        loans = tx.loans,
                        year = tx.year,
                        month = tx.month,
                        cycleYear = tx.year,
                        cycleMonth = tx.cycleMonth,
                        cycleLabel = "",
                        description = tx.description,
                        taggedCreditCard = tx.taggedCreditCard,
                        isEffectingUnbilled = tx.isOffsetUnbilled,
                        ccOffsetTarget = tx.ccOffsetTarget,
                        syncState = tx.syncState,
                        destinationAccount = pendingUndoDestination?.account.orEmpty(),
                        destinationLoans = pendingUndoDestination?.loans.orEmpty(),
                        destinationTaggedCreditCard = pendingUndoDestination?.taggedCreditCard.orEmpty(),
                        destinationIsEffectingUnbilled = pendingUndoDestination?.isOffsetUnbilled ?: true
                    )
                }
            }

            FinMngrApp(
                hostState = FinMngrHostState(
                    snapshot = snapshot,
                    darkTheme = uiState.darkTheme,
                    themePresetId = uiState.themePresetId,
                    nonZeroAccountsOnly = uiState.nonZeroAccountsOnly,
                    privacyMasked = uiState.privacyMasked,
                    isSyncing = uiState.isSyncing,
                    toastMessage = uiState.toastMessage,
                    toastIsError = uiState.toastIsError,
                    authLabel = uiState.authLabel,
                    isAuthorized = uiState.isAuthorized,
                    unauthorizedTitle = "You are not authorized",
                    unauthorizedReason = unauthReason,
                    unauthorizedButtonText = "Sign in with Google",
                    activeTab = uiState.activeTab,
                    externalOpenAddTxTrigger = uiState.addTxTrigger,
                    externalOpenAddMfTrigger = uiState.addMfTrigger,
                    undoDeletedTx = undoUiTx,
                    hasPin = uiState.pinCredential?.isConfigured == true,
                    isPinLocked = !uiState.pinUnlocked,
                    fingerprintAvailable = uiState.fingerprintAvailable,
                    peerHostIps = uiState.peerHostIps,
                    peerHostPort = uiState.peerHostPort,
                    peerPairingCode = uiState.peerPairingCode,
                    signedInEmail = uiState.currentAccountEmail.orEmpty(),
                    sheetSyncEnabled = uiState.isSheetSyncEnabled,
                    driveSyncEnabled = uiState.driveSyncEnabled,
                    hasSeenUserGuide = uiState.hasSeenUserGuide,
                    availableUpdate = availableUpdate?.takeUnless { it.latestVersion == dismissedUpdateVer },
                    isCheckingUpdate = isCheckingUpdate,
                    updateProgress = updateProgress,
                    updateStatusMessage = updateStatusMessage,
                    updateError = updateError
                ),
                callbacks = FinMngrHostCallbacks(
                    onUnauthorizedAction = {
                        if (authManager.isCredentialManagerConfigured()) {
                            if (authManager.isSignedIn) {
                                authManager.switchAccount(this@MainActivity)
                            } else {
                                authManager.signInWithCredentialManager(this@MainActivity, forceAccountPicker = true) { res ->
                                    if (res.isFailure) {
                                        signInLauncher.launch(authManager.signInIntent)
                                    }
                                }
                            }
                        } else if (authManager.isSignedIn) {
                            authManager.signOutAndPrepareSignIn { signInLauncher.launch(it) }
                        } else {
                            signInLauncher.launch(authManager.signInIntent)
                        }
                    },
                    onSelectTab = viewModel::selectTab,
                    onUndoDeleteTx = {
                        val txToRestore = uiState.undoAndroidTx ?: return@FinMngrHostCallbacks
                        val destinationToRestore = uiState.undoAndroidDestinationTx
                        viewModel.clearUndoTransaction()
                        txToRestore.id = 0L
                        val restoredSyncId = if (destinationToRestore != null) {
                            SyncProtocol.newSyncId()
                        } else {
                            ""
                        }
                        txToRestore.syncId = restoredSyncId
                        destinationToRestore?.apply {
                            id = 0L
                            syncId = SyncProtocol.destinationSyncId(restoredSyncId)
                        }
                        repository.addTransaction(txToRestore, object : FinanceRepository.DataCallback {
                            override fun onLoaded(db: FinanceDatabase?) {
                                if (destinationToRestore == null) {
                                    viewModel.onDatabaseMutatedFromUi(db)
                                    BudgetWidgetProvider.requestWidgetUpdate(this@MainActivity)
                                    viewModel.showToast("Restored ${txToRestore.subCategory.ifBlank { txToRestore.type }}", FinMngrToast.Type.SUCCESS)
                                } else {
                                    repository.addTransaction(destinationToRestore, object : FinanceRepository.DataCallback {
                                        override fun onLoaded(@Suppress("PARAMETER_NAME_CHANGED_ON_OVERRIDE") restoredDb: FinanceDatabase?) {
                                            viewModel.onDatabaseMutatedFromUi(restoredDb)
                                            BudgetWidgetProvider.requestWidgetUpdate(this@MainActivity)
                                            viewModel.showToast("Restored transaction and destination", FinMngrToast.Type.SUCCESS)
                                        }

                                        override fun onError(error: String?) {
                                            viewModel.showToast(error ?: "Destination restore failed", FinMngrToast.Type.ERROR)
                                        }
                                    })
                                }
                            }

                            override fun onError(error: String?) {
                                viewModel.showToast(error ?: "Restore failed", FinMngrToast.Type.ERROR)
                            }
                        })
                    },
                    onDismissUndo = viewModel::clearUndoTransaction,
                    onVerifyPin = { entered ->
                        val ok = viewModel.unlockWithPin(entered)
                        if (ok) viewModel.dispatchPendingShortcut(intent?.action)
                        ok
                    },
                    onSetPin = viewModel::setPin,
                    onRequestFingerprintUnlock = {
                        if (!authManager.isSignedIn || uiState.currentAccountEmail.isNullOrBlank()) {
                            viewModel.showToast("Sign in with Google first", FinMngrToast.Type.INFO)
                        } else {
                            BiometricLockHelper.authenticateFingerprint(
                                this@MainActivity,
                                onUnlocked = {
                                    viewModel.unlockViaFingerprint()
                                    viewModel.dispatchPendingShortcut(intent?.action)
                                }
                            )
                        }
                    },
                    onLockNow = viewModel::lockNow,
                    onRefreshPairingCode = viewModel::refreshPairingCode,
                    onDiscoverPeers = {
                        withContext(Dispatchers.IO) {
                            val myId = EncryptedCacheHelper.getOrCreateDeviceId(this@MainActivity)
                            PeerSyncProtocol.discoverPeers().filterNot { it.deviceId == myId }
                        }
                    },
                    onIsPeerPaired = { devId -> EncryptedCacheHelper.readPeerKey(this@MainActivity, devId) != null },
                    onSyncWithPeer = { hostIp, port, code ->
                        val expectedAccountEmail = authManager.currentEmail?.trim().orEmpty()
                        withContext(Dispatchers.IO) {
                            runCatching {
                                val localBundle = repository.buildPeerBundle(expectedAccountEmail)
                                val discovered = PeerSyncProtocol.discoverPeers(timeoutMs = 500)
                                    .firstOrNull { it.hostIp == hostIp && it.port == port }
                                val foundKey = discovered?.let { EncryptedCacheHelper.readPeerKey(this@MainActivity, it.deviceId) }
                                    ?: EncryptedCacheHelper.readPeerKey(this@MainActivity, "addr:$hostIp:$port")
                                val outcome = PeerSyncProtocol.syncWithPeer(
                                    hostIp = hostIp,
                                    port = port,
                                    localBundle = localBundle,
                                    pairingCode = code,
                                    storedSharedKeyBase64 = foundKey
                                )
                                outcome.assignedSharedKeyBase64?.let { assigned ->
                                    if (outcome.remoteBundle.deviceId.isNotBlank()) {
                                        EncryptedCacheHelper.savePeerKey(this@MainActivity, outcome.remoteBundle.deviceId, assigned)
                                    }
                                    EncryptedCacheHelper.savePeerKey(this@MainActivity, "addr:$hostIp:$port", assigned)
                                }
                                val merge = repository.applyPeerBundle(outcome.remoteBundle, expectedAccountEmail)
                                val inc = merge.incomingNewPendingState.totalPendingCount()
                                val msg = "Synced with ${outcome.remoteBundle.deviceName.ifBlank { hostIp }} ($inc incoming changes)"
                                runOnUiThread {
                                    viewModel.applyPeerSyncMergeResult(
                                        mergedPin = merge.resolvedPin,
                                        localHadPin = localBundle.pinCredential != null,
                                        msg = msg,
                                        expectedAccountEmail = expectedAccountEmail
                                    )
                                }
                                msg
                            }
                        }
                    },
                    onSyncGoogleDrive = { viewModel.performGoogleDriveSync() },
                    onOpenGoogleSetup = { viewModel.setShowAccountModal(true) },
                    onToggleDriveSync = { viewModel.setDriveSyncEnabled(it) },
                    onMarkUserGuideSeen = { viewModel.markUserGuideSeen() },
                    onCheckForUpdate = { checkForUpdates(manual = true) },
                    onInstallUpdate = { upd -> downloadAndInstallUpdate(upd) },
                    onDismissUpdate = { ver -> dismissedUpdateVer = ver },
                    onOpenUpdateFallbackUrl = { url ->
                        val directUrl = AppUpdateChecker.normalizeDirectDownloadUrl(url)
                        runCatching {
                            val browseIntent = Intent(Intent.ACTION_VIEW, directUrl.toUri()).apply {
                                addCategory(Intent.CATEGORY_BROWSABLE)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            startActivity(browseIntent)
                        }.onFailure {
                            runCatching {
                                val chooser = Intent.createChooser(
                                    Intent(Intent.ACTION_VIEW, directUrl.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                    "Open download link"
                                )
                                startActivity(chooser)
                            }.onFailure { err ->
                                viewModel.showToast("Could not open link: ${err.message}", FinMngrToast.Type.ERROR)
                            }
                        }
                    }
                ),
                actions = uiActions
            )

            if (uiState.showAccountModal) {
                com.samiy.financemanager.ui.theme.FinMngrTheme(
                    darkTheme = uiState.darkTheme,
                    themePresetId = uiState.themePresetId
                ) {
                    val modalPal = com.samiy.financemanager.ui.theme.FinMngrThemeTokens.palette
                    com.samiy.financemanager.ui.components.AdaptiveDialogSheet(
                        onDismissRequest = { viewModel.setShowAccountModal(false) },
                        maxWidth = 460.dp,
                        maxHeight = 560.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            com.samiy.financemanager.ui.components.AuroraDialogHeader(
                                icon = com.samiy.financemanager.ui.icons.FinMngrIcons.AccountCircle,
                                title = uiState.currentAccountName ?: "Google Account",
                                subtitle = uiState.currentAccountEmail ?: "Not signed in",
                                gradientColors = listOf(Color(0xFF059669), Color(0xFF0284C7), Color(0xFF4F46E5)),
                                onClose = { viewModel.setShowAccountModal(false) }
                            )
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    if (uiState.isSheetSyncEnabled) {
                                        "Google Sheet Sync: Active (${GoogleAuthManager.AUTHORIZED_EMAIL})"
                                    } else if (uiState.driveSyncEnabled) {
                                        "Google Sheet Sync: Disabled for this email\nGoogle Drive (Optional): ON • LAN Peer Sync: Active"
                                    } else {
                                        "Google Sheet Sync: Disabled for this email\nLocal-only mode • Google Drive: OFF (Optional) • LAN Peer Sync: Active"
                                    },
                                    color = if (uiState.isSheetSyncEnabled || uiState.driveSyncEnabled) modalPal.mint else modalPal.amber,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (!uiState.isSheetSyncEnabled) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Google Drive Backup & Sync",
                                            color = modalPal.textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Switch(
                                            checked = uiState.driveSyncEnabled,
                                            onCheckedChange = { viewModel.setDriveSyncEnabled(it) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = modalPal.onColor(modalPal.accentCyan),
                                                checkedTrackColor = modalPal.accentCyan
                                            )
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        viewModel.setShowAccountModal(false)
                                        if (authManager.isCredentialManagerConfigured()) {
                                            authManager.switchAccount(this@MainActivity)
                                        } else {
                                            authManager.signOutAndPrepareSignIn { signInLauncher.launch(it) }
                                        }
                                    },
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(100.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = modalPal.accentCyan)
                                ) {
                                    Text("Switch Account", color = modalPal.onColor(modalPal.accentCyan), fontWeight = FontWeight.Bold)
                                }
                                if (!uiState.isSheetSyncEnabled) {
                                    OutlinedButton(
                                        onClick = { viewModel.resetWorkspaceAndDrive() },
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(100.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            if (uiState.driveSyncEnabled) "Reset Device & Drive Workspace (Start Fresh)"
                                            else "Reset Local Workspace (Start Fresh)",
                                            color = modalPal.amber,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    OutlinedButton(
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(100.dp),
                                        onClick = {
                                            viewModel.setShowAccountModal(false)
                                            authManager.signOut {
                                                viewModel.showToast("Signed out of Google", FinMngrToast.Type.INFO)
                                            }
                                        }
                                    ) {
                                        Text("Sign Out", color = modalPal.rose)
                                    }
                                    TextButton(onClick = { viewModel.setShowAccountModal(false) }) {
                                        Text("Close", color = modalPal.textSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }

        ReminderNotificationManager.createNotificationChannel(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        viewModel.applyAuthorizationState()
        intent?.let {
            authManager.handleDeepLink(it)
            viewModel.dispatchPendingShortcut(it.action)
        }
    }

    private fun updateSystemBarAppearance(darkTheme: Boolean) {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        val st = viewModel.uiState.value
        outState.putInt("saved_tab_ordinal", st.activeTab.ordinal)
        outState.putBoolean("pin_unlocked", st.pinUnlocked)
        outState.putString("pin_loaded_email", viewModel.savedPinLoadedEmail())
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        viewModel.recordUserInteraction()
    }

    override fun onStart() {
        super.onStart()
        authManager.addListener(this)
        viewModel.applyAuthorizationState()
        viewModel.onForeground()
    }

    override fun onStop() {
        super.onStop()
        viewModel.onBackground()
        authManager.removeListener(this)
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResumeSession()
    }

    override fun onPause() {
        super.onPause()
        viewModel.onPauseSession()
    }

    override fun onDestroy() {
        super.onDestroy()
        peerHostServer?.stop()
        peerHostServer = null
        if (instance === this) instance = null
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        authManager.handleDeepLink(intent)
        viewModel.dispatchPendingShortcut(intent.action)
    }

    override fun onAuthStateChanged(email: String?) {
        viewModel.onAuthStateChanged(email)
    }

    fun showInAppToast(message: String, type: FinMngrToast.Type) {
        viewModel.showToast(message, type)
    }

    companion object {
        const val ACTION_ADD_TX = "com.samiy.financemanager.ACTION_ADD_TX"
        const val ACTION_ADD_MF = "com.samiy.financemanager.ACTION_ADD_MF"
        const val ACTION_OPEN_LEDGER = "com.samiy.financemanager.ACTION_OPEN_LEDGER"

        @Volatile
        private var instance: MainActivity? = null

        @JvmStatic
        fun getInstance(): MainActivity? = instance
    }
}
