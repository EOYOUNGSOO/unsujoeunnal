package com.dept.unsujoeunnal.data.model

import java.time.LocalDate

data class RankingEntry(
    val name: String,
    val winCount: Int,
    /** 기간 내 참여한 게임 수. 저장값이 아니라 조회할 때 계산한다. */
    val playCount: Int = 0
)

data class GameSessionSummary(
    val id: String,
    val gameName: String,
    val playedAtMillis: Long,
    val participantIds: List<String>,
    val characterMap: Map<String, String>,
    val winnerIds: List<String>,
    val totalAmount: Int,
    /** 당첨자별 금액 (memberId → amount) */
    val amountByMember: Map<String, Int> = emptyMap(),
    val prizeMode: PrizeMode = PrizeMode.TOTAL_SPLIT,
    val winnerCount: Int = 0
)

data class DailyStat(
    val date: LocalDate,
    val participantCount: Int,
    val winnerNames: List<String>,
    val totalAmount: Int,
    val sessionCount: Int,
    val sessions: List<GameSessionSummary>
)

/** 부서 통계 엑셀형 테이블 한 행 (기간 내 부서원별 당첨 집계) */
data class MemberWinStatRow(
    val memberName: String,
    /** 기간 내 당첨 횟수 */
    val winCount: Int,
    /**
     * 당첨일 표시. 예: 20260807(2회), 20260808(1회)
     * (같은 날 여러 번 당첨이면 괄호 횟수에 반영)
     */
    val winDatesLabel: String,
    val totalWonAmount: Int
)
