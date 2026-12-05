package com.dept.unsujoeunnal.data.repository

import com.dept.unsujoeunnal.data.model.RankingEntry
import com.dept.unsujoeunnal.utils.Period
import com.dept.unsujoeunnal.utils.RankingSessionSlice
import com.dept.unsujoeunnal.utils.aggregateRanking
import com.dept.unsujoeunnal.utils.firestoreNameList
import com.dept.unsujoeunnal.utils.periodRange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class NationalRankingRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    fun observeNationalRanking(period: Period): Flow<List<RankingEntry>> = callbackFlow {
        val (start, end) = periodRange(period)
        val registration = firestore.collectionGroup("gameSessions")
            .whereGreaterThanOrEqualTo("playedAt", start)
            .whereLessThanOrEqualTo("playedAt", end)
            .orderBy("playedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val docs = snapshot?.documents.orEmpty()
                launch {
                    try {
                        val groupCodes = docs.mapNotNull { doc ->
                            doc.reference.parent.parent?.id
                        }.distinct()

                        val optInGroups = loadOptInGroups(groupCodes)
                        val sessions = docs.mapNotNull { doc ->
                            val groupCode = doc.reference.parent.parent?.id ?: return@mapNotNull null
                            val meta = optInGroups[groupCode] ?: return@mapNotNull null
                            if (!meta.optIn) return@mapNotNull null
                            val prefix = "${meta.groupName}_"
                            RankingSessionSlice(
                                participantNames = firestoreNameList(doc.get("participantIds"))
                                    .map { "$prefix$it" },
                                winnerNames = firestoreNameList(doc.get("winnerIds"))
                                    .map { "$prefix$it" }
                            )
                        }
                        trySend(aggregateRanking(sessions))
                    } catch (_: Exception) {
                        trySend(emptyList())
                    }
                }
            }
        awaitClose { registration.remove() }
    }

    private suspend fun loadOptInGroups(
        groupCodes: List<String>
    ): Map<String, GroupNationalMeta> {
        if (groupCodes.isEmpty()) return emptyMap()
        val result = mutableMapOf<String, GroupNationalMeta>()
        groupCodes.chunked(10).forEach { chunk ->
            val snaps = firestore.collection("groups")
                .whereIn(com.google.firebase.firestore.FieldPath.documentId(), chunk)
                .get()
                .await()
            snaps.documents.forEach { doc ->
                result[doc.id] = GroupNationalMeta(
                    groupName = doc.getString("groupName").orEmpty().ifBlank { doc.id },
                    optIn = doc.getBoolean("nationalRankingOptIn") ?: false
                )
            }
            // whereIn might miss docs if security rules; fallback individual get for missing
            chunk.filter { it !in result }.forEach { code ->
                val doc = firestore.collection("groups").document(code).get().await()
                if (doc.exists()) {
                    result[code] = GroupNationalMeta(
                        groupName = doc.getString("groupName").orEmpty().ifBlank { code },
                        optIn = doc.getBoolean("nationalRankingOptIn") ?: false
                    )
                }
            }
        }
        return result
    }

    private data class GroupNationalMeta(
        val groupName: String,
        val optIn: Boolean
    )
}
