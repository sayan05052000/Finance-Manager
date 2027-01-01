package com.samiy.financemanager.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.core.WhatIfSimulatorEngine
import com.samiy.financemanager.ui.components.AdaptiveDialogSheet
import com.samiy.financemanager.ui.components.AuroraDialogHeader
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.icons.FinMngrIcons
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Interactive read-only "What-If" simulator for Cycle Budget cuts and Goal completion boosts.
 * Never mutates user data.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun WhatIfSimulatorDialog(
    snapshot: UiDatabaseSnapshot,
    privacyMasked: Boolean,
    initialTab: Int = 0,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    var tab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    val cyc = snapshot.currentCycle
    val topCats = remember(snapshot.expenseTracker) {
        snapshot.expenseTracker
            .filter { it.currentMonthCost > 200.0 }
            .sortedByDescending { it.currentMonthCost }
            .take(4)
    }
    val maxCut = remember(cyc.totalSpend, cyc.budget) {
        maxOf(10_000.0, (cyc.totalSpend * 0.6).coerceAtMost(50_000.0)).toFloat()
    }
    var cutAmount by remember { mutableFloatStateOf(0f) }

    val activeGoals = remember(snapshot.goals) {
        snapshot.goals.filter { it.achievedPercent < 100.0 && it.targetAmount > it.resolvedCurrent }
    }
    var selectedGoalIdx by remember { mutableIntStateOf(0) }
    var extraMonthlyGoal by remember { mutableFloatStateOf(2_000f) }
    var baseMonthlyGoal by remember { mutableFloatStateOf(5_000f) }

    val totalCycleDays = remember(cyc.cycleStart, cyc.cycleEnd) {
        val s = FinanceCoreMath.parseFlexibleDate(cyc.cycleStart)
        val e = FinanceCoreMath.parseFlexibleDate(cyc.cycleEnd)
        if (s != null && e != null && !e.isBefore(s)) {
            (java.time.temporal.ChronoUnit.DAYS.between(s, e) + 1).toInt().coerceIn(28, 31)
        } else 30
    }
    val cycleResult = remember(cyc, totalCycleDays, cutAmount) {
        WhatIfSimulatorEngine.simulateCycleBudget(
            budget = cyc.budget,
            spentSoFar = cyc.totalSpend,
            daysLeft = cyc.daysLeft,
            totalCycleDays = totalCycleDays,
            cutAmount = cutAmount.toDouble()
        )
    }
    val finishFmt = remember { DateTimeFormatter.ofPattern("MMM yyyy", Locale.US) }

    AdaptiveDialogSheet(onDismissRequest = onDismiss, maxWidth = 560.dp, maxHeight = 650.dp) {
        AuroraDialogHeader(
            title = "What-If Simulator",
            subtitle = "Preview scenarios safely — zero changes saved",
            icon = FinMngrIcons.TrendingUp,
            gradientColors = listOf(Color(0xFF7C3AED), Color(0xFFEC4899)),
            onClose = onDismiss
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillChip(
                    label = "Cycle Spend",
                    textColor = if (tab == 0) p.onColor(p.violet) else p.textSecondary,
                    containerColor = if (tab == 0) p.violet else p.bgPill,
                    onClick = { tab = 0 }
                )
                PillChip(
                    label = "Goal Boost",
                    textColor = if (tab == 1) p.onColor(p.violet) else p.textSecondary,
                    containerColor = if (tab == 1) p.violet else p.bgPill,
                    onClick = { tab = 1 }
                )
            }

            if (tab == 0) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = p.bgCardSecondary,
                    border = BorderStroke(0.8.dp, p.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Trim spending by", color = p.textSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            TnumText(
                                FinMngrFormat.formatInr(cutAmount.toDouble(), privacyMasked, 0),
                                color = p.accentCyan,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        val cutSliderState = remember(maxCut) {
                            SliderState(value = cutAmount.coerceIn(0f, maxCut), trackRange = 0f..maxCut)
                        }
                        cutSliderState.value = cutAmount.coerceIn(0f, maxCut)
                        Slider(
                            state = cutSliderState,
                            onValueChange = { cutAmount = (it / 250f).roundToInt() * 250f },
                            colors = SliderDefaults.colors(
                                thumbColor = p.accentCyan,
                                activeTrackColor = p.accentCyan,
                                inactiveTrackColor = p.bgPill
                            )
                        )
                        if (topCats.isNotEmpty()) {
                            Text("Quick ideas (25% off top categories)", color = p.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                topCats.forEach { cat ->
                                    val cut25 = ((cat.currentMonthCost * 0.25) / 250.0).roundToInt() * 250f
                                    if (cut25 > 0f) {
                                        PillChip(
                                            label = "${cat.subCategory} -${FinMngrFormat.formatCompactInr(cut25.toDouble(), privacyMasked)}",
                                            textColor = p.textPrimary,
                                            containerColor = p.bgPill,
                                            onClick = { cutAmount = cut25.coerceAtMost(maxCut) }
                                        )
                                    }
                                }
                                if (cutAmount > 0f) {
                                    PillChip("Reset", p.textMuted, p.bgCard, onClick = { cutAmount = 0f })
                                }
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SimStatCard(
                        label = "NEW DAILY LIMIT",
                        value = "${FinMngrFormat.formatInr(cycleResult.simulatedPerDay, privacyMasked, 0)}/d",
                        caption = if (cycleResult.extraDailyAllowance > 1.0) "+${FinMngrFormat.formatCompactInr(cycleResult.extraDailyAllowance, privacyMasked)}/day" else "Same pace",
                        accent = p.accentCyan,
                        modifier = Modifier.weight(1f)
                    )
                    SimStatCard(
                        label = if (cycleResult.isUnderBudgetAfterCut) "PROJECTED SAVED" else "PROJECTED OVER",
                        value = FinMngrFormat.formatCompactInr(abs(cycleResult.simulatedRemainder), privacyMasked),
                        caption = "Was ${if (cycleResult.baselineRemainder >= 0) "under" else "over"} ${FinMngrFormat.formatCompactInr(abs(cycleResult.baselineRemainder), privacyMasked)}",
                        accent = if (cycleResult.isUnderBudgetAfterCut) p.mint else p.rose,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                if (activeGoals.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = p.bgCardSecondary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Every goal is completed or none added yet — add a goal in Accounts to simulate completion dates.",
                            color = p.textSecondary,
                            fontSize = 12.5.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    val goal = activeGoals[selectedGoalIdx.coerceIn(0, activeGoals.lastIndex)]
                    val sim = remember(goal, baseMonthlyGoal, extraMonthlyGoal) {
                        WhatIfSimulatorEngine.simulateGoalBoost(
                            currentSaved = goal.resolvedCurrent,
                            targetAmount = goal.targetAmount,
                            currentMonthlyContribution = baseMonthlyGoal.toDouble(),
                            extraMonthlyBoost = extraMonthlyGoal.toDouble()
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeGoals.forEachIndexed { idx, g ->
                            val sel = idx == selectedGoalIdx.coerceIn(0, activeGoals.lastIndex)
                            PillChip(
                                label = g.name,
                                textColor = if (sel) p.onColor(p.mint) else p.textSecondary,
                                containerColor = if (sel) p.mint else p.bgPill,
                                onClick = { selectedGoalIdx = idx }
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = p.bgCardSecondary,
                        border = BorderStroke(0.8.dp, p.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Current monthly saving", color = p.textSecondary, fontSize = 12.sp)
                                TnumText(FinMngrFormat.formatInr(baseMonthlyGoal.toDouble(), privacyMasked, 0), p.textPrimary, 13.sp, FontWeight.Bold)
                            }
                            val baseSliderState = remember { SliderState(value = baseMonthlyGoal, trackRange = 0f..50_000f) }
                            baseSliderState.value = baseMonthlyGoal.coerceIn(0f, 50_000f)
                            Slider(
                                state = baseSliderState,
                                onValueChange = { baseMonthlyGoal = (it / 500f).roundToInt() * 500f },
                                colors = SliderDefaults.colors(thumbColor = p.sky, activeTrackColor = p.sky, inactiveTrackColor = p.bgPill)
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Extra boost per month", color = p.textSecondary, fontSize = 12.sp)
                                TnumText("+${FinMngrFormat.formatInr(extraMonthlyGoal.toDouble(), privacyMasked, 0)}", p.mint, 13.sp, FontWeight.ExtraBold)
                            }
                            val extraSliderState = remember { SliderState(value = extraMonthlyGoal, trackRange = 0f..30_000f) }
                            extraSliderState.value = extraMonthlyGoal.coerceIn(0f, 30_000f)
                            Slider(
                                state = extraSliderState,
                                onValueChange = { extraMonthlyGoal = (it / 500f).roundToInt() * 500f },
                                colors = SliderDefaults.colors(thumbColor = p.mint, activeTrackColor = p.mint, inactiveTrackColor = p.bgPill)
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SimStatCard(
                            label = "FINISH TARGET",
                            value = sim.simulatedCompletionDate?.format(finishFmt) ?: "—",
                            caption = sim.simulatedMonths?.let { "$it mo (${FinMngrFormat.formatCompactInr(sim.remainingNeeded, privacyMasked)} left)" } ?: "Add monthly saving",
                            accent = p.mint,
                            modifier = Modifier.weight(1f)
                        )
                        SimStatCard(
                            label = "TIME SAVED",
                            value = if (sim.monthsSaved > 0) "${sim.monthsSaved} mo" else "—",
                            caption = sim.baselineCompletionDate?.let { "vs ${it.format(finishFmt)}" } ?: "No baseline",
                            accent = p.violet,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) {
                    Text("Done", color = p.accentCyan, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SimStatCard(
    label: String,
    value: String,
    caption: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = p.bgCardSecondary,
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, color = p.textMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            TnumText(value, accent, 17.sp, FontWeight.ExtraBold, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(caption, color = p.textSecondary, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
