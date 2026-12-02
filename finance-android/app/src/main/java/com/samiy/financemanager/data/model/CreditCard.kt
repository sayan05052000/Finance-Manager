package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import com.samiy.financemanager.core.CoreCreditCardLike
import com.samiy.financemanager.core.SafeDouble
import com.samiy.financemanager.core.SafeInt
import com.samiy.financemanager.core.SafeString
import com.samiy.financemanager.util.DateTimeHelper
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.io.Serializable as JavaSerializable

@Serializable
class CreditCard() : JavaSerializable, CoreCreditCardLike {
    @JvmField
    @SerialName("id")
    @SerializedName("id")
    var id: SafeInt = 0

    @JvmField
    @SerialName("cardName")
    @SerializedName("cardName")
    var cardName: SafeString = ""

    @JvmField
    @SerialName("billedAmount")
    @SerializedName("billedAmount")
    var billedAmount: SafeDouble = 0.0

    @JvmField
    @SerialName("unbilledAmount")
    @SerializedName("unbilledAmount")
    var unbilledAmount: SafeDouble = 0.0

    @JvmField
    @SerialName("dueDate")
    @SerializedName("dueDate")
    var dueDate: SafeString = ""

    @JvmField
    @SerialName("lastPaid")
    @SerializedName("lastPaid")
    var lastPaid: SafeString = ""

    @JvmField
    @SerialName("status")
    @SerializedName("status")
    var status: SafeString = "Unpaid"

    @JvmField
    @SerialName("syncId")
    @SerializedName("syncId")
    var syncId: SafeString = ""

    @JvmField
    @SerialName("syncUpdatedAt")
    @SerializedName("syncUpdatedAt")
    var syncUpdatedAt: SafeString = ""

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

    val isDueSoon: Boolean
        get() {
            val days = daysRemaining
            return billedAmount > 0 && days != null && days in 0..14
        }

    val isOverdue: Boolean
        get() {
            val days = daysRemaining
            return billedAmount > 0 && days != null && days < 0
        }

    val isPaid: Boolean
        get() = billedAmount <= 0 || "Paid".equals(status, ignoreCase = true)

    override val cardBilledAmount: Double get() = billedAmount
    override val cardUnbilledAmount: Double get() = unbilledAmount
}
