package com.samiy.financemanager.desktop

import com.samiy.financemanager.core.CoreAccountLike
import com.samiy.financemanager.core.CoreCreditCardLike
import com.samiy.financemanager.core.CoreGoalLike
import com.samiy.financemanager.core.CoreHoldingLike
import com.samiy.financemanager.core.CoreLoanLike
import com.samiy.financemanager.core.CoreTransactionLike
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.core.FinanceCoreRollup
import com.samiy.financemanager.core.SafeBool
import com.samiy.financemanager.core.SafeDouble
import com.samiy.financemanager.core.SafeInt
import com.samiy.financemanager.core.SafeLong
import com.samiy.financemanager.core.SafeString
import com.samiy.financemanager.core.SyncProtocol
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.Locale

object DesktopDateHelper {
    fun formatDisplayDate(dateStr: String?): String = FinanceCoreMath.formatDisplayDate(dateStr)

    fun epochDay(dateStr: String?): Long {
        val clean = formatDisplayDate(dateStr)
        val parsed = FinanceCoreMath.parseFlexibleDate(clean)
        if (parsed != null) {
            return parsed.year * 10000L + parsed.monthValue * 100L + parsed.dayOfMonth
        }
        return 0L
    }
}

@Serializable
data class DesktopDatabase(
    @SerialName("accounts") val accounts: List<DesktopAccount> = emptyList(),
    @SerialName("loans") val loans: List<DesktopLoan> = emptyList(),
    @SerialName("holdings") val holdings: List<DesktopHolding> = emptyList(),
    @SerialName("transactions") val transactions: List<DesktopTransaction> = emptyList(),
    @SerialName("mutualFundTransactions") val mutualFundTransactions: List<DesktopMfTransaction> = emptyList(),
    @SerialName("sips") val sips: List<DesktopSip> = emptyList(),
    @SerialName("creditCards") val creditCards: List<DesktopCreditCard> = emptyList(),
    @SerialName("budget") val budget: List<DesktopBudget> = emptyList(),
    @SerialName("cycleStartDay") val cycleStartDay: SafeInt = FinanceCoreMath.DEFAULT_CYCLE_START_DAY,
    @SerialName("goals") val goals: List<DesktopGoal> = emptyList(),
    @SerialName("insurance") val insurance: List<DesktopInsurance> = emptyList(),
    @SerialName("categories") val categories: List<DesktopCategory> = emptyList()
) {
    fun totalBankBalance(): Double = FinanceCoreRollup.totalBankBalance(accounts)
    fun creditCardPaymentBalance(): Double =
        FinanceCoreRollup.creditCardPaymentBalance(loans, 0.0, transactions, accounts)
    fun creditCardDueAmount(): Double =
        FinanceCoreRollup.creditCardDueAmount(creditCards, loans, 0.0, transactions, accounts)
    fun totalLoanDebt(): Double = FinanceCoreRollup.totalLoanDebt(loans)
    fun totalReceivables(): Double = FinanceCoreRollup.totalReceivables(loans)
    fun totalLedgers(): Double = FinanceCoreRollup.totalLedgers(loans)
    fun totalHoldingsValue(): Double = holdings.sumOf { it.currentValue }
    fun totalHoldingsInvested(): Double = holdings.sumOf { it.investedValue }
    fun totalOneDayChange(): Double = holdings.sumOf { it.oneDayChange }
    fun totalSipMonthly(): Double = sips.sumOf { it.currentSip }
    fun totalAnnualInsurancePremiums(): Double = insurance.sumOf { it.premiumAmount }
    fun healthAndLifeInsuranceGoal(): DesktopGoal? =
        goals.firstOrNull { it.name.contains("health and life insurance", ignoreCase = true) }
    fun estimatedNetWorth(): Double =
        FinanceCoreRollup.estimatedNetWorth(totalBankBalance(), totalHoldingsValue(), totalLoanDebt())
    fun calculateGoalBalance(g: DesktopGoal): Double =
        FinanceCoreRollup.calculateGoalBalance(g, accounts, holdings)
}

