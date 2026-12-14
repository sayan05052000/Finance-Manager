package com.samiy.financemanager.core

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

enum class OfflineChatIntentKind {
    TRANSACTION_DRAFT,
    ANSWER,
    CLARIFICATION
}

enum class OfflineSourceKind {
    ACCOUNT,
    CREDIT_CARD,
    LOAN
}

data class OfflineSourceOption(
    val label: String,
    val account: String = "",
    val loan: String = "",
    val taggedCard: String = "",
    val kind: OfflineSourceKind
)

data class OfflineChatTxSummary(
    val formattedDate: String,
    val cycleYear: Int,
    val cycleMonth: Int,
    val type: String,
    val subCategory: String,
    val description: String,
    val effectiveAmount: Double,
    val account: String = "",
    val loans: String = "",
    val taggedCreditCard: String = ""
)

data class OfflineChatContext(
    val accountNames: List<String> = emptyList(),
    val loanNames: List<String> = emptyList(),
    val creditCardNames: List<String> = emptyList(),
    val subCategories: List<String> = emptyList(),
    val historicalNotesToSubCat: Map<String, String> = emptyMap(),
    val cycleStartDay: Int = FinanceCoreMath.DEFAULT_CYCLE_START_DAY,
    val referenceDate: LocalDate = FinanceCoreMath.currentIstDate(),
    val privacyMasked: Boolean = false,
    val estimatedNetWorth: Double = 0.0,
    val totalBankBalance: Double = 0.0,
    val creditCardDueAmount: Double = 0.0,
    val totalLoanDebt: Double = 0.0,
    val cycleLabel: String = "",
    val cycleBudget: Double = 0.0,
    val cycleSpend: Double = 0.0,
    val cycleRemainder: Double = 0.0,
    val canSpendPerDay: Double = 0.0,
    val daysLeft: Int = 0,
    val accountBalances: Map<String, Double> = emptyMap(),
    val cardDues: Map<String, Pair<Double, Double>> = emptyMap(),
    val currentCycleTransactions: List<OfflineChatTxSummary> = emptyList()
)

data class OfflineChatDraft(
    val date: String,
    val year: Int,
    val month: Int,
    val type: String,
    val subCategory: String,
    val description: String,
    val amount: Double,
    val credit: Double,
    val debitWithoutSign: Double,
    val debit: Double,
    val net: Double,
    val account: String = "",
    val loans: String = "",
    val taggedCreditCard: String = "",
    val isEffectingUnbilled: Boolean = true,
    val destinationAccount: String = "",
    val destinationLoans: String = "",
    val destinationTaggedCreditCard: String = "",
    val destinationIsEffectingUnbilled: Boolean = true
) {
    val hasSource: Boolean
        get() = account.isNotBlank() || loans.isNotBlank()

    val hasDestination: Boolean
        get() = destinationAccount.isNotBlank() || destinationLoans.isNotBlank()

    val sourceDisplay: String
        get() = when {
            loans.isNotBlank() && taggedCreditCard.isNotBlank() -> "$loans ($taggedCreditCard)"
            loans.isNotBlank() -> loans
            account.isNotBlank() -> account
            else -> "Not selected"
        }

    val destinationDisplay: String
        get() = when {
            destinationLoans.isNotBlank() && destinationTaggedCreditCard.isNotBlank() ->
                "$destinationLoans ($destinationTaggedCreditCard)"
            destinationLoans.isNotBlank() -> destinationLoans
            destinationAccount.isNotBlank() -> destinationAccount
            else -> ""
        }
}

data class OfflineChatReply(
    val kind: OfflineChatIntentKind,
    val message: String,
    val draft: OfflineChatDraft? = null,
    val suggestedSources: List<OfflineSourceOption> = emptyList()
)

/**
 * Pure on-device, zero-network assistant that parses natural-language transaction entries
 * and answers local snapshot questions strictly from in-memory data.
 */
