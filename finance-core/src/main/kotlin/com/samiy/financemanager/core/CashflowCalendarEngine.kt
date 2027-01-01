package com.samiy.financemanager.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

enum class CashflowEventKind {
    CREDIT_CARD_BILL,
    SIP_DEBIT,
    INSURANCE_PREMIUM
}

data class CashflowScheduledEvent(
    val id: String,
    val title: String,
    val subtitle: String,
    val amount: Double,
    val date: LocalDate,
    val kind: CashflowEventKind,
    val isPaid: Boolean = false
)

data class CashflowDayCell(
    val date: LocalDate,
    val inActiveWindow: Boolean,
    val isToday: Boolean,
    val actualExpense: Double,
    val actualIncome: Double,
    val scheduledEvents: List<CashflowScheduledEvent>,
    val projectedEndBalance: Double
) {
    val scheduledOutflow: Double
        get() = scheduledEvents.filter { !it.isPaid }.sumOf { it.amount }
    val hasUpcomingBill: Boolean
        get() = scheduledEvents.any { !it.isPaid }
    val unpaidCount: Int
        get() = scheduledEvents.count { !it.isPaid }
}

data class CashflowCalendarPlan(
    val windowLabel: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val startingBankBalance: Double,
    val totalUpcomingBills: Double,
    val projectedEndOfWindowBalance: Double,
    val days: List<CashflowDayCell>,
    val upcomingEvents: List<CashflowScheduledEvent>
)

data class CashflowCardInput(
    val name: String,
    val billedAmount: Double,
    val dueDateRaw: String,
    val isPaid: Boolean
)

data class CashflowSipInput(
    val fundName: String,
    val amount: Double,
    val currentStatus: String,
    val currentMonth: String
)

data class CashflowPolicyInput(
    val policyName: String,
    val policyNumber: String,
    val premiumAmount: Double,
    val dueDateRaw: String,
    val isPaidOrMatured: Boolean
)

data class CashflowTxInput(
    val dateRaw: String,
    val type: String,
    val effectiveAmount: Double
)

/**
 * Pure-JVM Cashflow Calendar & Upcoming Bills projection engine shared by Android and Windows.
 */
object CashflowCalendarEngine {
    private val WINDOW_FMT = DateTimeFormatter.ofPattern("d MMM", Locale.US)
    private const val DEFAULT_SIP_DEBIT_DAY = 5

