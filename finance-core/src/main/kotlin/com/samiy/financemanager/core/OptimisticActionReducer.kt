package com.samiy.financemanager.core

import kotlinx.serialization.json.JsonObject
import kotlin.math.abs

data class ParsedGoalMutation(
    val name: String,
    val targetAmount: Double,
    val currentAmount: Double,
    val contributionJson: String
)

data class ParsedPolicyMutation(
    val policyNumber: String,
    val birthDate: String,
    val premiumAmount: Double,
    val lastPaid: String,
    val dueDate: String,
    val lastDate: String,
    val installmentsRemaining: String,
    val subCategory: String,
    val category: String,
    val sumAssured: Double,
    val notes: String
)

data class ParsedCategoryMutation(
    val categoryName: String,
    val subCategory: String
)

data class ParsedAccountMutation(
    val name: String,
    val oldName: String,
    val balance: Double
)

data class ParsedLoanMutation(
    val name: String,
    val oldName: String,
    val balance: Double,
    val interestRate: Double,
    val isDebt: Boolean
)

data class ParsedBudgetMutation(
    val year: Int,
    val monthNumber: Int,
    val monthName: String,
    val budget: Double
)

data class ParsedSipMutation(
    val fundName: String,
    val role: String,
    val currentSip: Double,
    val currentMonth: String,
    val currentStatus: String,
    val nextSip: Double,
    val nextMonth: String,
    val nextStatus: String,
    val bankAccount: String,
    val platform: String
)

data class ParsedMfTxMutation(
    val schemeName: String,
    val schemeId: String,
    val schemeCode: String,
    val date: String,
    val fundCategory: String,
    val fundSubCategory: String,
    val platform: String,
    val subCategory: String,
    val folioNumber: String,
    val amount: Double,
    val actualInvested: Double,
    val units: Double,
    val nav: Double,
    val syncId: String,
    val syncUpdatedAt: String
)

/**
 * Shared action payload parser so Android and Windows Desktop repositories apply identical
 * field fallback rules for local optimistic mutations and peer sync merges.
 */
object OptimisticActionParser {

    fun parseGoal(obj: JsonObject): ParsedGoalMutation? {
        val g = FinanceCoreJson.obj(obj, "goal") ?: obj
        val name = FinanceCoreJson.str(g, "name").trim()
        if (name.isEmpty()) return null
        return ParsedGoalMutation(
            name = name,
            targetAmount = FinanceCoreJson.num(g, "targetAmount"),
            currentAmount = FinanceCoreJson.num(g, "currentAmount"),
            contributionJson = FinanceCoreJson.str(g, "contributionJson", "{}")
        )
    }

    fun parsePolicy(obj: JsonObject): ParsedPolicyMutation? {
        val p = FinanceCoreJson.obj(obj, "policy") ?: obj
        val num = FinanceCoreJson.str(p, "policyNumber").trim()
        if (num.isEmpty()) return null
        return ParsedPolicyMutation(
            policyNumber = num,
            birthDate = FinanceCoreJson.str(p, "birthDate"),
            premiumAmount = FinanceCoreJson.num(p, "premiumAmount"),
            lastPaid = FinanceCoreJson.str(p, "lastPaid"),
            dueDate = FinanceCoreJson.str(p, "dueDate"),
            lastDate = FinanceCoreJson.str(p, "lastDate"),
            installmentsRemaining = FinanceCoreJson.str(p, "installmentsRemaining"),
            subCategory = FinanceCoreJson.str(p, "subCategory"),
            category = FinanceCoreJson.str(p, "category"),
            sumAssured = FinanceCoreJson.num(p, "sumAssured"),
            notes = FinanceCoreJson.str(p, "notes")
        )
    }

    fun parseCategory(obj: JsonObject): ParsedCategoryMutation? {
        val c = FinanceCoreJson.obj(obj, "category") ?: obj
        val cat = FinanceCoreJson.str(c, "categoryName").ifBlank { FinanceCoreJson.str(c, "name") }.trim()
        val sub = FinanceCoreJson.str(c, "subCategory").trim()
        if (cat.isEmpty() || sub.isEmpty()) return null
        return ParsedCategoryMutation(categoryName = cat, subCategory = sub)
    }

    fun parseAccount(obj: JsonObject): ParsedAccountMutation? {
        val a = FinanceCoreJson.obj(obj, "account") ?: obj
        val name = FinanceCoreJson.str(a, "name").trim()
        if (name.isEmpty()) return null
        val oldName = FinanceCoreJson.str(obj, "oldName").ifBlank { name }.trim()
        val bal = FinanceCoreJson.num(a, "openingBalance", FinanceCoreJson.num(a, "currentBalance"))
        return ParsedAccountMutation(name = name, oldName = oldName, balance = bal)
    }

