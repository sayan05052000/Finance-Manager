package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import com.samiy.financemanager.core.SafeDouble
import com.samiy.financemanager.core.SafeInt
import com.samiy.financemanager.core.SafeString
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.io.Serializable as JavaSerializable

@Serializable
class PortfolioSummary : JavaSerializable {
    @JvmField
    @SerialName("totalInvested")
    @SerializedName("totalInvested")
    var totalInvested: SafeDouble = 383027.82

    @JvmField
    @SerialName("currentValuation")
    @SerializedName("currentValuation")
    var currentValuation: SafeDouble = 385139.11

    @JvmField
    @SerialName("oneDayGain")
    @SerializedName("oneDayGain")
    var oneDayGain: SafeDouble = 7303.16

    @JvmField
    @SerialName("oneDayGainPercent")
    @SerializedName("oneDayGainPercent")
    var oneDayGainPercent: SafeDouble = 1.90

    @JvmField
    @SerialName("totalReturns")
    @SerializedName("totalReturns")
    var totalReturns: SafeDouble = 2111.29

    @JvmField
    @SerialName("totalReturnsRoi")
    @SerializedName("totalReturnsRoi")
    var totalReturnsRoi: SafeDouble = 0.55

    @JvmField
    @SerialName("afterTaxApprox")
    @SerializedName("afterTaxApprox")
    var afterTaxApprox: SafeDouble = 1583.72

    @JvmField
    @SerialName("totalAssetsCount")
    @SerializedName("totalAssetsCount")
    var totalAssetsCount: SafeInt = 13

    @JvmField
    @SerialName("totalUnits")
    @SerializedName("totalUnits")
    var totalUnits: SafeDouble = 0.0

    @JvmField
    @SerialName("savingsTypeBreakdown")
    @SerializedName("savingsTypeBreakdown")
    var savingsTypeBreakdown: MutableList<SavingsTypeSummary> = ArrayList()

    @JvmField
    @SerialName("latestNavDate")
    @SerializedName("latestNavDate")
    var latestNavDate: SafeString = ""
}
