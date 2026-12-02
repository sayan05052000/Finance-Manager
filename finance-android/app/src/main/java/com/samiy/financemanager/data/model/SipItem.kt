package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

class SipItem : Serializable {
    @JvmField
    @SerializedName("fundName")
    var fundName: String = ""

    @JvmField
    @SerializedName("role")
    var role: String = ""

    @JvmField
    @SerializedName("currentSip")
    var currentSip: Double = 0.0

    @JvmField
    @SerializedName("currentMonth")
    var currentMonth: String = ""

    @JvmField
    @SerializedName("currentStatus")
    var currentStatus: String = "Not Paid"

    @JvmField
    @SerializedName("nextSip")
    var nextSip: Double = 0.0

    @JvmField
    @SerializedName("nextMonth")
    var nextMonth: String = ""

    @JvmField
    @SerializedName("nextStatus")
    var nextStatus: String = "Not Paid"

    @JvmField
    @SerializedName("bankAccount")
    var bankAccount: String = ""

    @JvmField
    @SerializedName("platform")
    var platform: String = ""

    @JvmField
    @SerializedName("syncId")
    var syncId: String = ""

    @JvmField
    @SerializedName("syncUpdatedAt")
    var syncUpdatedAt: String = ""

    fun copy(): SipItem = SipItem().also {
        it.fundName = fundName
        it.role = role
        it.currentSip = currentSip
        it.currentMonth = currentMonth
        it.currentStatus = currentStatus
        it.nextSip = nextSip
        it.nextMonth = nextMonth
        it.nextStatus = nextStatus
        it.bankAccount = bankAccount
        it.platform = platform
    }
}
