package com.dept.unsujoeunnal.utils

import com.google.firebase.Timestamp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.Date

enum class Period {
    WEEK, MONTH, YEAR
}

fun periodRange(
    period: Period,
    today: LocalDate = LocalDate.now()
): Pair<Timestamp, Timestamp> {
    val zone = ZoneId.systemDefault()
    val startDate = when (period) {
        Period.WEEK -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        Period.MONTH -> today.withDayOfMonth(1)
        Period.YEAR -> today.withDayOfYear(1)
    }
    val start = Timestamp(Date.from(startDate.atStartOfDay(zone).toInstant()))
    val end = Timestamp(
        Date.from(today.atTime(LocalTime.of(23, 59, 59)).atZone(zone).toInstant())
    )
    return start to end
}
