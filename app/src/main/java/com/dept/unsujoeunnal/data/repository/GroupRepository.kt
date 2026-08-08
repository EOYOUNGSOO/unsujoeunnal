package com.dept.unsujoeunnal.data.repository

import com.dept.unsujoeunnal.data.local.UserPreferences
import com.dept.unsujoeunnal.widget.WidgetCache
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await
import java.io.IOException
import java.util.Date
import java.util.UUID
import kotlin.random.Random

class GroupRepository(
    private val userPreferences: UserPreferences,
    private val authRepository: AuthRepository = AuthRepository(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val appContext: android.content.Context? = runCatching {
        com.dept.unsujoeunnal.UnsujoeunnalApp.instance
    }.getOrNull()
) {
    private val groups = firestore.collection(COLLECTION_GROUPS)

    /**
     * 그룹 생성. 성공 시 groupCode 반환.
     */
    suspend fun createGroup(groupName: String): Result<String> {
        val trimmedName = groupName.trim()
        if (trimmedName.isEmpty()) {
            return Result.failure(IllegalArgumentException("그룹명을 입력해주세요."))
        }

        return try {
            val authResult = authRepository.ensureAnonymousSignIn()
            if (authResult.isFailure) {
                return Result.failure(
                    AuthFailedException(authResult.exceptionOrNull())
                )
            }

            var groupCode: String? = null
            for (attempt in 1..MAX_CODE_RETRY) {
                val candidate = generateGroupCode()
                val snapshot = groups.document(candidate).get().await()
                if (!snapshot.exists()) {
                    groupCode = candidate
                    break
                }
            }

            val code = groupCode
                ?: return Result.failure(CodeCollisionException())

            val adminToken = UUID.randomUUID().toString()
            groups.document(code).set(
                mapOf(
                    "groupName" to trimmedName,
                    "adminToken" to adminToken,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "nationalRankingOptIn" to false
                )
            ).await()

            PrizePresetRepository(firestore).seedDefaultPresets(code)
            TagRepository(firestore).seedDefaultTags(code)

            userPreferences.saveAdminSession(
                groupCode = code,
                adminToken = adminToken,
                groupName = trimmedName
            )
            appContext?.let { WidgetCache.updateGroupName(it, trimmedName) }
            Result.success(code)
        } catch (e: CodeCollisionException) {
            Result.failure(e)
        } catch (e: AuthFailedException) {
            Result.failure(e)
        } catch (e: IOException) {
            Result.failure(NetworkException(e))
        } catch (e: Exception) {
            if (isNetworkRelated(e)) {
                Result.failure(NetworkException(e))
            } else {
                Result.failure(e)
            }
        }
    }

    /**
     * 저장된 부서방 중 하나를 활성으로 전환. 위젯 캐시도 갱신한다.
     */
    suspend fun switchGroup(groupCode: String): Result<Unit> {
        val switched = userPreferences.switchToGroup(groupCode)
        if (!switched) {
            return Result.failure(GroupNotFoundException())
        }
        val name = userPreferences.myGroupName.first().orEmpty()
        if (name.isNotBlank()) {
            appContext?.let { WidgetCache.updateGroupName(it, name) }
        }
        return Result.success(Unit)
    }

    /**
     * 그룹 참여: 코드 존재 확인 + 익명 인증 + DataStore(멤버) 저장.
     */
    suspend fun joinGroup(groupCode: String): Result<Unit> {
        val code = groupCode.trim().uppercase()
        if (!code.matches(GROUP_CODE_PATTERN)) {
            return Result.failure(InvalidGroupCodeException())
        }

        return try {
            val snapshot = groups.document(code).get().await()
            if (!snapshot.exists()) {
                return Result.failure(GroupNotFoundException())
            }

            val authResult = authRepository.ensureAnonymousSignIn()
            if (authResult.isFailure) {
                return Result.failure(
                    AuthFailedException(authResult.exceptionOrNull())
                )
            }

            val groupName = snapshot.getString("groupName").orEmpty()
            userPreferences.saveMemberSession(groupCode = code, groupName = groupName)
            if (groupName.isNotBlank()) {
                appContext?.let { WidgetCache.updateGroupName(it, groupName) }
            }
            Result.success(Unit)
        } catch (e: GroupNotFoundException) {
            Result.failure(e)
        } catch (e: AuthFailedException) {
            Result.failure(e)
        } catch (e: IOException) {
            Result.failure(NetworkException(e))
        } catch (e: Exception) {
            if (isNetworkRelated(e)) {
                Result.failure(NetworkException(e))
            } else {
                Result.failure(e)
            }
        }
    }

    /**
     * 로컬 myAdminToken과 서버 adminToken 일치 여부 검증.
     * 불일치 시 로컬 토큰을 삭제하고 false를 방출한다.
     */
    fun verifyAdmin(groupCode: String): Flow<Boolean> = flow {
        if (groupCode.isBlank()) {
            emit(false)
            return@flow
        }
        val localToken = userPreferences.myAdminToken.first()
        if (localToken.isNullOrBlank()) {
            emit(false)
            return@flow
        }
        try {
            val snapshot = groups.document(groupCode).get().await()
            val serverToken = snapshot.getString("adminToken")
            if (!serverToken.isNullOrBlank() && serverToken == localToken) {
                emit(true)
            } else {
                userPreferences.clearAdminToken()
                emit(false)
            }
        } catch (e: Exception) {
            emit(false)
        }
    }

    /**
     * 관리자 이관코드 발급 (6자리 숫자, 10분 유효).
     */
    suspend fun issueTransferCode(
        groupCode: String,
        targetName: String
    ): Result<TransferIssue> {
        val trimmedTarget = targetName.trim()
        if (trimmedTarget.isEmpty()) {
            return Result.failure(IllegalArgumentException("이관 대상을 선택해주세요."))
        }
        return try {
            val authResult = authRepository.ensureAnonymousSignIn()
            if (authResult.isFailure) {
                return Result.failure(
                    AuthFailedException(authResult.exceptionOrNull())
                )
            }

            val code = buildString(6) {
                repeat(6) { append(Random.nextInt(10)) }
            }
            val expiresAt = Timestamp(
                Date(System.currentTimeMillis() + TRANSFER_TTL_MS)
            )
            groups.document(groupCode).update(
                mapOf(
                    "transferCode" to code,
                    "transferTargetName" to trimmedTarget,
                    "transferExpiresAt" to expiresAt
                )
            ).await()
            Result.success(
                TransferIssue(
                    code = code,
                    targetName = trimmedTarget,
                    expiresAtMillis = expiresAt.toDate().time
                )
            )
        } catch (e: Exception) {
            if (isNetworkRelated(e)) Result.failure(NetworkException(e))
            else Result.failure(e)
        }
    }

    /**
     * 이관코드로 관리자 승계 (트랜잭션).
     */
    suspend fun claimAdmin(groupCode: String, inputCode: String): Result<Unit> {
        val code = inputCode.trim()
        if (!code.matches(Regex("^\\d{6}$"))) {
            return Result.failure(InvalidTransferCodeException())
        }
        return try {
            val authResult = authRepository.ensureAnonymousSignIn()
            if (authResult.isFailure) {
                return Result.failure(
                    AuthFailedException(authResult.exceptionOrNull())
                )
            }

            val newToken = firestore.runTransaction { transaction ->
                val ref = groups.document(groupCode)
                val snap = transaction.get(ref)
                if (!snap.exists()) {
                    throw GroupNotFoundException()
                }
                val serverCode = snap.getString("transferCode")
                val expiresAt = snap.getTimestamp("transferExpiresAt")
                when {
                    serverCode.isNullOrBlank() || serverCode != code ->
                        throw InvalidTransferCodeException()
                    expiresAt == null || expiresAt.toDate().before(Date()) ->
                        throw TransferExpiredException()
                }
                val token = UUID.randomUUID().toString()
                transaction.update(
                    ref,
                    mapOf(
                        "adminToken" to token,
                        "transferCode" to FieldValue.delete(),
                        "transferTargetName" to FieldValue.delete(),
                        "transferExpiresAt" to FieldValue.delete()
                    )
                )
                token
            }.await()

            userPreferences.promoteToAdmin(newToken)
            Result.success(Unit)
        } catch (e: InvalidTransferCodeException) {
            Result.failure(e)
        } catch (e: TransferExpiredException) {
            Result.failure(e)
        } catch (e: GroupNotFoundException) {
            Result.failure(e)
        } catch (e: Exception) {
            if (isNetworkRelated(e)) Result.failure(NetworkException(e))
            else Result.failure(e)
        }
    }

    fun observeNationalRankingOptIn(groupCode: String): Flow<Boolean> = callbackFlow {
        if (groupCode.isBlank()) {
            trySend(false)
            close()
            return@callbackFlow
        }
        val registration = groups.document(groupCode)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.getBoolean("nationalRankingOptIn") ?: false)
            }
        awaitClose { registration.remove() }
    }

    suspend fun setNationalRankingOptIn(groupCode: String, enabled: Boolean): Result<Unit> {
        return try {
            val authResult = authRepository.ensureAnonymousSignIn()
            if (authResult.isFailure) {
                return Result.failure(
                    AuthFailedException(authResult.exceptionOrNull())
                )
            }
            groups.document(groupCode).update("nationalRankingOptIn", enabled).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (isNetworkRelated(e)) Result.failure(NetworkException(e))
            else Result.failure(e)
        }
    }

    private fun generateGroupCode(): String {
        return buildString(CODE_LENGTH) {
            repeat(CODE_LENGTH) {
                append(CODE_CHARSET[Random.nextInt(CODE_CHARSET.length)])
            }
        }
    }

    private fun isNetworkRelated(e: Exception): Boolean {
        val message = e.message.orEmpty().lowercase()
        return e is IOException ||
            message.contains("unavailable") ||
            message.contains("network") ||
            message.contains("timeout") ||
            message.contains("unreachable")
    }

    companion object {
        private const val COLLECTION_GROUPS = "groups"
        private const val CODE_LENGTH = 6
        private const val MAX_CODE_RETRY = 5
        private const val TRANSFER_TTL_MS = 10 * 60 * 1000L
        private const val CODE_CHARSET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
        private val GROUP_CODE_PATTERN = Regex("^[A-Z0-9]{6}$")
    }
}

data class TransferIssue(
    val code: String,
    val targetName: String,
    val expiresAtMillis: Long
)

class NetworkException(cause: Throwable? = null) : Exception("네트워크 연결을 확인해주세요", cause)
class CodeCollisionException : Exception("잠시 후 다시 시도해주세요")
class GroupNotFoundException : Exception("존재하지 않는 그룹 코드입니다")
class AuthFailedException(cause: Throwable? = null) : Exception("인증에 실패했습니다. 다시 시도해주세요", cause)
class InvalidGroupCodeException : Exception("올바른 그룹 코드가 아닙니다")
class InvalidTransferCodeException : Exception("코드가 올바르지 않습니다")
class TransferExpiredException : Exception("코드가 만료되었습니다. 관리자에게 재발급을 요청하세요")