@Serializable
data class DesktopAccount(
    @SerialName("name") val name: SafeString = "",
    @SerialName("currentBalance") val currentBalance: SafeDouble = 0.0
) : CoreAccountLike {
    override val accountName: String get() = name
    override val accountBalance: Double get() = currentBalance
}

@Serializable
data class DesktopLoan(
    @SerialName("name") val name: SafeString = "",
    @SerialName("outstanding") val outstanding: SafeDouble = 0.0,
    @SerialName("interestRate") val interestRate: SafeDouble = 0.0,
    @SerialName("isDebt") val isDebt: SafeBool = false
) : CoreLoanLike {
    override val loanName: String get() = name
    override val loanOutstanding: Double get() = outstanding
    override val loanIsDebt: Boolean get() = isDebt
}

@Serializable
data class DesktopHolding(
    @SerialName("schemeName") val schemeName: SafeString = "",
    @SerialName("schemeCode") val schemeCode: SafeString = "",
    @SerialName("schemeId") val schemeId: SafeString = "",
    @SerialName("category") val category: SafeString = "",
    @SerialName("subCategory") val subCategory: SafeString = "",
    @SerialName("savingsType") val savingsType: SafeString = "",
    @SerialName("savingsCategory") val savingsCategory: SafeString = "",
    @SerialName("source") val source: SafeString = "",
    @SerialName("units") val units: SafeDouble = 0.0,
    @SerialName("avgBuyingNav") val avgBuyingNav: SafeDouble = 0.0,
    @SerialName("investedValue") val investedValue: SafeDouble = 0.0,
    @SerialName("nav") val nav: SafeDouble = 0.0,
    @SerialName("navDate") val navDate: SafeString = "",
    @SerialName("currentValue") val currentValue: SafeDouble = 0.0,
    @SerialName("returns") val returns: SafeDouble = 0.0,
    @SerialName("absReturn") val absReturn: SafeDouble = 0.0,
    @SerialName("previousValue") val previousValue: SafeDouble = 0.0,
    @SerialName("oneDayChange") val oneDayChange: SafeDouble = 0.0,
    @SerialName("oneDayChangePercent") val oneDayChangePercent: SafeDouble = 0.0
) : CoreHoldingLike {
    fun formattedNavDate(): String = DesktopDateHelper.formatDisplayDate(navDate)
    override val holdingSchemeName: String get() = schemeName
    override val holdingSavingsType: String get() = savingsType
    override val holdingSavingsCategory: String get() = savingsCategory
    override val holdingUnits: Double get() = units
    override val holdingInvestedValue: Double get() = investedValue
    override val holdingCurrentValue: Double get() = currentValue
    override val holdingOneDayChange: Double get() = oneDayChange
    override val holdingFormattedNavDate: String get() = formattedNavDate()
    override val holdingNavEpochDay: Long get() = DesktopDateHelper.epochDay(formattedNavDate())
}

@Serializable
data class DesktopSip(
    @SerialName("fundName") val fundName: SafeString = "",
    @SerialName("role") val role: SafeString = "",
    @SerialName("currentSip") val currentSip: SafeDouble = 0.0,
    @SerialName("currentMonth") val currentMonth: SafeString = "",
    @SerialName("currentStatus") val currentStatus: SafeString = "Not Paid",
    @SerialName("nextSip") val nextSip: SafeDouble = 0.0,
    @SerialName("nextMonth") val nextMonth: SafeString = "",
    @SerialName("nextStatus") val nextStatus: SafeString = "Not Paid",
    @SerialName("bankAccount") val bankAccount: SafeString = "",
    @SerialName("platform") val platform: SafeString = "",
    @SerialName("syncId") val syncId: SafeString = "",
    @SerialName("syncUpdatedAt") val syncUpdatedAt: SafeString = ""
)

