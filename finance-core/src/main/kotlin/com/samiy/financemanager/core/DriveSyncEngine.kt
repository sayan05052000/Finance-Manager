package com.samiy.financemanager.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ThreadLocalRandom
import java.util.concurrent.locks.ReentrantLock

@Serializable
data class DriveSyncEnvelope(
    val version: SafeInt = 1,
    val accountEmail: SafeString = "",
    val updatedAtMs: SafeLong = 0L,
    val bundleJson: SafeString = ""
)

data class DriveUserInfo(
    val email: String,
    val emailVerified: Boolean,
    val name: String
)

data class DriveFileMeta(
    val id: String,
    val name: String,
    val modifiedTime: String,
    val etag: String = "",
    val createdTime: String = ""
)

@Serializable
data class DriveSyncLock(
    val lockId: SafeString = "",
    val ownerDeviceId: SafeString = "",
    val ownerEmail: SafeString = "",
    val acquiredAtMs: SafeLong = 0L,
    val expiresAtMs: SafeLong = 0L
)

class DriveLockBusyException(message: String) : IllegalStateException(message)

data class DriveHttpResponse(
    val statusCode: Int,
    val body: String,
    val headers: Map<String, String> = emptyMap()
) {
    fun header(name: String): String? =
        headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value
}

data class DriveSyncOutcome(
    val remoteBundle: PeerSyncBundle?,
    val uploadedNewBundle: Boolean,
    val accountEmail: String,
    val remoteModifiedTime: String,
    val remoteHadChanges: Boolean = false,
    val skippedUnchangedRemote: Boolean = false,
    val resultingBundleDigest: String = ""
)

@Serializable
data class OAuthTokenResult(
    val accessToken: SafeString = "",
    val refreshToken: SafeString = "",
    val expiresInSeconds: SafeLong = 3600L,
    val scope: SafeString = ""
)

interface DriveHttpTransport {
    @Throws(IOException::class)
    fun request(
        method: String,
        url: String,
        headers: Map<String, String> = emptyMap(),
        bodyBytes: ByteArray? = null
    ): Pair<Int, String>

    @Throws(IOException::class)
    fun requestWithHeaders(
        method: String,
        url: String,
        headers: Map<String, String> = emptyMap(),
        bodyBytes: ByteArray? = null
    ): DriveHttpResponse {
        val (code, body) = request(method, url, headers, bodyBytes)
        return DriveHttpResponse(statusCode = code, body = body)
    }
}

object HttpUrlConnectionDriveTransport : DriveHttpTransport {
    override fun request(
        method: String,
        url: String,
        headers: Map<String, String>,
        bodyBytes: ByteArray?
    ): Pair<Int, String> {
        val resp = requestWithHeaders(method, url, headers, bodyBytes)
        return resp.statusCode to resp.body
    }

    override fun requestWithHeaders(
        method: String,
        url: String,
        headers: Map<String, String>,
        bodyBytes: ByteArray?
    ): DriveHttpResponse {
        val effectiveMethod = if (method.equals("PATCH", ignoreCase = true)) "POST" else method
        val conn = (java.net.URI.create(url).toURL().openConnection() as HttpURLConnection).apply {
            requestMethod = effectiveMethod
            if (method.equals("PATCH", ignoreCase = true)) {
                setRequestProperty("X-HTTP-Method-Override", "PATCH")
            }
            connectTimeout = 15_000
            readTimeout = 30_000
            useCaches = false
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
            if (bodyBytes != null) {
                doOutput = true
                outputStream.use { it.write(bodyBytes) }
            }
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
        val body = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() } ?: ""
        val flatHeaders = LinkedHashMap<String, String>()
        conn.headerFields?.forEach { (k, values) ->
            if (!k.isNullOrBlank() && !values.isNullOrEmpty()) {
                flatHeaders[k] = values.last()
            }
        }
        return DriveHttpResponse(statusCode = code, body = body, headers = flatHeaders)
    }
}

