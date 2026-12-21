package com.samiy.financemanager.data

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.samiy.financemanager.BuildConfig
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.core.AmfiNavEngine
import com.samiy.financemanager.core.FinanceCoreJson
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.core.GoogleDriveSyncClient
import com.samiy.financemanager.core.OptimisticActionParser
import com.samiy.financemanager.core.PeerSyncBundle
import com.samiy.financemanager.core.PeerSyncMergeResult
import com.samiy.financemanager.core.PeerSyncProtocol
import com.samiy.financemanager.core.PendingSyncState
import com.samiy.financemanager.core.PinCredential
import com.samiy.financemanager.core.SyncProtocol
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject as KxJsonObject
import kotlinx.serialization.json.JsonPrimitive as KxJsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.samiy.financemanager.data.local.EncryptedCacheHelper
import com.samiy.financemanager.data.local.OfflineSyncBridge
import com.samiy.financemanager.data.model.Account
import com.samiy.financemanager.data.model.BudgetItem
import com.samiy.financemanager.data.model.CategoryItem
import com.samiy.financemanager.data.model.CreditCard
import com.samiy.financemanager.data.model.CurrentCycle
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.GoalItem
import com.samiy.financemanager.data.model.InsurancePolicy
import com.samiy.financemanager.data.model.Loan
import com.samiy.financemanager.data.model.MutualFundTransaction
import com.samiy.financemanager.data.model.SipItem
import com.samiy.financemanager.data.model.Transaction
import com.samiy.financemanager.data.remote.OkHttpGasClient
import com.samiy.financemanager.widget.BudgetWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.IOException
import java.net.URLEncoder
import java.util.Collections
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.round

class FinanceRepository private constructor(context: Context) {

    interface DataCallback {
        fun onLoaded(db: FinanceDatabase?)
        fun onError(error: String?)
    }

    fun interface SyncListener {
        fun onDatabaseSynced(db: FinanceDatabase?)
    }

    interface SyncStatusListener {
        fun onSyncStarted(message: String?)
        fun onSyncFinished(message: String?, isError: Boolean)
    }

    interface QueuedMutation {
        val actionName: String
        fun revalidate(currentDb: FinanceDatabase?): String?
        @Throws(Exception::class)
        fun execute(currentDb: FinanceDatabase?, expectedAccountEmail: String?): FinanceDatabase?
        fun onSuccess(syncedDb: FinanceDatabase?)
        fun onError(errorMessage: String?)
    }

    interface LocalRawActionBuilder {
        fun validate(currentDb: FinanceDatabase?): String?
        @Throws(Exception::class)
        fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String?
    }

    private val appContext: Context = context.applicationContext

    private val executor = Executors.newSingleThreadExecutor()
    private val driveSyncMutex = java.util.concurrent.locks.ReentrantLock()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val hasLiveDatabase = AtomicBoolean(false)
    private val initialCacheLatch = CountDownLatch(1)

    @Volatile
    private var _database: FinanceDatabase? = null

    @Volatile
    private var databaseAccountEmail: String? = null

    @Volatile
    var databaseVersion: Long = 0L
        private set

    private val databaseVersionStateFlow = MutableStateFlow(0L)
    val databaseVersionFlow: StateFlow<Long>
        get() = databaseVersionStateFlow

    private val databaseStateFlow = MutableStateFlow<FinanceDatabase?>(null)
    val databaseFlow: StateFlow<FinanceDatabase?>
        get() = databaseStateFlow

    private val syncListeners = CopyOnWriteArrayList<SyncListener>()
    private val syncStatusListeners = CopyOnWriteArrayList<SyncStatusListener>()

    init {
        executor.execute(::loadLocalCache)
    }