object OfflineChatEngine {
    private val displayFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US)

    private val MONTH_MAP = mapOf(
        "jan" to 1, "january" to 1,
        "feb" to 2, "february" to 2,
        "mar" to 3, "march" to 3,
        "apr" to 4, "april" to 4,
        "may" to 5,
        "jun" to 6, "june" to 6,
        "jul" to 7, "july" to 7,
        "aug" to 8, "august" to 8,
        "sep" to 9, "sept" to 9, "september" to 9,
        "oct" to 10, "october" to 10,
        "nov" to 11, "november" to 11,
        "dec" to 12, "december" to 12
    )

    private val FILLER_TOKENS = setOf(
        "i", "me", "my", "spent", "spend", "paid", "pay", "bought", "buy", "purchased",
        "received", "receive", "got", "credited", "credit", "earned", "income",
        "transferred", "transfer", "moved", "move", "sent", "send", "added", "log", "add",
        "via", "from", "to", "in", "into", "on", "at", "for", "by", "using", "through",
        "with", "of", "the", "a", "an", "rs", "inr", "rupees", "rupee", "card", "bank",
        "account", "loan", "wallet", "billed", "unbilled", "statement", "bill", "split",
        "half", "expense", "today", "yesterday"
    )

    private val INCOME_KEYWORDS = listOf(
        "received", "credited", "income", "salary", "payroll", "bonus",
        "refund", "cashback", "dividend", "stipend", "reimbursed", "earned", "got paid"
    )

    private val TRANSFER_KEYWORDS = listOf(
        "transfer", "transferred", "moved", "move", "self transfer",
        "cc bill", "card bill", "credit card bill", "pay card", "paid card",
        "bill payment", "pay bill"
    )

    private val HELP_EXAMPLES =
        "Everything runs 100% offline on this device. Try:\n" +
            "• \"450 swiggy hdfc\"\n" +
            "• \"paid 1200 uber on amex yesterday\"\n" +
            "• \"split 1800/2 dinner with friends icici\"\n" +
            "• \"received 50000 salary in hdfc\"\n" +
            "• \"transfer 5k from hdfc to sbi\"\n" +
            "• \"How much spent on Food this cycle?\" or \"Credit card due?\""

    @JvmStatic
    fun buildSourceOptions(ctx: OfflineChatContext): List<OfflineSourceOption> {
        val ccLoanName = ctx.loanNames.firstOrNull { it.equals("CREDIT CARD", ignoreCase = true) } ?: "CREDIT CARD"
        val out = ArrayList<OfflineSourceOption>()
        ctx.accountNames.filter { it.isNotBlank() }.forEach { acc ->
            out.add(OfflineSourceOption(label = acc, account = acc, kind = OfflineSourceKind.ACCOUNT))
        }
        ctx.creditCardNames.filter { it.isNotBlank() }.forEach { card ->
            out.add(
                OfflineSourceOption(
                    label = "$card (Card)",
                    loan = ccLoanName,
                    taggedCard = card,
                    kind = OfflineSourceKind.CREDIT_CARD
                )
            )
        }
        ctx.loanNames.filter { it.isNotBlank() && !it.equals("CREDIT CARD", ignoreCase = true) }.forEach { ln ->
            out.add(OfflineSourceOption(label = ln, loan = ln, kind = OfflineSourceKind.LOAN))
        }
        return out
    }

    @JvmStatic
    fun parseAndRespond(rawMessage: String, ctx: OfflineChatContext): OfflineChatReply {
        val message = rawMessage.trim()
        if (message.isEmpty()) {
            return OfflineChatReply(
                kind = OfflineChatIntentKind.CLARIFICATION,
                message = "Type a transaction (e.g. \"450 swiggy hdfc\") or ask about your balances or cycle spend."
            )
        }

        val lower = message.lowercase(Locale.ROOT)
        if (lower == "help" || lower == "examples" || lower == "?") {
            return OfflineChatReply(kind = OfflineChatIntentKind.ANSWER, message = HELP_EXAMPLES)
        }

        // Check Q&A before attempting transaction parsing when the query looks informational
        val answer = tryAnswerOfflineQuery(message, lower, ctx)
        if (answer != null) {
            return OfflineChatReply(kind = OfflineChatIntentKind.ANSWER, message = answer)
        }

        val sources = buildSourceOptions(ctx)
        val dateResult = extractDate(message, ctx.referenceDate)
        val amountResult = extractAmount(dateResult.remainingText)
        if (amountResult == null || amountResult.amount <= 0.0) {
            return OfflineChatReply(
                kind = OfflineChatIntentKind.CLARIFICATION,
                message = "I couldn't find an amount in \"$message\". Try something like \"450 coffee hdfc\" or ask \"how much left in budget?\"."
            )
        }

        val cycleDay = FinanceCoreMath.sanitizeCycleStartDay(ctx.cycleStartDay)
        val (cycleYear, cycleMonth) = FinanceCoreMath.cycleForDate(dateResult.date, cycleDay)
        val formattedDate = dateResult.date.format(displayFmt)

        val cleanedForMatching = amountResult.remainingText
        val directionalSplit = splitTransferClauses(cleanedForMatching)

        var txType = classifyTransactionType(lower, directionalSplit, sources)

        var pickedSource: OfflineSourceOption? = null
        var pickedDest: OfflineSourceOption? = null

        if (directionalSplit != null) {
            pickedSource = matchEntity(directionalSplit.first, sources)
            pickedDest = matchEntity(directionalSplit.second, sources)
            if (pickedSource != null && pickedDest != null && txType == "Expense") {
                txType = "Do not Consider"
            }
        }

        val isCardBillIntent = lower.contains("card bill") ||
            lower.contains("cc bill") ||
            lower.contains("credit card bill") ||
            Regex("\\b(pay|paid)\\b.*\\b(bill|statement)\\b").containsMatchIn(lower)

        if (pickedSource == null && pickedDest == null) {
            val allMentioned = findAllMentionedEntities(cleanedForMatching, sources)
            if (txType == "Do not Consider" && allMentioned.size >= 2) {
                pickedSource = allMentioned[0]
                pickedDest = allMentioned[1]
            } else if (isCardBillIntent && allMentioned.isNotEmpty()) {
                val bankSrc = allMentioned.firstOrNull { it.kind == OfflineSourceKind.ACCOUNT }
                val cardDst = allMentioned.firstOrNull { it.kind == OfflineSourceKind.CREDIT_CARD }
                pickedSource = bankSrc ?: allMentioned.firstOrNull()
                pickedDest = cardDst ?: allMentioned.drop(1).firstOrNull()
                if (pickedDest == null) {
                    val paymentLoan = ctx.loanNames.firstOrNull { it.equals("PAYMENT", ignoreCase = true) }
                    if (paymentLoan != null) {
                        pickedDest = OfflineSourceOption(label = paymentLoan, loan = paymentLoan, kind = OfflineSourceKind.LOAN)
                    }
                }
            } else {
                pickedSource = allMentioned.firstOrNull()
            }
        }

        // Auto-select if user only has a single source configured
        val autoSingleSource = if (pickedSource == null && sources.size == 1 && txType != "Do not Consider") {
            sources.first()
        } else {
            pickedSource
        }

        val mentionsBilled = Regex("\\b(billed|statement)\\b").containsMatchIn(lower)
        val isEffectingUnbilled = when {
            isCardBillIntent -> false
            mentionsBilled -> false
            else -> true
        }
        val destEffectingUnbilled = when {
            isCardBillIntent -> false
            mentionsBilled -> false
            else -> true
        }

        val amt = amountResult.amount
        val (debitVal, creditVal) = when (txType) {
            "Income" -> 0.0 to amt
            "Do not Consider" -> amt to 0.0
            else -> amt to 0.0
        }
        val netVal = creditVal - debitVal

        val matchedEntityNames = buildList {
            autoSingleSource?.let {
                add(it.account)
                add(it.loan)
                add(it.taggedCard)
                add(it.label)
            }
            pickedDest?.let {
                add(it.account)
                add(it.loan)
                add(it.taggedCard)
                add(it.label)
            }
        }.filter { it.isNotBlank() }

        val rawDescription = extractDescription(cleanedForMatching, matchedEntityNames)
        val subCategory = resolveSubCategory(
            message = message,
            description = rawDescription,
            txType = txType,
            ctx = ctx
        )
        val finalDescription = rawDescription.ifBlank {
            when (txType) {
                "Do not Consider" -> if (isCardBillIntent) "Credit card bill payment" else "Account transfer"
                else -> subCategory
            }
        }

        val draft = OfflineChatDraft(
            date = formattedDate,
            year = cycleYear,
            month = cycleMonth,
            type = txType,
            subCategory = subCategory,
            description = finalDescription,
            amount = amt,
            credit = creditVal,
            debitWithoutSign = debitVal,
            debit = debitVal * -1.0,
            net = netVal,
            account = autoSingleSource?.account.orEmpty(),
            loans = autoSingleSource?.loan.orEmpty(),
            taggedCreditCard = autoSingleSource?.taggedCard.orEmpty(),
            isEffectingUnbilled = isEffectingUnbilled,
            destinationAccount = pickedDest?.account.orEmpty(),
            destinationLoans = pickedDest?.loan.orEmpty(),
            destinationTaggedCreditCard = pickedDest?.taggedCard.orEmpty(),
            destinationIsEffectingUnbilled = destEffectingUnbilled
        )

        val summary = buildDraftSummaryText(draft, sources.isNotEmpty())
        return OfflineChatReply(
            kind = OfflineChatIntentKind.TRANSACTION_DRAFT,
            message = summary,
            draft = draft,
            suggestedSources = if (!draft.hasSource) sources.take(8) else emptyList()
        )
    }

    private fun tryAnswerOfflineQuery(raw: String, lower: String, ctx: OfflineChatContext): String? {
        val hasQuestionShape = raw.contains('?') ||
            lower.startsWith("how much") ||
            lower.startsWith("what") ||
            lower.startsWith("which") ||
            lower.startsWith("check ") ||
            lower.startsWith("show ") ||
            lower.startsWith("tell ") ||
            lower.contains("how much spent") ||
            lower.contains("total spent") ||
            lower.contains("remaining budget") ||
            lower.contains("budget left")

        val hasTxActionVerb = Regex("\\b(spent|paid|pay|bought|buy|received|transfer|transferred|moved|credited|log|add)\\b")
            .containsMatchIn(lower)
        val hasAmountToken = extractAmount(extractDate(raw, ctx.referenceDate).remainingText) != null

        // Avoid hijacking transaction logs like "paid 450 balance for wifi"
        if (!hasQuestionShape && (hasTxActionVerb || hasAmountToken)) {
            return null
        }

        fun fmt(v: Double): String = if (ctx.privacyMasked) "₹••••" else FinanceCoreMath.formatInrCompact(v)

        // Category or merchant spend query in current cycle
        val spendTrigger = Regex("\\b(how much|spent|spend|total)\\b").containsMatchIn(lower)
        if (spendTrigger && (lower.contains("on ") || lower.contains("for ") || lower.contains("in "))) {
            val matchedSubCat = ctx.subCategories.firstOrNull { lower.contains(it.lowercase(Locale.ROOT)) }
            val queryKeyword = matchedSubCat ?: Regex("(?:on|for)\\s+([a-zA-Z0-9 &_-]{2,30})")
                .find(lower)?.groupValues?.getOrNull(1)
                ?.replace(Regex("\\b(this cycle|this month|today|yesterday)\\b"), "")
                ?.trim()

            if (!queryKeyword.isNullOrBlank() &&
                !queryKeyword.equals("budget", true) &&
                !queryKeyword.equals("cycle", true) &&
                !queryKeyword.equals("card", true)
            ) {
                val matching = ctx.currentCycleTransactions.filter { tx ->
                    tx.type.equals("Expense", ignoreCase = true) && (
                        (matchedSubCat != null && tx.subCategory.equals(matchedSubCat, ignoreCase = true)) ||
                            tx.subCategory.contains(queryKeyword, ignoreCase = true) ||
                            tx.description.contains(queryKeyword, ignoreCase = true)
                        )
                }
                val total = matching.sumOf { abs(it.effectiveAmount) }
                val cycleName = ctx.cycleLabel.ifBlank { "this cycle" }
                return if (matching.isEmpty()) {
                    "No expenses matching \"$queryKeyword\" recorded in $cycleName."
                } else {
                    "You spent ${fmt(total)} across ${matching.size} transaction${if (matching.size == 1) "" else "s"} matching \"$queryKeyword\" in $cycleName."
                }
            }
        }

        if (lower.contains("card") || lower.contains("cc due")) {
            val sb = StringBuilder("Total Credit Card Due: ${fmt(ctx.creditCardDueAmount)}")
            if (ctx.cardDues.isNotEmpty()) {
                ctx.cardDues.entries.take(5).forEach { (name, pair) ->
                    sb.append("\n• $name — Billed: ${fmt(pair.first)}, Unbilled: ${fmt(pair.second)}")
                }
            }
            return sb.toString()
        }

        if (lower.contains("budget") || lower.contains("cycle") || lower.contains("can spend") || lower.contains("left")) {
            val label = ctx.cycleLabel.ifBlank { "Active Cycle" }
            return "$label Summary:\n" +
                "• Spent: ${fmt(ctx.cycleSpend)} / ${fmt(ctx.cycleBudget)}\n" +
                "• Remaining: ${fmt(ctx.cycleRemainder)} (${ctx.daysLeft}d left)\n" +
                "• Daily limit: ${fmt(ctx.canSpendPerDay)}/day"
        }

        if (lower.contains("net worth") || lower.contains("worth") || lower.contains("debt") || lower.contains("loan")) {
            return "Overview Snapshot:\n" +
                "• Net Worth: ${fmt(ctx.estimatedNetWorth)}\n" +
                "• Total Bank Balance: ${fmt(ctx.totalBankBalance)}\n" +
                "• Credit Card Due: ${fmt(ctx.creditCardDueAmount)}\n" +
                "• Loan Debt: ${fmt(ctx.totalLoanDebt)}"
        }

        val askedAccount = ctx.accountNames.firstOrNull { lower.contains(it.lowercase(Locale.ROOT)) }
        if (askedAccount != null) {
            val bal = ctx.accountBalances[askedAccount]
            if (bal != null) {
                return "$askedAccount current balance: ${fmt(bal)}"
            }
        }

        if (lower.contains("balance") || lower.contains("bank")) {
            if (ctx.accountBalances.isEmpty()) {
                return "Total Bank Balance: ${fmt(ctx.totalBankBalance)}"
            }
            val sb = StringBuilder("Total Bank Balance: ${fmt(ctx.totalBankBalance)}")
            ctx.accountBalances.entries.take(6).forEach { (acc, bal) ->
                sb.append("\n• $acc: ${fmt(bal)}")
            }
            return sb.toString()
        }

        return null
    }

    private data class ExtractedDate(val date: LocalDate, val remainingText: String)
    private data class ExtractedAmount(val amount: Double, val remainingText: String)

    private fun extractDate(message: String, ref: LocalDate): ExtractedDate {
        // Explicit yyyy-MM-dd
        Regex("\\b(\\d{4})-(\\d{1,2})-(\\d{1,2})\\b").find(message)?.let { m ->
            val parsed = runCatching {
                LocalDate.of(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
            }.getOrNull()
            if (parsed != null) return ExtractedDate(parsed, message.removeRange(m.range).cleanSpaces())
        }

        // dd/MM/yyyy or dd-MM-yyyy
        Regex("\\b(\\d{1,2})[/-](\\d{1,2})[/-](\\d{2,4})\\b").find(message)?.let { m ->
            val rawYear = m.groupValues[3].toInt()
            val y = if (rawYear < 100) 2000 + rawYear else rawYear
            val parsed = runCatching { LocalDate.of(y, m.groupValues[2].toInt(), m.groupValues[1].toInt()) }.getOrNull()
            if (parsed != null) return ExtractedDate(parsed, message.removeRange(m.range).cleanSpaces())
        }

        // dd/MM or dd-MM (no year)
        Regex("\\b(\\d{1,2})[/-](\\d{1,2})\\b").find(message)?.let { m ->
            val day = m.groupValues[1].toInt()
            val mon = m.groupValues[2].toInt()
            val parsed = resolveYearlessDate(day, mon, ref)
            if (parsed != null) return ExtractedDate(parsed, message.removeRange(m.range).cleanSpaces())
        }

        // "14 dec" or "14 december 2026"
        Regex("(?i)\\b(\\d{1,2})(?:st|nd|rd|th)?\\s+([a-z]{3,9})(?:\\s+(\\d{4}))?\\b").find(message)?.let { m ->
            val mon = MONTH_MAP[m.groupValues[2].lowercase(Locale.ROOT)]
            if (mon != null) {
                val day = m.groupValues[1].toInt()
                val explicitYear = m.groupValues[3].toIntOrNull()
                val parsed = if (explicitYear != null) {
                    runCatching { LocalDate.of(explicitYear, mon, day) }.getOrNull()
                } else {
                    resolveYearlessDate(day, mon, ref)
                }
                if (parsed != null) return ExtractedDate(parsed, message.removeRange(m.range).cleanSpaces())
            }
        }

        // "dec 14"
        Regex("(?i)\\b([a-z]{3,9})\\s+(\\d{1,2})(?:st|nd|rd|th)?(?:,?\\s+(\\d{4}))?\\b").find(message)?.let { m ->
            val mon = MONTH_MAP[m.groupValues[1].lowercase(Locale.ROOT)]
            if (mon != null) {
                val day = m.groupValues[2].toInt()
                val explicitYear = m.groupValues[3].toIntOrNull()
                val parsed = if (explicitYear != null) {
                    runCatching { LocalDate.of(explicitYear, mon, day) }.getOrNull()
                } else {
                    resolveYearlessDate(day, mon, ref)
                }
                if (parsed != null) return ExtractedDate(parsed, message.removeRange(m.range).cleanSpaces())
            }
        }

        // Relative keywords
        val dayBefore = Regex("(?i)\\bday\\s+before\\s+yesterday\\b").find(message)
        if (dayBefore != null) {
            return ExtractedDate(ref.minusDays(2), message.removeRange(dayBefore.range).cleanSpaces())
        }
        val yest = Regex("(?i)\\byesterday\\b").find(message)
        if (yest != null) {
            return ExtractedDate(ref.minusDays(1), message.removeRange(yest.range).cleanSpaces())
        }
        val tod = Regex("(?i)\\btoday\\b").find(message)
        if (tod != null) {
            return ExtractedDate(ref, message.removeRange(tod.range).cleanSpaces())
        }

        return ExtractedDate(ref, message)
    }

    private fun resolveYearlessDate(day: Int, month: Int, ref: LocalDate): LocalDate? {
        val candidate = runCatching { LocalDate.of(ref.year, month, day) }.getOrNull() ?: return null
        return if (candidate.isAfter(ref.plusDays(7))) {
            runCatching { LocalDate.of(ref.year - 1, month, day) }.getOrNull() ?: candidate
        } else {
            candidate
        }
    }

    private fun extractAmount(text: String): ExtractedAmount? {
        // 1. Half of X
        Regex("(?i)\\bhalf\\s+of\\s+(?:₹|rs\\.?|inr)?\\s*(\\d[\\d,]*(?:\\.\\d+)?)\\b").find(text)?.let { m ->
            val v = m.groupValues[1].replace(",", "").toDoubleOrNull()?.div(2.0)
            if (v != null && v > 0.0) return ExtractedAmount(roundCurrency(v), text.removeRange(m.range).cleanSpaces())
        }

        // 2. Division split: 1800 / 2
        Regex("(?i)(?:₹|rs\\.?|inr)?\\s*(\\d[\\d,]*(?:\\.\\d+)?)\\s*/\\s*(\\d+(?:\\.\\d+)?)").find(text)?.let { m ->
            val num = m.groupValues[1].replace(",", "").toDoubleOrNull()
            val den = m.groupValues[2].toDoubleOrNull()
            if (num != null && den != null && den > 0.0) {
                return ExtractedAmount(roundCurrency(num / den), text.removeRange(m.range).cleanSpaces())
            }
        }

        // 3. Sum: 400 + 150
        Regex("(?i)(?:₹|rs\\.?|inr)?\\s*(\\d[\\d,]*(?:\\.\\d+)?)\\s*\\+\\s*(\\d[\\d,]*(?:\\.\\d+)?)").find(text)?.let { m ->
            val a = m.groupValues[1].replace(",", "").toDoubleOrNull()
            val b = m.groupValues[2].replace(",", "").toDoubleOrNull()
            if (a != null && b != null) {
                return ExtractedAmount(roundCurrency(a + b), text.removeRange(m.range).cleanSpaces())
            }
        }

        // 4. Single number with optional ₹/Rs and k/l/lakh suffix
        Regex("(?i)(?:₹|rs\\.?|inr)?\\s*(\\d[\\d,]*(?:\\.\\d+)?)\\s*(k|lakhs?|l)?\\b").find(text)?.let { m ->
            val base = m.groupValues[1].replace(",", "").toDoubleOrNull() ?: return@let
            val mult = when (m.groupValues[2].lowercase(Locale.ROOT)) {
                "k" -> 1_000.0
                "l", "lakh", "lakhs" -> 100_000.0
                else -> 1.0
            }
            return ExtractedAmount(roundCurrency(base * mult), text.removeRange(m.range).cleanSpaces())
        }

        return null
    }

    private fun splitTransferClauses(text: String): Pair<String, String>? {
        val arrowIdx = text.indexOf("->")
        if (arrowIdx > 0) {
            return text.substring(0, arrowIdx).trim() to text.substring(arrowIdx + 2).trim()
        }
        val toMatch = Regex("(?i)\\bfrom\\s+(.+?)\\s+to\\s+(.+)$").find(text)
        if (toMatch != null) {
            return toMatch.groupValues[1].trim() to toMatch.groupValues[2].trim()
        }
        val shortTo = Regex("(?i)^(.+?)\\s+to\\s+(.+)$").find(text)
        if (shortTo != null) {
            return shortTo.groupValues[1].trim() to shortTo.groupValues[2].trim()
        }
        return null
    }

    private fun classifyTransactionType(
        lower: String,
        directionalSplit: Pair<String, String>?,
        sources: List<OfflineSourceOption>
    ): String {
        if (TRANSFER_KEYWORDS.any { lower.contains(it) }) return "Do not Consider"
        if (directionalSplit != null) {
            val left = matchEntity(directionalSplit.first, sources)
            val right = matchEntity(directionalSplit.second, sources)
            if (left != null && right != null) return "Do not Consider"
        }
        if (INCOME_KEYWORDS.any { lower.contains(it) }) return "Income"
        return "Expense"
    }

    private fun matchEntity(clause: String, sources: List<OfflineSourceOption>): OfflineSourceOption? =
        findAllMentionedEntities(clause, sources).firstOrNull()

    private fun findAllMentionedEntities(text: String, sources: List<OfflineSourceOption>): List<OfflineSourceOption> {
        val lower = text.lowercase(Locale.ROOT)
        data class Hit(val range: IntRange, val matchLen: Int, val option: OfflineSourceOption)

        val hits = ArrayList<Hit>()
        for (opt in sources) {
            val candidates = when (opt.kind) {
                OfflineSourceKind.CREDIT_CARD -> listOf(opt.taggedCard, "${opt.taggedCard} card", "${opt.taggedCard} cc")
                OfflineSourceKind.ACCOUNT -> listOf(opt.account, "${opt.account} bank")
                OfflineSourceKind.LOAN -> listOf(opt.loan)
            }.filter { it.isNotBlank() }.distinct()

            var bestHit: Hit? = null
            for (cand in candidates) {
                val needle = cand.lowercase(Locale.ROOT).trim()
                if (needle.length < 2) continue
                val regex = Regex("(?i)\\b${Regex.escape(needle)}\\b")
                val m = regex.find(lower) ?: continue
                val h = Hit(m.range, needle.length, opt)
                if (bestHit == null || h.matchLen > bestHit.matchLen) {
                    bestHit = h
                }
            }
            if (bestHit != null) hits.add(bestHit)
        }

        // Prefer longer matches when overlapping, then order chronologically by position in text
        val accepted = ArrayList<Hit>()
        for (h in hits.sortedWith(compareByDescending<Hit> { it.matchLen }.thenBy { it.range.first })) {
            val overlaps = accepted.any { it.range.first <= h.range.last && h.range.first <= it.range.last }
            if (!overlaps) accepted.add(h)
        }

        return accepted.sortedBy { it.range.first }
            .map { it.option }
            .distinctBy { Triple(it.account, it.loan, it.taggedCard) }
    }

    private fun extractDescription(text: String, matchedEntityNames: List<String>): String {
        var stripped = text
        matchedEntityNames.sortedByDescending { it.length }.forEach { name ->
            stripped = stripped.replace(Regex("(?i)\\b${Regex.escape(name.trim())}\\b"), " ")
        }
        val words = stripped
            .replace(Regex("[,;|]+"), " ")
            .trim()
            .split(Regex("\\s+"))
            .filter { w ->
                val clean = w.lowercase(Locale.ROOT).trim('.', ':', '-', '₹')
                clean.isNotEmpty() && !FILLER_TOKENS.contains(clean)
            }
        if (words.isEmpty()) return ""
        return words.joinToString(" ") { w ->
            w.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString() }
        }
    }

    private fun resolveSubCategory(
        message: String,
        description: String,
        txType: String,
        ctx: OfflineChatContext
    ): String {
        val cats = ctx.subCategories
        if (cats.isEmpty()) return "General"

        val msgLower = message.lowercase(Locale.ROOT)
        // Prefer direct word-boundary match of any sub-category present in the message
        val directMatch = cats
            .filter { it.isNotBlank() }
            .sortedByDescending { it.length }
            .firstOrNull { cat ->
                Regex("(?i)\\b${Regex.escape(cat.trim())}\\b").containsMatchIn(msgLower)
            }
        if (directMatch != null) return directMatch

        val combined = "$description $message".trim()
        val inferred = FinanceCoreMath.suggestSubCategory(
            notesOrText = combined,
            availableSubCategories = cats,
            historicalNotesToSubCat = ctx.historicalNotesToSubCat
        )
        if (!inferred.isNullOrBlank()) return inferred

        if (txType == "Do not Consider") {
            return cats.firstOrNull {
                it.contains("transfer", ignoreCase = true) ||
                    it.contains("bill", ignoreCase = true) ||
                    it.contains("card", ignoreCase = true)
            } ?: cats.firstOrNull() ?: "General"
        }

        return cats.firstOrNull { it.equals("General", ignoreCase = true) || it.equals("Misc", ignoreCase = true) }
            ?: cats.first()
    }

    private fun buildDraftSummaryText(draft: OfflineChatDraft, hasAnySourceOptions: Boolean): String {
        val amtText = FinanceCoreMath.formatInrCompact(draft.amount)
        return when {
            !draft.hasSource && hasAnySourceOptions ->
                "Parsed ${draft.type.lowercase(Locale.ROOT)} of $amtText (${draft.subCategory}). Pick a source below to save:"
            draft.hasDestination ->
                "Ready to log ${draft.type}: $amtText from ${draft.sourceDisplay} → ${draft.destinationDisplay}."
            else ->
                "Ready to log ${draft.type}: $amtText (${draft.subCategory}) via ${draft.sourceDisplay}."
        }
    }

    private fun roundCurrency(v: Double): Double = kotlin.math.round(v * 100.0) / 100.0

    private fun String.cleanSpaces(): String = trim().replace(Regex("\\s+"), " ")
}
