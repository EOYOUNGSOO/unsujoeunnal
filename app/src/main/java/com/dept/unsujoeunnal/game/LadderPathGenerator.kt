package com.dept.unsujoeunnal.game

data class LadderRung(val row: Int, val leftRailIndex: Int)

data class LadderResult(
    val rungs: List<LadderRung>,
    val finalPositions: List<Int>, // index = 시작 레일, value = 도착 슬롯
    val winnerSlots: Set<Int>,
    val winnerParticipants: Set<String>,
    /** 세로 구간(행) 수 — 생성·표시·경로 추적에 동일하게 사용 */
    val rowCount: Int
)

object LadderPathGenerator {
    fun generate(
        participants: List<String>,
        winnerCount: Int,
        rows: Int = 9,
        rungProbability: Double = 0.45,
        random: kotlin.random.Random = kotlin.random.Random.Default
    ): LadderResult {
        require(participants.size >= 2) { "participants must be at least 2" }
        require(winnerCount in 1 until participants.size) {
            "winnerCount must be in 1..(participants-1)"
        }
        require(rows >= 2) { "rows must be at least 2" }

        // 발판 보강·난수로 간헐적 불일치가 날 수 있어 재시도 (UI 크래시 방지)
        var lastError: IllegalArgumentException? = null
        repeat(24) {
            try {
                return generateOnce(
                    participants = participants,
                    winnerCount = winnerCount,
                    rows = rows,
                    rungProbability = rungProbability,
                    random = random
                )
            } catch (e: IllegalArgumentException) {
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("ladder generate failed")
    }

    private fun generateOnce(
        participants: List<String>,
        winnerCount: Int,
        rows: Int,
        rungProbability: Double,
        random: kotlin.random.Random
    ): LadderResult {
        val n = participants.size
        val rungs = mutableListOf<LadderRung>()
        for (row in 0 until rows) {
            var i = 0
            while (i < n - 1) {
                if (random.nextDouble() < rungProbability) {
                    rungs += LadderRung(row = row, leftRailIndex = i)
                    i += 2
                } else {
                    i += 1
                }
            }
        }

        ensureAllAdjacentRailsConnected(
            rungs = rungs,
            railCount = n,
            rows = rows,
            random = random
        )

        val finalPositions = computeFinalPositions(n, rows, rungs)
        require(finalPositions.toSet().size == n) { "finalPositions must be a permutation" }

        val winnerSlots = (0 until n).shuffled(random).take(winnerCount).toSet()
        val winners = participants.mapIndexedNotNull { index, name ->
            if (finalPositions[index] in winnerSlots) name else null
        }.toSet()

        require(winners.size == winnerCount) {
            "winner count mismatch: expected $winnerCount got ${winners.size}"
        }

        return LadderResult(
            rungs = rungs.toList(),
            finalPositions = finalPositions.toList(),
            winnerSlots = winnerSlots,
            winnerParticipants = winners,
            rowCount = rows
        )
    }

    /**
     * 모든 인접 레일 쌍(i, i+1)에 가로 발판이 최소 1개 있도록 보강한다.
     * 같은 행에서 연속 발판(i와 i+1)이 겹치지 않게 배치한다.
     */
    internal fun ensureAllAdjacentRailsConnected(
        rungs: MutableList<LadderRung>,
        railCount: Int,
        rows: Int,
        random: kotlin.random.Random
    ) {
        for (left in 0 until railCount - 1) {
            val already = rungs.any { it.leftRailIndex == left }
            if (already) continue

            val candidates = (0 until rows).filter { row ->
                canPlaceRung(rungs, row, left)
            }
            val row = if (candidates.isNotEmpty()) {
                candidates.random(random)
            } else {
                val fallbackRow = random.nextInt(rows)
                rungs.removeAll {
                    it.row == fallbackRow &&
                        (it.leftRailIndex == left - 1 || it.leftRailIndex == left + 1)
                }
                fallbackRow
            }
            rungs += LadderRung(row = row, leftRailIndex = left)
        }
    }

    private fun canPlaceRung(rungs: List<LadderRung>, row: Int, left: Int): Boolean {
        if (rungs.any { it.row == row && it.leftRailIndex == left }) return false
        if (rungs.any { it.row == row && it.leftRailIndex == left - 1 }) return false
        if (rungs.any { it.row == row && it.leftRailIndex == left + 1 }) return false
        return true
    }

    private fun computeFinalPositions(
        n: Int,
        rows: Int,
        rungs: List<LadderRung>
    ): IntArray {
        val finalPositions = IntArray(n)
        for (start in 0 until n) {
            var pos = start
            for (row in 0 until rows) {
                val goRight = rungs.any { it.row == row && it.leftRailIndex == pos }
                val goLeft = rungs.any { it.row == row && it.leftRailIndex == pos - 1 }
                when {
                    goRight -> pos += 1
                    goLeft -> pos -= 1
                }
            }
            finalPositions[start] = pos
        }
        return finalPositions
    }
}
