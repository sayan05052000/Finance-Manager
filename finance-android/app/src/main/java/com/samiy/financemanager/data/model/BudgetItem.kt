package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import com.samiy.financemanager.core.SafeDouble
import com.samiy.financemanager.core.SafeInt
import com.samiy.financemanager.core.SafeString
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.io.Serializable as JavaSerializable

@Serializable
class BudgetItem : JavaSerializable {
    @JvmField
    @SerialName("year")
    @SerializedName("year")
    var year: SafeInt = 0

    @JvmField
    @SerialName("month")
    @SerializedName("month")
    var month: SafeString = ""

    @JvmField
    @SerialName("monthNumber")
    @SerializedName("monthNumber")
    var monthNumber: SafeInt = 0

    @JvmField
    @SerialName("budget")
    @SerializedName("budget")
    var budget: SafeDouble = 0.0

    @JvmField
    @SerialName("spend")
    @SerializedName("spend")
    var spend: SafeDouble = 0.0

    @JvmField
    @SerialName("remainder")
    @SerializedName("remainder")
    var remainder: SafeDouble = 0.0

    @JvmField
    @SerialName("canSpendPerDay")
    @SerializedName("canSpendPerDay")
    var canSpendPerDay: SafeDouble = 0.0

    @JvmField
    @SerialName("investment")
    @SerializedName("investment")
    var investment: SafeDouble = 0.0
}
