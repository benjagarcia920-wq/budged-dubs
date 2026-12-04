package com.budgeddubs.app.domain

import com.budgeddubs.app.data.db.ScheduleEntity
import com.budgeddubs.app.data.db.ScheduleOccurrenceEntity
import com.budgeddubs.app.data.model.OccurrenceStatus
import com.budgeddubs.app.data.model.RecurrenceFrequency
import com.budgeddubs.app.data.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToLong

data class ResolvedOccurrence(
    val schedule: ScheduleEntity,
    val originalDateEpochDay: Long,
    val effectiveDateEpochDay: Long,
    val title: String,
    val type: TransactionType,
    val targetAmountCents: Long,
    val paidAmountCents: Long,
    val currency: String,
    val accountId: Long,
    val categoryId: Long?,
    val note: String,
    val status: OccurrenceStatus,
    val actualPaymentDateEpochDay: Long?,
    val isMoved: Boolean,
    val isOverdue: Boolean,
) {
    val remainingAmountCents: Long
        get() = when (status) {
            OccurrenceStatus.PAID, OccurrenceStatus.SKIPPED -> 0L
            OccurrenceStatus.PENDING, OccurrenceStatus.PARTIAL -> (targetAmountCents - paidAmountCents).coerceAtLeast(0L)
        }

    val isActionablePending: Boolean
        get() = status == OccurrenceStatus.PENDING || status == OccurrenceStatus.PARTIAL
}

object RecurrenceEngine {

    private const val MAX_SAFETY_ITERATIONS = 4_000

