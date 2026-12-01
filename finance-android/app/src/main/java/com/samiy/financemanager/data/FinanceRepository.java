package com.samiy.financemanager.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.lang.reflect.Type;
import com.google.gson.JsonDeserializationContext;
import com.samiy.financemanager.BuildConfig;
import com.samiy.financemanager.auth.GoogleAuthManager;
import com.samiy.financemanager.core.SyncProtocol;
import com.samiy.financemanager.data.local.EncryptedCacheHelper;
import com.samiy.financemanager.data.local.OfflineSyncBridge;
import com.samiy.financemanager.data.remote.OkHttpGasClient;
import com.samiy.financemanager.data.model.CategoryItem;
import com.samiy.financemanager.data.model.CurrentCycle;
import com.samiy.financemanager.data.model.FinanceDatabase;
import com.samiy.financemanager.data.model.Account;
import com.samiy.financemanager.data.model.CreditCard;
import com.samiy.financemanager.data.model.GoalItem;
import com.samiy.financemanager.data.model.Holding;
import com.samiy.financemanager.data.model.InsurancePolicy;
import com.samiy.financemanager.data.model.Loan;
import com.samiy.financemanager.data.model.MutualFundTransaction;
import com.samiy.financemanager.data.model.SipItem;
import com.samiy.financemanager.data.model.Transaction;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.UUID;
import com.samiy.financemanager.util.DateTimeHelper;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FinanceRepository {
    private static final String TAG = "FinanceRepository";
    public static final String GAS_URL = BuildConfig.GAS_URL;

    private static FinanceRepository instance;
    private final Context context;
    private static final JsonDeserializer<Integer> SAFE_INT_DESERIALIZER = (jsonEl, typeOfT, ctx) -> {
        try {
            if (jsonEl.isJsonPrimitive()) {
                String s = jsonEl.getAsString().trim().replace(",", "");
                if (s.isEmpty()) return 0;
                return (int) Double.parseDouble(s);
            }
        } catch (Exception ignored) {}
        return 0;
    };

    private static final JsonDeserializer<Double> SAFE_DOUBLE_DESERIALIZER = (jsonEl, typeOfT, ctx) -> {
        try {
            if (jsonEl.isJsonPrimitive()) {
                String s = jsonEl.getAsString().trim().replace(",", "");
                if (s.isEmpty()) return 0.0;
                return Double.parseDouble(s);
            }
        } catch (Exception ignored) {}
        return 0.0;
    };

    private static final JsonDeserializer<Long> SAFE_LONG_DESERIALIZER = (jsonEl, typeOfT, ctx) -> {
        try {
            if (jsonEl.isJsonPrimitive()) {
                String s = jsonEl.getAsString().trim().replace(",", "");
                if (s.isEmpty()) return 0L;
                return (long) Double.parseDouble(s);
            }
        } catch (Exception ignored) {}
        return 0L;
    };

    private final Gson gson = new GsonBuilder()
            .setLenient()
            .registerTypeAdapter(int.class, SAFE_INT_DESERIALIZER)
            .registerTypeAdapter(Integer.class, SAFE_INT_DESERIALIZER)
            .registerTypeAdapter(double.class, SAFE_DOUBLE_DESERIALIZER)
            .registerTypeAdapter(Double.class, SAFE_DOUBLE_DESERIALIZER)
            .registerTypeAdapter(long.class, SAFE_LONG_DESERIALIZER)
            .registerTypeAdapter(Long.class, SAFE_LONG_DESERIALIZER)
            .registerTypeAdapter(CategoryItem.class, (JsonDeserializer<CategoryItem>) (json, typeOfT, ctx) -> {
                CategoryItem item = new CategoryItem();
                if (json.isJsonPrimitive()) {
                    item.name = json.getAsString();
                } else if (json.isJsonObject()) {
                    JsonObject obj = json.getAsJsonObject();
                    if (obj.has("name") && !obj.get("name").isJsonNull()) {
                        item.name = obj.get("name").getAsString();
                    }
                    if (obj.has("subCategories") && obj.get("subCategories").isJsonArray()) {
                        for (JsonElement e : obj.getAsJsonArray("subCategories")) {
                            if (!e.isJsonNull()) {
                                item.subCategories.add(e.getAsString());
                            }
                        }
                    }
                }
                return item;
            })
            .create();

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private FinanceDatabase database;

    public interface DataCallback {
        void onLoaded(FinanceDatabase db);
        void onError(String error);
    }

    public static synchronized FinanceRepository getInstance(Context context) {
        if (instance == null) {
            instance = new FinanceRepository(context.getApplicationContext());
        }
        return instance;
    }

    private FinanceRepository(Context context) {
        this.context = context;
        loadLocalCache();
    }

    public FinanceDatabase getDatabase() {
        if (!GoogleAuthManager.getInstance(context).isAuthorized()) {
            return null;
        }
        return database;
    }

    public boolean refreshLocalClockIfNeeded() {
        if (this.database == null) return false;
        if (CalculationEngine.refreshCycleClockIfDateChanged(this.database)) {
            saveLocalCache();
            notifySyncListeners();
            return true;
        }
        return false;
    }

    private void loadLocalCache() {
        try {
            String cachedJson = EncryptedCacheHelper.readCacheJson(context);
            if (cachedJson != null && !cachedJson.trim().isEmpty()) {
                try {
                    database = gson.fromJson(cachedJson, FinanceDatabase.class);
                } catch (Exception e) {
                    Log.w(TAG, "Failed parsing encrypted cache, fallback to asset", e);
                }
            }

            // Fallback to assets/finance-db.json if database is null or has no accounts
            if (database == null || database.accounts == null || database.accounts.isEmpty()) {
                try (InputStream is = context.getAssets().open("finance-db.json");
                     BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                    database = gson.fromJson(reader, FinanceDatabase.class);
                }
            }

            if (database != null) {
                if (database.transactions != null) {
                    java.util.Collections.sort(database.transactions, Transaction.DATE_DESC_COMPARATOR);
                }
                CalculationEngine.recalculate(database);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error loading local cache", e);
            database = new FinanceDatabase();
        }
    }

    private void saveLocalCache() {
        try {
            if (database == null) return;
            String json = gson.toJson(database);
            EncryptedCacheHelper.writeCacheJson(context, json);
            OfflineSyncBridge.mirrorTransactionsToRoom(context, database.transactions);
            com.samiy.financemanager.widget.BudgetWidgetProvider.updateAll(context, database);
        } catch (Exception e) {
            Log.e(TAG, "Error saving local cache", e);
        }
    }

    public interface SyncListener {
        void onDatabaseSynced(FinanceDatabase db);
    }

    public interface SyncStatusListener {
        void onSyncStarted(String message);
        void onSyncFinished(String message, boolean isError);
    }

    private final java.util.List<SyncListener> syncListeners = new java.util.concurrent.CopyOnWriteArrayList<>();
    private final java.util.List<SyncStatusListener> syncStatusListeners = new java.util.concurrent.CopyOnWriteArrayList<>();

    public void addSyncListener(SyncListener listener) {
        if (listener != null && !syncListeners.contains(listener)) {
            syncListeners.add(listener);
        }
    }

    public void removeSyncListener(SyncListener listener) {
        if (listener != null) {
            syncListeners.remove(listener);
        }
    }

    public void addSyncStatusListener(SyncStatusListener listener) {
        if (listener != null && !syncStatusListeners.contains(listener)) {
            syncStatusListeners.add(listener);
        }
    }

    public void removeSyncStatusListener(SyncStatusListener listener) {
        if (listener != null) {
            syncStatusListeners.remove(listener);
        }
    }

    public void notifySyncStarted(String message) {
        mainHandler.post(() -> {
            for (SyncStatusListener l : syncStatusListeners) {
                try {
                    l.onSyncStarted(message);
                } catch (Exception ignored) {}
            }
        });
    }

    public void notifySyncFinished(String message, boolean isError) {
        mainHandler.post(() -> {
            for (SyncStatusListener l : syncStatusListeners) {
                try {
                    l.onSyncFinished(message, isError);
                } catch (Exception ignored) {}
            }
        });
    }

    private void notifySyncListeners() {
        mainHandler.post(() -> {
            for (SyncListener l : syncListeners) {
                try {
                    l.onDatabaseSynced(this.database);
                } catch (Exception ignored) {}
            }
        });
    }

    public FinanceDatabase applyFreshDatabase(FinanceDatabase freshDb) {
        if (freshDb != null) {
            if (this.database != null) {
                if ((freshDb.budget == null || freshDb.budget.isEmpty()) && this.database.budget != null) {
                    freshDb.budget = this.database.budget;
                }
                if (this.database.currentCycle != null) {
                    if (freshDb.currentCycle == null) freshDb.currentCycle = new CurrentCycle();
                    if (this.database.currentCycle.receivables != null && (freshDb.currentCycle.receivables == null || freshDb.currentCycle.receivables.isEmpty())) {
                        freshDb.currentCycle.receivables = this.database.currentCycle.receivables;
                        freshDb.currentCycle.totalReceivables = this.database.currentCycle.totalReceivables;
                    }
                }
                mergeRecentLocalTransactions(this.database, freshDb);
            }
            if (freshDb.transactions != null) {
                java.util.Collections.sort(freshDb.transactions, Transaction.DATE_DESC_COMPARATOR);
            }
            CalculationEngine.recalculate(freshDb);
            this.database = freshDb;
            saveLocalCache();
            notifySyncListeners();
            return this.database;
        }
        return this.database;
    }

    /**
     * Executes internal full sync with Google Sheets on the current background thread.
     * Updates this.database, recalculates with CalculationEngine, saves to local cache,
     * and notifies listeners.
     */
    private FinanceDatabase extractDatabaseFromResponse(String resultJson) throws Exception {
        if (resultJson == null || resultJson.trim().isEmpty()) return null;
        JsonObject root = JsonParser.parseString(resultJson).getAsJsonObject();
        String status = root.has("status") && !root.get("status").isJsonNull()
                ? root.get("status").getAsString() : "";
        if (root.has("revision") && !root.get("revision").isJsonNull()) {
            EncryptedCacheHelper.writeDbRevision(context, root.get("revision").getAsString());
        }
        if ("not_modified".equalsIgnoreCase(status) && this.database != null) {
            if (CalculationEngine.refreshCycleClockIfDateChanged(this.database)) {
                saveLocalCache();
                notifySyncListeners();
            }
            return this.database;
        }
        if (root.has("data") && root.get("data").isJsonObject()) {
            JsonObject dataObj = root.getAsJsonObject("data");
            FinanceDatabase freshDb = gson.fromJson(dataObj, FinanceDatabase.class);
            if (freshDb != null) {
                return applyFreshDatabase(freshDb);
            }
        } else if ("error".equalsIgnoreCase(status)) {
            String msg = root.has("message") ? root.get("message").getAsString() : "Error from Google Sheets";
            throw new Exception(msg);
        }
        return null;
    }

    public FinanceDatabase performSyncInternal() throws Exception {
        return performSyncInternal(false);
    }

    public FinanceDatabase performSyncInternal(boolean force) throws Exception {
        String knownRevision = (this.database != null && !force) ? EncryptedCacheHelper.readDbRevision(context) : null;
        if (OfflineSyncBridge.hasBatchPending(context)) {
            String batchResp = OfflineSyncBridge.flushBatchSync(context, knownRevision, force, payloadJson -> {
                String resp = executeHttpPost(GAS_URL, payloadJson);
                checkJsonResponseForError(resp);
                return resp;
            });
            FinanceDatabase fromBatch = extractDatabaseFromResponse(batchResp);
            if (fromBatch != null) {
                return fromBatch;
            }
        }
        OfflineSyncBridge.flushPendingMutations(context, payloadJson -> {
            String resp = executeHttpPost(GAS_URL, payloadJson);
            checkJsonResponseForError(resp);
        });
        long ts = System.currentTimeMillis();

        String nonce = UUID.randomUUID().toString().substring(0, 8);

        String url = GAS_URL + (GAS_URL.contains("?") ? "&" : "?") + "action=all&_t=" + ts + "&_nonce=" + nonce;
        boolean needsMfActualRefresh = false;
        if (this.database != null && this.database.mutualFundTransactions != null && !this.database.mutualFundTransactions.isEmpty()) {
            boolean hasPositiveAmount = false;
            boolean anyActual = false;
            for (MutualFundTransaction m : this.database.mutualFundTransactions) {
                if (m != null) {
                    if (!m.isRedeem() && m.amount > 0) hasPositiveAmount = true;
                    if (m.actualInvested != 0.0) { anyActual = true; break; }
                }
            }
            needsMfActualRefresh = hasPositiveAmount && !anyActual;
        }
        boolean effectiveForce = force || needsMfActualRefresh;
        knownRevision = (this.database != null && !effectiveForce) ? EncryptedCacheHelper.readDbRevision(context) : null;
        if (knownRevision != null && !knownRevision.isEmpty()) {
            url += "&ifRevision=" + java.net.URLEncoder.encode(knownRevision, "UTF-8");
        } else if (effectiveForce) {
            url += "&force=1";
        }

        String resultJson = executeHttpGetWithRedirect(url);
        FinanceDatabase parsed = extractDatabaseFromResponse(resultJson);
        return parsed != null ? parsed : this.database;
    }

    /**
     * Executes a POST mutation, checks for errors, extracts and applies fresh data if present,
     * performs conditional revision sync from Google Sheets (instant when revision already matches),
     * and returns the synced database.
     */
    private FinanceDatabase executePostAndSync(String jsonBody) throws Exception {
        String resp;
        try {
            resp = executeHttpPost(GAS_URL, jsonBody);
        } catch (java.io.IOException ioEx) {
            OfflineSyncBridge.queueOfflineMutation(context, "postMutation", jsonBody);
            throw new Exception("Saved offline — will auto-sync when online", ioEx);
        }
        checkJsonResponseForError(resp);
        boolean gotFreshDataAndRev = false;
        if (resp != null && !resp.trim().isEmpty()) {
            try {
                FinanceDatabase extracted = extractDatabaseFromResponse(resp);
                String updatedRev = EncryptedCacheHelper.readDbRevision(context);
                if (extracted != null && updatedRev != null && !updatedRev.isEmpty()) {
                    gotFreshDataAndRev = true;
                }
            } catch (Exception e) {
                Log.d(TAG, "Could not extract full database directly from POST response: " + e.getMessage());
            }
        }
        if (gotFreshDataAndRev && OfflineSyncBridge.getPendingCount(context) == 0 && this.database != null) {
            return this.database;
        }
        return performSyncInternal();
    }

    public void syncWithGoogleSheets(DataCallback callback) {
        syncWithGoogleSheets(false, callback);
    }

    public void syncWithGoogleSheets(boolean force, DataCallback callback) {
        if (!GoogleAuthManager.getInstance(context).isAuthorized()) {
            mainHandler.post(() -> {
                if (callback != null) callback.onError("You are not authorized. Log in with " + GoogleAuthManager.AUTHORIZED_EMAIL);
            });
            return;
        }

        notifySyncStarted("Syncing with live Google Sheet...");
        executor.execute(() -> {
            try {
                FinanceDatabase fresh = performSyncInternal(force);
                notifySyncFinished("Google Sheet sync complete!", false);
                mainHandler.post(() -> {
                    if (callback != null) callback.onLoaded(fresh != null ? fresh : this.database);
                });
            } catch (Exception e) {
                Log.e(TAG, "Error syncing with Google Sheets", e);
                notifySyncFinished("Sync error: " + e.getMessage(), true);
                mainHandler.post(() -> {
                    if (callback != null) callback.onError(e.getMessage());
                });
            }
        });
    }

    public void syncSips(DataCallback callback) {
        if (!GoogleAuthManager.getInstance(context).isAuthorized()) {
            mainHandler.post(() -> {
                if (callback != null) callback.onError("You are not authorized. Log in with " + GoogleAuthManager.AUTHORIZED_EMAIL);
            });
            return;
        }

        notifySyncStarted("Syncing SIPs with Google Sheets...");
        executor.execute(() -> {
            try {
                long ts = System.currentTimeMillis();
                String nonce = UUID.randomUUID().toString().substring(0, 8);
                String url = GAS_URL + (GAS_URL.contains("?") ? "&" : "?") + "action=sips&_t=" + ts + "&_nonce=" + nonce;
                String resultJson = executeHttpGetWithRedirect(url);
                if (resultJson != null && !resultJson.isEmpty()) {
                    JsonObject root = JsonParser.parseString(resultJson).getAsJsonObject();
                    if (root.has("data") && root.get("data").isJsonArray()) {
                        Type sipListType = new com.google.gson.reflect.TypeToken<java.util.List<SipItem>>(){}.getType();
                        java.util.List<SipItem> freshSips = gson.fromJson(root.get("data"), sipListType);
                        if (freshSips != null) {
                            if (this.database == null) {
                                loadLocalCache();
                                if (this.database == null) this.database = new FinanceDatabase();
                            }
                            this.database.sips = freshSips;
                            CalculationEngine.recalculate(this.database);
                            saveLocalCache();
                            notifySyncListeners();
                            notifySyncFinished("SIPs synced successfully!", false);
                            mainHandler.post(() -> {
                                if (callback != null) callback.onLoaded(this.database);
                            });
                            return;
                        }
                    }
                }
                FinanceDatabase fresh = performSyncInternal();
                notifySyncFinished("SIPs synced successfully!", false);
                mainHandler.post(() -> {
                    if (callback != null) callback.onLoaded(fresh != null ? fresh : this.database);
                });
            } catch (Exception e) {
                Log.e(TAG, "Error syncing SIPs", e);
                notifySyncFinished("Failed to sync SIPs: " + e.getMessage(), true);
                mainHandler.post(() -> {
                    if (callback != null) callback.onError(e.getMessage());
                });
            }
        });
    }

    /**
     * Interface representing an atomic mutation that executes sequentially in a queue.
     * Before execution, it is revalidated against the freshly synced in-memory database.
     */
    public interface QueuedMutation {
        String getActionName();

        /**
         * Revalidates this operation against the fresh database state (after any previous
         * queued mutations have completed and resynced).
         *
         * @param currentDb the latest database state in memory.
         * @return null if validation succeeds, or a user-facing error message if validation fails.
         */
        String revalidate(FinanceDatabase currentDb);

        /**
         * Prepares the mutation using the latest database state, posts to Google Apps Script,
         * triggers sheet recalculation, flushes, and performs a complete resync.
         *
         * @param currentDb the latest database state in memory.
         * @return the newly resynced FinanceDatabase.
         */
        FinanceDatabase execute(FinanceDatabase currentDb) throws Exception;

        void onSuccess(FinanceDatabase syncedDb);

        void onError(String errorMessage);
    }

    /**
     * Enqueues a mutation onto the single-thread background worker queue.
     * Ensures strict FIFO execution: each mutation waits for the preceding mutation
     * to completely execute, trigger Google Sheets calculation, and resync the entire database.
     * Before executing, the mutation revalidates against the updated database state.
     *
     * NOTE: notifySyncStarted is called inside the executor task so it fires only when
     * this mutation actually begins running — not when it is merely enqueued. This ensures
     * that if two mutations are submitted back-to-back the UI progress indicator reflects
     * whichever mutation is currently executing, and no mutation is skipped or cancelled.
     */
    private void enqueueMutation(String startMessage, QueuedMutation mutation) {
        executor.execute(() -> {
            // Notify AFTER any preceding queued task has finished, so the UI
            // accurately reflects the mutation that is actually running now.
            notifySyncStarted(startMessage);
            try {
                // Ensure in-memory database is initialized
                if (this.database == null) {
                    loadLocalCache();
                    if (this.database == null) {
                        performSyncInternal();
                    }
                }
                FinanceDatabase currentDb = this.database;

                // 1. REVALIDATION STEP against the latest database
                String validationError = mutation.revalidate(currentDb);
                if (validationError != null && !validationError.trim().isEmpty()) {
                    Log.w(TAG, "Revalidation failed for " + mutation.getActionName() + ": " + validationError);
                    notifySyncFinished(validationError, true);
                    mainHandler.post(() -> mutation.onError(validationError));
                    return;
                }

                // 2. EXECUTE MUTATION & RESYNC
                FinanceDatabase syncedDb = mutation.execute(currentDb);

                // 3. SUCCESS NOTIFICATION
                notifySyncFinished(mutation.getActionName() + " completed successfully", false);
                mainHandler.post(() -> mutation.onSuccess(syncedDb != null ? syncedDb : this.database));
            } catch (Exception e) {
                Log.e(TAG, "Error executing queued mutation: " + mutation.getActionName(), e);
                notifySyncFinished("Failed to " + mutation.getActionName() + ": " + e.getMessage(), true);
                mainHandler.post(() -> mutation.onError(e.getMessage() != null ? e.getMessage() : "Unknown error"));
            }
        });
    }

    public void updateEntityBalance(String entityName, double delta) {
        updateEntityBalance(this.database, entityName, delta);
    }

    public void updateEntityBalance(FinanceDatabase targetDb, String entityName, double delta) {
        if (targetDb == null || entityName == null || entityName.trim().isEmpty() || delta == 0) return;
        String name = entityName.trim();
        if (targetDb.accounts != null) {
            for (Account a : targetDb.accounts) {
                if (a != null && a.name != null && a.name.trim().equalsIgnoreCase(name)) {
                    a.currentBalance = Math.round((a.currentBalance + delta) * 100.0) / 100.0;
                    return;
                }
            }
        }
        if (targetDb.loans != null) {
            for (Loan l : targetDb.loans) {
                if (l != null && l.name != null && l.name.trim().equalsIgnoreCase(name)) {
                    l.outstanding = Math.round((l.outstanding + delta) * 100.0) / 100.0;
                    return;
                }
            }
        }
    }

    private double computeTransactionNet(Transaction tx) {
        if (tx == null) return 0.0;
        return (tx.credit > 0 ? tx.credit : 0) +
                (tx.debit != 0 ? tx.debit : (tx.debitWithoutSign > 0 ? -tx.debitWithoutSign : 0));
    }

    private String resolveTransactionEntity(Transaction tx) {
        if (tx == null) return "";
        if (tx.account != null && !tx.account.trim().isEmpty()) return tx.account.trim();
        return tx.loans != null ? tx.loans.trim() : "";
    }

    private JsonObject buildBatchTransactionJson(Transaction tx, String op) {
        JsonObject txObj = new JsonObject();
        txObj.addProperty("op", op);
        if (tx.id != 0) txObj.addProperty("id", tx.id);
        txObj.addProperty("syncId", tx.syncId != null ? tx.syncId : "");
        txObj.addProperty("syncUpdatedAt", tx.syncUpdatedAt != null ? tx.syncUpdatedAt : "");
        txObj.addProperty("date", tx.date != null ? tx.date : "");
        if (tx.credit != 0) txObj.addProperty("credit", tx.credit);
        else if ("edit".equals(op)) txObj.addProperty("credit", 0);
        else txObj.addProperty("credit", "");

        if (tx.debitWithoutSign != 0) txObj.addProperty("debitWithoutSign", tx.debitWithoutSign);
        else if ("edit".equals(op)) txObj.addProperty("debitWithoutSign", 0);
        else txObj.addProperty("debitWithoutSign", "");

        if (tx.debit != 0) txObj.addProperty("debit", tx.debit);
        else if (tx.debitWithoutSign != 0) txObj.addProperty("debit", -Math.abs(tx.debitWithoutSign));
        else if ("edit".equals(op)) txObj.addProperty("debit", 0);
        else txObj.addProperty("debit", "");

        if (tx.net != 0) txObj.addProperty("net", tx.net);
        else if ("edit".equals(op)) txObj.addProperty("net", 0);
        else txObj.addProperty("net", "");

        if (tx.remainder != 0) txObj.addProperty("remainder", tx.remainder);
        else if (!"edit".equals(op)) txObj.addProperty("remainder", "");

        txObj.addProperty("type", tx.type != null ? tx.type : "");
        txObj.addProperty("category", "");
        txObj.addProperty("subCategory", tx.subCategory != null ? tx.subCategory : "");
        txObj.addProperty("account", tx.account != null ? tx.account : "");
        txObj.addProperty("loans", tx.loans != null ? tx.loans : "");
        txObj.addProperty("year", tx.year);
        txObj.addProperty("month", tx.month);
        if (tx.taggedCreditCard != null && !tx.taggedCreditCard.trim().isEmpty()) {
            txObj.addProperty("taggedCreditCard", tx.taggedCreditCard.trim());
        } else if ("edit".equals(op)) {
            txObj.addProperty("taggedCreditCard", "");
        }
        txObj.addProperty("isEffectingUnbilled", tx.isOffsetUnbilled());
        if (tx.ccOffsetTarget != null && !tx.ccOffsetTarget.trim().isEmpty()) {
            txObj.addProperty("ccOffsetTarget", tx.ccOffsetTarget.trim());
        }
        return txObj;
    }

    private void commitLocalTransactionState(FinanceDatabase targetDb) {
        if (targetDb == null) return;
        if (targetDb.transactions != null) {
            java.util.Collections.sort(targetDb.transactions, Transaction.DATE_DESC_COMPARATOR);
        }
        CalculationEngine.recalculate(targetDb);
        this.database = targetDb;
        saveLocalCache();
        notifySyncListeners();
    }

    public void addTransaction(Transaction tx, DataCallback callback) {
        if (!GoogleAuthManager.getInstance(context).isAuthorized()) {
            mainHandler.post(() -> {
                if (callback != null) callback.onError("You are not authorized. Log in with " + GoogleAuthManager.AUTHORIZED_EMAIL);
            });
            return;
        }

        executor.execute(() -> {
            try {
                if (this.database == null) {
                    loadLocalCache();
                    if (this.database == null) this.database = new FinanceDatabase();
                }
                FinanceDatabase currentDb = this.database;

                if (tx == null) {
                    mainHandler.post(() -> { if (callback != null) callback.onError("Transaction cannot be empty"); });
                    return;
                }
                if (tx.date == null || tx.date.trim().isEmpty()) {
                    mainHandler.post(() -> { if (callback != null) callback.onError("Transaction date is required"); });
                    return;
                }
                double netVal = computeTransactionNet(tx);
                if (netVal == 0 && tx.credit == 0 && tx.debit == 0 && tx.debitWithoutSign == 0) {
                    mainHandler.post(() -> { if (callback != null) callback.onError("Transaction amount must be greater than zero"); });
                    return;
                }
                if (tx.taggedCreditCard != null && !tx.taggedCreditCard.trim().isEmpty() && currentDb.creditCards != null) {
                    boolean foundCard = false;
                    for (CreditCard cc : currentDb.creditCards) {
                        if (cc != null && cc.cardName != null && cc.cardName.trim().equalsIgnoreCase(tx.taggedCreditCard.trim())) {
                            foundCard = true;
                            break;
                        }
                    }
                    if (!foundCard) {
                        String err = "Tagged credit card '" + tx.taggedCreditCard + "' does not exist";
                        mainHandler.post(() -> { if (callback != null) callback.onError(err); });
                        return;
                    }
                }

                tx.net = netVal;
                if (tx.year == 0 || tx.month == 0) {
                    if (tx.date != null && tx.date.contains("/")) {
                        String[] p = tx.date.trim().split("/");
                        if (p.length == 3) {
                            try {
                                int d = Integer.parseInt(p[0].trim());
                                int m = Integer.parseInt(p[1].trim());
                                int y = Integer.parseInt(p[2].trim());
                                if (d < 6) {
                                    if (m == 1) { m = 12; y = y - 1; }
                                    else { m = m - 1; }
                                }
                                if (tx.year == 0) tx.year = y;
                                if (tx.month == 0) tx.month = m;
                            } catch (Exception ignored) {}
                        }
                    }
                }

                String entity = resolveTransactionEntity(tx);
                if (!entity.isEmpty()) {
                    double prevRem = 0;
                    boolean foundPrev = false;
                    if (currentDb.transactions != null) {
                        for (Transaction t : currentDb.transactions) {
                            if (resolveTransactionEntity(t).equalsIgnoreCase(entity)) {
                                prevRem = t.remainder;
                                foundPrev = true;
                                break;
                            }
                        }
                    }
                    if (!foundPrev) {
                        if (currentDb.accounts != null) {
                            for (Account a : currentDb.accounts) {
                                if (a != null && a.name != null && a.name.trim().equalsIgnoreCase(entity)) {
                                    prevRem = a.currentBalance;
                                    break;
                                }
                            }
                        }
                        if (currentDb.loans != null) {
                            for (Loan l : currentDb.loans) {
                                if (l != null && l.name != null && l.name.trim().equalsIgnoreCase(entity)) {
                                    prevRem = l.outstanding;
                                    break;
                                }
                            }
                        }
                    }
                    tx.remainder = Math.round((prevRem + netVal) * 100.0) / 100.0;
                    updateEntityBalance(currentDb, entity, netVal);
                }

                String cardName = tx.taggedCreditCard != null ? tx.taggedCreditCard.trim() : "";
                if (!cardName.isEmpty()) {
                    tx.taggedCreditCard = cardName;
                    applyCreditCardTransactionEffect(currentDb, cardName, tx);
                }

                tx.id = -Math.max(1L, System.currentTimeMillis() % 1_000_000_000L);
                tx.syncId = SyncProtocol.isValidSyncId(tx.syncId) ? tx.syncId : SyncProtocol.newSyncId();
                tx.syncUpdatedAt = SyncProtocol.nowIsoUtc();
                tx.syncState = SyncProtocol.SYNC_STATE_DIRTY;

                if (currentDb.transactions == null) {
                    currentDb.transactions = new java.util.ArrayList<>();
                }
                currentDb.transactions.add(0, tx);

                JsonObject txObj = buildBatchTransactionJson(tx, "add");
                OfflineSyncBridge.stageAddTransaction(context, gson.toJson(txObj), tx.syncId);
                commitLocalTransactionState(currentDb);

                FinanceDatabase finalDb = this.database;
                mainHandler.post(() -> { if (callback != null) callback.onLoaded(finalDb); });
            } catch (Exception e) {
                Log.e(TAG, "Error staging local addTransaction", e);
                mainHandler.post(() -> { if (callback != null) callback.onError(e.getMessage()); });
            }
        });
    }

    public void editTransaction(Transaction tx, DataCallback callback) {
        if (!GoogleAuthManager.getInstance(context).isAuthorized()) {
            mainHandler.post(() -> {
                if (callback != null) callback.onError("You are not authorized. Log in with " + GoogleAuthManager.AUTHORIZED_EMAIL);
            });
            return;
        }

        executor.execute(() -> {
            try {
                if (this.database == null) {
                    loadLocalCache();
                    if (this.database == null) this.database = new FinanceDatabase();
                }
                FinanceDatabase currentDb = this.database;

                boolean hasValidIdOrSync = tx != null && (tx.id > 1 || tx.id < 0 || SyncProtocol.isValidSyncId(tx.syncId));
                if (!hasValidIdOrSync) {
                    mainHandler.post(() -> { if (callback != null) callback.onError("Invalid transaction row ID"); });
                    return;
                }
                if (tx.date == null || tx.date.trim().isEmpty()) {
                    mainHandler.post(() -> { if (callback != null) callback.onError("Transaction date is required"); });
                    return;
                }
                double netVal = computeTransactionNet(tx);
                if (netVal == 0 && tx.credit == 0 && tx.debit == 0 && tx.debitWithoutSign == 0) {
                    mainHandler.post(() -> { if (callback != null) callback.onError("Transaction amount must be greater than zero"); });
                    return;
                }

                Transaction existing = null;
                int existingIdx = -1;
                if (currentDb.transactions != null) {
                    for (int i = 0; i < currentDb.transactions.size(); i++) {
                        Transaction candidate = currentDb.transactions.get(i);
                        if (candidate == null) continue;
                        if ((tx.id != 0 && candidate.id == tx.id) ||
                                (SyncProtocol.isValidSyncId(tx.syncId) && tx.syncId.equalsIgnoreCase(candidate.syncId))) {
                            existing = candidate;
                            existingIdx = i;
                            break;
                        }
                    }
                }

                if (existing != null) {
                    String oldEntity = resolveTransactionEntity(existing);
                    double oldNet = computeTransactionNet(existing);
                    if (!oldEntity.isEmpty() && oldNet != 0) {
                        updateEntityBalance(currentDb, oldEntity, -oldNet);
                    }
                    String oldCard = existing.taggedCreditCard != null ? existing.taggedCreditCard.trim() : "";
                    if (!oldCard.isEmpty()) {
                        revertCreditCardTransactionEffect(currentDb, oldCard, existing);
                    }
                    if (!SyncProtocol.isValidSyncId(tx.syncId) && SyncProtocol.isValidSyncId(existing.syncId)) {
                        tx.syncId = existing.syncId;
                    }
                    if (tx.id == 0) tx.id = existing.id;
                }

                tx.net = netVal;
                tx.syncId = SyncProtocol.isValidSyncId(tx.syncId) ? tx.syncId : SyncProtocol.newSyncId();
                tx.syncUpdatedAt = SyncProtocol.nowIsoUtc();
                tx.syncState = SyncProtocol.SYNC_STATE_DIRTY;

                String newEntity = resolveTransactionEntity(tx);
                if (!newEntity.isEmpty() && netVal != 0) {
                    updateEntityBalance(currentDb, newEntity, netVal);
                }
                String newCard = tx.taggedCreditCard != null ? tx.taggedCreditCard.trim() : "";
                if (!newCard.isEmpty()) {
                    tx.taggedCreditCard = newCard;
                    applyCreditCardTransactionEffect(currentDb, newCard, tx);
                }

                if (currentDb.transactions == null) currentDb.transactions = new java.util.ArrayList<>();
                if (existingIdx >= 0) {
                    currentDb.transactions.set(existingIdx, tx);
                } else {
                    currentDb.transactions.add(0, tx);
                }

                String op = (tx.id > 1L) ? "edit" : "add";
                JsonObject txObj = buildBatchTransactionJson(tx, op);
                OfflineSyncBridge.stageEditTransaction(context, gson.toJson(txObj), tx.syncId);
                commitLocalTransactionState(currentDb);

                FinanceDatabase finalDb = this.database;
                mainHandler.post(() -> { if (callback != null) callback.onLoaded(finalDb); });
            } catch (Exception e) {
                Log.e(TAG, "Error staging local editTransaction", e);
                mainHandler.post(() -> { if (callback != null) callback.onError(e.getMessage()); });
            }
        });
    }

    public void deleteTransaction(long transactionId, DataCallback callback) {
        if (!GoogleAuthManager.getInstance(context).isAuthorized()) {
            mainHandler.post(() -> {
                if (callback != null) callback.onError("You are not authorized. Log in with " + GoogleAuthManager.AUTHORIZED_EMAIL);
            });
            return;
        }

        executor.execute(() -> {
            try {
                if (this.database == null) {
                    loadLocalCache();
                    if (this.database == null) this.database = new FinanceDatabase();
                }
                FinanceDatabase currentDb = this.database;
                if (currentDb.transactions == null) {
                    mainHandler.post(() -> { if (callback != null) callback.onError("No transactions found in current database"); });
                    return;
                }

                Transaction toRemove = null;
                for (Transaction t : currentDb.transactions) {
                    if (t != null && t.id == transactionId) {
                        toRemove = t;
                        break;
                    }
                }
                if (toRemove == null) {
                    String err = "Transaction #" + transactionId + " does not exist or was already deleted";
                    mainHandler.post(() -> { if (callback != null) callback.onError(err); });
                    return;
                }

                String entity = resolveTransactionEntity(toRemove);
                double oldNet = computeTransactionNet(toRemove);
                if (!entity.isEmpty() && oldNet != 0) {
                    updateEntityBalance(currentDb, entity, -oldNet);
                }
                String targetCard = toRemove.taggedCreditCard != null ? toRemove.taggedCreditCard.trim() : "";
                if (!targetCard.isEmpty()) {
                    revertCreditCardTransactionEffect(currentDb, targetCard, toRemove);
                }
                currentDb.transactions.remove(toRemove);

                OfflineSyncBridge.stageDeleteTransaction(context, toRemove);
                commitLocalTransactionState(currentDb);

                FinanceDatabase finalDb = this.database;
                mainHandler.post(() -> { if (callback != null) callback.onLoaded(finalDb); });
            } catch (Exception e) {
                Log.e(TAG, "Error staging local deleteTransaction", e);
                mainHandler.post(() -> { if (callback != null) callback.onError(e.getMessage()); });
            }
        });
    }

    public void sortTransactionsByDate(DataCallback callback) {
        if (!GoogleAuthManager.getInstance(context).isAuthorized()) {
            mainHandler.post(() -> {
                if (callback != null) callback.onError("You are not authorized. Log in with " + GoogleAuthManager.AUTHORIZED_EMAIL);
            });
            return;
        }

        enqueueMutation("Sorting transactions by date in Google Sheet...", new QueuedMutation() {
            @Override
            public String getActionName() {
                return "sort transactions by date";
            }

            @Override
            public String revalidate(FinanceDatabase currentDb) {
                return null;
            }

            @Override
            public FinanceDatabase execute(FinanceDatabase currentDb) throws Exception {
                JsonObject payload = new JsonObject();
                payload.addProperty("action", "sortByDateASC");
                return executePostAndSync(payload.toString());
            }

            @Override
            public void onSuccess(FinanceDatabase syncedDb) {
                if (callback != null) callback.onLoaded(syncedDb);
            }

            @Override
            public void onError(String errorMessage) {
                if (callback != null) callback.onError(errorMessage);
            }
        });
    }

    private interface LocalRawActionBuilder {
        String validate(FinanceDatabase currentDb);
        String buildActionJsonAndApplyOptimistic(FinanceDatabase currentDb) throws Exception;
    }

    private void stageLocalRawMutation(DataCallback callback, LocalRawActionBuilder builder) {
        if (!GoogleAuthManager.getInstance(context).isAuthorized()) {
            mainHandler.post(() -> {
                if (callback != null) callback.onError("You are not authorized. Log in with " + GoogleAuthManager.AUTHORIZED_EMAIL);
            });
            return;
        }

        executor.execute(() -> {
            try {
                if (this.database == null) {
                    loadLocalCache();
                    if (this.database == null) this.database = new FinanceDatabase();
                }
                FinanceDatabase currentDb = this.database;
                String err = builder.validate(currentDb);
                if (err != null) {
                    mainHandler.post(() -> { if (callback != null) callback.onError(err); });
                    return;
                }

                String actionJson = builder.buildActionJsonAndApplyOptimistic(currentDb);
                if (actionJson != null && !actionJson.trim().isEmpty()) {
                    OfflineSyncBridge.stageRawAction(context, actionJson);
                }
                commitLocalTransactionState(currentDb);

                FinanceDatabase snapshot = this.database;
                mainHandler.post(() -> { if (callback != null) callback.onLoaded(snapshot); });
            } catch (Exception e) {
                Log.e(TAG, "Local mutation failed", e);
                String msg = e.getMessage() != null ? e.getMessage() : "Local mutation failed";
                mainHandler.post(() -> { if (callback != null) callback.onError(msg); });
            }
        });
    }

    public void updateSipStatus(String fundName, String targetMonth, String status, DataCallback callback) {
        stageLocalRawMutation(callback, new LocalRawActionBuilder() {
            @Override
            public String validate(FinanceDatabase currentDb) {
                if (fundName == null || fundName.trim().isEmpty()) {
                    return "Fund name cannot be empty";
                }
                if (currentDb == null || currentDb.sips == null) {
                    return "No SIPs found in database";
                }
                SipItem found = null;
                for (SipItem s : currentDb.sips) {
                    if (s != null && s.fundName != null && s.fundName.trim().equalsIgnoreCase(fundName.trim())) {
                        found = s;
                        break;
                    }
                }
                if (found == null) {
                    return "SIP for fund '" + fundName + "' not found in current database";
                }
                boolean isNext = "next".equalsIgnoreCase(targetMonth);
                String currentStatus = isNext ? found.nextStatus : found.currentStatus;
                if (status != null && status.equalsIgnoreCase(currentStatus)) {
                    return "SIP for " + fundName + " (" + (isNext ? "next" : "current") + " month) is already " + status;
                }
                return null;
            }

            @Override
            public String buildActionJsonAndApplyOptimistic(FinanceDatabase currentDb) {
                boolean isNext = "next".equalsIgnoreCase(targetMonth);
                for (SipItem s : currentDb.sips) {
                    if (s != null && s.fundName != null && s.fundName.trim().equalsIgnoreCase(fundName.trim())) {
                        if (isNext) s.nextStatus = status;
                        else s.currentStatus = status;
                        s.syncUpdatedAt = SyncProtocol.nowIsoUtc();
                        break;
                    }
                }
                JsonObject postBody = new JsonObject();
                postBody.addProperty("action", "updateSipStatus");
                postBody.addProperty("fundName", fundName);
                postBody.addProperty("targetMonth", targetMonth);
                postBody.addProperty("status", status);
                return postBody.toString();
            }
        });
    }

    public void updateSip(SipItem updatedSip, DataCallback callback) {
        stageLocalRawMutation(callback, new LocalRawActionBuilder() {
            @Override
            public String validate(FinanceDatabase currentDb) {
                if (updatedSip == null || updatedSip.fundName == null || updatedSip.fundName.trim().isEmpty()) {
                    return "SIP fund name is required";
                }
                if (currentDb == null || currentDb.sips == null) {
                    return "No SIPs found in database";
                }
                boolean found = false;
                for (SipItem s : currentDb.sips) {
                    if (s != null && s.fundName != null && s.fundName.trim().equalsIgnoreCase(updatedSip.fundName.trim())) {
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    return "SIP for '" + updatedSip.fundName + "' does not exist";
                }
                if (updatedSip.currentSip < 0 || updatedSip.nextSip < 0) {
                    return "SIP amount cannot be negative";
                }
                return null;
            }

            @Override
            public String buildActionJsonAndApplyOptimistic(FinanceDatabase currentDb) {
                String nowIso = SyncProtocol.nowIsoUtc();
                for (SipItem s : currentDb.sips) {
                    if (s != null && s.fundName != null && s.fundName.trim().equalsIgnoreCase(updatedSip.fundName.trim())) {
                        s.currentSip = updatedSip.currentSip;
                        s.currentMonth = updatedSip.currentMonth;
                        s.currentStatus = updatedSip.currentStatus;
                        s.nextSip = updatedSip.nextSip;
                        s.nextMonth = updatedSip.nextMonth;
                        s.nextStatus = updatedSip.nextStatus;
                        s.bankAccount = updatedSip.bankAccount;
                        s.platform = updatedSip.platform;
                        s.syncUpdatedAt = nowIso;
                        break;
                    }
                }
                JsonObject postBody = new JsonObject();
                postBody.addProperty("action", "updateSip");

                JsonObject sipObj = new JsonObject();
                sipObj.addProperty("fundName", updatedSip.fundName);
                sipObj.addProperty("currentSip", updatedSip.currentSip);
                sipObj.addProperty("currentMonth", updatedSip.currentMonth);
                sipObj.addProperty("currentStatus", updatedSip.currentStatus);
                sipObj.addProperty("nextSip", updatedSip.nextSip);
                sipObj.addProperty("nextMonth", updatedSip.nextMonth);
                sipObj.addProperty("nextStatus", updatedSip.nextStatus);
                sipObj.addProperty("bankAccount", updatedSip.bankAccount);
                sipObj.addProperty("platform", updatedSip.platform);
                postBody.add("sip", sipObj);
                return gson.toJson(postBody);
            }
        });
    }

    public void addSip(SipItem newSip, DataCallback callback) {
        stageLocalRawMutation(callback, new LocalRawActionBuilder() {
            @Override
            public String validate(FinanceDatabase currentDb) {
                if (newSip == null || newSip.fundName == null || newSip.fundName.trim().isEmpty()) {
                    return "SIP fund name is required";
                }
                if (currentDb != null && currentDb.sips != null) {
                    for (SipItem s : currentDb.sips) {
                        if (s != null && s.fundName != null && s.fundName.trim().equalsIgnoreCase(newSip.fundName.trim())) {
                            return "A SIP for fund '" + newSip.fundName + "' already exists";
                        }
                    }
                }
                if (newSip.currentSip < 0) {
                    return "SIP amount cannot be negative";
                }
                return null;
            }

            @Override
            public String buildActionJsonAndApplyOptimistic(FinanceDatabase currentDb) {
                if (newSip.syncId == null || newSip.syncId.trim().isEmpty()) {
                    newSip.syncId = SyncProtocol.newSyncId();
                }
                newSip.syncUpdatedAt = SyncProtocol.nowIsoUtc();
                if (currentDb.sips == null) {
                    currentDb.sips = new java.util.ArrayList<>();
                }
                currentDb.sips.add(newSip);

                JsonObject postBody = new JsonObject();
                postBody.addProperty("action", "addSip");

                JsonObject sipObj = new JsonObject();
                sipObj.addProperty("fundName", newSip.fundName);
                sipObj.addProperty("role", newSip.role);
                sipObj.addProperty("currentSip", newSip.currentSip);
                sipObj.addProperty("currentMonth", newSip.currentMonth);
                sipObj.addProperty("currentStatus", newSip.currentStatus);
                sipObj.addProperty("nextSip", newSip.nextSip);
                sipObj.addProperty("nextMonth", newSip.nextMonth);
                sipObj.addProperty("nextStatus", newSip.nextStatus);
                sipObj.addProperty("bankAccount", newSip.bankAccount);
                sipObj.addProperty("platform", newSip.platform);
                sipObj.addProperty("syncId", newSip.syncId);
                sipObj.addProperty("syncUpdatedAt", newSip.syncUpdatedAt);
                postBody.add("sip", sipObj);
                return gson.toJson(postBody);
            }
        });
    }

    public void deleteSip(String fundName, DataCallback callback) {
        stageLocalRawMutation(callback, new LocalRawActionBuilder() {
            @Override
            public String validate(FinanceDatabase currentDb) {
                if (fundName == null || fundName.trim().isEmpty()) {
                    return "SIP fund name is required";
                }
                if (currentDb == null || currentDb.sips == null) {
                    return "No SIPs found in database";
                }
                boolean found = false;
                for (SipItem s : currentDb.sips) {
                    if (s != null && s.fundName != null && s.fundName.trim().equalsIgnoreCase(fundName.trim())) {
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    return "SIP for '" + fundName + "' does not exist or was already deleted";
                }
                return null;
            }

            @Override
            public String buildActionJsonAndApplyOptimistic(FinanceDatabase currentDb) {
                java.util.Iterator<SipItem> it = currentDb.sips.iterator();
                while (it.hasNext()) {
                    SipItem s = it.next();
                    if (s != null && s.fundName != null && s.fundName.trim().equalsIgnoreCase(fundName.trim())) {
                        it.remove();
                        break;
                    }
                }
                JsonObject postBody = new JsonObject();
                postBody.addProperty("action", "deleteSip");
                postBody.addProperty("fundName", fundName);
                return postBody.toString();
            }
        });
    }

    private Holding findMatchingHoldingForMfTx(FinanceDatabase currentDb, MutualFundTransaction mfTx) {
        if (currentDb == null || currentDb.holdings == null || mfTx == null) return null;
        String tCode = mfTx.schemeCode != null ? mfTx.schemeCode.trim() : "";
        String tId = mfTx.schemeId != null ? mfTx.schemeId.trim() : "";
        String tName = mfTx.schemeName != null ? mfTx.schemeName.trim() : "";
        String tSavings = mfTx.subCategory != null ? mfTx.subCategory.trim() : "";
        String tPlatform = mfTx.platform != null ? mfTx.platform.trim() : "";

        // Prefer exact scheme + savingsType + platform match (handles same scheme across Family/Emergency buckets)
        for (Holding h : currentDb.holdings) {
            if (h == null) continue;
            boolean schemeMatch = (!tCode.isEmpty() && h.schemeCode != null && tCode.equalsIgnoreCase(h.schemeCode.trim()))
                    || (!tId.isEmpty() && h.schemeId != null && tId.equalsIgnoreCase(h.schemeId.trim()))
                    || (!tName.isEmpty() && h.schemeName != null && tName.equalsIgnoreCase(h.schemeName.trim()));
            if (!schemeMatch) continue;
            boolean bucketMatch = tSavings.isEmpty() || h.savingsType == null || h.savingsType.trim().isEmpty()
                    || tSavings.equalsIgnoreCase(h.savingsType.trim());
            boolean platMatch = tPlatform.isEmpty() || h.source == null || h.source.trim().isEmpty()
                    || tPlatform.equalsIgnoreCase(h.source.trim());
            if (bucketMatch && platMatch) return h;
        }
        // Fallback match by scheme only
        for (Holding h : currentDb.holdings) {
            if (h == null) continue;
            if ((!tCode.isEmpty() && h.schemeCode != null && tCode.equalsIgnoreCase(h.schemeCode.trim()))
                    || (!tId.isEmpty() && h.schemeId != null && tId.equalsIgnoreCase(h.schemeId.trim()))
                    || (!tName.isEmpty() && h.schemeName != null && tName.equalsIgnoreCase(h.schemeName.trim()))) {
                return h;
            }
        }
        return null;
    }

    private void applyMfTxEffectToHoldings(FinanceDatabase currentDb, MutualFundTransaction mfTx, boolean reverse) {
        if (currentDb == null || mfTx == null) return;
        if (currentDb.holdings == null) {
            currentDb.holdings = new java.util.ArrayList<>();
        }
        double deltaUnits = reverse ? -mfTx.units : mfTx.units;
        if (Math.abs(deltaUnits) <= 0.00001) return;

        double txCost = mfTx.actualInvested > 0
                ? mfTx.actualInvested
                : (mfTx.amount != 0 ? Math.abs(mfTx.amount) : (Math.abs(mfTx.units) * mfTx.nav));
        Holding matchedHolding = findMatchingHoldingForMfTx(currentDb, mfTx);

        if (matchedHolding != null) {
            double prevUnits = matchedHolding.units;
            double newUnits = prevUnits + deltaUnits;
            if (newUnits <= 0.0001) {
                currentDb.holdings.remove(matchedHolding);
                return;
            }
            if (deltaUnits < 0) {
                if (!reverse) {
                    double ratio = prevUnits > 0 ? (newUnits / prevUnits) : 1.0;
                    matchedHolding.investedValue = Math.max(0.0, matchedHolding.investedValue * ratio);
                } else {
                    matchedHolding.investedValue = Math.max(0.0, matchedHolding.investedValue - txCost);
                }
            } else {
                if (!reverse) {
                    matchedHolding.investedValue += txCost;
                } else {
                    double restoreNav = matchedHolding.avgBuyingNav > 0 ? matchedHolding.avgBuyingNav : mfTx.nav;
                    matchedHolding.investedValue += Math.abs(deltaUnits) * restoreNav;
                }
            }
            matchedHolding.units = newUnits;
            matchedHolding.avgBuyingNav = newUnits > 0 ? (matchedHolding.investedValue / newUnits) : matchedHolding.avgBuyingNav;
            double unitPrice = matchedHolding.nav > 0 ? matchedHolding.nav : mfTx.nav;
            if (unitPrice > 0) matchedHolding.currentValue = newUnits * unitPrice;
            matchedHolding.returns = matchedHolding.currentValue - matchedHolding.investedValue;
            matchedHolding.absReturn = matchedHolding.investedValue > 0 ? (matchedHolding.returns / matchedHolding.investedValue) * 100.0 : 0.0;
        } else if (deltaUnits > 0.0001) {
            Holding h = new Holding();
            h.schemeName = mfTx.schemeName != null ? mfTx.schemeName : "";
            h.schemeCode = mfTx.schemeCode != null ? mfTx.schemeCode : "";
            h.schemeId = mfTx.schemeId != null ? mfTx.schemeId : "";
            h.category = mfTx.fundCategory != null ? mfTx.fundCategory : "Equity";
            h.subCategory = mfTx.fundSubCategory != null ? mfTx.fundSubCategory : "Small Cap";
            h.savingsType = mfTx.subCategory != null ? mfTx.subCategory : "Mutual Fund";
            h.source = mfTx.platform != null ? mfTx.platform : "Groww";
            h.units = deltaUnits;
            h.nav = mfTx.nav;
            h.avgBuyingNav = mfTx.nav > 0 ? mfTx.nav : (txCost > 0 ? (txCost / deltaUnits) : 0.0);
            h.investedValue = (!reverse && txCost > 0) ? txCost : (h.avgBuyingNav * deltaUnits);
            h.currentValue = mfTx.nav > 0 ? (deltaUnits * mfTx.nav) : h.investedValue;
            h.returns = h.currentValue - h.investedValue;
            h.absReturn = h.investedValue > 0 ? (h.returns / h.investedValue) * 100.0 : 0.0;
            currentDb.holdings.add(h);
        }
    }

    public void addMutualFundTransaction(MutualFundTransaction mfTx, DataCallback callback) {
        stageLocalRawMutation(callback, new LocalRawActionBuilder() {
            @Override
            public String validate(FinanceDatabase currentDb) {
                if (mfTx == null || mfTx.schemeName == null || mfTx.schemeName.trim().isEmpty()) {
                    return "Mutual fund scheme name is required";
                }
                if (mfTx.units == 0) {
                    return "Units must not be zero";
                }
                if (mfTx.date == null || mfTx.date.trim().isEmpty()) {
                    return "Transaction date is required";
                }
                if (mfTx.units < 0) {
                    Holding h = findMatchingHoldingForMfTx(currentDb, mfTx);
                    if (h != null && h.units < Math.abs(mfTx.units) - 0.0001) {
                        return "Insufficient units to redeem: holding has " + h.units + " units, cannot redeem " + Math.abs(mfTx.units);
                    }
                }
                return null;
            }

            @Override
            public String buildActionJsonAndApplyOptimistic(FinanceDatabase currentDb) {
                if (mfTx.syncId == null || mfTx.syncId.trim().isEmpty()) {
                    mfTx.syncId = SyncProtocol.newSyncId();
                }
                if (mfTx.syncUpdatedAt == null || mfTx.syncUpdatedAt.trim().isEmpty()) {
                    mfTx.syncUpdatedAt = SyncProtocol.nowIsoUtc();
                }
                boolean isRedeem = mfTx.units < 0;

                if (currentDb.mutualFundTransactions == null) {
                    currentDb.mutualFundTransactions = new java.util.ArrayList<>();
                }
                currentDb.mutualFundTransactions.add(0, mfTx);
                applyMfTxEffectToHoldings(currentDb, mfTx, false);

                JsonObject payload = new JsonObject();
                payload.addProperty("action", "addMutualFundTransaction");
                JsonObject txObj = new JsonObject();
                txObj.addProperty("schemeName", mfTx.schemeName != null ? mfTx.schemeName : "");
                txObj.addProperty("schemeId", mfTx.schemeId != null ? mfTx.schemeId : "");
                txObj.addProperty("schemeCode", mfTx.schemeCode != null ? mfTx.schemeCode : "");
                txObj.addProperty("date", mfTx.date);
                txObj.addProperty("fundCategory", mfTx.fundCategory != null ? mfTx.fundCategory : "Equity");
                txObj.addProperty("fundSubCategory", mfTx.fundSubCategory != null ? mfTx.fundSubCategory : "Small Cap");
                txObj.addProperty("platform", mfTx.platform != null ? mfTx.platform : "Groww");
                txObj.addProperty("subCategory", mfTx.subCategory != null ? mfTx.subCategory : "Mutual Fund");
                txObj.addProperty("folioNumber", mfTx.folioNumber != null ? mfTx.folioNumber : "");
                txObj.addProperty("isRedeem", isRedeem);
                if (isRedeem) {
                    txObj.addProperty("amount", "");
                    txObj.addProperty("actualInvested", "");
                } else {
                    if (mfTx.amount != 0) {
                        txObj.addProperty("amount", mfTx.amount);
                    } else {
                        txObj.addProperty("amount", "");
                    }
                    if (mfTx.actualInvested != 0) {
                        txObj.addProperty("actualInvested", mfTx.actualInvested);
                    } else if (mfTx.amount != 0) {
                        txObj.addProperty("actualInvested", mfTx.amount);
                    } else {
                        txObj.addProperty("actualInvested", "");
                    }
                }
                txObj.addProperty("units", mfTx.units);
                txObj.addProperty("nav", mfTx.nav);
                txObj.addProperty("investedRedeemedAmount", "");
                txObj.addProperty("syncId", mfTx.syncId);
                txObj.addProperty("syncUpdatedAt", mfTx.syncUpdatedAt);
                payload.add("transaction", txObj);
                return gson.toJson(payload);
            }
        });
    }

    public void deleteMutualFundTransaction(MutualFundTransaction mfTx, DataCallback callback) {
        stageLocalRawMutation(callback, new LocalRawActionBuilder() {
            @Override
            public String validate(FinanceDatabase currentDb) {
                if (mfTx == null) {
                    return "Mutual fund transaction is required";
                }
                if (currentDb == null || currentDb.mutualFundTransactions == null || currentDb.mutualFundTransactions.isEmpty()) {
                    return "No mutual fund transactions found";
                }
                return null;
            }

            @Override
            public String buildActionJsonAndApplyOptimistic(FinanceDatabase currentDb) {
                boolean removed = false;
                if (SyncProtocol.isValidSyncId(mfTx.syncId)) {
                    java.util.Iterator<MutualFundTransaction> it = currentDb.mutualFundTransactions.iterator();
                    while (it.hasNext()) {
                        MutualFundTransaction cur = it.next();
                        if (cur != null && cur.syncId != null && mfTx.syncId.trim().equalsIgnoreCase(cur.syncId.trim())) {
                            it.remove();
                            removed = true;
                            break;
                        }
                    }
                }
                if (!removed) {
                    java.util.Iterator<MutualFundTransaction> it = currentDb.mutualFundTransactions.iterator();
                    while (it.hasNext()) {
                        MutualFundTransaction cur = it.next();
                        if (cur == mfTx || (cur != null
                                && cur.id == mfTx.id
                                && (cur.schemeName != null && cur.schemeName.equalsIgnoreCase(mfTx.schemeName != null ? mfTx.schemeName : ""))
                                && Math.abs(cur.units - mfTx.units) <= 0.001
                                && (cur.date != null && cur.date.equals(mfTx.date)))) {
                            it.remove();
                            removed = true;
                            break;
                        }
                    }
                }
                if (removed) {
                    applyMfTxEffectToHoldings(currentDb, mfTx, true);
                }

                JsonObject payload = new JsonObject();
                payload.addProperty("action", "deleteMutualFundTransaction");
                if (mfTx.syncId != null && !mfTx.syncId.trim().isEmpty()) {
                    payload.addProperty("syncId", mfTx.syncId.trim());
                }
                payload.addProperty("id", mfTx.id);
                JsonObject txObj = new JsonObject();
                txObj.addProperty("id", mfTx.id);
                txObj.addProperty("syncId", mfTx.syncId != null ? mfTx.syncId.trim() : "");
                txObj.addProperty("schemeName", mfTx.schemeName != null ? mfTx.schemeName : "");
                txObj.addProperty("schemeId", mfTx.schemeId != null ? mfTx.schemeId : "");
                txObj.addProperty("schemeCode", mfTx.schemeCode != null ? mfTx.schemeCode : "");
                txObj.addProperty("date", mfTx.date != null ? mfTx.date : "");
                txObj.addProperty("folioNumber", mfTx.folioNumber != null ? mfTx.folioNumber : "");
                txObj.addProperty("units", mfTx.units);
                txObj.addProperty("nav", mfTx.nav);
                txObj.addProperty("amount", mfTx.amount);
                txObj.addProperty("actualInvested", mfTx.actualInvested);
                payload.add("transaction", txObj);

                OfflineSyncBridge.stageDeleteMfTransaction(context, mfTx.syncId, gson.toJson(payload));
                return null;
            }
        });
    }

    public void updatePolicy(InsurancePolicy updatedPolicy, DataCallback callback) {
        stageLocalRawMutation(callback, new LocalRawActionBuilder() {
            @Override
            public String validate(FinanceDatabase currentDb) {
                if (updatedPolicy == null || updatedPolicy.policyNumber == null || updatedPolicy.policyNumber.trim().isEmpty()) {
                    return "Policy number is required";
                }
                if (currentDb == null || currentDb.insurance == null) {
                    return "No policies found in database";
                }
                boolean found = false;
                for (InsurancePolicy p : currentDb.insurance) {
                    if (p != null && p.policyNumber != null && p.policyNumber.equalsIgnoreCase(updatedPolicy.policyNumber.trim())) {
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    return "Policy '" + updatedPolicy.policyNumber + "' does not exist in database";
                }
                return null;
            }

            @Override
            public String buildActionJsonAndApplyOptimistic(FinanceDatabase currentDb) {
                String nowIso = SyncProtocol.nowIsoUtc();
                for (InsurancePolicy p : currentDb.insurance) {
                    if (p != null && p.policyNumber != null && p.policyNumber.equalsIgnoreCase(updatedPolicy.policyNumber.trim())) {
                        p.lastPaid = updatedPolicy.lastPaid;
                        p.dueDate = updatedPolicy.dueDate;
                        if (updatedPolicy.installmentsRemaining != null
                                && "0".equals(updatedPolicy.installmentsRemaining.trim())) {
                            p.installmentsRemaining = "0";
                        } else if (p.installmentsRemaining != null && !p.installmentsRemaining.trim().isEmpty()) {
                            try {
                                int cur = Integer.parseInt(p.installmentsRemaining.trim());
                                if (cur > 0) p.installmentsRemaining = String.valueOf(cur - 1);
                            } catch (Exception ignored) {}
                        }
                        p.syncUpdatedAt = nowIso;
                        break;
                    }
                }
                JsonObject postBody = new JsonObject();
                postBody.addProperty("action", "updatePolicy");

                JsonObject policyObj = new JsonObject();
                policyObj.addProperty("policyNumber", updatedPolicy.policyNumber);
                policyObj.addProperty("lastPaid", updatedPolicy.lastPaid);
                policyObj.addProperty("dueDate", updatedPolicy.dueDate);
                if (updatedPolicy.installmentsRemaining != null
                        && "0".equals(updatedPolicy.installmentsRemaining.trim())) {
                    policyObj.addProperty("installmentsRemaining", "0");
                }

                postBody.add("policy", policyObj);
                return gson.toJson(postBody);
            }
        });
    }

    public void addPolicy(InsurancePolicy newPolicy, DataCallback callback) {
        stageLocalRawMutation(callback, new LocalRawActionBuilder() {
            @Override
            public String validate(FinanceDatabase currentDb) {
                if (newPolicy == null || newPolicy.policyNumber == null || newPolicy.policyNumber.trim().isEmpty()) {
                    return "Policy number is required";
                }
                if (currentDb != null && currentDb.insurance != null) {
                    for (InsurancePolicy p : currentDb.insurance) {
                        if (p != null && p.policyNumber != null && p.policyNumber.equalsIgnoreCase(newPolicy.policyNumber.trim())) {
                            return "A policy with number '" + newPolicy.policyNumber + "' already exists";
                        }
                    }
                }
                return null;
            }

            @Override
            public String buildActionJsonAndApplyOptimistic(FinanceDatabase currentDb) {
                if (newPolicy.syncId == null || newPolicy.syncId.trim().isEmpty()) {
                    newPolicy.syncId = SyncProtocol.newSyncId();
                }
                newPolicy.syncUpdatedAt = SyncProtocol.nowIsoUtc();
                if (currentDb.insurance == null) {
                    currentDb.insurance = new java.util.ArrayList<>();
                }
                currentDb.insurance.add(newPolicy);

                JsonObject postBody = new JsonObject();
                postBody.addProperty("action", "addPolicy");

                JsonObject policyObj = new JsonObject();
                policyObj.addProperty("policyNumber", newPolicy.policyNumber);
                policyObj.addProperty("birthDate", newPolicy.birthDate != null ? newPolicy.birthDate : "05/05/2000");
                policyObj.addProperty("premiumAmount", newPolicy.premiumAmount);
                policyObj.addProperty("lastPaid", newPolicy.lastPaid);
                policyObj.addProperty("dueDate", newPolicy.dueDate);
                policyObj.addProperty("lastDate", newPolicy.lastDate != null ? newPolicy.lastDate : "");
                policyObj.addProperty("installmentsRemaining", newPolicy.installmentsRemaining != null ? newPolicy.installmentsRemaining : "");
                policyObj.addProperty("subCategory", newPolicy.subCategory != null ? newPolicy.subCategory : "LIC Policies");
                policyObj.addProperty("category", newPolicy.category != null ? newPolicy.category : "Savings");
                policyObj.addProperty("id", newPolicy.id != null ? newPolicy.id : "");
                policyObj.addProperty("password", newPolicy.password != null ? newPolicy.password : "");
                policyObj.addProperty("sumAssured", newPolicy.sumAssured);
                policyObj.addProperty("notes", newPolicy.notes != null ? newPolicy.notes : "");
                policyObj.addProperty("syncId", newPolicy.syncId);
                policyObj.addProperty("syncUpdatedAt", newPolicy.syncUpdatedAt);

                postBody.add("policy", policyObj);
                return gson.toJson(postBody);
            }
        });
    }

    public void addCreditCard(CreditCard newCard, DataCallback callback) {
        stageLocalRawMutation(callback, new LocalRawActionBuilder() {
            @Override
            public String validate(FinanceDatabase currentDb) {
                if (newCard == null || newCard.cardName == null || newCard.cardName.trim().isEmpty()) {
                    return "Credit card name is required";
                }
                if (currentDb != null && currentDb.creditCards != null) {
                    for (CreditCard c : currentDb.creditCards) {
                        if (c != null && c.cardName != null && c.cardName.trim().equalsIgnoreCase(newCard.cardName.trim())) {
                            return "A credit card named '" + newCard.cardName + "' already exists";
                        }
                    }
                }
                return null;
            }

            @Override
            public String buildActionJsonAndApplyOptimistic(FinanceDatabase currentDb) {
                if (newCard.syncId == null || newCard.syncId.trim().isEmpty()) {
                    newCard.syncId = SyncProtocol.newSyncId();
                }
                newCard.syncUpdatedAt = SyncProtocol.nowIsoUtc();
                newCard.status = newCard.billedAmount > 0.01 ? "Unpaid" : "Paid";
                if (currentDb.creditCards == null) {
                    currentDb.creditCards = new java.util.ArrayList<>();
                }
                currentDb.creditCards.add(newCard);

                JsonObject postBody = new JsonObject();
                postBody.addProperty("action", "addCreditCard");

                JsonObject cardObj = new JsonObject();
                cardObj.addProperty("cardName", newCard.cardName);
                cardObj.addProperty("dueDate", newCard.dueDate);
                cardObj.addProperty("billedAmount", newCard.billedAmount);
                cardObj.addProperty("syncId", newCard.syncId);
                cardObj.addProperty("syncUpdatedAt", newCard.syncUpdatedAt);

                postBody.add("card", cardObj);
                return gson.toJson(postBody);
            }
        });
    }

    public void updateCreditCard(CreditCard updatedCard, DataCallback callback) {
        stageLocalRawMutation(callback, new LocalRawActionBuilder() {
            @Override
            public String validate(FinanceDatabase currentDb) {
                if (updatedCard == null || updatedCard.cardName == null || updatedCard.cardName.trim().isEmpty()) {
                    return "Credit card name is required";
                }
                if (currentDb == null || currentDb.creditCards == null) {
                    return "No credit cards found in database";
                }
                boolean found = false;
                for (CreditCard c : currentDb.creditCards) {
                    if (c != null && c.cardName != null && c.cardName.trim().equalsIgnoreCase(updatedCard.cardName.trim())) {
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    return "Credit card '" + updatedCard.cardName + "' does not exist in database";
                }
                return null;
            }

            @Override
            public String buildActionJsonAndApplyOptimistic(FinanceDatabase currentDb) {
                String nowIso = SyncProtocol.nowIsoUtc();
                for (CreditCard c : currentDb.creditCards) {
                    if (c != null && c.cardName != null && c.cardName.trim().equalsIgnoreCase(updatedCard.cardName.trim())) {
                        c.dueDate = updatedCard.dueDate;
                        c.billedAmount = updatedCard.billedAmount;
                        c.status = updatedCard.billedAmount > 0.01 ? "Unpaid" : "Paid";
                        c.syncUpdatedAt = nowIso;
                        break;
                    }
                }
                JsonObject postBody = new JsonObject();
                postBody.addProperty("action", "updateCreditCard");

                JsonObject cardObj = new JsonObject();
                cardObj.addProperty("cardName", updatedCard.cardName);
                cardObj.addProperty("dueDate", updatedCard.dueDate);
                cardObj.addProperty("billedAmount", updatedCard.billedAmount);

                postBody.add("card", cardObj);
                return gson.toJson(postBody);
            }
        });
    }

    public void markCreditCardBillGenerated(CreditCard card, DataCallback callback) {
        stageLocalRawMutation(callback, new LocalRawActionBuilder() {
            private double unbilledToBill = 0.0;

            @Override
            public String validate(FinanceDatabase currentDb) {
                if (card == null || card.cardName == null || card.cardName.trim().isEmpty()) {
                    return "Credit card name is required";
                }
                if (currentDb == null || currentDb.creditCards == null) {
                    return "No credit cards found in database";
                }
                CreditCard found = null;
                for (CreditCard c : currentDb.creditCards) {
                    if (c != null && c.cardName != null && c.cardName.trim().equalsIgnoreCase(card.cardName.trim())) {
                        found = c;
                        break;
                    }
                }
                if (found == null) {
                    return "Credit card '" + card.cardName + "' does not exist in database";
                }
                if (found.unbilledAmount <= 0) {
                    return "Credit card '" + card.cardName + "' has no unbilled amount (current unbilled: 0)";
                }
                unbilledToBill = found.unbilledAmount;
                return null;
            }

            @Override
            public String buildActionJsonAndApplyOptimistic(FinanceDatabase currentDb) {
                String nowIso = SyncProtocol.nowIsoUtc();
                for (CreditCard c : currentDb.creditCards) {
                    if (c != null && c.cardName != null && c.cardName.trim().equalsIgnoreCase(card.cardName.trim())) {
                        c.billedAmount += unbilledToBill;
                        c.unbilledAmount = 0.0;
                        c.status = c.billedAmount > 0.01 ? "Unpaid" : "Paid";
                        c.syncUpdatedAt = nowIso;
                        break;
                    }
                }
                JsonObject postBody = new JsonObject();
                postBody.addProperty("action", "markCreditCardBillGenerated");

                JsonObject cardObj = new JsonObject();
                cardObj.addProperty("cardName", card.cardName);
                cardObj.addProperty("unbilledAmount", unbilledToBill);
                postBody.add("card", cardObj);
                return gson.toJson(postBody);
            }
        });
    }

    public void markCreditCardPaid(CreditCard cardToPay, DataCallback callback) {
        stageLocalRawMutation(callback, new LocalRawActionBuilder() {
            @Override
            public String validate(FinanceDatabase currentDb) {
                if (cardToPay == null || cardToPay.cardName == null || cardToPay.cardName.trim().isEmpty()) {
                    return "Credit card name is required";
                }
                if (currentDb == null || currentDb.creditCards == null) {
                    return "No credit cards found in database";
                }
                CreditCard found = null;
                for (CreditCard c : currentDb.creditCards) {
                    if (c != null && c.cardName != null && c.cardName.trim().equalsIgnoreCase(cardToPay.cardName.trim())) {
                        found = c;
                        break;
                    }
                }
                if (found == null) {
                    return "Credit card '" + cardToPay.cardName + "' does not exist in database";
                }
                if (found.billedAmount <= 0) {
                    return "Credit card '" + cardToPay.cardName + "' is already paid (billed amount is 0)";
                }
                return null;
            }

            @Override
            public String buildActionJsonAndApplyOptimistic(FinanceDatabase currentDb) {
                String todayStr = new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(new Date());
                String nowIso = SyncProtocol.nowIsoUtc();
                for (CreditCard c : currentDb.creditCards) {
                    if (c != null && c.cardName != null && c.cardName.trim().equalsIgnoreCase(cardToPay.cardName.trim())) {
                        c.billedAmount = 0.0;
                        c.status = "Paid";
                        c.lastPaid = todayStr;
                        if (c.dueDate != null && !c.dueDate.trim().isEmpty()) {
                            java.time.LocalDate parsedDue = com.samiy.financemanager.core.FinanceCoreMath.parseFlexibleDate(c.dueDate);
                            if (parsedDue != null) {
                                c.dueDate = parsedDue.plusMonths(1).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US));
                            }
                        }
                        c.syncUpdatedAt = nowIso;
                        break;
                    }
                }
                JsonObject postBody = new JsonObject();
                postBody.addProperty("action", "markCreditCardPaid");

                JsonObject cardObj = new JsonObject();
                cardObj.addProperty("cardName", cardToPay.cardName);
                postBody.add("card", cardObj);
                return gson.toJson(postBody);
            }
        });
    }

    public void addGoal(GoalItem newGoal, DataCallback callback) {
        stageLocalRawMutation(callback, new LocalRawActionBuilder() {
            @Override
            public String validate(FinanceDatabase currentDb) {
                if (newGoal == null || newGoal.name == null || newGoal.name.trim().isEmpty()) {
                    return "Goal name is required";
                }
                if (currentDb != null && currentDb.goals != null) {
                    for (GoalItem existing : currentDb.goals) {
                        if (existing != null && existing.name != null && existing.name.trim().equalsIgnoreCase(newGoal.name.trim())) {
                            return "A goal named '" + newGoal.name + "' already exists";
                        }
                    }
                    String allocError = CalculationEngine.validateGoalAllocations(newGoal, currentDb.goals);
                    if (allocError != null) {
                        return allocError;
                    }
                }
                return null;
            }

            @Override
            public String buildActionJsonAndApplyOptimistic(FinanceDatabase currentDb) {
                if (newGoal.syncId == null || newGoal.syncId.trim().isEmpty()) {
                    newGoal.syncId = SyncProtocol.newSyncId();
                }
                newGoal.syncUpdatedAt = SyncProtocol.nowIsoUtc();
                if (currentDb.goals == null) {
                    currentDb.goals = new java.util.ArrayList<>();
                }
                currentDb.goals.add(newGoal);

                JsonObject postBody = new JsonObject();
                postBody.addProperty("action", "addGoal");

                JsonObject goalObj = new JsonObject();
                goalObj.addProperty("name", newGoal.name);
                goalObj.addProperty("targetAmount", newGoal.targetAmount);
                goalObj.addProperty("currentAmount", newGoal.currentAmount);
                goalObj.addProperty("contributionJson", newGoal.contributionJson != null ? newGoal.contributionJson : "{}");
                goalObj.addProperty("syncId", newGoal.syncId);
                goalObj.addProperty("syncUpdatedAt", newGoal.syncUpdatedAt);

                postBody.add("goal", goalObj);
                return gson.toJson(postBody);
            }
        });
    }

    public void updateGoal(String oldGoalName, GoalItem updatedGoal, DataCallback callback) {
        stageLocalRawMutation(callback, new LocalRawActionBuilder() {
            @Override
            public String validate(FinanceDatabase currentDb) {
                if (updatedGoal == null || updatedGoal.name == null || updatedGoal.name.trim().isEmpty()) {
                    return "Goal name is required";
                }
                if (oldGoalName == null || oldGoalName.trim().isEmpty()) {
                    return "Original goal name is required";
                }
                if (currentDb == null || currentDb.goals == null) {
                    return "No goals found in database";
                }
                boolean foundOld = false;
                java.util.List<GoalItem> otherGoals = new java.util.ArrayList<>();
                for (GoalItem existing : currentDb.goals) {
                    if (existing != null && existing.name != null) {
                        if (existing.name.trim().equalsIgnoreCase(oldGoalName.trim())) {
                            foundOld = true;
                        } else {
                            otherGoals.add(existing);
                            if (existing.name.trim().equalsIgnoreCase(updatedGoal.name.trim())) {
                                return "A goal named '" + updatedGoal.name + "' already exists";
                            }
                        }
                    }
                }
                if (!foundOld) {
                    return "Goal '" + oldGoalName + "' does not exist in database";
                }
                String allocError = CalculationEngine.validateGoalAllocations(updatedGoal, otherGoals);
                if (allocError != null) {
                    return allocError;
                }
                return null;
            }

            @Override
            public String buildActionJsonAndApplyOptimistic(FinanceDatabase currentDb) {
                String nowIso = SyncProtocol.nowIsoUtc();
                for (GoalItem existing : currentDb.goals) {
                    if (existing != null && existing.name != null && existing.name.trim().equalsIgnoreCase(oldGoalName.trim())) {
                        existing.name = updatedGoal.name;
                        existing.targetAmount = updatedGoal.targetAmount;
                        existing.currentAmount = updatedGoal.currentAmount;
                        existing.contributionJson = updatedGoal.contributionJson != null ? updatedGoal.contributionJson : "{}";
                        existing.syncUpdatedAt = nowIso;
                        break;
                    }
                }

                JsonObject postBody = new JsonObject();
                postBody.addProperty("action", "updateGoal");
                postBody.addProperty("oldName", oldGoalName);

                JsonObject goalObj = new JsonObject();
                goalObj.addProperty("name", updatedGoal.name);
                goalObj.addProperty("targetAmount", updatedGoal.targetAmount);
                goalObj.addProperty("currentAmount", updatedGoal.currentAmount);
                goalObj.addProperty("contributionJson", updatedGoal.contributionJson != null ? updatedGoal.contributionJson : "{}");

                postBody.add("goal", goalObj);
                return gson.toJson(postBody);
            }
        });
    }

    public void deleteGoal(String goalName, DataCallback callback) {
        stageLocalRawMutation(callback, new LocalRawActionBuilder() {
            @Override
            public String validate(FinanceDatabase currentDb) {
                if (goalName == null || goalName.trim().isEmpty()) {
                    return "Goal name is required";
                }
                if (currentDb == null || currentDb.goals == null) {
                    return "No goals found in database";
                }
                boolean found = false;
                for (GoalItem g : currentDb.goals) {
                    if (g != null && g.name != null && g.name.trim().equalsIgnoreCase(goalName.trim())) {
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    return "Goal '" + goalName + "' does not exist or was already deleted";
                }
                return null;
            }

            @Override
            public String buildActionJsonAndApplyOptimistic(FinanceDatabase currentDb) {
                java.util.Iterator<GoalItem> it = currentDb.goals.iterator();
                while (it.hasNext()) {
                    GoalItem g = it.next();
                    if (g != null && g.name != null && g.name.trim().equalsIgnoreCase(goalName.trim())) {
                        it.remove();
                        break;
                    }
                }
                JsonObject postBody = new JsonObject();
                postBody.addProperty("action", "deleteGoal");
                postBody.addProperty("name", goalName);
                return gson.toJson(postBody);
            }
        });
    }

    private void checkJsonResponseForError(String jsonStr) throws Exception {
        if (jsonStr == null || jsonStr.trim().isEmpty()) return;
        try {
            com.google.gson.JsonElement el = com.google.gson.JsonParser.parseString(jsonStr);
            if (el != null && el.isJsonObject()) {
                JsonObject obj = el.getAsJsonObject();
                if (obj.has("status") && "error".equalsIgnoreCase(obj.get("status").getAsString())) {
                    String msg = obj.has("message") ? obj.get("message").getAsString() : "Error from Google Sheets";
                    throw new Exception(msg);
                }
            }
        } catch (com.google.gson.JsonSyntaxException ignored) {}
    }

    private void mergeRecentLocalTransactions(FinanceDatabase oldDb, FinanceDatabase newDb) {
        if (oldDb == null || oldDb.transactions == null || newDb == null || newDb.transactions == null) {
            return;
        }
        long now = System.currentTimeMillis();
        boolean hasBatchPending = OfflineSyncBridge.hasBatchPending(context);
        for (Transaction oldTx : oldDb.transactions) {
            boolean isRecentLocal = (oldTx.id > 1000000000000L && (now - oldTx.id) < 180000) ||
                    (hasBatchPending && (oldTx.id < 0 || SyncProtocol.SYNC_STATE_DIRTY.equalsIgnoreCase(oldTx.syncState)));
            if (isRecentLocal) {
                boolean foundInNew = false;
                for (Transaction newTx : newDb.transactions) {
                    if (isSameTransaction(oldTx, newTx)) {
                        foundInNew = true;
                        if (newTx.net == 0 && oldTx.net != 0) {
                            newTx.net = oldTx.net;
                        }
                        if (newTx.remainder == 0 && oldTx.remainder != 0) {
                            newTx.remainder = oldTx.remainder;
                        }
                        if ((newTx.taggedCreditCard == null || newTx.taggedCreditCard.trim().isEmpty()) &&
                                oldTx.taggedCreditCard != null && !oldTx.taggedCreditCard.trim().isEmpty()) {
                            newTx.taggedCreditCard = oldTx.taggedCreditCard;
                        }
                        break;
                    }
                }
                if (!foundInNew) {
                    newDb.transactions.add(0, oldTx);
                }
            }
        }
    }

    private boolean isSameTransaction(Transaction a, Transaction b) {
        if (a == null || b == null) return false;
        if (SyncProtocol.isValidSyncId(a.syncId) && SyncProtocol.isValidSyncId(b.syncId)
                && a.syncId.equalsIgnoreCase(b.syncId)) {
            return true;
        }
        boolean sameDate = isSameString(a.date, b.date);
        boolean sameCredit = Math.abs(a.credit - b.credit) < 0.01;
        double aDebit = a.debit != 0 ? a.debit : (a.debitWithoutSign > 0 ? -a.debitWithoutSign : 0);
        double bDebit = b.debit != 0 ? b.debit : (b.debitWithoutSign > 0 ? -b.debitWithoutSign : 0);
        boolean sameDebit = Math.abs(aDebit - bDebit) < 0.01;
        boolean sameSubCat = isSameString(a.subCategory, b.subCategory);
        boolean sameAccount = isSameString(a.account, b.account);
        boolean sameLoans = isSameString(a.loans, b.loans);
        return sameDate && sameCredit && sameDebit && sameSubCat && sameAccount && sameLoans;
    }

    private boolean isSameString(String s1, String s2) {
        String str1 = s1 != null ? s1.trim() : "";
        String str2 = s2 != null ? s2.trim() : "";
        return str1.equalsIgnoreCase(str2);
    }

    private void applyCreditCardTransactionEffect(FinanceDatabase db, String cardName, Transaction tx) {
        if (db == null || db.creditCards == null || cardName == null || tx == null) return;
        for (CreditCard card : db.creditCards) {
            if (card != null && card.cardName != null && card.cardName.trim().equalsIgnoreCase(cardName.trim())) {
                boolean offsetUnbilled = tx.isOffsetUnbilled();
                if (offsetUnbilled) {
                    double delta = 0.0;
                    if (tx.debitWithoutSign > 0) delta += tx.debitWithoutSign;
                    else if (tx.debit < 0) delta += Math.abs(tx.debit);
                    if (tx.credit > 0) delta -= tx.credit;
                    if (delta == 0 && tx.net != 0) {
                        delta = -tx.net;
                    }
                    double newUnbilled = card.unbilledAmount + delta;
                    if (card.unbilledAmount >= 0 && newUnbilled < 0) newUnbilled = 0;
                    card.unbilledAmount = Math.round(newUnbilled * 100.0) / 100.0;
                } else {
                    // Offset Billed Amount
                    double creditAmount = tx.credit > 0 ? tx.credit : (tx.net > 0 ? tx.net : 0);
                    double newBilled = card.billedAmount - creditAmount;
                    if (newBilled <= 0 || Math.abs(creditAmount - card.billedAmount) < 0.01) {
                        card.billedAmount = 0.0;
                        card.dueDate = DateTimeHelper.advanceDateByOneMonth(card.dueDate);
                        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
                        sdf.setTimeZone(TimeZone.getTimeZone("Asia/Kolkata"));
                        card.lastPaid = sdf.format(new Date());
                        card.status = "Paid";
                    } else {
                        card.billedAmount = Math.round(newBilled * 100.0) / 100.0;
                        card.status = "Unpaid";
                    }
                }
                break;
            }
        }
    }

    private void revertCreditCardTransactionEffect(FinanceDatabase db, String cardName, Transaction tx) {
        if (db == null || db.creditCards == null || cardName == null || tx == null) return;
        for (CreditCard card : db.creditCards) {
            if (card != null && card.cardName != null && card.cardName.trim().equalsIgnoreCase(cardName.trim())) {
                boolean offsetUnbilled = tx.isOffsetUnbilled();
                if (offsetUnbilled) {
                    double delta = 0.0;
                    if (tx.debitWithoutSign > 0) delta += tx.debitWithoutSign;
                    else if (tx.debit < 0) delta += Math.abs(tx.debit);
                    if (tx.credit > 0) delta -= tx.credit;
                    if (delta == 0 && tx.net != 0) {
                        delta = -tx.net;
                    }
                    double newUnbilled = card.unbilledAmount - delta;
                    if (newUnbilled < 0) newUnbilled = 0;
                    card.unbilledAmount = Math.round(newUnbilled * 100.0) / 100.0;
                } else {
                    // Reversing effect on Billed Amount
                    double creditAmount = tx.credit > 0 ? tx.credit : (tx.net > 0 ? tx.net : 0);
                    double newBilled = card.billedAmount + creditAmount;
                    boolean wasPaid = (card.billedAmount == 0 || "Paid".equalsIgnoreCase(card.status));
                    card.billedAmount = Math.round(newBilled * 100.0) / 100.0;
                    if (wasPaid) {
                        card.dueDate = DateTimeHelper.rollbackDateByOneMonth(card.dueDate);
                        card.status = "Unpaid";
                    }
                }
                break;
            }
        }
    }

    private String executeHttpGetWithRedirect(String urlStr) throws Exception {
        return OkHttpGasClient.get(urlStr);
    }

    private String executeHttpPost(String urlStr, String jsonBody) throws Exception {
        String resp = OkHttpGasClient.post(urlStr, jsonBody);
        checkJsonResponseForError(resp);
        return resp;
    }

}

