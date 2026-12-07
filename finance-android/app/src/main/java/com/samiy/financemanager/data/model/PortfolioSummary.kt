package com.samiy.financemanager.data.model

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
    var totalInvested: SafeDouble = 383027.82

    @JvmField
    @SerialName("currentValuation")
    var currentValuation: SafeDouble = 385139.11

    @JvmField
    @SerialName("oneDayGain")
    var oneDayGain: SafeDouble = 7303.16

    @JvmField
    @SerialName("oneDayGainPercent")
    var oneDayGainPercent: SafeDouble = 1.90

    @JvmField
    @SerialName("totalReturns")
    var totalReturns: SafeDouble = 2111.29

    @JvmField
    @SerialName("totalReturnsRoi")
    var totalReturnsRoi: SafeDouble = 0.55

    @JvmField
    @SerialName("afterTaxApprox")
    var afterTaxApprox: SafeDouble = 1583.72

    @JvmField
    @SerialName("totalAssetsCount")
    var totalAssetsCount: SafeInt = 13

    @JvmField
    @SerialName("totalUnits")
    var totalUnits: SafeDouble = 0.0

    @JvmField
    @SerialName("savingsTypeBreakdown")
    var savingsTypeBreakdown: MutableList<SavingsTypeSummary> = ArrayList()

    @JvmField
    @SerialName("latestNavDate")
    var latestNavDate: SafeString = ""
}
