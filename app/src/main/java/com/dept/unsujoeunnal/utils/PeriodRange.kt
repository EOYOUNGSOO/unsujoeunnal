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

/**
 * 앱 공통 타임존.
 * 기기 로컬 TZ(에뮬레이터 UTC 등)에 따라 주간/월간 조회 범위가 달라지지 않도록
 * 한국 시간으로 고정합니다.
 */
val AppZoneId: ZoneId = ZoneId.of("Asia/Seoul")

fun periodRange(
    period: Period,
    today: LocalDate = LocalDate.now(AppZoneId),
    zone: ZoneId = AppZoneId
): Pair<Timestamp, Timestamp> {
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
