package com.samiy.financemanager.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface BatchSyncStateDao {
    @Query("SELECT stateJson FROM batch_sync_state WHERE id = 1 LIMIT 1")
    fun getStateJsonSync(): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun upsertSync(entity: BatchSyncStateEntity)

    @Query("DELETE FROM batch_sync_state")
    fun clearSync()
}
