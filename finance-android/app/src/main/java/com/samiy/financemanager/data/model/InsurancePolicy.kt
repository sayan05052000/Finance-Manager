package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import com.samiy.financemanager.util.DateTimeHelper
import java.io.Serializable
import java.util.Locale

class InsurancePolicy() : Serializable {
    @JvmField
    @SerializedName("policyNumber")
    var policyNumber: String = ""

    @JvmField
    @SerializedName("birthDate")
    var birthDate: String = ""

    @JvmField
    @SerializedName("premiumAmount")
    var premiumAmount: Double = 0.0

    @JvmField
    @SerializedName("lastPaid")
    var lastPaid: String = ""

    @JvmField
    @SerializedName("dueDate")
    var dueDate: String = ""

    @JvmField
    @SerializedName("lastDate")
    var lastDate: String = ""

    @JvmField
    @SerializedName("installmentsRemaining")
    var installmentsRemaining: String = ""

    @JvmField
    @SerializedName("subCategory")
    var subCategory: String = ""

    @JvmField
    @SerializedName("category")
    var category: String = ""

    @JvmField
    @SerializedName("id")
    var id: String = ""

    @JvmField
    @SerializedName("password")
    var password: String = ""

    @JvmField
    @SerializedName("sumAssured")
    var sumAssured: Double = 0.0

    @JvmField
    @SerializedName("notes")
    var notes: String = ""

    @JvmField
    @SerializedName("syncId")
    var syncId: String = ""

    @JvmField
    @SerializedName("syncUpdatedAt")
    var syncUpdatedAt: String = ""

    constructor(
        policyNumber: String?,
        premiumAmount: Double,
        lastPaid: String?,
        dueDate: String?,
        installmentsRemaining: String?,
        subCategory: String?,
        category: String?,
        sumAssured: Double,
        notes: String?
    ) : this(policyNumber, "", premiumAmount, lastPaid, dueDate, "", installmentsRemaining, subCategory, category, sumAssured, notes)

    constructor(
        policyNumber: String?,
        birthDate: String?,
        premiumAmount: Double,
        lastPaid: String?,
        dueDate: String?,
        lastDate: String?,
        installmentsRemaining: String?,
        subCategory: String?,
        category: String?,
        sumAssured: Double,
        notes: String?
    ) : this() {
        this.policyNumber = policyNumber ?: ""
        this.birthDate = birthDate ?: ""
        this.premiumAmount = premiumAmount
        this.lastPaid = lastPaid ?: ""
        this.dueDate = dueDate ?: ""
        this.lastDate = lastDate ?: ""
        this.installmentsRemaining = installmentsRemaining ?: ""
        this.subCategory = subCategory ?: ""
        this.category = category ?: ""
        this.sumAssured = sumAssured
        this.notes = notes ?: ""
    }

    val daysRemaining: Int?
        get() = DateTimeHelper.getDaysRemaining(dueDate)

    @get:JvmName("isLicOrTataAia")
    val isLicOrTataAia: Boolean
        get() {
            val sub = subCategory.orEmpty().uppercase(Locale.ROOT)
            val cat = category.orEmpty().uppercase(Locale.ROOT)
            val n = notes.orEmpty().uppercase(Locale.ROOT)
            return sub.contains("LIC") || sub.contains("TATA") ||
                cat.contains("LIC") || cat.contains("TATA") ||
                n.contains("LIC") || n.contains("TATA")
        }

    @get:JvmName("isDueSoon")
    val isDueSoon: Boolean
        get() {
            val days = daysRemaining
            return isLicOrTataAia && days != null && days in 0..14
        }

    @get:JvmName("isOverdue")
    val isOverdue: Boolean
        get() {
            val days = daysRemaining
            return isLicOrTataAia && days != null && days < 0
        }
}