/**
 * Pure-JVM Google Drive `appDataFolder` sync engine and OAuth PKCE helpers shared
 * across Android & Windows Desktop. Strictly verifies both devices belong to the
 * exact same signed-in Google account before merging or uploading any changes.
 */
object GoogleDriveSyncClient {
    const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    const val OAUTH_SCOPES = "openid email profile $DRIVE_APPDATA_SCOPE"
    const val SYNC_FILE_NAME = "finmngr_sync_v1.json"
    const val SYNC_LOCK_FILE_NAME = "finmngr_sync_lock_v1.json"
    const val DEFAULT_LOCK_TTL_MS = 45_000L
    const val DEFAULT_LOCK_WAIT_TIMEOUT_MS = 55_000L
    const val DEFAULT_LOCK_POLL_INTERVAL_MS = 900L

    private val inProcessAccountLocks = ConcurrentHashMap<String, ReentrantLock>()

    private const val USERINFO_URL = "https://www.googleapis.com/oauth2/v3/userinfo"
    private const val TOKEN_URL = "https://oauth2.googleapis.com/token"
    private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
    private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"

    fun isSameAccount(localEmail: String?, remoteEmail: String?): Boolean {
        val a = localEmail?.trim().orEmpty()
        val b = remoteEmail?.trim().orEmpty()
        return a.isNotEmpty() && a.equals(b, ignoreCase = true)
    }

    fun computeBundleDigest(bundle: PeerSyncBundle): String {
        val canonical = bundle.copy(googleAccountEmail = "", deviceId = "")
        return SyncProtocol.sha256Hex(FinanceCoreJson.encode(canonical))
    }

    fun generatePkceVerifier(): String {
        val bytes = ByteArray(48).also { SecureRandom().nextBytes(it) }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun buildPkceChallenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(verifier.toByteArray(StandardCharsets.US_ASCII))
        return Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
    }

    fun buildAuthorizationUrl(
        clientId: String,
        redirectUri: String,
        state: String,
        codeChallenge: String
    ): String {
        fun enc(v: String) = URLEncoder.encode(v, StandardCharsets.UTF_8.name())
        return "https://accounts.google.com/o/oauth2/v2/auth" +
            "?client_id=${enc(clientId.trim())}" +
            "&redirect_uri=${enc(redirectUri)}" +
            "&response_type=code" +
            "&scope=${enc(OAUTH_SCOPES)}" +
            "&access_type=offline" +
            "&prompt=${enc("consent select_account")}" +
            "&state=${enc(state)}" +
            "&code_challenge=${enc(codeChallenge)}" +
            "&code_challenge_method=S256"
    }

    fun exchangeAuthorizationCode(
        clientId: String,
        clientSecret: String,
        code: String,
        redirectUri: String,
        codeVerifier: String,
        transport: DriveHttpTransport = HttpUrlConnectionDriveTransport
    ): OAuthTokenResult {
        val params = buildList {
            add("client_id=${encForm(clientId.trim())}")
            if (clientSecret.isNotBlank()) add("client_secret=${encForm(clientSecret.trim())}")
            add("code=${encForm(code.trim())}")
            add("redirect_uri=${encForm(redirectUri)}")
            add("code_verifier=${encForm(codeVerifier)}")
            add("grant_type=authorization_code")
        }.joinToString("&")
        return executeTokenRequest(params, transport)
    }

    fun refreshAccessToken(
        clientId: String,
        clientSecret: String,
        refreshToken: String,
        transport: DriveHttpTransport = HttpUrlConnectionDriveTransport
    ): OAuthTokenResult {
        val params = buildList {
            add("client_id=${encForm(clientId.trim())}")
            if (clientSecret.isNotBlank()) add("client_secret=${encForm(clientSecret.trim())}")
            add("refresh_token=${encForm(refreshToken.trim())}")
            add("grant_type=refresh_token")
        }.joinToString("&")
        return executeTokenRequest(params, transport)
    }

