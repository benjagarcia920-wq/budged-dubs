package com.budgeddubs.app

import com.budgeddubs.app.data.db.ScheduleEntity
import com.budgeddubs.app.data.db.ScheduleOccurrenceEntity
import com.budgeddubs.app.data.model.OccurrenceStatus
import com.budgeddubs.app.data.model.RecurrenceFrequency
import com.budgeddubs.app.data.model.TransactionType
import com.budgeddubs.app.domain.RecurrenceEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Phase2RecurrenceEngineTest {

    private fun baseSchedule(
        freq: RecurrenceFrequency,
        start: LocalDate,
        interval: Int = 1,
        fixedDay: Int? = null,
        end: LocalDate? = null,
        maxOccurrences: Int? = null,
    ) = ScheduleEntity(
        id = 1L,
        title = "Prueba",
        type = TransactionType.EXPENSE,
        baseAmountCents = 50_000L,
        accountId = 1L,
        frequency = freq,
        interval = interval,
        fixedDayOfMonth = fixedDay,
        startDateEpochDay = start.toEpochDay(),
        endDateEpochDay = end?.toEpochDay(),
        maxOccurrences = maxOccurrences,
    )

    @Test
    fun monthlyOn31st_clampsSafelyAcrossFebruaryAndLeapYears() {
        val schedule = baseSchedule(
            freq = RecurrenceFrequency.MONTHLY,
            start = LocalDate.of(2024, 1, 31), // 2024 is leap year
            maxOccurrences = 5,
        )
        val dates = RecurrenceEngine.generateOccurrenceDates(schedule, LocalDate.of(2025, 1, 1).toEpochDay())
            .map { LocalDate.ofEpochDay(it) }

        assertEquals(
            listOf(
                LocalDate.of(2024, 1, 31),
                LocalDate.of(2024, 2, 29),
                LocalDate.of(2024, 3, 31),
                LocalDate.of(2024, 4, 30),
                LocalDate.of(2024, 5, 31),
            ),
            dates,
        )
    }

    @Test
    fun lastDayOfMonth_hitsExactMonthEndEveryMonth() {
        val schedule = baseSchedule(
            freq = RecurrenceFrequency.LAST_DAY_OF_MONTH,
            start = LocalDate.of(2025, 1, 10),
            maxOccurrences = 4,
        )
        val dates = RecurrenceEngine.generateOccurrenceDates(schedule, LocalDate.of(2025, 12, 31).toEpochDay())
            .map { LocalDate.ofEpochDay(it) }

        assertEquals(
            listOf(
                LocalDate.of(2025, 1, 31),
                LocalDate.of(2025, 2, 28),
                LocalDate.of(2025, 3, 31),
                LocalDate.of(2025, 4, 30),
            ),
            dates,
        )
    }

    @Test
    fun fixedDayOfMonth_advancesToNextMonthWhenStartDateIsPastFixedDay() {
        val schedule = baseSchedule(
            freq = RecurrenceFrequency.FIXED_DAY_OF_MONTH,
            start = LocalDate.of(2026, 3, 20),
            fixedDay = 15,
            maxOccurrences = 3,
        )
        val dates = RecurrenceEngine.generateOccurrenceDates(schedule, LocalDate.of(2026, 12, 31).toEpochDay())
            .map { LocalDate.ofEpochDay(it) }

        assertEquals(
            listOf(
                LocalDate.of(2026, 4, 15),
                LocalDate.of(2026, 5, 15),
                LocalDate.of(2026, 6, 15),
            ),
            dates,
        )
    }

    @Test
    fun everyNDaysWeeksMonthsAndYearly_generateAccurateSeriesWithEndLimits() {
        val every14Days = baseSchedule(
            freq = RecurrenceFrequency.EVERY_N_DAYS,
            start = LocalDate.of(2026, 1, 1),
            interval = 14,
            end = LocalDate.of(2026, 2, 1),
        )
        assertEquals(
            listOf(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 15), LocalDate.of(2026, 1, 29)),
            RecurrenceEngine.generateOccurrenceDates(every14Days, LocalDate.of(2026, 12, 31).toEpochDay())
                .map { LocalDate.ofEpochDay(it) },
        )

        val every2Weeks = baseSchedule(
            freq = RecurrenceFrequency.EVERY_N_WEEKS,
            start = LocalDate.of(2026, 1, 5),
            interval = 2,
            maxOccurrences = 3,
        )
        assertEquals(
            listOf(LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 19), LocalDate.of(2026, 2, 2)),
            RecurrenceEngine.generateOccurrenceDates(every2Weeks, LocalDate.of(2026, 12, 31).toEpochDay())
                .map { LocalDate.ofEpochDay(it) },
        )

        val every2Months = baseSchedule(
            freq = RecurrenceFrequency.EVERY_N_MONTHS,
            start = LocalDate.of(2026, 1, 15),
            interval = 2,
            maxOccurrences = 3,
        )
        assertEquals(
            listOf(LocalDate.of(2026, 1, 15), LocalDate.of(2026, 3, 15), LocalDate.of(2026, 5, 15)),
            RecurrenceEngine.generateOccurrenceDates(every2Months, LocalDate.of(2026, 12, 31).toEpochDay())
                .map { LocalDate.ofEpochDay(it) },
        )

        val yearlyLeap = baseSchedule(
            freq = RecurrenceFrequency.YEARLY,
            start = LocalDate.of(2024, 2, 29),
            maxOccurrences = 2,
        )
        assertEquals(
            listOf(LocalDate.of(2024, 2, 29), LocalDate.of(2025, 2, 28)),
            RecurrenceEngine.generateOccurrenceDates(yearlyLeap, LocalDate.of(2028, 12, 31).toEpochDay())
                .map { LocalDate.ofEpochDay(it) },
        )
    }

    @Test
    fun resolveOccurrences_appliesMoveSkipOverridePartialPayAndOverdue() {
        val schedule = baseSchedule(
            freq = RecurrenceFrequency.MONTHLY,
            start = LocalDate.of(2026, 1, 10),
            maxOccurrences = 3,
        )
        val jan10 = LocalDate.of(2026, 1, 10).toEpochDay()
        val feb10 = LocalDate.of(2026, 2, 10).toEpochDay()
        val mar10 = LocalDate.of(2026, 3, 10).toEpochDay()
        val mar18 = LocalDate.of(2026, 3, 18).toEpochDay()
        val today = LocalDate.of(2026, 2, 15).toEpochDay()

        val overrides = listOf(
            // Jan 10 partially paid ($200 of $500) -> overdue on Feb 15
            ScheduleOccurrenceEntity(
                scheduleId = 1L,
                originalDateEpochDay = jan10,
                effectiveDateEpochDay = jan10,
                status = OccurrenceStatus.PARTIAL,
                paidAmountCents = 20_000L,
            ),
            // Feb 10 skipped
            ScheduleOccurrenceEntity(
                scheduleId = 1L,
                originalDateEpochDay = feb10,
                effectiveDateEpochDay = feb10,
                status = OccurrenceStatus.SKIPPED,
            ),
            // Mar 10 moved to Mar 18 with custom amount $650
            ScheduleOccurrenceEntity(
                scheduleId = 1L,
                originalDateEpochDay = mar10,
                effectiveDateEpochDay = mar18,
                overrideAmountCents = 65_000L,
                status = OccurrenceStatus.PENDING,
            ),
        )

        val resolved = RecurrenceEngine.resolveOccurrences(
            schedules = listOf(schedule),
            overrides = overrides,
            rangeStartEpochDay = LocalDate.of(2026, 1, 1).toEpochDay(),
            rangeEndEpochDay = LocalDate.of(2026, 3, 31).toEpochDay(),
            todayEpochDay = today,
            includeSkipped = false,
        )

        assertEquals(2, resolved.size)
        // First: Jan 10 partial & overdue, remaining 30,000
        assertEquals(jan10, resolved[0].effectiveDateEpochDay)
        assertEquals(30_000L, resolved[0].remainingAmountCents)
        assertTrue(resolved[0].isOverdue)
        // Second: Mar 18 moved, target 65,000, not overdue
        assertEquals(mar18, resolved[1].effectiveDateEpochDay)
        assertEquals(65_000L, resolved[1].targetAmountCents)
        assertTrue(resolved[1].isMoved)
    }

    @Test
    fun multiDaysOfMonth_customWeekdays_batchAndSubscriptionMonthlyCost() {
        // Quincenal 15 and 30 across Jan-Feb 2025 (Feb clamps 30 -> 28!)
        val quincenal = baseSchedule(
            freq = RecurrenceFrequency.MULTI_DAYS_OF_MONTH,
            start = LocalDate.of(2025, 1, 1),
            maxOccurrences = 4,
        ).copy(customDaysCsv = "15,30")
        val qDates = RecurrenceEngine.generateOccurrenceDates(quincenal, LocalDate.of(2025, 12, 31).toEpochDay())
            .map { LocalDate.ofEpochDay(it) }
        assertEquals(
            listOf(
                LocalDate.of(2025, 1, 15),
                LocalDate.of(2025, 1, 30),
                LocalDate.of(2025, 2, 15),
                LocalDate.of(2025, 2, 28),
            ),
            qDates,
        )

        // Custom weekdays: Mon (1) & Wed (3) starting Mon 2026-06-01
        val weekdays = baseSchedule(
            freq = RecurrenceFrequency.CUSTOM_WEEKDAYS,
            start = LocalDate.of(2026, 6, 1),
            maxOccurrences = 3,
        ).copy(customDaysCsv = "1,3")
        val wDates = RecurrenceEngine.generateOccurrenceDates(weekdays, LocalDate.of(2026, 6, 30).toEpochDay())
            .map { LocalDate.ofEpochDay(it) }
        assertEquals(
            listOf(LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 3), LocalDate.of(2026, 6, 8)),
            wDates,
        )

        // Batch of 4 payments every 10 days
        val batch = RecurrenceEngine.generateBatchDates(LocalDate.of(2026, 6, 1).toEpochDay(), count = 4, everyNDays = 10)
            .map { LocalDate.ofEpochDay(it) }
        assertEquals(
            listOf(LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 11), LocalDate.of(2026, 6, 21), LocalDate.of(2026, 7, 1)),
            batch,
        )

        // Subscription monthly equivalent: $1,200/year -> $100/month
        val annualSub = baseSchedule(RecurrenceFrequency.YEARLY, LocalDate.of(2026, 1, 1))
            .copy(baseAmountCents = 120_000L, isSubscription = true)
        assertEquals(10_000L, RecurrenceEngine.monthlyEquivalentCents(annualSub))
    }
}
