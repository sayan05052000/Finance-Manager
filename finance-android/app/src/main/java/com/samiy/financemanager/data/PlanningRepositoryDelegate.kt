package com.samiy.financemanager.data

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.core.SyncProtocol
import com.samiy.financemanager.data.model.CreditCard
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.GoalItem
import com.samiy.financemanager.data.model.InsurancePolicy
import com.samiy.financemanager.data.model.SipItem
import java.text.SimpleDateFormat
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

/**
 * Domain delegate handling optimistic local staging and payload construction for
 * SIPs, Insurance Policies, Credit Cards, and Financial Goals.
 */
object PlanningRepositoryDelegate {

    private val gson = Gson()

    private fun actionPayload(action: String, block: JsonObject.() -> Unit): String {
        val root = JsonObject().apply {
            addProperty("action", action)
            block()
        }
        return gson.toJson(root)
    }

    @JvmStatic
    fun updateSipStatus(fundName: String?, targetMonth: String?, status: String?): FinanceRepository.LocalRawActionBuilder =
        object : FinanceRepository.LocalRawActionBuilder {
            override fun validate(currentDb: FinanceDatabase?): String? {
                if (fundName.isNullOrBlank()) return "Fund name cannot be empty"
                val sips = currentDb?.sips ?: return "No SIPs found in database"
                val found = sips.firstOrNull { it?.fundName?.trim().equals(fundName.trim(), ignoreCase = true) }
                    ?: return "SIP for fund '$fundName' not found in current database"
                val isNext = "next".equals(targetMonth, ignoreCase = true)
                val currentStatus = if (isNext) found.nextStatus else found.currentStatus
                if (status != null && status.equals(currentStatus, ignoreCase = true)) {
                    return "SIP for $fundName (${if (isNext) "next" else "current"} month) is already $status"
                }
                return null
            }

            override fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String {
                val isNext = "next".equals(targetMonth, ignoreCase = true)
                currentDb.sips?.firstOrNull { it?.fundName?.trim().equals(fundName!!.trim(), ignoreCase = true) }?.apply {
                    val safeStatus = status ?: ""
                    if (isNext) nextStatus = safeStatus else currentStatus = safeStatus
                    syncUpdatedAt = SyncProtocol.nowIsoUtc()
                }
                return actionPayload("updateSipStatus") {
                    addProperty("fundName", fundName)
                    addProperty("targetMonth", targetMonth)
                    addProperty("status", status)
                }
            }
        }

    @JvmStatic
    fun updateSip(updatedSip: SipItem?): FinanceRepository.LocalRawActionBuilder =
        object : FinanceRepository.LocalRawActionBuilder {
            override fun validate(currentDb: FinanceDatabase?): String? {
                if (updatedSip == null || updatedSip.fundName.isNullOrBlank()) return "SIP fund name is required"
                val sips = currentDb?.sips ?: return "No SIPs found in database"
                val found = sips.any { it?.fundName?.trim().equals(updatedSip.fundName.trim(), ignoreCase = true) }
                if (!found) return "SIP for '${updatedSip.fundName}' does not exist"
                if (updatedSip.currentSip < 0 || updatedSip.nextSip < 0) return "SIP amount cannot be negative"
                return null
            }

            override fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String {
                val nowIso = SyncProtocol.nowIsoUtc()
                currentDb.sips?.firstOrNull { it?.fundName?.trim().equals(updatedSip!!.fundName.trim(), ignoreCase = true) }?.apply {
                    currentSip = updatedSip!!.currentSip
                    currentMonth = updatedSip.currentMonth
                    currentStatus = updatedSip.currentStatus
                    nextSip = updatedSip.nextSip
                    nextMonth = updatedSip.nextMonth
                    nextStatus = updatedSip.nextStatus
                    bankAccount = updatedSip.bankAccount
                    platform = updatedSip.platform
                    syncUpdatedAt = nowIso
                }
                val target = updatedSip!!
                return actionPayload("updateSip") {
                    add("sip", JsonObject().apply {
                        addProperty("fundName", target.fundName)
                        addProperty("currentSip", target.currentSip)
                        addProperty("currentMonth", target.currentMonth)
                        addProperty("currentStatus", target.currentStatus)
                        addProperty("nextSip", target.nextSip)
                        addProperty("nextMonth", target.nextMonth)
                        addProperty("nextStatus", target.nextStatus)
                        addProperty("bankAccount", target.bankAccount)
                        addProperty("platform", target.platform)
                    })
                }
            }
        }