    fun parseLoan(obj: JsonObject): ParsedLoanMutation? {
        val l = FinanceCoreJson.obj(obj, "loan") ?: obj
        val name = FinanceCoreJson.str(l, "name").trim()
        if (name.isEmpty()) return null
        val oldName = FinanceCoreJson.str(obj, "oldName").ifBlank { name }.trim()
        val bal = FinanceCoreJson.num(l, "openingBalance", FinanceCoreJson.num(l, "outstanding"))
        return ParsedLoanMutation(
            name = name,
            oldName = oldName,
            balance = bal,
            interestRate = FinanceCoreJson.num(l, "interestRate"),
            isDebt = FinanceCoreJson.bool(l, "isDebt", true)
        )
    }

    fun parseBudget(obj: JsonObject): ParsedBudgetMutation? {
        val year = FinanceCoreJson.longVal(obj, "year", 0L).toInt()
        val monthNumber = FinanceCoreJson.longVal(obj, "monthNumber", 0L).toInt()
        if (year <= 0 || monthNumber !in 1..12) return null
        return ParsedBudgetMutation(
            year = year,
            monthNumber = monthNumber,
            monthName = FinanceCoreJson.str(obj, "monthName"),
            budget = FinanceCoreJson.num(obj, "budget")
        )
    }

    fun parseCycleStartDay(obj: JsonObject): Int? {
        val raw = FinanceCoreJson.longVal(obj, "cycleStartDay", 0L).toInt()
        return if (raw in 1..28) raw else null
    }

    fun parseSip(obj: JsonObject, existingRole: String = "Core"): ParsedSipMutation? {
        val s = FinanceCoreJson.obj(obj, "sip") ?: obj
        val name = FinanceCoreJson.str(s, "fundName").trim()
        if (name.isEmpty()) return null
        return ParsedSipMutation(
            fundName = name,
            role = FinanceCoreJson.str(s, "role", existingRole.ifBlank { "Core" }),
            currentSip = FinanceCoreJson.num(s, "currentSip"),
            currentMonth = FinanceCoreJson.str(s, "currentMonth"),
            currentStatus = FinanceCoreJson.str(s, "currentStatus", "Not Paid"),
            nextSip = FinanceCoreJson.num(s, "nextSip"),
            nextMonth = FinanceCoreJson.str(s, "nextMonth"),
            nextStatus = FinanceCoreJson.str(s, "nextStatus", "Not Paid"),
            bankAccount = FinanceCoreJson.str(s, "bankAccount"),
            platform = FinanceCoreJson.str(s, "platform", "Groww")
        )
    }

    fun parseMfTransaction(obj: JsonObject): ParsedMfTxMutation? {
        val tx = FinanceCoreJson.obj(obj, "transaction") ?: return null
        val schemeName = FinanceCoreJson.str(tx, "schemeName").trim()
        if (schemeName.isEmpty()) return null
        val units = FinanceCoreJson.num(tx, "units")
        val nav = FinanceCoreJson.num(tx, "nav")
        val rawAmt = FinanceCoreJson.num(tx, "amount")
        val rawActual = FinanceCoreJson.num(tx, "actualInvested").takeIf { it > 0.0 } ?: rawAmt
        return ParsedMfTxMutation(
            schemeName = schemeName,
            schemeId = FinanceCoreJson.str(tx, "schemeId"),
            schemeCode = FinanceCoreJson.str(tx, "schemeCode"),
            date = FinanceCoreJson.str(tx, "date"),
            fundCategory = FinanceCoreJson.str(tx, "fundCategory", "Equity"),
            fundSubCategory = FinanceCoreJson.str(tx, "fundSubCategory", "Small Cap"),
            platform = FinanceCoreJson.str(tx, "platform", "Groww"),
            subCategory = FinanceCoreJson.str(tx, "subCategory", "Mutual Fund"),
            folioNumber = FinanceCoreJson.str(tx, "folioNumber"),
            amount = if (units < 0) -abs(if (rawAmt != 0.0) rawAmt else units * nav) else rawAmt,
            actualInvested = if (units < 0) 0.0 else rawActual,
            units = units,
            nav = nav,
            syncId = FinanceCoreJson.str(tx, "syncId").trim(),
            syncUpdatedAt = FinanceCoreJson.str(tx, "syncUpdatedAt")
        )
    }
}
