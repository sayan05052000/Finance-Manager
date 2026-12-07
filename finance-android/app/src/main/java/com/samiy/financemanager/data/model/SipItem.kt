package com.samiy.financemanager.data.model

import com.samiy.financemanager.core.SafeDouble
import com.samiy.financemanager.core.SafeString
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.io.Serializable as JavaSerializable

@Serializable
class SipItem : JavaSerializable {
    @JvmField
    @SerialName("fundName")
    var fundName: SafeString = ""

    @JvmField
    @SerialName("role")
    var role: SafeString = ""

    @JvmField
    @SerialName("currentSip")
    var currentSip: SafeDouble = 0.0

    @JvmField
    @SerialName("currentMonth")
    var currentMonth: SafeString = ""

    @JvmField
    @SerialName("currentStatus")
    var currentStatus: SafeString = "Not Paid"

    @JvmField
    @SerialName("nextSip")
    var nextSip: SafeDouble = 0.0

    @JvmField
    @SerialName("nextMonth")
    var nextMonth: SafeString = ""

    @JvmField
    @SerialName("nextStatus")
    var nextStatus: SafeString = "Not Paid"

    @JvmField
    @SerialName("bankAccount")
    var bankAccount: SafeString = ""

    @JvmField
    @SerialName("platform")
    var platform: SafeString = ""

    @JvmField
    @SerialName("syncId")
    var syncId: SafeString = ""

    @JvmField
    @SerialName("syncUpdatedAt")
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