    @JvmStatic
    fun addSip(newSip: SipItem?): FinanceRepository.LocalRawActionBuilder =
        object : FinanceRepository.LocalRawActionBuilder {
            override fun validate(currentDb: FinanceDatabase?): String? {
                if (newSip == null || newSip.fundName.isNullOrBlank()) return "SIP fund name is required"
                val exists = currentDb?.sips?.any {
                    it?.fundName?.trim().equals(newSip.fundName.trim(), ignoreCase = true)
                } == true
                if (exists) return "A SIP for fund '${newSip.fundName}' already exists"
                if (newSip.currentSip < 0) return "SIP amount cannot be negative"
                return null
            }

            override fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String {
                val target = newSip!!
                if (target.syncId.isNullOrBlank()) target.syncId = SyncProtocol.newSyncId()
                target.syncUpdatedAt = SyncProtocol.nowIsoUtc()
                if (currentDb.sips == null) currentDb.sips = ArrayList()
                currentDb.sips.add(target)
                return actionPayload("addSip") {
                    add("sip", JsonObject().apply {
                        addProperty("fundName", target.fundName)
                        addProperty("role", target.role)
                        addProperty("currentSip", target.currentSip)
                        addProperty("currentMonth", target.currentMonth)
                        addProperty("currentStatus", target.currentStatus)
                        addProperty("nextSip", target.nextSip)
                        addProperty("nextMonth", target.nextMonth)
                        addProperty("nextStatus", target.nextStatus)
                        addProperty("bankAccount", target.bankAccount)
                        addProperty("platform", target.platform)
                        addProperty("syncId", target.syncId)
                        addProperty("syncUpdatedAt", target.syncUpdatedAt)
                    })
                }
            }
        }

    @JvmStatic
    fun deleteSip(fundName: String?): FinanceRepository.LocalRawActionBuilder =
        object : FinanceRepository.LocalRawActionBuilder {
            override fun validate(currentDb: FinanceDatabase?): String? {
                if (fundName.isNullOrBlank()) return "SIP fund name is required"
                val sips = currentDb?.sips ?: return "No SIPs found in database"
                val found = sips.any { it?.fundName?.trim().equals(fundName.trim(), ignoreCase = true) }
                return if (!found) "SIP for '$fundName' does not exist or was already deleted" else null
            }

            override fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String {
                val it = currentDb.sips.iterator()
                while (it.hasNext()) {
                    val s = it.next()
                    if (s?.fundName?.trim().equals(fundName!!.trim(), ignoreCase = true)) {
                        it.remove()
                        break
                    }
                }
                return actionPayload("deleteSip") {
                    addProperty("fundName", fundName)
                }
            }
        }

    @JvmStatic
    fun updatePolicy(updatedPolicy: InsurancePolicy?): FinanceRepository.LocalRawActionBuilder =
        object : FinanceRepository.LocalRawActionBuilder {
            override fun validate(currentDb: FinanceDatabase?): String? {
                if (updatedPolicy == null || updatedPolicy.policyNumber.isNullOrBlank()) return "Policy number is required"
                val policies = currentDb?.insurance ?: return "No policies found in database"
                val found = policies.any { it?.policyNumber?.equals(updatedPolicy.policyNumber.trim(), ignoreCase = true) == true }
                return if (!found) "Policy '${updatedPolicy.policyNumber}' does not exist in database" else null
            }

            override fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String {
                val target = updatedPolicy!!
                val nowIso = SyncProtocol.nowIsoUtc()
                currentDb.insurance?.firstOrNull { it?.policyNumber?.equals(target.policyNumber.trim(), ignoreCase = true) == true }?.apply {
                    lastPaid = target.lastPaid
                    dueDate = target.dueDate
                    if ("0".equals(target.installmentsRemaining?.trim(), ignoreCase = false)) {
                        installmentsRemaining = "0"
                    } else if (!installmentsRemaining.isNullOrBlank()) {
                        installmentsRemaining.trim().toIntOrNull()?.let { cur ->
                            if (cur > 0) installmentsRemaining = (cur - 1).toString()
                        }
                    }
                    syncUpdatedAt = nowIso
                }
                return actionPayload("updatePolicy") {
                    add("policy", JsonObject().apply {
                        addProperty("policyNumber", target.policyNumber)
                        addProperty("lastPaid", target.lastPaid)
                        addProperty("dueDate", target.dueDate)
                        if ("0" == target.installmentsRemaining?.trim()) {
                            addProperty("installmentsRemaining", "0")
                        }
                    })
                }
            }
        }

