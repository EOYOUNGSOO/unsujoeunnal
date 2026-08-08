package com.dept.unsujoeunnal.data.repository

import com.dept.unsujoeunnal.data.model.Comment
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class CommentRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val authRepository: AuthRepository = AuthRepository(auth)
) {
    fun observeComments(groupCode: String): Flow<List<Comment>> = callbackFlow {
        if (groupCode.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val registration = firestore.collection(COLLECTION_GROUPS)
            .document(groupCode)
            .collection(COLLECTION_COMMENTS)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val comments = snapshot?.documents?.map { doc ->
                    Comment(
                        id = doc.id,
                        anonymousUid = doc.getString("anonymousUid").orEmpty(),
                        content = doc.getString("content").orEmpty(),
                        createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                    )
                }.orEmpty()
                trySend(comments)
            }
        awaitClose { registration.remove() }
    }

    suspend fun addComment(groupCode: String, content: String): Result<Unit> {
        val trimmed = content.trim()
        if (groupCode.isBlank()) {
            return Result.failure(IllegalArgumentException("그룹 정보가 없습니다."))
        }
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("댓글을 입력해주세요."))
        }
        if (trimmed.length > MAX_LENGTH) {
            return Result.failure(IllegalArgumentException("댓글은 ${MAX_LENGTH}자까지 입력할 수 있습니다."))
        }

        return try {
            val uidResult = authRepository.ensureAnonymousSignIn()
            val uid = uidResult.getOrElse { return Result.failure(it) }

            firestore.collection(COLLECTION_GROUPS)
                .document(groupCode)
                .collection(COLLECTION_COMMENTS)
                .add(
                    mapOf(
                        "anonymousUid" to uid,
                        "content" to trimmed,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteComment(groupCode: String, commentId: String): Result<Unit> {
        return try {
            val comment = firestore.collection(COLLECTION_GROUPS)
                .document(groupCode)
                .collection(COLLECTION_COMMENTS)
                .document(commentId)
                .get()
                .await()
            val myUid = auth.currentUser?.uid
            if (comment.getString("anonymousUid") != myUid) {
                return Result.failure(IllegalStateException("본인 댓글만 삭제할 수 있습니다"))
            }
            comment.reference.delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun currentUid(): String? = auth.currentUser?.uid

    companion object {
        private const val COLLECTION_GROUPS = "groups"
        private const val COLLECTION_COMMENTS = "comments"
        const val MAX_LENGTH = 200
    }
}
