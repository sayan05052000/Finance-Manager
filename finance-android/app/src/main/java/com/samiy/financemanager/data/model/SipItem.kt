package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import com.samiy.financemanager.core.SafeDouble
import com.samiy.financemanager.core.SafeString
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.io.Serializable as JavaSerializable

@Serializable
class SipItem : JavaSerializable {
    @JvmField
    @SerialName("fundName")
    @SerializedName("fundName")
    var fundName: SafeString = ""

    @JvmField
    @SerialName("role")
    @SerializedName("role")
    var role: SafeString = ""

    @JvmField
    @SerialName("currentSip")
    @SerializedName("currentSip")
    var currentSip: SafeDouble = 0.0

    @JvmField
    @SerialName("currentMonth")
    @SerializedName("currentMonth")
    var currentMonth: SafeString = ""

    @JvmField
    @SerialName("currentStatus")
    @SerializedName("currentStatus")
    var currentStatus: SafeString = "Not Paid"

    @JvmField
    @SerialName("nextSip")
    @SerializedName("nextSip")
    var nextSip: SafeDouble = 0.0

    @JvmField
    @SerialName("nextMonth")
    @SerializedName("nextMonth")
    var nextMonth: SafeString = ""

    @JvmField
    @SerialName("nextStatus")
    @SerializedName("nextStatus")
    var nextStatus: SafeString = "Not Paid"

    @JvmField
    @SerialName("bankAccount")
    @SerializedName("bankAccount")
    var bankAccount: SafeString = ""

    @JvmField
    @SerialName("platform")
    @SerializedName("platform")
    var platform: SafeString = ""

    @JvmField
    @SerialName("syncId")
    @SerializedName("syncId")
    var syncId: SafeString = ""

    @JvmField
    @SerialName("syncUpdatedAt")
    @SerializedName("syncUpdatedAt")
    var syncUpdatedAt: SafeString = ""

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
