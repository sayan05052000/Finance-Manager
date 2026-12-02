package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import com.samiy.financemanager.core.SafeBool
import com.samiy.financemanager.core.SafeDouble
import com.samiy.financemanager.core.SafeInt
import com.samiy.financemanager.core.SafeString
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.io.Serializable as JavaSerializable

@Serializable
class CurrentCycle : JavaSerializable {
    @JvmField
    @SerialName("cycleName")
    @SerializedName("cycleName")
    var cycleName: SafeString = "November 2026 ★ (Active)"

    @JvmField
    @SerialName("cycleMonth")
    @SerializedName("cycleMonth")
    var cycleMonth: SafeString = "November 2026"

    @JvmField
    @SerialName("cycleYear")
    @SerializedName("cycleYear")
    var cycleYear: SafeInt = 2026

    @JvmField
    @SerialName("cycleMonthNumber")
    @SerializedName("cycleMonthNumber")
    var cycleMonthNumber: SafeInt = 11

    @JvmField
    @SerialName("cycleStart")
    @SerializedName("cycleStart")
    var cycleStart: SafeString = "06/11/2026"

    @JvmField
    @SerialName("cycleEnd")
    @SerializedName("cycleEnd")
    var cycleEnd: SafeString = "05/12/2026"

    @JvmField
    @SerialName("daysLeft")
    @SerializedName("daysLeft")
    var daysLeft: SafeInt = 30

    @JvmField
    @SerialName("budget")
    @SerializedName("budget")
    var budget: SafeDouble = 54550.0

    @JvmField
    @SerialName("totalSpend")
    @SerializedName("totalSpend")
    var totalSpend: SafeDouble = 24340.28

    @JvmField
    @SerialName("remainder")
    @SerializedName("remainder")
    var remainder: SafeDouble = 30209.72

    @JvmField
    @SerialName("canSpendPerDay")
    @SerializedName("canSpendPerDay")
    var canSpendPerDay: SafeDouble = 1006.99

    @JvmField
    @SerialName("interestThisCycle")
    @SerializedName("interestThisCycle")
    var interestThisCycle: SafeDouble = 26.37

    @JvmField
    @SerialName("cashbackRefunds")
    @SerializedName("cashbackRefunds")
    var cashbackRefunds: SafeDouble = 0.0

    @JvmField
    @SerialName("totalReceivables")
    @SerializedName("totalReceivables")
    var totalReceivables: SafeDouble = 1230294.23

    @JvmField
    @SerialName("subCategories")
    @SerializedName("subCategories")
    var subCategories: MutableList<SubCategorySpend> = ArrayList()

    @JvmField
    @SerialName("receivables")
    @SerializedName("receivables")
    var receivables: MutableList<ReceivableItem> = ArrayList()

    @Serializable
    class SubCategorySpend() : JavaSerializable {
        @JvmField
        @SerialName("name")
        @SerializedName("name")
        var name: SafeString = ""

        @JvmField
        @SerialName("amount")
        @SerializedName("amount")
        var amount: SafeDouble = 0.0

        @JvmField
        @SerialName("percentage")
        @SerializedName("percentage")
        var percentage: SafeDouble = 0.0

        constructor(name: String?, amount: Double, percentage: Double) : this() {
            this.name = name ?: ""
            this.amount = amount
            this.percentage = percentage
        }
    }

    @Serializable
    class ReceivableItem : JavaSerializable {
        @JvmField
        @SerialName("source")
        @SerializedName("source")
        var source: SafeString = ""

        @JvmField
        @SerialName("amount")
        @SerializedName("amount")
        var amount: SafeDouble = 0.0

        @JvmField
        @SerialName("isAdvance")
        @SerializedName("isAdvance")
        var isAdvance: SafeBool = false

        @JvmField
        @SerialName("tag")
        @SerializedName("tag")
        var tag: SafeString = ""

        @JvmField
        @SerialName("note")
        @SerializedName("note")
        var note: SafeString = ""
    }
}
