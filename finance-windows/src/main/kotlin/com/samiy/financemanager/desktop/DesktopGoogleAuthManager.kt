package com.samiy.financemanager.desktop

import com.samiy.financemanager.core.GoogleDriveSyncClient
import com.sun.net.httpserver.HttpServer
import java.awt.Desktop
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

object DesktopGoogleAuthManager {

    fun signInWithBrowserPkce(
        clientId: String,
        clientSecret: String
    ): DesktopSecurity.DesktopGoogleSession {
        val cleanId = clientId.trim()
        require(cleanId.isNotEmpty()) {
            "Enter your Google Desktop OAuth Client ID first (from Google Cloud Console -> Credentials)."
        }

        val stateToken = UUID.randomUUID().toString()
        val codeVerifier = GoogleDriveSyncClient.generatePkceVerifier()
        val codeChallenge = GoogleDriveSyncClient.buildPkceChallenge(codeVerifier)
        val callbackFuture = CompletableFuture<Result<String>>()

        val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
        val port = server.address.port
        val redirectUri = "http://127.0.0.1:$port/callback"

        server.createContext("/callback") { ex ->
            val query = ex.requestURI.rawQuery.orEmpty()
            val params = parseQueryParams(query)
            val err = params["error"]
            val returnedState = params["state"]
            val code = params["code"]

            val html = when {
                err != null -> "<html><body style='font-family:sans-serif;padding:24px'><h2>Google Sign-In Cancelled</h2><p>$err</p></body></html>"
                returnedState != stateToken || code.isNullOrBlank() -> "<html><body style='font-family:sans-serif;padding:24px'><h2>Sign-In Failed</h2><p>Invalid OAuth state or missing code.</p></body></html>"
                else -> "<html><body style='font-family:sans-serif;padding:24px;background:#0b0f17;color:#ecf0f8'><h2>Finance Manager — Signed In</h2><p>You can close this browser tab and return to Finance Manager Desktop.</p></body></html>"
            }
            val bytes = html.toByteArray(StandardCharsets.UTF_8)
            ex.responseHeaders.add("Content-Type", "text/html; charset=UTF-8")
            ex.sendResponseHeaders(200, bytes.size.toLong())
            ex.responseBody.use { it.write(bytes) }

            when {
                err != null -> callbackFuture.complete(Result.failure(IllegalStateException("Google Sign-In cancelled: $err")))
                returnedState != stateToken || code.isNullOrBlank() -> callbackFuture.complete(Result.failure(IllegalStateException("Invalid OAuth response")))
                else -> callbackFuture.complete(Result.success(code))
            }
        }
        server.start()
        try {
            val authUrl = GoogleDriveSyncClient.buildAuthorizationUrl(
                clientId = cleanId,
                redirectUri = redirectUri,
                state = stateToken,
                codeChallenge = codeChallenge
            )
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI(authUrl))
            } else {
                throw IllegalStateException("Desktop browser launch is not supported; open: $authUrl")
            }

            val codeResult = callbackFuture.get(180L, TimeUnit.SECONDS)
            val authCode = codeResult.getOrThrow()
            val tokenRes = GoogleDriveSyncClient.exchangeAuthorizationCode(
                clientId = cleanId,
                clientSecret = clientSecret.trim(),
                code = authCode,
                redirectUri = redirectUri,
                codeVerifier = codeVerifier
            )
            val userInfo = GoogleDriveSyncClient.fetchVerifiedUserInfo(tokenRes.accessToken)
            val expiresAt = System.currentTimeMillis() + (maxOf(60L, tokenRes.expiresInSeconds) * 1000L)
            val session = DesktopSecurity.DesktopGoogleSession(
                email = userInfo.email,
                displayName = userInfo.name,
                accessToken = tokenRes.accessToken,
                refreshToken = tokenRes.refreshToken,
                expiresAtMs = expiresAt
            )
            DesktopSecurity.writeGoogleSession(session)
            return session
        } finally {
            try { server.stop(0) } catch (_: Exception) {}
        }
    }

    fun ensureFreshAccessToken(
        clientId: String,
        clientSecret: String
    ): Pair<String, String> {
        val current = DesktopSecurity.readGoogleSession()
            ?: throw IllegalStateException("Sign in with Google first to sync via Google Drive")
        val now = System.currentTimeMillis()
        if (current.accessToken.isNotBlank() && current.expiresAtMs - 60_000L > now) {
            return current.email to current.accessToken
        }
        if (current.refreshToken.isBlank()) {
            throw IllegalStateException("Google session expired — please click Switch / Sign In to re-authorize Drive")
        }
        val cleanId = clientId.trim()
        require(cleanId.isNotEmpty()) { "Google OAuth Client ID is required to refresh session" }
        val refreshed = GoogleDriveSyncClient.refreshAccessToken(
            clientId = cleanId,
            clientSecret = clientSecret.trim(),
            refreshToken = current.refreshToken
        )
        val userInfo = GoogleDriveSyncClient.fetchVerifiedUserInfo(refreshed.accessToken)
        if (!GoogleDriveSyncClient.isSameAccount(current.email, userInfo.email)) {
            throw IllegalStateException("Refreshed token email (${userInfo.email}) does not match signed-in account (${current.email})")
        }
        val updated = current.copy(
            accessToken = refreshed.accessToken,
            refreshToken = refreshed.refreshToken.ifBlank { current.refreshToken },
            expiresAtMs = System.currentTimeMillis() + (maxOf(60L, refreshed.expiresInSeconds) * 1000L)
        )
        DesktopSecurity.writeGoogleSession(updated)
        return updated.email to updated.accessToken
    }

    private fun parseQueryParams(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        val map = linkedMapOf<String, String>()
        raw.split('&').forEach { pair ->
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val k = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8.name())
                val v = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8.name())
                map[k] = v
            }
        }
        return map
    }
}
