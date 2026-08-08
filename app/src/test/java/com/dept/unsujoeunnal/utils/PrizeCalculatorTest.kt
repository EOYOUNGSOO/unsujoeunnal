package com.dept.unsujoeunnal.utils

import com.dept.unsujoeunnal.data.model.PrizeMode
import org.junit.Assert.assertEquals
import org.junit.Test

class PrizeCalculatorTest {
    @Test
    fun totalSplit_dividesEvenly() {
        val amounts = calculateAmounts(
            winners = listOf("A", "B"),
            presetAmount = 10000,
            mode = PrizeMode.TOTAL_SPLIT
        )
        assertEquals(listOf("A" to 5000, "B" to 5000), amounts)
    }

    @Test
    fun totalSplit_distributesRemainder() {
        val amounts = calculateAmounts(
            winners = listOf("A", "B", "C"),
            presetAmount = 10000,
            mode = PrizeMode.TOTAL_SPLIT
        )
        assertEquals(10000, amounts.sumOf { it.second })
        assertEquals(listOf("A" to 3334, "B" to 3333, "C" to 3333), amounts)
    }

    @Test
    fun totalSplit_singleWinnerGetsAll() {
        val amounts = calculateAmounts(
            winners = listOf("A"),
            presetAmount = 7000,
            mode = PrizeMode.TOTAL_SPLIT
        )
        assertEquals(listOf("A" to 7000), amounts)
    }

    @Test
    fun individual_multipliesPerWinner() {
        val amounts = calculateAmounts(
            winners = listOf("A", "B"),
            presetAmount = 3000,
            mode = PrizeMode.INDIVIDUAL
        )
        assertEquals(listOf("A" to 3000, "B" to 3000), amounts)
    }
}
