package com.samiy.financemanager

import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.data.CalculationEngine
import com.samiy.financemanager.data.model.Account
import com.samiy.financemanager.data.model.ExpenseTrackerItem
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.GoalItem
import com.samiy.financemanager.data.model.Holding
import com.samiy.financemanager.data.model.Transaction
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class CalculationEngineGoalTest {

    @Test
    fun `calculateGoalBalance sums linked accounts and mutual funds`() {
        val db = FinanceDatabase().apply {
            accounts.add(Account().apply {
                name = "HDFC SAVINGS"
                currentBalance = 10000.0
            })
            holdings.add(Holding().apply {
                schemeName = "ICICI Pru Liquid"
                savingsType = "Kuvera Surplus(Family)"
                currentValue = 50000.0
            })
        }
        val goal = GoalItem().apply {
            name = "Emergency Fund"
            targetAmount = 100000.0
            contributionJson =
                """{"accounts":{"HDFC SAVINGS":0.5},"mutual_funds":[{"column":"catgory","value":"Kuvera Surplus(Family)","percentage":0.4}]}"""
        }

        val bal = CalculationEngine.calculateGoalBalance(goal, db)
        assertEquals(25000.0, bal, 0.01)
    }

    @Test
    fun `calculateGoalBalance manual tracking uses currentAmount`() {
        val db = FinanceDatabase()
        val goal = GoalItem().apply {
            name = "Manual Goal"
            currentAmount = 12345.67
            contributionJson = "{}"
        }
        assertEquals(12345.67, CalculationEngine.calculateGoalBalance(goal, db), 0.01)
    }

    @Test
    fun `recalculate updates manual goal percent and empty holdings`() {
        val db = FinanceDatabase().apply {
            portfolioSummary.currentValuation = 9999.0
            goals.add(GoalItem("Trip", 10000.0, 2500.0, 0.0, 0.0, "{}"))
        }

        CalculationEngine.recalculate(db)

        assertEquals(0.0, db.portfolioSummary.currentValuation, 0.01)
        assertEquals(25.0, db.goals[0].achievedPercent, 0.01)
    }

    @Test
    fun `recalculate aggregates current and past cycle in single pass`() {
        val db = FinanceDatabase()
        val todayIst = FinanceCoreMath.currentIstDate()
        val (curY, curM) = FinanceCoreMath.cycleForDate(todayIst)
        val pastM = if (curM == 1) 12 else curM - 1
        val pastY = if (curM == 1) curY - 1 else curY

        val travelTracker = ExpenseTrackerItem("Variable Expense", "Travel", 0.0, 0.0, 0.0)
        db.expenseTracker.add(travelTracker)

        db.transactions.add(Transaction().apply {
            type = "Expense"
            subCategory = "Dining"
            debit = -450.0
            debitWithoutSign = 450.0
            date = String.format(Locale.US, "07/%02d/%04d", curM, curY)
        })
        db.transactions.add(Transaction().apply {
            type = "Expense"
            subCategory = "Dining"
            debit = -300.0
            debitWithoutSign = 300.0
            date = String.format(Locale.US, "10/%02d/%04d", pastM, pastY)
        })
        db.transactions.add(Transaction().apply {
            type = "Expense"
            subCategory = "Travel"
            debit = -1200.0
            debitWithoutSign = 1200.0
            date = String.format(Locale.US, "10/%02d/%04d", pastM, pastY)
        })

        CalculationEngine.recalculate(db)

        assertEquals(450.0, db.currentCycle.totalSpend, 0.01)
        val diningItem = db.expenseTracker.firstOrNull { it.subCategory == "Dining" }
        assertNotNull(diningItem)
        assertEquals(450.0, diningItem!!.currentMonthCost, 0.01)
        assertEquals(300.0, diningItem.previousMonthCost, 0.01)
        assertEquals(1200.0, travelTracker.previousMonthCost, 0.01)
    }
}
