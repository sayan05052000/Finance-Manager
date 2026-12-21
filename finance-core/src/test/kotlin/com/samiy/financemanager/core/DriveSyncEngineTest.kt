package com.samiy.financemanager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class DriveSyncEngineTest {

    private data class StoredDriveFile(
        val id: String,
        val name: String,
        val createdTime: String,
        var modifiedTime: String,
        var etag: String,
        var content: String
    )

    private class FakeDriveTransport(
        private val userEmail: String,
        initialSyncJson: String? = null,
        initialLockJson: String? = null
    ) : DriveHttpTransport {
        private val lock = Any()
        private var seq = 1
        private val files = LinkedHashMap<String, StoredDriveFile>()

        var lastUploadMethod: String? = null
        var uploadedSyncBody: String? = null
        val syncUploadCount = AtomicInteger(0)
        val syncDownloadCount = AtomicInteger(0)
        var simulateOncePrecondition412ForSyncPatch = false

        init {
            if (initialSyncJson != null) {
                files["file-123"] = StoredDriveFile(
                    id = "file-123",
                    name = GoogleDriveSyncClient.SYNC_FILE_NAME,
                    createdTime = "2026-12-08T01:00:00.000Z",
                    modifiedTime = "2026-12-08T01:00:00.000Z",
                    etag = "\"etag-1\"",
                    content = initialSyncJson
                )
            }
            if (initialLockJson != null) {
                files["lock-existing"] = StoredDriveFile(
                    id = "lock-existing",
                    name = GoogleDriveSyncClient.SYNC_LOCK_FILE_NAME,
                    createdTime = "2026-12-08T01:00:01.000Z",
                    modifiedTime = "2026-12-08T01:00:01.000Z",
                    etag = "\"etag-lock-1\"",
                    content = initialLockJson
                )
            }
        }

        fun currentSyncJson(): String? = synchronized(lock) {
            files.values.firstOrNull { it.name == GoogleDriveSyncClient.SYNC_FILE_NAME }?.content
        }

        fun currentLocksCount(): Int = synchronized(lock) {
            files.values.count { it.name == GoogleDriveSyncClient.SYNC_LOCK_FILE_NAME }
        }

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
            return when {
                url.contains("oauth2/v3/userinfo") -> DriveHttpResponse(
                    200,
                    """{"email":"$userEmail","email_verified":true,"name":"Test User"}"""
                )

                url.contains("/drive/v3/files?") -> synchronized(lock) {
                    val qRaw = url.substringAfter("q=", "").substringBefore("&")
                    val qDecoded = URLDecoder.decode(qRaw, StandardCharsets.UTF_8.name())
                    val targetName = Regex("name='([^']+)'").find(qDecoded)?.groupValues?.getOrNull(1)
                    val matched = files.values
                        .filter { targetName == null || it.name == targetName }
                        .sortedBy { it.createdTime }
                    val jsonArr = matched.joinToString(",") { f ->
                        """{"id":"${f.id}","name":"${f.name}","createdTime":"${f.createdTime}","modifiedTime":"${f.modifiedTime}"}"""
                    }
                    DriveHttpResponse(200, """{"files":[$jsonArr]}""")
                }

                url.contains("/drive/v3/files/") && url.contains("?alt=media") -> synchronized(lock) {
                    val fileId = url.substringAfter("/drive/v3/files/").substringBefore("?")
                    val entry = files[fileId]
                        ?: return@synchronized DriveHttpResponse(404, """{"error":{"message":"File not found: $fileId"}}""")
                    if (entry.name == GoogleDriveSyncClient.SYNC_FILE_NAME) {
                        syncDownloadCount.incrementAndGet()
                    }
                    DriveHttpResponse(200, entry.content, mapOf("ETag" to entry.etag))
                }

                method.equals("DELETE", ignoreCase = true) && url.contains("/drive/v3/files/") -> synchronized(lock) {
                    val fileId = url.substringAfter("/drive/v3/files/").substringBefore("?")
                    val existing = files[fileId]
                        ?: return@synchronized DriveHttpResponse(404, """{"error":{"message":"Not found"}}""")
                    val ifMatch = headers["If-Match"]?.trim().orEmpty()
                    if (ifMatch.isNotEmpty() && ifMatch != existing.etag) {
                        return@synchronized DriveHttpResponse(412, """{"error":{"message":"Precondition Failed"}}""")
                    }
                    files.remove(fileId)
                    DriveHttpResponse(204, "")
                }

                url.contains("/upload/drive/v3/files") -> synchronized(lock) {
                    val raw = bodyBytes?.toString(Charsets.UTF_8) ?: ""
                    val parts = raw.split("\r\n\r\n")
                    val metaPart = parts.getOrNull(1)?.substringBefore("\r\n--finmngr_") ?: "{}"
                    val metaObj = FinanceCoreJson.parseObjectOrNull(metaPart)
                    val fileName = FinanceCoreJson.str(metaObj, "name", GoogleDriveSyncClient.SYNC_FILE_NAME)
                    val payloadPart = parts.getOrNull(2)?.substringBefore("\r\n--finmngr_") ?: ""

                    val isPatch = url.contains("/upload/drive/v3/files/")
                    val targetId = if (isPatch) {
                        url.substringAfter("/upload/drive/v3/files/").substringBefore("?")
                    } else {
                        val n = seq++
                        if (fileName == GoogleDriveSyncClient.SYNC_LOCK_FILE_NAME) "lock-$n" else "file-$n"
                    }
                    val existing = files[targetId]
                    if (isPatch) {
                        if (existing == null) {
                            return@synchronized DriveHttpResponse(404, """{"error":{"message":"File not found"}}""")
                        }
                        if (fileName == GoogleDriveSyncClient.SYNC_FILE_NAME && simulateOncePrecondition412ForSyncPatch) {
                            simulateOncePrecondition412ForSyncPatch = false
                            // Simulate another writer slipping in before our PATCH
                            existing.etag = "\"etag-raced-${seq++}\""
                            return@synchronized DriveHttpResponse(412, """{"error":{"message":"ETag mismatch"}}""")
                        }
                        val ifMatch = headers["If-Match"]?.trim().orEmpty()
                        if (ifMatch.isNotEmpty() && ifMatch != existing.etag) {
                            return@synchronized DriveHttpResponse(412, """{"error":{"message":"ETag mismatch"}}""")
                        }
                    }

                    val nextSeq = seq++
                    val newEtag = "\"etag-$nextSeq\""
                    val created = existing?.createdTime ?: "2026-12-08T01:00:${nextSeq.toString().padStart(2, '0')}.000Z"
                    val modified = "2026-12-08T01:05:${nextSeq.toString().padStart(2, '0')}.000Z"
                    files[targetId] = StoredDriveFile(
                        id = targetId,
                        name = fileName,
                        createdTime = created,
                        modifiedTime = modified,
                        etag = newEtag,
                        content = payloadPart
                    )
                    if (fileName == GoogleDriveSyncClient.SYNC_FILE_NAME) {
                        lastUploadMethod = method
                        uploadedSyncBody = payloadPart
                        syncUploadCount.incrementAndGet()
                    }
                    DriveHttpResponse(
                        200,
                        """{"id":"$targetId","name":"$fileName","createdTime":"$created","modifiedTime":"$modified"}""",
                        mapOf("ETag" to newEtag)
                    )
                }

                else -> DriveHttpResponse(404, """{"error":{"message":"Unknown URL: $url"}}""")
            }
        }
    }

    @Test
    fun `pkce challenge and authorization URL include drive appdata scope`() {
        val verifier = GoogleDriveSyncClient.generatePkceVerifier()
        val challenge = GoogleDriveSyncClient.buildPkceChallenge(verifier)
        assertTrue(challenge.isNotBlank())
        assertTrue(challenge != verifier)

        val url = GoogleDriveSyncClient.buildAuthorizationUrl(
            clientId = "test-client-id.apps.googleusercontent.com",
            redirectUri = "http://127.0.0.1:4444/callback",
            state = "st-1",
            codeChallenge = challenge
        )
        assertTrue(url.contains("drive.appdata"))
        assertTrue(url.contains("code_challenge_method=S256"))
    }

    @Test
    fun `syncWithGoogleDrive succeeds and merges bundles when both devices share the same email`() {
        val remotePin = AppPinSecurity.createCredential("4321").copy(updatedAtMs = 999_000L)
        val remoteBundle = PeerSyncBundle(
            deviceId = "windows-1",
            deviceName = "PC",
            googleAccountEmail = "otheruser@gmail.com",
            pinCredential = remotePin,
            pendingState = PendingSyncState(
                rawActions = mutableListOf("""{"action":"addCategory","categoryName":"Food","subCategory":"Coffee"}""")
            ),
            databaseJson = "{}"
        )
        val initialEnvelope = DriveSyncEnvelope(
            version = 1,
            accountEmail = "otheruser@gmail.com",
            updatedAtMs = 1000L,
            bundleJson = FinanceCoreJson.encode(remoteBundle)
        )
        val transport = FakeDriveTransport(
            userEmail = "otheruser@gmail.com",
            initialSyncJson = FinanceCoreJson.encode(initialEnvelope)
        )

        val localBundle = PeerSyncBundle(
            deviceId = "android-1",
            deviceName = "Phone",
            googleAccountEmail = "otheruser@gmail.com",
            pendingState = PendingSyncState(
                dirtyTransactions = mutableListOf("""{"op":"add","syncId":"tx-local-1"}""")
            ),
            databaseJson = "{}"
        )

        var mergedResult: PeerSyncMergeResult? = null
        val outcome = GoogleDriveSyncClient.syncWithGoogleDrive(
            accessToken = "tok-valid",
            expectedLocalEmail = "otheruser@gmail.com",
            buildLocalBundle = { localBundle },
            applyRemoteAndRebuildLocal = { remote ->
                val res = PeerSyncProtocol.mergeBundles(localBundle, remote!!)
                mergedResult = res
                localBundle.copy(
                    pinCredential = res.resolvedPin,
                    pendingState = res.mergedPendingState
                )
            },
            transport = transport
        )

        assertEquals("otheruser@gmail.com", outcome.accountEmail)
        assertTrue(outcome.uploadedNewBundle)
        assertTrue(outcome.remoteHadChanges)
        assertNotNull(mergedResult)
        assertEquals(remotePin, mergedResult!!.resolvedPin)
        assertEquals(1, mergedResult!!.mergedPendingState.dirtyTransactions.size)
        assertEquals(1, mergedResult!!.mergedPendingState.rawActions.size)
        assertEquals("PATCH", transport.lastUploadMethod)
        assertTrue(transport.uploadedSyncBody!!.contains("otheruser@gmail.com"))
        assertEquals(0, transport.currentLocksCount())
    }

    @Test
    fun `syncWithGoogleDrive rejects sync when OAuth token email or remote bundle email differs`() {
        val mismatchTransport = FakeDriveTransport(userEmail = "bob@gmail.com")
        try {
            GoogleDriveSyncClient.syncWithGoogleDrive(
                accessToken = "tok-bob",
                expectedLocalEmail = "alice@gmail.com",
                buildLocalBundle = { PeerSyncBundle(deviceId = "a") },
                applyRemoteAndRebuildLocal = { PeerSyncBundle(deviceId = "a") },
                transport = mismatchTransport
            )
            fail("Expected IllegalStateException on mismatched OAuth email")
        } catch (ex: IllegalStateException) {
            assertTrue(ex.message!!.contains("Account mismatch"))
        }

        val foreignEnvelope = DriveSyncEnvelope(
            version = 1,
            accountEmail = "other@gmail.com",
            bundleJson = FinanceCoreJson.encode(PeerSyncBundle(deviceId = "x", googleAccountEmail = "other@gmail.com"))
        )
        val crossAccountTransport = FakeDriveTransport(
            userEmail = "alice@gmail.com",
            initialSyncJson = FinanceCoreJson.encode(foreignEnvelope)
        )
        try {
            GoogleDriveSyncClient.syncWithGoogleDrive(
                accessToken = "tok-alice",
                expectedLocalEmail = "alice@gmail.com",
                buildLocalBundle = { PeerSyncBundle(deviceId = "a", googleAccountEmail = "alice@gmail.com") },
                applyRemoteAndRebuildLocal = { PeerSyncBundle(deviceId = "a") },
                transport = crossAccountTransport
            )
            fail("Expected IllegalStateException on cross-account Drive envelope")
        } catch (ex: IllegalStateException) {
            assertTrue(ex.message!!.contains("Drive sync rejected"))
        }
    }

    @Test
    fun `active foreign lock blocks simultaneous read and write until timeout`() {
        val remoteBundle = PeerSyncBundle(deviceId = "windows-1", googleAccountEmail = "alice@gmail.com")
        val syncEnv = DriveSyncEnvelope(
            version = 1,
            accountEmail = "alice@gmail.com",
            bundleJson = FinanceCoreJson.encode(remoteBundle)
        )
        val activeLock = DriveSyncLock(
            lockId = "lock-win",
            ownerDeviceId = "windows-1",
            ownerEmail = "alice@gmail.com",
            acquiredAtMs = System.currentTimeMillis(),
            expiresAtMs = System.currentTimeMillis() + 60_000L
        )
        val transport = FakeDriveTransport(
            userEmail = "alice@gmail.com",
            initialSyncJson = FinanceCoreJson.encode(syncEnv),
            initialLockJson = FinanceCoreJson.encode(activeLock)
        )

        try {
            GoogleDriveSyncClient.syncWithGoogleDrive(
                accessToken = "tok-alice",
                expectedLocalEmail = "alice@gmail.com",
                buildLocalBundle = { PeerSyncBundle(deviceId = "android-1", googleAccountEmail = "alice@gmail.com") },
                applyRemoteAndRebuildLocal = { it!! },
                transport = transport,
                lockWaitTimeoutMs = 150L,
                lockPollIntervalMs = 30L
            )
            fail("Expected DriveLockBusyException when foreign device holds unexpired lock")
        } catch (_: DriveLockBusyException) {
            // Expected
        }
        assertEquals(0, transport.syncDownloadCount.get())
        assertEquals(0, transport.syncUploadCount.get())
    }

    @Test
    fun `noop background poll skips upload and 412 precondition retries cleanly`() {
        val sharedPin = AppPinSecurity.createCredential("1234").copy(updatedAtMs = 1000L)
        val sharedBundle = PeerSyncBundle(
            deviceId = "win-1",
            googleAccountEmail = "alice@gmail.com",
            pinCredential = sharedPin,
            pendingState = PendingSyncState(
                dirtyTransactions = mutableListOf("""{"op":"add","syncId":"tx-1"}""")
            ),
            databaseJson = "{\"accounts\":[]}"
        )
        val transport = FakeDriveTransport(
            userEmail = "alice@gmail.com",
            initialSyncJson = FinanceCoreJson.encode(
                DriveSyncEnvelope(1, "alice@gmail.com", 1000L, FinanceCoreJson.encode(sharedBundle))
            )
        )

        // 1. Background poll with identical local state skips PATCH upload
        val pollOutcome = GoogleDriveSyncClient.syncWithGoogleDrive(
            accessToken = "tok",
            expectedLocalEmail = "alice@gmail.com",
            buildLocalBundle = { sharedBundle.copy(deviceId = "and-1") },
            applyRemoteAndRebuildLocal = { sharedBundle.copy(deviceId = "and-1") },
            transport = transport,
            forceUpload = false
        )
        assertFalse(pollOutcome.uploadedNewBundle)
        assertEquals(0, transport.syncUploadCount.get())
        assertEquals(0, transport.currentLocksCount())

        // 2. Upload encountering HTTP 412 re-downloads with new ETag and succeeds
        transport.simulateOncePrecondition412ForSyncPatch = true
        val localWithExtra = sharedBundle.copy(
            deviceId = "and-1",
            pendingState = PendingSyncState(
                dirtyTransactions = mutableListOf(
                    """{"op":"add","syncId":"tx-1"}""",
                    """{"op":"add","syncId":"tx-2"}"""
                )
            )
        )
        val writeOutcome = GoogleDriveSyncClient.syncWithGoogleDrive(
            accessToken = "tok",
            expectedLocalEmail = "alice@gmail.com",
            buildLocalBundle = { localWithExtra },
            applyRemoteAndRebuildLocal = { localWithExtra },
            transport = transport,
            forceUpload = true,
            lockPollIntervalMs = 20L
        )
        assertTrue(writeOutcome.uploadedNewBundle)
        assertEquals(1, transport.syncUploadCount.get())
        assertTrue(transport.currentSyncJson()!!.contains("tx-2"))
        assertEquals(0, transport.currentLocksCount())
    }

    @Test
    fun `concurrent two-device Drive sync preserves both mutations via lock serialization`() {
        val baseBundle = PeerSyncBundle(
            deviceId = "seed",
            googleAccountEmail = "alice@gmail.com",
            databaseJson = "{\"accounts\":[]}"
        )
        val transport = FakeDriveTransport(
            userEmail = "alice@gmail.com",
            initialSyncJson = FinanceCoreJson.encode(
                DriveSyncEnvelope(1, "alice@gmail.com", 100L, FinanceCoreJson.encode(baseBundle))
            )
        )

        var androidBundle = baseBundle.copy(
            deviceId = "android-1",
            pendingState = PendingSyncState(dirtyTransactions = mutableListOf("""{"op":"add","syncId":"tx-android"}"""))
        )
        var windowsBundle = baseBundle.copy(
            deviceId = "windows-1",
            pendingState = PendingSyncState(dirtyTransactions = mutableListOf("""{"op":"add","syncId":"tx-windows"}"""))
        )

        val gate = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(2)
        val f1 = pool.submit<DriveSyncOutcome> {
            gate.await(5, TimeUnit.SECONDS)
            GoogleDriveSyncClient.syncWithGoogleDrive(
                accessToken = "tok",
                expectedLocalEmail = "alice@gmail.com",
                buildLocalBundle = { androidBundle },
                applyRemoteAndRebuildLocal = { remote ->
                    val merged = PeerSyncProtocol.mergeBundles(androidBundle, remote!!)
                    androidBundle = androidBundle.copy(pendingState = merged.mergedPendingState)
                    androidBundle
                },
                transport = transport,
                forceUpload = true,
                lockPollIntervalMs = 25L,
                lockWaitTimeoutMs = 5_000L
            )
        }
        val f2 = pool.submit<DriveSyncOutcome> {
            gate.await(5, TimeUnit.SECONDS)
            GoogleDriveSyncClient.syncWithGoogleDrive(
                accessToken = "tok",
                expectedLocalEmail = "alice@gmail.com",
                buildLocalBundle = { windowsBundle },
                applyRemoteAndRebuildLocal = { remote ->
                    val merged = PeerSyncProtocol.mergeBundles(windowsBundle, remote!!)
                    windowsBundle = windowsBundle.copy(pendingState = merged.mergedPendingState)
                    windowsBundle
                },
                transport = transport,
                forceUpload = true,
                lockPollIntervalMs = 25L,
                lockWaitTimeoutMs = 5_000L
            )
        }

        gate.countDown()
        val o1 = f1.get(10, TimeUnit.SECONDS)
        val o2 = f2.get(10, TimeUnit.SECONDS)
        pool.shutdown()

        assertTrue(o1.uploadedNewBundle)
        assertTrue(o2.uploadedNewBundle)
        val finalDriveJson = transport.currentSyncJson()!!
        assertTrue(finalDriveJson.contains("tx-android"))
        assertTrue(finalDriveJson.contains("tx-windows"))
        assertEquals(0, transport.currentLocksCount())
    }

    @Test
    fun `overwriteRemote wipes contaminated Drive backup without calling applyRemoteAndRebuildLocal`() {
        val sharedPin = AppPinSecurity.createCredential("1234").copy(updatedAtMs = 1000L)
        val contaminatedRemote = PeerSyncBundle(
            deviceId = "windows-old",
            googleAccountEmail = "alice@gmail.com",
            pinCredential = sharedPin,
            lastSheetSyncAtMs = 99_000L,
            workspaceResetAtMs = 0L,
            dbRevision = "rev-99",
            pendingState = PendingSyncState(
                dirtyTransactions = mutableListOf("""{"op":"add","syncId":"stale-tx"}""")
            ),
            databaseJson = """{"goals":[{"name":"Health And Life Insurance","targetAmount":60000.0}]}"""
        )
        val transport = FakeDriveTransport(
            userEmail = "alice@gmail.com",
            initialSyncJson = FinanceCoreJson.encode(
                DriveSyncEnvelope(1, "alice@gmail.com", 100L, FinanceCoreJson.encode(contaminatedRemote))
            )
        )

        val cleanLocal = PeerSyncBundle(
            deviceId = "android-fresh",
            googleAccountEmail = "alice@gmail.com",
            pinCredential = sharedPin,
            lastSheetSyncAtMs = 0L,
            workspaceResetAtMs = 250_000L,
            dbRevision = "rev-0",
            pendingState = PendingSyncState(),
            databaseJson = """{"goals":[],"insurance":[]}"""
        )

        var applyCalled = false
        val outcome = GoogleDriveSyncClient.syncWithGoogleDrive(
            accessToken = "tok",
            expectedLocalEmail = "alice@gmail.com",
            buildLocalBundle = { cleanLocal },
            applyRemoteAndRebuildLocal = {
                applyCalled = true
                cleanLocal
            },
            transport = transport,
            forceUpload = true,
            overwriteRemote = true,
            lockPollIntervalMs = 20L,
            lockWaitTimeoutMs = 2_000L
        )

        assertFalse(applyCalled)
        assertTrue(outcome.uploadedNewBundle)
        assertEquals(1, transport.syncUploadCount.get())
        assertEquals(0, transport.currentLocksCount())
        val updatedEnvelope = FinanceCoreJson.decodeOrNull<DriveSyncEnvelope>(transport.currentSyncJson()!!)!!
        val updatedBundle = FinanceCoreJson.decodeOrNull<PeerSyncBundle>(updatedEnvelope.bundleJson)!!
        assertEquals(250_000L, updatedBundle.workspaceResetAtMs)
        assertFalse(updatedBundle.databaseJson.contains("Health And Life Insurance"))
        assertEquals(0, updatedBundle.pendingState.totalPendingCount())
    }

    @Test
    fun `onPrepareUploadBundle compacts non-Sheet deltas and uploads updated checkpoint even on background poll`() {
        val overflowPending = PendingSyncState(
            dirtyTransactions = (1..75).map { i ->
                """{"op":"add","syncId":"sync-bg-$i","type":"Expense"}"""
            }.toMutableList()
        )
        val remoteBundle = PeerSyncBundle(
            deviceId = "android-1",
            googleAccountEmail = "alice@gmail.com",
            pendingState = overflowPending,
            lastCompactedAtMs = 0L,
            databaseJson = """{"transactions":[]}"""
        )
        val transport = FakeDriveTransport(
            userEmail = "alice@gmail.com",
            initialSyncJson = FinanceCoreJson.encode(
                DriveSyncEnvelope(1, "alice@gmail.com", 500L, FinanceCoreJson.encode(remoteBundle))
            )
        )

        var currentLocal = remoteBundle.copy(deviceId = "win-1")
        val outcome = GoogleDriveSyncClient.syncWithGoogleDrive(
            accessToken = "tok",
            expectedLocalEmail = "alice@gmail.com",
            buildLocalBundle = { currentLocal },
            applyRemoteAndRebuildLocal = { remote ->
                val merged = PeerSyncProtocol.mergeBundles(currentLocal, remote!!)
                currentLocal = currentLocal.copy(
                    pendingState = merged.mergedPendingState,
                    flushedSyncIds = merged.mergedFlushedIds
                )
                currentLocal
            },
            onPrepareUploadBundle = { bundle ->
                val comp = SyncProtocol.compactSyncedPendingState(bundle.pendingState, maxTotalPending = 60, retainNewestCount = 20)
                if (!comp.didCompact) bundle
                else bundle.copy(
                    pendingState = comp.retainedPendingState,
                    flushedSyncIds = (bundle.flushedSyncIds + comp.compactedIds).distinct().takeLast(250),
                    lastCompactedAtMs = 123_456L
                )
            },
            transport = transport,
            forceUpload = false,
            lockPollIntervalMs = 20L
        )

        assertTrue(outcome.uploadedNewBundle)
        val updatedEnvelope = FinanceCoreJson.decodeOrNull<DriveSyncEnvelope>(transport.currentSyncJson()!!)!!
        val updatedBundle = FinanceCoreJson.decodeOrNull<PeerSyncBundle>(updatedEnvelope.bundleJson)!!
        assertEquals(123_456L, updatedBundle.lastCompactedAtMs)
        assertEquals(20, updatedBundle.pendingState.totalPendingCount())
        assertTrue(updatedBundle.flushedSyncIds.contains("tx:sync-bg-1"))
    }

    @Test
    fun `default lock wait timeout exceeds lock TTL and waits until active peer finishes updating Drive`() {
        assertTrue(
            "Default wait timeout must exceed default lock TTL so peers wait cleanly instead of failing",
            GoogleDriveSyncClient.DEFAULT_LOCK_WAIT_TIMEOUT_MS > GoogleDriveSyncClient.DEFAULT_LOCK_TTL_MS
        )

        val activeForeignLock = DriveSyncLock(
            lockId = "peer-a-lock",
            ownerDeviceId = "peer-a-device",
            ownerEmail = "alice@gmail.com",
            acquiredAtMs = System.currentTimeMillis(),
            expiresAtMs = System.currentTimeMillis() + 30_000L
        )
        val initialRemote = PeerSyncBundle(
            deviceId = "peer-a-device",
            googleAccountEmail = "alice@gmail.com",
            pendingState = PendingSyncState(),
            databaseJson = "{}"
        )
        val transport = FakeDriveTransport(
            userEmail = "alice@gmail.com",
            initialSyncJson = FinanceCoreJson.encode(
                DriveSyncEnvelope(1, "alice@gmail.com", 100L, FinanceCoreJson.encode(initialRemote))
            ),
            initialLockJson = FinanceCoreJson.encode(activeForeignLock)
        )

        // Simulate Peer A completing its Drive upload and releasing the lock 220ms later
        val peerA = Thread {
            Thread.sleep(220L)
            val peerAUpdatedBundle = PeerSyncBundle(
                deviceId = "peer-a-device",
                googleAccountEmail = "alice@gmail.com",
                pendingState = PendingSyncState(
                    dirtyTransactions = mutableListOf("""{"op":"add","syncId":"tx-from-peer-a","type":"Expense"}""")
                ),
                databaseJson = "{}"
            )
            val envelopeJson = FinanceCoreJson.encode(
                DriveSyncEnvelope(1, "alice@gmail.com", 200L, FinanceCoreJson.encode(peerAUpdatedBundle))
            )
            val multipart = "\r\n\r\n{\"name\":\"${GoogleDriveSyncClient.SYNC_FILE_NAME}\"}\r\n--finmngr_\r\n\r\n$envelopeJson\r\n--finmngr_--"
            transport.requestWithHeaders(
                method = "PATCH",
                url = "https://www.googleapis.com/upload/drive/v3/files/file-123",
                bodyBytes = multipart.toByteArray()
            )
            transport.requestWithHeaders(
                method = "DELETE",
                url = "https://www.googleapis.com/drive/v3/files/lock-existing"
            )
        }
        peerA.start()

        var peerBLocal = PeerSyncBundle(
            deviceId = "peer-b-device",
            googleAccountEmail = "alice@gmail.com",
            pendingState = PendingSyncState(
                dirtyTransactions = mutableListOf("""{"op":"add","syncId":"tx-from-peer-b","type":"Expense"}""")
            ),
            databaseJson = "{}"
        )

        val outcome = GoogleDriveSyncClient.syncWithGoogleDrive(
            accessToken = "tok",
            expectedLocalEmail = "alice@gmail.com",
            buildLocalBundle = { peerBLocal },
            applyRemoteAndRebuildLocal = { remote ->
                val merged = PeerSyncProtocol.mergeBundles(peerBLocal, remote!!)
                peerBLocal = peerBLocal.copy(
                    pendingState = merged.mergedPendingState,
                    flushedSyncIds = merged.mergedFlushedIds
                )
                peerBLocal
            },
            transport = transport,
            forceUpload = false,
            lockPollIntervalMs = 40L,
            lockWaitTimeoutMs = 3_000L
        )
        peerA.join(2_000L)

        assertTrue(outcome.uploadedNewBundle)
        val finalJson = transport.currentSyncJson()!!
        assertTrue(finalJson.contains("tx-from-peer-a"))
        assertTrue(finalJson.contains("tx-from-peer-b"))
        assertEquals(0, transport.currentLocksCount())
    }

    @Test
    fun `syncWithGoogleDrive skips lock and full download when remote modifiedTime and local digest match`() {
        val baseBundle = PeerSyncBundle(
            deviceId = "peer-1",
            googleAccountEmail = "alice@gmail.com",
            databaseJson = """{"accounts":[{"name":"HDFC","currentBalance":1500.0}]}"""
        )
        val requests = mutableListOf<String>()
        val baseTransport = FakeDriveTransport(
            userEmail = "alice@gmail.com",
            initialSyncJson = FinanceCoreJson.encode(
                DriveSyncEnvelope(
                    version = 1,
                    accountEmail = "alice@gmail.com",
                    updatedAtMs = 100L,
                    bundleJson = FinanceCoreJson.encode(baseBundle)
                )
            )
        )
        val countingTransport = object : DriveHttpTransport {
            override fun request(
                method: String,
                url: String,
                headers: Map<String, String>,
                bodyBytes: ByteArray?
            ): Pair<Int, String> {
                requests += "$method $url"
                return baseTransport.request(method, url, headers, bodyBytes)
            }

            override fun requestWithHeaders(
                method: String,
                url: String,
                headers: Map<String, String>,
                bodyBytes: ByteArray?
            ): DriveHttpResponse {
                requests += "$method $url"
                return baseTransport.requestWithHeaders(method, url, headers, bodyBytes)
            }
        }

        val firstOutcome = GoogleDriveSyncClient.syncWithGoogleDrive(
            accessToken = "tok",
            expectedLocalEmail = "alice@gmail.com",
            buildLocalBundle = { baseBundle },
            applyRemoteAndRebuildLocal = { it ?: baseBundle },
            transport = countingTransport,
            forceUpload = false
        )
        assertFalse(firstOutcome.skippedUnchangedRemote)
        assertTrue(firstOutcome.remoteModifiedTime.isNotBlank())
        assertTrue(firstOutcome.resultingBundleDigest.isNotBlank())

        requests.clear()
        val skippedOutcome = GoogleDriveSyncClient.syncWithGoogleDrive(
            accessToken = "tok",
            expectedLocalEmail = "alice@gmail.com",
            buildLocalBundle = { baseBundle },
            applyRemoteAndRebuildLocal = { error("Should not rebuild when unchanged remote skipped") },
            transport = countingTransport,
            forceUpload = false,
            lastKnownRemoteModifiedTime = firstOutcome.remoteModifiedTime,
            lastKnownBundleDigest = firstOutcome.resultingBundleDigest
        )
        assertTrue(skippedOutcome.skippedUnchangedRemote)
        assertFalse(skippedOutcome.remoteHadChanges)
        assertEquals(2, requests.size)
        assertTrue(requests.none { it.contains("alt=media") || it.contains("upload/drive/v3/files") })

        requests.clear()
        val mutatedLocal = baseBundle.copy(
            databaseJson = """{"accounts":[{"name":"HDFC","currentBalance":2500.0}]}"""
        )
        val nonSkippedOutcome = GoogleDriveSyncClient.syncWithGoogleDrive(
            accessToken = "tok",
            expectedLocalEmail = "alice@gmail.com",
            buildLocalBundle = { mutatedLocal },
            applyRemoteAndRebuildLocal = { mutatedLocal },
            transport = countingTransport,
            forceUpload = false,
            lastKnownRemoteModifiedTime = firstOutcome.remoteModifiedTime,
            lastKnownBundleDigest = firstOutcome.resultingBundleDigest
        )
        assertFalse(nonSkippedOutcome.skippedUnchangedRemote)
        assertTrue(requests.any { it.contains("alt=media") })
    }
}
