package com.dept.unsujoeunnal.utils

import com.dept.unsujoeunnal.data.model.RankingEntry
import kotlin.math.round

/**
 * 랭킹 계산용으로 세션에서 읽어 온 이름 목록.
 * 이 값은 화면에 그리기 직전에만 쓰며, Firestore에는 다시 쓰지 않는다.
 */
data class RankingSessionSlice(
    val participantNames: List<String>,
    val winnerNames: List<String>
)

/**
 * 기존 그룹/전국 랭킹과 같은 대상·같은 순서를 유지한 채 참여 횟수만 붙인다.
 *
 * - 당첨 횟수는 winnerIds에 적힌 횟수 그대로다.
 * - 정렬은 당첨 횟수 내림차순이고, 동점은 세션 순서대로 이름을 펼쳤을 때 먼저 나온 순서를 유지한다.
 * - 당첨이 한 번도 없는 참가자는 넣지 않는다.
 * - 참여 횟수는 그 이름이 participantIds 또는 winnerIds에 들어 있는 세션 수다.
 *   participantIds가 없는 예전 문서는 당첨된 세션만 참여로 센다.
 */
fun aggregateRanking(sessions: List<RankingSessionSlice>): List<RankingEntry> {
    val playCounts = HashMap<String, Int>()
    val winnerSequence = ArrayList<String>()
    for (session in sessions) {
        val played = LinkedHashSet<String>()
        session.participantNames.forEach { played.add(it) }
        session.winnerNames.forEach { played.add(it) }
        played.forEach { name ->
            playCounts[name] = (playCounts[name] ?: 0) + 1
        }
        winnerSequence.addAll(session.winnerNames)
    }
    return winnerSequence
        .groupingBy { it }
        .eachCount()
        .entries
        .sortedByDescending { it.value }
        .map { (name, wins) ->
            RankingEntry(
                name = name,
                winCount = wins,
                playCount = playCounts[name] ?: 0
            )
        }
}

/** 당첨율 표시. 참여가 없으면 0%. 소수 한 자리까지 반올림한다. */
fun formatHitRate(winCount: Int, playCount: Int): String {
    if (playCount <= 0 || winCount <= 0) return "0%"
    val scaled = round(winCount * 1000.0 / playCount).toInt()
    val whole = scaled / 10
    val frac = scaled % 10
    return if (frac == 0) "$whole%" else "$whole.$frac%"
}

/** Firestore 배열 필드. 필드가 없거나 타입이 달라도 빈 목록으로 읽는다. */
fun firestoreNameList(value: Any?): List<String> =
    (value as? List<*>)?.mapNotNull { it as? String }.orEmpty()
