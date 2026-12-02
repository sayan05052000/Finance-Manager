package com.samiy.financemanager.data

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializer
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.JsonSyntaxException
import com.google.gson.reflect.TypeToken
import com.samiy.financemanager.BuildConfig
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.core.FinanceCoreJson
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.core.SyncProtocol
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject as KxJsonObject
import kotlinx.serialization.json.JsonPrimitive as KxJsonPrimitive
import com.samiy.financemanager.data.local.EncryptedCacheHelper
import com.samiy.financemanager.data.local.OfflineSyncBridge
import com.samiy.financemanager.data.model.CategoryItem
import com.samiy.financemanager.data.model.CreditCard
import com.samiy.financemanager.data.model.CurrentCycle
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.GoalItem
import com.samiy.financemanager.data.model.InsurancePolicy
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
        fun execute(currentDb: FinanceDatabase?): FinanceDatabase?
        fun onSuccess(syncedDb: FinanceDatabase?)
        fun onError(errorMessage: String?)
    }

    interface LocalRawActionBuilder {
        fun validate(currentDb: FinanceDatabase?): String?
        @Throws(Exception::class)
        fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String?
    }

    private val appContext: Context = context.applicationContext

    private val gson: Gson = GsonBuilder()
        .setLenient()
        .registerTypeAdapter(Int::class.javaPrimitiveType, SAFE_INT_DESERIALIZER)
        .registerTypeAdapter(Int::class.javaObjectType, SAFE_INT_DESERIALIZER)
        .registerTypeAdapter(Double::class.javaPrimitiveType, SAFE_DOUBLE_DESERIALIZER)
        .registerTypeAdapter(Double::class.javaObjectType, SAFE_DOUBLE_DESERIALIZER)
        .registerTypeAdapter(Long::class.javaPrimitiveType, SAFE_LONG_DESERIALIZER)
        .registerTypeAdapter(Long::class.javaObjectType, SAFE_LONG_DESERIALIZER)
        .registerTypeAdapter(
            CategoryItem::class.java,
            JsonDeserializer { json, _, _ ->
                CategoryItem().apply {
                    if (json.isJsonPrimitive) {
                        name = json.asString
                    } else if (json.isJsonObject) {
                        val obj = json.asJsonObject
                        if (obj.has("name") && !obj.get("name").isJsonNull) {
                            name = obj.get("name").asString
                        }
                        if (obj.has("subCategories") && obj.get("subCategories").isJsonArray) {
                            for (e in obj.getAsJsonArray("subCategories")) {
                                if (!e.isJsonNull) subCategories.add(e.asString)
                            }
                        }
                    }
                }
            }
        )
        .create()

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val hasLiveDatabase = AtomicBoolean(false)
    private val initialCacheLatch = CountDownLatch(1)

    @Volatile
    private var _database: FinanceDatabase? = null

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
            if (!GoogleAuthManager.getInstance(appContext).isAuthorized) {
                return null
            }
            return _database
        }

    fun refreshLocalClockIfNeeded(): Boolean {
        val cur = _database ?: return false
        if (CalculationEngine.refreshCycleClockIfDateChanged(cur)) {
            saveLocalCache()
            notifySyncListeners()
            return true
        }
        return false
    }

    private fun loadLocalCache() {
        try {
            if (hasLiveDatabase.get()) return
            var loaded: FinanceDatabase? = null
            val cachedJson = EncryptedCacheHelper.readCacheJson(appContext)
            if (!cachedJson.isNullOrBlank()) {
                try {
                    loaded = FinanceCoreJson.decodeOrNull<FinanceDatabase>(cachedJson)
                        ?: gson.fromJson(cachedJson, FinanceDatabase::class.java)
                } catch (e: Exception) {
                    Log.w(TAG, "Failed parsing encrypted cache", e)
                }
            }
            val target = loaded ?: FinanceDatabase()

            if (target.transactions.isNullOrEmpty()) {
                val roomFallback = OfflineSyncBridge.loadTransactionsFromRoom(appContext)
                if (!roomFallback.isNullOrEmpty()) {
                    target.transactions = ArrayList(roomFallback)
                }
            }

            target.transactions?.let { Collections.sort(it, Transaction.DATE_DESC_COMPARATOR) }
            CalculationEngine.recalculate(target)
            if (!hasLiveDatabase.get()) {
                _database = target
                notifySyncListeners()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading local cache", e)
            if (!hasLiveDatabase.get()) {
                val empty = FinanceDatabase()
                _database = empty
                databaseStateFlow.value = empty
            }
        } finally {
            initialCacheLatch.countDown()
        }
    }

    private fun saveLocalCache() {
        try {
            val cur = _database ?: return
            val json = FinanceCoreJson.encode(cur)
            EncryptedCacheHelper.writeCacheJson(appContext, json)
            OfflineSyncBridge.mirrorTransactionsToRoom(appContext, cur.transactions)
            BudgetWidgetProvider.updateAll(appContext, cur)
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

    fun applyFreshDatabase(freshDb: FinanceDatabase?): FinanceDatabase? {
        if (freshDb != null) {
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
            freshDb.transactions?.let { Collections.sort(it, Transaction.DATE_DESC_COMPARATOR) }
            CalculationEngine.recalculate(freshDb)
            hasLiveDatabase.set(true)
            _database = freshDb
            initialCacheLatch.countDown()
            saveLocalCache()
            notifySyncListeners()
        }
        return _database
    }

    private fun extractDatabaseFromResponse(resultJson: String?, sinceYearRequested: Int = 0): FinanceDatabase? {
        if (resultJson.isNullOrBlank()) return null
        val root = FinanceCoreJson.LENIENT_JSON.parseToJsonElement(resultJson) as? KxJsonObject ?: return null
        val status = (root["status"] as? KxJsonPrimitive)?.content?.takeIf { it != "null" } ?: ""
        (root["revision"] as? KxJsonPrimitive)?.content?.takeIf { it != "null" }?.let {
            EncryptedCacheHelper.writeDbRevision(appContext, it)
        }
        if ("not_modified".equals(status, ignoreCase = true) && _database != null) {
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
            return applyFreshDatabase(freshDb)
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

    @Throws(Exception::class)
    @JvmOverloads
    fun performSyncInternal(force: Boolean = false): FinanceDatabase? {
        var knownRevision = if (_database != null && !force) EncryptedCacheHelper.readDbRevision(appContext) else null
        val batchSinceYear = computeIncrementalSinceYear(force)
        if (OfflineSyncBridge.hasBatchPending(appContext)) {
            val batchResp = OfflineSyncBridge.flushBatchSync(
                appContext,
                knownRevision,
                force,
                { payloadJson ->
                    val resp = executeHttpPost(GAS_URL, payloadJson)
                    checkJsonResponseForError(resp)
                    resp
                },
                batchSinceYear
            )
            extractDatabaseFromResponse(batchResp, batchSinceYear)?.let { return it }
        }
        OfflineSyncBridge.flushPendingMutations(appContext) { payloadJson ->
            val resp = executeHttpPost(GAS_URL, payloadJson)
            checkJsonResponseForError(resp)
        }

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
        val parsed = extractDatabaseFromResponse(resultJson, sinceYear)
        return parsed ?: _database
    }

    @Throws(Exception::class)
    private fun executePostAndSync(jsonBody: String): FinanceDatabase? {
        val resp: String = try {
            executeHttpPost(GAS_URL, jsonBody)
        } catch (ioEx: IOException) {
            OfflineSyncBridge.queueOfflineMutation(appContext, "postMutation", jsonBody)
            throw Exception("Saved offline — will auto-sync when online", ioEx)
        }
        checkJsonResponseForError(resp)
        var gotFreshDataAndRev = false
        if (resp.isNotBlank()) {
            try {
                val extracted = extractDatabaseFromResponse(resp)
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
        return performSyncInternal()
    }

    private fun rejectIfUnauthorized(callback: DataCallback?): Boolean {
        if (GoogleAuthManager.getInstance(appContext).isAuthorized) return false
        mainHandler.post {
            callback?.onError("You are not authorized. Log in with ${GoogleAuthManager.AUTHORIZED_EMAIL}")
        }
        return true
    }

    private fun ensureInMemoryDatabase(): FinanceDatabase {
        if (_database == null) {
            loadLocalCache()
            if (_database == null) {
                _database = FinanceDatabase()
            }
        }
        return _database!!
    }

    fun syncWithGoogleSheets(callback: DataCallback?) = syncWithGoogleSheets(false, callback)

    fun syncWithGoogleSheets(force: Boolean, callback: DataCallback?) {
        if (rejectIfUnauthorized(callback)) return
        notifySyncStarted("Syncing with live Google Sheet...")
        executor.execute {
            try {
                val fresh = performSyncInternal(force)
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
        if (rejectIfUnauthorized(callback)) return
        notifySyncStarted("Syncing SIPs with Google Sheets...")
        executor.execute {
            try {
                val ts = System.currentTimeMillis()
                val nonce = UUID.randomUUID().toString().substring(0, 8)
                val url = "$GAS_URL${if (GAS_URL.contains("?")) "&" else "?"}action=sips&_t=$ts&_nonce=$nonce"
                val resultJson = executeHttpGetWithRedirect(url)
                if (!resultJson.isNullOrEmpty()) {
                    val root = JsonParser.parseString(resultJson).asJsonObject
                    if (root.has("data") && root.get("data").isJsonArray) {
                        val sipListType = object : TypeToken<MutableList<SipItem>>() {}.type
                        val freshSips: MutableList<SipItem>? = gson.fromJson(root.get("data"), sipListType)
                        if (freshSips != null) {
                            val target = ensureInMemoryDatabase()
                            target.sips = freshSips
                            CalculationEngine.recalculate(target)
                            saveLocalCache()
                            notifySyncListeners()
                            notifySyncFinished("SIPs synced successfully!", false)
                            mainHandler.post { callback?.onLoaded(target) }
                            return@execute
                        }
                    }
                }
                val fresh = performSyncInternal()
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
        executor.execute {
            notifySyncStarted(startMessage)
            try {
                if (_database == null) {
                    loadLocalCache()
                    if (_database == null) performSyncInternal()
                }
                val currentDb = _database
                val validationError = mutation.revalidate(currentDb)
                if (!validationError.isNullOrBlank()) {
                    Log.w(TAG, "Revalidation failed for ${mutation.actionName}: $validationError")
                    notifySyncFinished(validationError, true)
                    mainHandler.post { mutation.onError(validationError) }
                    return@execute
                }
                val syncedDb = mutation.execute(currentDb)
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

    private fun buildBatchTransactionJson(tx: Transaction, op: String): JsonObject =
        OptimisticDatabaseMutator.buildBatchTransactionJson(tx, op)

    private fun commitLocalTransactionState(targetDb: FinanceDatabase?) {
        if (targetDb == null) return
        targetDb.transactions?.let { Collections.sort(it, Transaction.DATE_DESC_COMPARATOR) }
        CalculationEngine.recalculate(targetDb)
        hasLiveDatabase.set(true)
        _database = targetDb
        saveLocalCache()
        notifySyncListeners()
    }

    fun addTransaction(tx: Transaction?, callback: DataCallback?) {
        if (rejectIfUnauthorized(callback)) return
        executor.execute {
            try {
                val currentDb = ensureInMemoryDatabase()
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
                    updateEntityBalance(currentDb, entity, netVal)
                }

                if (rawCard.isNotEmpty()) {
                    tx.taggedCreditCard = rawCard
                    applyCreditCardTransactionEffect(currentDb, rawCard, tx)
                }

                tx.id = -maxOf(1L, System.currentTimeMillis() % 1_000_000_000L)
                tx.syncId = if (SyncProtocol.isValidSyncId(tx.syncId)) tx.syncId else SyncProtocol.newSyncId()
                tx.syncUpdatedAt = SyncProtocol.nowIsoUtc()
                tx.syncState = SyncProtocol.SYNC_STATE_DIRTY

                if (currentDb.transactions == null) currentDb.transactions = ArrayList()
                currentDb.transactions.add(0, tx)

                val txObj = buildBatchTransactionJson(tx, "add")
                OfflineSyncBridge.stageAddTransaction(appContext, gson.toJson(txObj), tx.syncId)
                commitLocalTransactionState(currentDb)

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
        executor.execute {
            try {
                val currentDb = ensureInMemoryDatabase()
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
                    val oldEntity = resolveTransactionEntity(prev)
                    val oldNet = computeTransactionNet(prev)
                    if (oldEntity.isNotEmpty() && oldNet != 0.0) {
                        updateEntityBalance(currentDb, oldEntity, -oldNet)
                    }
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

                val newEntity = resolveTransactionEntity(tx)
                if (newEntity.isNotEmpty() && netVal != 0.0) {
                    updateEntityBalance(currentDb, newEntity, netVal)
                }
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
                OfflineSyncBridge.stageEditTransaction(appContext, gson.toJson(txObj), tx.syncId)
                commitLocalTransactionState(currentDb)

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
        executor.execute {
            try {
                val currentDb = ensureInMemoryDatabase()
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

                val entity = resolveTransactionEntity(toRemove)
                val oldNet = computeTransactionNet(toRemove)
                if (entity.isNotEmpty() && oldNet != 0.0) {
                    updateEntityBalance(currentDb, entity, -oldNet)
                }
                val targetCard = toRemove.taggedCreditCard.orEmpty().trim()
                if (targetCard.isNotEmpty()) {
                    revertCreditCardTransactionEffect(currentDb, targetCard, toRemove)
                }
                txList.remove(toRemove)

                OfflineSyncBridge.stageDeleteTransaction(appContext, toRemove)
                commitLocalTransactionState(currentDb)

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
        enqueueMutation(
            "Sorting transactions by date in Google Sheet...",
            object : QueuedMutation {
                override val actionName: String = "sort transactions by date"
                override fun revalidate(currentDb: FinanceDatabase?): String? = null
                override fun execute(currentDb: FinanceDatabase?): FinanceDatabase? {
                    val payload = JsonObject().apply { addProperty("action", "sortByDateASC") }
                    return executePostAndSync(payload.toString())
                }
                override fun onSuccess(syncedDb: FinanceDatabase?) { callback?.onLoaded(syncedDb) }
                override fun onError(errorMessage: String?) { callback?.onError(errorMessage) }
            }
        )
    }

    fun stageLocalRawMutation(callback: DataCallback?, builder: LocalRawActionBuilder) {
        if (rejectIfUnauthorized(callback)) return
        executor.execute {
            try {
                val currentDb = ensureInMemoryDatabase()
                val err = builder.validate(currentDb)
                if (err != null) {
                    mainHandler.post { callback?.onError(err) }
                    return@execute
                }
                val actionJson = builder.buildActionJsonAndApplyOptimistic(currentDb)
                if (!actionJson.isNullOrBlank()) {
                    OfflineSyncBridge.stageRawAction(appContext, actionJson)
                }
                commitLocalTransactionState(currentDb)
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

                    val payload = JsonObject().apply {
                        addProperty("action", "addMutualFundTransaction")
                        add("transaction", JsonObject().apply {
                            addProperty("schemeName", tx.schemeName.orEmpty())
                            addProperty("schemeId", tx.schemeId.orEmpty())
                            addProperty("schemeCode", tx.schemeCode.orEmpty())
                            addProperty("date", tx.date)
                            addProperty("fundCategory", tx.fundCategory.orEmpty().ifEmpty { "Equity" })
                            addProperty("fundSubCategory", tx.fundSubCategory.orEmpty().ifEmpty { "Small Cap" })
                            addProperty("platform", tx.platform.orEmpty().ifEmpty { "Groww" })
                            addProperty("subCategory", tx.subCategory.orEmpty().ifEmpty { "Mutual Fund" })
                            addProperty("folioNumber", tx.folioNumber.orEmpty())
                            addProperty("isRedeem", isRedeem)
                            if (isRedeem) {
                                addProperty("amount", "")
                                addProperty("actualInvested", "")
                            } else {
                                if (tx.amount != 0.0) addProperty("amount", tx.amount) else addProperty("amount", "")
                                when {
                                    tx.actualInvested != 0.0 -> addProperty("actualInvested", tx.actualInvested)
                                    tx.amount != 0.0 -> addProperty("actualInvested", tx.amount)
                                    else -> addProperty("actualInvested", "")
                                }
                            }
                            addProperty("units", tx.units)
                            addProperty("nav", tx.nav)
                            addProperty("investedRedeemedAmount", "")
                            addProperty("syncId", tx.syncId)
                            addProperty("syncUpdatedAt", tx.syncUpdatedAt)
                        })
                    }
                    return gson.toJson(payload)
                }
            }
        )
    }

    fun deleteMutualFundTransaction(mfTx: MutualFundTransaction?, callback: DataCallback?) {
        stageLocalRawMutation(
            callback,
            object : LocalRawActionBuilder {
                override fun validate(currentDb: FinanceDatabase?): String? {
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

                    val payload = JsonObject().apply {
                        addProperty("action", "deleteMutualFundTransaction")
                        val trimmedSyncId = tx.syncId.orEmpty().trim()
                        if (trimmedSyncId.isNotEmpty()) addProperty("syncId", trimmedSyncId)
                        addProperty("id", tx.id)
                        add("transaction", JsonObject().apply {
                            addProperty("id", tx.id)
                            addProperty("syncId", trimmedSyncId)
                            addProperty("schemeName", tx.schemeName.orEmpty())
                            addProperty("schemeId", tx.schemeId.orEmpty())
                            addProperty("schemeCode", tx.schemeCode.orEmpty())
                            addProperty("date", tx.date.orEmpty())
                            addProperty("folioNumber", tx.folioNumber.orEmpty())
                            addProperty("units", tx.units)
                            addProperty("nav", tx.nav)
                            addProperty("amount", tx.amount)
                            addProperty("actualInvested", tx.actualInvested)
                        })
                    }
                    OfflineSyncBridge.stageDeleteMfTransaction(appContext, tx.syncId, gson.toJson(payload))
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

    @Throws(Exception::class)
    private fun checkJsonResponseForError(jsonStr: String?) {
        if (jsonStr.isNullOrBlank()) return
        try {
            val el = JsonParser.parseString(jsonStr)
            if (el != null && el.isJsonObject) {
                val obj = el.asJsonObject
                if (obj.has("status") && "error".equals(obj.get("status").asString, ignoreCase = true)) {
                    val msg = if (obj.has("message")) obj.get("message").asString else "Error from Google Sheets"
                    throw Exception(msg)
                }
            }
        } catch (_: JsonSyntaxException) {}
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

        private val SAFE_INT_DESERIALIZER = JsonDeserializer<Int> { jsonEl, _, _ ->
            try {
                if (jsonEl.isJsonPrimitive) {
                    val s = jsonEl.asString.trim().replace(",", "")
                    if (s.isNotEmpty()) return@JsonDeserializer s.toDouble().toInt()
                }
            } catch (_: Exception) {}
            0
        }

        private val SAFE_DOUBLE_DESERIALIZER = JsonDeserializer<Double> { jsonEl, _, _ ->
            try {
                if (jsonEl.isJsonPrimitive) {
                    val s = jsonEl.asString.trim().replace(",", "")
                    if (s.isNotEmpty()) return@JsonDeserializer s.toDouble()
                }
            } catch (_: Exception) {}
            0.0
        }

        private val SAFE_LONG_DESERIALIZER = JsonDeserializer<Long> { jsonEl, _, _ ->
            try {
                if (jsonEl.isJsonPrimitive) {
                    val s = jsonEl.asString.trim().replace(",", "")
                    if (s.isNotEmpty()) return@JsonDeserializer s.toDouble().toLong()
                }
            } catch (_: Exception) {}
            0L
        }

        @JvmStatic
        fun getInstance(context: Context): FinanceRepository {
            return instance ?: synchronized(this) {
                instance ?: FinanceRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
