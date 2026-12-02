package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import com.samiy.financemanager.core.CoreHoldingLike
import com.samiy.financemanager.util.DateTimeHelper
import java.io.Serializable
import java.text.DecimalFormat

class Holding : Serializable, CoreHoldingLike {
    @JvmField
    @SerializedName("schemeName")
    var schemeName: String = ""

    @JvmField
    @SerializedName("schemeCode")
    var schemeCode: String = ""

    @JvmField
    @SerializedName("schemeId")
    var schemeId: String = ""

    @JvmField
    @SerializedName("category")
    var category: String = ""

    @JvmField
    @SerializedName("subCategory")
    var subCategory: String = ""

    @JvmField
    @SerializedName("savingsType")
    var savingsType: String = ""

    @JvmField
    @SerializedName("savingsCategory")
    var savingsCategory: String = ""

    @JvmField
    @SerializedName("source")
    var source: String = ""

    @JvmField
    @SerializedName("units")
    var units: Double = 0.0

    @JvmField
    @SerializedName("avgBuyingNav")
    var avgBuyingNav: Double = 0.0

    @JvmField
    @SerializedName("investedValue")
    var investedValue: Double = 0.0

    @JvmField
    @SerializedName("nav")
    var nav: Double = 0.0

    @JvmField
    @SerializedName("navDate")
    var navDate: String = ""

    @JvmField
    @SerializedName("currentValue")
    var currentValue: Double = 0.0

    @JvmField
    @SerializedName("returns")
    var returns: Double = 0.0

    @JvmField
    @SerializedName("absReturn")
    var absReturn: Double = 0.0

    @JvmField
    @SerializedName("afterTaxReturn")
    var afterTaxReturn: Double = 0.0

    @JvmField
    @SerializedName("previousValue")
    var previousValue: Double = 0.0

    @JvmField
    @SerializedName("oneDayChange")
    var oneDayChange: Double = 0.0

    @JvmField
    @SerializedName("oneDayChangePercent")
    var oneDayChangePercent: Double = 0.0

    val formattedNavDate: String
        get() {
            val raw = navDate.orEmpty().trim()
            return if (raw.isEmpty()) "" else DateTimeHelper.formatDisplayDate(raw)
        }

    val navEpochDay: Long
        get() {
            val clean = formattedNavDate
            if (clean.contains("/")) {
                val parts = clean.split("/")
                if (parts.size == 3) {
                    val d = parts[0].trim().toIntOrNull()
                    val m = parts[1].trim().toIntOrNull()
                    val y = parts[2].trim().toIntOrNull()
                    if (d != null && m != null && y != null) {
                        return y.toLong() * 10000L + m * 100L + d
                    }
                }
            }
            return 0L
        }

    val formattedNav: String
        get() {
            if (nav <= 0) return ""
            return DecimalFormat("₹#,##0.00##").format(nav)
        }

    override val holdingSchemeName: String
        get() = schemeName.orEmpty()

    override val holdingSavingsType: String
        get() = savingsType.orEmpty()

    override val holdingSavingsCategory: String
        get() = savingsCategory.orEmpty()

    override val holdingUnits: Double
        get() = units

    override val holdingInvestedValue: Double
        get() = investedValue

    override val holdingCurrentValue: Double
        get() = currentValue

    override val holdingOneDayChange: Double
        get() = oneDayChange

    override val holdingNavEpochDay: Long
        get() = navEpochDay

    override val holdingFormattedNavDate: String
        get() = formattedNavDate
}
