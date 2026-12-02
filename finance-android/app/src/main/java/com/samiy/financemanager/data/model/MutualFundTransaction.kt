package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import com.samiy.financemanager.util.DateTimeHelper
import java.io.Serializable
import kotlin.math.abs

class MutualFundTransaction : Serializable {
    @JvmField
    @SerializedName("id")
    var id: Long = 0L

    @JvmField
    @SerializedName("schemeName")
    var schemeName: String = ""

    @JvmField
    @SerializedName("schemeId")
    var schemeId: String = ""

    @JvmField
    @SerializedName("schemeCode")
    var schemeCode: String = ""

    @JvmField
    @SerializedName("date")
    var date: String = ""

    @JvmField
    @SerializedName("fundCategory")
    var fundCategory: String = "Equity"

    @JvmField
    @SerializedName("fundSubCategory")
    var fundSubCategory: String = "Small Cap"

    @JvmField
    @SerializedName("platform")
    var platform: String = "Groww"

    @JvmField
    @SerializedName("subCategory")
    var subCategory: String = "Mutual Fund"

    @JvmField
    @SerializedName("folioNumber")
    var folioNumber: String = ""

    @JvmField
    @SerializedName("amount")
    var amount: Double = 0.0

    @JvmField
    @SerializedName("actualInvested")
    var actualInvested: Double = 0.0

    @JvmField
    @SerializedName("investedRedeemedAmount")
    var investedRedeemedAmount: String = ""

    @JvmField
    @SerializedName("units")
    var units: Double = 0.0

    @JvmField
    @SerializedName("nav")
    var nav: Double = 0.0

    @JvmField
    @SerializedName("currentNav")
    var currentNav: Double = 0.0

    @JvmField
    @SerializedName("syncId")
    var syncId: String = ""

    @JvmField
    @SerializedName("syncUpdatedAt")
    var syncUpdatedAt: String = ""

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
