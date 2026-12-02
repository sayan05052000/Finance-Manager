package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable
import java.util.Locale
import kotlin.math.abs

class ExpenseTrackerItem() : Serializable {
    @JvmField
    @SerializedName("expenseType")
    var expenseType: String = ""

    @JvmField
    @SerializedName("subCategory")
    var subCategory: String = ""

    @JvmField
    @SerializedName("amountToBePaid")
    var amountToBePaid: Double = 0.0

    @JvmField
    @SerializedName("amount")
    var amount: Double = 0.0

    @JvmField
    @SerializedName("year")
    var year: Int = 0

    @JvmField
    @SerializedName("month")
    var month: Int = 0

    @JvmField
    @SerializedName("percent")
    var percent: Double = 0.0

    @JvmField
    @SerializedName("previousMonthCost")
    var previousMonthCost: Double = 0.0

    @JvmField
    @SerializedName("deviation")
    var deviation: Double = 0.0

    @JvmField
    @SerializedName("currentMonthCost")
    var currentMonthCost: Double = 0.0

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

    /**
     * - For saving categories: higher spend this cycle (currentMonthCost >= previousMonthCost) is good.
     * - For expense categories: lower spend this cycle (currentMonthCost <= previousMonthCost) is good.
     */
    val isGood: Boolean
        get() = if (isSaving) currentMonthCost >= previousMonthCost else currentMonthCost <= previousMonthCost

    val costDifference: Double
        get() = currentMonthCost - previousMonthCost
}
