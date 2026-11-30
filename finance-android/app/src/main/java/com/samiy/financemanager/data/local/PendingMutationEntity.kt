package com.samiy.financemanager.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pending_mutations")
data class PendingMutationEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val action: String,
    val payloadJson: String,
    val createdAtMs: Long = System.currentTimeMillis()
)
