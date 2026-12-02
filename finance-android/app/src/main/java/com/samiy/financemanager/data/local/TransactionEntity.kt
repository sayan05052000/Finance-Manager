package com.samiy.financemanager.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.samiy.financemanager.core.SyncProtocol
import com.samiy.financemanager.data.model.Transaction

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["epochDay"]),
        Index(value = ["year", "month"]),
        Index(value = ["category"]),
        Index(value = ["type"]),
        Index(value = ["account"])
    ]
)
data class TransactionEntity(
    @PrimaryKey val id: Long,
    val date: String,
    val credit: Double,
    val debit: Double,
    val net: Double,
    val remainder: Double,
    val subCategory: String,
    val type: String,
    val loans: String,
    val account: String,
    val category: String,
    val year: Int,
    val month: Int,
    val debitWithoutSign: Double,
    val description: String,
    val taggedCreditCard: String,
    val epochDay: Long,
    val isEffectingUnbilled: Boolean = true,
    val ccOffsetTarget: String = "",
    val syncId: String = "",
    val syncUpdatedAt: String = "",
    val syncState: String = SyncProtocol.SYNC_STATE_CLEAN
) {
    fun toModel(): Transaction = Transaction().apply {
        id = this@TransactionEntity.id
        date = this@TransactionEntity.date
        credit = this@TransactionEntity.credit
        debit = this@TransactionEntity.debit
        net = this@TransactionEntity.net
        remainder = this@TransactionEntity.remainder
        subCategory = this@TransactionEntity.subCategory
        type = this@TransactionEntity.type
        loans = this@TransactionEntity.loans
        account = this@TransactionEntity.account
        category = this@TransactionEntity.category
        year = this@TransactionEntity.year
        month = this@TransactionEntity.month
        debitWithoutSign = this@TransactionEntity.debitWithoutSign
        description = this@TransactionEntity.description
        taggedCreditCard = this@TransactionEntity.taggedCreditCard
        isEffectingUnbilled = this@TransactionEntity.isEffectingUnbilled
        ccOffsetTarget = this@TransactionEntity.ccOffsetTarget
        syncId = this@TransactionEntity.syncId
        syncUpdatedAt = this@TransactionEntity.syncUpdatedAt
        syncState = this@TransactionEntity.syncState
    }

    companion object {
        fun fromModel(tx: Transaction): TransactionEntity = TransactionEntity(
            id = tx.id,
            date = tx.date ?: "",
            credit = tx.credit,
            debit = tx.debit,
            net = tx.net,
            remainder = tx.remainder,
            subCategory = tx.subCategory ?: "",
            type = tx.type ?: "Expense",
            loans = tx.loans ?: "",
            account = tx.account ?: "",
            category = tx.category ?: "",
            year = tx.year,
            month = tx.month,
            debitWithoutSign = tx.debitWithoutSign,
            description = tx.description ?: "",
            taggedCreditCard = tx.taggedCreditCard ?: "",
            epochDay = tx.epochDay,
            isEffectingUnbilled = tx.isEffectingUnbilled ?: true,
            ccOffsetTarget = tx.ccOffsetTarget ?: "",
            syncId = tx.syncId ?: "",
            syncUpdatedAt = tx.syncUpdatedAt ?: "",
            syncState = tx.syncState ?: SyncProtocol.SYNC_STATE_CLEAN
        )
    }
}
