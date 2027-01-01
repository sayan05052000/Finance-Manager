package com.samiy.financemanager.desktop

import com.samiy.financemanager.core.FinanceCoreJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.io.File

/**
 * Coordinates encrypted Room Multiplatform (SQLite bundled) persistence on Windows
 * with seamless one-time auto-migration from legacy AES-GCM `.enc` JSON snapshot files.
 */
object DesktopRoomStorage {
    private val logger = java.util.logging.Logger.getLogger("DesktopRoomStorage")

    fun loadSnapshotJson(accountEmail: String?): String? {
        val dbFile = DesktopSecurity.roomDbFileForAccount(accountEmail) ?: return null
        return runCatching {
            val room = DesktopRoomDatabase.getOrOpen(dbFile)
            val enc = runBlocking(Dispatchers.IO) { room.kvDao().getPayload(DesktopRoomDatabase.KEY_SNAPSHOT) }
            if (!enc.isNullOrBlank()) {
                DesktopSecurity.decryptString(enc)?.let { return@runCatching it }
            }
            // One-time seamless migration from legacy encrypted JSON snapshot file (leave .enc intact as backup).
            val legacy = DesktopSecurity.readEncryptedCache(accountEmail)
            if (!legacy.isNullOrBlank()) {
                saveSnapshotJson(accountEmail, legacy, indexedTransactions = FinanceCoreJson.decodeOrNull<DesktopDatabase>(legacy)?.transactions)
                logger.info("Migrated legacy encrypted cache into Room SQLite for ${dbFile.name}")
                return@runCatching legacy
            }
            null
        }.onFailure { err ->
            logger.warning("Room loadSnapshotJson fallback (${err.message}); reading legacy .enc")
        }.getOrElse {
            DesktopSecurity.readEncryptedCache(accountEmail)
        }
    }

    fun saveSnapshot(accountEmail: String?, db: DesktopDatabase) {
        val json = FinanceCoreJson.encode(db)
        saveSnapshotJson(accountEmail, json, db.transactions)
    }

    fun saveSnapshotJson(
        accountEmail: String?,
        json: String,
        indexedTransactions: List<DesktopTransaction>? = null
    ) {
        val dbFile = DesktopSecurity.roomDbFileForAccount(accountEmail) ?: return
        runCatching {
            val room = DesktopRoomDatabase.getOrOpen(dbFile)
            val encrypted = DesktopSecurity.encryptString(json)
            val now = System.currentTimeMillis()
            val txs = indexedTransactions
            runBlocking(Dispatchers.IO) {
                room.kvDao().put(
                    DesktopKvEntity(
                        key = DesktopRoomDatabase.KEY_SNAPSHOT,
                        encryptedPayload = encrypted,
                        updatedAtMs = now
                    )
                )
                if (txs != null) {
                    room.txIndexDao().clearAll()
                    if (txs.isNotEmpty()) {
                        val rows = txs.mapIndexed { idx, tx ->
                            val key = tx.syncId.trim().takeIf { it.isNotEmpty() } ?: "id_${tx.id}_$idx"
                            DesktopTxIndexEntity(
                                txKey = key,
                                txId = tx.id,
                                epochDay = tx.epochDay(),
                                cycleYear = tx.year,
                                cycleMonth = tx.month,
                                encryptedRowJson = DesktopSecurity.encryptString(FinanceCoreJson.encode(tx))
                            )
                        }
                        room.txIndexDao().upsertAll(rows)
                    }
                }
            }
        }.onFailure { err ->
            logger.warning("Room saveSnapshot failed (${err.message}); falling back to encrypted file")
            DesktopSecurity.writeEncryptedCache(json, accountEmail)
        }
    }

    fun loadPendingJson(accountEmail: String?): String? {
        val dbFile = DesktopSecurity.roomDbFileForAccount(accountEmail) ?: return null
        return runCatching {
            val room = DesktopRoomDatabase.getOrOpen(dbFile)
            val enc = runBlocking(Dispatchers.IO) { room.kvDao().getPayload(DesktopRoomDatabase.KEY_PENDING_QUEUE) }
            if (!enc.isNullOrBlank()) {
                DesktopSecurity.decryptString(enc)?.let { return@runCatching it }
            }
            val legacy = DesktopSecurity.readPendingMutations(accountEmail)
            if (!legacy.isNullOrBlank()) {
                savePendingJson(accountEmail, legacy)
                return@runCatching legacy
            }
            null
        }.onFailure { err ->
            logger.warning("Room loadPendingJson fallback (${err.message}); reading legacy queue")
        }.getOrElse {
            DesktopSecurity.readPendingMutations(accountEmail)
        }
    }

    fun savePendingJson(accountEmail: String?, json: String) {
        val dbFile = DesktopSecurity.roomDbFileForAccount(accountEmail) ?: return
        runCatching {
            val room = DesktopRoomDatabase.getOrOpen(dbFile)
            val encrypted = DesktopSecurity.encryptString(json)
            val now = System.currentTimeMillis()
            runBlocking(Dispatchers.IO) {
                room.kvDao().put(
                    DesktopKvEntity(
                        key = DesktopRoomDatabase.KEY_PENDING_QUEUE,
                        encryptedPayload = encrypted,
                        updatedAtMs = now
                    )
                )
            }
        }.onFailure { err ->
            logger.warning("Room savePendingJson failed (${err.message}); falling back to encrypted file")
            DesktopSecurity.writePendingMutations(json, accountEmail)
        }
    }

    fun deleteAccountDb(dbFile: File?) {
        if (dbFile == null) return
        DesktopRoomDatabase.closeIfMatches(dbFile)
        listOf(dbFile, File(dbFile.path + "-wal"), File(dbFile.path + "-shm")).forEach { f ->
            if (f.exists()) try { f.delete() } catch (_: Exception) {}
        }
    }
}