@Serializable
data class DesktopCreditCard(
    @SerialName("id") val id: SafeInt = 0,
    @SerialName("cardName") val cardName: SafeString = "",
    @SerialName("billedAmount") val billedAmount: SafeDouble = 0.0,
    @SerialName("unbilledAmount") val unbilledAmount: SafeDouble = 0.0,
    @SerialName("dueDate") val dueDate: SafeString = "",
    @SerialName("lastPaid") val lastPaid: SafeString = "",
    @SerialName("status") val status: SafeString = "Unpaid",
    @SerialName("syncId") val syncId: SafeString = "",
    @SerialName("syncUpdatedAt") val syncUpdatedAt: SafeString = ""
) : CoreCreditCardLike {
    override val cardBilledAmount: Double get() = billedAmount
    override val cardUnbilledAmount: Double get() = unbilledAmount
    fun formattedDueDate(): String = DesktopDateHelper.formatDisplayDate(dueDate)
}

@Serializable
data class DesktopBudget(
    @SerialName("year") val year: SafeInt = 0,
    @SerialName("month") val month: SafeString = "",
    @SerialName("monthNumber") val monthNumber: SafeInt = 0,
    @SerialName("budget") val budget: SafeDouble = 0.0,
    @SerialName("spend") val spend: SafeDouble = 0.0,
    @SerialName("remainder") val remainder: SafeDouble = 0.0,
    @SerialName("canSpendPerDay") val canSpendPerDay: SafeDouble = 0.0,
    @SerialName("investment") val investment: SafeDouble = 0.0
)

@Serializable
data class DesktopGoal(
    @SerialName("name") val name: SafeString = "",
    @SerialName("targetAmount") val targetAmount: SafeDouble = 0.0,
    @SerialName("currentAmount") val currentAmount: SafeDouble = 0.0,
    @SerialName("achievedPercent") val achievedPercent: SafeDouble = 0.0,
    @SerialName("savingAllocationPercent") val savingAllocationPercent: SafeDouble = 0.0,
    @SerialName("contributionJson") val contributionJson: SafeString = "{}",
    @SerialName("syncId") val syncId: SafeString = "",
    @SerialName("syncUpdatedAt") val syncUpdatedAt: SafeString = ""
) : CoreGoalLike {
    override val goalName: String get() = name
    override val goalTargetAmount: Double get() = targetAmount
    override val goalCurrentAmount: Double get() = currentAmount
    override val goalSavingAllocationPercent: Double get() = savingAllocationPercent
    override val goalContributionJson: String get() = contributionJson

    fun contributionSummary(): String =
        FinanceCoreRollup.formatGoalContributionSummary(contributionJson, savingAllocationPercent)
}

