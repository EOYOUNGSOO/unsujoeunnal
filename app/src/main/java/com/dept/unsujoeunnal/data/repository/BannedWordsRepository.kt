package com.dept.unsujoeunnal.data.repository

import android.content.Context
import com.dept.unsujoeunnal.utils.BannedWordFilter
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

class BannedWordsRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    /**
     * Firestore `config/bannedWords.words`를 우선 로드하고,
     * 없거나 실패하면 assets/banned_words.txt 폴백.
     */
    suspend fun loadIntoFilter(context: Context) {
        val remote = loadRemote()
        val words = if (remote.isNotEmpty()) {
            remote
        } else {
            loadFromAssets(context)
        }
        BannedWordFilter.load(words)
    }

    private suspend fun loadRemote(): List<String> {
        return try {
            val snap = firestore.collection("config")
                .document("bannedWords")
                .get()
                .await()
            @Suppress("UNCHECKED_CAST")
            (snap.get("words") as? List<*>)
                ?.mapNotNull { it as? String }
                .orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun loadFromAssets(context: Context): List<String> =
        withContext(Dispatchers.IO) {
            try {
                context.assets.open(ASSET_FILE).use { input ->
                    BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { reader ->
                        reader.lineSequence()
                            .map { it.trim() }
                            .filter { it.isNotEmpty() && !it.startsWith("#") }
                            .toList()
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }

    companion object {
        private const val ASSET_FILE = "banned_words.txt"
    }
}
