package com.samiy.financemanager.core

import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

internal object OfflineChatCommands {
    private val displayFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US)

    fun tryParseCommand(raw: String, lower: String, ctx: OfflineChatContext): OfflineChatReply? {
        parseAppUtility(lower, ctx)?.let { return it }
        parseDeleteTransaction(lower, ctx)?.let { return it }
        parseSipCommand(raw, lower, ctx)?.let { return it }
        parseCardCommand(raw, lower, ctx)?.let { return it }
        parseGoalCommand(raw, lower, ctx)?.let { return it }
        parsePolicyCommand(raw, lower, ctx)?.let { return it }
        parseCategoryCommand(raw, lower, ctx)?.let { return it }
        parseAccountCommand(raw, lower, ctx)?.let { return it }
        parseLoanCommand(raw, lower, ctx)?.let { return it }
        parseBudgetCommand(lower, ctx)?.let { return it }
        parseMfCommand(raw, lower, ctx)?.let { return it }
        return null
    }

    private fun confirm(msg: String, action: OfflineChatAction) = OfflineChatReply(
        kind = OfflineChatIntentKind.ACTION_CONFIRM,
        message = msg,
        action = action
    )

    private fun clarify(msg: String) = OfflineChatReply(
        kind = OfflineChatIntentKind.CLARIFICATION,
        message = msg
    )

    private fun fmt(v: Double, privacyMasked: Boolean): String =
        if (privacyMasked) "₹••••" else FinanceCoreMath.formatInrCompact(v)

    private fun parseAppUtility(lower: String, ctx: OfflineChatContext): OfflineChatReply? {
        val normalized = lower.trim().trimEnd('.', '!')
        val util: OfflineChatAction.AppUtility? = when {
            normalized in setOf("sync", "sync now", "sync sheet", "sync drive", "refresh", "refresh data") ->
                OfflineChatAction.AppUtility("SYNC", "Sync Workspace", "Sync pending changes & refresh data", "SYNC")
            normalized in setOf("toggle privacy", "hide balances", "show balances", "privacy mode", "mask balances", "unmask balances") ->
                OfflineChatAction.AppUtility("PRIVACY", "Toggle Privacy Mask", "Show or hide financial balances", "PRIVACY")
            normalized in setOf("toggle theme", "dark mode", "light mode", "switch theme") ->
                OfflineChatAction.AppUtility("THEME", "Toggle Theme", "Switch between dark and light mode", "THEME")
            normalized in setOf("theme", "themes", "change theme", "choose theme", "open themes", "appearance") ->
                OfflineChatAction.AppUtility("OPEN_THEMES", "Open Theme Studio", "Choose from 5 Dark & Light theme presets", "THEME")
            normalized in setOf("lock app", "lock", "lock now") ->
                OfflineChatAction.AppUtility("LOCK", "Lock App", "Lock session with your security PIN", "LOCK")
            Regex("^(open|go to|switch to|show)\\s+(overview|home|dashboard)$").matches(normalized) ->
                OfflineChatAction.AppUtility("TAB_OVERVIEW", "Open Overview", "Navigate to Overview tab", "NAVIGATE")
            Regex("^(open|go to|switch to)\\s+(cycle|budget|budgets)$").matches(normalized) ->
                OfflineChatAction.AppUtility("TAB_CYCLE", "Open Cycle & Budget", "Navigate to Cycle & Budget tab", "NAVIGATE")
            Regex("^(open|go to|switch to)\\s+(holdings|mutual funds|mf|portfolio)$").matches(normalized) ->
                OfflineChatAction.AppUtility(
                    if (ctx.holdingsEnabled) "TAB_HOLDINGS" else "TAB_OVERVIEW",
                    if (ctx.holdingsEnabled) "Open Holdings" else "Holdings Disabled",
                    if (ctx.holdingsEnabled) "Navigate to Mutual Fund Holdings" else "Holdings tab is disabled for this account",
                    "NAVIGATE"
                )
            Regex("^(open|go to|switch to)\\s+(ledger|transactions|history)$").matches(normalized) ->
                OfflineChatAction.AppUtility("TAB_LEDGER", "Open Ledger", "Navigate to Ledger transactions tab", "NAVIGATE")
            Regex("^(open|go to|switch to)\\s+(accounts|planning)$").matches(normalized) ->
                OfflineChatAction.AppUtility("TAB_ACCOUNTS", "Open Accounts & Planning", "Navigate to Accounts, Banks, Loans, Cards, SIPs & Goals", "NAVIGATE")
            Regex("^(open|go to|switch to)\\s+(banks|bank|bank accounts)$").matches(normalized) ->
                OfflineChatAction.AppUtility("TAB_BANKS", "Open Banks", "Navigate to Bank Accounts section", "NAVIGATE")
            Regex("^(open|go to|switch to)\\s+(loans|loan|receivables)$").matches(normalized) ->
                OfflineChatAction.AppUtility("TAB_LOANS", "Open Loans", "Navigate to Loans & Receivables section", "NAVIGATE")
            Regex("^(open|go to|switch to)\\s+(cards|credit cards)$").matches(normalized) ->
                OfflineChatAction.AppUtility("TAB_CARDS", "Open Credit Cards", "Navigate to Credit Cards section", "NAVIGATE")
            Regex("^(open|go to|switch to)\\s+(sips|sip)$").matches(normalized) ->
                OfflineChatAction.AppUtility("TAB_SIPS", "Open SIPs", "Navigate to SIP Tracer section", "NAVIGATE")
            Regex("^(open|go to|switch to)\\s+(goals|goal)$").matches(normalized) ->
                OfflineChatAction.AppUtility("TAB_GOALS", "Open Goals", "Navigate to Financial Goals section", "NAVIGATE")
            Regex("^(open|go to|switch to)\\s+(insurance|policies)$").matches(normalized) ->
                OfflineChatAction.AppUtility("TAB_INSURANCE", "Open Insurance", "Navigate to Insurance section", "NAVIGATE")
            Regex("^(open|show)\\s+(queue|pending|pending queue)$").matches(normalized) ->
                OfflineChatAction.AppUtility("OPEN_QUEUE", "Open Sync Queue", "Review or discard pending local mutations", "QUEUE")
            Regex("^(open|manage|edit)\\s+(categories|vital tables)$").matches(normalized) ->
                OfflineChatAction.AppUtility("OPEN_CATEGORIES", "Open Categories & Tables", "Manage categories, accounts, loans & budget cycle", "SETUP")
            Regex("^(open|show)\\s+(peer sync|drive sync|lan sync)$").matches(normalized) ->
                OfflineChatAction.AppUtility("OPEN_PEER_SYNC", "Open Drive & LAN Sync", "Sync directly with Google Drive or LAN peer", "SYNC")
            normalized in setOf("guide", "user guide", "open guide", "open user guide", "show guide", "how to use") ->
                OfflineChatAction.AppUtility("OPEN_GUIDE", "Open User Guide", "Browse interactive workflows, tips & examples", "GUIDE")
            normalized in setOf("tour", "app tour", "start tour", "walkthrough", "start walkthrough") ->
                OfflineChatAction.AppUtility("START_TOUR", "Start App Tour", "Launch step-by-step walkthrough across tabs", "TOUR")
            else -> null
        }
        return util?.let { confirm("Ready to run: ${it.title}.", it) }
    }

    private fun parseDeleteTransaction(lower: String, ctx: OfflineChatContext): OfflineChatReply? {
        if (!Regex("\\b(delete|remove|undo)\\b.*\\b(tx|transaction|expense|income|entry)\\b").containsMatchIn(lower) &&
            !Regex("^(delete|remove)\\s+(last|latest)$").matches(lower.trim())
        ) {
            return null
        }
        val pool = ctx.recentTransactions.ifEmpty { ctx.currentCycleTransactions }
        if (pool.isEmpty()) return clarify("No local transactions found to delete.")

        val wantExpense = lower.contains("expense")
        val wantIncome = lower.contains("income")
        val keyword = Regex("(?:delete|remove|undo)\\s+(?:last|latest|the)?\\s*([a-zA-Z0-9 _-]{2,24})\\s+(?:tx|transaction|entry|expense|income)")
            .find(lower)?.groupValues?.getOrNull(1)
            ?.replace(Regex("\\b(last|latest|my|the)\\b"), "")
            ?.trim()
            .orEmpty()

        val candidate = pool.firstOrNull { tx ->
            val typeOk = when {
                wantExpense -> tx.type.equals("Expense", true)
                wantIncome -> tx.type.equals("Income", true)
                else -> true
            }
            val kwOk = keyword.isBlank() ||
                tx.description.contains(keyword, true) ||
                tx.subCategory.contains(keyword, true) ||
                tx.account.contains(keyword, true) ||
                tx.taggedCreditCard.contains(keyword, true)
            typeOk && kwOk
        } ?: return clarify("No matching transaction found for \"$keyword\".")

        val amt = abs(candidate.effectiveAmount)
        val label = candidate.description.ifBlank { candidate.subCategory }.ifBlank { candidate.type }
        val amtTxt = fmt(amt, ctx.privacyMasked)
        return confirm(
            "Delete ${candidate.type} \"$label\" ($amtTxt on ${candidate.formattedDate})?",
            OfflineChatAction.DeleteTransaction(
                txId = candidate.id,
                txSyncId = candidate.syncId,
                summaryLabel = label,
                formattedDate = candidate.formattedDate,
                amount = amt,
                subtitle = "$label • $amtTxt • ${candidate.formattedDate}"
            )
        )
    }

    private fun parseSipCommand(raw: String, lower: String, ctx: OfflineChatContext): OfflineChatReply? {
        if (!Regex("\\bsips?\\b").containsMatchIn(lower)) return null

        // Delete SIP
        if (Regex("\\b(delete|remove)\\b").containsMatchIn(lower)) {
            val match = findBestSip(lower, ctx.sips)
                ?: return clarify("Tell me which SIP to delete (e.g. \"delete sip Nifty 50\").")
            return confirm(
                "Remove SIP \"${match.fundName}\"?",
                OfflineChatAction.DeleteSip(
                    fundName = match.fundName,
                    title = "Delete SIP • ${match.fundName}",
                    subtitle = "${match.fundName} • ${fmt(match.currentSip, ctx.privacyMasked)}/mo"
                )
            )
        }

        // Advance SIP cycle
        if (Regex("\\b(advance|roll ?over|next cycle)\\b").containsMatchIn(lower)) {
            val match = findBestSip(lower, ctx.sips)
                ?: return clarify("Specify which SIP cycle to advance (e.g. \"advance sip Parag Parikh\").")
            val nextM = match.nextMonth.ifBlank { "Next cycle" }
            val amt = if (match.nextSip > 0) match.nextSip else match.currentSip
            return confirm(
                "Advance SIP \"${match.fundName}\" to $nextM (${fmt(amt, ctx.privacyMasked)})?",
                OfflineChatAction.AdvanceSipCycle(
                    fundName = match.fundName,
                    amount = amt,
                    title = "Advance SIP Cycle",
                    subtitle = "${match.fundName} → $nextM (${fmt(amt, ctx.privacyMasked)})"
                )
            )
        }

        // Mark SIP Paid / Not Paid / Pending
        if (Regex("\\b(mark|set|sip)\\b").containsMatchIn(lower) &&
            Regex("\\b(paid|unpaid|not paid|pending)\\b").containsMatchIn(lower)
        ) {
            val match = findBestSip(lower, ctx.sips)
                ?: return clarify("Couldn't match an existing SIP fund name. Check your SIP names under Accounts.")
            val nextStatus = if (lower.contains("not paid") || lower.contains("unpaid") || lower.contains("pending")) {
                "Not Paid"
            } else {
                "Paid"
            }
            val whichMonth = if (Regex("\\bnext\\b").containsMatchIn(lower)) "next" else "current"
            val amt = if (whichMonth == "next" && match.nextSip > 0) match.nextSip else match.currentSip
            val monthLbl = if (whichMonth == "next") match.nextMonth.ifBlank { "Next Month" } else match.currentMonth.ifBlank { "Current Month" }
            return confirm(
                "Mark \"${match.fundName}\" ($monthLbl) as $nextStatus?",
                OfflineChatAction.UpdateSipStatus(
                    fundName = match.fundName,
                    whichMonth = whichMonth,
                    status = nextStatus,
                    amount = amt,
                    title = "Update SIP Status → $nextStatus",
                    subtitle = "${match.fundName} ($monthLbl) • ${fmt(amt, ctx.privacyMasked)}"
                )
            )
        }

        // Add SIP: "add sip 5000 Nifty 50 via HDFC on Groww"
        if (Regex("\\b(add|create|new|start)\\b").containsMatchIn(lower)) {
            val amtRes = OfflineChatEngine.extractAmountInternal(raw)
                ?: return clarify("Include the monthly SIP amount (e.g. \"add sip 5000 Parag Parikh via HDFC\").")
            val bank = ctx.accountNames.firstOrNull { acc ->
                Regex("(?i)\\b${Regex.escape(acc.trim())}\\b").containsMatchIn(lower)
            }.orEmpty()
            val platform = listOf("Groww", "Zerodha", "Coin", "Kuvera", "Paytm Money", "MFCentral", "INDmoney")
                .firstOrNull { lower.contains(it.lowercase(Locale.ROOT)) } ?: "Groww"
            var name = amtRes.remainingText
                .replace(Regex("(?i)\\b(add|create|new|start|sip|via|from|on|bank|monthly|per month)\\b"), " ")
                .replace(Regex("(?i)\\b${Regex.escape(platform)}\\b"), " ")
            if (bank.isNotBlank()) name = name.replace(Regex("(?i)\\b${Regex.escape(bank)}\\b"), " ")
            name = name.trim().replace(Regex("\\s+"), " ")
            if (name.length < 2) return clarify("Include the mutual fund name for the new SIP (e.g. \"add sip 5000 Nifty 50\").")
            val amtTxt = fmt(amtRes.amount, ctx.privacyMasked)
            return confirm(
                "Add new SIP \"$name\" at $amtTxt/month?",
                OfflineChatAction.AddSip(
                    fundName = name,
                    monthlyAmount = amtRes.amount,
                    bankAccount = bank,
                    platform = platform,
                    title = "Add SIP • $name",
                    subtitle = "$amtTxt/mo • $platform" + if (bank.isNotBlank()) " • $bank" else ""
                )
            )
        }

        return null
    }

    private fun parseCardCommand(raw: String, lower: String, ctx: OfflineChatContext): OfflineChatReply? {
        // Add / update card
        if (Regex("\\b(add|create|new)\\s+(credit\\s+)?card\\b").containsMatchIn(lower) ||
            Regex("\\bupdate\\s+(credit\\s+)?card\\b").containsMatchIn(lower)
        ) {
            val isUpdate = lower.contains("update ")
            val amtRes = OfflineChatEngine.extractAmountInternal(raw)
            val dateRes = OfflineChatEngine.extractDateInternal(amtRes?.remainingText ?: raw, ctx.referenceDate)
            val matchedCard = ctx.creditCardNames.firstOrNull { lower.contains(it.lowercase(Locale.ROOT)) }
            val extractedName = matchedCard ?: dateRes.remainingText
                .replace(Regex("(?i)\\b(add|create|new|update|credit|card|billed|unbilled|due|amount|balance)\\b"), " ")
                .trim().replace(Regex("\\s+"), " ")
            if (extractedName.length < 2) return clarify("Provide the credit card name (e.g. \"add credit card Axis Ace\").")
            val billed = amtRes?.amount ?: 0.0
            val dueStr = if (raw.contains(Regex("\\d"))) dateRes.date.format(displayFmt) else ""
            val title = if (isUpdate) "Update Card • $extractedName" else "Add Credit Card • $extractedName"
            val sub = buildString {
                append(extractedName)
                if (billed > 0) append(" • Billed: ${fmt(billed, ctx.privacyMasked)}")
                if (dueStr.isNotBlank()) append(" • Due: $dueStr")
            }
            return confirm(
                "$title?",
                OfflineChatAction.SaveCreditCard(
                    cardName = extractedName,
                    billedAmount = billed,
                    dueDate = dueStr,
                    isEdit = isUpdate,
                    title = title,
                    subtitle = sub
                )
            )
        }

        // Generate bill for card
        if (Regex("\\b(generate|billed)\\b.*\\bbill\\b|\\bbill\\s+generated\\b").containsMatchIn(lower)) {
            val card = findBestCard(lower, ctx.creditCardNames)
                ?: return clarify("Which credit card should I mark bill generated for?")
            val unbilled = ctx.cardDues[card]?.second ?: 0.0
            return confirm(
                "Mark bill generated for $card (moving ${fmt(unbilled, ctx.privacyMasked)} unbilled to billed)?",
                OfflineChatAction.MarkCardBilled(
                    cardName = card,
                    unbilledAmount = unbilled,
                    title = "Mark Card Bill Generated",
                    subtitle = "$card • Unbilled ${fmt(unbilled, ctx.privacyMasked)}"
                )
            )
        }

        // Mark credit card paid (avoid hijacking transfers like "paid 15000 hdfc to amex")
        val hasTransferHint = Regex("\\b(from|to)\\b").containsMatchIn(lower) ||
            OfflineChatEngine.extractAmountInternal(raw) != null
        if (!hasTransferHint &&
            Regex("\\b(mark|set|card|cc)\\b").containsMatchIn(lower) &&
            Regex("\\bpaid\\b").containsMatchIn(lower)
        ) {
            val card = findBestCard(lower, ctx.creditCardNames) ?: return null
            val billed = ctx.cardDues[card]?.first ?: 0.0
            return confirm(
                "Mark $card bill as Paid (clearing ${fmt(billed, ctx.privacyMasked)} billed due)?",
                OfflineChatAction.MarkCardPaid(
                    cardName = card,
                    billedAmount = billed,
                    title = "Mark Card Paid • $card",
                    subtitle = "$card • Billed ${fmt(billed, ctx.privacyMasked)} → ₹0"
                )
            )
        }

        return null
    }

    private fun parseGoalCommand(raw: String, lower: String, ctx: OfflineChatContext): OfflineChatReply? {
        if (!Regex("\\bgoals?\\b").containsMatchIn(lower)) return null

        if (Regex("\\b(delete|remove)\\b").containsMatchIn(lower)) {
            val g = findBestGoal(lower, ctx.goals)
                ?: return clarify("Tell me which goal to delete (e.g. \"delete goal Vacation\").")
            return confirm(
                "Delete goal \"${g.name}\"?",
                OfflineChatAction.DeleteGoal(
                    goalName = g.name,
                    title = "Delete Goal • ${g.name}",
                    subtitle = "${g.name} • Target ${fmt(g.targetAmount, ctx.privacyMasked)}"
                )
            )
        }

        val addProgressMatch = Regex("(?i)\\badd\\s+(?:₹|rs\\.?|inr)?\\s*(\\d[\\d,]*(?:\\.\\d+)?)\\s*(k|lakhs?|l)?\\s+to\\s+goal\\s+(.+)$")
            .find(raw)
        if (addProgressMatch != null) {
            val addAmt = parseScaledNumber(addProgressMatch.groupValues[1], addProgressMatch.groupValues[2]) ?: return null
            val goal = findBestGoal(addProgressMatch.groupValues[3].lowercase(Locale.ROOT), ctx.goals)
                ?: return clarify("Couldn't find a matching goal to add progress to.")
            val nextCur = goal.currentAmount + addAmt
            return confirm(
                "Add ${fmt(addAmt, ctx.privacyMasked)} to \"${goal.name}\" (new current: ${fmt(nextCur, ctx.privacyMasked)} / ${fmt(goal.targetAmount, ctx.privacyMasked)})?",
                OfflineChatAction.SaveGoal(
                    oldName = goal.name,
                    name = goal.name,
                    targetAmount = goal.targetAmount,
                    currentAmount = nextCur,
                    contributionJson = goal.contributionJson,
                    title = "Update Goal • ${goal.name}",
                    subtitle = "Current ${fmt(nextCur, ctx.privacyMasked)} / ${fmt(goal.targetAmount, ctx.privacyMasked)}"
                )
            )
        }

        if (Regex("\\b(add|create|new|update|set|edit)\\b").containsMatchIn(lower)) {
            val existing = findBestGoal(lower, ctx.goals)
            val targetExplicit = Regex("(?i)\\b(?:target|of)\\s+(?:₹|rs\\.?|inr)?\\s*(\\d[\\d,]*(?:\\.\\d+)?)\\s*(k|lakhs?|l)?\\b")
                .find(raw)?.let { parseScaledNumber(it.groupValues[1], it.groupValues[2]) }
            val currentExplicit = Regex("(?i)\\b(?:current|saved|at)\\s+(?:₹|rs\\.?|inr)?\\s*(\\d[\\d,]*(?:\\.\\d+)?)\\s*(k|lakhs?|l)?\\b")
                .find(raw)?.let { parseScaledNumber(it.groupValues[1], it.groupValues[2]) }

            val fallbackAmt = OfflineChatEngine.extractAmountInternal(raw)?.amount
            val isUpdate = existing != null && (lower.contains("update") || lower.contains("edit") || lower.contains("set"))
            val finalTarget = targetExplicit ?: if (isUpdate) existing!!.targetAmount else fallbackAmt
            val finalCurrent = currentExplicit ?: if (isUpdate) existing!!.currentAmount else 0.0

            if (finalTarget == null || finalTarget <= 0.0) {
                return clarify("Specify a target amount (e.g. \"add goal Emergency Fund target 500000\").")
            }

            val goalName = existing?.name ?: raw
                .replace(Regex("(?i)\\b(add|create|new|update|set|edit|goal|target|current|saved|at|of|₹|rs\\.?|inr)\\b"), " ")
                .replace(Regex("(?i)\\b\\d[\\d,]*(?:\\.\\d+)?\\s*(?:k|lakhs?|l)?\\b"), " ")
                .trim().replace(Regex("\\s+"), " ")

            if (goalName.length < 2) {
                return clarify("Include a goal name (e.g. \"add goal House Downpayment target 10L\").")
            }
            return confirm(
                if (existing != null) "Update goal \"$goalName\"?" else "Create goal \"$goalName\" (target ${fmt(finalTarget, ctx.privacyMasked)})?",
                OfflineChatAction.SaveGoal(
                    oldName = existing?.name,
                    name = goalName,
                    targetAmount = finalTarget,
                    currentAmount = finalCurrent,
                    contributionJson = existing?.contributionJson.orEmpty(),
                    title = if (existing != null) "Update Goal • $goalName" else "Add Goal • $goalName",
                    subtitle = "${fmt(finalCurrent, ctx.privacyMasked)} / ${fmt(finalTarget, ctx.privacyMasked)}"
                )
            )
        }

        return null
    }

    private fun parsePolicyCommand(raw: String, lower: String, ctx: OfflineChatContext): OfflineChatReply? {
        if (!Regex("\\b(policy|policies|insurance)\\b").containsMatchIn(lower)) return null

        val match = findBestPolicy(lower, ctx.policies)
        val rawWithoutPolicyNo = match?.policyNumber?.takeIf { it.isNotBlank() }?.let { pNo ->
            raw.replace(Regex("(?i)${Regex.escape(pNo)}"), " ")
        } ?: raw

        // Mark policy paid +1 year
        if (Regex("\\bpaid\\b").containsMatchIn(lower) && OfflineChatEngine.extractAmountInternal(rawWithoutPolicyNo) == null) {
            match ?: return clarify("Tell me which policy number or name to mark paid (e.g. \"mark policy 438739536 paid\").")
            val curDue = FinanceCoreMath.parseFlexibleDate(match.formattedDueDate.ifBlank { match.dueDate })
                ?: ctx.referenceDate
            val nextDue = curDue.plusYears(1).format(displayFmt)
            val label = match.subCategory.ifBlank { match.category }.ifBlank { match.policyNumber }
            return confirm(
                "Mark policy #${match.policyNumber} ($label) as paid and advance due date to $nextDue?",
                OfflineChatAction.MarkPolicyPaid(
                    policyNumber = match.policyNumber,
                    policyTitle = label,
                    premiumAmount = match.premiumAmount,
                    nextDueDate = nextDue,
                    title = "Mark Policy Paid (+1 Yr)",
                    subtitle = "#${match.policyNumber} ($label) • Next due $nextDue"
                )
            )
        }

        // Add policy: "add policy POL123 Term Plan premium 15000 cover 100L"
        if (Regex("\\b(add|create|new)\\b").containsMatchIn(lower)) {
            val prem = Regex("(?i)\\b(?:premium|amt|amount)\\s+(?:₹|rs\\.?|inr)?\\s*(\\d[\\d,]*(?:\\.\\d+)?)\\s*(k|lakhs?|l)?\\b")
                .find(raw)?.let { parseScaledNumber(it.groupValues[1], it.groupValues[2]) }
                ?: OfflineChatEngine.extractAmountInternal(raw)?.amount
                ?: return clarify("Include the premium amount (e.g. \"add policy POL-101 Term Plan premium 12000\").")
            val cover = Regex("(?i)\\b(?:cover|sum|assured)\\s+(?:₹|rs\\.?|inr)?\\s*(\\d[\\d,]*(?:\\.\\d+)?)\\s*(k|lakhs?|l|cr)?\\b")
                .find(raw)?.let { parseScaledNumber(it.groupValues[1], it.groupValues[2]) } ?: 0.0
            val tokens = raw
                .replace(Regex("(?i)\\b(add|create|new|insurance|policy|premium|amt|amount|cover|sum|assured|₹|rs\\.?|inr)\\b"), " ")
                .replace(Regex("(?i)\\b\\d[\\d,]*(?:\\.\\d+)?\\s*(?:k|lakhs?|l|cr)\\b"), " ")
                .trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            val polNum = tokens.firstOrNull()?.takeIf { it.any(Char::isDigit) }
                ?: "POL-${(ctx.referenceDate.toEpochDay() % 10000L).toInt()}"
            val subCat = tokens.filterNot { it == polNum || it.all(Char::isDigit) }
                .joinToString(" ").ifBlank { "Insurance" }
            val due = ctx.referenceDate.plusYears(1).format(displayFmt)
            return confirm(
                "Add insurance policy #$polNum ($subCat • premium ${fmt(prem, ctx.privacyMasked)})?",
                OfflineChatAction.AddPolicy(
                    policyNumber = polNum,
                    subCategory = subCat,
                    premiumAmount = prem,
                    sumAssured = cover,
                    dueDate = due,
                    title = "Add Policy • #$polNum",
                    subtitle = "$subCat • ${fmt(prem, ctx.privacyMasked)}/yr • Due $due"
                )
            )
        }

        return null
    }

    private fun parseCategoryCommand(raw: String, lower: String, ctx: OfflineChatContext): OfflineChatReply? {
        if (!Regex("\\b(category|sub ?category|subcategory)\\b").containsMatchIn(lower)) return null

        val isDelete = Regex("\\b(delete|remove)\\b").containsMatchIn(lower)
        val isAdd = Regex("\\b(add|create|new)\\b").containsMatchIn(lower)
        if (!isDelete && !isAdd) return null

        val slashMatch = Regex("(?i)(?:add|create|new|delete|remove)\\s+(?:sub ?)?category\\s+([^/]+?)\\s*/\\s*(.+)$").find(raw)
        val underMatch = Regex("(?i)(?:add|create|new|delete|remove)\\s+(?:sub ?)?category\\s+(.+?)\\s+(?:under|in|to|from)\\s+(.+)$").find(raw)

        val (catName, subName) = when {
            slashMatch != null -> slashMatch.groupValues[1].trim() to slashMatch.groupValues[2].trim()
            underMatch != null -> underMatch.groupValues[2].trim() to underMatch.groupValues[1].trim()
            else -> {
                val tail = raw.replace(Regex("(?i).*\\b(?:sub ?)?category\\b"), "").trim()
                if (isDelete && tail.isNotBlank()) {
                    val foundGroup = ctx.categoryGroups.entries.firstOrNull { (_, subs) ->
                        subs.any { it.equals(tail, true) }
                    }?.key.orEmpty()
                    foundGroup to tail
                } else {
                    "" to tail
                }
            }
        }

        if (catName.isBlank() || subName.isBlank()) {
            val example = if (isDelete) "\"delete category Lifestyle / Gym\"" else "\"add category Lifestyle / Gym\""
            return clarify("Use format $example.")
        }

        return if (isDelete) {
            confirm(
                "Remove \"$subName\" from \"$catName\"?",
                OfflineChatAction.DeleteCategory(
                    categoryName = catName,
                    subCategory = subName,
                    title = "Delete Category",
                    subtitle = "$catName / $subName"
                )
            )
        } else {
            confirm(
                "Add category \"$catName / $subName\"?",
                OfflineChatAction.AddCategory(
                    categoryName = catName,
                    subCategory = subName,
                    title = "Add Category",
                    subtitle = "$catName / $subName"
                )
            )
        }
    }

    private fun parseAccountCommand(raw: String, lower: String, ctx: OfflineChatContext): OfflineChatReply? {
        if (!Regex("\\b(account|bank)\\b").containsMatchIn(lower)) return null

        val isDelete = Regex("\\b(delete|remove)\\b").containsMatchIn(lower)
        val isSave = Regex("\\b(add|create|new|update|edit|rename)\\b").containsMatchIn(lower)
        if (!isDelete && !isSave) return null

        if (isDelete) {
            val acc = ctx.accountNames.firstOrNull { lower.contains(it.lowercase(Locale.ROOT)) }
                ?: return clarify("Specify which bank account to delete (e.g. \"delete account Kotak\").")
            if (!ctx.allowVitalTableManagement) {
                return clarify("Managing bank accounts directly is disabled when connected to the master Sheet.")
            }
            return confirm(
                "Delete bank account \"$acc\"?",
                OfflineChatAction.DeleteAccount(name = acc, title = "Delete Account", subtitle = acc)
            )
        }

        if (!ctx.allowVitalTableManagement) {
            return clarify("Adding or editing accounts directly is disabled for master-Sheet workspaces (open Accounts on Sheet or use non-Sheet account).")
        }

        val existing = ctx.accountNames.firstOrNull { lower.contains(it.lowercase(Locale.ROOT)) }
        val amt = OfflineChatEngine.extractAmountInternal(raw)?.amount ?: ctx.accountBalances[existing] ?: 0.0
        val cleanName = existing ?: raw
            .replace(Regex("(?i)\\b(add|create|new|update|edit|bank|account|opening|balance|₹|rs\\.?|inr)\\b"), " ")
            .replace(Regex("(?i)\\b\\d[\\d,]*(?:\\.\\d+)?\\s*(?:k|lakhs?|l)?\\b"), " ")
            .trim().replace(Regex("\\s+"), " ")
        if (cleanName.length < 2) return clarify("Provide an account name (e.g. \"add account Kotak balance 25000\").")
        return confirm(
            if (existing != null) "Update account \"$cleanName\" balance to ${fmt(amt, ctx.privacyMasked)}?"
            else "Add bank account \"$cleanName\" with balance ${fmt(amt, ctx.privacyMasked)}?",
            OfflineChatAction.SaveAccount(
                oldName = existing,
                name = cleanName,
                openingBalance = amt,
                title = if (existing != null) "Update Account • $cleanName" else "Add Account • $cleanName",
                subtitle = "$cleanName • Balance ${fmt(amt, ctx.privacyMasked)}"
            )
        )
    }

    private fun parseLoanCommand(raw: String, lower: String, ctx: OfflineChatContext): OfflineChatReply? {
        if (!Regex("\\bloans?\\b").containsMatchIn(lower)) return null

        val isDelete = Regex("\\b(delete|remove)\\b").containsMatchIn(lower)
        val isSave = Regex("\\b(add|create|new|update|edit)\\b").containsMatchIn(lower)
        if (!isDelete && !isSave) return null

        if (!ctx.allowVitalTableManagement) {
            return clarify("Direct loan/wallet setup edits are disabled for master-Sheet workspaces.")
        }

        if (isDelete) {
            val ln = ctx.loanNames.firstOrNull { lower.contains(it.lowercase(Locale.ROOT)) }
                ?: return clarify("Specify which loan to delete (e.g. \"delete loan Car Loan\").")
            return confirm(
                "Delete loan \"$ln\"?",
                OfflineChatAction.DeleteLoan(name = ln, title = "Delete Loan", subtitle = ln)
            )
        }

        val existing = ctx.loanNames.firstOrNull { lower.contains(it.lowercase(Locale.ROOT)) }
        val rate = Regex("(?i)(\\d+(?:\\.\\d+)?)\\s*%").find(raw)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: 0.0
        val withoutRate = raw.replace(Regex("(?i)\\d+(?:\\.\\d+)?\\s*%"), " ")
        val amt = OfflineChatEngine.extractAmountInternal(withoutRate)?.amount ?: ctx.loanBalances[existing] ?: 0.0
        val cleanName = existing ?: withoutRate
            .replace(Regex("(?i)\\b(add|create|new|update|edit|loan|balance|outstanding|amount|rate|interest|debt|₹|rs\\.?|inr)\\b"), " ")
            .replace(Regex("(?i)\\b\\d[\\d,]*(?:\\.\\d+)?\\s*(?:k|lakhs?|l)?\\b"), " ")
            .trim().replace(Regex("\\s+"), " ")
        if (cleanName.length < 2) return clarify("Provide a loan name (e.g. \"add loan Car Loan 300000 8.5%\").")
        return confirm(
            if (existing != null) "Update loan \"$cleanName\" (${fmt(amt, ctx.privacyMasked)})?"
            else "Add loan \"$cleanName\" (${fmt(amt, ctx.privacyMasked)})?",
            OfflineChatAction.SaveLoan(
                oldName = existing,
                name = cleanName,
                openingBalance = amt,
                interestRate = rate,
                title = if (existing != null) "Update Loan • $cleanName" else "Add Loan • $cleanName",
                subtitle = "$cleanName • ${fmt(amt, ctx.privacyMasked)}" + if (rate > 0) " @ $rate%" else ""
            )
        )
    }

    private fun parseBudgetCommand(lower: String, ctx: OfflineChatContext): OfflineChatReply? {
        val isCycleDateCmd = Regex("\\b(cycle\\s+(?:start\\s+)?(?:date|day)|billing\\s+day)\\b").containsMatchIn(lower) &&
            Regex("\\b(set|change|update|make)\\b").containsMatchIn(lower)
        val isBudgetCmd = Regex("\\b(set|update|change)\\b.*\\b(cycle\\s+)?budget\\b").containsMatchIn(lower)
        if (!isCycleDateCmd && !isBudgetCmd) return null

        val cy = if (ctx.cycleYear > 2000) ctx.cycleYear else ctx.referenceDate.year
        val cm = if (ctx.cycleMonthNumber in 1..12) ctx.cycleMonthNumber else ctx.referenceDate.monthValue
        val mName = Month.of(cm).getDisplayName(TextStyle.FULL, Locale.US)

        if (isCycleDateCmd) {
            if (!ctx.allowVitalTableManagement) {
                return clarify("Custom cycle start date is only configurable for non-master accounts.")
            }
            val day = Regex("\\b(\\d{1,2})\\b").find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: return clarify("Specify the cycle start day (1–28), e.g. \"set cycle date 1\".")
            val safeDay = FinanceCoreMath.sanitizeCycleStartDay(day)
            return confirm(
                "Set billing cycle start day to the ${safeDay}${daySuffix(safeDay)} of every month?",
                OfflineChatAction.SaveCycleBudget(
                    year = cy,
                    monthNumber = cm,
                    monthName = mName,
                    budget = ctx.cycleBudget,
                    cycleStartDay = safeDay,
                    title = "Update Cycle Start Day → $safeDay",
                    subtitle = "$mName $cy budget stays ${fmt(ctx.cycleBudget, ctx.privacyMasked)}"
                )
            )
        }

        val amt = OfflineChatEngine.extractAmountInternal(lower)?.amount
            ?: return clarify("Specify the budget amount (e.g. \"set budget 45000\").")
        return confirm(
            "Set $mName $cy cycle budget to ${fmt(amt, ctx.privacyMasked)}?",
            OfflineChatAction.SaveCycleBudget(
                year = cy,
                monthNumber = cm,
                monthName = mName,
                budget = amt,
                title = "Set Budget • $mName $cy",
                subtitle = "Budget ${fmt(amt, ctx.privacyMasked)}"
            )
        )
    }

    private fun parseMfCommand(raw: String, lower: String, ctx: OfflineChatContext): OfflineChatReply? {
        if (!Regex("\\b(mf|mutual fund)\\b").containsMatchIn(lower)) return null
        if (!Regex("\\b(add|buy|invest|log|sip|redeem|sell)\\b").containsMatchIn(lower)) return null
        if (!ctx.holdingsEnabled) {
            return clarify("Mutual fund trades are only enabled on the master Sheet account.")
        }

        val isRedeem = Regex("\\b(redeem|sell)\\b").containsMatchIn(lower)
        val unitsExplicit = Regex("(?i)\\bunits?\\s*[:=]?\\s*(\\d+(?:\\.\\d+)?)\\b")
            .find(raw)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
        val navExplicit = Regex("(?i)\\bnav\\s*[:=]?\\s*(\\d+(?:\\.\\d+)?)\\b")
            .find(raw)?.groupValues?.getOrNull(1)?.toDoubleOrNull()

        val cleanedForAmt = raw
            .replace(Regex("(?i)\\bunits?\\s*[:=]?\\s*\\d+(?:\\.\\d+)?\\b"), " ")
            .replace(Regex("(?i)\\bnav\\s*[:=]?\\s*\\d+(?:\\.\\d+)?\\b"), " ")
        val amtRes = OfflineChatEngine.extractAmountInternal(cleanedForAmt)
        val dateRes = OfflineChatEngine.extractDateInternal(amtRes?.remainingText ?: cleanedForAmt, ctx.referenceDate)

        val matchedHolding = ctx.holdings.firstOrNull { lower.contains(it.schemeName.lowercase(Locale.ROOT)) }
        val schemeName = matchedHolding?.schemeName ?: dateRes.remainingText
            .replace(Regex("(?i)\\b(add|buy|invest|log|sip|redeem|sell|mf|mutual|fund|units?|nav|on|for|₹|rs\\.?|inr)\\b"), " ")
            .trim().replace(Regex("\\s+"), " ")

        if (schemeName.length < 2) {
            return clarify("Specify the fund name (e.g. \"add mf 5000 Parag Parikh nav 80\").")
        }

        val nav = navExplicit ?: 0.0
        val amountRaw = amtRes?.amount ?: if (unitsExplicit != null && nav > 0) unitsExplicit * nav else 0.0
        val units = when {
            unitsExplicit != null -> if (isRedeem) -abs(unitsExplicit) else abs(unitsExplicit)
            nav > 0.0 && amountRaw > 0.0 -> {
                val u = kotlin.math.round((amountRaw / nav) * 10000.0) / 10000.0
                if (isRedeem) -u else u
            }
            else -> 0.0
        }
        val finalAmt = if (isRedeem) -abs(amountRaw) else abs(amountRaw)
        if (abs(units) <= 0.0 && abs(finalAmt) <= 0.0) {
            return clarify("Provide amount and NAV or units (e.g. \"add mf 5000 Nifty 50 nav 120\").")
        }
        val dateStr = dateRes.date.format(displayFmt)
        return confirm(
            "Stage MF ${if (isRedeem) "Redeem" else "Buy"} for \"$schemeName\"?",
            OfflineChatAction.AddMfTrade(
                schemeName = schemeName,
                schemeCode = matchedHolding?.schemeCode.orEmpty(),
                schemeId = matchedHolding?.schemeId.orEmpty(),
                amount = finalAmt,
                units = units,
                nav = nav,
                date = dateStr,
                title = "Stage MF Trade • $schemeName",
                subtitle = buildString {
                    append(fmt(abs(finalAmt), ctx.privacyMasked))
                    if (units != 0.0) append(" • ${String.format(Locale.US, "%.3f", units)} u")
                    if (nav > 0) append(" @ ₹$nav")
                }
            )
        )
    }

    private fun findBestSip(lower: String, sips: List<OfflineChatSipSummary>): OfflineChatSipSummary? =
        sips.sortedByDescending { it.fundName.length }.firstOrNull { lower.contains(it.fundName.lowercase(Locale.ROOT)) }
            ?: sips.firstOrNull { sip ->
                val tokens = sip.fundName.lowercase(Locale.ROOT).split(Regex("\\s+")).filter { it.length >= 4 }
                tokens.any { lower.contains(it) }
            }

    private fun findBestCard(lower: String, cards: List<String>): String? =
        cards.sortedByDescending { it.length }.firstOrNull { lower.contains(it.lowercase(Locale.ROOT)) }
            ?: cards.firstOrNull { c ->
                c.lowercase(Locale.ROOT).split(Regex("\\s+")).filter { it.length >= 3 }.any { lower.contains(it) }
            }

    private fun findBestGoal(lower: String, goals: List<OfflineChatGoalSummary>): OfflineChatGoalSummary? =
        goals.sortedByDescending { it.name.length }.firstOrNull { lower.contains(it.name.lowercase(Locale.ROOT)) }
            ?: goals.firstOrNull { g ->
                g.name.lowercase(Locale.ROOT).split(Regex("\\s+")).filter { it.length >= 4 }.any { lower.contains(it) }
            }

    private fun findBestPolicy(lower: String, policies: List<OfflineChatPolicySummary>): OfflineChatPolicySummary? =
        policies.firstOrNull { it.policyNumber.isNotBlank() && lower.contains(it.policyNumber.lowercase(Locale.ROOT)) }
            ?: policies.firstOrNull { p ->
                val sub = p.subCategory.lowercase(Locale.ROOT)
                val cat = p.category.lowercase(Locale.ROOT)
                (sub.length >= 3 && lower.contains(sub)) || (cat.length >= 3 && lower.contains(cat))
            }

    private fun parseScaledNumber(rawNum: String, suffix: String): Double? {
        val base = rawNum.replace(",", "").toDoubleOrNull() ?: return null
        val mult = when (suffix.lowercase(Locale.ROOT)) {
            "k" -> 1_000.0
            "l", "lakh", "lakhs" -> 100_000.0
            "cr" -> 10_000_000.0
            else -> 1.0
        }
        return kotlin.math.round(base * mult * 100.0) / 100.0
    }

    private fun daySuffix(day: Int): String = when {
        day in 11..13 -> "th"
        day % 10 == 1 -> "st"
        day % 10 == 2 -> "nd"
        day % 10 == 3 -> "rd"
        else -> "th"
    }
}