    @JvmStatic
    fun addPolicy(newPolicy: InsurancePolicy?): FinanceRepository.LocalRawActionBuilder =
        object : FinanceRepository.LocalRawActionBuilder {
            override fun validate(currentDb: FinanceDatabase?): String? {
                if (newPolicy == null || newPolicy.policyNumber.isNullOrBlank()) return "Policy number is required"
                val exists = currentDb?.insurance?.any {
                    it?.policyNumber?.equals(newPolicy.policyNumber.trim(), ignoreCase = true) == true
                } == true
                return if (exists) "A policy with number '${newPolicy.policyNumber}' already exists" else null
            }

            override fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String {
                val target = newPolicy!!
                if (target.syncId.isNullOrBlank()) target.syncId = SyncProtocol.newSyncId()
                target.syncUpdatedAt = SyncProtocol.nowIsoUtc()
                if (currentDb.insurance == null) currentDb.insurance = ArrayList()
                currentDb.insurance.add(target)
                return actionPayload("addPolicy") {
                    add("policy", JsonObject().apply {
                        addProperty("policyNumber", target.policyNumber)
                        addProperty("birthDate", target.birthDate ?: "05/05/2000")
                        addProperty("premiumAmount", target.premiumAmount)
                        addProperty("lastPaid", target.lastPaid)
                        addProperty("dueDate", target.dueDate)
                        addProperty("lastDate", target.lastDate ?: "")
                        addProperty("installmentsRemaining", target.installmentsRemaining ?: "")
                        addProperty("subCategory", target.subCategory ?: "LIC Policies")
                        addProperty("category", target.category ?: "Savings")
                        addProperty("id", target.id ?: "")
                        addProperty("password", target.password ?: "")
                        addProperty("sumAssured", target.sumAssured)
                        addProperty("notes", target.notes ?: "")
                        addProperty("syncId", target.syncId)
                        addProperty("syncUpdatedAt", target.syncUpdatedAt)
                    })
                }
            }
        }

    @JvmStatic
    fun addCreditCard(newCard: CreditCard?): FinanceRepository.LocalRawActionBuilder =
        object : FinanceRepository.LocalRawActionBuilder {
            override fun validate(currentDb: FinanceDatabase?): String? {
                if (newCard == null || newCard.cardName.isNullOrBlank()) return "Credit card name is required"
                val exists = currentDb?.creditCards?.any {
                    it?.cardName?.trim().equals(newCard.cardName.trim(), ignoreCase = true)
                } == true
                return if (exists) "A credit card named '${newCard.cardName}' already exists" else null
            }

            override fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String {
                val target = newCard!!
                if (target.syncId.isNullOrBlank()) target.syncId = SyncProtocol.newSyncId()
                target.syncUpdatedAt = SyncProtocol.nowIsoUtc()
                target.status = if (target.billedAmount > 0.01) "Unpaid" else "Paid"
                if (currentDb.creditCards == null) currentDb.creditCards = ArrayList()
                currentDb.creditCards.add(target)
                return actionPayload("addCreditCard") {
                    add("card", JsonObject().apply {
                        addProperty("cardName", target.cardName)
                        addProperty("dueDate", target.dueDate)
                        addProperty("billedAmount", target.billedAmount)
                        addProperty("syncId", target.syncId)
                        addProperty("syncUpdatedAt", target.syncUpdatedAt)
                    })
                }
            }
        }

    @JvmStatic
    fun updateCreditCard(updatedCard: CreditCard?): FinanceRepository.LocalRawActionBuilder =
        object : FinanceRepository.LocalRawActionBuilder {
            override fun validate(currentDb: FinanceDatabase?): String? {
                if (updatedCard == null || updatedCard.cardName.isNullOrBlank()) return "Credit card name is required"
                val cards = currentDb?.creditCards ?: return "No credit cards found in database"
                val found = cards.any { it?.cardName?.trim().equals(updatedCard.cardName.trim(), ignoreCase = true) }
                return if (!found) "Credit card '${updatedCard.cardName}' does not exist in database" else null
            }

