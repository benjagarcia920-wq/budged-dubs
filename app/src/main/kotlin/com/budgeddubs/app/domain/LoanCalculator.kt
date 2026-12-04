package com.budgeddubs.app.domain

import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.pow
import kotlin.math.roundToLong

object LoanCalculator {

    /**
     * Calculates suggested monthly payment in cents for a loan with optional annual interest rate.
     */
    fun calculateMonthlyPaymentCents(
        principalCents: Long,
        annualInterestRatePercent: Double?,
        termMonths: Int,
    ): Long {
        if (principalCents <= 0L || termMonths <= 0) return 0L
        val rate = annualInterestRatePercent ?: 0.0
        if (rate <= 0.0) {
            return (principalCents.toDouble() / termMonths.toDouble()).roundToLong()
        }
        val monthlyRate = (rate / 100.0) / 12.0
        val factor = (1.0 + monthlyRate).pow(termMonths.toDouble())
        val payment = principalCents.toDouble() * (monthlyRate * factor) / (factor - 1.0)
        return payment.roundToLong()
    }

    /**
     * Returns the next upcoming calendar date for a recurring monthly day (e.g. cutoff or payment due day),
     * clamping safely for shorter months (e.g. day 31 -> Feb 28/29).
     */
    fun nextMonthlyDate(dayOfMonth: Int, fromDate: LocalDate = LocalDate.now()): LocalDate {
        val clampedTarget = dayOfMonth.coerceIn(1, 31)
        val currentYm = YearMonth.from(fromDate)
        val thisMonthDate = currentYm.atDay(clampedTarget.coerceAtMost(currentYm.lengthOfMonth()))
        return if (!thisMonthDate.isBefore(fromDate)) {
            thisMonthDate
        } else {
            val nextYm = currentYm.plusMonths(1)
            nextYm.atDay(clampedTarget.coerceAtMost(nextYm.lengthOfMonth()))
        }
    }
}
