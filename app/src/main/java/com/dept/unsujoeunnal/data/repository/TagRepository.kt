package com.dept.unsujoeunnal.data.repository

import com.dept.unsujoeunnal.data.model.PurposeTag
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class TagRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    fun observeTags(groupCode: String): Flow<List<PurposeTag>> = callbackFlow {
        val registration = collection(groupCode)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val tags = snapshot?.documents?.map { doc ->
                    PurposeTag(
                        id = doc.id,
                        label = doc.getString("label").orEmpty()
                    )
                }?.filter { it.label.isNotBlank() }
                    ?.sortedBy { it.label }
                    .orEmpty()
                trySend(tags)
            }
        awaitClose { registration.remove() }
    }

    suspend fun addTag(groupCode: String, label: String): Result<PurposeTag> {
        val trimmed = label.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("태그명을 입력해주세요."))
        }
        return try {
            val ref = collection(groupCode).document()
            ref.set(mapOf("label" to trimmed)).await()
            Result.success(PurposeTag(id = ref.id, label = trimmed))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun seedDefaultTags(groupCode: String) {
        val batch = firestore.batch()
        DEFAULT_TAGS.forEach { label ->
            val ref = collection(groupCode).document()
            batch.set(ref, mapOf("label" to label))
        }
        batch.commit().await()
    }

    private fun collection(groupCode: String) =
        firestore.collection("groups").document(groupCode).collection("tags")

    companion object {
        val DEFAULT_TAGS = listOf("점심커피", "점심값", "아침커피", "간식")
    }
}