            override fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String {
                val target = updatedCard!!
                val nowIso = SyncProtocol.nowIsoUtc()
                currentDb.creditCards?.firstOrNull {
                    it?.cardName?.trim().equals(target.cardName.trim(), ignoreCase = true)
                }?.apply {
                    dueDate = target.dueDate
                    billedAmount = target.billedAmount
                    status = if (target.billedAmount > 0.01) "Unpaid" else "Paid"
                    syncUpdatedAt = nowIso
                }
                return actionPayload("updateCreditCard") {
                    add("card", JsonObject().apply {
                        addProperty("cardName", target.cardName)
                        addProperty("dueDate", target.dueDate)
                        addProperty("billedAmount", target.billedAmount)
                    })
                }
            }
        }

    @JvmStatic
    fun markCreditCardBillGenerated(card: CreditCard?): FinanceRepository.LocalRawActionBuilder =
        object : FinanceRepository.LocalRawActionBuilder {
            private var unbilledToBill = 0.0

            override fun validate(currentDb: FinanceDatabase?): String? {
                if (card == null || card.cardName.isNullOrBlank()) return "Credit card name is required"
                val cards = currentDb?.creditCards ?: return "No credit cards found in database"
                val found = cards.firstOrNull { it?.cardName?.trim().equals(card.cardName.trim(), ignoreCase = true) }
                    ?: return "Credit card '${card.cardName}' does not exist in database"
                if (found.unbilledAmount <= 0) {
                    return "Credit card '${card.cardName}' has no unbilled amount (current unbilled: 0)"
                }
                unbilledToBill = found.unbilledAmount
                return null
            }

            override fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String {
                val nowIso = SyncProtocol.nowIsoUtc()
                currentDb.creditCards?.firstOrNull {
                    it?.cardName?.trim().equals(card!!.cardName.trim(), ignoreCase = true)
                }?.apply {
                    billedAmount += unbilledToBill
                    unbilledAmount = 0.0
                    status = if (billedAmount > 0.01) "Unpaid" else "Paid"
                    syncUpdatedAt = nowIso
                }
                return actionPayload("markCreditCardBillGenerated") {
                    add("card", JsonObject().apply {
                        addProperty("cardName", card!!.cardName)
                        addProperty("unbilledAmount", unbilledToBill)
                    })
                }
            }
        }

    @JvmStatic
    fun markCreditCardPaid(cardToPay: CreditCard?): FinanceRepository.LocalRawActionBuilder =
        object : FinanceRepository.LocalRawActionBuilder {
            override fun validate(currentDb: FinanceDatabase?): String? {
                if (cardToPay == null || cardToPay.cardName.isNullOrBlank()) return "Credit card name is required"
                val cards = currentDb?.creditCards ?: return "No credit cards found in database"
                val found = cards.firstOrNull { it?.cardName?.trim().equals(cardToPay.cardName.trim(), ignoreCase = true) }
                    ?: return "Credit card '${cardToPay.cardName}' does not exist in database"
                return if (found.billedAmount <= 0) {
                    "Credit card '${cardToPay.cardName}' is already paid (billed amount is 0)"
                } else null
            }

