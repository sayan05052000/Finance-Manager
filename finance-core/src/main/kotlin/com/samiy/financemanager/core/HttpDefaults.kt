package com.samiy.financemanager.core

/**
 * Shared HTTP connection pool, timeout, and cache-control defaults used by both
 * Android (`OkHttpGasClient`) and Windows (`DesktopRepository`) transports so
 * retry safety and timeout behavior remain identical across platforms.
 */
object HttpDefaults {
    const val POOL_MAX_IDLE_CONNECTIONS = 5
    const val POOL_KEEP_ALIVE_MINUTES = 5L
    const val CONNECT_TIMEOUT_SECONDS = 30L
    const val READ_TIMEOUT_SECONDS = 90L
    const val WRITE_TIMEOUT_SECONDS = 60L
    const val POST_READ_TIMEOUT_SECONDS = 120L

    val NO_CACHE_HEADERS: Map<String, String> = mapOf(
        "Cache-Control" to "no-cache, no-store, max-age=0, must-revalidate",
        "Pragma" to "no-cache",
        "Expires" to "0"
    )

    const val HEADER_API_SECRET = "X-Api-Secret"
    const val JSON_CONTENT_TYPE = "application/json; charset=UTF-8"
}
