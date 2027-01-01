package com.samiy.financemanager.desktop

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import java.io.File

@Entity(tableName = "kv_store")
data class DesktopKvEntity(
    @PrimaryKey val key: String,
    val encryptedPayload: String,
    val updatedAtMs: Long
)

@Entity(
    tableName = "transactions_index",
    indices = [
        Index(value = ["epochDay"]),
        Index(value = ["cycleYear", "cycleMonth"])
    ]
)
data class DesktopTxIndexEntity(
    @PrimaryKey val txKey: String,
    val txId: Long,
    val epochDay: Long,
    val cycleYear: Int,
    val cycleMonth: Int,
    val encryptedRowJson: String
)

@Dao
interface DesktopKvDao {
    @Query("SELECT encryptedPayload FROM kv_store WHERE key = :key LIMIT 1")
    suspend fun getPayload(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entry: DesktopKvEntity)

    @Query("DELETE FROM kv_store WHERE key = :key")
    suspend fun delete(key: String)

    @Query("DELETE FROM kv_store")
    suspend fun clearAll()
}

@Dao
interface DesktopTxIndexDao {
    @Query("SELECT COUNT(*) FROM transactions_index")
    suspend fun count(): Int

    @Query("SELECT encryptedRowJson FROM transactions_index WHERE cycleYear = :year AND cycleMonth = :month ORDER BY epochDay DESC, txId DESC")
    suspend fun getCycleRows(year: Int, month: Int): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rows: List<DesktopTxIndexEntity>)

    @Query("DELETE FROM transactions_index")
    suspend fun clearAll()
}

/**
 * Room Multiplatform (SQLite bundled) database for Windows Desktop.
 * Mirrors Android's Room architecture with per-account database isolation and
 * AES-256-GCM encrypted payload columns protected by Windows DPAPI.
 */
@Database(
    entities = [DesktopKvEntity::class, DesktopTxIndexEntity::class],
    version = 1,
    exportSchema = false
)
abstract class DesktopRoomDatabase : RoomDatabase() {
    abstract fun kvDao(): DesktopKvDao
    abstract fun txIndexDao(): DesktopTxIndexDao

    companion object {
        const val KEY_SNAPSHOT = "snapshot"
        const val KEY_PENDING_QUEUE = "pending_queue"

        private val lock = Any()
        private var currentPath: String? = null
        private var currentInstance: DesktopRoomDatabase? = null

        fun getOrOpen(dbFile: File): DesktopRoomDatabase {
            val normalizedPath = dbFile.absolutePath
            synchronized(lock) {
                val existing = currentInstance
                if (existing != null && currentPath == normalizedPath) {
                    return existing
                }
                try { existing?.close() } catch (_: Exception) {}
                dbFile.parentFile?.mkdirs()
                val built = Room.databaseBuilder<DesktopRoomDatabase>(
                    name = normalizedPath
                )
                    .setDriver(BundledSQLiteDriver())
                    .setQueryCoroutineContext(Dispatchers.IO)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                currentPath = normalizedPath
                currentInstance = built
                return built
            }
        }

        fun closeIfMatches(dbFile: File) {
            val normalizedPath = dbFile.absolutePath
            synchronized(lock) {
                if (currentPath == normalizedPath) {
                    try { currentInstance?.close() } catch (_: Exception) {}
                    currentInstance = null
                    currentPath = null
                }
            }
        }

        fun closeAll() {
            synchronized(lock) {
                try { currentInstance?.close() } catch (_: Exception) {}
                currentInstance = null
                currentPath = null
            }
        }
    }
}
