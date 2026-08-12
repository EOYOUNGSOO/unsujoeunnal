package com.dept.unsujoeunnal.utils

import com.dept.unsujoeunnal.data.repository.PrizePresetRepository

/**
 * 결과 공유 텍스트.
 * - 제목(게임명)
 * - 참가자 전원(당첨/미당첨 표시)
 * - 당첨 금액(확정된 경우)
 */
fun buildGameResultShareText(
    gameName: String,
    participants: List<String>,
    winners: Collection<String>,
    characters: Map<String, String> = emptyMap(),
    amountByMember: Map<String, Int> = emptyMap()
): String {
    val winnerSet = winners.toSet()
    val ordered = participants.ifEmpty { winnerSet.toList() }
    return buildString {
        appendLine(gameName.ifBlank { "운수좋은날 결과" })
        appendLine()
        appendLine("참가자:")
        ordered.forEach { name ->
            val emoji = characters[name].orEmpty().let { if (it.isBlank()) "" else "$it " }
            val isWinner = name in winnerSet
            val amount = amountByMember[name]
            val status = when {
                isWinner && amount != null && amount > 0 ->
                    "당첨 · ${PrizePresetRepository.formatLabel(amount)}"
                isWinner -> "당첨 · 금액 미정"
                else -> "미당첨"
            }
            appendLine("- $emoji$name · $status")
        }
    }.trimEnd()
}
