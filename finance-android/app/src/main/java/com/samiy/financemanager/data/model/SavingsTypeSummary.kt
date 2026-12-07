package com.samiy.financemanager.data.model

import com.samiy.financemanager.core.SafeDouble
import com.samiy.financemanager.core.SafeInt
import com.samiy.financemanager.core.SafeString
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.io.Serializable as JavaSerializable

@Serializable
class SavingsTypeSummary : JavaSerializable {
    @JvmField
    @SerialName("name")
    var name: SafeString = ""

    @JvmField
    @SerialName("holdingsCount")
    var holdingsCount: SafeInt = 0

    @JvmField
    @SerialName("currentValuation")
    var currentValuation: SafeDouble = 0.0

    @JvmField
    @SerialName("investedValue")
    var investedValue: SafeDouble = 0.0

    @JvmField
    @SerialName("oneDayChange")
    var oneDayChange: SafeDouble = 0.0

    @JvmField
    @SerialName("oneDayChangePercent")
    var oneDayChangePercent: SafeDouble = 0.0
}