@Serializable
data class DesktopInsurance(
    @SerialName("policyNumber") val policyNumber: SafeString = "",
    @SerialName("birthDate") val birthDate: SafeString = "",
    @SerialName("subCategory") val subCategory: SafeString = "",
    @SerialName("category") val category: SafeString = "",
    @SerialName("premiumAmount") val premiumAmount: SafeDouble = 0.0,
    @SerialName("dueDate") val dueDate: SafeString = "",
    @SerialName("lastPaid") val lastPaid: SafeString = "",
    @SerialName("lastDate") val lastDate: SafeString = "",
    @SerialName("installmentsRemaining") val installmentsRemaining: SafeString = "",
    @SerialName("sumAssured") val sumAssured: SafeDouble = 0.0,
    @SerialName("notes") val notes: SafeString = "",
    @SerialName("syncId") val syncId: SafeString = "",
    @SerialName("syncUpdatedAt") val syncUpdatedAt: SafeString = ""
) {
    fun formattedDueDate(): String = DesktopDateHelper.formatDisplayDate(dueDate)
    fun formattedLastPaid(): String = DesktopDateHelper.formatDisplayDate(lastPaid)
    fun formattedLastDate(): String = DesktopDateHelper.formatDisplayDate(lastDate)

    fun isLicOrTataAia(): Boolean {
        val sub = subCategory.uppercase(Locale.ROOT)
        val cat = category.uppercase(Locale.ROOT)
        val n = notes.uppercase(Locale.ROOT)
        return sub.contains("LIC") || sub.contains("TATA") ||
            cat.contains("LIC") || cat.contains("TATA") ||
            n.contains("LIC") || n.contains("TATA")
    }

    fun isFullyPaidOrMatured(): Boolean {
        val rem = installmentsRemaining.trim()
        if (rem.isNotEmpty()) {
            val remNum = rem.toDoubleOrNull()
            if (remNum != null && remNum <= 0.0) return true
            if (rem.equals("0", true) || rem.equals("0.0", true) ||
                rem.equals("matured", true) || rem.equals("completed", true)
            ) return true
        }
        val n = notes.lowercase(Locale.ROOT)
        if (n.contains("fully paid") || n.contains("matured") ||
            n.contains("surrender pending") || n.contains("stopped")
        ) return true

        val matDate = FinanceCoreMath.parseFlexibleDate(formattedLastDate())
        val paidDate = FinanceCoreMath.parseFlexibleDate(formattedLastPaid())
        if (matDate != null && paidDate != null) {
            if (paidDate.year >= matDate.year) return true
            val dueLocal = FinanceCoreMath.parseFlexibleDate(formattedDueDate())
            if (dueLocal != null && !dueLocal.isBefore(matDate) && (!paidDate.isBefore(dueLocal) || !paidDate.isBefore(matDate))) {
                return true
            }
        }
        return false
    }

    fun daysRemaining(): Long? {
        val d = FinanceCoreMath.parseFlexibleDate(formattedDueDate()) ?: return null
        val today = FinanceCoreMath.currentIstDate()
        return java.time.temporal.ChronoUnit.DAYS.between(today, d)
    }
}

object DesktopCategorySerializer : KSerializer<DesktopCategory> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("DesktopCategory")

    override fun serialize(encoder: Encoder, value: DesktopCategory) {
        val je = encoder as? JsonEncoder ?: return
        val obj = buildJsonObject {
            put("name", value.name)
            put("subCategories", JsonArray(value.subCategories.map { JsonPrimitive(it) }))
        }
        je.encodeJsonElement(obj)
    }

    override fun deserialize(decoder: Decoder): DesktopCategory {
        val jd = decoder as? JsonDecoder ?: return DesktopCategory()
        return when (val el = jd.decodeJsonElement()) {
            is JsonPrimitive -> DesktopCategory(name = el.contentOrNull.orEmpty())
            is JsonObject -> DesktopCategory(
                name = el["name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                subCategories = (el["subCategories"] as? JsonArray)
                    ?.mapNotNull { it.jsonPrimitive.contentOrNull }
                    ?: emptyList()
            )
            else -> DesktopCategory()
        }
    }
}

@Serializable(with = DesktopCategorySerializer::class)
data class DesktopCategory(
    @SerialName("name") val name: SafeString = "",
    @SerialName("subCategories") val subCategories: List<String> = emptyList()
)

@Serializable
data class DesktopMfTransaction(
    @SerialName("id") val id: SafeLong = 0,
    @SerialName("schemeName") val schemeName: SafeString = "",
    @SerialName("schemeId") val schemeId: SafeString = "",
    @SerialName("schemeCode") val schemeCode: SafeString = "",
    @SerialName("date") val date: SafeString = "",
    @SerialName("fundCategory") val fundCategory: SafeString = "",
    @SerialName("fundSubCategory") val fundSubCategory: SafeString = "",
    @SerialName("platform") val platform: SafeString = "",
    @SerialName("subCategory") val subCategory: SafeString = "",
    @SerialName("folioNumber") val folioNumber: SafeString = "",
    @SerialName("amount") val amount: SafeDouble = 0.0,
    @SerialName("actualInvested") val actualInvested: SafeDouble = 0.0,
    @SerialName("units") val units: SafeDouble = 0.0,
    @SerialName("nav") val nav: SafeDouble = 0.0,
    @SerialName("currentNav") val currentNav: SafeDouble = 0.0,
    @SerialName("syncId") val syncId: SafeString = "",
    @SerialName("syncUpdatedAt") val syncUpdatedAt: SafeString = ""
) {
    fun formattedDate(): String = DesktopDateHelper.formatDisplayDate(date)
    fun isRedeem(): Boolean = units < 0
}

