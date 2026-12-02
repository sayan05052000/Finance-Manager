package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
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
    @SerializedName("id")
    var id: SafeLong = 0L

    @JvmField
    @SerialName("schemeName")
    @SerializedName("schemeName")
    var schemeName: SafeString = ""

    @JvmField
    @SerialName("schemeId")
    @SerializedName("schemeId")
    var schemeId: SafeString = ""

    @JvmField
    @SerialName("schemeCode")
    @SerializedName("schemeCode")
    var schemeCode: SafeString = ""

    @JvmField
    @SerialName("date")
    @SerializedName("date")
    var date: SafeString = ""

    @JvmField
    @SerialName("fundCategory")
    @SerializedName("fundCategory")
    var fundCategory: SafeString = "Equity"

    @JvmField
    @SerialName("fundSubCategory")
    @SerializedName("fundSubCategory")
    var fundSubCategory: SafeString = "Small Cap"

    @JvmField
    @SerialName("platform")
    @SerializedName("platform")
    var platform: SafeString = "Groww"

    @JvmField
    @SerialName("subCategory")
    @SerializedName("subCategory")
    var subCategory: SafeString = "Mutual Fund"

    @JvmField
    @SerialName("folioNumber")
    @SerializedName("folioNumber")
    var folioNumber: SafeString = ""

    @JvmField
    @SerialName("amount")
    @SerializedName("amount")
    var amount: SafeDouble = 0.0

    @JvmField
    @SerialName("actualInvested")
    @SerializedName("actualInvested")
    var actualInvested: SafeDouble = 0.0

    @JvmField
    @SerialName("investedRedeemedAmount")
    @SerializedName("investedRedeemedAmount")
    var investedRedeemedAmount: SafeString = ""

    @JvmField
    @SerialName("units")
    @SerializedName("units")
    var units: SafeDouble = 0.0

    @JvmField
    @SerialName("nav")
    @SerializedName("nav")
    var nav: SafeDouble = 0.0

    @JvmField
    @SerialName("currentNav")
    @SerializedName("currentNav")
    var currentNav: SafeDouble = 0.0

    @JvmField
    @SerialName("syncId")
    @SerializedName("syncId")
    var syncId: SafeString = ""

    @JvmField
    @SerialName("syncUpdatedAt")
    @SerializedName("syncUpdatedAt")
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
