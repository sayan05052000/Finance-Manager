package com.samiy.financemanager.core

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Pure on-device, zero-network assistant that parses natural-language transaction entries,
 * executes structured offline commands, and answers local snapshot queries strictly from in-memory data.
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
            "• Transactions: \"450 swiggy hdfc\", \"split 1800/2 dinner icici\", \"transfer 5k from hdfc to sbi\", \"delete last transaction\"\n" +
            "• SIPs & Cards: \"mark parag parikh sip paid\", \"advance sip nifty\", \"add sip 5000 Nifty 50 via hdfc\", \"mark amex paid\", \"generate bill sbi\"\n" +
            "• Goals & Insurance: \"add goal Vacation target 2L\", \"add 10k to goal Emergency Fund\", \"mark policy 438739536 paid\"\n" +
            "• Setup & Budget: \"add category Lifestyle / Gym\", \"set budget 45000\", \"add account Kotak balance 25000\"\n" +
            "• Questions & Controls: \"holdings?\", \"show sips\", \"top spending?\", \"budget left?\", \"sync\", \"toggle privacy\", \"open ledger\""

    internal data class ExtractedDate(val date: LocalDate, val remainingText: String)
    internal data class ExtractedAmount(val amount: Double, val remainingText: String)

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
                message = "Type a transaction (e.g. \"450 swiggy hdfc\"), an action (\"mark sip paid\", \"set budget 45k\"), or ask a question."
            )
        }

        val lower = message.lowercase(Locale.ROOT)
        if (lower == "help" || lower == "examples" || lower == "?" || lower == "what can you do" || lower == "what can you do?") {
            return OfflineChatReply(kind = OfflineChatIntentKind.ANSWER, message = HELP_EXAMPLES)
        }

        // 1. Read-only Q&A queries
        OfflineChatQueries.tryAnswerOfflineQuery(message, lower, ctx)?.let { answer ->
            return OfflineChatReply(kind = OfflineChatIntentKind.ANSWER, message = answer)
        }

        // 2. Structured app commands (SIP, Cards, Goals, Policies, Categories, Accounts, Loans, Budget, MF, Utilities, Delete tx)
        OfflineChatCommands.tryParseCommand(message, lower, ctx)?.let { cmdReply ->
            return cmdReply
        }

        // 3. Natural-language transaction parser fallback
        val sources = buildSourceOptions(ctx)
        val dateResult = extractDateInternal(message, ctx.referenceDate)
        val amountResult = extractAmountInternal(dateResult.remainingText)
        if (amountResult == null || amountResult.amount <= 0.0) {
            return OfflineChatReply(
                kind = OfflineChatIntentKind.CLARIFICATION,
                message = "I couldn't match a command or amount in \"$message\". Try \"help\" to see everything I can do offline."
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

        val autoSingleSource = if (pickedSource == null && sources.size == 1 && txType != "Do not Consider") {
            sources.first()
        } else {
            pickedSource
        }

        val mentionsBilled = Regex("\\b(billed|statement)\\b").containsMatchIn(lower)
        val isEffectingUnbilled = !isCardBillIntent && !mentionsBilled
        val destEffectingUnbilled = !isCardBillIntent && !mentionsBilled

        val amt = amountResult.amount
        val (debitVal, creditVal) = when (txType) {
            "Income" -> 0.0 to amt
            else -> amt to 0.0
        }
        val netVal = creditVal - debitVal

        val matchedEntityNames = buildList {
            autoSingleSource?.let { addAll(listOf(it.account, it.loan, it.taggedCard, it.label)) }
            pickedDest?.let { addAll(listOf(it.account, it.loan, it.taggedCard, it.label)) }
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

    @JvmStatic
    fun followUpSuggestions(reply: OfflineChatReply?, ctx: OfflineChatContext): List<String> {
        val acc1 = ctx.accountNames.firstOrNull()?.takeIf { it.isNotBlank() } ?: "HDFC"
        val acc2 = ctx.accountNames.drop(1).firstOrNull()?.takeIf { it.isNotBlank() } ?: "SBI"
        val firstSipShort = ctx.sips.firstOrNull()?.fundName
            ?.split(Regex("\\s+"))?.take(2)?.joinToString(" ")?.takeIf { it.isNotBlank() }
        val firstCard = ctx.creditCardNames.firstOrNull()?.takeIf { it.isNotBlank() }
        val firstGoal = ctx.goals.firstOrNull()?.name?.takeIf { it.isNotBlank() }

        val suggestions = LinkedHashSet<String>()
        when {
            reply?.kind == OfflineChatIntentKind.TRANSACTION_DRAFT -> {
                suggestions.add("How much left in budget?")
                suggestions.add("Top spending?")
                suggestions.add("Recent transactions?")
                if (firstCard != null) suggestions.add("Credit card due?")
                suggestions.add("Delete last transaction")
                suggestions.add("Sync now")
            }
            reply?.action is OfflineChatAction.UpdateSipStatus || reply?.action is OfflineChatAction.AdvanceSipCycle || reply?.action is OfflineChatAction.AddSip -> {
                if (firstSipShort != null) suggestions.add("Advance $firstSipShort sip")
                suggestions.add("Show sips")
                suggestions.add("How much left in budget?")
                if (ctx.holdingsEnabled) suggestions.add("Holdings summary?")
                suggestions.add("Sync now")
            }
            reply?.action is OfflineChatAction.MarkCardPaid || reply?.action is OfflineChatAction.MarkCardBilled || reply?.action is OfflineChatAction.SaveCreditCard -> {
                suggestions.add("Credit card due?")
                if (firstCard != null) suggestions.add("Pay card bill from $acc1 to $firstCard")
                suggestions.add("Top spending?")
                suggestions.add("Budget left?")
            }
            reply?.action is OfflineChatAction.SaveGoal || reply?.action is OfflineChatAction.MarkPolicyPaid || reply?.action is OfflineChatAction.AddPolicy -> {
                suggestions.add("Goals?")
                suggestions.add("Insurance policies?")
                suggestions.add("Show sips")
                suggestions.add("Net worth?")
            }
            reply?.kind == OfflineChatIntentKind.ANSWER -> {
                if (firstSipShort != null) suggestions.add("Mark $firstSipShort sip paid")
                if (firstCard != null) suggestions.add("Mark $firstCard card paid")
                if (firstGoal != null) suggestions.add("Add 5k to goal $firstGoal")
                suggestions.add("450 swiggy $acc1")
                suggestions.add("Budget left?")
                if (ctx.holdingsEnabled) suggestions.add("Holdings summary?")
                suggestions.add("Open user guide")
            }
            else -> {
                suggestions.add("450 swiggy $acc1")
                suggestions.add("Transfer 5k from $acc1 to $acc2")
                if (firstSipShort != null) suggestions.add("Mark $firstSipShort sip paid")
                if (ctx.holdingsEnabled) suggestions.add("Holdings summary?")
                suggestions.add("Top spending?")
                suggestions.add("How much left in budget?")
                suggestions.add("Open user guide")
            }
        }

        // Fill up to 6 helpful suggestions consistently so the bar always feels useful
        val fallbackPool = listOfNotNull(
            "450 swiggy $acc1",
            "How much left in budget?",
            "Top spending?",
            if (firstCard != null) "Credit card due?" else "Bank balances?",
            if (firstSipShort != null) "Show sips" else "Set budget 50k",
            if (ctx.holdingsEnabled) "Holdings summary?" else "Goals?",
            "Help"
        )
        for (item in fallbackPool) {
            if (suggestions.size >= 6) break
            suggestions.add(item)
        }
        return suggestions.take(6)
    }

    internal fun extractDateInternal(message: String, ref: LocalDate): ExtractedDate {
        Regex("\\b(\\d{4})-(\\d{1,2})-(\\d{1,2})\\b").find(message)?.let { m ->
            val parsed = runCatching {
                LocalDate.of(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
            }.getOrNull()
            if (parsed != null) return ExtractedDate(parsed, message.removeRange(m.range).cleanSpaces())
        }

        Regex("\\b(\\d{1,2})[/-](\\d{1,2})[/-](\\d{2,4})\\b").find(message)?.let { m ->
            val rawYear = m.groupValues[3].toInt()
            val y = if (rawYear < 100) 2000 + rawYear else rawYear
            val parsed = runCatching { LocalDate.of(y, m.groupValues[2].toInt(), m.groupValues[1].toInt()) }.getOrNull()
            if (parsed != null) return ExtractedDate(parsed, message.removeRange(m.range).cleanSpaces())
        }

        Regex("\\b(\\d{1,2})[/-](\\d{1,2})\\b").find(message)?.let { m ->
            val parsed = resolveYearlessDate(m.groupValues[1].toInt(), m.groupValues[2].toInt(), ref)
            if (parsed != null) return ExtractedDate(parsed, message.removeRange(m.range).cleanSpaces())
        }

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

        Regex("(?i)\\bday\\s+before\\s+yesterday\\b").find(message)?.let {
            return ExtractedDate(ref.minusDays(2), message.removeRange(it.range).cleanSpaces())
        }
        Regex("(?i)\\byesterday\\b").find(message)?.let {
            return ExtractedDate(ref.minusDays(1), message.removeRange(it.range).cleanSpaces())
        }
        Regex("(?i)\\btoday\\b").find(message)?.let {
            return ExtractedDate(ref, message.removeRange(it.range).cleanSpaces())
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

    internal fun extractAmountInternal(text: String): ExtractedAmount? {
        Regex("(?i)\\bhalf\\s+of\\s+(?:₹|rs\\.?|inr)?\\s*(\\d[\\d,]*(?:\\.\\d+)?)\\b").find(text)?.let { m ->
            val v = m.groupValues[1].replace(",", "").toDoubleOrNull()?.div(2.0)
            if (v != null && v > 0.0) return ExtractedAmount(roundCurrency(v), text.removeRange(m.range).cleanSpaces())
        }

        Regex("(?i)(?:₹|rs\\.?|inr)?\\s*(\\d[\\d,]*(?:\\.\\d+)?)\\s*/\\s*(\\d+(?:\\.\\d+)?)").find(text)?.let { m ->
            val num = m.groupValues[1].replace(",", "").toDoubleOrNull()
            val den = m.groupValues[2].toDoubleOrNull()
            if (num != null && den != null && den > 0.0) {
                return ExtractedAmount(roundCurrency(num / den), text.removeRange(m.range).cleanSpaces())
            }
        }

        Regex("(?i)(?:₹|rs\\.?|inr)?\\s*(\\d[\\d,]*(?:\\.\\d+)?)\\s*\\+\\s*(\\d[\\d,]*(?:\\.\\d+)?)").find(text)?.let { m ->
            val a = m.groupValues[1].replace(",", "").toDoubleOrNull()
            val b = m.groupValues[2].replace(",", "").toDoubleOrNull()
            if (a != null && b != null) {
                return ExtractedAmount(roundCurrency(a + b), text.removeRange(m.range).cleanSpaces())
            }
        }

        Regex("(?i)(?:₹|rs\\.?|inr)?\\s*(\\d[\\d,]*(?:\\.\\d+)?)\\s*(k|lakhs?|l|cr)?\\b").find(text)?.let { m ->
            val base = m.groupValues[1].replace(",", "").toDoubleOrNull() ?: return@let
            val mult = when (m.groupValues[2].lowercase(Locale.ROOT)) {
                "k" -> 1_000.0
                "l", "lakh", "lakhs" -> 100_000.0
                "cr" -> 10_000_000.0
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
