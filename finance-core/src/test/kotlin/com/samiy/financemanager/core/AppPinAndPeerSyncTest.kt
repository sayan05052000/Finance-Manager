package com.samiy.financemanager.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets

class AppPinAndPeerSyncTest {

    @Test
    fun `isValidPinFormat enforces 4 to 8 numeric digits`() {
        assertTrue(AppPinSecurity.isValidPinFormat("1234"))
        assertTrue(AppPinSecurity.isValidPinFormat("00991122"))
        assertFalse(AppPinSecurity.isValidPinFormat("123"))
        assertFalse(AppPinSecurity.isValidPinFormat("123456789"))
        assertFalse(AppPinSecurity.isValidPinFormat("12ab"))
        assertFalse(AppPinSecurity.isValidPinFormat(""))
    }

    @Test
    fun `createCredential and verifyPin succeed only for exact pin`() {
        val cred = AppPinSecurity.createCredential("2580")
        assertTrue(cred.isConfigured)
        assertTrue(AppPinSecurity.verifyPin("2580", cred))
        assertFalse(AppPinSecurity.verifyPin("2581", cred))
        assertFalse(AppPinSecurity.verifyPin("", cred))
        assertFalse(AppPinSecurity.verifyPin("2580", null))
    }

    @Test
    fun `resolveNewer prefers higher updatedAtMs across peers`() {
        val older = AppPinSecurity.createCredential("1111").copy(updatedAtMs = 1_000L)
        val newer = AppPinSecurity.createCredential("9999").copy(updatedAtMs = 2_000L)

        assertEquals(newer, AppPinSecurity.resolveNewer(older, newer))
        assertEquals(newer, AppPinSecurity.resolveNewer(newer, older))
        assertEquals(older, AppPinSecurity.resolveNewer(older, null))
        assertEquals(older, AppPinSecurity.resolveNewer(null, older))
        assertNull(AppPinSecurity.resolveNewer(null, null))
    }

    @Test
    fun `AES-GCM round trip succeeds with matching key and fails on mismatch`() {
        val salt = ByteArray(16) { it.toByte() }
        val keyA = AppPinSecurity.derivePairingKey("482910", salt)
        val keyB = AppPinSecurity.derivePairingKey("000000", salt)
        val secret = "hello peer sync".toByteArray(StandardCharsets.UTF_8)

        val encrypted = AppPinSecurity.encryptAesGcm(keyA, secret)
        assertArrayEquals(secret, AppPinSecurity.decryptAesGcm(keyA, encrypted))
        assertNull(AppPinSecurity.decryptAesGcm(keyB, encrypted))
        assertNull(AppPinSecurity.decryptAesGcm(keyA, byteArrayOf(1, 2, 3)))
    }

    @Test
    fun `mergeBundles suppresses flushed items and resolves newer base db cleanly`() {
        val flushedTx = """{"op":"add","syncId":"sync-flushed-1","type":"Expense","debitWithoutSign":50.0}"""
        val localOnlyTx = """{"op":"add","syncId":"sync-local-1","type":"Expense","debitWithoutSign":100.0}"""
        val remoteOnlyTx = """{"op":"add","syncId":"sync-remote-1","type":"Income","credit":500.0}"""
        val sharedTx = """{"op":"add","syncId":"sync-shared-1","type":"Expense","debitWithoutSign":25.0}"""

        val localPin = AppPinSecurity.createCredential("1234").copy(updatedAtMs = 1_000L)
        val remotePin = AppPinSecurity.createCredential("5678").copy(updatedAtMs = 5_000L)

        val local = PeerSyncBundle(
            deviceId = "android-1",
            deviceName = "Pixel",
            pinCredential = localPin,
            lastSheetSyncAtMs = 10_000L,
            dbRevision = "rev-10",
            flushedSyncIds = emptyList(),
            pendingState = PendingSyncState(
                dirtyTransactions = mutableListOf(localOnlyTx, sharedTx)
            ),
            databaseJson = "{}"
        )
        val remote = PeerSyncBundle(
            deviceId = "windows-1",
            deviceName = "Surface",
            pinCredential = remotePin,
            lastSheetSyncAtMs = 20_000L,
            dbRevision = "rev-20",
            flushedSyncIds = listOf("tx:sync-flushed-1"),
            pendingState = PendingSyncState(
                dirtyTransactions = mutableListOf(flushedTx, sharedTx, remoteOnlyTx)
            ),
            databaseJson = "{}"
        )

        val result = PeerSyncProtocol.mergeBundles(local, remote)
        assertTrue(result.shouldAdoptPeerBaseDb)
        assertEquals(20_000L, result.resolvedLastSheetSyncAtMs)
        assertEquals("rev-20", result.resolvedDbRevision)
        assertEquals(remotePin, result.resolvedPin)

        // Merged pending excludes flushedTx, keeps localOnly, shared, remoteOnly (deduped)
        assertEquals(3, result.mergedPendingState.dirtyTransactions.size)
        assertFalse(result.mergedPendingState.dirtyTransactions.any { it.contains("sync-flushed-1") })

        // Since local adopts remote base DB, localOnlyPendingState must contain ONLY localOnlyTx (not shared/remote)
        assertEquals(1, result.localOnlyPendingState.dirtyTransactions.size)
        assertTrue(result.localOnlyPendingState.dirtyTransactions[0].contains("sync-local-1"))
    }

