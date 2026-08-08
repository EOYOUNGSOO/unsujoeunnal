package com.dept.unsujoeunnal.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object WidgetCache {
    private val dateFormatter = DateTimeFormatter.ofPattern("MM/dd")

    suspend fun updateGroupName(context: Context, groupName: String) {
        val appContext = context.applicationContext
        updateAllStates(appContext) { prefs ->
            prefs[WidgetPrefsKeys.groupName] = groupName
        }
    }

    suspend fun recordGameResult(
        context: Context,
        gameName: String,
        winnerNames: List<String>
    ) {
        val appContext = context.applicationContext
        val date = LocalDate.now().format(dateFormatter)
        val winnersText = winnerNames.joinToString(", ").ifBlank { "-" }
        val newLine = WidgetSessionLine(
            gameName = gameName.ifBlank { "게임" },
            winners = winnersText,
            date = date
        ).encode()

        updateAllStates(appContext) { prefs ->
            val previousFirst = prefs[WidgetPrefsKeys.recentSession1]
            prefs[WidgetPrefsKeys.recentWinnerName] = winnersText
            prefs[WidgetPrefsKeys.recentWinnerDate] = date
            prefs[WidgetPrefsKeys.recentSession1] = newLine
            if (!previousFirst.isNullOrBlank()) {
                prefs[WidgetPrefsKeys.recentSession2] = previousFirst
            }
        }
    }

    private suspend fun updateAllStates(
        context: Context,
        mutate: (androidx.datastore.preferences.core.MutablePreferences) -> Unit
    ) {
        val manager = GlanceAppWidgetManager(context)
        val ids = manager.getGlanceIds(UnsujoeunnalWidget::class.java)
        ids.forEach { id ->
            updateAppWidgetState(context, id) { prefs ->
                mutate(prefs)
            }
        }
        UnsujoeunnalWidget().updateAll(context)
    }
}