    private fun executeTokenRequest(formBody: String, transport: DriveHttpTransport): OAuthTokenResult {
        val (code, body) = transport.request(
            method = "POST",
            url = TOKEN_URL,
            headers = mapOf("Content-Type" to "application/x-www-form-urlencoded"),
            bodyBytes = formBody.toByteArray(StandardCharsets.UTF_8)
        )
        val obj = FinanceCoreJson.parseObjectOrNull(body)
        if (code !in 200..299) {
            val err = FinanceCoreJson.str(obj, "error_description")
                .ifBlank { FinanceCoreJson.str(obj, "error") }
                .ifBlank { "OAuth token error HTTP $code" }
            throw IllegalStateException(err)
        }
        return OAuthTokenResult(
            accessToken = FinanceCoreJson.str(obj, "access_token"),
            refreshToken = FinanceCoreJson.str(obj, "refresh_token"),
            expiresInSeconds = FinanceCoreJson.longVal(obj, "expires_in", 3600L),
            scope = FinanceCoreJson.str(obj, "scope")
        )
    }

    fun fetchVerifiedUserInfo(
        accessToken: String,
        transport: DriveHttpTransport = HttpUrlConnectionDriveTransport
    ): DriveUserInfo {
        val token = accessToken.trim()
        require(token.isNotEmpty()) { "Missing Google OAuth access token" }
        val (code, body) = transport.request(
            method = "GET",
            url = USERINFO_URL,
            headers = mapOf("Authorization" to "Bearer $token")
        )
        val obj = FinanceCoreJson.parseObjectOrNull(body)
        if (code !in 200..299 || obj == null) {
            throw IllegalStateException("Failed to verify signed-in Google account (HTTP $code)")
        }
        val email = FinanceCoreJson.str(obj, "email").trim()
        require(email.isNotEmpty()) { "Signed-in Google account did not return an email address" }
        return DriveUserInfo(
            email = email,
            emailVerified = FinanceCoreJson.bool(obj, "email_verified", true),
            name = FinanceCoreJson.str(obj, "name", email)
        )
    }

    private class DrivePreconditionFailedException(message: String) : IllegalStateException(message)

