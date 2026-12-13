package com.geonwoo.budget

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.geonwoo.budget.data.datastore.AccentPalette
import com.geonwoo.budget.data.datastore.AppSettings
import com.geonwoo.budget.data.datastore.AppSettingsStore
import com.geonwoo.budget.data.datastore.ThemeMode
import com.geonwoo.budget.ui.lock.LockScreen
import com.geonwoo.budget.ui.lock.SecurityScreen
import com.geonwoo.budget.ui.nav.AppNav
import com.geonwoo.budget.ui.notification.NotificationInboxScreen
import com.geonwoo.budget.ui.settings.BackupScreen
import com.geonwoo.budget.ui.theme.BudgetBookTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var settingsStore: AppSettingsStore

    private var lockedAtPause: Boolean = true
    private var quickTxTypeState = mutableStateOf<String?>(null)
    private var isSettingsReady: Boolean = false

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra("quick_tx_type")?.let {
            quickTxTypeState.value = it
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition { !isSettingsReady }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            settingsStore.flow.first()
            isSettingsReady = true
        }
        quickTxTypeState.value = intent?.getStringExtra("quick_tx_type")
        setContent {
            val settings by settingsStore.flow.collectAsState(
                initial = AppSettings(
                    pinHash = null,
                    pinSalt = null,
                    lockEnabled = false,
                    biometricEnabled = false,
                    themeMode = ThemeMode.SYSTEM,
                    accentPalette = AccentPalette.BLUE
                )
            )
            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            BudgetBookTheme(darkTheme = darkTheme, accent = settings.accentPalette) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var locked by remember { mutableStateOf(false) }
                    var lockSession by remember { mutableIntStateOf(0) }
                    val lifecycle = LocalLifecycleOwner.current.lifecycle

                    LaunchedEffect(Unit) {
                        locked = settingsStore.flow.first().lockEnabled
                    }

                    DisposableEffect(lifecycle) {
                        val obs = LifecycleEventObserver { _, event ->
                            when (event) {
                                Lifecycle.Event.ON_STOP -> {
                                    lockedAtPause = true
                                }
                                Lifecycle.Event.ON_START -> {
                                    if (lockedAtPause) {
                                        lifecycleScope.launch {
                                            val enabled = settingsStore.flow.first().lockEnabled
                                            if (enabled) {
                                                lockSession += 1
                                                locked = true
                                            }
                                        }
                                    }
                                }
                                else -> Unit
                            }
                        }
                        lifecycle.addObserver(obs)
                        onDispose {
                            lifecycle.removeObserver(obs)
                        }
                    }

                    if (locked) {
                        LockScreen(
                            onUnlocked = {
                                locked = false
                                lockedAtPause = false
                            },
                            sessionKey = lockSession
                        )
                    } else {
                        val quickType by quickTxTypeState
                        AppNav(
                            quickTxType = quickType,
                            onQuickTxHandled = { quickTxTypeState.value = null },
                            notificationsScreen = { NotificationInboxScreen(onBack = it) },
                            backupScreen = { BackupScreen(onBack = it) },
                            securityScreen = { SecurityScreen(onBack = it) },
                        )
                    }
                }
            }
        }
    }
}
