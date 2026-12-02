package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import com.samiy.financemanager.core.CoreHoldingLike
import com.samiy.financemanager.core.SafeDouble
import com.samiy.financemanager.core.SafeString
import com.samiy.financemanager.util.DateTimeHelper
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.text.DecimalFormat
import java.io.Serializable as JavaSerializable

@Serializable
class Holding : JavaSerializable, CoreHoldingLike {
    @JvmField
    @SerialName("schemeName")
    @SerializedName("schemeName")
    var schemeName: SafeString = ""

    @JvmField
    @SerialName("schemeCode")
    @SerializedName("schemeCode")
    var schemeCode: SafeString = ""

    @JvmField
    @SerialName("schemeId")
    @SerializedName("schemeId")
    var schemeId: SafeString = ""

    @JvmField
    @SerialName("category")
    @SerializedName("category")
    var category: SafeString = ""

    @JvmField
    @SerialName("subCategory")
    @SerializedName("subCategory")
    var subCategory: SafeString = ""

    @JvmField
    @SerialName("savingsType")
    @SerializedName("savingsType")
    var savingsType: SafeString = ""

    @JvmField
    @SerialName("savingsCategory")
    @SerializedName("savingsCategory")
    var savingsCategory: SafeString = ""

    @JvmField
    @SerialName("source")
    @SerializedName("source")
    var source: SafeString = ""

    @JvmField
    @SerialName("units")
    @SerializedName("units")
    var units: SafeDouble = 0.0

    @JvmField
    @SerialName("avgBuyingNav")
    @SerializedName("avgBuyingNav")
    var avgBuyingNav: SafeDouble = 0.0

    @JvmField
    @SerialName("investedValue")
    @SerializedName("investedValue")
    var investedValue: SafeDouble = 0.0

    @JvmField
    @SerialName("nav")
    @SerializedName("nav")
    var nav: SafeDouble = 0.0

    @JvmField
    @SerialName("navDate")
    @SerializedName("navDate")
    var navDate: SafeString = ""

    @JvmField
    @SerialName("currentValue")
    @SerializedName("currentValue")
    var currentValue: SafeDouble = 0.0

    @JvmField
    @SerialName("returns")
    @SerializedName("returns")
    var returns: SafeDouble = 0.0

    @JvmField
    @SerialName("absReturn")
    @SerializedName("absReturn")
    var absReturn: SafeDouble = 0.0

    @JvmField
    @SerialName("afterTaxReturn")
    @SerializedName("afterTaxReturn")
    var afterTaxReturn: SafeDouble = 0.0

    @JvmField
    @SerialName("previousValue")
    @SerializedName("previousValue")
    var previousValue: SafeDouble = 0.0

    @JvmField
    @SerialName("oneDayChange")
    @SerializedName("oneDayChange")
    var oneDayChange: SafeDouble = 0.0

    @JvmField
    @SerialName("oneDayChangePercent")
    @SerializedName("oneDayChangePercent")
    var oneDayChangePercent: SafeDouble = 0.0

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