    @Test
    fun `HostServer and syncWithPeer exchange encrypted bundles via pairing code and stored key`() {
        val keysOnServer = mutableMapOf<String, String>()
        val serverDbBundle = PeerSyncBundle(
            deviceId = "win-host",
            deviceName = "Windows Desktop",
            pinCredential = AppPinSecurity.createCredential("4321"),
            lastSheetSyncAtMs = 50_000L,
            pendingState = PendingSyncState(
                rawActions = mutableListOf("""{"action":"addGoal","goal":{"name":"Trip","targetAmount":20000}}""")
            ),
            databaseJson = "{}"
        )
        val server = PeerSyncProtocol.HostServer(
            preferredPort = 0,
            udpPort = 0,
            pairingCodeProvider = { "778899" },
            lookupPeerKey = { id -> keysOnServer[id] },
            savePeerKey = { id, k -> keysOnServer[id] = k },
            onBundleExchange = { serverDbBundle }
        )
        server.start()
        try {
            val clientBundle = PeerSyncBundle(
                deviceId = "android-client",
                deviceName = "Android Phone",
                pendingState = PendingSyncState(
                    dirtyTransactions = mutableListOf("""{"op":"add","syncId":"sync-cli-1","type":"Expense"}""")
                ),
                databaseJson = "{}"
            )

            // 1. Initial sync via pairing code -> obtains persistent shared AES key
            val firstOutcome = PeerSyncProtocol.syncWithPeer(
                hostIp = "127.0.0.1",
                port = server.boundPort,
                localBundle = clientBundle,
                pairingCode = "778899",
                storedSharedKeyBase64 = null
            )
            assertEquals("win-host", firstOutcome.remoteBundle.deviceId)
            assertNotNull(firstOutcome.assignedSharedKeyBase64)
            assertTrue(keysOnServer.containsKey("android-client"))

            // 2. Subsequent sync without pairing code using stored shared key
            val secondOutcome = PeerSyncProtocol.syncWithPeer(
                hostIp = "127.0.0.1",
                port = server.boundPort,
                localBundle = clientBundle,
                pairingCode = null,
                storedSharedKeyBase64 = firstOutcome.assignedSharedKeyBase64
            )
            assertEquals("Windows Desktop", secondOutcome.remoteBundle.deviceName)
            assertNull(secondOutcome.assignedSharedKeyBase64)
        } finally {
            server.stop()
        }
    }

    @Test
    fun `mergeBundles honors newer remote workspaceResetAtMs and discards stale local pending items`() {
        val localPin = AppPinSecurity.createCredential("1234").copy(updatedAtMs = 1_000L)
        val staleLocalTx = """{"op":"add","syncId":"tx-stale-local","type":"Expense","debitWithoutSign":500.0}"""
        val local = PeerSyncBundle(
            deviceId = "windows-1",
            deviceName = "Windows",
            googleAccountEmail = "user@example.com",
            pinCredential = localPin,
            lastSheetSyncAtMs = 50_000L,
            workspaceResetAtMs = 10_000L,
            dbRevision = "rev-50",
            pendingState = PendingSyncState(dirtyTransactions = mutableListOf(staleLocalTx)),
            databaseJson = """{"goals":[{"name":"OldGoal"}]}"""
        )
        val remote = PeerSyncBundle(
            deviceId = "android-1",
            deviceName = "Android",
            googleAccountEmail = "user@example.com",
            pinCredential = localPin,
            lastSheetSyncAtMs = 0L,
            workspaceResetAtMs = 90_000L,
            dbRevision = "rev-0",
            pendingState = PendingSyncState(),
            databaseJson = "{}"
        )

        val result = PeerSyncProtocol.mergeBundles(local, remote)
        assertTrue(result.shouldAdoptPeerBaseDb)
        assertEquals(90_000L, result.resolvedWorkspaceResetAtMs)
        assertEquals(0, result.mergedPendingState.totalPendingCount())
        assertEquals(0, result.localOnlyPendingState.totalPendingCount())
    }

