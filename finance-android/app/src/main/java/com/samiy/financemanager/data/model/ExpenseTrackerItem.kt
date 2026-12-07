package com.samiy.financemanager.data.model

import com.samiy.financemanager.core.SafeDouble
import com.samiy.financemanager.core.SafeInt
import com.samiy.financemanager.core.SafeString
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.Locale
import kotlin.math.abs
import java.io.Serializable as JavaSerializable

@Serializable
class ExpenseTrackerItem() : JavaSerializable {
    @JvmField
    @SerialName("expenseType")
    var expenseType: SafeString = ""

    @JvmField
    @SerialName("subCategory")
    var subCategory: SafeString = ""

    @JvmField
    @SerialName("amountToBePaid")
    var amountToBePaid: SafeDouble = 0.0

    @JvmField
    @SerialName("amount")
    var amount: SafeDouble = 0.0

    @JvmField
    @SerialName("year")
    var year: SafeInt = 0

    @JvmField
    @SerialName("month")
    var month: SafeInt = 0

    @JvmField
    @SerialName("percent")
    var percent: SafeDouble = 0.0

    @JvmField
    @SerialName("previousMonthCost")
    var previousMonthCost: SafeDouble = 0.0

    @JvmField
    @SerialName("deviation")
    var deviation: SafeDouble = 0.0

    @JvmField
    @SerialName("currentMonthCost")
    var currentMonthCost: SafeDouble = 0.0

    constructor(
        expenseType: String?,
        subCategory: String?,
        amountToBePaid: Double,
        previousMonthCost: Double,
        currentMonthCost: Double
    ) : this() {
        this.expenseType = expenseType ?: ""
        this.subCategory = subCategory ?: ""
        this.amountToBePaid = amountToBePaid
        this.previousMonthCost = previousMonthCost
        this.currentMonthCost = currentMonthCost
        this.deviation = abs(currentMonthCost - previousMonthCost)
    }

    val isSaving: Boolean
        get() {
            if (expenseType.orEmpty().lowercase(Locale.ROOT).contains("saving")) {
                return true
            }
            val sc = subCategory.orEmpty().lowercase(Locale.ROOT)
            return sc.contains("mutual fund") || sc.contains("stock") || sc.contains("nps") ||
                sc.contains("ppf") || sc.contains("lic") || sc.contains("policy") || sc.contains("saving")
        }

    val isGood: Boolean
        get() = if (isSaving) currentMonthCost >= previousMonthCost else currentMonthCost <= previousMonthCost

    val costDifference: Double
        get() = currentMonthCost - previousMonthCost
}
