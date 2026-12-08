package com.samiy.financemanager.data.remote

import com.samiy.financemanager.BuildConfig
import com.samiy.financemanager.core.FinanceCoreJson
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

/**
 * Shared OkHttp client for Google Apps Script GET/POST requests with
 * connection pooling, 302 redirect handling, and strict no-cache headers.
 */
object OkHttpGasClient {
    private val sharedPool = ConnectionPool(5, 5, TimeUnit.MINUTES)

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(sharedPool)
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    // Non-idempotent POST requests must never silently auto-retry on a dropped/timed-out connection
    // after Apps Script may have already committed the write.
    private val postClient: OkHttpClient = client.newBuilder()
        .retryOnConnectionFailure(false)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private val JSON_MEDIA = "application/json; charset=UTF-8".toMediaType()

    private fun appendSecretQuery(url: String): String {
        val secret = BuildConfig.GAS_API_SECRET.trim()
        if (secret.isEmpty() || url.contains("apiSecret=")) return url
        val sep = if (url.contains("?")) "&" else "?"
        return "${url}${sep}apiSecret=${URLEncoder.encode(secret, StandardCharsets.UTF_8.name())}"
    }

    private fun appendSecretBody(jsonBody: String): String {
        val secret = BuildConfig.GAS_API_SECRET.trim()
        if (secret.isEmpty()) return jsonBody
        val obj = FinanceCoreJson.parseObjectOrNull(jsonBody) ?: return jsonBody
        if (obj.containsKey("apiSecret")) return jsonBody
        return buildJsonObject {
            obj.forEach { (k, v) -> put(k, v) }
            put("apiSecret", secret)
        }.toString()
    }

    @JvmStatic
    @Throws(IOException::class)
    fun get(url: String): String {
        val reqBuilder = Request.Builder()
            .url(appendSecretQuery(url))
            .header("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate")
            .header("Pragma", "no-cache")
            .header("Expires", "0")
            .get()
        client.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}: ${resp.message}")
            return resp.body?.string() ?: ""
        }
    }

    @JvmStatic
    @Throws(IOException::class)
    fun post(url: String, jsonBody: String): String {
        val req = Request.Builder()
            .url(url)
            .header("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate")
            .header("Pragma", "no-cache")
            .header("Expires", "0")
            .post(appendSecretBody(jsonBody).toRequestBody(JSON_MEDIA))
            .build()
        postClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}: ${resp.message}")
            return resp.body?.string() ?: ""
        }
    }

    @JvmStatic
    fun getPublicRaw(url: String): String? {
        val req = Request.Builder()
            .url(url)
            .header("Cache-Control", "no-cache, no-store, max-age=0")
            .get()
            .build()
        return client.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
    }
}
