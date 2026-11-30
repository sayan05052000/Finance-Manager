package com.samiy.financemanager.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface PendingMutationDao {
    @Query("SELECT * FROM pending_mutations ORDER BY createdAtMs ASC")
    fun getAllSync(): List<PendingMutationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(item: PendingMutationEntity): Long

    @Query("DELETE FROM pending_mutations WHERE localId = :localId")
    fun deleteById(localId: Long)

    @Query("SELECT COUNT(*) FROM pending_mutations")
    fun countSync(): Int
}