    @JvmStatic
    @JvmOverloads
    fun buildPlan(
        today: LocalDate = FinanceCoreMath.currentIstDate(),
        cycleStartDay: Int = FinanceCoreMath.DEFAULT_CYCLE_START_DAY,
        useCalendarMonth: Boolean = false,
        startingBankBalance: Double,
        cards: List<CashflowCardInput>,
        sips: List<CashflowSipInput>,
        policies: List<CashflowPolicyInput>,
        transactions: List<CashflowTxInput>,
        defaultSipDay: Int = DEFAULT_SIP_DEBIT_DAY
    ): CashflowCalendarPlan {
        val (startDate, endDate) = if (useCalendarMonth) {
            val ym = YearMonth.from(today)
            ym.atDay(1) to ym.atEndOfMonth()
        } else {
            val (cy, cm) = FinanceCoreMath.cycleForDate(today, cycleStartDay)
            FinanceCoreMath.cycleBounds(cy, cm, cycleStartDay)
        }

        val events = ArrayList<CashflowScheduledEvent>()

        cards.forEachIndexed { idx, card ->
            if (card.billedAmount <= 0.01) return@forEachIndexed
            val due = FinanceCoreMath.parseFlexibleDate(card.dueDateRaw) ?: return@forEachIndexed
            if (due in startDate..endDate || (!card.isPaid && !due.isBefore(today) && ChronoUnit.DAYS.between(today, due) <= 35)) {
                events.add(
                    CashflowScheduledEvent(
                        id = "card_${idx}_${card.name}",
                        title = "${card.name.trim()} Bill",
                        subtitle = "Credit Card Due",
                        amount = card.billedAmount,
                        date = due,
                        kind = CashflowEventKind.CREDIT_CARD_BILL,
                        isPaid = card.isPaid
                    )
                )
            }
        }

        policies.forEachIndexed { idx, pol ->
            if (pol.premiumAmount <= 0.01 || pol.isPaidOrMatured) return@forEachIndexed
            val due = FinanceCoreMath.parseFlexibleDate(pol.dueDateRaw) ?: return@forEachIndexed
            if (due in startDate..endDate || (!due.isBefore(today) && ChronoUnit.DAYS.between(today, due) <= 35)) {
                events.add(
                    CashflowScheduledEvent(
                        id = "pol_${idx}_${pol.policyNumber}",
                        title = pol.policyName.trim().ifEmpty { "Insurance Renewal" },
                        subtitle = pol.policyNumber.trim().takeIf { it.isNotEmpty() }?.let { "Policy $it" } ?: "Insurance Due",
                        amount = pol.premiumAmount,
                        date = due,
                        kind = CashflowEventKind.INSURANCE_PREMIUM,
                        isPaid = false
                    )
                )
            }
        }

        val safeSipDay = defaultSipDay.coerceIn(1, 28)
        sips.forEachIndexed { idx, sip ->
            if (sip.amount <= 0.01) return@forEachIndexed
            val isPaid = sip.currentStatus.trim().equals("Paid", ignoreCase = true)
            val candidate = resolveSipDateInWindow(startDate, endDate, safeSipDay) ?: return@forEachIndexed
            events.add(
                CashflowScheduledEvent(
                    id = "sip_${idx}_${sip.fundName}",
                    title = sip.fundName.trim().ifEmpty { "Monthly SIP" },
                    subtitle = if (isPaid) "SIP Paid" else "Planned SIP Debit",
                    amount = sip.amount,
                    date = candidate,
                    kind = CashflowEventKind.SIP_DEBIT,
                    isPaid = isPaid
                )
            )
        }

        val eventsByDate = events.groupBy { it.date }
        val expenseByDate = HashMap<LocalDate, Double>()
        val incomeByDate = HashMap<LocalDate, Double>()
        transactions.forEach { tx ->
            val d = FinanceCoreMath.parseFlexibleDate(tx.dateRaw) ?: return@forEach
            if (d !in startDate..endDate) return@forEach
            val type = tx.type.trim()
            when {
                type.equals("Expense", ignoreCase = true) -> {
                    val delta = if (tx.effectiveAmount < 0) abs(tx.effectiveAmount) else -tx.effectiveAmount
                    expenseByDate[d] = (expenseByDate[d] ?: 0.0) + delta
                }
                type.equals("Income", ignoreCase = true) -> {
                    incomeByDate[d] = (incomeByDate[d] ?: 0.0) + abs(tx.effectiveAmount)
                }
            }
        }

        // Pad calendar grid to Monday..Sunday rows around startDate..endDate
        val gridStart = startDate.minusDays(((startDate.dayOfWeek.value - DayOfWeek.MONDAY.value) + 7) % 7L)
        val gridEnd = endDate.plusDays((7L - endDate.dayOfWeek.value) % 7L)

        val cells = ArrayList<CashflowDayCell>()
        var runningProjected = startingBankBalance
        var cursor = gridStart
        while (!cursor.isAfter(gridEnd)) {
            val inWindow = cursor in startDate..endDate
            val dayEvents = if (inWindow) eventsByDate[cursor].orEmpty() else emptyList()
            val futureUnpaid = if (inWindow && !cursor.isBefore(today)) {
                dayEvents.filter { !it.isPaid }.sumOf { it.amount }
            } else {
                0.0
            }
            if (inWindow && !cursor.isBefore(today)) {
                runningProjected -= futureUnpaid
            }
            cells.add(
                CashflowDayCell(
                    date = cursor,
                    inActiveWindow = inWindow,
                    isToday = cursor == today,
                    actualExpense = expenseByDate[cursor] ?: 0.0,
                    actualIncome = incomeByDate[cursor] ?: 0.0,
                    scheduledEvents = dayEvents.sortedBy { it.isPaid },
                    projectedEndBalance = runningProjected
                )
            )
            cursor = cursor.plusDays(1)
        }

        val upcoming = events
            .filter { !it.isPaid && !it.date.isBefore(today) }
            .sortedWith(compareBy<CashflowScheduledEvent> { it.date }.thenByDescending { it.amount })

        val totalUpcomingInWindow = upcoming
            .filter { it.date in startDate..endDate }
            .sumOf { it.amount }

        return CashflowCalendarPlan(
            windowLabel = "${startDate.format(WINDOW_FMT)} – ${endDate.format(WINDOW_FMT)}",
            startDate = startDate,
            endDate = endDate,
            startingBankBalance = startingBankBalance,
            totalUpcomingBills = totalUpcomingInWindow,
            projectedEndOfWindowBalance = runningProjected,
            days = cells,
            upcomingEvents = upcoming
        )
    }

    private fun resolveSipDateInWindow(start: LocalDate, end: LocalDate, preferredDay: Int): LocalDate? {
        var cursor = start
        while (!cursor.isAfter(end)) {
            if (cursor.dayOfMonth == preferredDay) return cursor
            cursor = cursor.plusDays(1)
        }
        return end
    }
}
