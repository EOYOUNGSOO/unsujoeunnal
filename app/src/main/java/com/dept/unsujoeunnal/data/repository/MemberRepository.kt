package com.dept.unsujoeunnal.data.repository

import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class MemberRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val authRepository: AuthRepository = AuthRepository()
) {
    fun observeMembers(groupCode: String): Flow<List<String>> = callbackFlow {
        val registration = membersCollection(groupCode)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val names = snapshot?.documents
                    ?.map { it.id }
                    ?.sorted()
                    .orEmpty()
                trySend(names)
            }
        awaitClose { registration.remove() }
    }

    suspend fun addMember(groupCode: String, name: String): Result<Unit> {
        val trimmed = normalizeName(name)
        validateName(trimmed)?.let { return Result.failure(it) }

        return try {
            ensureAuth()
            val collection = membersCollection(groupCode)
            val existing = collection.document(trimmed).get().await()
            if (existing.exists()) {
                return Result.failure(DuplicateMemberException())
            }

            val countSnap = collection.count().get(AggregateSource.SERVER).await()
            if (countSnap.count >= MAX_MEMBERS) {
                return Result.failure(MemberLimitExceededException())
            }

            collection.document(trimmed).set(
                mapOf(
                    "defaultCharacterId" to null,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun renameMember(
        groupCode: String,
        oldName: String,
        newName: String
    ): Result<Unit> {
        val trimmedNew = normalizeName(newName)
        validateName(trimmedNew)?.let { return Result.failure(it) }

        if (oldName == trimmedNew) {
            return Result.success(Unit)
        }

        return try {
            ensureAuth()
            val collection = membersCollection(groupCode)
            val newDoc = collection.document(trimmedNew).get().await()
            if (newDoc.exists()) {
                return Result.failure(DuplicateMemberException())
            }

            val oldDoc = collection.document(oldName).get().await()
            if (!oldDoc.exists()) {
                return Result.failure(MemberNotFoundException())
            }

            val payload = mutableMapOf<String, Any?>(
                "defaultCharacterId" to oldDoc.get("defaultCharacterId"),
                "createdAt" to (oldDoc.get("createdAt") ?: FieldValue.serverTimestamp())
            )

            collection.document(trimmedNew).set(payload).await()
            collection.document(oldName).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteMember(groupCode: String, name: String): Result<Unit> {
        return try {
            ensureAuth()
            membersCollection(groupCode).document(name).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun ensureAuth() {
        authRepository.ensureAnonymousSignIn().getOrThrow()
    }

    private fun membersCollection(groupCode: String) =
        firestore.collection(COLLECTION_GROUPS)
            .document(groupCode)
            .collection(COLLECTION_MEMBERS)

    private fun normalizeName(name: String): String = name.trim()

    private fun validateName(name: String): Exception? {
        if (name.isEmpty()) {
            return InvalidMemberNameException("이름을 입력해주세요.")
        }
        if (name.contains('/')) {
            return InvalidMemberNameException("이름에 '/' 문자는 사용할 수 없습니다.")
        }
        return null
    }

    companion object {
        const val MAX_MEMBERS = 50
        private const val COLLECTION_GROUPS = "groups"
        private const val COLLECTION_MEMBERS = "members"
    }
}

class DuplicateMemberException : Exception(
    "이미 존재하는 이름입니다. 구분 표기를 추가해 등록해주세요.\n예) 김민수(총무팀), 김민수2"
)

class MemberLimitExceededException : Exception("인원 제한(50명)을 초과했습니다")
class MemberNotFoundException : Exception("부서원을 찾을 수 없습니다")
class InvalidMemberNameException(message: String) : Exception(message)
