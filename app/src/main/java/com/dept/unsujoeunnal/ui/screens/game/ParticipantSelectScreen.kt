package com.dept.unsujoeunnal.ui.screens.game

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.dept.unsujoeunnal.ui.components.AppScaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.dept.unsujoeunnal.data.local.UserPreferences
import com.dept.unsujoeunnal.data.repository.MemberRepository
import com.dept.unsujoeunnal.ui.navigation.Routes
import com.dept.unsujoeunnal.ui.theme.DeviceLayoutType
import com.dept.unsujoeunnal.ui.theme.InkBrown
import com.dept.unsujoeunnal.ui.theme.LocalWindowSizeClass
import com.dept.unsujoeunnal.ui.theme.PastelCoral
import com.dept.unsujoeunnal.ui.theme.SurfaceCreamCard
import com.dept.unsujoeunnal.ui.theme.toDeviceLayoutType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParticipantSelectScreen(
    navController: NavController,
    viewModel: GameSessionViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val userPreferences = remember { UserPreferences(context.applicationContext) }
    val memberRepository = remember { MemberRepository() }
    val groupCode by userPreferences.myGroupCode.collectAsState(initial = null)

    val membersFlow = remember(groupCode) {
        val code = groupCode
        if (code.isNullOrBlank()) {
            kotlinx.coroutines.flow.flowOf(emptyList())
        } else {
            memberRepository.observeMembers(code)
        }
    }
    val allMembers by membersFlow.collectAsState(initial = emptyList())
    val selected by viewModel.selectedParticipants.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    val filteredMembers = remember(allMembers, searchQuery) {
        allMembers.filter { it.contains(searchQuery, ignoreCase = true) }
    }

    val isLandscape =
        LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val layoutType = LocalWindowSizeClass.current.toDeviceLayoutType()
    val gridColumns = when {
        isLandscape -> 4
        layoutType == DeviceLayoutType.EXPANDED -> 4
        layoutType == DeviceLayoutType.MEDIUM -> 3
        else -> 2
    }

    AppScaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "참여자 선택 (${allMembers.size}/${MemberRepository.MAX_MEMBERS})"
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "뒤로"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("이름 검색") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                placeholder = { Text("이름 검색...") }
            )
            Spacer(modifier = Modifier.height(12.dp))

            when {
                allMembers.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "등록된 부서원이 없습니다.\n관리자에게 등록을 요청하세요",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                filteredMembers.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "검색 결과가 없습니다",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(gridColumns),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredMembers, key = { it }) { name ->
                            val isSelected = name in selected
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.toggleParticipant(name) },
                                label = {
                                    Text(
                                        text = name,
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.Center
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PastelCoral,
                                    selectedLabelColor = InkBrown,
                                    containerColor = SurfaceCreamCard,
                                    labelColor = InkBrown
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = InkBrown.copy(alpha = 0.35f),
                                    selectedBorderColor = PastelCoral,
                                    borderWidth = 1.dp,
                                    selectedBorderWidth = 1.dp
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "선택됨 ${selected.size}명",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    // TODO(#014): WinnerConfigScreen 실제 구현에서 selectedParticipants 사용
                    navController.navigate(Routes.CHARACTER_SELECT)
                },
                enabled = selected.size >= 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    disabledContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
                    disabledContentColor = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.7f)
                )
            ) {
                Text("다음")
            }
        }
    }
}
