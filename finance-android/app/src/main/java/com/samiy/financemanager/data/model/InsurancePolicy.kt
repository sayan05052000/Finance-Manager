package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import com.samiy.financemanager.core.SafeDouble
import com.samiy.financemanager.core.SafeString
import com.samiy.financemanager.util.DateTimeHelper
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.Locale
import java.io.Serializable as JavaSerializable

@Serializable
class InsurancePolicy() : JavaSerializable {
    @JvmField
    @SerialName("policyNumber")
    @SerializedName("policyNumber")
    var policyNumber: SafeString = ""

    @JvmField
    @SerialName("birthDate")
    @SerializedName("birthDate")
    var birthDate: SafeString = ""

    @JvmField
    @SerialName("premiumAmount")
    @SerializedName("premiumAmount")
    var premiumAmount: SafeDouble = 0.0

    @JvmField
    @SerialName("lastPaid")
    @SerializedName("lastPaid")
    var lastPaid: SafeString = ""

    @JvmField
    @SerialName("dueDate")
    @SerializedName("dueDate")
    var dueDate: SafeString = ""

    @JvmField
    @SerialName("lastDate")
    @SerializedName("lastDate")
    var lastDate: SafeString = ""

    @JvmField
    @SerialName("installmentsRemaining")
    @SerializedName("installmentsRemaining")
    var installmentsRemaining: SafeString = ""

    @JvmField
    @SerialName("subCategory")
    @SerializedName("subCategory")
    var subCategory: SafeString = ""

    @JvmField
    @SerialName("category")
    @SerializedName("category")
    var category: SafeString = ""

    @JvmField
    @SerialName("id")
    @SerializedName("id")
    var id: SafeString = ""

    @JvmField
    @SerialName("password")
    @SerializedName("password")
    var password: SafeString = ""

    @JvmField
    @SerialName("sumAssured")
    @SerializedName("sumAssured")
    var sumAssured: SafeDouble = 0.0

    @JvmField
    @SerialName("notes")
    @SerializedName("notes")
    var notes: SafeString = ""

    @JvmField
    @SerialName("syncId")
    @SerializedName("syncId")
    var syncId: SafeString = ""

    @JvmField
    @SerialName("syncUpdatedAt")
    @SerializedName("syncUpdatedAt")
    var syncUpdatedAt: SafeString = ""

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

    fun isFullyPaidOrMatured(): Boolean {
        installmentsRemaining?.trim()?.takeIf { it.isNotEmpty() }?.let { rem ->
            rem.toDoubleOrNull()?.let { if (it <= 0.0) return true }
            if (rem.equals("0", true) || rem.equals("0.0", true) ||
                rem.equals("matured", true) || rem.equals("completed", true)
            ) {
                return true
            }
        }
        notes?.lowercase(Locale.ROOT)?.let { n ->
            if (n.contains("fully paid") || n.contains("matured") ||
                n.contains("surrender pending") || n.contains("stopped")
            ) {
                return true
            }
        }
        val matDate = com.samiy.financemanager.core.FinanceCoreMath.parseFlexibleDate(DateTimeHelper.formatDisplayDate(lastDate))
        val paidDate = com.samiy.financemanager.core.FinanceCoreMath.parseFlexibleDate(DateTimeHelper.formatDisplayDate(lastPaid))
        if (matDate != null && paidDate != null) {
            if (paidDate.year >= matDate.year) return true
            val dueLocal = com.samiy.financemanager.core.FinanceCoreMath.parseFlexibleDate(DateTimeHelper.formatDisplayDate(dueDate))
            if (dueLocal != null && !dueLocal.isBefore(matDate) && (!paidDate.isBefore(dueLocal) || !paidDate.isBefore(matDate))) {
                return true
            }
        }
        return false
    }
}
