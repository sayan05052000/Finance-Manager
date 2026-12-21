package com.samiy.financemanager.data

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.samiy.financemanager.BuildConfig
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.core.AmfiNavEngine
import com.samiy.financemanager.core.FinanceCoreJson
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.core.GoogleDriveSyncClient
import com.samiy.financemanager.core.OptimisticActionParser
import com.samiy.financemanager.core.PeerSyncBundle
import com.samiy.financemanager.core.PeerSyncMergeResult
import com.samiy.financemanager.core.PeerSyncProtocol
import com.samiy.financemanager.core.PendingSyncState
import com.samiy.financemanager.core.PinCredential
import com.samiy.financemanager.core.SyncProtocol
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject as KxJsonObject
import kotlinx.serialization.json.JsonPrimitive as KxJsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.samiy.financemanager.data.local.EncryptedCacheHelper
import com.samiy.financemanager.data.local.OfflineSyncBridge
import com.samiy.financemanager.data.model.Account
import com.samiy.financemanager.data.model.BudgetItem
import com.samiy.financemanager.data.model.CategoryItem
import com.samiy.financemanager.data.model.CreditCard
import com.samiy.financemanager.data.model.CurrentCycle
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.GoalItem
import com.samiy.financemanager.data.model.InsurancePolicy
import com.samiy.financemanager.data.model.Loan
import com.samiy.financemanager.data.model.MutualFundTransaction
import com.samiy.financemanager.data.model.SipItem
import com.samiy.financemanager.data.model.Transaction
import com.samiy.financemanager.data.remote.OkHttpGasClient
import com.samiy.financemanager.widget.BudgetWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.IOException
import java.net.URLEncoder
import java.util.Collections
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.round