    fun findAppDataFiles(
        accessToken: String,
        fileName: String = SYNC_FILE_NAME,
        orderBy: String = "modifiedTime desc",
        pageSize: Int = 10,
        transport: DriveHttpTransport = HttpUrlConnectionDriveTransport
    ): List<DriveFileMeta> {
        val q = URLEncoder.encode("name='$fileName' and trashed=false", StandardCharsets.UTF_8.name())
        val fields = URLEncoder.encode("files(id,name,modifiedTime,createdTime)", StandardCharsets.UTF_8.name())
        val orderParam = URLEncoder.encode(orderBy, StandardCharsets.UTF_8.name())
        val url = "$DRIVE_FILES_URL?spaces=appDataFolder&q=$q&fields=$fields&orderBy=$orderParam&pageSize=$pageSize"
        val resp = transport.requestWithHeaders(
            method = "GET",
            url = url,
            headers = mapOf("Authorization" to "Bearer $accessToken")
        )
        if (resp.statusCode !in 200..299) {
            throw IllegalStateException(extractDriveError(resp.body, resp.statusCode))
        }
        val root = FinanceCoreJson.parseObjectOrNull(resp.body) ?: return emptyList()
        val arr = FinanceCoreJson.arr(root, "files") ?: return emptyList()
        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val id = FinanceCoreJson.str(obj, "id").trim()
            if (id.isEmpty()) null
            else DriveFileMeta(
                id = id,
                name = FinanceCoreJson.str(obj, "name", fileName),
                modifiedTime = FinanceCoreJson.str(obj, "modifiedTime"),
                createdTime = FinanceCoreJson.str(obj, "createdTime")
            )
        }
    }

    fun findAppDataFile(
        accessToken: String,
        fileName: String = SYNC_FILE_NAME,
        transport: DriveHttpTransport = HttpUrlConnectionDriveTransport
    ): DriveFileMeta? = findAppDataFiles(
        accessToken = accessToken,
        fileName = fileName,
        orderBy = "modifiedTime desc",
        pageSize = 1,
        transport = transport
    ).firstOrNull()

    fun downloadFileWithMeta(
        accessToken: String,
        fileId: String,
        transport: DriveHttpTransport = HttpUrlConnectionDriveTransport
    ): Pair<String, String> {
        val url = "$DRIVE_FILES_URL/$fileId?alt=media"
        val resp = transport.requestWithHeaders(
            method = "GET",
            url = url,
            headers = mapOf("Authorization" to "Bearer $accessToken")
        )
        if (resp.statusCode == 412) {
            throw DrivePreconditionFailedException(extractDriveError(resp.body, resp.statusCode))
        }
        if (resp.statusCode !in 200..299) {
            throw IllegalStateException(extractDriveError(resp.body, resp.statusCode))
        }
        val etag = resp.header("ETag").orEmpty().trim()
        return resp.body to etag
    }

    fun downloadFileText(
        accessToken: String,
        fileId: String,
        transport: DriveHttpTransport = HttpUrlConnectionDriveTransport
    ): String = downloadFileWithMeta(accessToken, fileId, transport).first

    fun deleteAppDataFile(
        accessToken: String,
        fileId: String,
        ifMatchEtag: String = "",
        transport: DriveHttpTransport = HttpUrlConnectionDriveTransport
    ) {
        if (fileId.isBlank()) return
        val headers = buildMap {
            put("Authorization", "Bearer $accessToken")
            if (ifMatchEtag.isNotBlank()) put("If-Match", ifMatchEtag)
        }
        val resp = transport.requestWithHeaders(
            method = "DELETE",
            url = "$DRIVE_FILES_URL/$fileId",
            headers = headers
        )
        if (resp.statusCode == 404) return
        if (resp.statusCode == 412) {
            throw DrivePreconditionFailedException(extractDriveError(resp.body, resp.statusCode))
        }
        if (resp.statusCode !in 200..299) {
            throw IllegalStateException(extractDriveError(resp.body, resp.statusCode))
        }
    }

    fun uploadAppDataFile(
        accessToken: String,
        fileName: String,
        existingFileId: String?,
        jsonContent: String,
        transport: DriveHttpTransport = HttpUrlConnectionDriveTransport,
        ifMatchEtag: String = ""
    ): DriveFileMeta {
        val boundary = "finmngr_${UUID.randomUUID().toString().replace("-", "")}"
        val metadataJson = if (existingFileId.isNullOrBlank()) {
            buildJsonObject {
                put("name", fileName)
                put("parents", JsonArray(listOf(kotlinx.serialization.json.JsonPrimitive("appDataFolder"))))
            }.toString()
        } else {
            buildJsonObject {
                put("name", fileName)
            }.toString()
        }

        val out = ByteArrayOutputStream()
        fun writeStr(s: String) = out.write(s.toByteArray(StandardCharsets.UTF_8))
        writeStr("--$boundary\r\n")
        writeStr("Content-Type: application/json; charset=UTF-8\r\n\r\n")
        writeStr(metadataJson)
        writeStr("\r\n--$boundary\r\n")
        writeStr("Content-Type: application/json; charset=UTF-8\r\n\r\n")
        writeStr(jsonContent)
        writeStr("\r\n--$boundary--\r\n")

        val method = if (existingFileId.isNullOrBlank()) "POST" else "PATCH"
        val baseUrl = if (existingFileId.isNullOrBlank()) DRIVE_UPLOAD_URL else "$DRIVE_UPLOAD_URL/$existingFileId"
        val fields = URLEncoder.encode("id,name,modifiedTime,createdTime", StandardCharsets.UTF_8.name())
        val url = "$baseUrl?uploadType=multipart&fields=$fields"

        val headers = buildMap {
            put("Authorization", "Bearer $accessToken")
            put("Content-Type", "multipart/related; boundary=$boundary")
            if (!existingFileId.isNullOrBlank() && ifMatchEtag.isNotBlank()) {
                put("If-Match", ifMatchEtag)
            }
        }
        val resp = transport.requestWithHeaders(
            method = method,
            url = url,
            headers = headers,
            bodyBytes = out.toByteArray()
        )
        if (resp.statusCode == 412) {
            throw DrivePreconditionFailedException(extractDriveError(resp.body, resp.statusCode))
        }
        if (resp.statusCode !in 200..299) {
            throw IllegalStateException(extractDriveError(resp.body, resp.statusCode))
        }
        val obj = FinanceCoreJson.parseObjectOrNull(resp.body)
        return DriveFileMeta(
            id = FinanceCoreJson.str(obj, "id", existingFileId.orEmpty()),
            name = FinanceCoreJson.str(obj, "name", fileName),
            modifiedTime = FinanceCoreJson.str(obj, "modifiedTime"),
            etag = resp.header("ETag").orEmpty().trim(),
            createdTime = FinanceCoreJson.str(obj, "createdTime")
        )
    }

    private fun acquireDistributedLock(
        accessToken: String,
        ownerEmail: String,
        ownerDeviceId: String,
        lockFileName: String,
        lockTtlMs: Long,
        lockWaitTimeoutMs: Long,
        lockPollIntervalMs: Long,
        transport: DriveHttpTransport
    ): DriveFileMeta {
        val startMs = System.currentTimeMillis()
        while (true) {
            val now = System.currentTimeMillis()
            val existingLocks = findAppDataFiles(
                accessToken = accessToken,
                fileName = lockFileName,
                orderBy = "createdTime asc,modifiedTime asc",
                pageSize = 10,
                transport = transport
            )
            if (existingLocks.isNotEmpty()) {
                var blockingActiveLock = false
                for (candidate in existingLocks) {
                    val downloaded = runCatching { downloadFileWithMeta(accessToken, candidate.id, transport) }.getOrNull()
                        ?: continue
                    val parsedLock = FinanceCoreJson.decodeOrNull<DriveSyncLock>(downloaded.first)
                    val isForeignActive = parsedLock != null &&
                        parsedLock.expiresAtMs > now &&
                        parsedLock.ownerDeviceId.isNotBlank() &&
                        !parsedLock.ownerDeviceId.equals(ownerDeviceId, ignoreCase = false)
                    if (isForeignActive) {
                        blockingActiveLock = true
                        break
                    }
                    // Stale, expired, or left over by same crashed device — safely clear with ETag guard
                    try { deleteAppDataFile(accessToken, candidate.id, downloaded.second, transport) } catch (_: Exception) {}
                }
                if (blockingActiveLock) {
                    if (System.currentTimeMillis() - startMs >= lockWaitTimeoutMs) {
                        throw DriveLockBusyException("Google Drive sync lock is currently held by another device")
                    }
                    sleepJittered(lockPollIntervalMs)
                    continue
                }
            }

            val lockId = UUID.randomUUID().toString()
            val lockPayload = DriveSyncLock(
                lockId = lockId,
                ownerDeviceId = ownerDeviceId,
                ownerEmail = ownerEmail,
                acquiredAtMs = now,
                expiresAtMs = now + maxOf(5_000L, lockTtlMs)
            )
            val createdLock = uploadAppDataFile(
                accessToken = accessToken,
                fileName = lockFileName,
                existingFileId = null,
                jsonContent = FinanceCoreJson.encode(lockPayload),
                transport = transport
            )

            // Resolve simultaneous lock creation races deterministically: earliest createdTime / smallest id wins
            val confirmLocks = findAppDataFiles(
                accessToken = accessToken,
                fileName = lockFileName,
                orderBy = "createdTime asc,modifiedTime asc",
                pageSize = 10,
                transport = transport
            )
            val winner = confirmLocks.minWithOrNull(
                compareBy<DriveFileMeta> { it.createdTime.ifBlank { "9999" } }.thenBy { it.id }
            )
            if (winner == null || winner.id == createdLock.id) {
                return createdLock
            }
            // Lost split-brain lock race: remove our loser lock and retry after jittered backoff
            try { deleteAppDataFile(accessToken, createdLock.id, transport = transport) } catch (_: Exception) {}
            if (System.currentTimeMillis() - startMs >= lockWaitTimeoutMs) {
                throw DriveLockBusyException("Google Drive sync lock is busy with another device")
            }
            sleepJittered(lockPollIntervalMs)
        }
    }

    @Volatile
    var lockPollSleeper: (Long) -> Unit = { ms -> Thread.sleep(ms) }

    private fun sleepJittered(baseMs: Long) {
        val safeBase = maxOf(25L, baseMs)
        val jitter = if (safeBase >= 4L) ThreadLocalRandom.current().nextLong(safeBase / 2L) else 0L
        try {
            lockPollSleeper(safeBase + jitter)
        } catch (ie: InterruptedException) {
            Thread.currentThread().interrupt()
            throw DriveLockBusyException("Google Drive sync interrupted while waiting for lock")
        }
    }

    private fun shouldUploadMergedBundle(
        remoteBundle: PeerSyncBundle?,
        rebuilt: PeerSyncBundle,
        forceUpload: Boolean
    ): Boolean {
        if (remoteBundle == null || forceUpload) return true
        if (rebuilt.workspaceResetAtMs > remoteBundle.workspaceResetAtMs) return true
        if (rebuilt.pinCredential != remoteBundle.pinCredential) return true
        if (rebuilt.pendingState != remoteBundle.pendingState) return true
        if (rebuilt.flushedSyncIds.toSet() != remoteBundle.flushedSyncIds.toSet()) return true
        if (rebuilt.lastSheetSyncAtMs > remoteBundle.lastSheetSyncAtMs) return true
        if (rebuilt.lastCompactedAtMs > remoteBundle.lastCompactedAtMs) return true
        if (rebuilt.dbRevision.isNotBlank() && rebuilt.dbRevision != remoteBundle.dbRevision) return true
        if (remoteBundle.databaseJson.trim().length <= 4 && rebuilt.databaseJson.trim().length > 4) return true
        return false
    }

    /**
     * Synchronizes local changes & PIN via Google Drive `appDataFolder` ONLY when the active
     * Google OAuth token matches `expectedLocalEmail` and any remote bundle belongs to the
     * exact same Google account email. Uses both an in-process per-account lock and a Drive
     * cooperative distributed lease lock (`finmngr_sync_lock_v1.json`) + `If-Match` ETag CAS
     * so two devices never read and write simultaneously.
     * When [overwriteRemote] is true (used after Workspace Reset), Drive `finmngr_sync_v1.json`
     * is overwritten with [buildLocalBundle] without re-merging prior remote data.
     */
    fun syncWithGoogleDrive(
        accessToken: String,
        expectedLocalEmail: String,
        buildLocalBundle: () -> PeerSyncBundle,
        applyRemoteAndRebuildLocal: (PeerSyncBundle?) -> PeerSyncBundle,
        fileName: String = SYNC_FILE_NAME,
        transport: DriveHttpTransport = HttpUrlConnectionDriveTransport,
        forceUpload: Boolean = true,
        overwriteRemote: Boolean = false,
        onPrepareUploadBundle: ((PeerSyncBundle) -> PeerSyncBundle)? = null,
        lockFileName: String = SYNC_LOCK_FILE_NAME,
        lockTtlMs: Long = DEFAULT_LOCK_TTL_MS,
        lockWaitTimeoutMs: Long = DEFAULT_LOCK_WAIT_TIMEOUT_MS,
        lockPollIntervalMs: Long = DEFAULT_LOCK_POLL_INTERVAL_MS,
        lastKnownRemoteModifiedTime: String = "",
        lastKnownBundleDigest: String = ""
    ): DriveSyncOutcome {
        val localEmail = expectedLocalEmail.trim()
        require(localEmail.isNotEmpty()) { "Sign in with a Google account first to sync via Google Drive" }

        val inProcessKey = "${fileName}:${localEmail.lowercase()}"
        val processMutex = inProcessAccountLocks.computeIfAbsent(inProcessKey) { ReentrantLock() }
        processMutex.lock()
        try {
            val tokenUser = fetchVerifiedUserInfo(accessToken, transport)
            if (!isSameAccount(localEmail, tokenUser.email)) {
                throw IllegalStateException(
                    "Account mismatch: app is signed in as $localEmail, but Drive token belongs to ${tokenUser.email}"
                )
            }

            val initialLocal = buildLocalBundle()
            val initialLocalDigest = computeBundleDigest(initialLocal)
            if (!overwriteRemote &&
                !forceUpload &&
                lastKnownRemoteModifiedTime.isNotBlank() &&
                lastKnownBundleDigest.isNotBlank() &&
                initialLocal.pendingState.isEmpty() &&
                initialLocalDigest == lastKnownBundleDigest
            ) {
                val quickMeta = findAppDataFile(accessToken, fileName, transport)
                if (quickMeta != null &&
                    quickMeta.modifiedTime.isNotBlank() &&
                    quickMeta.modifiedTime == lastKnownRemoteModifiedTime
                ) {
                    return DriveSyncOutcome(
                        remoteBundle = null,
                        uploadedNewBundle = false,
                        accountEmail = tokenUser.email,
                        remoteModifiedTime = quickMeta.modifiedTime,
                        remoteHadChanges = false,
                        skippedUnchangedRemote = true,
                        resultingBundleDigest = initialLocalDigest
                    )
                }
            }

            val localDeviceId = initialLocal.deviceId.ifBlank { "dev-" + UUID.randomUUID().toString() }
            val heldLock = acquireDistributedLock(
                accessToken = accessToken,
                ownerEmail = tokenUser.email,
                ownerDeviceId = localDeviceId,
                lockFileName = lockFileName,
                lockTtlMs = lockTtlMs,
                lockWaitTimeoutMs = lockWaitTimeoutMs,
                lockPollIntervalMs = lockPollIntervalMs,
                transport = transport
            )

            try {
                var attempts = 0
                while (true) {
                    attempts++
                    val existingFile = findAppDataFile(accessToken, fileName, transport)
                    var remoteBundle: PeerSyncBundle? = null
                    var remoteEtag = ""
                    if (existingFile != null) {
                        val (rawEnvelope, downloadedEtag) = downloadFileWithMeta(accessToken, existingFile.id, transport)
                        remoteEtag = downloadedEtag
                        val env = FinanceCoreJson.decodeOrNull<DriveSyncEnvelope>(rawEnvelope)
                            ?: throw IllegalStateException("Corrupt Google Drive sync file")
                        if (env.accountEmail.isNotBlank() && !isSameAccount(localEmail, env.accountEmail)) {
                            throw IllegalStateException(
                                "Drive sync rejected: remote file belongs to ${env.accountEmail}, current account is $localEmail"
                            )
                        }
                        val parsedBundle = FinanceCoreJson.decodeOrNull<PeerSyncBundle>(env.bundleJson)
                            ?: throw IllegalStateException("Corrupt bundle inside Google Drive sync file")
                        if (parsedBundle.googleAccountEmail.isNotBlank() &&
                            !isSameAccount(localEmail, parsedBundle.googleAccountEmail)
                        ) {
                            throw IllegalStateException(
                                "Drive sync rejected: remote bundle belongs to ${parsedBundle.googleAccountEmail}, not $localEmail"
                            )
                        }
                        remoteBundle = parsedBundle
                    }

                    val localBefore = buildLocalBundle()
                    val remoteHadChanges = if (!overwriteRemote && remoteBundle != null) {
                        val preview = PeerSyncProtocol.mergeBundles(localBefore, remoteBundle)
                        !preview.incomingNewPendingState.isEmpty() ||
                            preview.shouldAdoptPeerBaseDb ||
                            preview.resolvedWorkspaceResetAtMs > localBefore.workspaceResetAtMs ||
                            preview.resolvedLastCompactedAtMs > localBefore.lastCompactedAtMs ||
                            (preview.resolvedPin != null && preview.resolvedPin != localBefore.pinCredential) ||
                            preview.mergedFlushedIds.size > localBefore.flushedSyncIds.distinct().size
                    } else {
                        false
                    }

                    val rebuilt = if (!overwriteRemote && remoteBundle != null) {
                        applyRemoteAndRebuildLocal(remoteBundle)
                    } else {
                        localBefore
                    }
                    val uploadCandidate = if (!overwriteRemote && onPrepareUploadBundle != null) {
                        onPrepareUploadBundle(rebuilt)
                    } else {
                        rebuilt
                    }

                    if (!overwriteRemote && !shouldUploadMergedBundle(remoteBundle, uploadCandidate, forceUpload)) {
                        return DriveSyncOutcome(
                            remoteBundle = remoteBundle,
                            uploadedNewBundle = false,
                            accountEmail = tokenUser.email,
                            remoteModifiedTime = existingFile?.modifiedTime.orEmpty(),
                            remoteHadChanges = remoteHadChanges,
                            resultingBundleDigest = computeBundleDigest(uploadCandidate)
                        )
                    }

                    val stampedBundle = uploadCandidate.copy(googleAccountEmail = tokenUser.email)
                    val nextEnvelope = DriveSyncEnvelope(
                        version = 1,
                        accountEmail = tokenUser.email,
                        updatedAtMs = System.currentTimeMillis(),
                        bundleJson = FinanceCoreJson.encode(stampedBundle)
                    )
                    try {
                        val uploadedMeta = uploadAppDataFile(
                            accessToken = accessToken,
                            fileName = fileName,
                            existingFileId = existingFile?.id,
                            jsonContent = FinanceCoreJson.encode(nextEnvelope),
                            transport = transport,
                            ifMatchEtag = remoteEtag
                        )
                        return DriveSyncOutcome(
                            remoteBundle = remoteBundle,
                            uploadedNewBundle = true,
                            accountEmail = tokenUser.email,
                            remoteModifiedTime = uploadedMeta.modifiedTime.ifBlank { existingFile?.modifiedTime.orEmpty() },
                            remoteHadChanges = remoteHadChanges,
                            resultingBundleDigest = computeBundleDigest(stampedBundle)
                        )
                    } catch (casEx: DrivePreconditionFailedException) {
                        if (attempts >= 3) throw casEx
                        sleepJittered(minOf(lockPollIntervalMs, 300L))
                    }
                }
            } finally {
                try { deleteAppDataFile(accessToken, heldLock.id, transport = transport) } catch (_: Exception) {}
            }
        } finally {
            processMutex.unlock()
        }
    }

    private fun extractDriveError(body: String, httpCode: Int): String {
        val root = FinanceCoreJson.parseObjectOrNull(body)
        val errObj = FinanceCoreJson.obj(root, "error")
        val msg = FinanceCoreJson.str(errObj, "message").ifBlank { FinanceCoreJson.str(root, "error_description") }
        return if (msg.isNotBlank()) "Google Drive HTTP $httpCode: $msg" else "Google Drive HTTP $httpCode"
    }

    private fun encForm(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8.name())
}
