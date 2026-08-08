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
import com.dept.unsujoeunnal.utils.LegalSection
import com.dept.unsujoeunnal.utils.PRIVACY_POLICY_SECTIONS
import com.dept.unsujoeunnal.utils.TERMS_OF_SERVICE_SECTIONS
import com.dept.unsujoeunnal.utils.USER_MANUAL_SECTIONS

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalContentScreen(
    title: String,
    sections: List<LegalSection>,
    navController: NavController,
    modifier: Modifier = Modifier
) {
    AppScaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(title) },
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(sections) { section ->
                Text(
                    text = section.heading,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = section.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun PrivacyPolicyScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    LegalContentScreen(
        title = "개인정보처리방침",
        sections = PRIVACY_POLICY_SECTIONS,
        navController = navController,
        modifier = modifier
    )
}

@Composable
fun TermsOfServiceScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    LegalContentScreen(
        title = "이용약관",
        sections = TERMS_OF_SERVICE_SECTIONS,
        navController = navController,
        modifier = modifier
    )
}

@Composable
fun UserManualScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    LegalContentScreen(
        title = "사용 매뉴얼",
        sections = USER_MANUAL_SECTIONS,
        navController = navController,
        modifier = modifier
    )
}