    /**
     * Waits briefly for the initial asynchronous encrypted cache hydration on background threads/tests.
     */
    fun awaitInitialCache(timeoutMs: Long): FinanceDatabase? {
        try {
            initialCacheLatch.await(maxOf(10L, timeoutMs), TimeUnit.MILLISECONDS)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
        return database
    }

    val database: FinanceDatabase?
        get() {
            val email = GoogleAuthManager.getInstance(appContext).currentEmail?.trim()
                ?.takeIf { it.isNotEmpty() } ?: return null
            return _database?.takeIf { email.equals(databaseAccountEmail, ignoreCase = true) }
        }

    @Synchronized
    fun resetAccountDataIfEmailChanged(newEmail: String?) {
        val cleanNew = newEmail?.trim()?.takeIf { it.isNotEmpty() } ?: return
        val prev = EncryptedCacheHelper.readLastAuthEmail(appContext)
        val changedAccount = prev != null && !prev.equals(cleanNew, ignoreCase = true)
        val firstLoginForOtherEmail = prev == null && !GoogleAuthManager.isAuthorizedEmail(cleanNew)
        val databaseOwnerMismatch = databaseAccountEmail != null &&
            !databaseAccountEmail.equals(cleanNew, ignoreCase = true)
        val databaseNeedsReload = databaseOwnerMismatch || (_database != null && databaseAccountEmail == null)
        if (changedAccount || firstLoginForOtherEmail || databaseOwnerMismatch) {
            prev?.let { EncryptedCacheHelper.readPinCredential(appContext, it) }
            OfflineSyncBridge.clearAllAccountData(appContext)
            // Keep scoped cache files of prior accounts, only wipe un-scoped legacy/room & queue metadata
            EncryptedCacheHelper.clearAccountScopedCache(appContext, accountEmail = null)
            hasLiveDatabase.set(false)
        }
        EncryptedCacheHelper.writeLastAuthEmail(appContext, cleanNew)
        if (changedAccount || firstLoginForOtherEmail || databaseNeedsReload || !hasLiveDatabase.get()) {
            val cachedJson = EncryptedCacheHelper.readCacheJson(appContext, cleanNew)
            val target = cachedJson?.let { FinanceCoreJson.decodeOrNull<FinanceDatabase>(it) } ?: FinanceDatabase()
            target.transactions?.let { Collections.sort(it, Transaction.DATE_DESC_COMPARATOR) }
            CalculationEngine.recalculate(target)
            _database = target
            databaseAccountEmail = cleanNew
            databaseStateFlow.value = target
            BudgetWidgetProvider.updateAll(appContext, target)
            notifySyncListeners()
        }
    }

    @Synchronized
    fun onAccountSignedOut() {
        hasLiveDatabase.set(false)
        _database = null
        databaseAccountEmail = null
        databaseStateFlow.value = null
        BudgetWidgetProvider.updateAll(appContext, FinanceDatabase())
        databaseVersion++
        databaseVersionStateFlow.value = databaseVersion
    }

    private fun isCurrentAccount(expectedEmail: String?): Boolean {
        val expected = expectedEmail?.trim().orEmpty()
        val actual = GoogleAuthManager.getInstance(appContext).currentEmail?.trim().orEmpty()
        return expected.isNotEmpty() && actual.equals(expected, ignoreCase = true)
    }

    private fun requireCurrentAccount(expectedEmail: String?) {
        if (!isCurrentAccount(expectedEmail)) {
            throw IllegalStateException("Google account changed while the operation was in progress")
        }
    }

    private fun sanitizeContaminatedPreV68IfNeeded(db: FinanceDatabase, email: String?): Boolean {
        val cleanEmail = email?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        if (GoogleAuthManager.isAuthorizedEmail(cleanEmail)) return false
        val hasUserCoreEntities = !db.accounts.isNullOrEmpty() ||
            !db.transactions.isNullOrEmpty() ||
            !db.holdings.isNullOrEmpty() ||
            !db.creditCards.isNullOrEmpty()
        if (hasUserCoreEntities) return false

        val legacyPolicyIds = setOf("438739536", "2856101499307900", "C321850816", "403779399", "403779398")
        val hasLegacyPolicy = db.insurance?.any { it?.policyNumber?.trim() in legacyPolicyIds } == true
        val hasLegacyGoal = db.goals?.any {
            it?.name.equals("Health And Life Insurance", true) && abs(it.targetAmount - 60000.0) < 0.01
        } == true
        val hasLegacyTracker = db.expenseTracker?.any {
            it?.subCategory.equals("Ishita Loan Repayment", true) || it?.subCategory.equals("Brother LIC Policies", true)
        } == true
        val hasLegacyNumbers = abs((db.portfolioSummary?.currentValuation ?: 0.0) - 385139.11) < 0.01 ||
            abs((db.currentCycle?.totalSpend ?: 0.0) - 24340.28) < 0.01 ||
            abs((db.currentCycle?.budget ?: 0.0) - 54550.0) < 0.01

        if (!hasLegacyPolicy && !hasLegacyGoal && !hasLegacyTracker && !hasLegacyNumbers) return false

        db.insurance?.clear()
        db.goals?.clear()
        db.expenseTracker?.clear()
        db.portfolioSummary = com.samiy.financemanager.data.model.PortfolioSummary()
        db.currentCycle = com.samiy.financemanager.data.model.CurrentCycle()
        CalculationEngine.recalculate(db)
        val prevReset = EncryptedCacheHelper.readWorkspaceResetAtMs(appContext, cleanEmail)
        EncryptedCacheHelper.writeWorkspaceResetAtMs(appContext, cleanEmail, maxOf(System.currentTimeMillis(), prevReset + 1L))
        return true
    }

    @Synchronized
    fun resetLocalWorkspaceForCurrentAccount(): FinanceDatabase {
        val cleanEmail = GoogleAuthManager.getInstance(appContext).currentEmail?.trim()?.takeIf { it.isNotEmpty() }
        OfflineSyncBridge.clearAllAccountData(appContext)
        EncryptedCacheHelper.clearAccountScopedCache(appContext, cleanEmail)
        if (cleanEmail != null) {
            val prevReset = EncryptedCacheHelper.readWorkspaceResetAtMs(appContext, cleanEmail)
            EncryptedCacheHelper.writeWorkspaceResetAtMs(appContext, cleanEmail, maxOf(System.currentTimeMillis(), prevReset + 1L))
        }
        val emptyDb = FinanceDatabase()
        CalculationEngine.recalculate(emptyDb)
        hasLiveDatabase.set(false)
        _database = emptyDb
        databaseAccountEmail = cleanEmail
        if (cleanEmail != null) {
            saveLocalCache()
        }
        databaseStateFlow.value = emptyDb
        notifySyncListeners()
        return emptyDb
    }

    fun refreshLocalClockIfNeeded(): Boolean {
        val cur = database ?: return false
        if (CalculationEngine.refreshCycleClockIfDateChanged(cur)) {
            saveLocalCache()
            notifySyncListeners()
            return true
        }
        return false
    }

    private fun loadLocalCache() {
        val loadEmail = GoogleAuthManager.getInstance(appContext).currentEmail?.trim()?.takeIf { it.isNotEmpty() }
        try {
            if (hasLiveDatabase.get()) return
            val signedInEmail = loadEmail
            var loaded: FinanceDatabase? = null
            if (signedInEmail != null) {
                val cachedJson = EncryptedCacheHelper.readCacheJson(appContext, signedInEmail)
                if (!cachedJson.isNullOrBlank()) {
                    try {
                        loaded = FinanceCoreJson.decodeOrNull<FinanceDatabase>(cachedJson)
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed parsing encrypted cache", e)
                    }
                }
            }
            val target = loaded ?: FinanceDatabase()

            if (signedInEmail != null && loaded == null && GoogleAuthManager.isAuthorizedEmail(signedInEmail)) {
                val roomFallback = OfflineSyncBridge.loadTransactionsFromRoom(appContext)
                if (!roomFallback.isNullOrEmpty()) {
                    target.transactions = ArrayList(roomFallback)
                }
            }

            target.transactions?.let { Collections.sort(it, Transaction.DATE_DESC_COMPARATOR) }
            val scrubbed = sanitizeContaminatedPreV68IfNeeded(target, signedInEmail)
            CalculationEngine.recalculate(target)
            val sameAccount = if (loadEmail == null) {
                GoogleAuthManager.getInstance(appContext).currentEmail.isNullOrBlank()
            } else {
                isCurrentAccount(loadEmail)
            }
            if (!hasLiveDatabase.get() && sameAccount) {
                _database = target
                databaseAccountEmail = loadEmail
                if (scrubbed) saveLocalCache()
                notifySyncListeners()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading local cache", e)
            val sameAccount = if (loadEmail == null) {
                GoogleAuthManager.getInstance(appContext).currentEmail.isNullOrBlank()
            } else {
                isCurrentAccount(loadEmail)
            }
            if (!hasLiveDatabase.get() && sameAccount) {
                val empty = FinanceDatabase().also { CalculationEngine.recalculate(it) }
                _database = empty
                databaseAccountEmail = loadEmail
                databaseStateFlow.value = empty
            }
        } finally {
            initialCacheLatch.countDown()
        }
    }

    @Synchronized
    private fun saveLocalCache() {
        try {
            val cur = _database ?: return
            val email = GoogleAuthManager.getInstance(appContext).currentEmail?.trim()?.takeIf { it.isNotEmpty() }
                ?: return
            if (!email.equals(databaseAccountEmail, ignoreCase = true)) return
            val json = FinanceCoreJson.encode(cur)
            EncryptedCacheHelper.writeCacheJson(appContext, json, email)
            OfflineSyncBridge.mirrorTransactionsToRoom(appContext, cur.transactions) {
                cur === _database &&
                    email.equals(databaseAccountEmail, ignoreCase = true) &&
                    isCurrentAccount(email)
            }
            if (cur === _database &&
                email.equals(databaseAccountEmail, ignoreCase = true) &&
                isCurrentAccount(email)
            ) {
                BudgetWidgetProvider.updateAll(appContext, cur)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error saving local cache", e)
        }
    }

    fun addSyncListener(listener: SyncListener?) {
        if (listener != null && !syncListeners.contains(listener)) {
            syncListeners.add(listener)
        }
    }

    fun removeSyncListener(listener: SyncListener?) {
        if (listener != null) syncListeners.remove(listener)
    }

    fun addSyncStatusListener(listener: SyncStatusListener?) {
        if (listener != null && !syncStatusListeners.contains(listener)) {
            syncStatusListeners.add(listener)
        }
    }

    fun removeSyncStatusListener(listener: SyncStatusListener?) {
        if (listener != null) syncStatusListeners.remove(listener)
    }

    fun notifySyncStarted(message: String?) {
        mainHandler.post {
            for (l in syncStatusListeners) {
                runCatching { l.onSyncStarted(message) }
            }
        }
    }

    fun notifySyncFinished(message: String?, isError: Boolean) {
        mainHandler.post {
            for (l in syncStatusListeners) {
                runCatching { l.onSyncFinished(message, isError) }
            }
        }
    }

    private fun notifySyncListeners() {
        databaseVersion++
        val snapshot = _database
        databaseVersionStateFlow.value = databaseVersion
        databaseStateFlow.value = snapshot
        mainHandler.post {
            for (l in syncListeners) {
                runCatching { l.onDatabaseSynced(snapshot) }
            }
        }
    }

    @Synchronized
    fun applyFreshDatabase(
        freshDb: FinanceDatabase?,
        expectedAccountEmail: String? = GoogleAuthManager.getInstance(appContext).currentEmail
    ): FinanceDatabase? {
        if (freshDb != null) {
            requireCurrentAccount(expectedAccountEmail)
            if (!expectedAccountEmail.equals(databaseAccountEmail, ignoreCase = true)) {
                resetAccountDataIfEmailChanged(expectedAccountEmail)
            }
            val prev = _database
            if (prev != null) {
                if (freshDb.budget.isNullOrEmpty() && !prev.budget.isNullOrEmpty()) {
                    freshDb.budget = prev.budget
                }
                val prevCycle = prev.currentCycle
                if (prevCycle != null) {
                    if (freshDb.currentCycle == null) freshDb.currentCycle = CurrentCycle()
                    if (!prevCycle.receivables.isNullOrEmpty() && freshDb.currentCycle.receivables.isNullOrEmpty()) {
                        freshDb.currentCycle.receivables = prevCycle.receivables
                        freshDb.currentCycle.totalReceivables = prevCycle.totalReceivables
                    }
                }
                mergeRecentLocalTransactions(prev, freshDb)
            }
            val pendingLocal = OfflineSyncBridge.getPendingStateSnapshot(appContext)
            if (!pendingLocal.isEmpty()) {
                applyPendingDeltaToDatabase(freshDb, pendingLocal)
            }
            freshDb.transactions?.let { Collections.sort(it, Transaction.DATE_DESC_COMPARATOR) }
            CalculationEngine.recalculate(freshDb)
            hasLiveDatabase.set(true)
            _database = freshDb
            databaseAccountEmail = expectedAccountEmail?.trim()
            initialCacheLatch.countDown()
            saveLocalCache()
            notifySyncListeners()
        }
        return _database
    }

    private fun extractDatabaseFromResponse(
        resultJson: String?,
        sinceYearRequested: Int = 0,
        expectedAccountEmail: String?
    ): FinanceDatabase? {
        requireCurrentAccount(expectedAccountEmail)
        if (resultJson.isNullOrBlank()) return null
        val root = FinanceCoreJson.LENIENT_JSON.parseToJsonElement(resultJson) as? KxJsonObject ?: return null
        val status = (root["status"] as? KxJsonPrimitive)?.content?.takeIf { it != "null" } ?: ""
        (root["revision"] as? KxJsonPrimitive)?.content?.takeIf { it != "null" }?.let {
            EncryptedCacheHelper.writeDbRevision(appContext, it)
        }
        if ("not_modified".equals(status, ignoreCase = true) && _database != null) {
            EncryptedCacheHelper.writeLastSheetSyncAtMs(appContext, System.currentTimeMillis())
            if (CalculationEngine.refreshCycleClockIfDateChanged(_database)) {
                saveLocalCache()
                notifySyncListeners()
            }
            return _database
        }
        val dataObj = root["data"] as? KxJsonObject
        if (dataObj != null) {
            val freshDb = FinanceCoreJson.LENIENT_JSON.decodeFromJsonElement(FinanceDatabase.serializer(), dataObj)
            val metaObj = root["meta"] as? KxJsonObject
            val partialTx = sinceYearRequested > 1900 &&
                (metaObj?.get("partialTransactions") as? KxJsonPrimitive)?.content == "true"
            val existingTxs = _database?.transactions
            if (partialTx && existingTxs != null && freshDb.transactions != null) {
                freshDb.transactions = SyncProtocol.mergeSinceYearTransactions(
                    existingTxs,
                    freshDb.transactions,
                    sinceYearRequested
                ) { it.resolvedYear }
            }
            val applied = applyFreshDatabase(freshDb, expectedAccountEmail)
            if (applied != null) {
                EncryptedCacheHelper.writeLastSheetSyncAtMs(appContext, System.currentTimeMillis())
            }
            return applied
        } else if ("error".equals(status, ignoreCase = true)) {
            val msg = (root["message"] as? KxJsonPrimitive)?.content?.takeIf { it != "null" }
                ?: "Error from Google Sheets"
            throw Exception(msg)
        }
        return null
    }

    private fun computeIncrementalSinceYear(force: Boolean): Int {
        val cur = _database
        if (force || cur == null) return 0
        val curYear = FinanceCoreMath.currentIstDate().year
        val hasOlderArchive = cur.transactions?.any {
            it != null && it.resolvedYear in 1901..(curYear - 2)
        } == true
        return SyncProtocol.computeIncrementalSinceYear(false, hasOlderArchive, curYear)
    }

    @Synchronized
    private fun applySyncedSips(sips: MutableList<SipItem>, expectedAccountEmail: String?) {
        requireCurrentAccount(expectedAccountEmail)
        val target = ensureInMemoryDatabase()
        target.sips = sips
        CalculationEngine.recalculate(target)
        saveLocalCache()
        notifySyncListeners()
    }

    @Throws(Exception::class)
    @JvmOverloads
    fun performSyncInternal(
        force: Boolean = false,
        expectedAccountEmail: String? = GoogleAuthManager.getInstance(appContext).currentEmail
    ): FinanceDatabase? {
        requireCurrentAccount(expectedAccountEmail)
        ensureInMemoryDatabase()
        if (!GoogleAuthManager.getInstance(appContext).isSheetAuthorized) {
            throw IllegalStateException("Google Sheet sync is enabled only for ${GoogleAuthManager.AUTHORIZED_EMAIL}")
        }
        var knownRevision = if (_database != null && !force) EncryptedCacheHelper.readDbRevision(appContext) else null
        val batchSinceYear = computeIncrementalSinceYear(force)
        if (OfflineSyncBridge.hasBatchPending(appContext)) {
            val batchResp = OfflineSyncBridge.flushBatchSync(
                appContext,
                knownRevision,
                force,
                { payloadJson ->
                    requireCurrentAccount(expectedAccountEmail)
                    val resp = executeHttpPost(GAS_URL, payloadJson)
                    checkJsonResponseForError(resp)
                    resp
                },
                batchSinceYear,
                { isCurrentAccount(expectedAccountEmail) }
            )
            extractDatabaseFromResponse(batchResp, batchSinceYear, expectedAccountEmail)?.let { return it }
        }
        OfflineSyncBridge.flushPendingMutations(
            appContext,
            { payloadJson ->
                requireCurrentAccount(expectedAccountEmail)
                val resp = executeHttpPost(GAS_URL, payloadJson)
                checkJsonResponseForError(resp)
            },
            { isCurrentAccount(expectedAccountEmail) }
        )
        requireCurrentAccount(expectedAccountEmail)

        val ts = System.currentTimeMillis()
        val nonce = UUID.randomUUID().toString().substring(0, 8)
        var url = "$GAS_URL${if (GAS_URL.contains("?")) "&" else "?"}action=all&_t=$ts&_nonce=$nonce"

        var needsMfActualRefresh = false
        val mfList = _database?.mutualFundTransactions
        if (!mfList.isNullOrEmpty()) {
            var hasPositiveAmount = false
            var anyActual = false
            for (m in mfList) {
                if (m != null) {
                    if (!m.isRedeem && m.amount > 0) hasPositiveAmount = true
                    if (m.actualInvested != 0.0) {
                        anyActual = true
                        break
                    }
                }
            }
            needsMfActualRefresh = hasPositiveAmount && !anyActual
        }
        val effectiveForce = force || needsMfActualRefresh
        knownRevision = if (_database != null && !effectiveForce) EncryptedCacheHelper.readDbRevision(appContext) else null
        val sinceYear = computeIncrementalSinceYear(effectiveForce)
        if (!knownRevision.isNullOrEmpty()) {
            url += "&ifRevision=" + URLEncoder.encode(knownRevision, "UTF-8")
        } else if (effectiveForce) {
            url += "&force=1"
        }
        if (sinceYear > 1900) {
            url += "&sinceYear=$sinceYear"
        }

        val resultJson = executeHttpGetWithRedirect(url)
        val parsed = extractDatabaseFromResponse(resultJson, sinceYear, expectedAccountEmail)
        return parsed ?: _database
    }

    @Throws(Exception::class)
    private fun executePostAndSync(
        jsonBody: String,
        expectedAccountEmail: String? = GoogleAuthManager.getInstance(appContext).currentEmail
    ): FinanceDatabase? {
        requireCurrentAccount(expectedAccountEmail)
        val resp: String = try {
            executeHttpPost(GAS_URL, jsonBody)
        } catch (ioEx: IOException) {
            requireCurrentAccount(expectedAccountEmail)
            OfflineSyncBridge.queueOfflineMutation(appContext, "postMutation", jsonBody) {
                isCurrentAccount(expectedAccountEmail)
            }
            throw Exception("Saved offline — will auto-sync when online", ioEx)
        }
        requireCurrentAccount(expectedAccountEmail)
        checkJsonResponseForError(resp)
        var gotFreshDataAndRev = false
        if (resp.isNotBlank()) {
            try {
                val extracted = extractDatabaseFromResponse(resp, expectedAccountEmail = expectedAccountEmail)
                val updatedRev = EncryptedCacheHelper.readDbRevision(appContext)
                if (extracted != null && !updatedRev.isNullOrEmpty()) {
                    gotFreshDataAndRev = true
                }
            } catch (e: Exception) {
                Log.d(TAG, "Could not extract full database directly from POST response: ${e.message}")
            }
        }
        if (gotFreshDataAndRev && OfflineSyncBridge.getPendingCount(appContext) == 0 && _database != null) {
            return _database
        }
        return performSyncInternal(expectedAccountEmail = expectedAccountEmail)
    }

    private fun rejectIfUnauthorized(callback: DataCallback?): Boolean {
        if (GoogleAuthManager.getInstance(appContext).isSignedIn) return false
        mainHandler.post {
            callback?.onError("Sign in with a Google account first")
        }
        return true
    }

    private fun rejectIfSheetSyncDisabled(callback: DataCallback?): Boolean {
        if (GoogleAuthManager.getInstance(appContext).isSheetAuthorized) return false
        mainHandler.post {
            callback?.onError("Google Sheet sync is enabled only for ${GoogleAuthManager.AUTHORIZED_EMAIL}")
        }
        return true
    }

    private fun ensureInMemoryDatabase(): FinanceDatabase {
        val email = GoogleAuthManager.getInstance(appContext).currentEmail?.trim()
            ?.takeIf { it.isNotEmpty() }
        if (email != null && !email.equals(databaseAccountEmail, ignoreCase = true)) {
            resetAccountDataIfEmailChanged(email)
        } else if (_database == null) {
            loadLocalCache()
            if (_database == null) {
                _database = FinanceDatabase()
                databaseAccountEmail = email
            }
        }
        return _database!!
    }

    fun syncWithGoogleSheets(callback: DataCallback?) = syncWithGoogleSheets(false, callback)

    fun syncWithGoogleSheets(force: Boolean, callback: DataCallback?) {
        if (rejectIfSheetSyncDisabled(callback)) return
        val expectedAccountEmail = GoogleAuthManager.getInstance(appContext).currentEmail
        notifySyncStarted("Syncing with live Google Sheet...")
        executor.execute {
            try {
                requireCurrentAccount(expectedAccountEmail)
                val fresh = performSyncInternal(force, expectedAccountEmail)
                notifySyncFinished("Google Sheet sync complete!", false)
                mainHandler.post { callback?.onLoaded(fresh ?: _database) }
            } catch (e: Exception) {
                Log.e(TAG, "Error syncing with Google Sheets", e)
                notifySyncFinished("Sync error: ${e.message}", true)
                mainHandler.post { callback?.onError(e.message) }
            }
        }
    }

    fun syncSips(callback: DataCallback?) {
        if (rejectIfSheetSyncDisabled(callback)) return
        val expectedAccountEmail = GoogleAuthManager.getInstance(appContext).currentEmail
        notifySyncStarted("Syncing SIPs with Google Sheets...")
        executor.execute {
            try {
                requireCurrentAccount(expectedAccountEmail)
                val ts = System.currentTimeMillis()
                val nonce = UUID.randomUUID().toString().substring(0, 8)
                val url = "$GAS_URL${if (GAS_URL.contains("?")) "&" else "?"}action=sips&_t=$ts&_nonce=$nonce"
                val resultJson = executeHttpGetWithRedirect(url)
                if (!resultJson.isNullOrEmpty()) {
                    val root = FinanceCoreJson.parseObjectOrNull(resultJson)
                    val dataArr = FinanceCoreJson.arr(root, "data")
                    if (dataArr != null) {
                        requireCurrentAccount(expectedAccountEmail)
                        val freshSips = FinanceCoreJson.LENIENT_JSON
                            .decodeFromJsonElement(ListSerializer(SipItem.serializer()), dataArr)
                            .toMutableList()
                        applySyncedSips(freshSips, expectedAccountEmail)
                        val target = _database
                        notifySyncFinished("SIPs synced successfully!", false)
                        mainHandler.post { callback?.onLoaded(target) }
                        return@execute
                    }
                }
                val fresh = performSyncInternal(expectedAccountEmail = expectedAccountEmail)
                notifySyncFinished("SIPs synced successfully!", false)
                mainHandler.post { callback?.onLoaded(fresh ?: _database) }
            } catch (e: Exception) {
                Log.e(TAG, "Error syncing SIPs", e)
                notifySyncFinished("Failed to sync SIPs: ${e.message}", true)
                mainHandler.post { callback?.onError(e.message) }
            }
        }
    }

    private fun enqueueMutation(startMessage: String, mutation: QueuedMutation) {
        val expectedAccountEmail = GoogleAuthManager.getInstance(appContext).currentEmail
        executor.execute {
            notifySyncStarted(startMessage)
            try {
                requireCurrentAccount(expectedAccountEmail)
                val currentDb = ensureInMemoryDatabase()
                requireCurrentAccount(expectedAccountEmail)
                val validationError = mutation.revalidate(currentDb)
                if (!validationError.isNullOrBlank()) {
                    Log.w(TAG, "Revalidation failed for ${mutation.actionName}: $validationError")
                    notifySyncFinished(validationError, true)
                    mainHandler.post { mutation.onError(validationError) }
                    return@execute
                }
                val syncedDb = mutation.execute(currentDb, expectedAccountEmail)
                notifySyncFinished("${mutation.actionName} completed successfully", false)
                mainHandler.post { mutation.onSuccess(syncedDb ?: _database) }
            } catch (e: Exception) {
                Log.e(TAG, "Error executing queued mutation: ${mutation.actionName}", e)
                notifySyncFinished("Failed to ${mutation.actionName}: ${e.message}", true)
                mainHandler.post { mutation.onError(e.message ?: "Unknown error") }
            }
        }
    }

    @JvmOverloads
    fun updateEntityBalance(targetDb: FinanceDatabase? = _database, entityName: String?, delta: Double) {
        OptimisticDatabaseMutator.updateEntityBalance(targetDb, entityName, delta)
    }

    private fun computeTransactionNet(tx: Transaction): Double =
        OptimisticDatabaseMutator.computeTransactionNet(tx)

    private fun resolveTransactionEntity(tx: Transaction?): String =
        OptimisticDatabaseMutator.resolveTransactionEntity(tx)

    private fun buildBatchTransactionJson(tx: Transaction, op: String): KxJsonObject =
        OptimisticDatabaseMutator.buildBatchTransactionJson(tx, op)

    @Synchronized
    private fun commitLocalTransactionState(targetDb: FinanceDatabase?) {
        if (targetDb == null) return
        val currentEmail = GoogleAuthManager.getInstance(appContext).currentEmail?.trim()
        if (targetDb !== _database || currentEmail.isNullOrBlank() ||
            !currentEmail.equals(databaseAccountEmail, ignoreCase = true)
        ) return
        targetDb.transactions?.let { Collections.sort(it, Transaction.DATE_DESC_COMPARATOR) }
        CalculationEngine.recalculate(targetDb)
        hasLiveDatabase.set(true)
        _database = targetDb
        saveLocalCache()
        notifySyncListeners()
    }

    @Synchronized
    private fun commitLocalMutation(
        targetDb: FinanceDatabase,
        expectedAccountEmail: String?,
        stage: () -> Unit
    ) {
        requireCurrentAccount(expectedAccountEmail)
        if (targetDb !== _database ||
            !expectedAccountEmail.equals(databaseAccountEmail, ignoreCase = true)
        ) {
            throw IllegalStateException("Google account changed while the operation was in progress")
        }
        stage()
        commitLocalTransactionState(targetDb)
    }

    fun addTransaction(tx: Transaction?, callback: DataCallback?) {
        if (rejectIfUnauthorized(callback)) return
        val expectedAccountEmail = GoogleAuthManager.getInstance(appContext).currentEmail
        executor.execute {
            try {
                requireCurrentAccount(expectedAccountEmail)
                val currentDb = ensureInMemoryDatabase()
                requireCurrentAccount(expectedAccountEmail)
                if (tx == null) {
                    mainHandler.post { callback?.onError("Transaction cannot be empty") }
                    return@execute
                }
                if (tx.date.isNullOrBlank()) {
                    mainHandler.post { callback?.onError("Transaction date is required") }
                    return@execute
                }
                val netVal = computeTransactionNet(tx)
                if (netVal == 0.0 && tx.credit == 0.0 && tx.debit == 0.0 && tx.debitWithoutSign == 0.0) {
                    mainHandler.post { callback?.onError("Transaction amount must be greater than zero") }
                    return@execute
                }
                val rawCard = tx.taggedCreditCard.orEmpty().trim()
                if (rawCard.isNotEmpty() && currentDb.creditCards != null) {
                    val foundCard = currentDb.creditCards.any {
                        it != null && it.cardName.trim().equals(rawCard, ignoreCase = true)
                    }
                    if (!foundCard) {
                        val err = "Tagged credit card '${tx.taggedCreditCard}' does not exist"
                        mainHandler.post { callback?.onError(err) }
                        return@execute
                    }
                }

                tx.net = netVal
                if (tx.year == 0 || tx.month == 0) {
                    val parts = tx.date.trim().split("/")
                    if (parts.size == 3) {
                        val d = parts[0].trim().toIntOrNull()
                        var m = parts[1].trim().toIntOrNull()
                        var y = parts[2].trim().toIntOrNull()
                        if (d != null && m != null && y != null) {
                            if (d < 6) {
                                if (m == 1) { m = 12; y -= 1 } else { m -= 1 }
                            }
                            if (tx.year == 0) tx.year = y
                            if (tx.month == 0) tx.month = m
                        }
                    }
                }

                val entity = resolveTransactionEntity(tx)
                if (entity.isNotEmpty()) {
                    var prevRem = 0.0
                    var foundPrev = false
                    currentDb.transactions?.firstOrNull {
                        resolveTransactionEntity(it).equals(entity, ignoreCase = true)
                    }?.let {
                        prevRem = it.remainder
                        foundPrev = true
                    }
                    if (!foundPrev) {
                        val accMatch = currentDb.accounts?.firstOrNull {
                            it != null && it.name.trim().equals(entity, ignoreCase = true)
                        }
                        if (accMatch != null) {
                            prevRem = accMatch.currentBalance
                        } else {
                            currentDb.loans?.firstOrNull {
                                it != null && it.name.trim().equals(entity, ignoreCase = true)
                            }?.let { prevRem = it.outstanding }
                        }
                    }
                    tx.remainder = round((prevRem + netVal) * 100.0) / 100.0
                }
                OptimisticDatabaseMutator.applyTransactionEntityBalances(currentDb, tx, netVal)

                if (rawCard.isNotEmpty()) {
                    tx.taggedCreditCard = rawCard
                    applyCreditCardTransactionEffect(currentDb, rawCard, tx)
                }

                val latestLocalId = currentDb.transactions.orEmpty()
                    .mapNotNull { it?.id?.takeIf { id -> id < 0 } }
                    .minOrNull()
                tx.id = latestLocalId?.minus(1L) ?: -maxOf(1L, System.currentTimeMillis() % 1_000_000_000L)
                tx.syncId = if (SyncProtocol.isValidSyncId(tx.syncId)) tx.syncId else SyncProtocol.newSyncId()
                tx.syncUpdatedAt = SyncProtocol.nowIsoUtc()
                tx.syncState = SyncProtocol.SYNC_STATE_DIRTY

                if (currentDb.transactions == null) currentDb.transactions = ArrayList()
                currentDb.transactions.add(0, tx)

                val txObj = buildBatchTransactionJson(tx, "add")
                commitLocalMutation(currentDb, expectedAccountEmail) {
                    OfflineSyncBridge.stageAddTransaction(appContext, txObj.toString(), tx.syncId)
                }

                val finalDb = _database
                mainHandler.post { callback?.onLoaded(finalDb) }
            } catch (e: Exception) {
                Log.e(TAG, "Error staging local addTransaction", e)
                mainHandler.post { callback?.onError(e.message) }
            }
        }
    }

    fun editTransaction(tx: Transaction?, callback: DataCallback?) {
        if (rejectIfUnauthorized(callback)) return
        val expectedAccountEmail = GoogleAuthManager.getInstance(appContext).currentEmail
        executor.execute {
            try {
                requireCurrentAccount(expectedAccountEmail)
                val currentDb = ensureInMemoryDatabase()
                requireCurrentAccount(expectedAccountEmail)
                val hasValidIdOrSync = tx != null && (tx.id > 1 || tx.id < 0 || SyncProtocol.isValidSyncId(tx.syncId))
                if (!hasValidIdOrSync || tx == null) {
                    mainHandler.post { callback?.onError("Invalid transaction row ID") }
                    return@execute
                }
                if (tx.date.isNullOrBlank()) {
                    mainHandler.post { callback?.onError("Transaction date is required") }
                    return@execute
                }
                val netVal = computeTransactionNet(tx)
                if (netVal == 0.0 && tx.credit == 0.0 && tx.debit == 0.0 && tx.debitWithoutSign == 0.0) {
                    mainHandler.post { callback?.onError("Transaction amount must be greater than zero") }
                    return@execute
                }

                var existing: Transaction? = null
                var existingIdx = -1
                currentDb.transactions?.forEachIndexed { idx, candidate ->
                    if (existing == null && candidate != null) {
                        val idMatch = tx.id != 0L && candidate.id == tx.id
                        val syncMatch = SyncProtocol.isValidSyncId(tx.syncId) && tx.syncId.equals(candidate.syncId, ignoreCase = true)
                        if (idMatch || syncMatch) {
                            existing = candidate
                            existingIdx = idx
                        }
                    }
                }

                existing?.let { prev ->
                    val oldNet = computeTransactionNet(prev)
                    OptimisticDatabaseMutator.applyTransactionEntityBalances(currentDb, prev, -oldNet)
                    val oldCard = prev.taggedCreditCard.orEmpty().trim()
                    if (oldCard.isNotEmpty()) {
                        revertCreditCardTransactionEffect(currentDb, oldCard, prev)
                    }
                    if (!SyncProtocol.isValidSyncId(tx.syncId) && SyncProtocol.isValidSyncId(prev.syncId)) {
                        tx.syncId = prev.syncId
                    }
                    if (tx.id == 0L) tx.id = prev.id
                }

                tx.net = netVal
                tx.syncId = if (SyncProtocol.isValidSyncId(tx.syncId)) tx.syncId else SyncProtocol.newSyncId()
                tx.syncUpdatedAt = SyncProtocol.nowIsoUtc()
                tx.syncState = SyncProtocol.SYNC_STATE_DIRTY

                OptimisticDatabaseMutator.applyTransactionEntityBalances(currentDb, tx, netVal)
                val newCard = tx.taggedCreditCard.orEmpty().trim()
                if (newCard.isNotEmpty()) {
                    tx.taggedCreditCard = newCard
                    applyCreditCardTransactionEffect(currentDb, newCard, tx)
                }

                if (currentDb.transactions == null) currentDb.transactions = ArrayList()
                if (existingIdx >= 0) {
                    currentDb.transactions[existingIdx] = tx
                } else {
                    currentDb.transactions.add(0, tx)
                }

                val op = if (tx.id > 1L) "edit" else "add"
                val txObj = buildBatchTransactionJson(tx, op)
                commitLocalMutation(currentDb, expectedAccountEmail) {
                    OfflineSyncBridge.stageEditTransaction(appContext, txObj.toString(), tx.syncId)
                }

                val finalDb = _database
                mainHandler.post { callback?.onLoaded(finalDb) }
            } catch (e: Exception) {
                Log.e(TAG, "Error staging local editTransaction", e)
                mainHandler.post { callback?.onError(e.message) }
            }
        }
    }

    fun deleteTransaction(transactionId: Long, callback: DataCallback?) {
        if (rejectIfUnauthorized(callback)) return
        val expectedAccountEmail = GoogleAuthManager.getInstance(appContext).currentEmail
        executor.execute {
            try {
                requireCurrentAccount(expectedAccountEmail)
                val currentDb = ensureInMemoryDatabase()
                requireCurrentAccount(expectedAccountEmail)
                val txList = currentDb.transactions
                if (txList == null) {
                    mainHandler.post { callback?.onError("No transactions found in current database") }
                    return@execute
                }
                val toRemove = txList.firstOrNull { it != null && it.id == transactionId }
                if (toRemove == null) {
                    val err = "Transaction #$transactionId does not exist or was already deleted"
                    mainHandler.post { callback?.onError(err) }
                    return@execute
                }

                val oldNet = computeTransactionNet(toRemove)
                OptimisticDatabaseMutator.applyTransactionEntityBalances(currentDb, toRemove, -oldNet)
                val targetCard = toRemove.taggedCreditCard.orEmpty().trim()
                if (targetCard.isNotEmpty()) {
                    revertCreditCardTransactionEffect(currentDb, targetCard, toRemove)
                }
                txList.remove(toRemove)

                commitLocalMutation(currentDb, expectedAccountEmail) {
                    OfflineSyncBridge.stageDeleteTransaction(appContext, toRemove)
                }

                val finalDb = _database
                mainHandler.post { callback?.onLoaded(finalDb) }
            } catch (e: Exception) {
                Log.e(TAG, "Error staging local deleteTransaction", e)
                mainHandler.post { callback?.onError(e.message) }
            }
        }
    }

    fun sortTransactionsByDate(callback: DataCallback?) {
        if (rejectIfUnauthorized(callback)) return
        if (!GoogleAuthManager.getInstance(appContext).isSheetAuthorized) {
            val expectedAccountEmail = GoogleAuthManager.getInstance(appContext).currentEmail
            executor.execute {
                requireCurrentAccount(expectedAccountEmail)
                val cur = ensureInMemoryDatabase()
                requireCurrentAccount(expectedAccountEmail)
                commitLocalTransactionState(cur)
                mainHandler.post { callback?.onLoaded(_database) }
            }
            return
        }
        enqueueMutation(
            "Sorting transactions by date in Google Sheet...",
            object : QueuedMutation {
                override val actionName: String = "sort transactions by date"
                override fun revalidate(currentDb: FinanceDatabase?): String? = null
                override fun execute(
                    currentDb: FinanceDatabase?,
                    expectedAccountEmail: String?
                ): FinanceDatabase? {
                    val payload = buildJsonObject { put("action", "sortByDateASC") }
                    return executePostAndSync(payload.toString(), expectedAccountEmail)
                }
                override fun onSuccess(syncedDb: FinanceDatabase?) { callback?.onLoaded(syncedDb) }
                override fun onError(errorMessage: String?) { callback?.onError(errorMessage) }
            }
        )
    }

    fun stageLocalRawMutation(callback: DataCallback?, builder: LocalRawActionBuilder) {
        if (rejectIfUnauthorized(callback)) return
        val expectedAccountEmail = GoogleAuthManager.getInstance(appContext).currentEmail
        executor.execute {
            try {
                val currentDb = synchronized(this) {
                    requireCurrentAccount(expectedAccountEmail)
                    val targetDb = ensureInMemoryDatabase()
                    val err = builder.validate(targetDb)
                    if (err != null) {
                        mainHandler.post { callback?.onError(err) }
                        return@synchronized null
                    }
                    val actionJson = builder.buildActionJsonAndApplyOptimistic(targetDb)
                    if (!actionJson.isNullOrBlank()) {
                        OfflineSyncBridge.stageRawAction(appContext, actionJson)
                    }
                    commitLocalTransactionState(targetDb)
                    targetDb
                }
                if (currentDb == null) return@execute
                val snapshot = _database
                mainHandler.post { callback?.onLoaded(snapshot) }
            } catch (e: Exception) {
                Log.e(TAG, "Local mutation failed", e)
                val msg = e.message ?: "Local mutation failed"
                mainHandler.post { callback?.onError(msg) }
            }
        }
    }

    fun updateSipStatus(fundName: String?, targetMonth: String?, status: String?, callback: DataCallback?) =
        stageLocalRawMutation(callback, PlanningRepositoryDelegate.updateSipStatus(fundName, targetMonth, status))

    fun updateSip(updatedSip: SipItem?, callback: DataCallback?) =
        stageLocalRawMutation(callback, PlanningRepositoryDelegate.updateSip(updatedSip))

    fun addSip(newSip: SipItem?, callback: DataCallback?) =
        stageLocalRawMutation(callback, PlanningRepositoryDelegate.addSip(newSip))

    fun deleteSip(fundName: String?, callback: DataCallback?) =
        stageLocalRawMutation(callback, PlanningRepositoryDelegate.deleteSip(fundName))

    private fun applyMfTxEffectToHoldings(currentDb: FinanceDatabase, mfTx: MutualFundTransaction, reverse: Boolean) {
        OptimisticDatabaseMutator.applyMfTxEffectToHoldings(currentDb, mfTx, reverse)
    }

    fun addMutualFundTransaction(mfTx: MutualFundTransaction?, callback: DataCallback?) {
        stageLocalRawMutation(
            callback,
            object : LocalRawActionBuilder {
                override fun validate(currentDb: FinanceDatabase?): String? {
                    if (!GoogleAuthManager.getInstance(appContext).isSheetAuthorized) {
                        return "Holdings are available only for ${GoogleAuthManager.AUTHORIZED_EMAIL}"
                    }
                    if (mfTx == null || mfTx.schemeName.isNullOrBlank()) {
                        return "Mutual fund scheme name is required"
                    }
                    if (mfTx.units == 0.0) return "Units must not be zero"
                    if (mfTx.date.isNullOrBlank()) return "Transaction date is required"
                    if (mfTx.units < 0) {
                        val h = OptimisticDatabaseMutator.findMatchingHoldingForMfTx(currentDb, mfTx)
                        if (h != null && h.units < abs(mfTx.units) - 0.0001) {
                            return "Insufficient units to redeem: holding has ${h.units} units, cannot redeem ${abs(mfTx.units)}"
                        }
                    }
                    return null
                }

                override fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String? {
                    val tx = mfTx!!
                    val db = currentDb
                    if (tx.syncId.isNullOrBlank()) tx.syncId = SyncProtocol.newSyncId()
                    if (tx.syncUpdatedAt.isNullOrBlank()) tx.syncUpdatedAt = SyncProtocol.nowIsoUtc()
                    val isRedeem = tx.units < 0

                    if (db.mutualFundTransactions == null) db.mutualFundTransactions = ArrayList()
                    db.mutualFundTransactions.add(0, tx)
                    applyMfTxEffectToHoldings(db, tx, false)

                    val payload = buildJsonObject {
                        put("action", "addMutualFundTransaction")
                        put("transaction", buildJsonObject {
                            put("schemeName", tx.schemeName.orEmpty())
                            put("schemeId", tx.schemeId.orEmpty())
                            put("schemeCode", tx.schemeCode.orEmpty())
                            put("date", tx.date)
                            put("fundCategory", tx.fundCategory.orEmpty().ifEmpty { "Equity" })
                            put("fundSubCategory", tx.fundSubCategory.orEmpty().ifEmpty { "Small Cap" })
                            put("platform", tx.platform.orEmpty().ifEmpty { "Groww" })
                            put("subCategory", tx.subCategory.orEmpty().ifEmpty { "Mutual Fund" })
                            put("folioNumber", tx.folioNumber.orEmpty())
                            put("isRedeem", isRedeem)
                            if (isRedeem) {
                                put("amount", "")
                                put("actualInvested", "")
                            } else {
                                if (tx.amount != 0.0) put("amount", tx.amount) else put("amount", "")
                                when {
                                    tx.actualInvested != 0.0 -> put("actualInvested", tx.actualInvested)
                                    tx.amount != 0.0 -> put("actualInvested", tx.amount)
                                    else -> put("actualInvested", "")
                                }
                            }
                            put("units", tx.units)
                            put("nav", tx.nav)
                            put("investedRedeemedAmount", "")
                            put("syncId", tx.syncId)
                            put("syncUpdatedAt", tx.syncUpdatedAt)
                        })
                    }
                    return payload.toString()
                }
            }
        )
    }

    fun deleteMutualFundTransaction(mfTx: MutualFundTransaction?, callback: DataCallback?) {
        stageLocalRawMutation(
            callback,
            object : LocalRawActionBuilder {
                override fun validate(currentDb: FinanceDatabase?): String? {
                    if (!GoogleAuthManager.getInstance(appContext).isSheetAuthorized) {
                        return "Holdings are available only for ${GoogleAuthManager.AUTHORIZED_EMAIL}"
                    }
                    if (mfTx == null) return "Mutual fund transaction is required"
                    if (currentDb?.mutualFundTransactions.isNullOrEmpty()) return "No mutual fund transactions found"
                    return null
                }

                override fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String? {
                    val tx = mfTx!!
                    val db = currentDb
                    var removed = false
                    if (SyncProtocol.isValidSyncId(tx.syncId)) {
                        val it = db.mutualFundTransactions.iterator()
                        while (it.hasNext()) {
                            val cur = it.next()
                            if (cur != null && tx.syncId.trim().equals(cur.syncId.trim(), ignoreCase = true)) {
                                it.remove()
                                removed = true
                                break
                            }
                        }
                    }
                    if (!removed) {
                        val it = db.mutualFundTransactions.iterator()
                        while (it.hasNext()) {
                            val cur = it.next()
                            if (cur === tx || (cur != null &&
                                cur.id == tx.id &&
                                cur.schemeName.equals(tx.schemeName.orEmpty(), ignoreCase = true) &&
                                abs(cur.units - tx.units) <= 0.001 &&
                                cur.date == tx.date)
                            ) {
                                it.remove()
                                removed = true
                                break
                            }
                        }
                    }
                    if (removed) {
                        applyMfTxEffectToHoldings(db, tx, true)
                    }

                    val trimmedSyncId = tx.syncId.orEmpty().trim()
                    val payload = buildJsonObject {
                        put("action", "deleteMutualFundTransaction")
                        if (trimmedSyncId.isNotEmpty()) put("syncId", trimmedSyncId)
                        put("id", tx.id)
                        put("transaction", buildJsonObject {
                            put("id", tx.id)
                            put("syncId", trimmedSyncId)
                            put("schemeName", tx.schemeName.orEmpty())
                            put("schemeId", tx.schemeId.orEmpty())
                            put("schemeCode", tx.schemeCode.orEmpty())
                            put("date", tx.date.orEmpty())
                            put("folioNumber", tx.folioNumber.orEmpty())
                            put("units", tx.units)
                            put("nav", tx.nav)
                            put("amount", tx.amount)
                            put("actualInvested", tx.actualInvested)
                        })
                    }
                    OfflineSyncBridge.stageDeleteMfTransaction(appContext, tx.syncId, payload.toString())
                    return null
                }
            }
        )
    }

    fun updatePolicy(updatedPolicy: InsurancePolicy?, callback: DataCallback?) =
        stageLocalRawMutation(callback, PlanningRepositoryDelegate.updatePolicy(updatedPolicy))

    fun addPolicy(newPolicy: InsurancePolicy?, callback: DataCallback?) =
        stageLocalRawMutation(callback, PlanningRepositoryDelegate.addPolicy(newPolicy))

    fun addCreditCard(newCard: CreditCard?, callback: DataCallback?) =
        stageLocalRawMutation(callback, PlanningRepositoryDelegate.addCreditCard(newCard))

    fun updateCreditCard(updatedCard: CreditCard?, callback: DataCallback?) =
        stageLocalRawMutation(callback, PlanningRepositoryDelegate.updateCreditCard(updatedCard))

    fun markCreditCardBillGenerated(card: CreditCard?, callback: DataCallback?) =
        stageLocalRawMutation(callback, PlanningRepositoryDelegate.markCreditCardBillGenerated(card))

    fun markCreditCardPaid(cardToPay: CreditCard?, callback: DataCallback?) =
        stageLocalRawMutation(callback, PlanningRepositoryDelegate.markCreditCardPaid(cardToPay))

    fun addGoal(newGoal: GoalItem?, callback: DataCallback?) =
        stageLocalRawMutation(callback, PlanningRepositoryDelegate.addGoal(newGoal))

    fun updateGoal(oldGoalName: String?, updatedGoal: GoalItem?, callback: DataCallback?) =
        stageLocalRawMutation(callback, PlanningRepositoryDelegate.updateGoal(oldGoalName, updatedGoal))

    fun deleteGoal(goalName: String?, callback: DataCallback?) =
        stageLocalRawMutation(callback, PlanningRepositoryDelegate.deleteGoal(goalName))

    fun addCategory(categoryName: String, subCategory: String, callback: DataCallback?) {
        stageLocalRawMutation(
            callback,
            object : LocalRawActionBuilder {
                override fun validate(currentDb: FinanceDatabase?): String? {
                    if (categoryName.isBlank() || subCategory.isBlank()) return "Category and SubCategory are required"
                    return null
                }

                override fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String {
                    val cat = categoryName.trim()
                    val sub = subCategory.trim()
                    if (currentDb.categories == null) currentDb.categories = ArrayList()
                    val existing = currentDb.categories.firstOrNull { it != null && it.name.trim().equals(cat, true) }
                    if (existing != null) {
                        if (existing.subCategories.none { it.trim().equals(sub, true) }) {
                            existing.subCategories.add(sub)
                        }
                    } else {
                        currentDb.categories.add(CategoryItem().apply {
                            name = cat
                            subCategories.add(sub)
                        })
                    }
                    return buildJsonObject {
                        put("action", "addCategory")
                        put("categoryName", cat)
                        put("subCategory", sub)
                    }.toString()
                }
            }
        )
    }

    fun deleteCategory(categoryName: String, subCategory: String, callback: DataCallback?) {
        stageLocalRawMutation(
            callback,
            object : LocalRawActionBuilder {
                override fun validate(currentDb: FinanceDatabase?): String? = null
                override fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String {
                    val cat = categoryName.trim()
                    val sub = subCategory.trim()
                    val group = currentDb.categories?.firstOrNull { it != null && it.name.trim().equals(cat, true) }
                    if (group != null) {
                        group.subCategories.removeAll { it.trim().equals(sub, true) }
                        if (group.subCategories.isEmpty()) currentDb.categories.remove(group)
                    }
                    return buildJsonObject {
                        put("action", "deleteCategory")
                        put("categoryName", cat)
                        put("subCategory", sub)
                    }.toString()
                }
            }
        )
    }

    fun saveAccount(oldName: String?, name: String, openingBalance: Double, callback: DataCallback?) {
        stageLocalRawMutation(
            callback,
            object : LocalRawActionBuilder {
                override fun validate(currentDb: FinanceDatabase?): String? {
                    if (name.isBlank()) return "Account name is required"
                    if (oldName.isNullOrBlank() && currentDb?.accounts?.any { it != null && it.name.trim().equals(name.trim(), true) } == true) {
                        return "Account '${name.trim()}' already exists"
                    }
                    return null
                }

                override fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String {
                    val clean = name.trim()
                    val oldClean = oldName?.trim().orEmpty().ifBlank { clean }
                    if (currentDb.accounts == null) currentDb.accounts = ArrayList()
                    val existing = currentDb.accounts.firstOrNull {
                        it != null && (it.name.trim().equals(oldClean, true) || it.name.trim().equals(clean, true))
                    }
                    val isEdit = !oldName.isNullOrBlank() && existing != null
                    if (existing != null) {
                        existing.name = clean
                        existing.currentBalance = openingBalance
                    } else {
                        currentDb.accounts.add(Account().apply {
                            this.name = clean
                            this.currentBalance = openingBalance
                        })
                    }
                    return buildJsonObject {
                        put("action", if (isEdit) "updateAccount" else "addAccount")
                        put("oldName", oldClean)
                        put("account", buildJsonObject {
                            put("name", clean)
                            put("openingBalance", openingBalance)
                        })
                    }.toString()
                }
            }
        )
    }

    fun deleteAccount(name: String, callback: DataCallback?) {
        stageLocalRawMutation(
            callback,
            object : LocalRawActionBuilder {
                override fun validate(currentDb: FinanceDatabase?): String? =
                    if (name.isBlank()) "Account name is required" else null

                override fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String {
                    val clean = name.trim()
                    currentDb.accounts?.removeAll { it != null && it.name.trim().equals(clean, true) }
                    return buildJsonObject {
                        put("action", "deleteAccount")
                        put("name", clean)
                    }.toString()
                }
            }
        )
    }

    fun saveLoan(oldName: String?, name: String, openingBalance: Double, interestRate: Double, isDebt: Boolean, callback: DataCallback?) {
        stageLocalRawMutation(
            callback,
            object : LocalRawActionBuilder {
                override fun validate(currentDb: FinanceDatabase?): String? {
                    if (name.isBlank()) return "Loan / Ledger name is required"
                    if (oldName.isNullOrBlank() && currentDb?.loans?.any { it != null && it.name.trim().equals(name.trim(), true) } == true) {
                        return "Loan '${name.trim()}' already exists"
                    }
                    return null
                }

                override fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String {
                    val clean = name.trim()
                    val oldClean = oldName?.trim().orEmpty().ifBlank { clean }
                    if (currentDb.loans == null) currentDb.loans = ArrayList()
                    val existing = currentDb.loans.firstOrNull {
                        it != null && (it.name.trim().equals(oldClean, true) || it.name.trim().equals(clean, true))
                    }
                    val isEdit = !oldName.isNullOrBlank() && existing != null
                    if (existing != null) {
                        existing.name = clean
                        existing.outstanding = openingBalance
                        existing.interestRate = interestRate
                        existing.isDebt = isDebt
                    } else {
                        currentDb.loans.add(Loan().apply {
                            this.name = clean
                            this.outstanding = openingBalance
                            this.interestRate = interestRate
                            this.isDebt = isDebt
                        })
                    }
                    return buildJsonObject {
                        put("action", if (isEdit) "updateLoan" else "addLoan")
                        put("oldName", oldClean)
                        put("loan", buildJsonObject {
                            put("name", clean)
                            put("openingBalance", openingBalance)
                            put("interestRate", interestRate)
                            put("isDebt", isDebt)
                        })
                    }.toString()
                }
            }
        )
    }

    fun deleteLoan(name: String, callback: DataCallback?) {
        stageLocalRawMutation(
            callback,
            object : LocalRawActionBuilder {
                override fun validate(currentDb: FinanceDatabase?): String? =
                    if (name.isBlank()) "Loan name is required" else null

                override fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String {
                    val clean = name.trim()
                    currentDb.loans?.removeAll { it != null && it.name.trim().equals(clean, true) }
                    return buildJsonObject {
                        put("action", "deleteLoan")
                        put("name", clean)
                    }.toString()
                }
            }
        )
    }

    fun saveCycleBudget(year: Int, monthNumber: Int, monthName: String, budgetAmount: Double, callback: DataCallback?) =
        saveCycleBudget(year, monthNumber, monthName, budgetAmount, null, callback)

    fun saveCycleBudget(
        year: Int,
        monthNumber: Int,
        monthName: String,
        budgetAmount: Double,
        cycleStartDay: Int? = null,
        callback: DataCallback?
    ) {
        stageLocalRawMutation(
            callback,
            object : LocalRawActionBuilder {
                override fun validate(currentDb: FinanceDatabase?): String? =
                    if (budgetAmount < 0.0) "Budget cannot be negative" else null

                override fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String {
                    if (currentDb.budget == null) currentDb.budget = ArrayList()
                    val existing = currentDb.budget.firstOrNull { it != null && it.year == year && it.monthNumber == monthNumber }
                    val target = existing ?: BudgetItem().also { currentDb.budget.add(it) }
                    target.apply {
                        this.year = year
                        this.month = monthName
                        this.monthNumber = monthNumber
                        this.budget = budgetAmount
                    }
                    val allowCycleChange = !GoogleAuthManager.getInstance(appContext).isSheetAuthorized
                    val sanitizedDay = if (allowCycleChange && cycleStartDay != null) {
                        FinanceCoreMath.sanitizeCycleStartDay(cycleStartDay).also {
                            currentDb.cycleStartDay = it
                        }
                    } else null
                    return buildJsonObject {
                        put("action", "upsertBudget")
                        put("year", year)
                        put("monthNumber", monthNumber)
                        put("monthName", monthName)
                        put("budget", budgetAmount)
                        if (sanitizedDay != null) put("cycleStartDay", sanitizedDay)
                    }.toString()
                }
            }
        )
    }

    @Throws(Exception::class)
    fun checkJsonResponseForErrorSafe() {}

    @Throws(Exception::class)
    private fun checkJsonResponseForError(jsonStr: String?) {
        if (jsonStr.isNullOrBlank()) return
        val obj = FinanceCoreJson.parseObjectOrNull(jsonStr) ?: return
        if ("error".equals(FinanceCoreJson.str(obj, "status"), ignoreCase = true)) {
            val msg = FinanceCoreJson.str(obj, "message", "Error from Google Sheets").ifBlank { "Error from Google Sheets" }
            throw Exception(msg)
        }
    }

    private fun mergeRecentLocalTransactions(oldDb: FinanceDatabase, newDb: FinanceDatabase) {
        OptimisticDatabaseMutator.mergeRecentLocalTransactions(appContext, oldDb, newDb)
    }

    private fun applyCreditCardTransactionEffect(db: FinanceDatabase, cardName: String, tx: Transaction) {
        OptimisticDatabaseMutator.applyCreditCardTransactionEffect(db, cardName, tx)
    }

    private fun revertCreditCardTransactionEffect(db: FinanceDatabase, cardName: String, tx: Transaction) {
        OptimisticDatabaseMutator.revertCreditCardTransactionEffect(db, cardName, tx)
    }

    @Synchronized
    fun buildPeerBundle(expectedAccountEmail: String? = null): PeerSyncBundle {
        if (expectedAccountEmail != null) requireCurrentAccount(expectedAccountEmail)
        val db = ensureInMemoryDatabase()
        val deviceName = "${Build.MANUFACTURER.orEmpty().trim()} ${Build.MODEL.orEmpty().trim()}"
            .trim()
            .ifBlank { "Android Device" }
        val email = GoogleAuthManager.getInstance(appContext).currentEmail.orEmpty().trim()
        return PeerSyncBundle(
            deviceId = EncryptedCacheHelper.getOrCreateDeviceId(appContext),
            deviceName = deviceName,
            googleAccountEmail = email,
            pinCredential = EncryptedCacheHelper.readPinCredential(appContext, email),
            lastSheetSyncAtMs = EncryptedCacheHelper.readLastSheetSyncAtMs(appContext),
            dbRevision = EncryptedCacheHelper.readDbRevision(appContext).orEmpty(),
            workspaceResetAtMs = EncryptedCacheHelper.readWorkspaceResetAtMs(appContext, email),
            lastCompactedAtMs = EncryptedCacheHelper.readLastCompactedAtMs(appContext, email),
            flushedSyncIds = EncryptedCacheHelper.readFlushedSyncIds(appContext),
            pendingState = OfflineSyncBridge.getPendingStateSnapshot(appContext),
            databaseJson = FinanceCoreJson.encode(db)
        )
    }

    fun syncWithGoogleDriveBlocking(
        accessToken: String,
        expectedEmail: String,
        forceUpload: Boolean = true,
        overwriteRemote: Boolean = false,
        lockWaitTimeoutMs: Long = GoogleDriveSyncClient.DEFAULT_LOCK_WAIT_TIMEOUT_MS
    ): Pair<FinanceDatabase, com.samiy.financemanager.core.DriveSyncOutcome> {
        requireCurrentAccount(expectedEmail)
        driveSyncMutex.lock()
        try {
            val (knownModTime, knownDigest) = EncryptedCacheHelper.readLastDriveSyncMeta(appContext, expectedEmail)
            val outcome = GoogleDriveSyncClient.syncWithGoogleDrive(
                accessToken = accessToken,
                expectedLocalEmail = expectedEmail,
                buildLocalBundle = { buildPeerBundle(expectedEmail) },
                applyRemoteAndRebuildLocal = { remote ->
                    if (remote != null) {
                        applyPeerBundle(remote, expectedEmail)
                    }
                    buildPeerBundle(expectedEmail)
                },
                forceUpload = forceUpload,
                overwriteRemote = overwriteRemote,
                lockWaitTimeoutMs = lockWaitTimeoutMs,
                lastKnownRemoteModifiedTime = knownModTime,
                lastKnownBundleDigest = knownDigest,
                onPrepareUploadBundle = { bundle ->
                    requireCurrentAccount(expectedEmail)
                    if (GoogleAuthManager.getInstance(appContext).isSheetAuthorized) {
                        bundle
                    } else {
                        val compacted = SyncProtocol.compactSyncedPendingState(bundle.pendingState)
                        if (!compacted.didCompact) {
                            bundle
                        } else {
                            OfflineSyncBridge.replacePendingState(appContext, compacted.retainedPendingState)
                            EncryptedCacheHelper.appendFlushedSyncIds(appContext, compacted.compactedIds)
                            val prevCompacted = EncryptedCacheHelper.readLastCompactedAtMs(appContext, expectedEmail)
                            val nextCompacted = maxOf(System.currentTimeMillis(), prevCompacted + 1L)
                            EncryptedCacheHelper.writeLastCompactedAtMs(appContext, expectedEmail, nextCompacted)
                            bundle.copy(
                                pendingState = compacted.retainedPendingState,
                                flushedSyncIds = EncryptedCacheHelper.readFlushedSyncIds(appContext),
                                lastCompactedAtMs = nextCompacted
                            )
                        }
                    }
                }
            )
            requireCurrentAccount(expectedEmail)
            if (outcome.remoteModifiedTime.isNotBlank() && outcome.resultingBundleDigest.isNotBlank()) {
                EncryptedCacheHelper.writeLastDriveSyncMeta(
                    appContext,
                    expectedEmail,
                    outcome.remoteModifiedTime,
                    outcome.resultingBundleDigest
                )
            }
            return ensureInMemoryDatabase() to outcome
        } finally {
            driveSyncMutex.unlock()
        }
    }

    @Synchronized
    fun applyPeerBundle(
        remote: PeerSyncBundle,
        expectedAccountEmail: String? = GoogleAuthManager.getInstance(appContext).currentEmail
    ): PeerSyncMergeResult {
        requireCurrentAccount(expectedAccountEmail)
        val currentEmail = GoogleAuthManager.getInstance(appContext).currentEmail.orEmpty().trim()
        if (remote.googleAccountEmail.isNotBlank() &&
            !remote.googleAccountEmail.equals(currentEmail, ignoreCase = true)
        ) {
            throw IllegalStateException("Peer data belongs to a different Google account")
        }
        val currentDb = ensureInMemoryDatabase()
        val localBundle = buildPeerBundle(expectedAccountEmail)
        val merge = PeerSyncProtocol.mergeBundles(localBundle, remote)

        OfflineSyncBridge.replacePendingState(appContext, merge.mergedPendingState)
        EncryptedCacheHelper.appendFlushedSyncIds(appContext, merge.mergedFlushedIds)
        if (currentEmail.isNotEmpty()) {
            merge.resolvedPin?.let { EncryptedCacheHelper.writePinCredential(appContext, currentEmail, it) }
        }
        if (merge.resolvedLastSheetSyncAtMs > 0L) {
            EncryptedCacheHelper.writeLastSheetSyncAtMs(appContext, merge.resolvedLastSheetSyncAtMs)
        }
        if (merge.resolvedDbRevision.isNotBlank()) {
            EncryptedCacheHelper.writeDbRevision(appContext, merge.resolvedDbRevision)
        }
        if (currentEmail.isNotEmpty() && merge.resolvedWorkspaceResetAtMs > 0L) {
            EncryptedCacheHelper.writeWorkspaceResetAtMs(appContext, currentEmail, merge.resolvedWorkspaceResetAtMs)
        }
        if (currentEmail.isNotEmpty() && merge.resolvedLastCompactedAtMs > 0L) {
            EncryptedCacheHelper.writeLastCompactedAtMs(appContext, currentEmail, merge.resolvedLastCompactedAtMs)
        }

        val nextDb = if (merge.shouldAdoptPeerBaseDb) {
            val peerBase = FinanceCoreJson.decodeOrNull<FinanceDatabase>(remote.databaseJson) ?: FinanceDatabase()
            applyPendingDeltaToDatabase(peerBase, merge.localOnlyPendingState)
            peerBase
        } else {
            applyPendingDeltaToDatabase(currentDb, merge.incomingNewPendingState)
            currentDb
        }

        nextDb.transactions?.let { Collections.sort(it, Transaction.DATE_DESC_COMPARATOR) }
        sanitizeContaminatedPreV68IfNeeded(nextDb, currentEmail)
        CalculationEngine.recalculate(nextDb)
        requireCurrentAccount(expectedAccountEmail)
        hasLiveDatabase.set(true)
        _database = nextDb
        databaseAccountEmail = currentEmail
        initialCacheLatch.countDown()
        saveLocalCache()
        notifySyncListeners()
        return merge
    }

    private fun applyPendingDeltaToDatabase(db: FinanceDatabase, delta: PendingSyncState) {
        if (delta.isEmpty()) return

        // 1. Tombstones
        for (tomb in delta.tombstones) {
            if (tomb.entityType.equals("goal", true)) {
                db.goals?.removeAll { it != null && it.name.trim().equals(tomb.name.trim(), true) }
            } else {
                val list = db.transactions ?: continue
                val target = list.firstOrNull {
                    it != null && (
                        (SyncProtocol.isValidSyncId(tomb.syncId) && it.syncId.equals(tomb.syncId, true)) ||
                            (tomb.id != 0L && it.id == tomb.id)
                        )
                }
                if (target != null) {
                    val revNet = -computeTransactionNet(target)
                    OptimisticDatabaseMutator.applyTransactionEntityBalances(db, target, revNet)
                    val card = target.taggedCreditCard.orEmpty().trim()
                    if (card.isNotEmpty()) {
                        revertCreditCardTransactionEffect(db, card, target)
                    }
                    list.remove(target)
                }
            }
        }

        // 2. Dirty transactions (add or edit)
        if (db.transactions == null) db.transactions = ArrayList()
        val txList = db.transactions!!
        val cycleDay = if (GoogleAuthManager.getInstance(appContext).isSheetAuthorized) {
            FinanceCoreMath.DEFAULT_CYCLE_START_DAY
        } else {
            FinanceCoreMath.sanitizeCycleStartDay(db.cycleStartDay)
        }
        for (raw in delta.dirtyTransactions) {
            val obj = FinanceCoreJson.parseObjectOrNull(raw) ?: continue
            val syncId = FinanceCoreJson.str(obj, "syncId").trim()
            val txId = FinanceCoreJson.longVal(obj, "id", 0L)
            val dateStr = FinanceCoreJson.str(obj, "date", FinanceCoreMath.todayIstString())
            val parsed = FinanceCoreMath.parseFlexibleDate(dateStr) ?: FinanceCoreMath.currentIstDate()
            val (cycY, cycM) = FinanceCoreMath.cycleForDate(parsed, cycleDay)
            val creditVal = FinanceCoreJson.num(obj, "credit")
            val dwsVal = FinanceCoreJson.num(obj, "debitWithoutSign")
            val debitVal = if (obj.containsKey("debit")) FinanceCoreJson.num(obj, "debit") else -dwsVal
            val netVal = if (obj.containsKey("net")) FinanceCoreJson.num(obj, "net") else (creditVal - dwsVal)
            val accVal = FinanceCoreJson.str(obj, "account")
            val loanVal = FinanceCoreJson.str(obj, "loans")
            val taggedCard = FinanceCoreJson.str(obj, "taggedCreditCard")
            val effUnbilled = (obj["isEffectingUnbilled"] as? KxJsonPrimitive)?.content?.toBooleanStrictOrNull() ?: true
            val ccTarget = FinanceCoreJson.str(obj, "ccOffsetTarget", if (effUnbilled) "unbilled" else "billed")

            val existing = txList.firstOrNull {
                it != null && (
                    (SyncProtocol.isValidSyncId(syncId) && it.syncId.equals(syncId, true)) ||
                        (txId != 0L && it.id == txId)
                    )
            }
            if (existing != null) {
                val oldNet = computeTransactionNet(existing)
                OptimisticDatabaseMutator.applyTransactionEntityBalances(db, existing, -oldNet)
                val oldCard = existing.taggedCreditCard.orEmpty().trim()
                if (oldCard.isNotEmpty()) revertCreditCardTransactionEffect(db, oldCard, existing)

                existing.date = dateStr
                existing.credit = creditVal
                existing.debit = debitVal
                existing.debitWithoutSign = dwsVal
                existing.net = netVal
                existing.subCategory = FinanceCoreJson.str(obj, "subCategory", existing.subCategory)
                existing.type = FinanceCoreJson.str(obj, "type", existing.type)
                existing.loans = loanVal
                existing.account = accVal
                existing.year = cycY
                existing.month = cycM
                existing.description = FinanceCoreJson.str(obj, "description")
                existing.taggedCreditCard = taggedCard
                existing.isEffectingUnbilled = effUnbilled
                existing.ccOffsetTarget = ccTarget
                if (syncId.isNotBlank()) existing.syncId = syncId
                existing.syncUpdatedAt = FinanceCoreJson.str(obj, "syncUpdatedAt", SyncProtocol.nowIsoUtc())
                existing.syncState = SyncProtocol.SYNC_STATE_DIRTY

                OptimisticDatabaseMutator.applyTransactionEntityBalances(db, existing, netVal)
                if (taggedCard.isNotBlank()) applyCreditCardTransactionEffect(db, taggedCard, existing)
            } else {
                val localTx = Transaction().apply {
                    id = if (txId != 0L) txId else -System.currentTimeMillis()
                    date = dateStr
                    credit = creditVal
                    debit = debitVal
                    debitWithoutSign = dwsVal
                    net = netVal
                    subCategory = FinanceCoreJson.str(obj, "subCategory")
                    type = FinanceCoreJson.str(obj, "type", "Expense")
                    loans = loanVal
                    account = accVal
                    year = cycY
                    month = cycM
                    description = FinanceCoreJson.str(obj, "description")
                    taggedCreditCard = taggedCard
                    isEffectingUnbilled = effUnbilled
                    ccOffsetTarget = ccTarget
                    this.syncId = syncId
                    syncUpdatedAt = FinanceCoreJson.str(obj, "syncUpdatedAt", SyncProtocol.nowIsoUtc())
                    syncState = SyncProtocol.SYNC_STATE_DIRTY
                }
                OptimisticDatabaseMutator.applyTransactionEntityBalances(db, localTx, netVal)
                if (taggedCard.isNotBlank()) applyCreditCardTransactionEffect(db, taggedCard, localTx)
                txList.add(0, localTx)
            }
        }

        // 3. Raw actions (MF, SIP, Card, Goal, Policy)
        for (raw in delta.rawActions) {
            val obj = FinanceCoreJson.parseObjectOrNull(raw) ?: continue
            val act = FinanceCoreJson.str(obj, "action")
            applyRawActionToDatabase(db, act, obj)
        }
    }

    private fun applyRawActionToDatabase(db: FinanceDatabase, action: String, obj: KxJsonObject) {
        when (action) {
            "addMutualFundTransaction" -> {
                val parsed = OptimisticActionParser.parseMfTransaction(obj) ?: return
                val mfList = db.mutualFundTransactions
                if (SyncProtocol.isValidSyncId(parsed.syncId) && mfList.any { it.syncId.equals(parsed.syncId, true) }) return
                val mfTx = MutualFundTransaction().apply {
                    schemeName = parsed.schemeName
                    schemeId = parsed.schemeId
                    schemeCode = parsed.schemeCode
                    date = parsed.date
                    fundCategory = parsed.fundCategory
                    fundSubCategory = parsed.fundSubCategory
                    platform = parsed.platform
                    subCategory = parsed.subCategory
                    folioNumber = parsed.folioNumber
                    amount = parsed.amount
                    actualInvested = parsed.actualInvested
                    units = parsed.units
                    nav = parsed.nav
                    currentNav = parsed.nav
                    syncId = parsed.syncId
                    syncUpdatedAt = parsed.syncUpdatedAt
                }
                mfList.add(0, mfTx)
                applyMfTxEffectToHoldings(db, mfTx, false)
            }
            "deleteMutualFundTransaction" -> {
                val txObj = FinanceCoreJson.obj(obj, "transaction")
                val sid = FinanceCoreJson.str(txObj, "syncId").ifBlank { FinanceCoreJson.str(obj, "syncId") }.trim()
                val mfList = db.mutualFundTransactions ?: return
                val match = mfList.firstOrNull {
                    it != null && SyncProtocol.isValidSyncId(sid) && it.syncId.equals(sid, true)
                } ?: return
                applyMfTxEffectToHoldings(db, match, true)
                mfList.remove(match)
            }
            "addSip", "updateSip" -> {
                val s = FinanceCoreJson.obj(obj, "sip") ?: obj
                val name = FinanceCoreJson.str(s, "fundName").trim()
                if (name.isBlank()) return
                if (db.sips == null) db.sips = ArrayList()
                val existing = db.sips!!.firstOrNull { it != null && it.fundName.trim().equals(name, true) }
                val target = existing ?: SipItem().also { db.sips!!.add(it) }
                target.apply {
                    fundName = name
                    role = FinanceCoreJson.str(s, "role", role.ifBlank { "Core" })
                    currentSip = FinanceCoreJson.num(s, "currentSip")
                    currentMonth = FinanceCoreJson.str(s, "currentMonth")
                    currentStatus = FinanceCoreJson.str(s, "currentStatus", "Not Paid")
                    nextSip = FinanceCoreJson.num(s, "nextSip")
                    nextMonth = FinanceCoreJson.str(s, "nextMonth")
                    nextStatus = FinanceCoreJson.str(s, "nextStatus", "Not Paid")
                    bankAccount = FinanceCoreJson.str(s, "bankAccount")
                    platform = FinanceCoreJson.str(s, "platform", "Groww")
                    syncUpdatedAt = SyncProtocol.nowIsoUtc()
                }
            }
            "updateSipStatus" -> {
                val name = FinanceCoreJson.str(obj, "fundName").trim()
                val targetMonth = FinanceCoreJson.str(obj, "targetMonth")
                val status = FinanceCoreJson.str(obj, "status")
                val cur = FinanceCoreJson.str(obj, "currentStatus")
                val nxt = FinanceCoreJson.str(obj, "nextStatus")
                db.sips?.firstOrNull { it != null && it.fundName.trim().equals(name, true) }?.apply {
                    if (status.isNotBlank()) {
                        if ("next".equals(targetMonth, true)) nextStatus = status else currentStatus = status
                    } else {
                        if (cur.isNotBlank()) currentStatus = cur
                        if (nxt.isNotBlank()) nextStatus = nxt
                    }
                    syncUpdatedAt = SyncProtocol.nowIsoUtc()
                }
            }
            "deleteSip" -> {
                val name = FinanceCoreJson.str(obj, "fundName").trim()
                db.sips?.removeAll { it != null && it.fundName.trim().equals(name, true) }
            }
            "addCreditCard", "updateCreditCard" -> {
                val c = FinanceCoreJson.obj(obj, "card") ?: obj
                val name = FinanceCoreJson.str(c, "cardName").trim()
                if (name.isBlank()) return
                if (db.creditCards == null) db.creditCards = ArrayList()
                val billed = FinanceCoreJson.num(c, "billedAmount")
                val unbilled = FinanceCoreJson.num(c, "unbilledAmount")
                val due = FinanceCoreJson.str(c, "dueDate")
                val st = FinanceCoreJson.str(c, "status", if (billed <= 0.01) "Paid" else "Unpaid")
                val existing = db.creditCards!!.firstOrNull { it != null && it.cardName.trim().equals(name, true) }
                if (existing != null) {
                    existing.billedAmount = billed
                    if (due.isNotBlank()) existing.dueDate = due
                    existing.status = st
                    existing.syncUpdatedAt = SyncProtocol.nowIsoUtc()
                } else {
                    db.creditCards!!.add(CreditCard(0, name, billed, unbilled, due, "", st))
                }
            }
            "markCreditCardBillGenerated" -> {
                val c = FinanceCoreJson.obj(obj, "card") ?: obj
                val name = FinanceCoreJson.str(c, "cardName").trim()
                db.creditCards?.firstOrNull { it != null && it.cardName.trim().equals(name, true) }?.apply {
                    billedAmount += unbilledAmount
                    unbilledAmount = 0.0
                    status = if (billedAmount <= 0.01) "Paid" else "Unpaid"
                    syncUpdatedAt = SyncProtocol.nowIsoUtc()
                }
            }
            "markCreditCardPaid" -> {
                val c = FinanceCoreJson.obj(obj, "card") ?: obj
                val name = FinanceCoreJson.str(c, "cardName").trim()
                val nextDue = FinanceCoreJson.str(c, "nextDueDate").ifBlank { FinanceCoreJson.str(obj, "nextDueDate") }
                db.creditCards?.firstOrNull { it != null && it.cardName.trim().equals(name, true) }?.apply {
                    billedAmount = 0.0
                    if (nextDue.isNotBlank()) dueDate = nextDue
                    status = "Paid"
                    syncUpdatedAt = SyncProtocol.nowIsoUtc()
                }
            }
            "addGoal", "updateGoal" -> {
                val parsed = OptimisticActionParser.parseGoal(obj) ?: return
                val oldName = FinanceCoreJson.str(obj, "oldName").ifBlank { parsed.name }.trim()
                val existing = db.goals.firstOrNull {
                    it.name.trim().equals(oldName, true) || it.name.trim().equals(parsed.name, true)
                }
                val target = existing ?: GoalItem().also { db.goals.add(it) }
                target.apply {
                    name = parsed.name
                    targetAmount = parsed.targetAmount
                    currentAmount = parsed.currentAmount
                    contributionJson = parsed.contributionJson
                    syncUpdatedAt = SyncProtocol.nowIsoUtc()
                }
            }
            "deleteGoal" -> {
                val name = FinanceCoreJson.str(obj, "name").trim()
                db.goals.removeAll { it.name.trim().equals(name, true) }
            }
            "addPolicy", "updatePolicy" -> {
                val parsed = OptimisticActionParser.parsePolicy(obj) ?: return
                val existing = db.insurance.firstOrNull { it.policyNumber.trim().equals(parsed.policyNumber, true) }
                val target = existing ?: InsurancePolicy().also { db.insurance.add(it) }
                target.apply {
                    policyNumber = parsed.policyNumber
                    birthDate = parsed.birthDate
                    premiumAmount = parsed.premiumAmount
                    lastPaid = parsed.lastPaid
                    dueDate = parsed.dueDate
                    lastDate = parsed.lastDate
                    installmentsRemaining = parsed.installmentsRemaining
                    subCategory = parsed.subCategory
                    category = parsed.category
                    sumAssured = parsed.sumAssured
                    notes = parsed.notes
                    syncUpdatedAt = SyncProtocol.nowIsoUtc()
                }
            }
            "addCategory" -> {
                val parsed = OptimisticActionParser.parseCategory(obj) ?: return
                val group = db.categories.firstOrNull { it.name.trim().equals(parsed.categoryName, true) }
                if (group != null) {
                    if (group.subCategories.none { it.trim().equals(parsed.subCategory, true) }) {
                        group.subCategories.add(parsed.subCategory)
                    }
                } else {
                    db.categories.add(CategoryItem().apply {
                        name = parsed.categoryName
                        subCategories.add(parsed.subCategory)
                    })
                }
            }
            "deleteCategory" -> {
                val parsed = OptimisticActionParser.parseCategory(obj) ?: return
                val group = db.categories.firstOrNull { it.name.trim().equals(parsed.categoryName, true) } ?: return
                group.subCategories.removeAll { it.trim().equals(parsed.subCategory, true) }
                if (group.subCategories.isEmpty()) db.categories.remove(group)
            }
            "addAccount", "updateAccount" -> {
                val parsed = OptimisticActionParser.parseAccount(obj) ?: return
                val existing = db.accounts.firstOrNull {
                    it.name.trim().equals(parsed.oldName, true) || it.name.trim().equals(parsed.name, true)
                }
                if (existing != null) {
                    existing.name = parsed.name
                    existing.currentBalance = parsed.balance
                } else {
                    db.accounts.add(Account().apply {
                        name = parsed.name
                        currentBalance = parsed.balance
                    })
                }
            }
            "deleteAccount" -> {
                val name = FinanceCoreJson.str(obj, "name").trim()
                db.accounts.removeAll { it.name.trim().equals(name, true) }
            }
            "addLoan", "updateLoan" -> {
                val parsed = OptimisticActionParser.parseLoan(obj) ?: return
                val existing = db.loans.firstOrNull {
                    it.name.trim().equals(parsed.oldName, true) || it.name.trim().equals(parsed.name, true)
                }
                if (existing != null) {
                    existing.name = parsed.name
                    existing.outstanding = parsed.balance
                    existing.interestRate = parsed.interestRate
                    existing.isDebt = parsed.isDebt
                } else {
                    db.loans.add(Loan().apply {
                        name = parsed.name
                        outstanding = parsed.balance
                        interestRate = parsed.interestRate
                        isDebt = parsed.isDebt
                    })
                }
            }
            "deleteLoan" -> {
                val name = FinanceCoreJson.str(obj, "name").trim()
                db.loans.removeAll { it.name.trim().equals(name, true) }
            }
            "upsertBudget", "setCycleBudget" -> {
                val parsed = OptimisticActionParser.parseBudget(obj) ?: return
                val target = db.budget.firstOrNull { it.year == parsed.year && it.monthNumber == parsed.monthNumber }
                    ?: BudgetItem().also { db.budget.add(it) }
                target.apply {
                    year = parsed.year
                    monthNumber = parsed.monthNumber
                    if (parsed.monthName.isNotBlank()) month = parsed.monthName
                    budget = parsed.budget
                }
                if (!GoogleAuthManager.getInstance(appContext).isSheetAuthorized) {
                    OptimisticActionParser.parseCycleStartDay(obj)?.let { day ->
                        db.cycleStartDay = day
                    }
                }
            }
        }
    }

    fun refreshHoldingsNav(callback: ((Result<Int>) -> Unit)?) {
        val auth = GoogleAuthManager.getInstance(appContext)
        if (!auth.isSignedIn || !auth.isSheetAuthorized) {
            callback?.invoke(Result.failure(IllegalStateException("Holdings are disabled for this account")))
            return
        }
        val expectedAccountEmail = auth.currentEmail
        notifySyncStarted("Fetching live AMFI NAVs...")
        executor.execute {
            try {
                requireCurrentAccount(expectedAccountEmail)
                val db = ensureInMemoryDatabase()
                requireCurrentAccount(expectedAccountEmail)
                if (db.holdings.isEmpty()) {
                    notifySyncFinished(null, false)
                    mainHandler.post { callback?.invoke(Result.success(0)) }
                    return@execute
                }
                val httpGet: (String) -> String? = { url -> OkHttpGasClient.getPublicRaw(url) }
                val quotes = AmfiNavEngine.fetchLiveQuotes(httpGet)
                val nameIndex = AmfiNavEngine.buildNameIndex(quotes)
                val codeByName = db.mutualFundTransactions
                    .filter { it.schemeCode.isNotBlank() }
                    .associate { it.schemeName.trim().lowercase() to it.schemeCode.trim() }

                var updatedCount = 0
                for (h in db.holdings) {
                    val knownCode = h.schemeCode.trim().ifBlank {
                        codeByName[h.schemeName.trim().lowercase()].orEmpty()
                    }
                    val quote = AmfiNavEngine.findQuote(quotes, nameIndex, knownCode, h.schemeName)
                        ?: AmfiNavEngine.fetchMfApiFallbackQuote(knownCode, h.schemeName, httpGet)
                    if (quote != null && quote.nav > 0.0) {
                        val upd = AmfiNavEngine.recomputeValuation(
                            units = h.units,
                            oldNav = h.nav,
                            newNav = quote.nav,
                            newNavDate = quote.date.ifBlank { h.navDate },
                            investedValue = h.investedValue,
                            existingPreviousValue = h.previousValue,
                            resolvedSchemeCode = quote.schemeCode.ifBlank { knownCode }
                        )
                        h.schemeCode = upd.resolvedSchemeCode
                        h.nav = upd.newNav
                        h.navDate = upd.newNavDate
                        h.previousValue = upd.previousValue
                        h.currentValue = upd.currentValue
                        h.returns = upd.returns
                        h.absReturn = upd.absReturn
                        h.oneDayChange = upd.oneDayChange
                        h.oneDayChangePercent = upd.oneDayChangePercent
                        updatedCount += 1
                    } else if (knownCode.isNotBlank() && h.schemeCode.isBlank()) {
                        h.schemeCode = knownCode
                    }
                }
                if (updatedCount > 0) {
                    requireCurrentAccount(expectedAccountEmail)
                    CalculationEngine.recalculate(db)
                    saveLocalCache()
                    databaseVersion += 1L
                    databaseVersionStateFlow.value = databaseVersion
                    databaseStateFlow.value = db
                }
                notifySyncFinished(null, false)
                mainHandler.post { callback?.invoke(Result.success(updatedCount)) }
            } catch (e: Exception) {
                notifySyncFinished(null, true)
                mainHandler.post { callback?.invoke(Result.failure(e)) }
            }
        }
    }

    @Throws(Exception::class)
    private fun executeHttpGetWithRedirect(urlStr: String): String = OkHttpGasClient.get(urlStr)

    @Throws(Exception::class)
    private fun executeHttpPost(urlStr: String, jsonBody: String): String {
        val resp = OkHttpGasClient.post(urlStr, jsonBody)
        checkJsonResponseForError(resp)
        return resp
    }

    companion object {
        private const val TAG = "FinanceRepository"

        @JvmField
        val GAS_URL: String = BuildConfig.GAS_URL

        @Volatile
        private var instance: FinanceRepository? = null

        @JvmStatic
        fun getInstance(context: Context): FinanceRepository {
            val appCtx = context.applicationContext
            val existing = instance
            if (existing != null && existing.appContext === appCtx) {
                return existing
            }
            return synchronized(this) {
                val locked = instance
                if (locked != null && locked.appContext === appCtx) {
                    locked
                } else {
                    runCatching { locked?.executor?.shutdown() }
                    FinanceRepository(appCtx).also { instance = it }
                }
            }
        }
    }
}
