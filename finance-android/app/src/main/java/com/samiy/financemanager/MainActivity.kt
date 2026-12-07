package com.samiy.financemanager

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.samiy.financemanager.auth.BiometricLockHelper
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.local.OfflineSyncBridge
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.Transaction
import com.samiy.financemanager.ui.FinMngrApp
import com.samiy.financemanager.ui.compose.AndroidUiActions
import com.samiy.financemanager.ui.compose.AndroidUiMapper
import com.samiy.financemanager.ui.model.FinMngrTab
import com.samiy.financemanager.ui.model.UiTransaction
import com.samiy.financemanager.util.BackgroundSyncManager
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
    private lateinit var repository: FinanceRepository

    private var dbState by mutableStateOf<FinanceDatabase?>(null)
    private var dbVersionState by mutableLongStateOf(0L)
    private var queueVersionState by mutableLongStateOf(0L)
    private var darkThemeState by mutableStateOf(true)
    private var privacyMaskedState by mutableStateOf(false)
    private var isSyncingState by mutableStateOf(false)
    private var isAuthorizedState by mutableStateOf(false)
    private var biometricUnlockedState by mutableStateOf(false)
    private var authLabelState by mutableStateOf("Sign In")
    private var currentAccountEmailState by mutableStateOf<String?>(null)
    private var currentAccountNameState by mutableStateOf<String?>(null)
    private var activeTabState by mutableStateOf(FinMngrTab.OVERVIEW)
    private var toastMessageState by mutableStateOf<String?>(null)
    private var toastIsErrorState by mutableStateOf(false)
    private var showAccountModalState by mutableStateOf(false)
    private var addTxTriggerState by mutableIntStateOf(0)
    private var addMfTriggerState by mutableIntStateOf(0)
    private var undoAndroidTxState by mutableStateOf<Transaction?>(null)

    private var pendingCsvContent: String? = null
    private val autoSyncHandler = Handler(Looper.getMainLooper())
    private var launchSyncTriggered = false

    private val signInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (authManager.handleSignInIntentResult(result.data)) {
            applyAuthorizationState()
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
                showInAppToast("Exported ledger CSV", FinMngrToast.Type.SUCCESS)
            }.onFailure { err ->
                showInAppToast("CSV export failed: ${err.message}", FinMngrToast.Type.ERROR)
            }
        }
    }

    private val autoSyncRunnable: Runnable = object : Runnable {
        override fun run() {
            performAutoSync(force = false)
            autoSyncHandler.postDelayed(this, AUTO_SYNC_INTERVAL_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applyTheme(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        super.onCreate(savedInstanceState)

        repository = FinanceRepository.getInstance(this)
        authManager = GoogleAuthManager.getInstance(this)
        instance = this

        darkThemeState = !ThemeManager.isLightPastel(this)
        privacyMaskedState = ThemeManager.isPrivacyMode(this)

        if (savedInstanceState != null) {
            val savedOrdinal = savedInstanceState.getInt("saved_tab_ordinal", 0)
            activeTabState = FinMngrTab.entries.getOrElse(savedOrdinal) { FinMngrTab.OVERVIEW }
            biometricUnlockedState = savedInstanceState.getBoolean("biometric_unlocked", false)
        }

        if (!biometricUnlockedState && authManager.isAuthorized) {
            BiometricLockHelper.authenticateIfAvailable(
                this,
                {
                    biometricUnlockedState = true
                    dispatchPendingShortcut(intent?.action)
                },
                ::finish
            )
        } else {
            biometricUnlockedState = true
        }

        updateSystemBarAppearance()

        val uiActions = AndroidUiActions(
            context = this,
            repository = repository,
            onSyncRequested = { force ->
                if (!authManager.isAuthorized) {
                    showInAppToast("You are not authorized", FinMngrToast.Type.ERROR)
                } else {
                    startAutoSync()
                    performAutoSync(force = force)
                }
            },
            onToggleThemeUi = {
                ThemeManager.toggleTheme(this)
                darkThemeState = !ThemeManager.isLightPastel(this)
                updateSystemBarAppearance()
                showInAppToast(
                    if (darkThemeState) "Obsidian Dark theme active" else "Mist Light theme active",
                    FinMngrToast.Type.INFO
                )
            },
            onTogglePrivacyUi = {
                privacyMaskedState = ThemeManager.togglePrivacyMode(this)
                BudgetWidgetProvider.requestWidgetUpdate(this)
                showInAppToast(
                    if (privacyMaskedState) "Privacy Mode ON — Balances hidden" else "Privacy Mode OFF — Balances visible",
                    FinMngrToast.Type.INFO
                )
            },
            onOpenAuthDialogUi = {
                if (authManager.isSignedIn) {
                    showAccountModalState = true
                } else {
                    Toast.makeText(this, "Connecting with Google OAuth 2.0...", Toast.LENGTH_SHORT).show()
                    signInLauncher.launch(authManager.signInIntent)
                }
            },
            onShowToast = { msg, isErr ->
                showInAppToast(msg, if (isErr) FinMngrToast.Type.ERROR else FinMngrToast.Type.SUCCESS)
            },
            onDatabaseMutated = { db ->
                if (db != null) dbState = db
                dbVersionState = repository.databaseVersion
                queueVersionState += 1L
            },
            onRefreshQueueUi = { queueVersionState += 1L },
            onStageUndoTx = { tx -> undoAndroidTxState = tx },
            onRequestHapticTick = { HapticHelper.tick(window?.decorView) },
            onRequestHapticConfirm = { HapticHelper.confirm(window?.decorView) },
            onLaunchCsvSave = { fileName, csv ->
                pendingCsvContent = csv
                csvCreateLauncher.launch(fileName)
            }
        )

        setContent {
            var snapshot by remember {
                mutableStateOf(AndroidUiMapper.toSnapshot(dbState, emptyList(), dbVersionState))
            }
            LaunchedEffect(dbState, dbVersionState, queueVersionState) {
                val next = withContext(Dispatchers.Default) {
                    val queuedItems = OfflineSyncBridge.getQueuedItems(this@MainActivity)
                    AndroidUiMapper.toSnapshot(dbState, queuedItems, dbVersionState)
                }
                snapshot = next
            }

            LaunchedEffect(toastMessageState) {
                if (!toastMessageState.isNullOrBlank()) {
                    delay(3200)
                    toastMessageState = null
                }
            }
            LaunchedEffect(undoAndroidTxState) {
                if (undoAndroidTxState != null) {
                    delay(6500)
                    undoAndroidTxState = null
                }
            }

            val authorizedAndUnlocked = isAuthorizedState && biometricUnlockedState
            val unauthReason = if (isAuthorizedState && !biometricUnlockedState) {
                "Waiting for biometric authentication to unlock Finance Manager."
            } else if (currentAccountEmailState != null) {
                "Signed in as ${currentAccountEmailState}.\n\nOnly ${GoogleAuthManager.AUTHORIZED_EMAIL} can access financial data."
            } else {
                "You are not signed in.\n\nPlease sign in with ${GoogleAuthManager.AUTHORIZED_EMAIL} to view or edit your financial data."
            }
            val unauthBtn = if (isAuthorizedState && !biometricUnlockedState) {
                "Unlock"
            } else if (currentAccountEmailState != null) {
                "Switch to ${GoogleAuthManager.AUTHORIZED_EMAIL}"
            } else {
                "Sign in with ${GoogleAuthManager.AUTHORIZED_EMAIL}"
            }

            val pendingUndo = undoAndroidTxState
            val undoUiTx = remember(pendingUndo) {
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
                        syncState = tx.syncState
                    )
                }
            }

            FinMngrApp(
                snapshot = snapshot,
                actions = uiActions,
                darkTheme = darkThemeState,
                privacyMasked = privacyMaskedState,
                isSyncing = isSyncingState,
                toastMessage = toastMessageState,
                toastIsError = toastIsErrorState,
                authLabel = authLabelState,
                isAuthorized = authorizedAndUnlocked,
                unauthorizedTitle = if (isAuthorizedState && !biometricUnlockedState) "Biometric Lock" else "You are not authorized",
                unauthorizedReason = unauthReason,
                unauthorizedButtonText = unauthBtn,
                onUnauthorizedAction = {
                    if (isAuthorizedState && !biometricUnlockedState) {
                        BiometricLockHelper.authenticateIfAvailable(
                            this@MainActivity,
                            { biometricUnlockedState = true },
                            ::finish
                        )
                    } else if (authManager.isCredentialManagerConfigured()) {
                        if (authManager.isSignedIn) {
                            authManager.switchAccount(this@MainActivity)
                        } else {
                            authManager.signInWithCredentialManager(this@MainActivity) { res ->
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
                activeTab = activeTabState,
                onSelectTab = { activeTabState = it },
                externalOpenAddTxTrigger = addTxTriggerState,
                externalOpenAddMfTrigger = addMfTriggerState,
                undoDeletedTx = undoUiTx,
                onUndoDeleteTx = {
                    val txToRestore = undoAndroidTxState ?: return@FinMngrApp
                    undoAndroidTxState = null
                    txToRestore.id = 0L
                    txToRestore.syncId = ""
                    repository.addTransaction(txToRestore, object : FinanceRepository.DataCallback {
                        override fun onLoaded(db: FinanceDatabase?) {
                            queueVersionState += 1L
                            BudgetWidgetProvider.requestWidgetUpdate(this@MainActivity)
                            showInAppToast("Restored ${txToRestore.subCategory.ifBlank { txToRestore.type }}", FinMngrToast.Type.SUCCESS)
                        }

                        override fun onError(error: String?) {
                            showInAppToast(error ?: "Restore failed", FinMngrToast.Type.ERROR)
                        }
                    })
                },
                onDismissUndo = { undoAndroidTxState = null }
            )

            if (showAccountModalState) {
                AlertDialog(
                    onDismissRequest = { showAccountModalState = false },
                    containerColor = if (darkThemeState) Color(0xFF0B0F17) else Color(0xFFFAFBFD),
                    title = {
                        Text(
                            currentAccountNameState ?: "Google Account",
                            color = if (darkThemeState) Color(0xFFECF0F8) else Color(0xFF1E293B),
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                currentAccountEmailState ?: "Not signed in",
                                color = if (darkThemeState) Color(0xFF99A6C4) else Color(0xFF546278),
                                fontSize = 13.sp
                            )
                            Text(
                                if (isAuthorizedState) "Authorized • Google Sheets Sync Enabled" else "Unauthorized account",
                                color = if (isAuthorizedState) Color(0xFF4CC9A4) else Color(0xFFE57A8C),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    },
                    confirmButton = {
                        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    showAccountModalState = false
                                    if (authManager.isCredentialManagerConfigured()) {
                                        authManager.switchAccount(this@MainActivity)
                                    } else {
                                        authManager.signOutAndPrepareSignIn { signInLauncher.launch(it) }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22D3EE))
                            ) {
                                Text("Switch Account", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                OutlinedButton(
                                    onClick = {
                                        showAccountModalState = false
                                        authManager.signOut {
                                            showInAppToast("Signed out of Google", FinMngrToast.Type.INFO)
                                        }
                                    }
                                ) {
                                    Text("Sign Out", color = Color(0xFFE57A8C))
                                }
                                TextButton(onClick = { showAccountModalState = false }) {
                                    Text("Close")
                                }
                            }
                        }
                    }
                )
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                repository.databaseVersionFlow.collect { ver ->
                    val db = repository.database
                    if (!isFinishing && !isDestroyed && db != null) {
                        dbState = db
                        dbVersionState = ver
                        queueVersionState += 1L
                        lifecycleScope.launch(Dispatchers.IO) {
                            ReminderNotificationManager.checkAndSendReminders(this@MainActivity, db)
                        }
                    }
                }
            }
        }

        repository.addSyncStatusListener(object : FinanceRepository.SyncStatusListener {
            override fun onSyncStarted(message: String?) {
                runOnUiThread {
                    isSyncingState = true
                    if (!message.isNullOrBlank()) showInAppToast(message, FinMngrToast.Type.UPDATING)
                }
            }

            override fun onSyncFinished(message: String?, isError: Boolean) {
                runOnUiThread {
                    isSyncingState = false
                    queueVersionState += 1L
                    if (!message.isNullOrBlank()) {
                        showInAppToast(message, if (isError) FinMngrToast.Type.ERROR else FinMngrToast.Type.SUCCESS)
                    }
                }
            }
        })

        ReminderNotificationManager.createNotificationChannel(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        applyAuthorizationState()
        intent?.let {
            authManager.handleDeepLink(it)
            dispatchPendingShortcut(it.action)
        }
    }

    private fun updateSystemBarAppearance() {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = !darkThemeState
        controller.isAppearanceLightNavigationBars = !darkThemeState
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("saved_tab_ordinal", activeTabState.ordinal)
        outState.putBoolean("biometric_unlocked", biometricUnlockedState)
    }

    override fun onStart() {
        super.onStart()
        authManager.addListener(this)
        applyAuthorizationState()
    }

    override fun onStop() {
        super.onStop()
        authManager.removeListener(this)
        stopAutoSync()
    }

    override fun onResume() {
        super.onResume()
        if (authManager.isAuthorized) {
            if (repository.refreshLocalClockIfNeeded() || dbState == null) {
                repository.database?.let {
                    dbState = it
                    dbVersionState = repository.databaseVersion
                }
            }
            startAutoSync()
        }
    }

    override fun onPause() {
        super.onPause()
        stopAutoSync()
        if (authManager.isAuthorized) {
            BackgroundSyncManager.scheduleNextSync(this)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAutoSync()
        if (instance === this) instance = null
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        authManager.handleDeepLink(intent)
        dispatchPendingShortcut(intent.action)
    }

    override fun onAuthStateChanged(account: GoogleSignInAccount?) {
        val resolvedEmail = account?.email ?: authManager.currentEmail
        val resolvedName = account?.displayName ?: authManager.currentDisplayName
        currentAccountEmailState = resolvedEmail
        currentAccountNameState = resolvedName
        authLabelState = if (resolvedEmail != null || resolvedName != null) {
            when {
                !resolvedName.isNullOrBlank() -> resolvedName.trim().substringBefore(" ")
                !resolvedEmail.isNullOrBlank() -> resolvedEmail.substringBefore("@")
                else -> "Active"
            }
        } else {
            "Sign In"
        }
        applyAuthorizationState()
    }

    private fun applyAuthorizationState() {
        val authorized = authManager.isAuthorized
        isAuthorizedState = authorized
        if (authorized) {
            dbState = repository.database
            dbVersionState = repository.databaseVersion
            startAutoSync()
            BackgroundSyncManager.scheduleNextSync(this)
            if (!launchSyncTriggered) {
                launchSyncTriggered = true
                performAutoSync(force = false)
            }
        } else {
            stopAutoSync()
            BackgroundSyncManager.cancelSync(this)
        }
    }

    private fun performAutoSync(force: Boolean) {
        if (!authManager.isAuthorized || isSyncingState || isFinishing || isDestroyed) return
        isSyncingState = true
        repository.syncWithGoogleSheets(force, object : FinanceRepository.DataCallback {
            override fun onLoaded(db: FinanceDatabase?) {
                isSyncingState = false
                if (!isFinishing && !isDestroyed && db != null) {
                    dbState = db
                    dbVersionState = repository.databaseVersion
                    queueVersionState += 1L
                }
            }

            override fun onError(error: String?) {
                isSyncingState = false
                Log.w("MainActivity", "Auto-resync error: $error")
            }
        })
    }

    private fun startAutoSync() {
        autoSyncHandler.removeCallbacks(autoSyncRunnable)
        if (authManager.isAuthorized) {
            autoSyncHandler.postDelayed(autoSyncRunnable, AUTO_SYNC_INTERVAL_MS)
        }
    }

    private fun stopAutoSync() {
        autoSyncHandler.removeCallbacks(autoSyncRunnable)
    }

    private fun dispatchPendingShortcut(action: String?) {
        if (!authManager.isAuthorized || !biometricUnlockedState || action.isNullOrBlank()) return
        when (action) {
            ACTION_ADD_TX -> addTxTriggerState += 1
            ACTION_ADD_MF -> addMfTriggerState += 1
            ACTION_OPEN_LEDGER -> activeTabState = FinMngrTab.LEDGER
        }
    }

    fun showInAppToast(message: String, type: FinMngrToast.Type) {
        runOnUiThread {
            if (!isFinishing && !isDestroyed) {
                toastIsErrorState = (type == FinMngrToast.Type.ERROR)
                toastMessageState = message
            }
        }
    }

    companion object {
        private const val AUTO_SYNC_INTERVAL_MS = 10 * 60 * 1000L
        const val ACTION_ADD_TX = "com.samiy.financemanager.ACTION_ADD_TX"
        const val ACTION_ADD_MF = "com.samiy.financemanager.ACTION_ADD_MF"
        const val ACTION_OPEN_LEDGER = "com.samiy.financemanager.ACTION_OPEN_LEDGER"

        @Volatile
        private var instance: MainActivity? = null

        @JvmStatic
        fun getInstance(): MainActivity? = instance
    }
}
