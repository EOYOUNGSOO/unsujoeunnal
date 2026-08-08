package com.dept.unsujoeunnal.widget

import androidx.datastore.preferences.core.stringPreferencesKey

object WidgetPrefsKeys {
    val groupName = stringPreferencesKey("groupName")
    val recentWinnerName = stringPreferencesKey("recentWinnerName")
    val recentWinnerDate = stringPreferencesKey("recentWinnerDate")
    val recentSession1 = stringPreferencesKey("recentSession1")
    val recentSession2 = stringPreferencesKey("recentSession2")
}

/** 위젯 이력 한 줄: "게임명|당첨자들|날짜" */
data class WidgetSessionLine(
    val gameName: String,
    val winners: String,
    val date: String
) {
    fun encode(): String = listOf(gameName, winners, date).joinToString("|")

    companion object {
        fun decode(raw: String?): WidgetSessionLine? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split("|", limit = 3)
            if (parts.size < 3) return null
            return WidgetSessionLine(
                gameName = parts[0],
                winners = parts[1],
                date = parts[2]
            )
        }
    }
}
