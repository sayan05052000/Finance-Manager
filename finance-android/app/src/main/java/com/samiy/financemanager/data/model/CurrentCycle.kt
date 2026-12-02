package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

class CurrentCycle : Serializable {
    @JvmField
    @SerializedName("cycleName")
    var cycleName: String = "November 2026 ★ (Active)"

    @JvmField
    @SerializedName("cycleMonth")
    var cycleMonth: String = "November 2026"

    @JvmField
    @SerializedName("cycleYear")
    var cycleYear: Int = 2026

    @JvmField
    @SerializedName("cycleMonthNumber")
    var cycleMonthNumber: Int = 11

    @JvmField
    @SerializedName("cycleStart")
    var cycleStart: String = "06/11/2026"

    @JvmField
    @SerializedName("cycleEnd")
    var cycleEnd: String = "05/12/2026"

    @JvmField
    @SerializedName("daysLeft")
    var daysLeft: Int = 30

    @JvmField
    @SerializedName("budget")
    var budget: Double = 54550.0

    @JvmField
    @SerializedName("totalSpend")
    var totalSpend: Double = 24340.28

    @JvmField
    @SerializedName("remainder")
    var remainder: Double = 30209.72

    @JvmField
    @SerializedName("canSpendPerDay")
    var canSpendPerDay: Double = 1006.99

    @JvmField
    @SerializedName("interestThisCycle")
    var interestThisCycle: Double = 26.37

    @JvmField
    @SerializedName("cashbackRefunds")
    var cashbackRefunds: Double = 0.0

    @JvmField
    @SerializedName("totalReceivables")
    var totalReceivables: Double = 1230294.23

    @JvmField
    @SerializedName("subCategories")
    var subCategories: MutableList<SubCategorySpend> = ArrayList()

    @JvmField
    @SerializedName("receivables")
    var receivables: MutableList<ReceivableItem> = ArrayList()

    class SubCategorySpend() : Serializable {
        @JvmField
        @SerializedName("name")
        var name: String = ""

        @JvmField
        @SerializedName("amount")
        var amount: Double = 0.0

        @JvmField
        @SerializedName("percentage")
        var percentage: Double = 0.0

        constructor(name: String?, amount: Double, percentage: Double) : this() {
            this.name = name ?: ""
            this.amount = amount
            this.percentage = percentage
        }
    }

    class ReceivableItem : Serializable {
        @JvmField
        @SerializedName("source")
        var source: String = ""

        @JvmField
        @SerializedName("amount")
        var amount: Double = 0.0

        @JvmField
        @SerializedName("isAdvance")
        var isAdvance: Boolean = false

        @JvmField
        @SerializedName("tag")
        var tag: String = ""

        @JvmField
        @SerializedName("note")
        var note: String = ""
    }
}
