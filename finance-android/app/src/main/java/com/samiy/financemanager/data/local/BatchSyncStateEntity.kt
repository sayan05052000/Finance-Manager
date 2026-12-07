package com.samiy.financemanager.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "batch_sync_state")
data class BatchSyncStateEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val stateJson: String,
    val updatedAt: Long
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}
