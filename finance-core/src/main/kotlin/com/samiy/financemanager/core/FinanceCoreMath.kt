package com.samiy.financemanager.core

import com.google.gson.JsonParser
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

/**
 * Shared pure-JVM domain logic for Finance Manager (Android & Windows).
 * Uses java.time (supported on JVM 17 and Android minSdk 26+).
 */
object FinanceCoreMath {
    private val IST_ZONE: ZoneId = ZoneId.of("Asia/Kolkata")
    private val DISPLAY_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US)

    @JvmStatic
    fun currentIstDate(): LocalDate = LocalDate.now(IST_ZONE)

    @JvmStatic
    fun todayIstString(): String = currentIstDate().format(DISPLAY_FMT)

    /**
     * Active billing cycle runs from the 6th of month M to the 5th of month M+1.
     */
    @JvmStatic
    fun cycleForDate(date: LocalDate): Pair<Int, Int> {
        return if (date.dayOfMonth < 6) {
            val prev = date.minusMonths(1)
            prev.year to prev.monthValue
        } else {
            date.year to date.monthValue
        }
    }

    @JvmStatic
    fun currentIstCycleYear(): Int = cycleForDate(currentIstDate()).first

    @JvmStatic
    fun currentIstCycleMonth(): Int = cycleForDate(currentIstDate()).second

    /**
     * Parses dd/MM/yyyy, yyyy-MM-dd, or ISO-8601 UTC timestamp strings into dd/MM/yyyy (IST).
     */
    @JvmStatic
    fun formatDisplayDate(rawDate: String?): String {
        if (rawDate.isNullOrBlank()) return ""
        val trimmed = rawDate.trim()
        if (trimmed.contains("T") && (trimmed.endsWith("Z") || trimmed.length > 18)) {
            return try {
                Instant.parse(trimmed).atZone(IST_ZONE).toLocalDate().format(DISPLAY_FMT)
            } catch (_: Exception) {
                trimmed
            }
        }
        val dmy = parseFlexibleDate(trimmed)
        return dmy?.format(DISPLAY_FMT) ?: trimmed
    }

    @JvmStatic
    fun parseFlexibleDate(rawDate: String?): LocalDate? {
        if (rawDate.isNullOrBlank()) return null
        val s = rawDate.trim().substringBefore("T")
        val parts = s.split("/", "-")
        if (parts.size != 3) return null
        return try {
            val a = parts[0].trim().toInt()
            val b = parts[1].trim().toInt()
            val c = parts[2].trim().toInt()
            if (a > 1900) LocalDate.of(a, b, c) else LocalDate.of(c, b, a)
        } catch (_: Exception) {
            null
        }
    }

    @JvmStatic
    fun correctCycleDate(rawDate: String?, cycleYear: Int, cycleMonth: Int): String {
        val formatted = formatDisplayDate(rawDate)
        if (cycleMonth > 0 && formatted.contains("/")) {
            val parsed = parseFlexibleDate(formatted)
            if (parsed != null && parsed.dayOfMonth == 5 && parsed.monthValue == cycleMonth && (cycleYear == 0 || parsed.year == cycleYear)) {
                return LocalDate.of(parsed.year, parsed.monthValue, 6).format(DISPLAY_FMT)
            }
        }
        return formatted
    }

    @JvmStatic
    fun isTransactionInCycle(
        txYear: Int,
        txMonth: Int,
        formattedDate: String?,
        cycleYear: Int,
        cycleMonth: Int
    ): Boolean {
        if (txYear > 0 && txMonth > 0) {
            return txYear == cycleYear && txMonth == cycleMonth
        }
        val parsed = parseFlexibleDate(formattedDate) ?: return false
        val (y, m) = cycleForDate(parsed)
        return y == cycleYear && m == cycleMonth
    }

    @JvmStatic
    fun cycleLengthDays(cycleYear: Int, cycleMonth: Int): Int {
        return try {
            YearMonth.of(cycleYear, cycleMonth).lengthOfMonth()
        } catch (_: Exception) {
            30
        }
    }

    @JvmStatic
    fun isExpenseType(type: String?): Boolean = type != null && type.trim().equals("Expense", ignoreCase = true)

    @JvmStatic
    fun creditCardDueAmount(creditCardLoanOutstanding: Double, creditCardPaymentBalance: Double): Double {
        return maxOf(0.0, abs(creditCardLoanOutstanding) - creditCardPaymentBalance)
    }

    @JvmStatic
    fun calculateGoalBalance(
        contributionJson: String?,
        accountBalances: Map<String, Double>,
        holdingsBySavingsType: Map<String, Double>,
        manualCurrent: Double
    ): Double {
        if (contributionJson.isNullOrBlank() || contributionJson.trim() == "{}") {
            return manualCurrent
        }
        return try {
            val obj = JsonParser.parseString(contributionJson).asJsonObject
            var total = 0.0
            var matchedAnyRule = false

            if (obj.has("accounts") && obj.get("accounts").isJsonObject) {
                matchedAnyRule = true
                for ((accName, pctEl) in obj.getAsJsonObject("accounts").entrySet()) {
                    val pct = pctEl.asDouble
                    val bal = accountBalances.entries.firstOrNull {
                        it.key.equals(accName, ignoreCase = true)
                    }?.value ?: 0.0
                    total += bal * pct
                }
            }

            val mfKey = when {
                obj.has("mutual_funds") -> "mutual_funds"
                obj.has("mutualFunds") -> "mutualFunds"
                else -> null
            }
            if (mfKey != null && obj.get(mfKey).isJsonArray) {
                matchedAnyRule = true
                for (el in obj.getAsJsonArray(mfKey)) {
                    val rule = el.asJsonObject
                    val valName = rule.get("value")?.asString ?: continue
                    val pct = rule.get("percentage")?.asDouble ?: 0.0
                    val mfVal = holdingsBySavingsType.entries
                        .filter { it.key.equals(valName, ignoreCase = true) }
                        .sumOf { it.value }
                    total += mfVal * pct
                }
            }

            if (matchedAnyRule) total else manualCurrent
        } catch (_: Exception) {
            manualCurrent
        }
    }

    /**
     * Validates and resolves (debitVal, creditVal) for Expense, Income, or Do not Consider.
     */
    @JvmStatic
    fun resolveTransactionAmounts(
        type: String,
        debitText: String,
        creditText: String
    ): Pair<Double, Double> {
        fun parseNonNegative(raw: String, fieldName: String): Double {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return 0.0
            val v = trimmed.toDoubleOrNull()
                ?: throw IllegalArgumentException("Invalid $fieldName amount.")
            if (v < 0) throw IllegalArgumentException("$fieldName amount cannot be negative.")
            return v
        }

        val normalized = type.trim()
        return when {
            normalized.equals("Expense", ignoreCase = true) -> {
                val debitVal = parseNonNegative(debitText, "debit")
                if (debitVal <= 0.0) throw IllegalArgumentException("Please enter a valid positive debit amount.")
                debitVal to 0.0
            }
            normalized.equals("Income", ignoreCase = true) -> {
                val creditVal = parseNonNegative(creditText, "credit")
                if (creditVal <= 0.0) throw IllegalArgumentException("Please enter a valid positive credit amount.")
                0.0 to creditVal
            }
            else -> {
                val debitVal = parseNonNegative(debitText, "debit")
                val creditVal = parseNonNegative(creditText, "credit")
                if (debitVal <= 0.0 && creditVal <= 0.0) {
                    throw IllegalArgumentException("Please enter a positive debit amount, credit amount, or both.")
                }
                debitVal to creditVal
            }
        }
    }

    private val BUILTIN_KEYWORD_CATEGORIES = listOf(
        listOf("swiggy", "zomato", "restaurant", "cafe", "coffee", "dinner", "lunch", "breakfast", "biryani", "pizza") to "Food",
        listOf("blinkit", "zepto", "bigbasket", "dmart", "instamart", "grocery", "groceries", "milk", "vegetable") to "Groceries",
        listOf("uber", "ola", "rapido", "metro", "petrol", "diesel", "fuel", "irctc", "flight", "cab", "auto") to "Transit",
        listOf("sip", "mutual fund", "kuvera", "groww", "zerodha", "mfcentral", "folio", "nippon", "hdfc mid") to "Mutual Fund",
        listOf("electricity", "bescom", "wifi", "broadband", "airtel", "jio", "recharge", "gas", "water bill") to "Utilities",
        listOf("salary", "payroll", "bonus", "stipend") to "Salary",
        listOf("amazon", "flipkart", "myntra", "shopping", "ajio") to "Shopping",
        listOf("lic", "tata aia", "insurance", "premium", "health policy") to "Insurance"
    )

    /**
     * Suggests a matching sub-category from available options using historical notes first,
     * followed by curated keyword heuristics. Returns null if no confident match is found.
     */
    @JvmStatic
    fun suggestSubCategory(
        notesOrText: String?,
        availableSubCategories: List<String>,
        historicalNotesToSubCat: Map<String, String> = emptyMap()
    ): String? {
        val q = notesOrText?.trim()?.lowercase(Locale.ROOT) ?: ""
        if (q.length < 2 || availableSubCategories.isEmpty()) return null

        // 1. Check historical transaction notes for a strong keyword/substring match
        val counts = mutableMapOf<String, Int>()
        for ((histNote, histSubCat) in historicalNotesToSubCat) {
            val n = histNote.trim().lowercase(Locale.ROOT)
            if (n.isNotEmpty() && histSubCat.isNotBlank() && (n.contains(q) || q.contains(n))) {
                counts[histSubCat.trim()] = (counts[histSubCat.trim()] ?: 0) + 1
            }
        }
        if (counts.isNotEmpty()) {
            val best = counts.maxByOrNull { it.value }?.key
            val matchedOption = availableSubCategories.firstOrNull { it.equals(best, ignoreCase = true) }
            if (matchedOption != null) return matchedOption
        }

        // 2. Fallback to curated keyword map matched against user's available sub-categories
        for ((keywords, targetCategory) in BUILTIN_KEYWORD_CATEGORIES) {
            if (keywords.any { q.contains(it) }) {
                val matched = availableSubCategories.firstOrNull {
                    it.equals(targetCategory, ignoreCase = true) ||
                        it.contains(targetCategory, ignoreCase = true)
                }
                if (matched != null) return matched
            }
        }
        return null
    }
}
