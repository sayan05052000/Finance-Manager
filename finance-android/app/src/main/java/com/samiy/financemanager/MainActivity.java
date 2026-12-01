package com.samiy.financemanager;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.samiy.financemanager.auth.BiometricLockHelper;
import com.samiy.financemanager.auth.GoogleAuthManager;
import dagger.hilt.android.AndroidEntryPoint;
import com.samiy.financemanager.data.FinanceRepository;
import com.samiy.financemanager.data.model.CurrentCycle;
import com.samiy.financemanager.data.model.FinanceDatabase;
import com.samiy.financemanager.ui.dialog.AddMutualFundTransactionBottomSheet;
import com.samiy.financemanager.ui.dialog.AddTransactionBottomSheet;
import com.samiy.financemanager.ui.fragment.AccountsFragment;
import com.samiy.financemanager.ui.fragment.CycleFragment;
import com.samiy.financemanager.ui.fragment.HoldingsFragment;
import com.samiy.financemanager.ui.fragment.LedgerFragment;
import com.samiy.financemanager.ui.fragment.OverviewFragment;

import java.text.NumberFormat;
import java.util.Locale;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity implements GoogleAuthManager.AuthListener {
    private boolean biometricUnlockedThisSession = false;
    private static MainActivity instance;
    private TextView tvHeaderNetWorth, tvHeaderCycle, tvGoogleAuthText;
    private ImageButton btnRefresh, btnThemeToggle;
    private View btnGoogleAuth;
    private BottomNavigationView bottomNav;
    private FrameLayout fragmentContainer;

    // Global Syncing HUD & In-App Toast
    private android.widget.ProgressBar progressBarGlobalSync;
    private android.view.View layoutInAppToast;
    private android.widget.ProgressBar pbToastSpinner;
    private android.widget.ImageView ivToastIcon;
    private android.widget.TextView tvToastMessage;
    private android.animation.ObjectAnimator refreshAnimator;
    private final Handler toastHandler = new Handler(Looper.getMainLooper());
    private Runnable hideToastRunnable;

    public static MainActivity getInstance() {
        return instance;
    }

    // Unauthorized Overlay Views
    private View layoutUnauthorized;
    private TextView tvUnauthorizedTitle, tvUnauthorizedReason;
    private MaterialButton btnUnauthorizedAction;

    private GoogleAuthManager authManager;
    private FinanceRepository repository;

    private Fragment currentFragment;
    private int currentTabId = R.id.nav_overview;
    private OverviewFragment overviewFragment;
    private CycleFragment cycleFragment;
    private HoldingsFragment holdingsFragment;
    private LedgerFragment ledgerFragment;
    private AccountsFragment accountsFragment;

    private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));

    private final Handler autoSyncHandler = new Handler(Looper.getMainLooper());
    private static final long AUTO_SYNC_INTERVAL_MS = 10 * 60 * 1000L; // 10 minutes auto-resync (600,000 ms)
    private boolean isSyncing = false;
    private boolean launchSyncTriggered = false;

    private final Runnable autoSyncRunnable = new Runnable() {
        @Override
        public void run() {
            performAutoSync();
            autoSyncHandler.postDelayed(this, AUTO_SYNC_INTERVAL_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        com.samiy.financemanager.util.ThemeManager.applyTheme(this);
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        applyEdgeToEdgeInsets();

        repository = FinanceRepository.getInstance(this);
        authManager = GoogleAuthManager.getInstance(this);

        tvHeaderNetWorth = findViewById(R.id.tvHeaderNetWorth);
        tvHeaderCycle = findViewById(R.id.tvHeaderCycle);
        tvGoogleAuthText = findViewById(R.id.tvGoogleAuthText);

        TextView tvHeaderAppVersion = findViewById(R.id.tvHeaderAppVersion);
        if (tvHeaderAppVersion != null) {
            try {
                String ver = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
                tvHeaderAppVersion.setText("v" + ver);
            } catch (Exception ignored) {
                tvHeaderAppVersion.setText("v3.5");
            }
        }
        btnRefresh = findViewById(R.id.btnRefresh);
        btnThemeToggle = findViewById(R.id.btnThemeToggle);
        instance = this;
        btnGoogleAuth = findViewById(R.id.btnGoogleAuth);
        bottomNav = findViewById(R.id.bottomNavigation);
        fragmentContainer = findViewById(R.id.fragmentContainer);

        progressBarGlobalSync = findViewById(R.id.progressBarGlobalSync);
        layoutInAppToast = findViewById(R.id.layoutInAppToast);
        pbToastSpinner = findViewById(R.id.pbToastSpinner);
        ivToastIcon = findViewById(R.id.ivToastIcon);
        tvToastMessage = findViewById(R.id.tvToastMessage);

        layoutUnauthorized = findViewById(R.id.layoutUnauthorized);
        tvUnauthorizedTitle = findViewById(R.id.tvUnauthorizedTitle);
        tvUnauthorizedReason = findViewById(R.id.tvUnauthorizedReason);
        btnUnauthorizedAction = findViewById(R.id.btnUnauthorizedAction);

        if (savedInstanceState != null) {
            currentTabId = savedInstanceState.getInt("saved_tab_id", R.id.nav_overview);
            biometricUnlockedThisSession = savedInstanceState.getBoolean("biometric_unlocked", false);
        }

        if (!biometricUnlockedThisSession && authManager.isAuthorized()) {
            fragmentContainer.setVisibility(View.INVISIBLE);
            BiometricLockHelper.authenticateIfAvailable(
                    this,
                    () -> {
                        biometricUnlockedThisSession = true;
                        fragmentContainer.setVisibility(View.VISIBLE);
                    },
                    this::finish
            );
        } else {
            biometricUnlockedThisSession = true;
        }

        overviewFragment = new OverviewFragment();
        cycleFragment = new CycleFragment();
        holdingsFragment = new HoldingsFragment();
        ledgerFragment = new LedgerFragment();
        accountsFragment = new AccountsFragment();

        setupHeader();
        setupNavigation();
        setupAuth();

        repository.addSyncListener(db -> {
            if (!isFinishing() && !isDestroyed()) {
                updateHeaderInfo();
                notifyActiveFragment();
                com.samiy.financemanager.util.ReminderNotificationManager.checkAndSendReminders(this, db);
            }
        });

        repository.addSyncStatusListener(new FinanceRepository.SyncStatusListener() {
            @Override
            public void onSyncStarted(String message) {
                showGlobalSyncing(message);
            }

            @Override
            public void onSyncFinished(String message, boolean isError) {
                hideGlobalSyncing(message, isError);
            }
        });

        com.samiy.financemanager.util.ReminderNotificationManager.createNotificationChannel(this);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        // Apply initial authorization state
        applyAuthorizationState();

        // Check deep link if launched via OAuth redirect
        if (getIntent() != null) {
            authManager.handleDeepLink(getIntent());
        }
    }

    private void applyEdgeToEdgeInsets() {
        final View header = findViewById(R.id.headerLayout);
        final View nav = findViewById(R.id.bottomNavigation);
        final View unauthorized = findViewById(R.id.layoutUnauthorized);
        if (header == null && nav == null) return;

        final int headerTop = header != null ? header.getPaddingTop() : 0;
        final int headerStart = header != null ? header.getPaddingStart() : 0;
        final int headerEnd = header != null ? header.getPaddingEnd() : 0;
        final int headerBottom = header != null ? header.getPaddingBottom() : 0;

        final int navStart = nav != null ? nav.getPaddingStart() : 0;
        final int navTop = nav != null ? nav.getPaddingTop() : 0;
        final int navEnd = nav != null ? nav.getPaddingEnd() : 0;
        final int navBottom = nav != null ? nav.getPaddingBottom() : 0;

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(android.R.id.content),
                (v, windowInsets) -> {
                    androidx.core.graphics.Insets bars = windowInsets.getInsets(
                            androidx.core.view.WindowInsetsCompat.Type.systemBars()
                                    | androidx.core.view.WindowInsetsCompat.Type.displayCutout()
                    );
                    if (header != null) {
                        header.setPaddingRelative(headerStart + bars.left, headerTop + bars.top, headerEnd + bars.right, headerBottom);
                    }
                    if (nav != null) {
                        nav.setPaddingRelative(navStart + bars.left, navTop, navEnd + bars.right, navBottom + bars.bottom);
                    }
                    if (unauthorized != null) {
                        unauthorized.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                    }
                    return windowInsets;
                }
        );
    }

    @Override
    protected void onStart() {
        super.onStart();
        authManager.addListener(this);
        applyAuthorizationState();
    }

    @Override
    protected void onStop() {
        super.onStop();
        authManager.removeListener(this);
        stopAutoSync();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (authManager.isAuthorized()) {
            repository.refreshLocalClockIfNeeded();
            updateHeaderInfo();
            notifyActiveFragment();
            startAutoSync();
        }
        if (com.samiy.financemanager.util.ThemeManager.hasPendingThemeToast()) {
            boolean isLight = com.samiy.financemanager.util.ThemeManager.consumePendingThemeToast();
            com.samiy.financemanager.util.FinMngrToast.showInfo(this, isLight ? "☀️ Switched to Pastel Light Theme" : "🌙 Switched to Pastel Dark Theme");
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopAutoSync();
        if (authManager != null && authManager.isAuthorized()) {
            com.samiy.financemanager.util.BackgroundSyncManager.scheduleNextSync(this);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopAutoSync();
    }

    private void performAutoSync() {
        if (!authManager.isAuthorized()) {
            stopAutoSync();
            return;
        }
        if (isSyncing || isFinishing() || isDestroyed()) return;
        isSyncing = true;
        repository.syncWithGoogleSheets(new FinanceRepository.DataCallback() {
            @Override
            public void onLoaded(FinanceDatabase db) {
                isSyncing = false;
                if (!isFinishing() && !isDestroyed()) {
                    if (btnRefresh != null) {
                        btnRefresh.animate().rotationBy(360f).setDuration(600).start();
                    }
                    updateHeaderInfo();
                    notifyActiveFragment();
                }
            }

            @Override
            public void onError(String error) {
                isSyncing = false;
                Log.w("MainActivity", "Auto-resync error: " + error);
            }
        });
    }

    private void startAutoSync() {
        autoSyncHandler.removeCallbacks(autoSyncRunnable);
        if (authManager.isAuthorized()) {
            autoSyncHandler.postDelayed(autoSyncRunnable, AUTO_SYNC_INTERVAL_MS);
        }
    }

    private void stopAutoSync() {
        autoSyncHandler.removeCallbacks(autoSyncRunnable);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null) {
            authManager.handleDeepLink(intent);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (authManager.handleActivityResult(requestCode, resultCode, data)) {
            applyAuthorizationState();
        }
    }

    private void setupHeader() {
        TextView tvAppVersion = findViewById(R.id.tvHeaderAppVersion);
        if (tvAppVersion != null) {
            tvAppVersion.setText("v" + BuildConfig.VERSION_NAME);
        }
        updateHeaderInfo();

        if (btnThemeToggle != null) {
            btnThemeToggle.setOnClickListener(v -> {
                btnThemeToggle.animate().rotationBy(360f).setDuration(300).start();
                com.samiy.financemanager.util.ThemeManager.toggleTheme(this);
                recreate();
            });
        }

        btnRefresh.setOnClickListener(v -> {
            if (!authManager.isAuthorized()) {
                com.samiy.financemanager.util.FinMngrToast.showError(this, "You are not authorized");
                return;
            }
            startAutoSync();
            repository.syncWithGoogleSheets(true, new FinanceRepository.DataCallback() {
                @Override
                public void onLoaded(FinanceDatabase db) {
                    updateHeaderInfo();
                    notifyActiveFragment();
                }

                @Override
                public void onError(String error) {
                }
            });
        });
    }

    public void updateHeaderInfo() {
        if (!authManager.isAuthorized()) {
            tvHeaderNetWorth.setText("Protected");
            tvHeaderCycle.setText("Access Restricted");
            return;
        }

        FinanceDatabase db = repository.getDatabase();
        if (db != null) {
            double netWorth = db.getEstimatedNetWorth();
            tvHeaderNetWorth.setText(formatCurrency(netWorth));

            CurrentCycle cycle = db.currentCycle != null ? db.currentCycle : new CurrentCycle();
            int pendingCount = com.samiy.financemanager.data.local.OfflineSyncBridge.getPendingCount(this);
            String pendingSuffix = pendingCount > 0 ? (" • ⬆" + pendingCount + " queued") : "";
            tvHeaderCycle.setText("⏳ " + cycle.cycleMonth + " • " + cycle.daysLeft + "d" + pendingSuffix);
            tvHeaderCycle.setOnClickListener(view -> {
                if (com.samiy.financemanager.data.local.OfflineSyncBridge.getPendingCount(this) > 0) {
                    com.samiy.financemanager.ui.dialog.FinMngrDialog.showQueueInspector(
                            this,
                            () -> {
                                startAutoSync();
                                repository.syncWithGoogleSheets(true, new FinanceRepository.DataCallback() {
                                    @Override
                                    public void onLoaded(FinanceDatabase updatedDb) {
                                        updateHeaderInfo();
                                        notifyActiveFragment();
                                    }

                                    @Override
                                    public void onError(String error) {}
                                });
                            },
                            () -> {
                                updateHeaderInfo();
                                if (com.samiy.financemanager.data.local.OfflineSyncBridge.getPendingCount(this) == 0) {
                                    com.samiy.financemanager.util.FinMngrToast.showInfo(this, "Queue cleared — tap Sync to refresh sheet state");
                                }
                            }
                    );
                }
            });

            // Clear bottom nav badges to prevent numbers from overflowing icons
            try {
                bottomNav.removeBadge(R.id.nav_cycle);
                bottomNav.removeBadge(R.id.nav_holdings);
            } catch (Exception ignored) {}
        }
    }

    private void setupNavigation() {
        bottomNav.setOnItemSelectedListener(item -> {
            if (!authManager.isAuthorized()) {
                Toast.makeText(this, "You are not authorized", Toast.LENGTH_SHORT).show();
                return false;
            }
            int id = item.getItemId();
            currentTabId = id;
            if (id == R.id.nav_overview) {
                switchTab(overviewFragment);
                return true;
            } else if (id == R.id.nav_cycle) {
                switchTab(cycleFragment);
                return true;
            } else if (id == R.id.nav_holdings) {
                switchTab(holdingsFragment);
                return true;
            } else if (id == R.id.nav_ledger) {
                switchTab(ledgerFragment);
                return true;
            } else if (id == R.id.nav_accounts) {
                switchTab(accountsFragment);
                return true;
            }
            return false;
        });
    }

    private void switchTab(Fragment fragment) {
        currentFragment = fragment;
        FragmentTransaction ft = getSupportFragmentManager().beginTransaction();
        ft.replace(R.id.fragmentContainer, fragment);
        ft.commitAllowingStateLoss();
    }

    public void openLedgerWithFilter(String accountName, String loanName) {
        if (ledgerFragment != null) {
            ledgerFragment.setInitialFilter(accountName, loanName);
        }
        selectTabById(R.id.nav_ledger);
    }

    private void selectTabById(int tabId) {
        currentTabId = tabId;
        Fragment target;
        if (tabId == R.id.nav_cycle) {
            target = cycleFragment;
        } else if (tabId == R.id.nav_holdings) {
            target = holdingsFragment;
        } else if (tabId == R.id.nav_ledger) {
            target = ledgerFragment;
        } else if (tabId == R.id.nav_accounts) {
            target = accountsFragment;
        } else {
            target = overviewFragment;
        }
        switchTab(target);
        if (bottomNav != null && bottomNav.getSelectedItemId() != tabId) {
            bottomNav.setSelectedItemId(tabId);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("saved_tab_id", currentTabId);
    }



    private void setupAuth() {
        btnUnauthorizedAction.setOnClickListener(v -> {
            if (authManager.isSignedIn()) {
                authManager.switchAccount(this);
            } else {
                authManager.signIn(this);
            }
        });

        btnGoogleAuth.setOnClickListener(v -> {
            if (authManager.isSignedIn()) {
                GoogleSignInAccount account = authManager.getCurrentAccount();
                String name = account != null && account.getDisplayName() != null ? account.getDisplayName() : "Google User";
                String email = account != null && account.getEmail() != null ? account.getEmail() : "";
                boolean authorized = authManager.isAuthorized();

                com.samiy.financemanager.ui.dialog.FinMngrDialog.showAccountDialog(this, name, email, authorized,
                        () -> authManager.switchAccount(this),
                        () -> authManager.signOut(() -> com.samiy.financemanager.util.FinMngrToast.showInfo(this, "Signed out of Google")));
            } else {
                Toast.makeText(this, "Connecting with Google OAuth 2.0...", Toast.LENGTH_SHORT).show();
                authManager.signIn(this);
            }
        });
    }

    @Override
    public void onAuthStateChanged(GoogleSignInAccount account) {
        if (account != null) {
            String name = account.getDisplayName();
            if (name != null && !name.trim().isEmpty()) {
                String firstWord = name.split(" ")[0];
                tvGoogleAuthText.setText(firstWord);
            } else if (account.getEmail() != null) {
                tvGoogleAuthText.setText(account.getEmail().split("@")[0]);
            } else {
                tvGoogleAuthText.setText("Active");
            }
        } else {
            tvGoogleAuthText.setText("Sign In");
        }
        applyAuthorizationState();
    }

    private void applyAuthorizationState() {
        boolean authorized = authManager.isAuthorized();
        GoogleSignInAccount account = authManager.getCurrentAccount();

        if (authorized) {
            layoutUnauthorized.setVisibility(View.GONE);
            fragmentContainer.setVisibility(View.VISIBLE);
            btnRefresh.setEnabled(true);
            btnRefresh.setAlpha(1.0f);

            for (int i = 0; i < bottomNav.getMenu().size(); i++) {
                bottomNav.getMenu().getItem(i).setEnabled(true);
            }

            updateHeaderInfo();

            if (currentFragment == null) {
                selectTabById(currentTabId);
            } else {
                notifyActiveFragment();
            }

            startAutoSync();
            com.samiy.financemanager.util.BackgroundSyncManager.scheduleNextSync(this);
            if (!launchSyncTriggered) {
                launchSyncTriggered = true;
                performAutoSync();
            }
        } else {
            stopAutoSync();
            com.samiy.financemanager.util.BackgroundSyncManager.cancelSync(this);
            layoutUnauthorized.setVisibility(View.VISIBLE);
            fragmentContainer.setVisibility(View.GONE);
            btnRefresh.setEnabled(false);
            btnRefresh.setAlpha(0.3f);

            for (int i = 0; i < bottomNav.getMenu().size(); i++) {
                bottomNav.getMenu().getItem(i).setEnabled(false);
            }

            tvHeaderNetWorth.setText("Protected");
            tvHeaderCycle.setText("Access Restricted");

            if (account != null && account.getEmail() != null) {
                String email = account.getEmail();
                tvUnauthorizedTitle.setText("You are not authorized");
                tvUnauthorizedReason.setText("Signed in as " + email + ".\n\nOnly the authorized Google account (" + GoogleAuthManager.AUTHORIZED_EMAIL + ") has permission to view or edit this portfolio and financial data.");
                btnUnauthorizedAction.setText("Switch to " + GoogleAuthManager.AUTHORIZED_EMAIL);
            } else {
                tvUnauthorizedTitle.setText("You are not authorized");
                tvUnauthorizedReason.setText("You are not signed in.\n\nPlease sign in with " + GoogleAuthManager.AUTHORIZED_EMAIL + " to view or edit your financial data.");
                btnUnauthorizedAction.setText("Sign in with " + GoogleAuthManager.AUTHORIZED_EMAIL);
            }
        }
    }

    public void showGlobalSyncing(String message) {
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;
            if (progressBarGlobalSync != null) {
                progressBarGlobalSync.setVisibility(View.VISIBLE);
            }
            if (btnRefresh != null) {
                if (refreshAnimator == null) {
                    refreshAnimator = android.animation.ObjectAnimator.ofFloat(btnRefresh, "rotation", 0f, 360f);
                    refreshAnimator.setDuration(900);
                    refreshAnimator.setRepeatCount(android.animation.ValueAnimator.INFINITE);
                    refreshAnimator.setInterpolator(new android.view.animation.LinearInterpolator());
                }
                if (!refreshAnimator.isRunning()) {
                    refreshAnimator.start();
                }
            }
            if (message != null && !message.trim().isEmpty()) {
                showInAppToast(message, com.samiy.financemanager.util.FinMngrToast.Type.UPDATING);
            }
        });
    }

    public void hideGlobalSyncing(String message, boolean isError) {
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;
            if (progressBarGlobalSync != null) {
                progressBarGlobalSync.setVisibility(View.GONE);
            }
            if (refreshAnimator != null && refreshAnimator.isRunning()) {
                refreshAnimator.cancel();
            }
            if (btnRefresh != null) {
                btnRefresh.setRotation(0f);
            }
            if (message != null && !message.trim().isEmpty()) {
                showInAppToast(message, isError ? com.samiy.financemanager.util.FinMngrToast.Type.ERROR : com.samiy.financemanager.util.FinMngrToast.Type.SUCCESS);
            }
        });
    }

    public void showInAppToast(String message, com.samiy.financemanager.util.FinMngrToast.Type type) {
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed() || layoutInAppToast == null) return;

            if (hideToastRunnable != null) {
                toastHandler.removeCallbacks(hideToastRunnable);
            }

            if (tvToastMessage != null) tvToastMessage.setText(message);

            if (type == com.samiy.financemanager.util.FinMngrToast.Type.UPDATING) {
                if (pbToastSpinner != null) pbToastSpinner.setVisibility(View.VISIBLE);
                if (ivToastIcon != null) ivToastIcon.setVisibility(View.GONE);
                if (tvToastMessage != null) {
                    tvToastMessage.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.text_primary));
                }
            } else if (type == com.samiy.financemanager.util.FinMngrToast.Type.SUCCESS) {
                if (pbToastSpinner != null) pbToastSpinner.setVisibility(View.GONE);
                if (ivToastIcon != null) {
                    ivToastIcon.setVisibility(View.VISIBLE);
                    ivToastIcon.setImageResource(R.drawable.ic_finmngr_piggy);
                }
                if (tvToastMessage != null) {
                    tvToastMessage.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.green_mint));
                }
            } else if (type == com.samiy.financemanager.util.FinMngrToast.Type.ERROR) {
                if (pbToastSpinner != null) pbToastSpinner.setVisibility(View.GONE);
                if (ivToastIcon != null) {
                    ivToastIcon.setVisibility(View.VISIBLE);
                    ivToastIcon.setImageResource(R.drawable.ic_finmngr_piggy);
                }
                if (tvToastMessage != null) {
                    tvToastMessage.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.red_rose));
                }
            } else {
                if (pbToastSpinner != null) pbToastSpinner.setVisibility(View.GONE);
                if (ivToastIcon != null) {
                    ivToastIcon.setVisibility(View.VISIBLE);
                    ivToastIcon.setImageResource(R.drawable.ic_finmngr_piggy);
                }
                if (tvToastMessage != null) {
                    tvToastMessage.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.text_primary));
                }
            }

            if (layoutInAppToast.getVisibility() != View.VISIBLE) {
                layoutInAppToast.setAlpha(0f);
                layoutInAppToast.setTranslationY(20f);
                layoutInAppToast.setVisibility(View.VISIBLE);
                layoutInAppToast.animate().alpha(1f).translationY(0f).setDuration(220).start();
            }

            // Only auto-hide if not in UPDATING state
            if (type != com.samiy.financemanager.util.FinMngrToast.Type.UPDATING) {
                hideToastRunnable = () -> {
                    if (layoutInAppToast != null && !isFinishing() && !isDestroyed()) {
                        layoutInAppToast.animate().alpha(0f).translationY(20f).setDuration(220)
                                .withEndAction(() -> layoutInAppToast.setVisibility(View.GONE)).start();
                    }
                };
                toastHandler.postDelayed(hideToastRunnable, 3200);
            }
        });
    }

    public void notifyActiveFragment() {
        if (!authManager.isAuthorized() || currentFragment == null || !currentFragment.isAdded()) return;

        if (currentFragment instanceof OverviewFragment) {
            ((OverviewFragment) currentFragment).populateUI();
        } else if (currentFragment instanceof HoldingsFragment) {
            ((HoldingsFragment) currentFragment).populateUI();
        } else if (currentFragment instanceof LedgerFragment) {
            ((LedgerFragment) currentFragment).populateUI();
        } else if (currentFragment instanceof CycleFragment) {
            ((CycleFragment) currentFragment).populateUI();
        } else if (currentFragment instanceof AccountsFragment) {
            ((AccountsFragment) currentFragment).populateUI();
        }
    }

    private String formatCurrency(double amount) {
        return currencyFormat.format(amount).replace("INR", "₹").replace(".00", "");
    }

    @Override
    public boolean dispatchTouchEvent(android.view.MotionEvent ev) {
        if (ev.getAction() == android.view.MotionEvent.ACTION_DOWN) {
            View v = getCurrentFocus();
            if (v instanceof android.widget.EditText) {
                android.graphics.Rect outRect = new android.graphics.Rect();
                v.getGlobalVisibleRect(outRect);
                if (!outRect.contains((int) ev.getRawX(), (int) ev.getRawY())) {
                    v.clearFocus();
                    com.samiy.financemanager.util.KeyboardHelper.hideKeyboard(v);
                }
            }
        }
        return super.dispatchTouchEvent(ev);
    }
}