@Serializable
data class DesktopTransaction(
    @SerialName("id") val id: SafeLong = 0,
    @SerialName("date") val date: SafeString = "",
    @SerialName("credit") val credit: SafeDouble = 0.0,
    @SerialName("debit") val debit: SafeDouble = 0.0,
    @SerialName("net") val net: SafeDouble = 0.0,
    @SerialName("remainder") val remainder: SafeDouble = 0.0,
    @SerialName("subCategory") val subCategory: SafeString = "",
    @SerialName("type") val type: SafeString = "Expense",
    @SerialName("loans") val loans: SafeString = "",
    @SerialName("account") val account: SafeString = "",
    @SerialName("category") val category: SafeString = "",
    @SerialName("year") val year: SafeInt = 0,
    @SerialName("month") val month: SafeInt = 0,
    @SerialName("debitWithoutSign") val debitWithoutSign: SafeDouble = 0.0,
    @SerialName("description") val description: SafeString = "",
    @SerialName("taggedCreditCard") val taggedCreditCard: SafeString = "",
    @SerialName("isEffectingUnbilled") val isEffectingUnbilled: SafeBool = true,
    @SerialName("ccOffsetTarget") val ccOffsetTarget: SafeString = "",
    @SerialName("syncId") val syncId: SafeString = "",
    @SerialName("syncUpdatedAt") val syncUpdatedAt: SafeString = "",
    @SerialName("syncState") val syncState: SafeString = SyncProtocol.SYNC_STATE_CLEAN
) : CoreTransactionLike {
    private val cachedFormattedDate: String by lazy(LazyThreadSafetyMode.PUBLICATION) {
        FinanceCoreMath.correctCycleDate(date, year, month)
    }

    private val cachedEpochDay: Long by lazy(LazyThreadSafetyMode.PUBLICATION) {
        DesktopDateHelper.epochDay(formattedDate())
    }

    override val txId: Long get() = id
    override val txAccount: String get() = account
    override val txLoans: String get() = loans
    override val txRemainder: Double get() = remainder
    override val txEffectiveAmount: Double get() = effectiveAmount()
    override val txEpochDay: Long get() = cachedEpochDay

    fun formattedDate(): String = cachedFormattedDate
    fun epochDay(): Long = cachedEpochDay
    fun displaySource(): String = when {
        loans.isNotBlank() && taggedCreditCard.isNotBlank() -> "$loans ($taggedCreditCard)"
        loans.isNotBlank() -> loans
        account.isNotBlank() -> account
        else -> "General"
    }
    fun effectiveAmount(): Double =
        FinanceCoreMath.resolveEffectiveTransactionAmount(net, credit, debit, debitWithoutSign)
    @JvmOverloads
    fun isInCycle(cycleYear: Int, cycleMonth: Int, cycleStartDay: Int = FinanceCoreMath.DEFAULT_CYCLE_START_DAY): Boolean =
        FinanceCoreMath.isTransactionInCycle(year, month, formattedDate(), cycleYear, cycleMonth, cycleStartDay)

    companion object {
        val DESC_COMPARATOR: Comparator<DesktopTransaction> = Comparator { t1, t2 ->
            val dayCmp = t2.epochDay().compareTo(t1.epochDay())
            if (dayCmp != 0) return@Comparator dayCmp
            val l1 = t1.id < 0
            val l2 = t2.id < 0
            if (l1 != l2) return@Comparator if (l1) -1 else 1
            if (l1) {
                val tsCmp = t2.syncUpdatedAt.compareTo(t1.syncUpdatedAt)
                if (tsCmp != 0) return@Comparator tsCmp
                return@Comparator t1.id.compareTo(t2.id)
            }
            t2.id.compareTo(t1.id)
        }
    }
}
