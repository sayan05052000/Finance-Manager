package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

class BudgetItem : Serializable {
    @JvmField
    @SerializedName("year")
    var year: Int = 0

    @JvmField
    @SerializedName("month")
    var month: String = ""

    @JvmField
    @SerializedName("monthNumber")
    var monthNumber: Int = 0

    @JvmField
    @SerializedName("budget")
    var budget: Double = 0.0

    @JvmField
    @SerializedName("spend")
    var spend: Double = 0.0

    @JvmField
    @SerializedName("remainder")
    var remainder: Double = 0.0

    @JvmField
    @SerializedName("canSpendPerDay")
    var canSpendPerDay: Double = 0.0

    @JvmField
    @SerializedName("investment")
    var investment: Double = 0.0
}
