package com.dept.unsujoeunnal.data.repository

import com.dept.unsujoeunnal.data.model.PrizePreset
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.NumberFormat
import java.util.Locale

class PrizePresetRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    fun observePresets(groupCode: String): Flow<List<PrizePreset>> = callbackFlow {
        val registration = collection(groupCode)
            .orderBy("amount")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val presets = snapshot?.documents?.map { doc ->
                    PrizePreset(
                        id = doc.id,
                        amount = (doc.getLong("amount") ?: 0L).toInt(),
                        label = doc.getString("label").orEmpty()
                    )
                }.orEmpty()
                trySend(presets)
            }
        awaitClose { registration.remove() }
    }

    suspend fun addPreset(groupCode: String, amount: Int): Result<Unit> {
        if (amount <= 0) {
            return Result.failure(IllegalArgumentException("금액을 입력해주세요."))
        }
        return try {
            collection(groupCode).add(
                mapOf(
                    "amount" to amount,
                    "label" to formatLabel(amount)
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deletePreset(groupCode: String, presetId: String): Result<Unit> {
        return try {
            collection(groupCode).document(presetId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun seedDefaultPresets(groupCode: String) {
        val batch = firestore.batch()
        DEFAULT_AMOUNTS.forEach { amount ->
            val ref = collection(groupCode).document()
            batch.set(
                ref,
                mapOf(
                    "amount" to amount,
                    "label" to formatLabel(amount)
                )
            )
        }
        batch.commit().await()
    }

    private fun collection(groupCode: String) =
        firestore.collection("groups").document(groupCode).collection("prizePresets")

    companion object {
        val DEFAULT_AMOUNTS = listOf(1000, 3000, 5000, 10000, 30000, 50000)

        fun formatLabel(amount: Int): String {
            val formatted = NumberFormat.getNumberInstance(Locale.KOREA).format(amount)
            return "${formatted}원"
        }
    }
}
