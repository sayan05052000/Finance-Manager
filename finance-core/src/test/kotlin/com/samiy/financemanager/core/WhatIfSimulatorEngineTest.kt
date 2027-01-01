package com.samiy.financemanager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WhatIfSimulatorEngineTest {

    @Test
    fun simulateCycleBudget_reducesProjectedSpendAndBoostsDailyAllowance() {
        val res = WhatIfSimulatorEngine.simulateCycleBudget(
            budget = 30_000.0,
            spentSoFar = 20_000.0,
            daysLeft = 15,
            totalCycleDays = 30,
            cutAmount = 5_000.0
        )
        assertEquals(40_000.0, res.baselineProjectedTotal, 0.01)
        assertEquals(35_000.0, res.simulatedProjectedTotal, 0.01)
        assertEquals(-10_000.0, res.baselineRemainder, 0.01)
        assertEquals(-5_000.0, res.simulatedRemainder, 0.01)
        assertTrue(res.extraDailyAllowance > 330.0)
    }

    @Test
    fun simulateGoalBoost_handlesZeroBaselineAndCompletedGoal() {
        val today = LocalDate.of(2027, 1, 2)
        val noRate = WhatIfSimulatorEngine.simulateGoalBoost(
            currentSaved = 10_000.0,
            targetAmount = 50_000.0,
            currentMonthlyContribution = 0.0,
            extraMonthlyBoost = 5_000.0,
            today = today
        )
        assertNull(noRate.baselineMonths)
        assertEquals(8, noRate.simulatedMonths)
        assertEquals(LocalDate.of(2027, 9, 2), noRate.simulatedCompletionDate)

        val done = WhatIfSimulatorEngine.simulateGoalBoost(
            currentSaved = 60_000.0,
            targetAmount = 50_000.0,
            currentMonthlyContribution = 2_000.0,
            extraMonthlyBoost = 1_000.0,
            today = today
        )
        assertEquals(0, done.remainingNeeded.toInt())
        assertEquals(0, done.simulatedMonths)
    }

    @Test
    fun simulateGoalBoost_reportsMonthsSaved() {
        val res = WhatIfSimulatorEngine.simulateGoalBoost(
            currentSaved = 20_000.0,
            targetAmount = 140_000.0,
            currentMonthlyContribution = 5_000.0,
            extraMonthlyBoost = 5_000.0,
            today = LocalDate.of(2027, 1, 1)
        )
        assertEquals(24, res.baselineMonths)
        assertEquals(12, res.simulatedMonths)
        assertEquals(12, res.monthsSaved)
    }
}
