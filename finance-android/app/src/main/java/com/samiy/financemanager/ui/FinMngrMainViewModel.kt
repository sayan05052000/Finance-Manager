package com.samiy.financemanager.ui

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.samiy.financemanager.auth.BiometricLockHelper
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.core.AppPinSecurity
import com.samiy.financemanager.core.DriveLockBusyException
import com.samiy.financemanager.core.PeerSyncProtocol
import com.samiy.financemanager.core.PinCredential
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.local.EncryptedCacheHelper
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.Transaction
import com.samiy.financemanager.ui.model.FinMngrTab
import com.samiy.financemanager.util.BackgroundSyncManager
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.ReminderNotificationManager
import com.samiy.financemanager.util.ThemeManager
import com.samiy.financemanager.widget.BudgetWidgetProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

data class FinMngrShellUiState(
    val db: FinanceDatabase? = null,
    val dbVersion: Long = 0L,
    val queueVersion: Long = 0L,
    val darkTheme: Boolean = true,
    val themePresetId: String = ThemeManager.DEFAULT_DARK_PRESET,
    val nonZeroAccountsOnly: Boolean = false,
    val privacyMasked: Boolean = false,
    val isSyncing: Boolean = false,
    val isAuthorized: Boolean = false,
    val isSheetSyncEnabled: Boolean = false,
    val driveSyncEnabled: Boolean = false,
    val hasSeenUserGuide: Boolean = false,
    val pinCredential: PinCredential? = null,
    val pinUnlocked: Boolean = false,
    val fingerprintAvailable: Boolean = false,
    val peerPairingCode: String = AppPinSecurity.generatePairingCode(),
    val peerHostPort: Int = PeerSyncProtocol.DEFAULT_TCP_PORT,
    val peerHostIps: List<String> = emptyList(),
    val authLabel: String = "Sign In",
    val currentAccountEmail: String? = null,
    val currentAccountName: String? = null,
    val activeTab: FinMngrTab = FinMngrTab.OVERVIEW,
    val toastMessage: String? = null,
    val toastIsError: Boolean = false,
    val showAccountModal: Boolean = false,
    val addTxTrigger: Int = 0,
    val addMfTrigger: Int = 0,
    val undoAndroidTx: Transaction? = null,
    val undoAndroidDestinationTx: Transaction? = null
)

