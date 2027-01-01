package com.samiy.financemanager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CashflowCalendarEngineTest {

    @Test
    fun buildPlan_computesUpcomingBillsAndProjectedBalance() {
        val today = LocalDate.of(2026, 12, 10)
        val plan = CashflowCalendarEngine.buildPlan(
            today = today,
            cycleStartDay = 6,
            useCalendarMonth = false,
            startingBankBalance = 50_000.0,
            cards = listOf(
                CashflowCardInput("HDFC Regalia", 12_000.0, "15/12/2026", isPaid = false),
                CashflowCardInput("ICICI Coral", 4_000.0, "08/12/2026", isPaid = true)
            ),
            sips = listOf(
                CashflowSipInput("Parag Parikh Flexi", 5_000.0, "Not Paid", "Dec")
            ),
            policies = listOf(
                CashflowPolicyInput("Term Life", "LIC-123", 3_000.0, "20/12/2026", isPaidOrMatured = false)
            ),
            transactions = listOf(
                CashflowTxInput("10/12/2026", "Expense", -800.0),
                CashflowTxInput("09/12/2026", "Income", 1_500.0)
            ),
            defaultSipDay = 5
        )

        assertEquals(LocalDate.of(2026, 12, 6), plan.startDate)
        assertEquals(LocalDate.of(2027, 1, 5), plan.endDate)
        assertEquals(20_000.0, plan.totalUpcomingBills, 0.01)
        assertEquals(30_000.0, plan.projectedEndOfWindowBalance, 0.01)
        assertEquals(3, plan.upcomingEvents.size)
        assertTrue(plan.days.size % 7 == 0)

        val todayCell = plan.days.first { it.isToday }
        assertEquals(800.0, todayCell.actualExpense, 0.01)
        val incomeCell = plan.days.first { it.date == LocalDate.of(2026, 12, 9) }
        assertEquals(1_500.0, incomeCell.actualIncome, 0.01)
    }

    @Test
    fun buildPlan_calendarMonthMode_usesFullMonth() {
        val today = LocalDate.of(2026, 12, 10)
        val plan = CashflowCalendarEngine.buildPlan(
            today = today,
            useCalendarMonth = true,
            startingBankBalance = 10_000.0,
            cards = emptyList(),
            sips = emptyList(),
            policies = emptyList(),
            transactions = emptyList()
        )
        assertEquals(LocalDate.of(2026, 12, 1), plan.startDate)
        assertEquals(LocalDate.of(2026, 12, 31), plan.endDate)
    }
}
