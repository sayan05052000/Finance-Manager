package com.samiy.financemanager.core

import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.max

data class CycleWhatIfResult(
    val baselineProjectedTotal: Double,
    val simulatedProjectedTotal: Double,
    val totalCutAmount: Double,
    val baselineRemainder: Double,
    val simulatedRemainder: Double,
    val baselinePerDay: Double,
    val simulatedPerDay: Double,
    val extraDailyAllowance: Double
) {
    val isUnderBudgetAfterCut: Boolean get() = simulatedRemainder >= 0.0
}

data class GoalWhatIfResult(
    val remainingNeeded: Double,
    val baselineMonths: Int?,
    val simulatedMonths: Int?,
    val baselineCompletionDate: LocalDate?,
    val simulatedCompletionDate: LocalDate?,
    val monthsSaved: Int
)

/**
 * Read-only interactive "What-If" simulator engine for Cycle Budget cuts and Goal boosts.
 * Pure JVM so Android and Windows compute identical projections with zero mutations.
 */
object WhatIfSimulatorEngine {

    @JvmStatic
    fun simulateCycleBudget(
        budget: Double,
        spentSoFar: Double,
        daysLeft: Int,
        totalCycleDays: Int,
        cutAmount: Double
    ): CycleWhatIfResult {
        val safeTotalDays = totalCycleDays.coerceIn(1, 35)
        val safeDaysLeft = daysLeft.coerceIn(0, safeTotalDays)
        val elapsedDays = (safeTotalDays - safeDaysLeft).coerceIn(1, safeTotalDays)
        val safeCut = cutAmount.coerceIn(0.0, max(0.0, budget + spentSoFar))

        val baselineProjected = (spentSoFar / elapsedDays.toDouble()) * safeTotalDays.toDouble()
        val simulatedProjected = max(0.0, baselineProjected - safeCut)

        val baselineRemainder = budget - baselineProjected
        val simulatedRemainder = budget - simulatedProjected

        val activeRemainingDays = max(1, safeDaysLeft)
        val baselineRemainingNow = budget - spentSoFar
        val baselinePerDay = baselineRemainingNow / activeRemainingDays.toDouble()
        val simulatedPerDay = (baselineRemainingNow + safeCut) / activeRemainingDays.toDouble()

        return CycleWhatIfResult(
            baselineProjectedTotal = baselineProjected,
            simulatedProjectedTotal = simulatedProjected,
            totalCutAmount = safeCut,
            baselineRemainder = baselineRemainder,
            simulatedRemainder = simulatedRemainder,
            baselinePerDay = baselinePerDay,
            simulatedPerDay = simulatedPerDay,
            extraDailyAllowance = simulatedPerDay - baselinePerDay
        )
    }

    @JvmStatic
    @JvmOverloads
    fun simulateGoalBoost(
        currentSaved: Double,
        targetAmount: Double,
        currentMonthlyContribution: Double,
        extraMonthlyBoost: Double,
        today: LocalDate = FinanceCoreMath.currentIstDate()
    ): GoalWhatIfResult {
        val remaining = max(0.0, targetAmount - currentSaved)
        if (remaining <= 0.01) {
            return GoalWhatIfResult(
                remainingNeeded = 0.0,
                baselineMonths = 0,
                simulatedMonths = 0,
                baselineCompletionDate = today,
                simulatedCompletionDate = today,
                monthsSaved = 0
            )
        }
        val baseRate = max(0.0, currentMonthlyContribution)
        val boostRate = baseRate + max(0.0, extraMonthlyBoost)

        val baseMonths = if (baseRate > 0.01) ceil(remaining / baseRate).toInt().coerceAtMost(600) else null
        val simMonths = if (boostRate > 0.01) ceil(remaining / boostRate).toInt().coerceAtMost(600) else null

        val saved = if (baseMonths != null && simMonths != null) max(0, baseMonths - simMonths) else 0
        return GoalWhatIfResult(
            remainingNeeded = remaining,
            baselineMonths = baseMonths,
            simulatedMonths = simMonths,
            baselineCompletionDate = baseMonths?.let { today.plusMonths(it.toLong()) },
            simulatedCompletionDate = simMonths?.let { today.plusMonths(it.toLong()) },
            monthsSaved = saved
        )
    }
}
