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

    @Query("SELECT COUNT(*) FROM transactions")
    fun countSync(): Int

    @Query(
        """
        SELECT * FROM transactions
        WHERE (:year = 0 OR year = :year)
          AND (:month = 0 OR month = :month)
          AND (:typeFilter = '' OR LOWER(type) = LOWER(:typeFilter))
          AND (:query = '' OR
               LOWER(description) LIKE '%' || LOWER(:query) || '%' OR
               LOWER(category) LIKE '%' || LOWER(:query) || '%' OR
               LOWER(subCategory) LIKE '%' || LOWER(:query) || '%' OR
               LOWER(account) LIKE '%' || LOWER(:query) || '%' OR
               LOWER(loans) LIKE '%' || LOWER(:query) || '%' OR
               LOWER(taggedCreditCard) LIKE '%' || LOWER(:query) || '%')
        ORDER BY epochDay DESC, id DESC
        """
    )
    fun queryFilteredSync(
        year: Int = 0,
        month: Int = 0,
        typeFilter: String = "",
        query: String = ""
    ): List<TransactionEntity>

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
