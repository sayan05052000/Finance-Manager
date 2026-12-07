package com.samiy.financemanager.data.model

import com.samiy.financemanager.core.SafeDouble
import com.samiy.financemanager.core.SafeLong
import com.samiy.financemanager.core.SafeString
import com.samiy.financemanager.util.DateTimeHelper
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.math.abs
import java.io.Serializable as JavaSerializable

@Serializable
class MutualFundTransaction : JavaSerializable {
    @JvmField
    @SerialName("id")
    var id: SafeLong = 0L

    @JvmField
    @SerialName("schemeName")
    var schemeName: SafeString = ""

    @JvmField
    @SerialName("schemeId")
    var schemeId: SafeString = ""

    @JvmField
    @SerialName("schemeCode")
    var schemeCode: SafeString = ""

    @JvmField
    @SerialName("date")
    var date: SafeString = ""

    @JvmField
    @SerialName("fundCategory")
    var fundCategory: SafeString = "Equity"

    @JvmField
    @SerialName("fundSubCategory")
    var fundSubCategory: SafeString = "Small Cap"

    @JvmField
    @SerialName("platform")
    var platform: SafeString = "Groww"

    @JvmField
    @SerialName("subCategory")
    var subCategory: SafeString = "Mutual Fund"

    @JvmField
    @SerialName("folioNumber")
    var folioNumber: SafeString = ""

    @JvmField
    @SerialName("amount")
    var amount: SafeDouble = 0.0

    @JvmField
    @SerialName("actualInvested")
    var actualInvested: SafeDouble = 0.0

    @JvmField
    @SerialName("investedRedeemedAmount")
    var investedRedeemedAmount: SafeString = ""

    @JvmField
    @SerialName("units")
    var units: SafeDouble = 0.0

    @JvmField
    @SerialName("nav")
    var nav: SafeDouble = 0.0

    @JvmField
    @SerialName("currentNav")
    var currentNav: SafeDouble = 0.0

    @JvmField
    @SerialName("syncId")
    var syncId: SafeString = ""

    @JvmField
    @SerialName("syncUpdatedAt")
    var syncUpdatedAt: SafeString = ""

    @get:JvmName("isRedeem")
    val isRedeem: Boolean
        get() = units < 0

    val displayType: String
        get() = if (isRedeem) "Redeem" else "Buy / SIP"

    val displayAmount: Double
        get() = when {
            amount > 0 -> amount
            actualInvested > 0 -> actualInvested
            else -> abs(units * nav)
        }

    val formattedDate: String
        get() = DateTimeHelper.formatDisplayDate(date)
}