    fun parseIntCsv(csv: String, minVal: Int, maxVal: Int): List<Int> =
        csv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in minVal..maxVal }
            .distinct()
            .sorted()

    /**
     * Generates raw occurrence dates (epochDays) for [schedule] up to [horizonEndEpochDay].
     * Respects endDateEpochDay and maxOccurrences strictly.
     */
    fun generateOccurrenceDates(
        schedule: ScheduleEntity,
        horizonEndEpochDay: Long,
    ): List<Long> {
        if (!schedule.isActive) return emptyList()
        val startDate = LocalDate.ofEpochDay(schedule.startDateEpochDay)
        val hardEnd = schedule.endDateEpochDay?.let { minOf(it, horizonEndEpochDay) } ?: horizonEndEpochDay
        val maxCount = schedule.maxOccurrences ?: Int.MAX_VALUE
        if (maxCount <= 0 || schedule.startDateEpochDay > hardEnd) return emptyList()

        val interval = schedule.interval.coerceAtLeast(1)
        val dates = mutableListOf<Long>()

        when (schedule.frequency) {
            RecurrenceFrequency.ONCE -> {
                if (schedule.startDateEpochDay <= hardEnd) {
                    dates += schedule.startDateEpochDay
                }
            }

            RecurrenceFrequency.DAILY -> {
                var current = startDate
                var count = 0
                while (current.toEpochDay() <= hardEnd && count < maxCount && count < MAX_SAFETY_ITERATIONS) {
                    dates += current.toEpochDay()
                    current = current.plusDays(1)
                    count++
                }
            }

            RecurrenceFrequency.EVERY_N_DAYS -> {
                var current = startDate
                var count = 0
                while (current.toEpochDay() <= hardEnd && count < maxCount && count < MAX_SAFETY_ITERATIONS) {
                    dates += current.toEpochDay()
                    current = current.plusDays(interval.toLong())
                    count++
                }
            }

            RecurrenceFrequency.WEEKLY -> {
                var current = startDate
                var count = 0
                while (current.toEpochDay() <= hardEnd && count < maxCount && count < MAX_SAFETY_ITERATIONS) {
                    dates += current.toEpochDay()
                    current = current.plusWeeks(1)
                    count++
                }
            }

            RecurrenceFrequency.EVERY_N_WEEKS -> {
                var current = startDate
                var count = 0
                while (current.toEpochDay() <= hardEnd && count < maxCount && count < MAX_SAFETY_ITERATIONS) {
                    dates += current.toEpochDay()
                    current = current.plusWeeks(interval.toLong())
                    count++
                }
            }

            RecurrenceFrequency.MONTHLY -> {
                val anchorDay = startDate.dayOfMonth
                var step = 0
                while (step < maxCount && step < MAX_SAFETY_ITERATIONS) {
                    val ym = YearMonth.from(startDate).plusMonths(step.toLong())
                    val clampedDay = anchorDay.coerceAtMost(ym.lengthOfMonth())
                    val candidate = ym.atDay(clampedDay)
                    if (candidate.toEpochDay() > hardEnd) break
                    dates += candidate.toEpochDay()
                    step++
                }
            }

            RecurrenceFrequency.EVERY_N_MONTHS -> {
                val anchorDay = startDate.dayOfMonth
                var step = 0
                while (step < maxCount && step < MAX_SAFETY_ITERATIONS) {
                    val ym = YearMonth.from(startDate).plusMonths(step.toLong() * interval.toLong())
                    val clampedDay = anchorDay.coerceAtMost(ym.lengthOfMonth())
                    val candidate = ym.atDay(clampedDay)
                    if (candidate.toEpochDay() > hardEnd) break
                    dates += candidate.toEpochDay()
                    step++
                }
            }

            RecurrenceFrequency.YEARLY -> {
                val anchorMonth = startDate.monthValue
                val anchorDay = startDate.dayOfMonth
                var step = 0
                while (step < maxCount && step < MAX_SAFETY_ITERATIONS) {
                    val ym = YearMonth.of(startDate.year + step, anchorMonth)
                    val clampedDay = anchorDay.coerceAtMost(ym.lengthOfMonth())
                    val candidate = ym.atDay(clampedDay)
                    if (candidate.toEpochDay() > hardEnd) break
                    dates += candidate.toEpochDay()
                    step++
                }
            }

            RecurrenceFrequency.FIXED_DAY_OF_MONTH -> {
                val fixedDay = (schedule.fixedDayOfMonth ?: startDate.dayOfMonth).coerceIn(1, 31)
                var ym = YearMonth.from(startDate)
                val firstInStartMonth = ym.atDay(fixedDay.coerceAtMost(ym.lengthOfMonth()))
                if (firstInStartMonth.isBefore(startDate)) {
                    ym = ym.plusMonths(1)
                }
                var count = 0
                while (count < maxCount && count < MAX_SAFETY_ITERATIONS) {
                    val candidate = ym.atDay(fixedDay.coerceAtMost(ym.lengthOfMonth()))
                    if (candidate.toEpochDay() > hardEnd) break
                    dates += candidate.toEpochDay()
                    ym = ym.plusMonths(1)
                    count++
                }
            }

            RecurrenceFrequency.LAST_DAY_OF_MONTH -> {
                var ym = YearMonth.from(startDate)
                var count = 0
                while (count < maxCount && count < MAX_SAFETY_ITERATIONS) {
                    val candidate = ym.atEndOfMonth()
                    if (candidate.isBefore(startDate)) {
                        ym = ym.plusMonths(1)
                        continue
                    }
                    if (candidate.toEpochDay() > hardEnd) break
                    dates += candidate.toEpochDay()
                    ym = ym.plusMonths(1)
                    count++
                }
            }

            RecurrenceFrequency.MULTI_DAYS_OF_MONTH -> {
                val targetDays = parseIntCsv(schedule.customDaysCsv, 1, 31)
                    .ifEmpty { listOf(15, 30) }
                var ym = YearMonth.from(startDate)
                var count = 0
                var monthsChecked = 0
                while (count < maxCount && monthsChecked < 600) {
                    val resolvedMonthDays = targetDays
                        .map { it.coerceAtMost(ym.lengthOfMonth()) }
                        .distinct()
                        .sorted()
                    var exceededHardEnd = false
                    for (day in resolvedMonthDays) {
                        val candidate = ym.atDay(day)
                        if (candidate.isBefore(startDate)) continue
                        if (candidate.toEpochDay() > hardEnd) {
                            exceededHardEnd = true
                            break
                        }
                        dates += candidate.toEpochDay()
                        count++
                        if (count >= maxCount) break
                    }
                    if (exceededHardEnd) break
                    ym = ym.plusMonths(1)
                    monthsChecked++
                }
            }

            RecurrenceFrequency.CUSTOM_WEEKDAYS -> {
                val weekdays = parseIntCsv(schedule.customDaysCsv, 1, 7)
                    .ifEmpty { listOf(startDate.dayOfWeek.value) }
                    .toSet()
                var current = startDate
                var count = 0
                var safetyDays = 0
                while (current.toEpochDay() <= hardEnd && count < maxCount && safetyDays < MAX_SAFETY_ITERATIONS * 7) {
                    if (current.dayOfWeek.value in weekdays) {
                        dates += current.toEpochDay()
                        count++
                    }
                    current = current.plusDays(1)
                    safetyDays++
                }
            }
        }

        return dates
    }

    /**
     * Generates a quick batch of [count] dates starting at [firstDateEpochDay] spaced every [everyNDays] days.
     */
    fun generateBatchDates(
        firstDateEpochDay: Long,
        count: Int,
        everyNDays: Int,
    ): List<Long> {
        val safeCount = count.coerceIn(1, 60)
        val step = everyNDays.coerceAtLeast(1).toLong()
        return (0 until safeCount).map { idx -> firstDateEpochDay + idx * step }
    }

    /**
     * Estimates the monthly equivalent cost (in cents) of any recurring schedule/subscription.
     */
    fun monthlyEquivalentCents(schedule: ScheduleEntity): Long {
        val amount = schedule.baseAmountCents.toDouble()
        val interval = schedule.interval.coerceAtLeast(1).toDouble()
        val monthly = when (schedule.frequency) {
            RecurrenceFrequency.ONCE -> amount
            RecurrenceFrequency.DAILY -> amount * 30.0
            RecurrenceFrequency.WEEKLY -> amount * (52.0 / 12.0)
            RecurrenceFrequency.EVERY_N_DAYS -> amount * (30.0 / interval)
            RecurrenceFrequency.EVERY_N_WEEKS -> amount * (52.0 / (12.0 * interval))
            RecurrenceFrequency.EVERY_N_MONTHS -> amount / interval
            RecurrenceFrequency.MONTHLY,
            RecurrenceFrequency.FIXED_DAY_OF_MONTH,
            RecurrenceFrequency.LAST_DAY_OF_MONTH,
            -> amount
            RecurrenceFrequency.YEARLY -> amount / 12.0
            RecurrenceFrequency.MULTI_DAYS_OF_MONTH -> {
                val perMonth = parseIntCsv(schedule.customDaysCsv, 1, 31).size.coerceAtLeast(1)
                amount * perMonth
            }
            RecurrenceFrequency.CUSTOM_WEEKDAYS -> {
                val perWeek = parseIntCsv(schedule.customDaysCsv, 1, 7).size.coerceAtLeast(1)
                amount * perWeek * (52.0 / 12.0)
            }
        }
        return monthly.roundToLong()
    }

    /**
     * Resolves all occurrences for all [schedules] within [rangeStartEpochDay..rangeEndEpochDay]
     * (filtering by effectiveDateEpochDay so moved occurrences appear cleanly on their new date),
     * merging persisted overrides from [overrides].
     */
    fun resolveOccurrences(
        schedules: List<ScheduleEntity>,
        overrides: List<ScheduleOccurrenceEntity>,
        rangeStartEpochDay: Long,
        rangeEndEpochDay: Long,
        todayEpochDay: Long,
        includeSkipped: Boolean = true,
    ): List<ResolvedOccurrence> {
        val overrideMap = overrides.associateBy { it.scheduleId to it.originalDateEpochDay }
        val generationHorizon = rangeEndEpochDay + 62L

        val resolved = mutableListOf<ResolvedOccurrence>()
        for (schedule in schedules) {
            if (!schedule.isActive) continue
            val rawDates = generateOccurrenceDates(schedule, generationHorizon)
            for (origDate in rawDates) {
                val override = overrideMap[schedule.id to origDate]
                val effectiveDate = override?.effectiveDateEpochDay ?: origDate
                if (effectiveDate < rangeStartEpochDay || effectiveDate > rangeEndEpochDay) continue

                val status = override?.status ?: OccurrenceStatus.PENDING
                if (!includeSkipped && status == OccurrenceStatus.SKIPPED) continue

                val targetAmount = override?.overrideAmountCents ?: schedule.baseAmountCents
                val paidAmount = override?.paidAmountCents ?: 0L
                val isOverdue = (status == OccurrenceStatus.PENDING || status == OccurrenceStatus.PARTIAL) &&
                    effectiveDate < todayEpochDay

                resolved += ResolvedOccurrence(
                    schedule = schedule,
                    originalDateEpochDay = origDate,
                    effectiveDateEpochDay = effectiveDate,
                    title = override?.overrideTitle ?: schedule.title,
                    type = schedule.type,
                    targetAmountCents = targetAmount,
                    paidAmountCents = paidAmount,
                    currency = schedule.currency,
                    accountId = override?.overrideAccountId ?: schedule.accountId,
                    categoryId = override?.overrideCategoryId ?: schedule.categoryId,
                    note = override?.overrideNote ?: schedule.note,
                    status = status,
                    actualPaymentDateEpochDay = override?.actualPaymentDateEpochDay,
                    isMoved = effectiveDate != origDate,
                    isOverdue = isOverdue,
                )
            }
        }

        return resolved.sortedWith(
            compareBy<ResolvedOccurrence> { it.effectiveDateEpochDay }
                .thenBy { it.schedule.id }
        )
    }

    private val weekdayShortNames = mapOf(
        1 to "Lun", 2 to "Mar", 3 to "Mié", 4 to "Jue", 5 to "Vie", 6 to "Sáb", 7 to "Dom",
    )

    fun describeRecurrenceEs(schedule: ScheduleEntity): String {
        val base = when (schedule.frequency) {
            RecurrenceFrequency.ONCE -> "Pago único"
            RecurrenceFrequency.DAILY -> "Diario"
            RecurrenceFrequency.WEEKLY -> "Semanal"
            RecurrenceFrequency.EVERY_N_DAYS -> "Cada ${schedule.interval} días"
            RecurrenceFrequency.EVERY_N_WEEKS -> "Cada ${schedule.interval} semanas"
            RecurrenceFrequency.EVERY_N_MONTHS -> "Cada ${schedule.interval} meses"
            RecurrenceFrequency.MONTHLY -> "Mensual"
            RecurrenceFrequency.YEARLY -> "Anual"
            RecurrenceFrequency.FIXED_DAY_OF_MONTH -> "Día ${schedule.fixedDayOfMonth ?: LocalDate.ofEpochDay(schedule.startDateEpochDay).dayOfMonth} de cada mes"
            RecurrenceFrequency.LAST_DAY_OF_MONTH -> "Último día de cada mes"
            RecurrenceFrequency.MULTI_DAYS_OF_MONTH -> {
                val days = parseIntCsv(schedule.customDaysCsv, 1, 31).ifEmpty { listOf(15, 30) }
                "Días ${days.joinToString(", ")} de cada mes"
            }
            RecurrenceFrequency.CUSTOM_WEEKDAYS -> {
                val days = parseIntCsv(schedule.customDaysCsv, 1, 7).mapNotNull { weekdayShortNames[it] }
                "Cada ${days.joinToString(", ").ifBlank { "semana" }}"
            }
        }
        val limitSuffix = when {
            schedule.maxOccurrences != null -> " · ${schedule.maxOccurrences} veces"
            schedule.endDateEpochDay != null -> " · hasta ${LocalDate.ofEpochDay(schedule.endDateEpochDay)}"
            else -> ""
        }
        return "$base$limitSuffix"
    }
}
