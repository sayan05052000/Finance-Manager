package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import com.samiy.financemanager.util.DateTimeHelper
import java.io.Serializable

class CreditCard() : Serializable {
    @JvmField
    @SerializedName("id")
    var id: Int = 0

    @JvmField
    @SerializedName("cardName")
    var cardName: String = ""

    @JvmField
    @SerializedName("billedAmount")
    var billedAmount: Double = 0.0

    @JvmField
    @SerializedName("unbilledAmount")
    var unbilledAmount: Double = 0.0

    @JvmField
    @SerializedName("dueDate")
    var dueDate: String = ""

    @JvmField
    @SerializedName("lastPaid")
    var lastPaid: String = ""

    @JvmField
    @SerializedName("status")
    var status: String = "Unpaid"

    @JvmField
    @SerializedName("syncId")
    var syncId: String = ""

    @JvmField
    @SerializedName("syncUpdatedAt")
    var syncUpdatedAt: String = ""

    constructor(
        id: Int,
        cardName: String?,
        billedAmount: Double,
        unbilledAmount: Double,
        dueDate: String?,
        lastPaid: String?,
        status: String?
    ) : this() {
        this.id = id
        this.cardName = cardName ?: ""
        this.billedAmount = billedAmount
        this.unbilledAmount = unbilledAmount
        this.dueDate = dueDate ?: ""
        this.lastPaid = lastPaid ?: ""
        this.status = status ?: "Unpaid"
    }

    val daysRemaining: Int?
        get() = DateTimeHelper.getDaysRemaining(dueDate)

    /** True if billed amount > 0 and due date is within upcoming 14 days (0 <= daysLeft <= 14). */
    val isDueSoon: Boolean
        get() {
            val days = daysRemaining
            return billedAmount > 0 && days != null && days in 0..14
        }

    /** True if billed amount > 0 and due date is in the past (daysLeft < 0). */
    val isOverdue: Boolean
        get() {
            val days = daysRemaining
            return billedAmount > 0 && days != null && days < 0
        }

    val isPaid: Boolean
        get() = billedAmount <= 0 || "Paid".equals(status, ignoreCase = true)
}
