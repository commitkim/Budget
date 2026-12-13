package com.geonwoo.budget.ui.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import org.orbitmvi.orbit.compose.collectAsState
import androidx.compose.ui.platform.LocalContext
import com.geonwoo.budget.ui.util.resolveString
import org.orbitmvi.orbit.compose.collectSideEffect
import com.geonwoo.budget.data.security.BiometricAuthHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityScreen(
    onBack: () -> Unit,
    vm: SecurityViewModel = hiltViewModel()
) {
    val state by vm.collectAsState()
    val enabled = state.lockEnabled
    val biometricEnabled = state.biometricEnabled
    val step = state.step
    val pin = state.pin
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val biometricAvailable = remember(context) {
        BiometricAuthHelper.checkAvailability(context) == BiometricAuthHelper.Availability.AVAILABLE
    }

    vm.collectSideEffect { event ->
        when (event) {
            is SecurityEvent.ShowMessage -> snackbar.showSnackbar(event.message.resolveString())
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("앱 잠금") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "뒤로"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (enabled) {
                Text(
                    text = "비밀번호가 설정되어 있어요",
                    style = MaterialTheme.typography.bodyLarge
                )
                OutlinedButton(
                    onClick = { vm.onAction(SecurityAction.Disable) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "잠금 해제",
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (biometricAvailable) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "지문으로 잠금 해제",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = "기기에 등록된 지문으로 빠르게 잠금을 풀어요",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = biometricEnabled,
                            onCheckedChange = { vm.onAction(SecurityAction.SetBiometric(it)) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "비밀번호 변경하려면 먼저 잠금 해제 후 다시 설정하세요",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val prompt = when (step) {
                    SetupStep.ENTER_NEW -> "새 비밀번호 (4자리)"
                    SetupStep.CONFIRM -> "비밀번호 확인"
                }
                Text(
                    text = prompt,
                    style = MaterialTheme.typography.titleMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    for (i in 0 until 4) {
                        val filled = i < pin.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Keypad(
                    onDigit = { vm.onAction(SecurityAction.AppendDigit(it)) },
                    onBackspace = { vm.onAction(SecurityAction.Backspace) }
                )
            }
        }
    }
}

@Composable
private fun Keypad(
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("", "0", "⌫")
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (row in rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (label in row) {
                    val baseModifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(CircleShape)
                    val boxModifier = if (label.isNotEmpty()) {
                        baseModifier.border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape
                        )
                    } else {
                        baseModifier
                    }
                    Box(
                        modifier = boxModifier.clickable(enabled = label.isNotEmpty()) {
                            if (label == "⌫") {
                                onBackspace()
                            } else {
                                label.firstOrNull()?.let(onDigit)
                            }
                        },
                        contentAlignment = Alignment.Center
                    ) {
                        if (label == "⌫") {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = "지우기",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        } else if (label.isNotEmpty()) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
