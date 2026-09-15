package com.dept.unsujoeunnal.data.repository

import com.dept.unsujoeunnal.data.model.DailyStat
import com.dept.unsujoeunnal.data.model.GameSessionSummary
import com.dept.unsujoeunnal.data.model.MemberWinStatRow
import com.dept.unsujoeunnal.data.model.PrizeMode
import com.dept.unsujoeunnal.utils.Period
import com.dept.unsujoeunnal.utils.AppZoneId
import com.dept.unsujoeunnal.utils.periodRange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class DepartmentStatsRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    fun observeDailyStats(groupCode: String, period: Period): Flow<List<DailyStat>> =
        observeSessions(groupCode, period).map { sessions ->
            sessions
                .groupBy { session ->
                    Instant.ofEpochMilli(session.playedAtMillis)
                        .atZone(AppZoneId)
                        .toLocalDate()
                }
                .map { (date, daySessions) ->
                    DailyStat(
                        date = date,
                        participantCount = daySessions.sumOf { it.participantIds.size },
                        winnerNames = daySessions.flatMap { it.winnerIds }.distinct(),
                        totalAmount = daySessions.sumOf { it.totalAmount },
                        sessionCount = daySessions.size,
                        sessions = daySessions
                    )
                }
                .sortedByDescending { it.date }
        }

    /** 부서원별 당첨 횟수·당첨일 집계 (횟수 내림차순) */
    fun observeMemberWinRows(groupCode: String, period: Period): Flow<List<MemberWinStatRow>> =
        observeSessions(groupCode, period).map { sessions ->
            buildMemberWinRows(sessions)
        }

    /** 기간 내 게임 세션 (날짜 내림차순) */
    fun observeSessionsDescending(
        groupCode: String,
        period: Period
    ): Flow<List<GameSessionSummary>> =
        observeSessions(groupCode, period).map { sessions ->
            sessions.sortedByDescending { it.playedAtMillis }
        }

    private fun observeSessions(
        groupCode: String,
        period: Period
    ): Flow<List<GameSessionSummary>> = callbackFlow {
        if (groupCode.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val (start, end) = periodRange(period)
        val registration = firestore.collection("groups")
            .document(groupCode)
            .collection("gameSessions")
            .whereGreaterThanOrEqualTo("playedAt", start)
            .whereLessThanOrEqualTo("playedAt", end)
            .orderBy("playedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val sessions = snapshot?.documents?.map { doc ->
                    doc.toSessionSummary()
                }.orEmpty()
                trySend(sessions)
            }
        awaitClose { registration.remove() }
    }

    companion object {
        private val WIN_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd")

        fun buildMemberWinRows(sessions: List<GameSessionSummary>): List<MemberWinStatRow> {
            data class Acc(
                var winCount: Int = 0,
                var totalWonAmount: Int = 0,
                val winsByDate: MutableMap<LocalDate, Int> = linkedMapOf()
            )
            val acc = linkedMapOf<String, Acc>()
            sessions.forEach { session ->
                val date = Instant.ofEpochMilli(session.playedAtMillis)
                    .atZone(AppZoneId)
                    .toLocalDate()
                session.winnerIds.forEach { name ->
                    val row = acc.getOrPut(name) { Acc() }
                    row.winCount += 1
                    row.totalWonAmount += session.amountByMember[name] ?: 0
                    row.winsByDate[date] = (row.winsByDate[date] ?: 0) + 1
                }
            }
            return acc.entries
                .map { (name, value) ->
                    val datesLabel = value.winsByDate.entries
                        .sortedByDescending { it.key }
                        .joinToString(", ") { (date, count) ->
                            "${date.format(WIN_DATE_FORMAT)}(${count}회)"
                        }
                    MemberWinStatRow(
                        memberName = name,
                        winCount = value.winCount,
                        winDatesLabel = datesLabel,
                        totalWonAmount = value.totalWonAmount
                    )
                }
                .sortedWith(
                    compareByDescending<MemberWinStatRow> { it.winCount }
                        .thenBy { it.memberName }
                )
        }
    }
}

@Suppress("UNCHECKED_CAST")
internal fun com.google.firebase.firestore.DocumentSnapshot.toSessionSummary(): GameSessionSummary {
    val amountPairs = (get("amounts") as? List<*>)?.mapNotNull { item ->
        val map = item as? Map<*, *> ?: return@mapNotNull null
        val memberId = map["memberId"] as? String ?: return@mapNotNull null
        val amount = (map["amount"] as? Number)?.toInt() ?: return@mapNotNull null
        memberId to amount
    }.orEmpty()
    val amountByMember = amountPairs.toMap()
    val playedAt = getTimestamp("playedAt")?.toDate()?.time ?: 0L
    val characterMap = (get("characterMap") as? Map<*, *>)
        ?.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            val value = v as? String ?: return@mapNotNull null
            key to value
        }
        ?.toMap()
        .orEmpty()
    val participantIds = (get("participantIds") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
    val winnerIds = (get("winnerIds") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
    return GameSessionSummary(
        id = id,
        gameName = getString("gameName").orEmpty(),
        playedAtMillis = playedAt,
        participantIds = participantIds,
        characterMap = characterMap,
        winnerIds = winnerIds,
        totalAmount = amountPairs.sumOf { it.second },
        amountByMember = amountByMember,
        prizeMode = runCatching {
            PrizeMode.valueOf(getString("prizeMode") ?: PrizeMode.TOTAL_SPLIT.name)
        }.getOrDefault(PrizeMode.TOTAL_SPLIT),
        winnerCount = (getLong("winnerCount") ?: winnerIds.size.toLong()).toInt()
    )
}
