package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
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
    @SerializedName("name")
    var name: SafeString = ""

    @JvmField
    @SerialName("holdingsCount")
    @SerializedName("holdingsCount")
    var holdingsCount: SafeInt = 0

    @JvmField
    @SerialName("currentValuation")
    @SerializedName("currentValuation")
    var currentValuation: SafeDouble = 0.0

    @JvmField
    @SerialName("investedValue")
    @SerializedName("investedValue")
    var investedValue: SafeDouble = 0.0

    @JvmField
    @SerialName("oneDayChange")
    @SerializedName("oneDayChange")
    var oneDayChange: SafeDouble = 0.0

    @JvmField
    @SerialName("oneDayChangePercent")
    @SerializedName("oneDayChangePercent")
    var oneDayChangePercent: SafeDouble = 0.0
}
