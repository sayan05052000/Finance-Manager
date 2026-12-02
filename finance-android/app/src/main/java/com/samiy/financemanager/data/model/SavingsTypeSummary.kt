package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

class SavingsTypeSummary : Serializable {
    @JvmField
    @SerializedName("name")
    var name: String = ""

    @JvmField
    @SerializedName("holdingsCount")
    var holdingsCount: Int = 0

    @JvmField
    @SerializedName("currentValuation")
    var currentValuation: Double = 0.0

    @JvmField
    @SerializedName("investedValue")
    var investedValue: Double = 0.0

    @JvmField
    @SerializedName("oneDayChange")
    var oneDayChange: Double = 0.0

    @JvmField
    @SerializedName("oneDayChangePercent")
    var oneDayChangePercent: Double = 0.0
}
