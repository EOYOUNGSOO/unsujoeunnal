package com.dept.unsujoeunnal.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class PeriodRangeTest {

    @Test
    fun weekRange_usesKoreaTimezone_notUtcDevice() {
        // 한국 시각 2026-08-12(수) 기준 → 주 시작은 8/10(월) 00:00 KST
        val today = LocalDate.of(2026, 8, 12)
        val (start, end) = periodRange(Period.WEEK, today = today, zone = AppZoneId)

        val utc = ZoneId.of("UTC")
        val startKst = start.toDate().toInstant().atZone(AppZoneId)
        val startUtc = start.toDate().toInstant().atZone(utc)

        assertEquals(10, startKst.dayOfMonth)
        assertEquals(0, startKst.hour)
        // UTC로는 전날 15:00 (KST=UTC+9)
        assertEquals(9, startUtc.dayOfMonth)
        assertEquals(15, startUtc.hour)

        // 8/10 01:00 KST(= 8/9 16:00 UTC)는 주간에 포함되어야 함
        val earlyMondayKst = LocalDate.of(2026, 8, 10)
            .atTime(1, 0)
            .atZone(AppZoneId)
            .toInstant()
        assertTrue(!earlyMondayKst.isBefore(start.toDate().toInstant()))
        assertTrue(!earlyMondayKst.isAfter(end.toDate().toInstant()))
    }

    @Test
    fun weekRange_withUtcZone_wouldExcludeEarlyMondayKst() {
        // 기기 TZ가 UTC면(구 버그) 같은 세션이 주간에서 빠질 수 있음
        val today = LocalDate.of(2026, 8, 12)
        val utc = ZoneId.of("UTC")
        val (startUtc, _) = periodRange(Period.WEEK, today = today, zone = utc)

        val earlyMondayKst = LocalDate.of(2026, 8, 10)
            .atTime(1, 0)
            .atZone(AppZoneId)
            .toInstant()
        assertTrue(earlyMondayKst.isBefore(startUtc.toDate().toInstant()))
    }
}
