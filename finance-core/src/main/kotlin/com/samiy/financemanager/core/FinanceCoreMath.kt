package com.samiy.financemanager.core

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.text.NumberFormat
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
    const val DEFAULT_CYCLE_START_DAY: Int = 6
    private val IST_ZONE: ZoneId = ZoneId.of("Asia/Kolkata")
    private val DISPLAY_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US)

    @JvmStatic
    fun sanitizeCycleStartDay(day: Int): Int = if (day in 1..28) day else DEFAULT_CYCLE_START_DAY

    @JvmStatic
    fun ordinalDay(day: Int): String {
        val mod100 = day % 100
        val suffix = if (mod100 in 11..13) "th" else when (day % 10) {
            1 -> "st"
            2 -> "nd"
            3 -> "rd"
            else -> "th"
        }
        return "$day$suffix"
    }

    @JvmStatic
    @JvmOverloads
    fun formatCycleWindowLabel(cycleStartDay: Int = DEFAULT_CYCLE_START_DAY): String {
        val d = sanitizeCycleStartDay(cycleStartDay)
        return if (d == 1) "1st-to-end of month" else "${ordinalDay(d)}-to-${ordinalDay(d - 1)}"
    }

    @JvmStatic
    fun currentIstDate(): LocalDate = LocalDate.now(IST_ZONE)

    @JvmStatic
    fun todayIstString(): String = currentIstDate().format(DISPLAY_FMT)

    /**
     * Resolves `(cycleYear, cycleMonth)` for a calendar date given `cycleStartDay` (`1..28`, default `6`).
     */
    @JvmStatic
    @JvmOverloads
    fun cycleForDate(date: LocalDate, cycleStartDay: Int = DEFAULT_CYCLE_START_DAY): Pair<Int, Int> {
        val start = sanitizeCycleStartDay(cycleStartDay)
        return if (date.dayOfMonth < start) {
            val prev = date.minusMonths(1)
            prev.year to prev.monthValue
        } else {
            date.year to date.monthValue
        }
    }

    @JvmStatic
    @JvmOverloads
    fun cycleBounds(
        cycleYear: Int,
        cycleMonth: Int,
        cycleStartDay: Int = DEFAULT_CYCLE_START_DAY
    ): Pair<LocalDate, LocalDate> {
        val y = cycleYear.coerceAtLeast(1901)
        val m = cycleMonth.coerceIn(1, 12)
        val startDay = sanitizeCycleStartDay(cycleStartDay)
        val start = LocalDate.of(y, m, startDay)
        val end = if (startDay == 1) {
            YearMonth.of(y, m).atEndOfMonth()
        } else {
            val next = YearMonth.of(y, m).plusMonths(1)
            LocalDate.of(next.year, next.monthValue, startDay - 1)
        }
        return start to end
    }

    @JvmStatic
    @JvmOverloads
    fun currentIstCycleYear(cycleStartDay: Int = DEFAULT_CYCLE_START_DAY): Int =
        cycleForDate(currentIstDate(), cycleStartDay).first

    @JvmStatic
    @JvmOverloads
    fun currentIstCycleMonth(cycleStartDay: Int = DEFAULT_CYCLE_START_DAY): Int =
        cycleForDate(currentIstDate(), cycleStartDay).second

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
    @JvmOverloads
    fun correctCycleDate(
        rawDate: String?,
        cycleYear: Int,
        cycleMonth: Int,
        cycleStartDay: Int = DEFAULT_CYCLE_START_DAY
    ): String {
        val formatted = formatDisplayDate(rawDate)
        val start = sanitizeCycleStartDay(cycleStartDay)
        if (start > 1 && cycleMonth > 0 && formatted.contains("/")) {
            val parsed = parseFlexibleDate(formatted)
            if (parsed != null && parsed.dayOfMonth == (start - 1) && parsed.monthValue == cycleMonth && (cycleYear == 0 || parsed.year == cycleYear)) {
                return LocalDate.of(parsed.year, parsed.monthValue, start).format(DISPLAY_FMT)
            }
        }
        return formatted
    }

    @JvmStatic
    @JvmOverloads
    fun isTransactionInCycle(
        txYear: Int,
        txMonth: Int,
        formattedDate: String?,
        cycleYear: Int,
        cycleMonth: Int,
        cycleStartDay: Int = DEFAULT_CYCLE_START_DAY
    ): Boolean {
        val safeDay = sanitizeCycleStartDay(cycleStartDay)
        if (safeDay == DEFAULT_CYCLE_START_DAY && txYear > 0 && txMonth > 0) {
            return txYear == cycleYear && txMonth == cycleMonth
        }
        val parsed = parseFlexibleDate(formattedDate)
        if (parsed != null) {
            val (y, m) = cycleForDate(parsed, safeDay)
            return y == cycleYear && m == cycleMonth
        }
        return txYear > 0 && txMonth > 0 && txYear == cycleYear && txMonth == cycleMonth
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
    fun resolveEffectiveTransactionAmount(
        net: Double,
        credit: Double,
        debit: Double,
        debitWithoutSign: Double
    ): Double = when {
        net != 0.0 -> net
        credit > 0 -> credit
        debit != 0.0 -> debit
        debitWithoutSign > 0 -> -debitWithoutSign
        else -> 0.0
    }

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
            val obj = FinanceCoreJson.parseObjectOrNull(contributionJson) ?: return manualCurrent
            var total = 0.0
            var matchedAnyRule = false

            val accountsObj = FinanceCoreJson.obj(obj, "accounts")
            if (accountsObj != null) {
                matchedAnyRule = true
                for ((accName, pctEl) in accountsObj) {
                    val pct = (pctEl as? JsonPrimitive)?.contentOrNull?.trim()?.toDoubleOrNull() ?: 0.0
                    val bal = accountBalances.entries.firstOrNull {
                        it.key.equals(accName, ignoreCase = true)
                    }?.value ?: 0.0
                    total += bal * pct
                }
            }

            val mfArr = FinanceCoreJson.arr(obj, "mutual_funds") ?: FinanceCoreJson.arr(obj, "mutualFunds")
            if (mfArr != null) {
                matchedAnyRule = true
                for (el in mfArr) {
                    val rule = el as? JsonObject ?: continue
                    val valName = FinanceCoreJson.str(rule, "value").takeIf { it.isNotEmpty() } ?: continue
                    val pct = FinanceCoreJson.num(rule, "percentage", 0.0)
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
     * Evaluates either a plain number or arithmetic expression with brackets and percentages
     * (`450+120`, `1800/2`, `(400+200)/3`, `1000+18%`, `1000-20%`, `500*12%`, `2(100+50)`).
     * Returns null when malformed or dividing by zero.
     */
    @JvmStatic
    fun evaluateAmountExpression(raw: String): Double? {
        val cleaned = raw.trim()
            .replace(",", "")
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .filterNot { it.isWhitespace() }
        if (cleaned.isEmpty()) return null
        cleaned.toDoubleOrNull()?.let {
            return if (it.isFinite()) kotlin.math.round(it * 10_000.0) / 10_000.0 else null
        }

        var pos = 0
        // Define mutually recursive functions via local object to avoid Kotlin forward-ref restrictions
        val result = object {
            fun expr(): Pair<Double, Boolean>? {
                var leftPair = term() ?: return null
                var left = leftPair.first
                while (pos < cleaned.length) {
                    val op = cleaned[pos]
                    if (op != '+' && op != '-') break
                    pos++
                    val rightPair = term() ?: return null
                    val right = rightPair.first
                    left = if (rightPair.second) {
                        if (op == '+') left + (left * right) else left - (left * right)
                    } else {
                        if (op == '+') left + right else left - right
                    }
                }
                return left to false
            }

            fun term(): Pair<Double, Boolean>? {
                var leftPair = factor() ?: return null
                var left = leftPair.first
                var isPct = leftPair.second
                while (pos < cleaned.length) {
                    val ch = cleaned[pos]
                    val implicitMul = ch == '('
                    if (ch != '*' && ch != '/' && !implicitMul) break
                    val op = if (implicitMul) '*' else { pos++; ch }
                    val rightPair = factor() ?: return null
                    val right = rightPair.first
                    if (op == '/') {
                        if (kotlin.math.abs(right) < 1e-9) return null
                        left /= right
                    } else {
                        left *= right
                    }
                    isPct = false
                }
                return left to isPct
            }

            fun factor(): Pair<Double, Boolean>? {
                if (pos >= cleaned.length) return null
                if (cleaned[pos] == '+') { pos++; return factor() }
                if (cleaned[pos] == '-') { pos++; return factor()?.let { -it.first to it.second } }

                var value: Double
                if (cleaned[pos] == '(') {
                    pos++
                    val inner = expr() ?: return null
                    if (pos >= cleaned.length || cleaned[pos] != ')') return null
                    pos++
                    value = inner.first
                } else {
                    val start = pos
                    var dotSeen = false
                    while (pos < cleaned.length) {
                        val ch = cleaned[pos]
                        if (ch.isDigit()) { pos++; continue }
                        if (ch == '.' && !dotSeen) { dotSeen = true; pos++; continue }
                        break
                    }
                    if (pos == start) return null
                    value = cleaned.substring(start, pos).toDoubleOrNull() ?: return null
                }

                var isPct = false
                while (pos < cleaned.length && cleaned[pos] == '%') {
                    pos++
                    value /= 100.0
                    isPct = true
                }
                return value to isPct
            }
        }.expr()?.first ?: return null
        if (pos != cleaned.length || !result.isFinite()) return null
        return kotlin.math.round(result * 10_000.0) / 10_000.0
    }

    /**
     * Validates and resolves (debitVal, creditVal) for Expense, Income, or Do not Consider.
     * Ledger amounts are always rounded to up to 2 decimal places while preserving negative Expense allowance.
     */
    @JvmStatic
    fun resolveTransactionAmounts(
        type: String,
        debitText: String,
        creditText: String
    ): Pair<Double, Double> {
        fun parse(raw: String, fieldName: String, negativeCheckShouldBeDone: Boolean): Double {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return 0.0
            val evaluated = evaluateAmountExpression(trimmed)
                ?: throw IllegalArgumentException("Invalid $fieldName amount.")
            val rounded = kotlin.math.round(evaluated * 100.0) / 100.0
            if (rounded < 0 && negativeCheckShouldBeDone) throw IllegalArgumentException("$fieldName amount cannot be negative.")
            return rounded
        }

        val normalized = type.trim()
        return when {
            normalized.equals("Expense", ignoreCase = true) -> {
                val debitVal = parse(debitText, "debit", false)
                if (debitVal == 0.0) throw IllegalArgumentException("Please enter a valid positive debit amount.")
                debitVal to 0.0
            }
            normalized.equals("Income", ignoreCase = true) -> {
                val creditVal = parse(creditText, "credit", true)
                if (creditVal <= 0.0) throw IllegalArgumentException("Please enter a valid positive credit amount.")
                0.0 to creditVal
            }
            else -> {
                val debitVal = parse(debitText, "debit", true)
                val creditVal = parse(creditText, "credit", true)
                if (debitVal <= 0.0 && creditVal <= 0.0) {
                    throw IllegalArgumentException("Please enter a positive debit amount, credit amount, or both.")
                }
                debitVal to creditVal
            }
        }
    }

    /**
     * Computes (debitVal, creditVal) for a user-selected [type] (`Expense`, `Income`, or `Do not Consider`)
     * so applying the transaction moves [currentBalance] to the evaluated [targetText] expression
     * (negative targets allowed, ledger values rounded to 2 decimals, preserving Expense negative allowance).
     */
    @JvmStatic
    fun resolveTargetBalanceForType(
        type: String,
        targetText: String,
        currentBalance: Double
    ): Pair<Double, Double> {
        val trimmed = targetText.trim()
        if (trimmed.isEmpty()) throw IllegalArgumentException("Please enter a target balance.")
        val evaluated = evaluateAmountExpression(trimmed)
            ?: throw IllegalArgumentException("Invalid target balance.")
        val targetVal = kotlin.math.round(evaluated * 100.0) / 100.0
        val currentRounded = kotlin.math.round(currentBalance * 100.0) / 100.0
        val delta = kotlin.math.round((targetVal - currentRounded) * 100.0) / 100.0
        if (kotlin.math.abs(delta) < 0.005) {
            throw IllegalArgumentException("Target balance already matches current balance.")
        }
        val normalized = type.trim()
        return when {
            normalized.equals("Expense", ignoreCase = true) -> {
                val debitVal = kotlin.math.round((-delta) * 100.0) / 100.0
                debitVal to 0.0
            }
            normalized.equals("Income", ignoreCase = true) -> {
                if (delta < 0.0) {
                    throw IllegalArgumentException("Target is below current balance; Income cannot be negative. Select Expense or Transfer / DNC to deduct.")
                }
                0.0 to delta
            }
            else -> {
                if (delta < 0.0) kotlin.math.abs(delta) to 0.0 else 0.0 to delta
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

    @JvmStatic
    fun formatInrCompact(amount: Double): String {
        val nf = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
        val neg = amount < -0.004
        val raw = nf.format(abs(amount))
            .replace("INR", "₹")
            .replace("\u00A0", "")
            .trim()
            .replace(Regex("\\.00$"), "")
        return if (neg) "-$raw" else raw
    }

    const val MASKED_CURRENCY = "₹ ••••••"

    @JvmStatic
    fun maskCurrency(formattedText: String, privacyEnabled: Boolean): String =
        if (privacyEnabled) MASKED_CURRENCY else formattedText

    @JvmStatic
    fun formatUnitsCompact(units: Double): String {
        if (abs(units) < 0.0001) return ""
        val formatted = String.format(Locale.US, "%.2f", units).trimEnd('0').trimEnd('.')
        return "${formatted}u"
    }

    @JvmStatic
    fun formatBankAccountLabel(name: String?, balance: Double): String =
        "${name?.trim().orEmpty()} • ${formatInrCompact(balance)}"

    @JvmStatic
    fun formatCreditCardLabel(cardName: String?, billed: Double, unbilled: Double): String =
        "${cardName?.trim().orEmpty()} • Billed: ${formatInrCompact(billed)} • Unbilled: ${formatInrCompact(unbilled)}"

    @JvmStatic
    fun formatHoldingLabel(schemeName: String?, units: Double, currentValue: Double, lastNav: Double): String {
        val clean = schemeName?.trim().orEmpty()
        if (abs(units) > 0.0001 || abs(currentValue) > 0.01) {
            val u = formatUnitsCompact(units).ifEmpty { "0u" }
            return "$clean • $u • ${formatInrCompact(currentValue)}"
        }
        if (lastNav > 0) {
            return "$clean • NAV: ${formatInrCompact(lastNav)}"
        }
        return clean
    }

    data class MfHoldingDelta(
        val removeHolding: Boolean,
        val units: Double,
        val investedValue: Double,
        val avgBuyingNav: Double,
        val currentValue: Double,
        val returns: Double,
        val absReturn: Double
    )

    /**
     * Unified Mutual Fund holding delta calculation for Buy, Redeem, and Reversal
     * shared identically across Android and Windows optimistic updates.
     */
    @JvmStatic
    fun computeMfHoldingDelta(
        prevUnits: Double,
        prevInvested: Double,
        holdingNav: Double,
        holdingAvgNav: Double,
        holdingCurrentValue: Double,
        deltaUnits: Double,
        txCost: Double,
        txNav: Double,
        reverse: Boolean
    ): MfHoldingDelta {
        val newUnits = prevUnits + deltaUnits
        if (newUnits <= 0.0001) {
            return MfHoldingDelta(
                removeHolding = true,
                units = 0.0,
                investedValue = 0.0,
                avgBuyingNav = holdingAvgNav,
                currentValue = 0.0,
                returns = 0.0,
                absReturn = 0.0
            )
        }
        val newInvested = if (deltaUnits < 0) {
            if (!reverse) {
                val ratio = if (prevUnits > 0) (newUnits / prevUnits) else 1.0
                maxOf(0.0, prevInvested * ratio)
            } else {
                maxOf(0.0, prevInvested - txCost)
            }
        } else {
            if (!reverse) {
                if (prevUnits <= 0.0001 && txCost > 0) txCost else (prevInvested + txCost)
            } else {
                val restoreNav = if (holdingAvgNav > 0) holdingAvgNav else txNav
                prevInvested + abs(deltaUnits) * restoreNav
            }
        }
        val avgNav = if (newUnits > 0) (newInvested / newUnits) else (if (txNav > 0) txNav else holdingAvgNav)
        val unitPrice = if (holdingNav > 0) holdingNav else txNav
        val curVal = if (unitPrice > 0) (newUnits * unitPrice) else if (prevUnits > 0) holdingCurrentValue else newInvested
        val ret = curVal - newInvested
        val absRet = if (newInvested > 0) (ret / newInvested) * 100.0 else 0.0
        return MfHoldingDelta(
            removeHolding = false,
            units = newUnits,
            investedValue = newInvested,
            avgBuyingNav = avgNav,
            currentValue = curVal,
            returns = ret,
            absReturn = absRet
        )
    }

    @JvmStatic
    @JvmOverloads
    fun computeCycleDaysLeft(
        cycleYear: Int,
        cycleMonth: Int,
        today: LocalDate = currentIstDate(),
        cycleStartDay: Int = DEFAULT_CYCLE_START_DAY
    ): Int {
        if (cycleYear <= 0 || cycleMonth !in 1..12) return 0
        val (_, cycleEnd) = cycleBounds(cycleYear, cycleMonth, cycleStartDay)
        val between = java.time.temporal.ChronoUnit.DAYS.between(today, cycleEnd) + 1L
        return between.coerceIn(0L, 35L).toInt()
    }

    /**
     * Parses localized INR/signed/percentage cell text (e.g. "+₹1,23,456.78", "-42.5%") into a Double
     * for numeric column sorting. Returns null for dates, plain text, dashes, or privacy-masked cells ("₹ •••").
     */
    @JvmStatic
    fun parseSortableNumber(raw: String?): Double? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty() || text == "-" || text == "—" || text.contains('•')) return null
        val cleaned = text
            .replace("₹", "")
            .replace("INR", "", ignoreCase = true)
            .replace(",", "")
            .replace(" ", "")
            .removeSuffix("%")
        if (!Regex("^[+-]?\\d+(\\.\\d+)?$").matches(cleaned)) return null
        return cleaned.toDoubleOrNull()
    }

    /**
     * Parses standard ledger/policy date cells (dd/MM/yyyy, dd-MM-yyyy, yyyy-MM-dd) into epoch days
     * for chronological sorting. Returns null when the cell does not represent a calendar date.
     */
    @JvmStatic
    fun parseSortableDateEpoch(raw: String?): Long? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty() || text == "-" || text == "—") return null
        val dmy = Regex("^(\\d{1,2})[/-](\\d{1,2})[/-](\\d{4})").find(text)
        if (dmy != null) {
            val d = dmy.groupValues[1].toIntOrNull() ?: return null
            val m = dmy.groupValues[2].toIntOrNull() ?: return null
            val y = dmy.groupValues[3].toIntOrNull() ?: return null
            return runCatching { LocalDate.of(y, m, d).toEpochDay() }.getOrNull()
        }
        val ymd = Regex("^(\\d{4})-(\\d{1,2})-(\\d{1,2})").find(text)
        if (ymd != null) {
            val y = ymd.groupValues[1].toIntOrNull() ?: return null
            val m = ymd.groupValues[2].toIntOrNull() ?: return null
            val d = ymd.groupValues[3].toIntOrNull() ?: return null
            return runCatching { LocalDate.of(y, m, d).toEpochDay() }.getOrNull()
        }
        return null
    }

    /**
     * Tagged Credit Card selection is only valid when the selected Loan is "CREDIT CARD"
     * (case-insensitive); a CREDIT CARD loan transaction may still leave it blank.
     */
    @JvmStatic
    fun resolveTaggedCreditCard(loan: String?, taggedCard: String?): String {
        val isCreditCardLoan = loan?.trim().equals("CREDIT CARD", ignoreCase = true)
        return if (isCreditCardLoan) taggedCard?.trim().orEmpty() else ""
    }
}
