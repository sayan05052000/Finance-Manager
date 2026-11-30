package com.samiy.financemanager.data.remote

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Shared OkHttp client for Google Apps Script GET/POST requests with
 * connection pooling, 302 redirect handling, and strict no-cache headers.
 */
object OkHttpGasClient {
    private val client: OkHttpClient = OkHttpClient.Builder()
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

    @JvmStatic
    @Throws(IOException::class)
    fun get(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate")
            .header("Pragma", "no-cache")
            .header("Expires", "0")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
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
            .post(jsonBody.toRequestBody(JSON_MEDIA))
            .build()
        postClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}: ${resp.message}")
            return resp.body?.string() ?: ""
        }
    }
}
