package com.samiy.financemanager.data.model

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
    var year: SafeInt = 0

    @JvmField
    @SerialName("month")
    var month: SafeString = ""

    @JvmField
    @SerialName("monthNumber")
    var monthNumber: SafeInt = 0

    @JvmField
    @SerialName("budget")
    var budget: SafeDouble = 0.0

    @JvmField
    @SerialName("spend")
    var spend: SafeDouble = 0.0

    @JvmField
    @SerialName("remainder")
    var remainder: SafeDouble = 0.0

    @JvmField
    @SerialName("canSpendPerDay")
    var canSpendPerDay: SafeDouble = 0.0

    @JvmField
    @SerialName("investment")
    var investment: SafeDouble = 0.0
}
