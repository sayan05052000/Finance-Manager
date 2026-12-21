package com.samiy.financemanager.core

import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Exact integer minor-unit (paise) representation for Ledger monetary calculations.
 * Keeps Room schemas, Drive bundles, and Google Sheets payloads backward compatible
 * via [fromRupees] and [toRupees] while eliminating floating-point rounding drift.
 */
@JvmInline
value class Money(val paise: Long) : Comparable<Money> {
    operator fun plus(other: Money): Money = Money(paise + other.paise)
    operator fun minus(other: Money): Money = Money(paise - other.paise)
    operator fun unaryMinus(): Money = Money(-paise)
    override fun compareTo(other: Money): Int = paise.compareTo(other.paise)

    val absValue: Money get() = Money(abs(paise))
    val isZero: Boolean get() = paise == 0L
    val isNegative: Boolean get() = paise < 0L
    val isPositive: Boolean get() = paise > 0L

    fun toRupees(): Double = paise / 100.0

    companion object {
        val ZERO = Money(0L)

        @JvmStatic
        fun fromRupees(amount: Double): Money {
            if (!amount.isFinite()) return ZERO
            return Money((amount * 100.0).roundToLong())
        }

        @JvmStatic
        fun parseExpression(raw: String): Money? =
            FinanceCoreMath.evaluateAmountExpression(raw)?.let(::fromRupees)
    }
}
