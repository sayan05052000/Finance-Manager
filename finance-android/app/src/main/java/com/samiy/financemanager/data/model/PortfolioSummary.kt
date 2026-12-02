package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

class PortfolioSummary : Serializable {
    @JvmField
    @SerializedName("totalInvested")
    var totalInvested: Double = 383027.82

    @JvmField
    @SerializedName("currentValuation")
    var currentValuation: Double = 385139.11

    @JvmField
    @SerializedName("oneDayGain")
    var oneDayGain: Double = 7303.16

    @JvmField
    @SerializedName("oneDayGainPercent")
    var oneDayGainPercent: Double = 1.90

    @JvmField
    @SerializedName("totalReturns")
    var totalReturns: Double = 2111.29

    @JvmField
    @SerializedName("totalReturnsRoi")
    var totalReturnsRoi: Double = 0.55

    @JvmField
    @SerializedName("afterTaxApprox")
    var afterTaxApprox: Double = 1583.72

    @JvmField
    @SerializedName("totalAssetsCount")
    var totalAssetsCount: Int = 13

    @JvmField
    @SerializedName("totalUnits")
    var totalUnits: Double = 0.0

    @JvmField
    @SerializedName("savingsTypeBreakdown")
    var savingsTypeBreakdown: MutableList<SavingsTypeSummary> = ArrayList()

    @JvmField
    @SerializedName("latestNavDate")
    var latestNavDate: String = ""
}
