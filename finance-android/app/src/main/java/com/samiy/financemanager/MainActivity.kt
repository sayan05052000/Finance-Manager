package com.samiy.financemanager

import android.Manifest
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentTransaction
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.samiy.financemanager.auth.BiometricLockHelper
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.local.OfflineSyncBridge
import com.samiy.financemanager.data.model.CurrentCycle
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.databinding.ActivityMainBinding
import com.samiy.financemanager.ui.dialog.AddMutualFundTransactionBottomSheet
import com.samiy.financemanager.ui.dialog.AddTransactionBottomSheet
import com.samiy.financemanager.ui.dialog.FinMngrDialog
import com.samiy.financemanager.widget.BudgetWidgetProvider
import com.samiy.financemanager.ui.fragment.AccountsFragment
import com.samiy.financemanager.ui.fragment.CycleFragment
import com.samiy.financemanager.ui.fragment.HoldingsFragment
import com.samiy.financemanager.ui.fragment.LedgerFragment
import com.samiy.financemanager.ui.fragment.OverviewFragment
import com.samiy.financemanager.util.BackgroundSyncManager
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.HapticHelper
import com.samiy.financemanager.util.KeyboardHelper
import com.samiy.financemanager.util.ReminderNotificationManager
import com.samiy.financemanager.util.ThemeManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@AndroidEntryPoint
class MainActivity : AppCompatActivity(), GoogleAuthManager.AuthListener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var authManager: GoogleAuthManager
    private lateinit var repository: FinanceRepository

    private var biometricUnlockedThisSession = false
    private var refreshAnimator: ObjectAnimator? = null
    private val toastHandler = Handler(Looper.getMainLooper())
    private var hideToastRunnable: Runnable? = null

    private var currentFragment: Fragment? = null
    private var currentTabId = R.id.nav_overview
    private var pendingShortcutAction: String? = null
    private val overviewFragment = OverviewFragment()
    private val cycleFragment = CycleFragment()
    private val holdingsFragment = HoldingsFragment()
    private val ledgerFragment = LedgerFragment()
    private val accountsFragment = AccountsFragment()

    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    private val autoSyncHandler = Handler(Looper.getMainLooper())
    private var isSyncing = false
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
    ) { /* Permission granted or declined; notifications fail gracefully */ }

    private val autoSyncRunnable: Runnable = object : Runnable {
        override fun run() {
            performAutoSync()
            autoSyncHandler.postDelayed(this, AUTO_SYNC_INTERVAL_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applyTheme(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyEdgeToEdgeInsets()

        repository = FinanceRepository.getInstance(this)
        authManager = GoogleAuthManager.getInstance(this)
        instance = this

        if (savedInstanceState != null) {
            currentTabId = savedInstanceState.getInt("saved_tab_id", R.id.nav_overview)
            biometricUnlockedThisSession = savedInstanceState.getBoolean("biometric_unlocked", false)
        }

        if (!biometricUnlockedThisSession && authManager.isAuthorized) {
            binding.fragmentContainer.visibility = View.INVISIBLE
            BiometricLockHelper.authenticateIfAvailable(
                this,
                {
                    biometricUnlockedThisSession = true
                    binding.fragmentContainer.visibility = View.VISIBLE
                    dispatchPendingShortcut()
                },
                ::finish
            )
        } else {
            biometricUnlockedThisSession = true
        }

        setupHeader()
        setupNavigation()
        setupAuth()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                repository.databaseFlow.collect { db ->
                    if (!isFinishing && !isDestroyed && db != null) {
                        updateHeaderInfo()
                        ReminderNotificationManager.checkAndSendReminders(this@MainActivity, db)
                    }
                }
            }
        }

        repository.addSyncStatusListener(object : FinanceRepository.SyncStatusListener {
            override fun onSyncStarted(message: String?) {
                showGlobalSyncing(message)
            }

            override fun onSyncFinished(message: String?, isError: Boolean) {
                hideGlobalSyncing(message, isError)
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
            pendingShortcutAction = it.action
            dispatchPendingShortcut()
        }
    }

    private fun applyEdgeToEdgeInsets() {
        val header = binding.headerLayout
        val nav = binding.bottomNavigation
        val unauthorized = binding.layoutUnauthorized

        val headerTop = header.paddingTop
        val headerStart = header.paddingStart
        val headerEnd = header.paddingEnd
        val headerBottom = header.paddingBottom

        val navStart = nav.paddingStart
        val navTop = nav.paddingTop
        val navEnd = nav.paddingEnd
        val navBottom = nav.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, windowInsets ->
            val bars = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            header.setPaddingRelative(headerStart + bars.left, headerTop + bars.top, headerEnd + bars.right, headerBottom)
            nav.setPaddingRelative(navStart + bars.left, navTop, navEnd + bars.right, navBottom + bars.bottom)
            unauthorized.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            windowInsets
        }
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
            if (repository.refreshLocalClockIfNeeded()) {
                notifyActiveFragment()
            }
            updateHeaderInfo()
            startAutoSync()
        }
        if (ThemeManager.hasPendingThemeToast()) {
            val isLight = ThemeManager.consumePendingThemeToast()
            FinMngrToast.showInfo(this, if (isLight) "☀️ Switched to Pastel Light Theme" else "🌙 Switched to Pastel Dark Theme")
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
        if (instance === this) {
            instance = null
        }
    }

    private fun performAutoSync() {
        if (!authManager.isAuthorized) {
            stopAutoSync()
            return
        }
        if (isSyncing || isFinishing || isDestroyed) return
        isSyncing = true
        repository.syncWithGoogleSheets(object : FinanceRepository.DataCallback {
            override fun onLoaded(db: FinanceDatabase?) {
                isSyncing = false
                if (!isFinishing && !isDestroyed) {
                    binding.btnRefresh.animate().rotationBy(360f).setDuration(600).start()
                    updateHeaderInfo()
                    notifyActiveFragment()
                }
            }

            override fun onError(error: String?) {
                isSyncing = false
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        authManager.handleDeepLink(intent)
        pendingShortcutAction = intent.action
        dispatchPendingShortcut()
    }

    private fun setupHeader() {
        binding.tvHeaderAppVersion.text = "v${BuildConfig.VERSION_NAME}"
        updatePrivacyToggleIcon()
        updateHeaderInfo()

        binding.btnPrivacyToggle.setOnClickListener { view ->
            HapticHelper.tick(view)
            val hidden = ThemeManager.togglePrivacyMode(this)
            updatePrivacyToggleIcon()
            updateHeaderInfo()
            notifyActiveFragment()
            BudgetWidgetProvider.requestWidgetUpdate(this)
            FinMngrToast.showInfo(
                this,
                if (hidden) "Privacy Mode ON — Balances hidden" else "Privacy Mode OFF — Balances visible"
            )
        }

        binding.btnThemeToggle.setOnClickListener { view ->
            HapticHelper.tick(view)
            binding.btnThemeToggle.animate().rotationBy(360f).setDuration(300).start()
            ThemeManager.toggleTheme(this)
            recreate()
        }

        binding.btnRefresh.setOnClickListener { view ->
            HapticHelper.tick(view)
            if (!authManager.isAuthorized) {
                FinMngrToast.showError(this, "You are not authorized")
                return@setOnClickListener
            }
            startAutoSync()
            repository.syncWithGoogleSheets(true, object : FinanceRepository.DataCallback {
                override fun onLoaded(db: FinanceDatabase?) {
                    updateHeaderInfo()
                    notifyActiveFragment()
                }

                override fun onError(error: String?) {}
            })
        }
    }

    private fun updatePrivacyToggleIcon() {
        val hidden = ThemeManager.isPrivacyMode(this)
        binding.btnPrivacyToggle.setImageResource(
            if (hidden) R.drawable.ic_privacy_eye_off else R.drawable.ic_privacy_eye
        )
        binding.btnPrivacyToggle.contentDescription =
            if (hidden) "Show Balances" else "Hide Balances"
    }

    fun updateHeaderInfo() {
        if (!authManager.isAuthorized) {
            binding.tvHeaderNetWorth.text = "Protected"
            binding.tvHeaderCycle.text = "Access Restricted"
            return
        }

        val db = repository.database
        if (db != null) {
            binding.tvHeaderNetWorth.text = formatCurrency(db.estimatedNetWorth)

            val cycle = db.currentCycle ?: CurrentCycle()
            val pendingCount = OfflineSyncBridge.getPendingCount(this)
            val pendingSuffix = if (pendingCount > 0) " • ⬆$pendingCount" else ""
            val compactMonth = cycle.cycleMonth.orEmpty().trim().let { full ->
                val spaceIdx = full.indexOf(' ')
                if (spaceIdx > 3) "${full.substring(0, 3)}${full.substring(spaceIdx)}" else full
            }
            binding.tvHeaderCycle.text = "⏳ $compactMonth • ${cycle.daysLeft}d$pendingSuffix"
            binding.tvHeaderCycle.setOnClickListener {
                if (OfflineSyncBridge.getPendingCount(this) > 0) {
                    FinMngrDialog.showQueueInspector(
                        this,
                        {
                            startAutoSync()
                            repository.syncWithGoogleSheets(true, object : FinanceRepository.DataCallback {
                                override fun onLoaded(updatedDb: FinanceDatabase?) {
                                    updateHeaderInfo()
                                    notifyActiveFragment()
                                }

                                override fun onError(error: String?) {}
                            })
                        },
                        {
                            updateHeaderInfo()
                            if (OfflineSyncBridge.getPendingCount(this) == 0) {
                                FinMngrToast.showInfo(this, "Queue cleared — tap Sync to refresh sheet state")
                            }
                        }
                    )
                }
            }

            try {
                binding.bottomNavigation.removeBadge(R.id.nav_cycle)
                binding.bottomNavigation.removeBadge(R.id.nav_holdings)
            } catch (_: Exception) {}
        }
    }

    private fun setupNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            if (!authManager.isAuthorized) {
                Toast.makeText(this, "You are not authorized", Toast.LENGTH_SHORT).show()
                return@setOnItemSelectedListener false
            }
            HapticHelper.tick(binding.bottomNavigation)
            val id = item.itemId
            currentTabId = id
            when (id) {
                R.id.nav_overview -> { switchTab(overviewFragment); true }
                R.id.nav_cycle -> { switchTab(cycleFragment); true }
                R.id.nav_holdings -> { switchTab(holdingsFragment); true }
                R.id.nav_ledger -> { switchTab(ledgerFragment); true }
                R.id.nav_accounts -> { switchTab(accountsFragment); true }
                else -> false
            }
        }
        binding.bottomNavigation.setOnItemReselectedListener { item ->
            if (!authManager.isAuthorized) return@setOnItemReselectedListener
            when (item.itemId) {
                R.id.nav_overview -> overviewFragment.scrollToTop()
                R.id.nav_cycle -> cycleFragment.scrollToTop()
                R.id.nav_holdings -> holdingsFragment.scrollToTop()
                R.id.nav_ledger -> ledgerFragment.scrollToTop()
                R.id.nav_accounts -> accountsFragment.scrollToTop()
            }
        }
    }

    private fun switchTab(fragment: Fragment) {
        if (currentFragment === fragment) return
        currentFragment = fragment
        supportFragmentManager.beginTransaction()
            .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
            .replace(R.id.fragmentContainer, fragment)
            .commitAllowingStateLoss()
    }

    private fun dispatchPendingShortcut() {
        val action = pendingShortcutAction ?: return
        if (!authManager.isAuthorized || isFinishing || isDestroyed) return
        when (action) {
            ACTION_ADD_TX -> {
                pendingShortcutAction = null
                selectTabById(R.id.nav_overview)
                AddTransactionBottomSheet().apply {
                    setListener {
                        updateHeaderInfo()
                        notifyActiveFragment()
                    }
                }.show(supportFragmentManager, "ShortcutAddTx")
            }
            ACTION_ADD_MF -> {
                pendingShortcutAction = null
                selectTabById(R.id.nav_holdings)
                AddMutualFundTransactionBottomSheet().apply {
                    setListener {
                        updateHeaderInfo()
                        notifyActiveFragment()
                    }
                }.show(supportFragmentManager, "ShortcutAddMf")
            }
            ACTION_OPEN_LEDGER -> {
                pendingShortcutAction = null
                selectTabById(R.id.nav_ledger)
            }
        }
    }

    fun openLedgerWithFilter(accountName: String?, loanName: String?) {
        ledgerFragment.setInitialFilter(accountName, loanName)
        selectTabById(R.id.nav_ledger)
    }

    private fun selectTabById(tabId: Int) {
        currentTabId = tabId
        val target = when (tabId) {
            R.id.nav_cycle -> cycleFragment
            R.id.nav_holdings -> holdingsFragment
            R.id.nav_ledger -> ledgerFragment
            R.id.nav_accounts -> accountsFragment
            else -> overviewFragment
        }
        switchTab(target)
        if (binding.bottomNavigation.selectedItemId != tabId) {
            binding.bottomNavigation.selectedItemId = tabId
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("saved_tab_id", currentTabId)
        outState.putBoolean("biometric_unlocked", biometricUnlockedThisSession)
    }

    private fun launchSwitchAccount() {
        authManager.signOutAndPrepareSignIn { intent -> signInLauncher.launch(intent) }
    }

    private fun setupAuth() {
        binding.btnUnauthorizedAction.setOnClickListener {
            if (authManager.isSignedIn) {
                launchSwitchAccount()
            } else {
                signInLauncher.launch(authManager.signInIntent)
            }
        }

        binding.btnGoogleAuth.setOnClickListener {
            if (authManager.isSignedIn) {
                val account = authManager.currentAccount
                val name = account?.displayName?.takeIf { it.isNotBlank() } ?: "Google User"
                val email = account?.email ?: ""
                FinMngrDialog.showAccountDialog(
                    this,
                    name,
                    email,
                    authManager.isAuthorized,
                    ::launchSwitchAccount
                ) {
                    authManager.signOut { FinMngrToast.showInfo(this, "Signed out of Google") }
                }
            } else {
                Toast.makeText(this, "Connecting with Google OAuth 2.0...", Toast.LENGTH_SHORT).show()
                signInLauncher.launch(authManager.signInIntent)
            }
        }
    }

    override fun onAuthStateChanged(account: GoogleSignInAccount?) {
        if (account != null) {
            val name = account.displayName
            binding.tvGoogleAuthText.text = when {
                !name.isNullOrBlank() -> name.trim().substringBefore(" ")
                account.email != null -> account.email!!.substringBefore("@")
                else -> "Active"
            }
        } else {
            binding.tvGoogleAuthText.text = "Sign In"
        }
        applyAuthorizationState()
    }

    private fun applyAuthorizationState() {
        val authorized = authManager.isAuthorized
        val account = authManager.currentAccount

        if (authorized) {
            binding.layoutUnauthorized.visibility = View.GONE
            binding.fragmentContainer.visibility = View.VISIBLE
            binding.btnRefresh.isEnabled = true
            binding.btnRefresh.alpha = 1.0f

            for (i in 0 until binding.bottomNavigation.menu.size()) {
                binding.bottomNavigation.menu.getItem(i).isEnabled = true
            }

            updateHeaderInfo()
            if (currentFragment == null) selectTabById(currentTabId) else notifyActiveFragment()

            startAutoSync()
            BackgroundSyncManager.scheduleNextSync(this)
            if (!launchSyncTriggered) {
                launchSyncTriggered = true
                performAutoSync()
            }
        } else {
            stopAutoSync()
            BackgroundSyncManager.cancelSync(this)
            binding.layoutUnauthorized.visibility = View.VISIBLE
            binding.fragmentContainer.visibility = View.GONE
            binding.btnRefresh.isEnabled = false
            binding.btnRefresh.alpha = 0.3f

            for (i in 0 until binding.bottomNavigation.menu.size()) {
                binding.bottomNavigation.menu.getItem(i).isEnabled = false
            }

            binding.tvHeaderNetWorth.text = "Protected"
            binding.tvHeaderCycle.text = "Access Restricted"

            if (account?.email != null) {
                binding.tvUnauthorizedTitle.text = "You are not authorized"
                binding.tvUnauthorizedReason.text =
                    "Signed in as ${account.email}.\n\nOnly the authorized Google account (${GoogleAuthManager.AUTHORIZED_EMAIL}) has permission to view or edit this portfolio and financial data."
                binding.btnUnauthorizedAction.text = "Switch to ${GoogleAuthManager.AUTHORIZED_EMAIL}"
            } else {
                binding.tvUnauthorizedTitle.text = "You are not authorized"
                binding.tvUnauthorizedReason.text =
                    "You are not signed in.\n\nPlease sign in with ${GoogleAuthManager.AUTHORIZED_EMAIL} to view or edit your financial data."
                binding.btnUnauthorizedAction.text = "Sign in with ${GoogleAuthManager.AUTHORIZED_EMAIL}"
            }
        }
    }

    fun showGlobalSyncing(message: String?) {
        runOnUiThread {
            if (isFinishing || isDestroyed) return@runOnUiThread
            binding.progressBarGlobalSync.visibility = View.VISIBLE
            val anim = refreshAnimator ?: ObjectAnimator.ofFloat(binding.btnRefresh, "rotation", 0f, 360f).apply {
                duration = 900
                repeatCount = ValueAnimator.INFINITE
                interpolator = LinearInterpolator()
            }.also { refreshAnimator = it }
            if (!anim.isRunning) anim.start()
            if (!message.isNullOrBlank()) {
                showInAppToast(message, FinMngrToast.Type.UPDATING)
            }
        }
    }

    fun hideGlobalSyncing(message: String?, isError: Boolean) {
        runOnUiThread {
            if (isFinishing || isDestroyed) return@runOnUiThread
            binding.progressBarGlobalSync.visibility = View.GONE
            refreshAnimator?.takeIf { it.isRunning }?.cancel()
            binding.btnRefresh.rotation = 0f
            if (!message.isNullOrBlank()) {
                showInAppToast(message, if (isError) FinMngrToast.Type.ERROR else FinMngrToast.Type.SUCCESS)
            }
        }
    }

    fun showInAppToast(message: String, type: FinMngrToast.Type) {
        runOnUiThread {
            if (isFinishing || isDestroyed) return@runOnUiThread
            hideToastRunnable?.let { toastHandler.removeCallbacks(it) }

            binding.tvToastMessage.text = message
            when (type) {
                FinMngrToast.Type.UPDATING -> {
                    binding.pbToastSpinner.visibility = View.VISIBLE
                    binding.ivToastIcon.visibility = View.GONE
                    binding.tvToastMessage.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
                }
                FinMngrToast.Type.SUCCESS -> {
                    binding.pbToastSpinner.visibility = View.GONE
                    binding.ivToastIcon.visibility = View.VISIBLE
                    binding.ivToastIcon.setImageResource(R.drawable.ic_finmngr_piggy)
                    binding.tvToastMessage.setTextColor(ContextCompat.getColor(this, R.color.green_mint))
                }
                FinMngrToast.Type.ERROR -> {
                    binding.pbToastSpinner.visibility = View.GONE
                    binding.ivToastIcon.visibility = View.VISIBLE
                    binding.ivToastIcon.setImageResource(R.drawable.ic_finmngr_piggy)
                    binding.tvToastMessage.setTextColor(ContextCompat.getColor(this, R.color.red_rose))
                }
                else -> {
                    binding.pbToastSpinner.visibility = View.GONE
                    binding.ivToastIcon.visibility = View.VISIBLE
                    binding.ivToastIcon.setImageResource(R.drawable.ic_finmngr_piggy)
                    binding.tvToastMessage.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
                }
            }

            val toastView = binding.layoutInAppToast
            if (toastView.visibility != View.VISIBLE) {
                toastView.alpha = 0f
                toastView.translationY = 20f
                toastView.visibility = View.VISIBLE
                toastView.animate().alpha(1f).translationY(0f).setDuration(220).start()
            }

            if (type != FinMngrToast.Type.UPDATING) {
                hideToastRunnable = Runnable {
                    if (!isFinishing && !isDestroyed) {
                        toastView.animate().alpha(0f).translationY(20f).setDuration(220)
                            .withEndAction { toastView.visibility = View.GONE }
                            .start()
                    }
                }.also { toastHandler.postDelayed(it, 3200) }
            }
        }
    }

    fun notifyActiveFragment() {
        val frag = currentFragment
        if (!authManager.isAuthorized || frag == null || !frag.isAdded) return
        when (frag) {
            is OverviewFragment -> frag.populateUI()
            is HoldingsFragment -> frag.populateUI()
            is LedgerFragment -> frag.populateUI()
            is CycleFragment -> frag.populateUI()
            is AccountsFragment -> frag.populateUI()
        }
    }

    private fun formatCurrency(amount: Double): String =
        ThemeManager.formatInr(this, amount, currencyFormat)

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.action == MotionEvent.ACTION_DOWN) {
            val v = currentFocus
            if (v is EditText) {
                val outRect = Rect()
                v.getGlobalVisibleRect(outRect)
                if (!outRect.contains(ev.rawX.toInt(), ev.rawY.toInt())) {
                    v.clearFocus()
                    KeyboardHelper.hideKeyboard(v)
                }
            }
        }
        return super.dispatchTouchEvent(ev)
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
