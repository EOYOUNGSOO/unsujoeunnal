package com.dept.unsujoeunnal.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.Button
import androidx.glance.ButtonDefaults
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.dept.unsujoeunnal.MainActivity

class UnsujoeunnalWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(
        setOf(
            DpSize(110.dp, 110.dp),
            DpSize(250.dp, 110.dp),
            DpSize(250.dp, 250.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            WidgetRoot()
        }
    }
}

internal val NavigateTargetKey = ActionParameters.Key<String>(MainActivity.EXTRA_NAVIGATE_TARGET)

@Composable
private fun openParticipantSelectAction(): Action {
    val context = LocalContext.current
    return actionStartActivity(
        Intent(context, MainActivity::class.java),
        actionParametersOf(NavigateTargetKey to "participant_select")
    )
}

@Composable
private fun WidgetRoot() {
    val prefs = currentState<Preferences>()
    val size = LocalSize.current
    val groupName = prefs[WidgetPrefsKeys.groupName].orEmpty().ifBlank { "운수좋은날" }
    val recentWinnerName = prefs[WidgetPrefsKeys.recentWinnerName].orEmpty()
    val recentWinnerDate = prefs[WidgetPrefsKeys.recentWinnerDate].orEmpty()
    val session1 = WidgetSessionLine.decode(prefs[WidgetPrefsKeys.recentSession1])
    val session2 = WidgetSessionLine.decode(prefs[WidgetPrefsKeys.recentSession2])

    when {
        size.width >= 250.dp && size.height >= 250.dp -> LargeWidgetContent(
            groupName = groupName,
            session1 = session1,
            session2 = session2
        )
        size.width >= 250.dp -> MediumWidgetContent(
            groupName = groupName,
            recentWinnerName = recentWinnerName,
            recentWinnerDate = recentWinnerDate
        )
        else -> SmallWidgetContent(groupName = groupName)
    }
}

@Composable
private fun SmallWidgetContent(groupName: String) {
    WidgetShell {
        Text(
            text = groupName,
            style = titleStyle(),
            maxLines = 2
        )
        Spacer(modifier = GlanceModifier.height(8.dp))
        StartButton()
    }
}

@Composable
private fun MediumWidgetContent(
    groupName: String,
    recentWinnerName: String,
    recentWinnerDate: String
) {
    WidgetShell {
        Text(text = groupName, style = titleStyle(), maxLines = 1)
        Spacer(modifier = GlanceModifier.height(4.dp))
        val summary = when {
            recentWinnerName.isBlank() -> "최근 당첨 기록 없음"
            else -> "최근 당첨: $recentWinnerName ($recentWinnerDate)"
        }
        Text(text = summary, style = bodyStyle(), maxLines = 2)
        Spacer(modifier = GlanceModifier.height(8.dp))
        StartButton()
    }
}

@Composable
private fun LargeWidgetContent(
    groupName: String,
    session1: WidgetSessionLine?,
    session2: WidgetSessionLine?
) {
    WidgetShell {
        Text(text = groupName, style = titleStyle(), maxLines = 1)
        Spacer(modifier = GlanceModifier.height(8.dp))
        val sessions = listOfNotNull(session1, session2)
        if (sessions.isEmpty()) {
            Text(text = "최근 게임 이력 없음", style = bodyStyle(), maxLines = 1)
        } else {
            sessions.forEach { line ->
                Text(
                    text = "${line.date} ${line.gameName} · ${line.winners}",
                    style = bodyStyle(),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
            }
        }
        Spacer(modifier = GlanceModifier.height(8.dp))
        StartButton()
    }
}

@Composable
private fun WidgetShell(content: @Composable () -> Unit) {
    val openAction = openParticipantSelectAction()
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Color(0xFFF7F1E8)))
            .padding(12.dp)
            .clickable(openAction),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        content()
    }
}

@Composable
private fun StartButton() {
    Button(
        text = "새 게임 시작",
        onClick = openParticipantSelectAction(),
        modifier = GlanceModifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            backgroundColor = ColorProvider(Color(0xFFF3A896)),
            contentColor = ColorProvider(Color(0xFF5A4B3B))
        )
    )
}

private fun titleStyle() = TextStyle(
    color = ColorProvider(Color(0xFF5A4B3B)),
    fontSize = 16.sp,
    fontWeight = FontWeight.Bold
)

private fun bodyStyle() = TextStyle(
    color = ColorProvider(Color(0xFF8A7A68)),
    fontSize = 12.sp
)
