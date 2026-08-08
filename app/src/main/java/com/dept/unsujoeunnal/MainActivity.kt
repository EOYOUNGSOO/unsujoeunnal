package com.dept.unsujoeunnal

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.dept.unsujoeunnal.ui.navigation.UnsujoeunnalNavGraph
import com.dept.unsujoeunnal.ui.theme.LocalWindowSizeClass
import com.dept.unsujoeunnal.ui.theme.UnsujoeunnalTheme

class MainActivity : ComponentActivity() {

    private var pendingNavigationTarget by mutableStateOf<String?>(null)

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeNavigationIntent(intent)
        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            CompositionLocalProvider(LocalWindowSizeClass provides windowSizeClass) {
                UnsujoeunnalTheme {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        val navController = rememberNavController()
                        UnsujoeunnalNavGraph(
                            navController = navController,
                            pendingNavigationTarget = pendingNavigationTarget,
                            onNavigationConsumed = { pendingNavigationTarget = null }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeNavigationIntent(intent)
    }

    private fun consumeNavigationIntent(intent: Intent?) {
        val target = intent?.getStringExtra(EXTRA_NAVIGATE_TARGET) ?: return
        pendingNavigationTarget = target
        intent.removeExtra(EXTRA_NAVIGATE_TARGET)
    }

    companion object {
        const val EXTRA_NAVIGATE_TARGET = "navigate_target"
    }
}
