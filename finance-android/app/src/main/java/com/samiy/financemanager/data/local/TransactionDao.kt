package com.samiy.financemanager.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY epochDay DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY epochDay DESC, id DESC")
    fun getAllSync(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(items: List<TransactionEntity>)

    @Query("DELETE FROM transactions")
    fun clearAll()

    @Transaction
    fun replaceAll(items: List<TransactionEntity>) {
        clearAll()
        insertAll(items)
    }
}
