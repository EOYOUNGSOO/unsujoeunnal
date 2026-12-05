package com.dept.unsujoeunnal.data.repository

import com.dept.unsujoeunnal.data.model.GameSessionData
import com.dept.unsujoeunnal.data.model.GameSessionSummary
import com.dept.unsujoeunnal.utils.AppZoneId
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import java.time.LocalDate

class GameSessionRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val authRepository: AuthRepository = AuthRepository(auth)
) {
    suspend fun uploadGameSession(
        groupCode: String,
        session: GameSessionData
    ): Result<String> {
        return try {
            val uidResult = authRepository.ensureAnonymousSignIn()
            val uid = uidResult.getOrElse { return Result.failure(it) }
                .ifBlank { return Result.failure(IllegalStateException("익명 인증 uid가 없습니다.")) }

            val ref = firestore.collection("groups")
                .document(groupCode)
                .collection("gameSessions")
                .add(
                    mapOf(
                        "gameName" to session.gameName,
                        "playedAt" to FieldValue.serverTimestamp(),
                        "participantIds" to session.participantIds,
                        "characterMap" to session.characterMap,
                        "winnerCount" to session.winnerCount,
                        "prizeMode" to session.prizeMode.name,
                        "amounts" to session.amounts.map { (memberId, amount) ->
                            mapOf("memberId" to memberId, "amount" to amount)
                        },
                        "winnerIds" to session.winnerIds,
                        "tagId" to session.tagId,
                        "createdByUid" to uid
                    )
                ).await()
            Result.success(ref.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 앱 밖에서 한 게임 결과를 새 gameSessions 문서로만 추가한다.
     * 기존 문서는 읽거나 수정하지 않는다.
     *
     * [playedAt]이 null이면 오늘 시각으로 서버 타임스탬프를 쓰고,
     * 값이 있으면 그 시각을 새 문서에만 넣는다.
     * manualEntry 필드는 이 경로에서 만드는 문서에만 있다.
     */
    suspend fun uploadManualGameSession(
        groupCode: String,
        session: GameSessionData,
        playedAt: Timestamp? = null
    ): Result<String> {
        if (groupCode.isBlank()) {
            return Result.failure(IllegalArgumentException("그룹 정보가 없습니다."))
        }
        if (session.participantIds.size < 2) {
            return Result.failure(IllegalArgumentException("참가자는 2명 이상이어야 합니다."))
        }
        if (session.winnerIds.isEmpty()) {
            return Result.failure(IllegalArgumentException("당첨자를 1명 이상 선택해주세요."))
        }
        if (!session.participantIds.containsAll(session.winnerIds)) {
            return Result.failure(IllegalArgumentException("당첨자는 참가자 중에서만 선택할 수 있습니다."))
        }
        if (playedAt != null) {
            val endOfToday = LocalDate.now(AppZoneId)
                .atTime(23, 59, 59)
                .atZone(AppZoneId)
                .toInstant()
            if (playedAt.toDate().toInstant().isAfter(endOfToday)) {
                return Result.failure(IllegalArgumentException("미래 날짜는 등록할 수 없습니다."))
            }
        }
        return try {
            val uidResult = authRepository.ensureAnonymousSignIn()
            val uid = uidResult.getOrElse { return Result.failure(it) }
                .ifBlank { return Result.failure(IllegalStateException("익명 인증 uid가 없습니다.")) }

            val payload = hashMapOf<String, Any?>(
                "gameName" to session.gameName,
                "playedAt" to (playedAt ?: FieldValue.serverTimestamp()),
                "participantIds" to session.participantIds,
                "characterMap" to session.characterMap,
                "winnerCount" to session.winnerCount,
                "prizeMode" to session.prizeMode.name,
                "amounts" to session.amounts.map { (memberId, amount) ->
                    mapOf("memberId" to memberId, "amount" to amount)
                },
                "winnerIds" to session.winnerIds,
                "tagId" to session.tagId,
                "createdByUid" to uid,
                "manualEntry" to true
            )
            val ref = firestore.collection("groups")
                .document(groupCode)
                .collection("gameSessions")
                .add(payload)
                .await()
            Result.success(ref.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** 결과 화면에서 금액 확정 시 기존 세션의 금액만 갱신 */
    suspend fun updateGameSessionAmounts(
        groupCode: String,
        sessionId: String,
        amounts: List<Pair<String, Int>>,
        prizeMode: com.dept.unsujoeunnal.data.model.PrizeMode
    ): Result<Unit> {
        return try {
            if (groupCode.isBlank() || sessionId.isBlank()) {
                return Result.failure(IllegalArgumentException("세션 정보가 없습니다."))
            }
            firestore.collection("groups")
                .document(groupCode)
                .collection("gameSessions")
                .document(sessionId)
                .set(
                    mapOf(
                        "prizeMode" to prizeMode.name,
                        "amounts" to amounts.map { (memberId, amount) ->
                            mapOf("memberId" to memberId, "amount" to amount)
                        }
                    ),
                    SetOptions.merge()
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** 일별기록에서 참가자·당첨자·금액 등 세션 내용 수정 */
    suspend fun updateGameSessionRecord(
        groupCode: String,
        sessionId: String,
        participantIds: List<String>,
        characterMap: Map<String, String>,
        winnerIds: List<String>,
        winnerCount: Int,
        amounts: List<Pair<String, Int>>,
        prizeMode: com.dept.unsujoeunnal.data.model.PrizeMode
    ): Result<Unit> {
        return try {
            if (groupCode.isBlank() || sessionId.isBlank()) {
                return Result.failure(IllegalArgumentException("세션 정보가 없습니다."))
            }
            if (participantIds.size < 2) {
                return Result.failure(IllegalArgumentException("참가자는 2명 이상이어야 합니다."))
            }
            if (winnerIds.isEmpty()) {
                return Result.failure(IllegalArgumentException("당첨자를 1명 이상 선택해주세요."))
            }
            if (!participantIds.containsAll(winnerIds)) {
                return Result.failure(IllegalArgumentException("당첨자는 참가자 중에서만 선택할 수 있습니다."))
            }
            authRepository.ensureAnonymousSignIn().getOrElse { return Result.failure(it) }
            firestore.collection("groups")
                .document(groupCode)
                .collection("gameSessions")
                .document(sessionId)
                .set(
                    mapOf(
                        "participantIds" to participantIds,
                        "characterMap" to characterMap,
                        "winnerIds" to winnerIds,
                        "winnerCount" to winnerCount,
                        "prizeMode" to prizeMode.name,
                        "amounts" to amounts.map { (memberId, amount) ->
                            mapOf("memberId" to memberId, "amount" to amount)
                        }
                    ),
                    SetOptions.merge()
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** 일별기록에서 게임 세션(및 하위 댓글) 삭제 */
    suspend fun deleteGameSession(
        groupCode: String,
        sessionId: String
    ): Result<Unit> {
        return try {
            if (groupCode.isBlank() || sessionId.isBlank()) {
                return Result.failure(IllegalArgumentException("세션 정보가 없습니다."))
            }
            authRepository.ensureAnonymousSignIn().getOrElse { return Result.failure(it) }
            val sessionRef = firestore.collection("groups")
                .document(groupCode)
                .collection("gameSessions")
                .document(sessionId)
            // 본인 댓글만 규칙상 삭제 가능 → 실패해도 세션 삭제는 진행
            val comments = sessionRef.collection("comments").get().await()
            val myUid = auth.currentUser?.uid
            var batch = firestore.batch()
            var ops = 0
            for (doc in comments.documents) {
                if (myUid != null && doc.getString("anonymousUid") == myUid) {
                    batch.delete(doc.reference)
                    ops++
                    if (ops >= 450) {
                        batch.commit().await()
                        batch = firestore.batch()
                        ops = 0
                    }
                }
            }
            batch.delete(sessionRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 최신순 세션 페이징. [observeRecentSessions]는 누적 목록 Flow를 반환하고,
     * [RecentSessionsController.loadMore]로 다음 페이지를 요청한다.
     */
    fun observeRecentSessions(
        groupCode: String,
        pageSize: Int = 20
    ): Pair<Flow<List<GameSessionSummary>>, RecentSessionsController> {
        val controller = RecentSessionsController(firestore, groupCode, pageSize)
        return controller.sessions to controller
    }
}

class RecentSessionsController(
    private val firestore: FirebaseFirestore,
    private val groupCode: String,
    private val pageSize: Int
) {
    private val _sessions = MutableStateFlow<List<GameSessionSummary>>(emptyList())
    val sessions = _sessions.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _endReached = MutableStateFlow(false)
    val endReached = _endReached.asStateFlow()

    private var lastDoc: DocumentSnapshot? = null

    suspend fun loadMore() {
        if (_isLoading.value || _endReached.value || groupCode.isBlank()) return
        _isLoading.value = true
        try {
            var query: Query = firestore.collection("groups")
                .document(groupCode)
                .collection("gameSessions")
                .orderBy("playedAt", Query.Direction.DESCENDING)
                .limit(pageSize.toLong())
            lastDoc?.let { query = query.startAfter(it) }

            val snap = query.get().await()
            if (snap.isEmpty) {
                _endReached.value = true
            } else {
                val page = snap.documents.map { it.toSessionSummary() }
                _sessions.update { it + page }
                lastDoc = snap.documents.lastOrNull()
                if (snap.size() < pageSize) {
                    _endReached.value = true
                }
            }
        } finally {
            _isLoading.value = false
        }
    }

    fun reset() {
        lastDoc = null
        _sessions.value = emptyList()
        _endReached.value = false
        _isLoading.value = false
    }
}
