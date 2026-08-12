package com.dept.unsujoeunnal.data.repository

import com.dept.unsujoeunnal.data.model.AmountAssignTiming
import com.dept.unsujoeunnal.data.model.PrizeMode
import com.dept.unsujoeunnal.data.model.WinnerConfigPreset
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class WinnerConfigPresetRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    fun observePresets(groupCode: String): Flow<List<WinnerConfigPreset>> = callbackFlow {
        if (groupCode.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val registration = collection(groupCode)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val presets = snapshot?.documents?.map { doc ->
                    WinnerConfigPreset(
                        id = doc.id,
                        name = doc.getString("name").orEmpty(),
                        winnerCount = (doc.getLong("winnerCount") ?: 1L).toInt().coerceAtLeast(1),
                        amountAssignTiming = runCatching {
                            AmountAssignTiming.valueOf(
                                doc.getString("amountAssignTiming")
                                    ?: AmountAssignTiming.BEFORE_WINNERS.name
                            )
                        }.getOrDefault(AmountAssignTiming.BEFORE_WINNERS),
                        prizeMode = runCatching {
                            PrizeMode.valueOf(
                                doc.getString("prizeMode") ?: PrizeMode.TOTAL_SPLIT.name
                            )
                        }.getOrDefault(PrizeMode.TOTAL_SPLIT),
                        tagId = doc.getString("tagId"),
                        tagLabel = doc.getString("tagLabel")
                    )
                }.orEmpty()
                trySend(presets)
            }
        awaitClose { registration.remove() }
    }

    suspend fun addPreset(
        groupCode: String,
        preset: WinnerConfigPreset
    ): Result<Unit> {
        if (groupCode.isBlank()) {
            return Result.failure(IllegalArgumentException("그룹 정보가 없습니다."))
        }
        if (preset.winnerCount < 1) {
            return Result.failure(IllegalArgumentException("당첨 인원이 올바르지 않습니다."))
        }
        return try {
            val existing = collection(groupCode).get().await()
            if (existing.size() >= MAX_PRESETS) {
                return Result.failure(
                    IllegalStateException("설정 프리셋은 최대 ${MAX_PRESETS}개까지 저장할 수 있습니다.")
                )
            }
            val name = preset.name.trim().ifBlank {
                defaultName(preset)
            }
            collection(groupCode).add(
                mapOf(
                    "name" to name.take(40),
                    "winnerCount" to preset.winnerCount,
                    "amountAssignTiming" to preset.amountAssignTiming.name,
                    "prizeMode" to preset.prizeMode.name,
                    "tagId" to preset.tagId,
                    "tagLabel" to preset.tagLabel,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deletePreset(groupCode: String, presetId: String): Result<Unit> {
        if (groupCode.isBlank() || presetId.isBlank()) {
            return Result.failure(IllegalArgumentException("삭제할 프리셋이 없습니다."))
        }
        return try {
            collection(groupCode).document(presetId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun collection(groupCode: String) =
        firestore.collection("groups").document(groupCode).collection(COLLECTION)

    companion object {
        const val MAX_PRESETS = 5
        private const val COLLECTION = "winnerConfigPresets"

        fun defaultName(preset: WinnerConfigPreset): String {
            val timing = when (preset.amountAssignTiming) {
                AmountAssignTiming.BEFORE_WINNERS -> "결정 전"
                AmountAssignTiming.AFTER_WINNERS -> "결정 후"
            }
            val mode = when (preset.prizeMode) {
                PrizeMode.TOTAL_SPLIT -> "총액분할"
                PrizeMode.INDIVIDUAL -> "개별금액"
            }
            val tag = preset.tagLabel?.takeIf { it.isNotBlank() } ?: "태그없음"
            return "${preset.winnerCount}명 · $timing · $mode · $tag"
        }
    }
}
