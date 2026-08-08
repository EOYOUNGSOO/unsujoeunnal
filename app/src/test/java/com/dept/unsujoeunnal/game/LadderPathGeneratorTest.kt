package com.dept.unsujoeunnal.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LadderPathGeneratorTest {

    @Test
    fun winnerCountAlwaysMatches() {
        for (n in 2..50) {
            val participants = (1..n).map { "P$it" }
            val winnerCount = (1 until n).random()
            val result = LadderPathGenerator.generate(
                participants = participants,
                winnerCount = winnerCount,
                random = Random(n * 31 + winnerCount)
            )
            assertEquals(winnerCount, result.winnerParticipants.size)
        }
    }

    @Test
    fun finalPositionsArePermutation() {
        val participants = (1..12).map { "M$it" }
        val result = LadderPathGenerator.generate(participants, winnerCount = 3, random = Random(42))
        assertEquals(participants.size, result.finalPositions.toSet().size)
        assertTrue(result.finalPositions.all { it in participants.indices })
    }

    @Test
    fun everyAdjacentSwimlaneIsConnectedByRung() {
        for (n in 2..20) {
            val participants = (1..n).map { "P$it" }
            val result = LadderPathGenerator.generate(
                participants = participants,
                winnerCount = 1,
                random = Random(100 + n)
            )
            assertEquals(9, result.rowCount)
            for (left in 0 until n - 1) {
                assertTrue(
                    "rail $left should connect to ${left + 1}",
                    result.rungs.any { it.leftRailIndex == left }
                )
            }
        }
    }

    @Test
    fun randomResultsDifferAcrossCalls() {
        val participants = listOf("A", "B", "C", "D", "E")
        val results = (1..8).map { seed ->
            LadderPathGenerator.generate(participants, winnerCount = 2, random = Random(seed))
        }
        val uniqueRungs = results.map { it.rungs }.toSet()
        val uniqueWinners = results.map { it.winnerParticipants }.toSet()
        assertTrue(uniqueRungs.size > 1 || uniqueWinners.size > 1)
    }
}
