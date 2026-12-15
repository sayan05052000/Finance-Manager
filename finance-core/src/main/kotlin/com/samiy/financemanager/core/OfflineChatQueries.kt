package com.samiy.financemanager.core

import java.util.Locale
import kotlin.math.abs

internal object OfflineChatQueries {
    private val NON_CATEGORY_QUERY_NOUNS = setOf(
        "budget", "cycle", "card", "cards", "sip", "sips", "goal", "goals",
        "insurance", "policy", "policies", "holding", "holdings", "portfolio",
        "mf", "mutual fund", "account", "accounts", "loan", "loans", "balance", "net worth"
    )

    fun tryAnswerOfflineQuery(raw: String, lower: String, ctx: OfflineChatContext): String? {
        val hasQuestionShape = raw.contains('?') ||
            lower.startsWith("how much") ||
            lower.startsWith("what") ||
            lower.startsWith("which") ||
            lower.startsWith("check ") ||
            lower.startsWith("show ") ||
            lower.startsWith("tell ") ||
            lower.startsWith("list ") ||
            lower.startsWith("get ") ||
            lower.contains("how much spent") ||
            lower.contains("total spent") ||
            lower.contains("remaining budget") ||
            lower.contains("budget left") ||
            lower.contains("due soon") ||
            lower.contains("pending sip") ||
            lower.contains("top spend") ||
            lower.contains("spending breakdown") ||
            lower.contains("portfolio") ||
            lower.contains("recent transaction")

        val hasMutationIntent = Regex(
            "\\b(spent|paid|pay|bought|buy|purchased|received|transfer|transferred|moved|credited|log|add|create|delete|remove|mark|advance|generate|update|set|change|edit|redeem|sync|toggle|lock|open|go to)\\b"
        ).containsMatchIn(lower)
        val hasAmountToken = OfflineChatEngine.extractAmountInternal(
            OfflineChatEngine.extractDateInternal(raw, ctx.referenceDate).remainingText
        ) != null

        // Do not hijack mutations like "mark sip paid", "add goal 5L", or "paid 450 wifi"
        if (!hasQuestionShape && (hasMutationIntent || hasAmountToken)) {
            return null
        }
        // Even with a question mark, if user wrote "mark ... paid?" allow command handler unless pure query
        if (hasMutationIntent && !hasQuestionShape) return null

        fun fmt(v: Double): String = if (ctx.privacyMasked) "₹••••" else FinanceCoreMath.formatInrCompact(v)

        // 1. Category or merchant spend query in current cycle
        val spendTrigger = Regex("\\b(how much|spent|spend|total)\\b").containsMatchIn(lower)
        if (spendTrigger && (lower.contains("on ") || lower.contains("for ") || lower.contains("in "))) {
            val matchedSubCat = ctx.subCategories.firstOrNull { lower.contains(it.lowercase(Locale.ROOT)) }
            val queryKeyword = matchedSubCat ?: Regex("(?:on|for)\\s+([a-zA-Z0-9 &_-]{2,30})")
                .find(lower)?.groupValues?.getOrNull(1)
                ?.replace(Regex("\\b(this cycle|this month|today|yesterday)\\b"), "")
                ?.trim()

            if (!queryKeyword.isNullOrBlank() && queryKeyword.lowercase(Locale.ROOT) !in NON_CATEGORY_QUERY_NOUNS) {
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

        // 2. Holdings / Portfolio / 1D P&L
        if (lower.contains("holding") || lower.contains("portfolio") || lower.contains("mutual fund") || lower.contains("1d") || Regex("\\bmf\\b").containsMatchIn(lower)) {
            if (!ctx.holdingsEnabled && ctx.holdings.isEmpty()) {
                return "Holdings are not enabled for this workspace."
            }
            if (ctx.holdings.isEmpty()) {
                return "No Mutual Fund holdings recorded yet."
            }
            val sb = StringBuilder(
                "Holdings Summary:\n" +
                    "• Current Value: ${fmt(ctx.totalHoldingsCurrent)}\n" +
                    "• Invested: ${fmt(ctx.totalHoldingsInvested)}\n" +
                    "• Total Returns: ${fmt(ctx.totalHoldingsReturns)}\n" +
                    "• 1D Change: ${fmt(ctx.totalHoldingsOneDayChange)}"
            )
            ctx.holdings.sortedByDescending { it.currentValue }.take(5).forEach { h ->
                val pct = String.format(Locale.US, "%.1f%%", h.absReturn)
                sb.append("\n• ${h.schemeName}: ${fmt(h.currentValue)} ($pct)")
            }
            return sb.toString()
        }

        // 3. SIP Schedule & Due SIPs
        if (lower.contains("sip")) {
            if (ctx.sips.isEmpty()) return "No SIPs configured."
            val pending = ctx.sips.filter { !it.currentStatus.equals("Paid", true) }
            val sb = StringBuilder(
                "SIP Summary (${ctx.sips.size} funds • Total/mo: ${fmt(ctx.totalSipMonthly)} • Unpaid: ${pending.size}):"
            )
            ctx.sips.take(6).forEach { s ->
                sb.append("\n• ${s.fundName}: ${fmt(s.currentSip)} [${s.currentStatus}] (${s.currentMonth.ifBlank { "Current" }})")
            }
            return sb.toString()
        }

        // 4. Goals progress
        if (lower.contains("goal")) {
            if (ctx.goals.isEmpty()) return "No financial goals created yet."
            val sb = StringBuilder("Goals Progress (${ctx.goals.size}):")
            ctx.goals.take(6).forEach { g ->
                val pct = String.format(Locale.US, "%.0f%%", g.achievedPercent)
                sb.append("\n• ${g.name}: ${fmt(g.resolvedCurrent)} / ${fmt(g.targetAmount)} ($pct)")
            }
            return sb.toString()
        }

        // 5. Insurance Policies
        if (lower.contains("insurance") || lower.contains("policy") || lower.contains("policies") || lower.contains("cover")) {
            if (ctx.policies.isEmpty()) return "No insurance policies recorded."
            val sb = StringBuilder("Insurance Policies (${ctx.policies.size}):")
            ctx.policies.sortedBy { it.daysRemaining ?: Long.MAX_VALUE }.take(6).forEach { p ->
                val name = p.subCategory.ifBlank { p.category }.ifBlank { p.policyNumber }
                val dueStr = p.formattedDueDate.ifBlank { p.dueDate }
                val daysNote = when {
                    p.isMatured -> " [Matured]"
                    p.daysRemaining != null && p.daysRemaining < 0 -> " [Overdue ${abs(p.daysRemaining)}d]"
                    p.daysRemaining != null -> " [${p.daysRemaining}d]"
                    else -> ""
                }
                sb.append("\n• $name (#${p.policyNumber}): ${fmt(p.premiumAmount)} due $dueStr$daysNote")
            }
            return sb.toString()
        }

        // 6. Top spending / category breakdown
        if (lower.contains("top spend") || lower.contains("breakdown") || lower.contains("top expense") || lower.contains("category")) {
            val ranked = if (ctx.expenseTracker.isNotEmpty()) {
                ctx.expenseTracker.entries.filter { it.value > 0.01 }.sortedByDescending { it.value }.map { it.key to it.value }
            } else {
                ctx.currentCycleTransactions
                    .filter { it.type.equals("Expense", true) }
                    .groupBy { it.subCategory.ifBlank { "General" } }
                    .map { (k, v) -> k to v.sumOf { abs(it.effectiveAmount) } }
                    .sortedByDescending { it.second }
            }
            if (ranked.isEmpty()) {
                val catsCount = ctx.subCategories.size
                return "No expenses recorded in ${ctx.cycleLabel.ifBlank { "this cycle" }} ($catsCount categories configured)."
            }
            val sb = StringBuilder("Top Spending (${ctx.cycleLabel.ifBlank { "Active Cycle" }}):")
            ranked.take(6).forEach { (cat, amt) ->
                sb.append("\n• $cat: ${fmt(amt)}")
            }
            return sb.toString()
        }

        // 7. Recent transactions
        if (lower.contains("recent") || lower.contains("last transaction") || lower.contains("latest transaction")) {
            val txs = (ctx.recentTransactions.ifEmpty { ctx.currentCycleTransactions }).take(5)
            if (txs.isEmpty()) return "No recent transactions recorded."
            val sb = StringBuilder("Recent Transactions:")
            txs.forEach { t ->
                val label = t.description.ifBlank { t.subCategory }.ifBlank { t.type }
                sb.append("\n• ${t.formattedDate} • $label (${t.type}): ${fmt(abs(t.effectiveAmount))}")
            }
            return sb.toString()
        }

        // 8. Credit card dues
        if (lower.contains("card") || lower.contains("cc due")) {
            val sb = StringBuilder("Total Credit Card Due: ${fmt(ctx.creditCardDueAmount)}")
            if (ctx.cardDues.isNotEmpty()) {
                ctx.cardDues.entries.take(6).forEach { (name, pair) ->
                    sb.append("\n• $name — Billed: ${fmt(pair.first)}, Unbilled: ${fmt(pair.second)}")
                }
            }
            return sb.toString()
        }

        // 9. Cycle budget & daily spend limit
        if (lower.contains("budget") || lower.contains("cycle") || lower.contains("can spend") || lower.contains("left")) {
            val label = ctx.cycleLabel.ifBlank { "Active Cycle" }
            return "$label Summary:\n" +
                "• Spent: ${fmt(ctx.cycleSpend)} / ${fmt(ctx.cycleBudget)}\n" +
                "• Remaining: ${fmt(ctx.cycleRemainder)} (${ctx.daysLeft}d left)\n" +
                "• Daily limit: ${fmt(ctx.canSpendPerDay)}/day"
        }

        // 10. Loans & net worth
        if (lower.contains("net worth") || lower.contains("worth") || lower.contains("debt") || lower.contains("loan")) {
            val sb = StringBuilder(
                "Overview Snapshot:\n" +
                    "• Net Worth: ${fmt(ctx.estimatedNetWorth)}\n" +
                    "• Total Bank Balance: ${fmt(ctx.totalBankBalance)}\n" +
                    "• Credit Card Due: ${fmt(ctx.creditCardDueAmount)}\n" +
                    "• Loan Debt: ${fmt(ctx.totalLoanDebt)}"
            )
            if (ctx.loanBalances.isNotEmpty()) {
                ctx.loanBalances.entries.take(5).forEach { (ln, bal) ->
                    sb.append("\n• $ln: ${fmt(bal)}")
                }
            }
            return sb.toString()
        }

        // 11. Specific account balance or all bank accounts
        val askedAccount = ctx.accountNames.firstOrNull { lower.contains(it.lowercase(Locale.ROOT)) }
        if (askedAccount != null) {
            val bal = ctx.accountBalances[askedAccount]
            if (bal != null) return "$askedAccount current balance: ${fmt(bal)}"
        }

        if (lower.contains("balance") || lower.contains("bank") || lower.contains("account")) {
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
}
