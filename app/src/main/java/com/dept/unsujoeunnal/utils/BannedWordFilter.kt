package com.dept.unsujoeunnal.utils

object BannedWordFilter {
    @Volatile
    private var bannedWords: List<String> = emptyList()

    fun load(words: List<String>) {
        bannedWords = words
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
    }

    fun containsBannedWord(text: String): Boolean {
        if (bannedWords.isEmpty()) return false
        val normalized = text.lowercase().replace(" ", "")
        return bannedWords.any { normalized.contains(it) }
    }
}
