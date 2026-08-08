package com.dept.unsujoeunnal.data.repository

import com.dept.unsujoeunnal.data.model.RankingEntry
import com.dept.unsujoeunnal.utils.Period
import com.dept.unsujoeunnal.utils.periodRange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class RankingRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    fun observeGroupRanking(groupCode: String, period: Period): Flow<List<RankingEntry>> =
        callbackFlow {
            if (groupCode.isBlank()) {
                trySend(emptyList())
                close()
                return@callbackFlow
            }
            val (start, end) = periodRange(period)
            val registration = firestore.collection("groups")
                .document(groupCode)
                .collection("gameSessions")
                .whereGreaterThanOrEqualTo("playedAt", start)
                .whereLessThanOrEqualTo("playedAt", end)
                .orderBy("playedAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val wins = snapshot?.documents
                        ?.flatMap { doc ->
                            @Suppress("UNCHECKED_CAST")
                            (doc.get("winnerIds") as? List<*>)?.mapNotNull { it as? String }
                                .orEmpty()
                        }
                        .orEmpty()
                        .groupingBy { it }
                        .eachCount()
                        .entries
                        .sortedByDescending { it.value }
                        .map { RankingEntry(name = it.key, winCount = it.value) }
                    trySend(wins)
                }
            awaitClose { registration.remove() }
        }
}