internal fun FinanceRepository.applyPendingDeltaToDatabaseInternal(db: FinanceDatabase, delta: PendingSyncState) {
        if (delta.isEmpty()) return

        // 1. Tombstones
        for (tomb in delta.tombstones) {
            if (tomb.entityType.equals("goal", true)) {
                db.goals?.removeAll { it != null && it.name.trim().equals(tomb.name.trim(), true) }
            } else {
                val list = db.transactions ?: continue
                val target = list.firstOrNull {
                    it != null && (
                        (SyncProtocol.isValidSyncId(tomb.syncId) && it.syncId.equals(tomb.syncId, true)) ||
                            (tomb.id != 0L && it.id == tomb.id)
                        )
                }
                if (target != null) {
                    val revNet = -computeTransactionNet(target)
                    OptimisticDatabaseMutator.applyTransactionEntityBalances(db, target, revNet)
                    val card = target.taggedCreditCard.orEmpty().trim()
                    if (card.isNotEmpty()) {
                        revertCreditCardTransactionEffect(db, card, target)
                    }
                    list.remove(target)
                }
            }
        }

        // 2. Dirty transactions (add or edit)
        if (db.transactions == null) db.transactions = ArrayList()
        val txList = db.transactions!!
        val cycleDay = if (GoogleAuthManager.getInstance(appContext).isSheetAuthorized) {
            FinanceCoreMath.DEFAULT_CYCLE_START_DAY
        } else {
            FinanceCoreMath.sanitizeCycleStartDay(db.cycleStartDay)
        }
        for (raw in delta.dirtyTransactions) {
            val obj = FinanceCoreJson.parseObjectOrNull(raw) ?: continue
            val syncId = FinanceCoreJson.str(obj, "syncId").trim()
            val txId = FinanceCoreJson.longVal(obj, "id", 0L)
            val dateStr = FinanceCoreJson.str(obj, "date", FinanceCoreMath.todayIstString())
            val parsed = FinanceCoreMath.parseFlexibleDate(dateStr) ?: FinanceCoreMath.currentIstDate()
            val (cycY, cycM) = FinanceCoreMath.cycleForDate(parsed, cycleDay)
            val creditVal = FinanceCoreJson.num(obj, "credit")
            val dwsVal = FinanceCoreJson.num(obj, "debitWithoutSign")
            val debitVal = if (obj.containsKey("debit")) FinanceCoreJson.num(obj, "debit") else -dwsVal
            val netVal = if (obj.containsKey("net")) FinanceCoreJson.num(obj, "net") else (creditVal - dwsVal)
            val accVal = FinanceCoreJson.str(obj, "account")
            val loanVal = FinanceCoreJson.str(obj, "loans")
            val taggedCard = FinanceCoreJson.str(obj, "taggedCreditCard")
            val effUnbilled = (obj["isEffectingUnbilled"] as? KxJsonPrimitive)?.content?.toBooleanStrictOrNull() ?: true
            val ccTarget = FinanceCoreJson.str(obj, "ccOffsetTarget", if (effUnbilled) "unbilled" else "billed")

            val existing = txList.firstOrNull {
                it != null && (
                    (SyncProtocol.isValidSyncId(syncId) && it.syncId.equals(syncId, true)) ||
                        (txId != 0L && it.id == txId)
                    )
            }
            if (existing != null) {
                val oldNet = computeTransactionNet(existing)
                OptimisticDatabaseMutator.applyTransactionEntityBalances(db, existing, -oldNet)
                val oldCard = existing.taggedCreditCard.orEmpty().trim()
                if (oldCard.isNotEmpty()) revertCreditCardTransactionEffect(db, oldCard, existing)

                existing.date = dateStr
                existing.credit = creditVal
                existing.debit = debitVal
                existing.debitWithoutSign = dwsVal
                existing.net = netVal
                existing.subCategory = FinanceCoreJson.str(obj, "subCategory", existing.subCategory)
                existing.type = FinanceCoreJson.str(obj, "type", existing.type)
                existing.loans = loanVal
                existing.account = accVal
                existing.year = cycY
                existing.month = cycM
                existing.description = FinanceCoreJson.str(obj, "description")
                existing.taggedCreditCard = taggedCard
                existing.isEffectingUnbilled = effUnbilled
                existing.ccOffsetTarget = ccTarget
                if (syncId.isNotBlank()) existing.syncId = syncId
                existing.syncUpdatedAt = FinanceCoreJson.str(obj, "syncUpdatedAt", SyncProtocol.nowIsoUtc())
                existing.syncState = SyncProtocol.SYNC_STATE_DIRTY

                OptimisticDatabaseMutator.applyTransactionEntityBalances(db, existing, netVal)
                if (taggedCard.isNotBlank()) applyCreditCardTransactionEffect(db, taggedCard, existing)
            } else {
                val localTx = Transaction().apply {
                    id = if (txId != 0L) txId else -System.currentTimeMillis()
                    date = dateStr
                    credit = creditVal
                    debit = debitVal
                    debitWithoutSign = dwsVal
                    net = netVal
                    subCategory = FinanceCoreJson.str(obj, "subCategory")
                    type = FinanceCoreJson.str(obj, "type", "Expense")
                    loans = loanVal
                    account = accVal
                    year = cycY
                    month = cycM
                    description = FinanceCoreJson.str(obj, "description")
                    taggedCreditCard = taggedCard
                    isEffectingUnbilled = effUnbilled
                    ccOffsetTarget = ccTarget
                    this.syncId = syncId
                    syncUpdatedAt = FinanceCoreJson.str(obj, "syncUpdatedAt", SyncProtocol.nowIsoUtc())
                    syncState = SyncProtocol.SYNC_STATE_DIRTY
                }
                OptimisticDatabaseMutator.applyTransactionEntityBalances(db, localTx, netVal)
                if (taggedCard.isNotBlank()) applyCreditCardTransactionEffect(db, taggedCard, localTx)
                txList.add(0, localTx)
            }
        }

        // 3. Raw actions (MF, SIP, Card, Goal, Policy)
        for (raw in delta.rawActions) {
            val obj = FinanceCoreJson.parseObjectOrNull(raw) ?: continue
            val act = FinanceCoreJson.str(obj, "action")
            applyRawActionToDatabaseInternal(db, act, obj)
        }
    }

    private fun FinanceRepository.applyRawActionToDatabaseInternal(db: FinanceDatabase, action: String, obj: KxJsonObject) {
        when (action) {
            "addMutualFundTransaction" -> {
                val parsed = OptimisticActionParser.parseMfTransaction(obj) ?: return
                val mfList = db.mutualFundTransactions
                if (SyncProtocol.isValidSyncId(parsed.syncId) && mfList.any { it.syncId.equals(parsed.syncId, true) }) return
                val mfTx = MutualFundTransaction().apply {
                    schemeName = parsed.schemeName
                    schemeId = parsed.schemeId
                    schemeCode = parsed.schemeCode
                    date = parsed.date
                    fundCategory = parsed.fundCategory
                    fundSubCategory = parsed.fundSubCategory
                    platform = parsed.platform
                    subCategory = parsed.subCategory
                    folioNumber = parsed.folioNumber
                    amount = parsed.amount
                    actualInvested = parsed.actualInvested
                    units = parsed.units
                    nav = parsed.nav
                    currentNav = parsed.nav
                    syncId = parsed.syncId
                    syncUpdatedAt = parsed.syncUpdatedAt
                }
                mfList.add(0, mfTx)
                applyMfTxEffectToHoldings(db, mfTx, false)
            }
            "deleteMutualFundTransaction" -> {
                val txObj = FinanceCoreJson.obj(obj, "transaction")
                val sid = FinanceCoreJson.str(txObj, "syncId").ifBlank { FinanceCoreJson.str(obj, "syncId") }.trim()
                val mfList = db.mutualFundTransactions ?: return
                val match = mfList.firstOrNull {
                    it != null && SyncProtocol.isValidSyncId(sid) && it.syncId.equals(sid, true)
                } ?: return
                applyMfTxEffectToHoldings(db, match, true)
                mfList.remove(match)
            }
            "addSip", "updateSip" -> {
                val s = FinanceCoreJson.obj(obj, "sip") ?: obj
                val name = FinanceCoreJson.str(s, "fundName").trim()
                if (name.isBlank()) return
                if (db.sips == null) db.sips = ArrayList()
                val existing = db.sips!!.firstOrNull { it != null && it.fundName.trim().equals(name, true) }
                val target = existing ?: SipItem().also { db.sips!!.add(it) }
                target.apply {
                    fundName = name
                    role = FinanceCoreJson.str(s, "role", role.ifBlank { "Core" })
                    currentSip = FinanceCoreJson.num(s, "currentSip")
                    currentMonth = FinanceCoreJson.str(s, "currentMonth")
                    currentStatus = FinanceCoreJson.str(s, "currentStatus", "Not Paid")
                    nextSip = FinanceCoreJson.num(s, "nextSip")
                    nextMonth = FinanceCoreJson.str(s, "nextMonth")
                    nextStatus = FinanceCoreJson.str(s, "nextStatus", "Not Paid")
                    bankAccount = FinanceCoreJson.str(s, "bankAccount")
                    platform = FinanceCoreJson.str(s, "platform", "Groww")
                    syncUpdatedAt = SyncProtocol.nowIsoUtc()
                }
            }
            "updateSipStatus" -> {
                val name = FinanceCoreJson.str(obj, "fundName").trim()
                val targetMonth = FinanceCoreJson.str(obj, "targetMonth")
                val status = FinanceCoreJson.str(obj, "status")
                val cur = FinanceCoreJson.str(obj, "currentStatus")
                val nxt = FinanceCoreJson.str(obj, "nextStatus")
                db.sips?.firstOrNull { it != null && it.fundName.trim().equals(name, true) }?.apply {
                    if (status.isNotBlank()) {
                        if ("next".equals(targetMonth, true)) nextStatus = status else currentStatus = status
                    } else {
                        if (cur.isNotBlank()) currentStatus = cur
                        if (nxt.isNotBlank()) nextStatus = nxt
                    }
                    syncUpdatedAt = SyncProtocol.nowIsoUtc()
                }
            }
            "deleteSip" -> {
                val name = FinanceCoreJson.str(obj, "fundName").trim()
                db.sips?.removeAll { it != null && it.fundName.trim().equals(name, true) }
            }
            "addCreditCard", "updateCreditCard" -> {
                val c = FinanceCoreJson.obj(obj, "card") ?: obj
                val name = FinanceCoreJson.str(c, "cardName").trim()
                if (name.isBlank()) return
                if (db.creditCards == null) db.creditCards = ArrayList()
                val billed = FinanceCoreJson.num(c, "billedAmount")
                val unbilled = FinanceCoreJson.num(c, "unbilledAmount")
                val due = FinanceCoreJson.str(c, "dueDate")
                val st = FinanceCoreJson.str(c, "status", if (billed <= 0.01) "Paid" else "Unpaid")
                val existing = db.creditCards!!.firstOrNull { it != null && it.cardName.trim().equals(name, true) }
                if (existing != null) {
                    existing.billedAmount = billed
                    if (due.isNotBlank()) existing.dueDate = due
                    existing.status = st
                    existing.syncUpdatedAt = SyncProtocol.nowIsoUtc()
                } else {
                    db.creditCards!!.add(CreditCard(0, name, billed, unbilled, due, "", st))
                }
            }
            "markCreditCardBillGenerated" -> {
                val c = FinanceCoreJson.obj(obj, "card") ?: obj
                val name = FinanceCoreJson.str(c, "cardName").trim()
                db.creditCards?.firstOrNull { it != null && it.cardName.trim().equals(name, true) }?.apply {
                    billedAmount += unbilledAmount
                    unbilledAmount = 0.0
                    status = if (billedAmount <= 0.01) "Paid" else "Unpaid"
                    syncUpdatedAt = SyncProtocol.nowIsoUtc()
                }
            }
            "markCreditCardPaid" -> {
                val c = FinanceCoreJson.obj(obj, "card") ?: obj
                val name = FinanceCoreJson.str(c, "cardName").trim()
                val nextDue = FinanceCoreJson.str(c, "nextDueDate").ifBlank { FinanceCoreJson.str(obj, "nextDueDate") }
                db.creditCards?.firstOrNull { it != null && it.cardName.trim().equals(name, true) }?.apply {
                    billedAmount = 0.0
                    if (nextDue.isNotBlank()) dueDate = nextDue
                    status = "Paid"
                    syncUpdatedAt = SyncProtocol.nowIsoUtc()
                }
            }
            "addGoal", "updateGoal" -> {
                val parsed = OptimisticActionParser.parseGoal(obj) ?: return
                val oldName = FinanceCoreJson.str(obj, "oldName").ifBlank { parsed.name }.trim()
                val existing = db.goals.firstOrNull {
                    it.name.trim().equals(oldName, true) || it.name.trim().equals(parsed.name, true)
                }
                val target = existing ?: GoalItem().also { db.goals.add(it) }
                target.apply {
                    name = parsed.name
                    targetAmount = parsed.targetAmount
                    currentAmount = parsed.currentAmount
                    contributionJson = parsed.contributionJson
                    syncUpdatedAt = SyncProtocol.nowIsoUtc()
                }
            }
            "deleteGoal" -> {
                val name = FinanceCoreJson.str(obj, "name").trim()
                db.goals.removeAll { it.name.trim().equals(name, true) }
            }
            "addPolicy", "updatePolicy" -> {
                val parsed = OptimisticActionParser.parsePolicy(obj) ?: return
                val existing = db.insurance.firstOrNull { it.policyNumber.trim().equals(parsed.policyNumber, true) }
                val target = existing ?: InsurancePolicy().also { db.insurance.add(it) }
                target.apply {
                    policyNumber = parsed.policyNumber
                    birthDate = parsed.birthDate
                    premiumAmount = parsed.premiumAmount
                    lastPaid = parsed.lastPaid
                    dueDate = parsed.dueDate
                    lastDate = parsed.lastDate
                    installmentsRemaining = parsed.installmentsRemaining
                    subCategory = parsed.subCategory
                    category = parsed.category
                    sumAssured = parsed.sumAssured
                    notes = parsed.notes
                    syncUpdatedAt = SyncProtocol.nowIsoUtc()
                }
            }
            "addCategory" -> {
                val parsed = OptimisticActionParser.parseCategory(obj) ?: return
                val group = db.categories.firstOrNull { it.name.trim().equals(parsed.categoryName, true) }
                if (group != null) {
                    if (group.subCategories.none { it.trim().equals(parsed.subCategory, true) }) {
                        group.subCategories.add(parsed.subCategory)
                    }
                } else {
                    db.categories.add(CategoryItem().apply {
                        name = parsed.categoryName
                        subCategories.add(parsed.subCategory)
                    })
                }
            }
            "deleteCategory" -> {
                val parsed = OptimisticActionParser.parseCategory(obj) ?: return
                val group = db.categories.firstOrNull { it.name.trim().equals(parsed.categoryName, true) } ?: return
                group.subCategories.removeAll { it.trim().equals(parsed.subCategory, true) }
                if (group.subCategories.isEmpty()) db.categories.remove(group)
            }
            "addAccount", "updateAccount" -> {
                val parsed = OptimisticActionParser.parseAccount(obj) ?: return
                val existing = db.accounts.firstOrNull {
                    it.name.trim().equals(parsed.oldName, true) || it.name.trim().equals(parsed.name, true)
                }
                if (existing != null) {
                    existing.name = parsed.name
                    existing.currentBalance = parsed.balance
                } else {
                    db.accounts.add(Account().apply {
                        name = parsed.name
                        currentBalance = parsed.balance
                    })
                }
            }
            "deleteAccount" -> {
                val name = FinanceCoreJson.str(obj, "name").trim()
                db.accounts.removeAll { it.name.trim().equals(name, true) }
            }
            "addLoan", "updateLoan" -> {
                val parsed = OptimisticActionParser.parseLoan(obj) ?: return
                val existing = db.loans.firstOrNull {
                    it.name.trim().equals(parsed.oldName, true) || it.name.trim().equals(parsed.name, true)
                }
                if (existing != null) {
                    existing.name = parsed.name
                    existing.outstanding = parsed.balance
                    existing.interestRate = parsed.interestRate
                    existing.isDebt = parsed.isDebt
                } else {
                    db.loans.add(Loan().apply {
                        name = parsed.name
                        outstanding = parsed.balance
                        interestRate = parsed.interestRate
                        isDebt = parsed.isDebt
                    })
                }
            }
            "deleteLoan" -> {
                val name = FinanceCoreJson.str(obj, "name").trim()
                db.loans.removeAll { it.name.trim().equals(name, true) }
            }
            "upsertBudget", "setCycleBudget" -> {
                val parsed = OptimisticActionParser.parseBudget(obj) ?: return
                val target = db.budget.firstOrNull { it.year == parsed.year && it.monthNumber == parsed.monthNumber }
                    ?: BudgetItem().also { db.budget.add(it) }
                target.apply {
                    year = parsed.year
                    monthNumber = parsed.monthNumber
                    if (parsed.monthName.isNotBlank()) month = parsed.monthName
                    budget = parsed.budget
                }
                if (!GoogleAuthManager.getInstance(appContext).isSheetAuthorized) {
                    OptimisticActionParser.parseCycleStartDay(obj)?.let { day ->
                        db.cycleStartDay = day
                    }
                }
            }
        }
    }
