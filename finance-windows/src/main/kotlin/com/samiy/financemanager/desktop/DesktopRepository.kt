package com.samiy.financemanager.desktop

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializer
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.TimeUnit

class OfflineQueuedException(message: String) : RuntimeException(message)

data class DesktopPendingMutation(
    val id: String = UUID.randomUUID().toString(),
    val createdAt: Long = System.currentTimeMillis(),
    val payloadJson: String
)

class DesktopRepository(
    private val gasUrl: String = System.getenv("FINMNGR_GAS_URL")
        ?: "https://script.google.com/macros/s/AKfycbxf7IJ4H37TBhZBl4Jids7zZnZ-lJYW2gfu1fRH4nwgTdHvamO2uKklCbw75dzaMXQq/exec"
) {
    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val safeDouble = JsonDeserializer { el, _, _ ->
        try {
            if (el.isJsonPrimitive) el.asString.trim().replace(",", "").ifEmpty { "0" }.toDouble() else 0.0
        } catch (_: Exception) { 0.0 }
    }
    private val safeInt = JsonDeserializer { el, _, _ ->
        try {
            if (el.isJsonPrimitive) el.asString.trim().replace(",", "").ifEmpty { "0" }.toDouble().toInt() else 0
        } catch (_: Exception) { 0 }
    }
    private val safeLong = JsonDeserializer { el, _, _ ->
        try {
            if (el.isJsonPrimitive) el.asString.trim().replace(",", "").ifEmpty { "0" }.toDouble().toLong() else 0L
        } catch (_: Exception) { 0L }
    }

    private val gson: Gson = GsonBuilder()
        .setLenient()
        .registerTypeAdapter(Double::class.java, safeDouble)
        .registerTypeAdapter(java.lang.Double::class.java, safeDouble)
        .registerTypeAdapter(Int::class.java, safeInt)
        .registerTypeAdapter(java.lang.Integer::class.java, safeInt)
        .registerTypeAdapter(Long::class.java, safeLong)
        .registerTypeAdapter(java.lang.Long::class.java, safeLong)
        .create()

    private val queueType = object : TypeToken<List<DesktopPendingMutation>>() {}.type

    fun loadCache(): DesktopDatabase {
        return try {
            val json = DesktopSecurity.readEncryptedCache()
            if (!json.isNullOrBlank()) {
                gson.fromJson(json, DesktopDatabase::class.java) ?: DesktopDatabase()
            } else {
                DesktopDatabase()
            }
        } catch (_: Exception) {
            DesktopDatabase()
        }
    }

    private fun saveCache(db: DesktopDatabase) {
        DesktopSecurity.writeEncryptedCache(gson.toJson(db))
    }

    internal fun serializeQueue(items: List<DesktopPendingMutation>): String = gson.toJson(items)

    internal fun parseQueue(raw: String?): MutableList<DesktopPendingMutation> {
        if (raw.isNullOrBlank()) return mutableListOf()
        return try {
            gson.fromJson<List<DesktopPendingMutation>>(raw, queueType)?.toMutableList() ?: mutableListOf()
        } catch (_: Exception) {
            mutableListOf()
        }
    }

    fun pendingMutationCount(): Int = parseQueue(DesktopSecurity.readPendingMutations()).size

    private fun enqueueOfflineMutation(payloadJson: String) {
        val list = parseQueue(DesktopSecurity.readPendingMutations())
        list.add(DesktopPendingMutation(payloadJson = payloadJson))
        DesktopSecurity.writePendingMutations(serializeQueue(list))
    }

    private fun executePostRaw(payloadJson: String): String {
        val req = Request.Builder()
            .url(gasUrl)
            .header("Cache-Control", "no-cache, no-store, max-age=0")
            .post(payloadJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string() ?: ""
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}: ${resp.message}")
            if (body.isNotBlank()) {
                val root = JsonParser.parseString(body).asJsonObject
                if (root.has("status") && root.get("status").asString.equals("error", true)) {
                    throw IllegalStateException(root.get("message")?.asString ?: "Request failed")
                }
            }
            return body
        }
    }

    fun flushPendingMutations(): Int {
        val queue = parseQueue(DesktopSecurity.readPendingMutations())
        if (queue.isEmpty()) return 0
        var flushed = 0
        val remaining = queue.toMutableList()
        for (item in queue) {
            try {
                executePostRaw(item.payloadJson)
                remaining.removeFirstOrNull()
                flushed++
            } catch (_: IOException) {
                break // still offline
            } catch (_: Exception) {
                // Drop invalid/rejected mutation so queue doesn't jam permanently
                remaining.removeFirstOrNull()
            }
        }
        DesktopSecurity.writePendingMutations(serializeQueue(remaining))
        return flushed
    }

    fun syncAll(force: Boolean = false): DesktopDatabase {
        val flushed = flushPendingMutations()
        val cached = loadCache()
        val ts = System.currentTimeMillis()
        val nonce = UUID.randomUUID().toString().substring(0, 8)
        val sep = if (gasUrl.contains("?")) "&" else "?"
        val sb = StringBuilder("$gasUrl${sep}action=all&_t=$ts&_nonce=$nonce")
        val knownRev = if (!force && flushed == 0 && cached.accounts.isNotEmpty()) DesktopSecurity.readDbRevision() else null
        if (!knownRev.isNullOrBlank()) {
            sb.append("&ifRevision=").append(URLEncoder.encode(knownRev, StandardCharsets.UTF_8.name()))
        }
        if (force) sb.append("&force=1")

        val req = Request.Builder()
            .url(sb.toString())
            .header("Cache-Control", "no-cache, no-store, max-age=0")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string() ?: throw IllegalStateException("Empty response")
            val root = JsonParser.parseString(body).asJsonObject
            val status = root.get("status")?.asString ?: ""
            if (status.equals("not_modified", true) && cached.accounts.isNotEmpty()) {
                root.get("revision")?.asString?.let { DesktopSecurity.writeDbRevision(it) }
                return cached
            }
            if (status.equals("error", true)) {
                throw IllegalStateException(root.get("message")?.asString ?: "Sync error")
            }
            root.get("revision")?.asString?.let { DesktopSecurity.writeDbRevision(it) }
            val dataObj = root.getAsJsonObject("data") ?: throw IllegalStateException("Missing data")
            val db = gson.fromJson(dataObj, DesktopDatabase::class.java)
            saveCache(db)
            return db
        }
    }

    fun addTransaction(tx: Map<String, Any?>): DesktopDatabase =
        postAndSync(mapOf("action" to "addTransaction", "transaction" to tx))

    fun editTransaction(id: Long, tx: Map<String, Any?>): DesktopDatabase =
        postAndSync(mapOf("action" to "editTransaction", "id" to id, "transaction" to tx))

    fun deleteTransaction(id: Long): DesktopDatabase =
        postAndSync(mapOf("action" to "deleteTransaction", "id" to id))

    fun sortByDateASC(): DesktopDatabase =
        postAndSync(mapOf("action" to "sortByDateASC"))

    fun addMutualFundTransaction(tx: Map<String, Any?>): DesktopDatabase =
        postAndSync(mapOf("action" to "addMutualFundTransaction", "transaction" to tx))

    fun updateSipStatus(fundName: String, targetMonth: String, status: String): DesktopDatabase =
        postAndSync(mapOf("action" to "updateSipStatus", "fundName" to fundName, "targetMonth" to targetMonth, "status" to status))

    fun addSip(sip: Map<String, Any?>): DesktopDatabase =
        postAndSync(mapOf("action" to "addSip", "sip" to sip))

    fun updateSip(sip: Map<String, Any?>): DesktopDatabase =
        postAndSync(mapOf("action" to "updateSip", "sip" to sip))

    fun deleteSip(fundName: String): DesktopDatabase =
        postAndSync(mapOf("action" to "deleteSip", "fundName" to fundName))

    fun addCreditCard(card: Map<String, Any?>): DesktopDatabase =
        postAndSync(mapOf("action" to "addCreditCard", "card" to card))

    fun updateCreditCard(card: Map<String, Any?>): DesktopDatabase =
        postAndSync(mapOf("action" to "updateCreditCard", "card" to card))

    fun markCreditCardPaid(cardName: String): DesktopDatabase =
        postAndSync(mapOf("action" to "markCreditCardPaid", "card" to mapOf("cardName" to cardName)))

    fun markCreditCardBillGenerated(cardName: String, unbilledAmount: Double): DesktopDatabase =
        postAndSync(mapOf("action" to "markCreditCardBillGenerated", "card" to mapOf("cardName" to cardName, "unbilledAmount" to unbilledAmount)))

    fun addGoal(goal: Map<String, Any?>): DesktopDatabase =
        postAndSync(mapOf("action" to "addGoal", "goal" to goal))

    fun updateGoal(oldName: String, goal: Map<String, Any?>): DesktopDatabase =
        postAndSync(mapOf("action" to "updateGoal", "oldName" to oldName, "goal" to goal))

    fun deleteGoal(name: String): DesktopDatabase =
        postAndSync(mapOf("action" to "deleteGoal", "name" to name))

    fun addPolicy(policy: Map<String, Any?>): DesktopDatabase =
        postAndSync(mapOf("action" to "addPolicy", "policy" to policy))

    fun updatePolicy(policy: Map<String, Any?>): DesktopDatabase =
        postAndSync(mapOf("action" to "updatePolicy", "policy" to policy))

    private fun postAndSync(payload: Map<String, Any?>): DesktopDatabase {
        flushPendingMutations()
        val json = gson.toJson(payload)
        val body = try {
            executePostRaw(json)
        } catch (io: IOException) {
            enqueueOfflineMutation(json)
            throw OfflineQueuedException("Saved offline (${pendingMutationCount()} queued) — will auto-sync when online")
        }
        if (body.isNotBlank()) {
            try {
                val root = JsonParser.parseString(body).asJsonObject
                root.get("revision")?.asString?.let { DesktopSecurity.writeDbRevision(it) }
                if (root.has("data") && root.get("data").isJsonObject) {
                    val fresh = gson.fromJson(root.getAsJsonObject("data"), DesktopDatabase::class.java)
                    if (fresh != null) {
                        saveCache(fresh)
                        return fresh
                    }
                }
            } catch (_: Exception) {}
        }
        return syncAll(force = true)
    }
}
