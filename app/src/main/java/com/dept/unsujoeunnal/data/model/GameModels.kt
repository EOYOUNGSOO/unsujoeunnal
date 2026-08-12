package com.dept.unsujoeunnal.data.model

data class PrizePreset(
    val id: String = "",
    val amount: Int = 0,
    val label: String = ""
)

data class PurposeTag(
    val id: String = "",
    val label: String = ""
)

enum class PrizeMode {
    TOTAL_SPLIT,
    INDIVIDUAL
}

/** 당첨금 금액 할당 시점 */
enum class AmountAssignTiming {
    /** 사다리 시작 전(당첨자 결정 전)에 금액 설정 */
    BEFORE_WINNERS,
    /** 당첨자 확정 후 결과 화면에서 금액 설정 (예: 커피 구매 후) */
    AFTER_WINNERS
}

/** 당첨설정 화면에서 재사용하는 설정 프리셋 (그룹당 최대 5개) */
data class WinnerConfigPreset(
    val id: String = "",
    val name: String = "",
    val winnerCount: Int = 1,
    val amountAssignTiming: AmountAssignTiming = AmountAssignTiming.BEFORE_WINNERS,
    val prizeMode: PrizeMode = PrizeMode.TOTAL_SPLIT,
    val tagId: String? = null,
    val tagLabel: String? = null
)

data class GameSessionData(
    val gameName: String,
    val participantIds: List<String>,
    val characterMap: Map<String, String>,
    val winnerCount: Int,
    val prizeMode: PrizeMode,
    val amounts: List<Pair<String, Int>>,
    val winnerIds: List<String>,
    val tagId: String?,
    val createdByUid: String
)
