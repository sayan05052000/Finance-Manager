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
    var totalInvested: SafeDouble = 0.0

    @JvmField
    @SerialName("currentValuation")
    var currentValuation: SafeDouble = 0.0

    @JvmField
    @SerialName("oneDayGain")
    var oneDayGain: SafeDouble = 0.0

    @JvmField
    @SerialName("oneDayGainPercent")
    var oneDayGainPercent: SafeDouble = 0.0

    @JvmField
    @SerialName("totalReturns")
    var totalReturns: SafeDouble = 0.0

    @JvmField
    @SerialName("totalReturnsRoi")
    var totalReturnsRoi: SafeDouble = 0.0

    @JvmField
    @SerialName("afterTaxApprox")
    var afterTaxApprox: SafeDouble = 0.0

    @JvmField
    @SerialName("totalAssetsCount")
    var totalAssetsCount: SafeInt = 0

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