    @Test
    fun `mergeBundles ignores stale pre-reset remote bundle when local workspaceResetAtMs is newer`() {
        val localPin = AppPinSecurity.createCredential("1234").copy(updatedAtMs = 1_000L)
        val newLocalTx = """{"op":"add","syncId":"tx-fresh-local","type":"Expense","debitWithoutSign":120.0}"""
        val staleRemoteTx = """{"op":"add","syncId":"tx-stale-remote","type":"Expense","debitWithoutSign":999.0}"""
        val local = PeerSyncBundle(
            deviceId = "android-1",
            deviceName = "Android",
            googleAccountEmail = "user@example.com",
            pinCredential = localPin,
            lastSheetSyncAtMs = 1_000L,
            workspaceResetAtMs = 95_000L,
            dbRevision = "rev-1",
            pendingState = PendingSyncState(dirtyTransactions = mutableListOf(newLocalTx)),
            databaseJson = "{}"
        )
        val staleRemote = PeerSyncBundle(
            deviceId = "windows-1",
            deviceName = "Windows",
            googleAccountEmail = "user@example.com",
            pinCredential = localPin,
            lastSheetSyncAtMs = 80_000L,
            workspaceResetAtMs = 10_000L,
            dbRevision = "rev-80",
            pendingState = PendingSyncState(dirtyTransactions = mutableListOf(staleRemoteTx)),
            databaseJson = """{"goals":[{"name":"LeakedGoal"}]}"""
        )

        val result = PeerSyncProtocol.mergeBundles(local, staleRemote)
        assertFalse(result.shouldAdoptPeerBaseDb)
        assertEquals(95_000L, result.resolvedWorkspaceResetAtMs)
        assertEquals(1, result.mergedPendingState.dirtyTransactions.size)
        assertTrue(result.mergedPendingState.dirtyTransactions[0].contains("tx-fresh-local"))
        assertFalse(result.mergedPendingState.dirtyTransactions.any { it.contains("tx-stale-remote") })
    }

    @Test
    fun `compactSyncedPendingState bounds deltas and mergeBundles adopts newer compacted base db`() {
        val overflowState = PendingSyncState(
            dirtyTransactions = (1..70).map { i ->
                """{"op":"add","syncId":"sync-tx-$i","type":"Expense","debitWithoutSign":$i}"""
            }.toMutableList(),
            rawActions = (1..10).map { i ->
                """{"action":"addGoal","syncId":"sync-goal-$i","goal":{"name":"Goal$i"}}"""
            }.toMutableList()
        )
        val compacted = SyncProtocol.compactSyncedPendingState(overflowState, maxTotalPending = 60, retainNewestCount = 20)
        assertTrue(compacted.didCompact)
        assertEquals(20, compacted.retainedPendingState.totalPendingCount())
        assertEquals(60, compacted.compactedIds.size)
        assertTrue(compacted.retainedPendingState.dirtyTransactions.last().contains("sync-tx-70"))
        assertTrue(compacted.compactedIds.contains("tx:sync-tx-1"))

        val offlineLocalOnly = """{"op":"add","syncId":"sync-offline-99","type":"Expense","debitWithoutSign":99.0}"""
        val sleepingLocal = PeerSyncBundle(
            deviceId = "android-sleep",
            googleAccountEmail = "other@gmail.com",
            lastSheetSyncAtMs = 0L,
            lastCompactedAtMs = 0L,
            pendingState = PendingSyncState(dirtyTransactions = mutableListOf(offlineLocalOnly)),
            databaseJson = """{"transactions":[]}"""
        )
        val compactedRemote = PeerSyncBundle(
            deviceId = "win-active",
            googleAccountEmail = "other@gmail.com",
            lastSheetSyncAtMs = 0L,
            lastCompactedAtMs = 50_000L,
            flushedSyncIds = compacted.compactedIds,
            pendingState = compacted.retainedPendingState,
            databaseJson = """{"transactions":[{"syncId":"sync-tx-1"}]}"""
        )

        val merge = PeerSyncProtocol.mergeBundles(sleepingLocal, compactedRemote)
        assertTrue(merge.shouldAdoptPeerBaseDb)
        assertEquals(50_000L, merge.resolvedLastCompactedAtMs)
        assertEquals(1, merge.localOnlyPendingState.dirtyTransactions.size)
        assertTrue(merge.localOnlyPendingState.dirtyTransactions[0].contains("sync-offline-99"))
    }
}
