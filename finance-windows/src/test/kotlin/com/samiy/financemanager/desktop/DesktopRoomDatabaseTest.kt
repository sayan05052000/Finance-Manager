package com.samiy.financemanager.desktop

import com.samiy.financemanager.core.FinanceCoreJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class DesktopRoomDatabaseTest {
    private val testEmail = "room-test-${UUID.randomUUID()}@example.com"
    private val otherEmail = "room-other-${UUID.randomUUID()}@example.com"

    @After
    fun cleanup() {
        DesktopRoomStorage.deleteAccountDb(DesktopSecurity.roomDbFileForAccount(testEmail))
        DesktopRoomStorage.deleteAccountDb(DesktopSecurity.roomDbFileForAccount(otherEmail))
        DesktopSecurity.cacheFileForAccount(testEmail)?.delete()
        DesktopSecurity.queueFileForAccount(testEmail)?.delete()
    }

    @Test
    fun roomPersistsEncryptedSnapshotAndIndexesTransactions() {
        val sampleDb = DesktopDatabase(
            accounts = listOf(DesktopAccount(name = "HDFC", currentBalance = 42_500.0)),
            transactions = listOf(
                DesktopTransaction(
                    id = 101L,
                    date = "10/12/2026",
                    debit = -450.0,
                    net = -450.0,
                    subCategory = "Groceries",
                    type = "Expense",
                    account = "HDFC",
                    year = 2026,
                    month = 12,
                    syncId = "tx-room-1"
                ),
                DesktopTransaction(
                    id = 102L,
                    date = "11/12/2026",
                    credit = 1_200.0,
                    net = 1_200.0,
                    subCategory = "Cashback",
                    type = "Income",
                    account = "HDFC",
                    year = 2026,
                    month = 12,
                    syncId = "tx-room-2"
                )
            )
        )

        DesktopRoomStorage.saveSnapshot(testEmail, sampleDb)
        val rawLoaded = DesktopRoomStorage.loadSnapshotJson(testEmail)
        assertNotNull(rawLoaded)
        val parsed = FinanceCoreJson.decodeOrNull<DesktopDatabase>(rawLoaded!!)
        assertNotNull(parsed)
        assertEquals(1, parsed!!.accounts.size)
        assertEquals(42_500.0, parsed.accounts.first().currentBalance, 0.01)
        assertEquals(2, parsed.transactions.size)

        // Verify stored DB payload is encrypted (plain category name must not appear raw in kv table)
        val dbFile = DesktopSecurity.roomDbFileForAccount(testEmail)!!
        assertTrue(dbFile.exists())
        val room = DesktopRoomDatabase.getOrOpen(dbFile)
        val rawCipher = runBlocking(Dispatchers.IO) { room.kvDao().getPayload(DesktopRoomDatabase.KEY_SNAPSHOT) }
        assertNotNull(rawCipher)
        assertFalse(rawCipher!!.contains("Groceries"))
        val indexedCount = runBlocking(Dispatchers.IO) { room.txIndexDao().count() }
        assertEquals(2, indexedCount)
        val decRows = runBlocking(Dispatchers.IO) { room.txIndexDao().getCycleRows(2026, 12) }
        assertEquals(2, decRows.size)

        // Account isolation check
        assertEquals(null, DesktopRoomStorage.loadSnapshotJson(otherEmail))
    }

    @Test
    fun roomAutoMigratesLegacyEncryptedCacheFile() {
        val legacyDb = DesktopDatabase(
            accounts = listOf(DesktopAccount(name = "SBI Legacy", currentBalance = 9_999.0))
        )
        DesktopSecurity.writeEncryptedCache(FinanceCoreJson.encode(legacyDb), testEmail)
        val dbFile = DesktopSecurity.roomDbFileForAccount(testEmail)!!
        if (dbFile.exists()) DesktopRoomStorage.deleteAccountDb(dbFile)

        val loaded = DesktopRoomStorage.loadSnapshotJson(testEmail)
        assertNotNull(loaded)
        assertTrue(loaded!!.contains("SBI Legacy"))
        // Verify Room file now exists and holds the migrated row
        assertTrue(dbFile.exists())
        val room = DesktopRoomDatabase.getOrOpen(dbFile)
        val rawCipher = runBlocking(Dispatchers.IO) { room.kvDao().getPayload(DesktopRoomDatabase.KEY_SNAPSHOT) }
        assertNotNull(rawCipher)
    }

    @Test
    fun roomRoundTripsPendingQueue() {
        val payload = "{\"rawActions\":[\"test_action_1\"]}"
        DesktopRoomStorage.savePendingJson(testEmail, payload)
        assertEquals(payload, DesktopRoomStorage.loadPendingJson(testEmail))
    }
}
