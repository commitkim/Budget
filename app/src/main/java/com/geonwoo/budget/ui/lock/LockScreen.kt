package com.geonwoo.budget.ui.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import com.geonwoo.budget.R
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect
import com.geonwoo.budget.data.security.BiometricAuthHelper
import com.geonwoo.budget.ui.theme.Expense

@Composable
fun LockScreen(
    onUnlocked: () -> Unit,
    sessionKey: Int = 0,
    vm: LockViewModel = hiltViewModel()
) {
    val state by vm.collectAsState()
    val pin = state.pin
    val error = state.error
    val biometricEnabled = state.biometricEnabled
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val biometricAvailable = remember(context) {
        BiometricAuthHelper.checkAvailability(context) == BiometricAuthHelper.Availability.AVAILABLE
    }

    LaunchedEffect(sessionKey) {
        vm.onAction(LockAction.Reset)
    }

    vm.collectSideEffect { ev ->
        when (ev) {
            LockEvent.Unlocked -> onUnlocked()
        }
    }

    val bioTitle = stringResource(R.string.lock_biometric_title)
    val bioSubtitle = stringResource(R.string.lock_biometric_subtitle)
    val bioNegative = stringResource(R.string.lock_use_pin)

    LaunchedEffect(sessionKey, biometricEnabled, biometricAvailable) {
        if (biometricEnabled && biometricAvailable && activity != null) {
            BiometricAuthHelper.authenticate(
                activity = activity,
                title = bioTitle,
                subtitle = bioSubtitle,
                negativeText = bioNegative,
                onSuccess = { vm.onAction(LockAction.UnlockedByBiometric) }
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(if (error) R.string.lock_wrong_pin else R.string.lock_enter_pin),
            style = MaterialTheme.typography.titleMedium,
            color = if (error) Expense else MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(24.dp))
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
        Spacer(modifier = Modifier.height(40.dp))
        Keypad(
            onDigit = { vm.onAction(LockAction.AppendDigit(it)) },
            onBackspace = { vm.onAction(LockAction.Backspace) }
        )
        if (biometricEnabled && biometricAvailable && activity != null) {
            Spacer(modifier = Modifier.height(8.dp))
            IconButton(
                onClick = {
                    BiometricAuthHelper.authenticate(
                        activity = activity,
                        title = bioTitle,
                        subtitle = bioSubtitle,
                        negativeText = bioNegative,
                        onSuccess = { vm.onAction(LockAction.UnlockedByBiometric) }
                    )
                }
            ) {
                Icon(
                    imageVector = Icons.Filled.Fingerprint,
                    contentDescription = bioTitle,
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.primary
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
                        .height(64.dp)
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
