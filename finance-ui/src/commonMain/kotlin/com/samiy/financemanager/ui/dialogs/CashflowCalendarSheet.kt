package com.samiy.financemanager.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samiy.financemanager.core.CashflowCalendarEngine
import com.samiy.financemanager.core.CashflowCardInput
import com.samiy.financemanager.core.CashflowDayCell
import com.samiy.financemanager.core.CashflowEventKind
import com.samiy.financemanager.core.CashflowPolicyInput
import com.samiy.financemanager.core.CashflowSipInput
import com.samiy.financemanager.core.CashflowTxInput
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.ui.components.AdaptiveDialogSheet
import com.samiy.financemanager.ui.components.AuroraDialogHeader
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.icons.FinMngrIcons
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CashflowCalendarDialog(
    snapshot: UiDatabaseSnapshot,
    privacyMasked: Boolean,
    onQuickLogExpense: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    var useCalendarMonth by remember { mutableStateOf(false) }
    val today = remember { FinanceCoreMath.currentIstDate() }
    val plan = remember(snapshot, useCalendarMonth, today) {
        CashflowCalendarEngine.buildPlan(
            today = today,
            cycleStartDay = snapshot.currentCycle.cycleStartDay,
            useCalendarMonth = useCalendarMonth,
            startingBankBalance = snapshot.totalBankBalance,
            cards = snapshot.creditCards.map {
                CashflowCardInput(it.cardName, it.billedAmount, it.dueDate, it.isPaid)
            },
            sips = snapshot.sips.map {
                CashflowSipInput(it.fundName, it.currentSip, it.currentStatus, it.currentMonth)
            },
            policies = snapshot.insurance.map {
                CashflowPolicyInput(
                    it.subCategory.ifBlank { "Insurance" },
                    it.policyNumber,
                    it.premiumAmount,
                    it.formattedDueDate.ifBlank { it.dueDate },
                    it.isMatured
                )
            },
            transactions = snapshot.transactions.map {
                CashflowTxInput(it.formattedDate.ifBlank { it.date }, it.type, it.effectiveAmount)
            }
        )
    }

    var selectedDate by remember(useCalendarMonth) { mutableStateOf<LocalDate?>(today) }
    val selectedCell = remember(plan, selectedDate) {
        plan.days.firstOrNull { it.date == selectedDate } ?: plan.days.firstOrNull { it.isToday }
    }
    val dateHeaderFmt = remember { DateTimeFormatter.ofPattern("EEE, d MMM", Locale.US) }

    AdaptiveDialogSheet(onDismissRequest = onDismiss, maxWidth = 640.dp, maxHeight = 680.dp) {
        AuroraDialogHeader(
            title = "Cashflow & Bill Calendar",
            subtitle = "${plan.windowLabel} • ${plan.upcomingEvents.size} upcoming due${if (plan.upcomingEvents.size == 1) "" else "s"}",
            icon = FinMngrIcons.CalendarMonth,
            gradientColors = listOf(Color(0xFF0284C7), Color(0xFF4F46E5)),
            onClose = onDismiss
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PillChip(
                        label = "Cycle Window",
                        textColor = if (!useCalendarMonth) p.onColor(p.accentCyan) else p.textSecondary,
                        containerColor = if (!useCalendarMonth) p.accentCyan else p.bgPill,
                        onClick = { useCalendarMonth = false }
                    )
                    PillChip(
                        label = "Calendar Month",
                        textColor = if (useCalendarMonth) p.onColor(p.accentCyan) else p.textSecondary,
                        containerColor = if (useCalendarMonth) p.accentCyan else p.bgPill,
                        onClick = { useCalendarMonth = true }
                    )
                }
                if (selectedDate != today) {
                    TextButton(onClick = { selectedDate = today }) {
                        Text("Today", color = p.accentCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CalendarSummaryPill(
                    label = "Upcoming Bills",
                    value = FinMngrFormat.formatCompactInr(plan.totalUpcomingBills, privacyMasked),
                    accent = p.rose,
                    bg = p.redBg,
                    modifier = Modifier.weight(1f)
                )
                CalendarSummaryPill(
                    label = "Projected Cash",
                    value = FinMngrFormat.formatCompactInr(plan.projectedEndOfWindowBalance, privacyMasked),
                    accent = if (plan.projectedEndOfWindowBalance >= 0) p.mint else p.rose,
                    bg = if (plan.projectedEndOfWindowBalance >= 0) p.greenBg else p.redBg,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(d, color = p.textMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                plan.days.chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        week.forEach { cell ->
                            val isSelected = selectedCell?.date == cell.date
                            CalendarDayTile(
                                cell = cell,
                                selected = isSelected,
                                onClick = { if (cell.inActiveWindow) selectedDate = cell.date },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LegendDot("Card Bill", p.rose)
                LegendDot("SIP Debit", p.violet)
                LegendDot("Insurance", p.amber)
                LegendDot("Spent", p.accentCyan)
            }

            if (selectedCell != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = p.bgCardSecondary,
                    border = BorderStroke(0.8.dp, p.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                selectedCell.date.format(dateHeaderFmt) + if (selectedCell.isToday) " · Today" else "",
                                color = p.textPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Est. Cash: ${FinMngrFormat.formatCompactInr(selectedCell.projectedEndBalance, privacyMasked)}",
                                color = p.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (selectedCell.actualExpense > 0.01 || selectedCell.actualIncome > 0.01) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (selectedCell.actualExpense > 0.01) {
                                    PillChip(
                                        "Spent ${FinMngrFormat.formatCompactInr(selectedCell.actualExpense, privacyMasked)}",
                                        p.rose, p.redBg, minTouchHeight = 24.dp
                                    )
                                }
                                if (selectedCell.actualIncome > 0.01) {
                                    PillChip(
                                        "Income ${FinMngrFormat.formatCompactInr(selectedCell.actualIncome, privacyMasked)}",
                                        p.mint, p.greenBg, minTouchHeight = 24.dp
                                    )
                                }
                            }
                        }

                        if (selectedCell.scheduledEvents.isEmpty()) {
                            Text(
                                "No bills, SIPs, or insurance renewals due on this day.",
                                color = p.textMuted,
                                fontSize = 12.sp
                            )
                        } else {
                            selectedCell.scheduledEvents.forEach { ev ->
                                val evColor = when (ev.kind) {
                                    CashflowEventKind.CREDIT_CARD_BILL -> p.rose
                                    CashflowEventKind.SIP_DEBIT -> p.violet
                                    CashflowEventKind.INSURANCE_PREMIUM -> p.amber
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            ev.title,
                                            color = p.textPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            if (ev.isPaid) "${ev.subtitle} · Paid" else ev.subtitle,
                                            color = if (ev.isPaid) p.mint else p.textMuted,
                                            fontSize = 10.5.sp
                                        )
                                    }
                                    TnumText(
                                        FinMngrFormat.formatInr(ev.amount, privacyMasked, 0),
                                        color = if (ev.isPaid) p.textMuted else evColor,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Close", color = p.textSecondary)
                }
                Button(
                    onClick = {
                        onDismiss()
                        onQuickLogExpense()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = p.accentCyan,
                        contentColor = p.onColor(p.accentCyan)
                    )
                ) {
                    Text("+ Log Expense", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun CalendarSummaryPill(
    label: String,
    value: String,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(0.7.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(label, color = accent.copy(alpha = 0.85f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            TnumText(value, accent, 15.sp, FontWeight.ExtraBold, maxLines = 1)
        }
    }
}

@Composable
private fun CalendarDayTile(
    cell: CashflowDayCell,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    val shape = RoundedCornerShape(10.dp)
    val bg = when {
        !cell.inActiveWindow -> Color.Transparent
        selected -> p.accentBg
        cell.isToday -> p.bgPill
        else -> p.bgCardSecondary
    }
    val borderColor = when {
        selected -> p.accentCyan
        cell.isToday -> p.accentCyan.copy(alpha = 0.55f)
        cell.hasUpcomingBill -> p.rose.copy(alpha = 0.4f)
        else -> p.border.copy(alpha = 0.45f)
    }

    Box(
        modifier = modifier
            .height(42.dp)
            .clip(shape)
            .background(bg)
            .border(if (selected || cell.isToday) 1.2.dp else 0.5.dp, if (cell.inActiveWindow) borderColor else Color.Transparent, shape)
            .clickable(enabled = cell.inActiveWindow, onClick = onClick)
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        if (cell.inActiveWindow) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    cell.date.dayOfMonth.toString(),
                    color = if (selected || cell.isToday) p.accentCyan else p.textPrimary,
                    fontSize = 11.sp,
                    fontWeight = if (selected || cell.isToday || cell.hasUpcomingBill) FontWeight.Bold else FontWeight.Medium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (cell.scheduledEvents.any { !it.isPaid && it.kind == CashflowEventKind.CREDIT_CARD_BILL }) {
                        Box(Modifier.size(4.5.dp).clip(CircleShape).background(p.rose))
                    }
                    if (cell.scheduledEvents.any { !it.isPaid && it.kind == CashflowEventKind.SIP_DEBIT }) {
                        Box(Modifier.size(4.5.dp).clip(CircleShape).background(p.violet))
                    }
                    if (cell.scheduledEvents.any { !it.isPaid && it.kind == CashflowEventKind.INSURANCE_PREMIUM }) {
                        Box(Modifier.size(4.5.dp).clip(CircleShape).background(p.amber))
                    }
                    if (cell.actualExpense > 0.01) {
                        Box(Modifier.size(4.dp).clip(CircleShape).background(p.accentCyan))
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    val p = FinMngrThemeTokens.palette
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(label, color = p.textMuted, fontSize = 10.5.sp)
    }
}