            override fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String {
                val todayStr = SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date())
                val nowIso = SyncProtocol.nowIsoUtc()
                currentDb.creditCards?.firstOrNull {
                    it?.cardName?.trim().equals(cardToPay!!.cardName.trim(), ignoreCase = true)
                }?.apply {
                    billedAmount = 0.0
                    status = "Paid"
                    lastPaid = todayStr
                    if (!dueDate.isNullOrBlank()) {
                        FinanceCoreMath.parseFlexibleDate(dueDate)?.let { parsedDue ->
                            dueDate = parsedDue.plusMonths(1).format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US))
                        }
                    }
                    syncUpdatedAt = nowIso
                }
                return actionPayload("markCreditCardPaid") {
                    add("card", JsonObject().apply {
                        addProperty("cardName", cardToPay!!.cardName)
                    })
                }
            }
        }

    @JvmStatic
    fun addGoal(newGoal: GoalItem?): FinanceRepository.LocalRawActionBuilder =
        object : FinanceRepository.LocalRawActionBuilder {
            override fun validate(currentDb: FinanceDatabase?): String? {
                if (newGoal == null || newGoal.name.isNullOrBlank()) return "Goal name is required"
                val goals = currentDb?.goals
                if (goals != null) {
                    if (goals.any { it?.name?.trim().equals(newGoal.name.trim(), ignoreCase = true) }) {
                        return "A goal named '${newGoal.name}' already exists"
                    }
                    CalculationEngine.validateGoalAllocations(newGoal, goals)?.let { return it }
                }
                return null
            }

            override fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String {
                val target = newGoal!!
                if (target.syncId.isNullOrBlank()) target.syncId = SyncProtocol.newSyncId()
                target.syncUpdatedAt = SyncProtocol.nowIsoUtc()
                if (currentDb.goals == null) currentDb.goals = ArrayList()
                currentDb.goals.add(target)
                return actionPayload("addGoal") {
                    add("goal", JsonObject().apply {
                        addProperty("name", target.name)
                        addProperty("targetAmount", target.targetAmount)
                        addProperty("currentAmount", target.currentAmount)
                        addProperty("contributionJson", target.contributionJson ?: "{}")
                        addProperty("syncId", target.syncId)
                        addProperty("syncUpdatedAt", target.syncUpdatedAt)
                    })
                }
            }
        }

    @JvmStatic
    fun updateGoal(oldGoalName: String?, updatedGoal: GoalItem?): FinanceRepository.LocalRawActionBuilder =
        object : FinanceRepository.LocalRawActionBuilder {
            override fun validate(currentDb: FinanceDatabase?): String? {
                if (updatedGoal == null || updatedGoal.name.isNullOrBlank()) return "Goal name is required"
                if (oldGoalName.isNullOrBlank()) return "Original goal name is required"
                val goals = currentDb?.goals ?: return "No goals found in database"
                var foundOld = false
                val otherGoals = ArrayList<GoalItem>()
                for (existing in goals) {
                    val nm = existing?.name ?: continue
                    if (nm.trim().equals(oldGoalName.trim(), ignoreCase = true)) {
                        foundOld = true
                    } else {
                        otherGoals.add(existing)
                        if (nm.trim().equals(updatedGoal.name.trim(), ignoreCase = true)) {
                            return "A goal named '${updatedGoal.name}' already exists"
                        }
                    }
                }
                if (!foundOld) return "Goal '$oldGoalName' does not exist in database"
                return CalculationEngine.validateGoalAllocations(updatedGoal, otherGoals)
            }

            override fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String {
                val target = updatedGoal!!
                val nowIso = SyncProtocol.nowIsoUtc()
                currentDb.goals?.firstOrNull {
                    it?.name?.trim().equals(oldGoalName!!.trim(), ignoreCase = true)
                }?.apply {
                    name = target.name
                    targetAmount = target.targetAmount
                    currentAmount = target.currentAmount
                    contributionJson = target.contributionJson ?: "{}"
                    syncUpdatedAt = nowIso
                }
                return actionPayload("updateGoal") {
                    addProperty("oldName", oldGoalName)
                    add("goal", JsonObject().apply {
                        addProperty("name", target.name)
                        addProperty("targetAmount", target.targetAmount)
                        addProperty("currentAmount", target.currentAmount)
                        addProperty("contributionJson", target.contributionJson ?: "{}")
                    })
                }
            }
        }

    @JvmStatic
    fun deleteGoal(goalName: String?): FinanceRepository.LocalRawActionBuilder =
        object : FinanceRepository.LocalRawActionBuilder {
            override fun validate(currentDb: FinanceDatabase?): String? {
                if (goalName.isNullOrBlank()) return "Goal name is required"
                val goals = currentDb?.goals ?: return "No goals found in database"
                val found = goals.any { it?.name?.trim().equals(goalName.trim(), ignoreCase = true) }
                return if (!found) "Goal '$goalName' does not exist or was already deleted" else null
            }

            override fun buildActionJsonAndApplyOptimistic(currentDb: FinanceDatabase): String {
                val it = currentDb.goals.iterator()
                while (it.hasNext()) {
                    val g = it.next()
                    if (g?.name?.trim().equals(goalName!!.trim(), ignoreCase = true)) {
                        it.remove()
                        break
                    }
                }
                return actionPayload("deleteGoal") {
                    addProperty("name", goalName)
                }
            }
        }
}
