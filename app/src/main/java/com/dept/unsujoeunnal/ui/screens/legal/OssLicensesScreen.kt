package com.dept.unsujoeunnal.ui.screens.legal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.dept.unsujoeunnal.ui.components.AppScaffold

private data class OssEntry(val name: String, val license: String)

/** 앱이 직접 의존하는 주요 오픈소스 (app/build.gradle.kts 기준) */
private val FALLBACK_OSS = listOf(
    OssEntry("AndroidX Core / AppCompat / Activity", "Apache License 2.0"),
    OssEntry("Jetpack Compose / Material 3 / Window Size Class", "Apache License 2.0"),
    OssEntry("Navigation Compose", "Apache License 2.0"),
    OssEntry("Lifecycle / ViewModel Compose", "Apache License 2.0"),
    OssEntry("DataStore Preferences", "Apache License 2.0"),
    OssEntry("Jetpack Glance AppWidget", "Apache License 2.0"),
    OssEntry("Kotlin / Kotlin Coroutines (incl. Play Services)", "Apache License 2.0"),
    OssEntry("Firebase Authentication / Cloud Firestore", "Apache License 2.0"),
    OssEntry("ZXing Core", "Apache License 2.0"),
    OssEntry("zxing-android-embedded (JourneyApps)", "Apache License 2.0"),
    OssEntry("JUnit (테스트)", "Eclipse Public License 1.0")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OssLicensesScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    AppScaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("오픈소스 라이선스") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "이 앱은 다음 오픈소스 라이브러리를 사용합니다. 각 라이브러리의 라이선스 전문은 해당 프로젝트 저장소에서 확인할 수 있습니다.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(FALLBACK_OSS) { entry ->
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = entry.license,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}