@HiltViewModel
class FinMngrMainViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    val repository: FinanceRepository
) : ViewModel() {

    private val authManager = GoogleAuthManager.getInstance(appContext)

    private val _uiState = MutableStateFlow(
        FinMngrShellUiState(
            darkTheme = !ThemeManager.isLightPastel(appContext),
            themePresetId = ThemeManager.getSelectedThemePreset(appContext),
            nonZeroAccountsOnly = ThemeManager.isNonZeroAccountsOnly(appContext),
            privacyMasked = ThemeManager.isPrivacyMode(appContext),
            fingerprintAvailable = BiometricLockHelper.canUseFingerprint(appContext),
            peerHostIps = PeerSyncProtocol.getLocalLanAddresses()
        )
    )
    val uiState: StateFlow<FinMngrShellUiState> = _uiState.asStateFlow()

    private val _driveConsentRequests = MutableSharedFlow<Intent>(extraBufferCapacity = 1)
    val driveConsentRequests: SharedFlow<Intent> = _driveConsentRequests.asSharedFlow()

    private var launchSyncTriggered = false
    private var launchDriveSyncTriggered = false
    private var driveConsentPromptedThisSession = false
    private val driveSyncInFlight = AtomicBoolean(false)
    private var applyingRemoteSyncUpdate = false
    private var lastObservedLocalDbVersion: Long = 0L
    private var backgroundedAtMs: Long = 0L
    @Volatile
    private var lastInteractionMs: Long = System.currentTimeMillis()
    private var autoBiometricPromptedForLockSession = false
    private var pinLoadedForEmail: String? = null

    private var autoSheetSyncJob: Job? = null
    private var autoDriveSyncJob: Job? = null
    private var debouncedDrivePushJob: Job? = null
    private var toastDismissJob: Job? = null
    private var undoDismissJob: Job? = null

    private val syncStatusListener = object : FinanceRepository.SyncStatusListener {
        override fun onSyncStarted(message: String?) {
            _uiState.update { it.copy(isSyncing = true) }
            if (!message.isNullOrBlank()) showToast(message, FinMngrToast.Type.UPDATING)
        }

        override fun onSyncFinished(message: String?, isError: Boolean) {
            _uiState.update { st ->
                st.copy(
                    isSyncing = false,
                    queueVersion = if (!isError) st.queueVersion + 1L else st.queueVersion
                )
            }
            if (!message.isNullOrBlank()) {
                showToast(message, if (isError) FinMngrToast.Type.ERROR else FinMngrToast.Type.SUCCESS)
            }
        }
    }

    init {
        repository.addSyncStatusListener(syncStatusListener)

        viewModelScope.launch {
            repository.databaseVersionFlow.collect { ver ->
                val db = repository.database
                if (db != null) {
                    _uiState.update {
                        it.copy(
                            db = db,
                            dbVersion = ver,
                            queueVersion = it.queueVersion + 1L
                        )
                    }
                    if (!applyingRemoteSyncUpdate && authManager.isSignedIn && ver != lastObservedLocalDbVersion) {
                        lastObservedLocalDbVersion = ver
                        scheduleDebouncedDrivePush()
                    }
                    viewModelScope.launch(Dispatchers.IO) {
                        ReminderNotificationManager.checkAndSendReminders(appContext, db)
                    }
                }
            }
        }
    }

    fun restoreSavedUiState(tabOrdinal: Int, unlocked: Boolean, loadedEmail: String?) {
        _uiState.update {
            it.copy(
                activeTab = FinMngrTab.entries.getOrElse(tabOrdinal) { FinMngrTab.OVERVIEW },
                pinUnlocked = unlocked
            )
        }
        pinLoadedForEmail = loadedEmail
    }

    fun savedPinLoadedEmail(): String? = pinLoadedForEmail

    fun recordUserInteraction() {
        lastInteractionMs = System.currentTimeMillis()
    }

    fun shouldPromptBiometricOnLock(): Boolean {
        val st = _uiState.value
        if (st.isAuthorized && !st.pinUnlocked &&
            st.pinCredential?.isConfigured == true &&
            st.fingerprintAvailable &&
            !autoBiometricPromptedForLockSession
        ) {
            autoBiometricPromptedForLockSession = true
            return true
        }
        return false
    }

    fun checkInactivityTimeout() {
        val st = _uiState.value
        if (st.pinUnlocked && st.pinCredential?.isConfigured == true &&
            System.currentTimeMillis() - lastInteractionMs >= INACTIVITY_LOCK_MS
        ) {
            autoBiometricPromptedForLockSession = false
            _uiState.update { it.copy(pinUnlocked = false) }
        }
    }

    fun onForeground() {
        val elapsedBg = if (backgroundedAtMs > 0L) System.currentTimeMillis() - backgroundedAtMs else 0L
        if (elapsedBg >= INACTIVITY_LOCK_MS && _uiState.value.pinCredential?.isConfigured == true) {
            autoBiometricPromptedForLockSession = false
            _uiState.update { it.copy(pinUnlocked = false) }
        }
        backgroundedAtMs = 0L
        lastInteractionMs = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                peerHostIps = PeerSyncProtocol.getLocalLanAddresses(),
                fingerprintAvailable = BiometricLockHelper.canUseFingerprint(appContext)
            )
        }
    }

    fun onBackground() {
        backgroundedAtMs = System.currentTimeMillis()
        stopPeriodicSyncs()
    }

    fun onResumeSession() {
        if (authManager.isSignedIn) {
            if (repository.refreshLocalClockIfNeeded() || _uiState.value.db == null) {
                repository.database?.let { db ->
                    _uiState.update { it.copy(db = db, dbVersion = repository.databaseVersion) }
                }
            }
            if (authManager.isSheetAuthorized) startAutoSheetSync()
            startAutoDriveSync()
        }
    }

    fun onPauseSession() {
        stopPeriodicSyncs()
        if (authManager.isSignedIn) {
            BackgroundSyncManager.scheduleNextSync(appContext)
        }
    }

    fun onAuthStateChanged(email: String?) {
        val resolvedEmail = email?.takeIf { it.isNotBlank() } ?: authManager.currentEmail
        val resolvedName = authManager.currentDisplayName
        val label = if (resolvedEmail != null || resolvedName != null) {
            when {
                !resolvedName.isNullOrBlank() -> resolvedName.trim().substringBefore(" ")
                !resolvedEmail.isNullOrBlank() -> resolvedEmail.substringBefore("@")
                else -> "Active"
            }
        } else {
            "Sign In"
        }
        _uiState.update {
            it.copy(
                currentAccountEmail = resolvedEmail,
                currentAccountName = resolvedName,
                authLabel = label
            )
        }
        applyAuthorizationState()
    }

    fun applyAuthorizationState() {
        val signedIn = authManager.isSignedIn
        val sheetEnabled = authManager.isSheetAuthorized
        if (signedIn) {
            val activeEmail = authManager.currentEmail?.trim().orEmpty()
            val driveEnabled = sheetEnabled || EncryptedCacheHelper.isDriveSyncEnabled(appContext, activeEmail)
            repository.resetAccountDataIfEmailChanged(activeEmail)
            val accountChanged = pinLoadedForEmail == null || !pinLoadedForEmail.equals(activeEmail, ignoreCase = true)
            var nextCred = _uiState.value.pinCredential
            var nextUnlocked = _uiState.value.pinUnlocked
            var nextUndo = _uiState.value.undoAndroidTx
            var nextUndoDestination = _uiState.value.undoAndroidDestinationTx
            if (accountChanged) {
                val previousEmailWasSet = !pinLoadedForEmail.isNullOrBlank()
                pinLoadedForEmail = activeEmail.ifEmpty { null }
                nextCred = EncryptedCacheHelper.readPinCredential(appContext, activeEmail)
                if (previousEmailWasSet) {
                    nextUnlocked = false
                    autoBiometricPromptedForLockSession = false
                    nextUndo = null
                    nextUndoDestination = null
                }
            } else if (nextCred == null && activeEmail.isNotEmpty()) {
                nextCred = EncryptedCacheHelper.readPinCredential(appContext, activeEmail)
            }
            val latestDb = repository.database
            val latestVer = repository.databaseVersion
            val guideSeen = EncryptedCacheHelper.hasSeenUserGuide(appContext, activeEmail)
            lastObservedLocalDbVersion = latestVer
            _uiState.update {
                it.copy(
                    isAuthorized = true,
                    isSheetSyncEnabled = sheetEnabled,
                    driveSyncEnabled = driveEnabled,
                    hasSeenUserGuide = guideSeen,
                    pinCredential = nextCred,
                    pinUnlocked = nextUnlocked,
                    undoAndroidTx = nextUndo,
                    undoAndroidDestinationTx = nextUndoDestination,
                    db = latestDb,
                    dbVersion = latestVer
                )
            }
            BackgroundSyncManager.scheduleNextSync(appContext)
            if (driveEnabled) {
                startAutoDriveSync()
                if (!launchDriveSyncTriggered) {
                    launchDriveSyncTriggered = true
                    viewModelScope.launch { performGoogleDriveSync(silent = true, forceUpload = false) }
                }
            } else {
                autoDriveSyncJob?.cancel()
                debouncedDrivePushJob?.cancel()
            }
            if (sheetEnabled) {
                startAutoSheetSync()
                if (!launchSyncTriggered) {
                    launchSyncTriggered = true
                    performAutoSheetSync(force = false)
                }
            } else {
                autoSheetSyncJob?.cancel()
            }
        } else {
            repository.onAccountSignedOut()
            stopPeriodicSyncs()
            debouncedDrivePushJob?.cancel()
            BackgroundSyncManager.cancelSync(appContext)
            lastObservedLocalDbVersion = 0L
            pinLoadedForEmail = null
            autoBiometricPromptedForLockSession = false
            launchSyncTriggered = false
            launchDriveSyncTriggered = false
            driveConsentPromptedThisSession = false
            _uiState.update {
                it.copy(
                    isAuthorized = false,
                    isSheetSyncEnabled = false,
                    driveSyncEnabled = false,
                    hasSeenUserGuide = false,
                    db = null,
                    dbVersion = 0L,
                    undoAndroidTx = null,
                    undoAndroidDestinationTx = null,
                    pinCredential = null,
                    pinUnlocked = false
                )
            }
        }
    }

    fun selectTab(tab: FinMngrTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun toggleTheme(): Boolean {
        ThemeManager.toggleTheme(appContext)
        val dark = !ThemeManager.isLightPastel(appContext)
        val presetId = ThemeManager.getSelectedThemePreset(appContext)
        val preset = com.samiy.financemanager.ui.theme.FinMngrThemePreset.resolve(presetId, dark)
        _uiState.update { it.copy(darkTheme = dark, themePresetId = preset.id) }
        BudgetWidgetProvider.requestWidgetUpdate(appContext)
        showToast("${preset.label} theme active", FinMngrToast.Type.INFO)
        return dark
    }

    fun selectThemePreset(presetId: String): Boolean {
        val preset = com.samiy.financemanager.ui.theme.FinMngrThemePreset.fromId(presetId)
            ?: return toggleTheme()
        ThemeManager.setSelectedThemePreset(appContext, preset.id, preset.isDark)
        _uiState.update { it.copy(darkTheme = preset.isDark, themePresetId = preset.id) }
        BudgetWidgetProvider.requestWidgetUpdate(appContext)
        showToast("${preset.label} theme active", FinMngrToast.Type.INFO)
        return preset.isDark
    }

    fun setNonZeroAccountsOnly(enabled: Boolean) {
        ThemeManager.setNonZeroAccountsOnly(appContext, enabled)
        _uiState.update { it.copy(nonZeroAccountsOnly = enabled) }
    }

    fun togglePrivacy() {
        val masked = ThemeManager.togglePrivacyMode(appContext)
        _uiState.update { it.copy(privacyMasked = masked) }
        BudgetWidgetProvider.requestWidgetUpdate(appContext)
        showToast(
            if (masked) "Privacy Mode ON — Balances hidden" else "Privacy Mode OFF — Balances visible",
            FinMngrToast.Type.INFO
        )
    }

    fun setShowAccountModal(show: Boolean) {
        _uiState.update { it.copy(showAccountModal = show) }
    }

    fun setPeerHostPort(port: Int) {
        _uiState.update { it.copy(peerHostPort = port) }
    }

    fun refreshPairingCode() {
        _uiState.update { it.copy(peerPairingCode = AppPinSecurity.generatePairingCode()) }
    }

    fun stageUndoTransaction(tx: Transaction?, destinationTx: Transaction? = null) {
        _uiState.update {
            it.copy(undoAndroidTx = tx, undoAndroidDestinationTx = destinationTx)
        }
        undoDismissJob?.cancel()
        if (tx != null || destinationTx != null) {
            undoDismissJob = viewModelScope.launch {
                delay(6_500L)
                _uiState.update {                 it.copy(undoAndroidTx = null, undoAndroidDestinationTx = null) }
            }
        }
    }

    fun clearUndoTransaction() = stageUndoTransaction(null)

    fun onDatabaseMutatedFromUi(db: FinanceDatabase?) {
        val email = authManager.currentEmail?.trim().orEmpty()
        val activeDb = repository.database ?: return
        if (email.isEmpty() || (db != null && db !== activeDb)) return
        _uiState.update { state ->
            if (!state.currentAccountEmail.equals(email, ignoreCase = true)) state
            else state.copy(
                db = activeDb,
                dbVersion = repository.databaseVersion,
                queueVersion = state.queueVersion + 1L
            )
        }
    }

    fun bumpQueueVersion() {
        _uiState.update { it.copy(queueVersion = it.queueVersion + 1L) }
        scheduleDebouncedDrivePush()
    }

    fun applyPeerSyncMergeResult(
        mergedPin: PinCredential?,
        localHadPin: Boolean,
        msg: String,
        expectedAccountEmail: String
    ) {
        if (!authManager.currentEmail.equals(expectedAccountEmail, ignoreCase = true)) return
        _uiState.update { st ->
            if (!st.currentAccountEmail.equals(expectedAccountEmail, ignoreCase = true)) return@update st
            val unlocked = if (!st.pinUnlocked && !localHadPin && mergedPin != null) {
                lastInteractionMs = System.currentTimeMillis()
                true
            } else st.pinUnlocked
            st.copy(
                db = repository.database ?: st.db,
                dbVersion = repository.databaseVersion,
                queueVersion = st.queueVersion + 1L,
                pinCredential = mergedPin ?: st.pinCredential,
                pinUnlocked = unlocked
            )
        }
        showToast(msg, FinMngrToast.Type.SUCCESS)
    }

    fun unlockWithPin(entered: String): Boolean {
        if (!authManager.isSignedIn || _uiState.value.currentAccountEmail.isNullOrBlank()) return false
        val ok = AppPinSecurity.verifyPin(entered, _uiState.value.pinCredential)
        if (ok) {
            lastInteractionMs = System.currentTimeMillis()
            _uiState.update { it.copy(pinUnlocked = true) }
        }
        return ok
    }

    fun unlockViaFingerprint() {
        lastInteractionMs = System.currentTimeMillis()
        _uiState.update { it.copy(pinUnlocked = true) }
    }

    fun setPin(currentPin: String?, newPin: String): String? {
        val email = _uiState.value.currentAccountEmail?.trim().orEmpty()
        val existing = _uiState.value.pinCredential
        if (!authManager.isSignedIn || email.isEmpty()) {
            return "Sign in with a Google account before changing your PIN"
        }
        if (existing != null && existing.isConfigured && !AppPinSecurity.verifyPin(currentPin.orEmpty(), existing)) {
            return "Current PIN is incorrect"
        }
        if (!AppPinSecurity.isValidPinFormat(newPin)) {
            return "PIN must be 4 to 8 digits"
        }
        val cred = AppPinSecurity.createCredential(newPin)
        EncryptedCacheHelper.writePinCredential(appContext, email, cred)
        lastInteractionMs = System.currentTimeMillis()
        _uiState.update { it.copy(pinCredential = cred, pinUnlocked = true) }
        showToast("Account Security PIN saved", FinMngrToast.Type.SUCCESS)
        scheduleDebouncedDrivePush()
        return null
    }

    fun lockNow() {
        if (_uiState.value.pinCredential?.isConfigured == true) {
            autoBiometricPromptedForLockSession = false
            _uiState.update { it.copy(pinUnlocked = false) }
        }
    }

    fun markUserGuideSeen() {
        val email = _uiState.value.currentAccountEmail?.trim().orEmpty()
        if (email.isNotEmpty()) {
            EncryptedCacheHelper.markUserGuideSeen(appContext, email)
        }
        _uiState.update { it.copy(hasSeenUserGuide = true) }
    }

    fun dispatchPendingShortcut(action: String?) {
        if (!authManager.isSignedIn || !_uiState.value.pinUnlocked || action.isNullOrBlank()) return
        when (action) {
            com.samiy.financemanager.MainActivity.ACTION_ADD_TX ->
                _uiState.update { it.copy(addTxTrigger = it.addTxTrigger + 1) }
            com.samiy.financemanager.MainActivity.ACTION_ADD_MF ->
                if (authManager.isSheetAuthorized) {
                    _uiState.update { it.copy(addMfTrigger = it.addMfTrigger + 1) }
                } else {
                    showToast("Holdings are disabled for this account", FinMngrToast.Type.INFO)
                }
            com.samiy.financemanager.MainActivity.ACTION_OPEN_LEDGER ->
                _uiState.update { it.copy(activeTab = FinMngrTab.LEDGER) }
        }
    }

    fun resetWorkspaceAndDrive() {
        applyingRemoteSyncUpdate = true
        val cleanDb = repository.resetLocalWorkspaceForCurrentAccount()
        val ver = repository.databaseVersion
        lastObservedLocalDbVersion = ver
        _uiState.update {
            it.copy(
                db = cleanDb,
                dbVersion = ver,
                queueVersion = it.queueVersion + 1L,
                undoAndroidTx = null,
                undoAndroidDestinationTx = null,
                showAccountModal = false
            )
        }
        applyingRemoteSyncUpdate = false
        if (_uiState.value.driveSyncEnabled) {
            viewModelScope.launch {
                performGoogleDriveSync(silent = false, forceUpload = true, overwriteRemote = true)
            }
        } else {
            showToast("Workspace reset cleanly on this device", FinMngrToast.Type.SUCCESS)
        }
    }

    fun performAutoSheetSync(force: Boolean) {
        if (!authManager.isSheetAuthorized || _uiState.value.isSyncing) return
        _uiState.update { it.copy(isSyncing = true) }
        repository.syncWithGoogleSheets(force, object : FinanceRepository.DataCallback {
            override fun onLoaded(db: FinanceDatabase?) {
                _uiState.update { st ->
                    st.copy(
                        isSyncing = false,
                        db = db ?: st.db,
                        dbVersion = repository.databaseVersion,
                        queueVersion = st.queueVersion + 1L
                    )
                }
            }

            override fun onError(error: String?) {
                _uiState.update { it.copy(isSyncing = false) }
                Log.w("FinMngrMainViewModel", "Auto-resync error: $error")
            }
        })
    }

    fun startAutoSheetSync() {
        autoSheetSyncJob?.cancel()
        if (authManager.isSheetAuthorized) {
            autoSheetSyncJob = viewModelScope.launch {
                while (true) {
                    delay(AUTO_SYNC_INTERVAL_MS)
                    performAutoSheetSync(force = false)
                }
            }
        }
    }

    private fun startAutoDriveSync() {
        autoDriveSyncJob?.cancel()
        if (authManager.isSignedIn && _uiState.value.driveSyncEnabled) {
            autoDriveSyncJob = viewModelScope.launch {
                while (true) {
                    delay(AUTO_DRIVE_SYNC_INTERVAL_MS)
                    performGoogleDriveSync(silent = true, forceUpload = false)
                }
            }
        }
    }

    fun scheduleDebouncedDrivePush() {
        if (!authManager.isSignedIn || !_uiState.value.driveSyncEnabled) return
        debouncedDrivePushJob?.cancel()
        debouncedDrivePushJob = viewModelScope.launch {
            delay(1_500L)
            performGoogleDriveSync(silent = true, forceUpload = true)
        }
    }

    fun setDriveSyncEnabled(enabled: Boolean) {
        val email = _uiState.value.currentAccountEmail?.trim().orEmpty()
        if (email.isEmpty()) return
        val effective = authManager.isSheetAuthorized || enabled
        EncryptedCacheHelper.setDriveSyncEnabled(appContext, email, effective)
        _uiState.update { it.copy(driveSyncEnabled = effective) }
        if (effective) {
            startAutoDriveSync()
            viewModelScope.launch { performGoogleDriveSync(silent = false, forceUpload = false) }
        } else {
            autoDriveSyncJob?.cancel()
            debouncedDrivePushJob?.cancel()
            showToast("Google Drive sync turned off (local & LAN mode)", FinMngrToast.Type.INFO)
        }
    }

    private fun stopPeriodicSyncs() {
        autoSheetSyncJob?.cancel()
        autoDriveSyncJob?.cancel()
    }

    suspend fun performGoogleDriveSync(
        silent: Boolean = false,
        forceUpload: Boolean = !silent,
        overwriteRemote: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        val email = authManager.currentEmail?.trim().orEmpty()
        if (email.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Sign in with a Google account first"))
        }
        if (silent && !driveSyncInFlight.compareAndSet(false, true)) {
            return@withContext Result.success("Background Drive sync already in progress")
        }
        if (!silent) {
            while (!driveSyncInFlight.compareAndSet(false, true)) {
                delay(80L)
            }
            _uiState.update { it.copy(isSyncing = true) }
        }
        try {
            val token = authManager.fetchDriveAccessTokenBlocking()
            val (mergedDb, outcome) = repository.syncWithGoogleDriveBlocking(
                accessToken = token,
                expectedEmail = email,
                forceUpload = forceUpload,
                overwriteRemote = overwriteRemote
            )
            if (!authManager.currentEmail.equals(email, ignoreCase = true) ||
                !_uiState.value.currentAccountEmail.equals(email, ignoreCase = true)
            ) {
                return@withContext Result.failure(
                    IllegalStateException("Google account changed while the operation was in progress")
                )
            }
            applyingRemoteSyncUpdate = true
            try {
                val ver = repository.databaseVersion
                lastObservedLocalDbVersion = ver
                val refreshedPin = EncryptedCacheHelper.readPinCredential(appContext, email)
                _uiState.update { st ->
                    if (!st.currentAccountEmail.equals(email, ignoreCase = true)) st
                    else st.copy(
                        db = mergedDb,
                        dbVersion = ver,
                        queueVersion = st.queueVersion + 1L,
                        pinCredential = refreshedPin ?: st.pinCredential
                    )
                }
            } finally {
                applyingRemoteSyncUpdate = false
            }
            val msg = when {
                overwriteRemote -> "Workspace wiped cleanly on device & Google Drive (${outcome.accountEmail})"
                outcome.remoteBundle != null -> "Google Drive synced (${outcome.accountEmail})"
                else -> "Uploaded local state to Google Drive (${outcome.accountEmail})"
            }
            if (!silent) {
                showToast(msg, FinMngrToast.Type.SUCCESS)
            } else if (outcome.remoteHadChanges) {
                showToast("Updated from Google Drive", FinMngrToast.Type.INFO)
            }
            Result.success(msg)
        } catch (authEx: GoogleAuthManager.DriveAuthorizationNeededException) {
            if (!silent || !driveConsentPromptedThisSession) {
                driveConsentPromptedThisSession = true
                _driveConsentRequests.tryEmit(authEx.consentIntent)
            }
            Result.failure(IllegalStateException("Approve Google Drive permission prompt and retry"))
        } catch (busyEx: DriveLockBusyException) {
            if (!silent) {
                showToast("Another device is syncing via Drive right now; retrying shortly", FinMngrToast.Type.INFO)
            }
            Result.failure(busyEx)
        } catch (e: Exception) {
            val msg = e.message ?: "Google Drive sync failed"
            if (!silent) {
                showToast(msg, FinMngrToast.Type.ERROR)
            } else {
                Log.w("FinMngrMainViewModel", "Silent Drive sync skipped: $msg")
            }
            Result.failure(e)
        } finally {
            driveSyncInFlight.set(false)
            if (!silent) {
                _uiState.update { it.copy(isSyncing = false) }
            }
        }
    }

    fun showToast(message: String, type: FinMngrToast.Type) {
        _uiState.update {
            it.copy(
                toastMessage = message,
                toastIsError = (type == FinMngrToast.Type.ERROR)
            )
        }
        toastDismissJob?.cancel()
        toastDismissJob = viewModelScope.launch {
            delay(3_200L)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    override fun onCleared() {
        stopPeriodicSyncs()
        debouncedDrivePushJob?.cancel()
        toastDismissJob?.cancel()
        undoDismissJob?.cancel()
        repository.removeSyncStatusListener(syncStatusListener)
    }

    companion object {
        private const val AUTO_SYNC_INTERVAL_MS = 10 * 60 * 1000L
        private const val AUTO_DRIVE_SYNC_INTERVAL_MS = 60 * 1000L
        private const val INACTIVITY_LOCK_MS = 120_000L
    }
}
