package com.dept.unsujoeunnal.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class RankingAggregatorTest {

    @Test
    fun keepsWinCountOrderAndFirstSeenTies() {
        val entries = aggregateRanking(
            listOf(
                slice(participants = listOf("김"), winners = listOf("김")),
                slice(participants = listOf("이"), winners = listOf("이")),
                slice(participants = listOf("김", "이"), winners = listOf("이"))
            )
        )
        assertEquals(listOf("이", "김"), entries.map { it.name })
        assertEquals(listOf(2, 1), entries.map { it.winCount })
    }

    @Test
    fun omitsPlayersWhoNeverWon() {
        val entries = aggregateRanking(
            listOf(
                slice(participants = listOf("당첨", "구경"), winners = listOf("당첨")),
                slice(participants = listOf("구경"), winners = emptyList())
            )
        )
        assertEquals(listOf("당첨"), entries.map { it.name })
        assertEquals(1, entries.single().playCount)
    }

    @Test
    fun playCountIncludesSessionsWithoutAWin() {
        val entries = aggregateRanking(
            listOf(
                slice(participants = listOf("김", "이"), winners = listOf("이")),
                slice(participants = listOf("김", "박"), winners = listOf("박")),
                slice(participants = listOf("김"), winners = listOf("김"))
            )
        )
        val kim = entries.first { it.name == "김" }
        assertEquals(1, kim.winCount)
        assertEquals(3, kim.playCount)
        assertEquals("33.3%", formatHitRate(kim.winCount, kim.playCount))
    }

    @Test
    fun missingParticipantIdsStillCountsWinningSessions() {
        val entries = aggregateRanking(
            listOf(
                slice(participants = emptyList(), winners = listOf("김")),
                slice(participants = emptyList(), winners = listOf("김", "이"))
            )
        )
        assertEquals(listOf("김", "이"), entries.map { it.name })
        assertEquals(2, entries.first { it.name == "김" }.playCount)
        assertEquals(1, entries.first { it.name == "이" }.playCount)
    }

    @Test
    fun duplicateWinnerIdsKeepLegacyWinCountButOnePlay() {
        val entry = aggregateRanking(
            listOf(slice(participants = listOf("김", "김"), winners = listOf("김", "김")))
        ).single()
        assertEquals(2, entry.winCount)
        assertEquals(1, entry.playCount)
    }

    @Test
    fun tieOrderIgnoresPlayCount() {
        val entries = aggregateRanking(
            listOf(
                slice(participants = listOf("나", "가"), winners = listOf("나")),
                slice(participants = listOf("가"), winners = listOf("가"))
            )
        )
        assertEquals(listOf("나", "가"), entries.map { it.name })
        assertEquals(listOf(1, 2), entries.map { it.playCount })
    }

    @Test
    fun formatHitRateRoundsToOneDecimal() {
        assertEquals("0%", formatHitRate(0, 4))
        assertEquals("0%", formatHitRate(1, 0))
        assertEquals("100%", formatHitRate(2, 2))
        assertEquals("50%", formatHitRate(1, 2))
        assertEquals("33.3%", formatHitRate(1, 3))
        assertEquals("66.7%", formatHitRate(2, 3))
        assertEquals("12.5%", formatHitRate(1, 8))
    }

    @Test
    fun firestoreNameListTreatsMissingFieldAsEmpty() {
        assertEquals(emptyList<String>(), firestoreNameList(null))
        assertEquals(listOf("김"), firestoreNameList(listOf("김", 1, null)))
    }

    private fun slice(participants: List<String>, winners: List<String>) =
        RankingSessionSlice(participants, winners)
}