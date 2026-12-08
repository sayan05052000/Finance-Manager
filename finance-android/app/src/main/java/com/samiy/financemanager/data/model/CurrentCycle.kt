package com.samiy.financemanager.data.model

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
    var cycleName: SafeString = ""

    @JvmField
    @SerialName("cycleMonth")
    var cycleMonth: SafeString = ""

    @JvmField
    @SerialName("cycleYear")
    var cycleYear: SafeInt = 0

    @JvmField
    @SerialName("cycleMonthNumber")
    var cycleMonthNumber: SafeInt = 0

    @JvmField
    @SerialName("cycleStart")
    var cycleStart: SafeString = ""

    @JvmField
    @SerialName("cycleEnd")
    var cycleEnd: SafeString = ""

    @JvmField
    @SerialName("daysLeft")
    var daysLeft: SafeInt = 0

    @JvmField
    @SerialName("budget")
    var budget: SafeDouble = 0.0

    @JvmField
    @SerialName("totalSpend")
    var totalSpend: SafeDouble = 0.0

    @JvmField
    @SerialName("remainder")
    var remainder: SafeDouble = 0.0

    @JvmField
    @SerialName("canSpendPerDay")
    var canSpendPerDay: SafeDouble = 0.0

    @JvmField
    @SerialName("interestThisCycle")
    var interestThisCycle: SafeDouble = 0.0

    @JvmField
    @SerialName("cashbackRefunds")
    var cashbackRefunds: SafeDouble = 0.0

    @JvmField
    @SerialName("totalReceivables")
    var totalReceivables: SafeDouble = 0.0

    @JvmField
    @SerialName("subCategories")
    var subCategories: MutableList<SubCategorySpend> = ArrayList()

    @JvmField
    @SerialName("receivables")
    var receivables: MutableList<ReceivableItem> = ArrayList()

    @Serializable
    class SubCategorySpend() : JavaSerializable {
        @JvmField
        @SerialName("name")
        var name: SafeString = ""

        @JvmField
        @SerialName("amount")
        var amount: SafeDouble = 0.0

        @JvmField
        @SerialName("percentage")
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
        var source: SafeString = ""

        @JvmField
        @SerialName("amount")
        var amount: SafeDouble = 0.0

        @JvmField
        @SerialName("isAdvance")
        var isAdvance: SafeBool = false

        @JvmField
        @SerialName("tag")
        var tag: SafeString = ""

        @JvmField
        @SerialName("note")
        var note: SafeString = ""
    }
}
