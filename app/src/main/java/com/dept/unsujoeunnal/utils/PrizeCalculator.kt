package com.dept.unsujoeunnal.utils

import com.dept.unsujoeunnal.data.model.PrizeMode

fun calculateAmounts(
    winners: List<String>,
    presetAmount: Int,
    mode: PrizeMode
): List<Pair<String, Int>> = when (mode) {
    PrizeMode.INDIVIDUAL -> winners.map { it to presetAmount }
    PrizeMode.TOTAL_SPLIT -> {
        if (winners.isEmpty() || presetAmount <= 0) emptyList()
        else {
            val count = winners.size
            val base = presetAmount / count
            val remainder = presetAmount % count
            // 나머지는 앞에서부터 1원씩 배분하여 총액이 정확히 맞도록 함
            winners.mapIndexed { index, name ->
                name to (base + if (index < remainder) 1 else 0)
            }
        }
    }
}

/** 총액분배 미리보기용 1인당 금액(균등 몫, 나머지 무시) */
fun previewPerWinnerAmount(totalAmount: Int, winnerCount: Int): Int {
    if (winnerCount <= 0 || totalAmount <= 0) return 0
    return totalAmount / winnerCount
}
