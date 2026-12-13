package com.geonwoo.budget.shared

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.ComposeUIViewController
import com.geonwoo.budget.data.datastore.AccentPalette
import com.geonwoo.budget.data.datastore.AppSettings
import com.geonwoo.budget.data.datastore.AppSettingsStore
import com.geonwoo.budget.data.datastore.ThemeMode
import com.geonwoo.budget.data.repository.CategoryRepository
import com.geonwoo.budget.domain.state.LedgerScopeSelection
import com.geonwoo.budget.domain.usecase.ApplyRecurringUseCase
import com.geonwoo.budget.ui.nav.AppNav
import com.geonwoo.budget.ui.theme.BudgetBookTheme
import org.koin.compose.koinInject
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController = ComposeUIViewController {
    val settingsStore: AppSettingsStore = koinInject()
    val ledgerScopeSelection: LedgerScopeSelection = koinInject()
    val categoryRepo: CategoryRepository = koinInject()
    val applyRecurring: ApplyRecurringUseCase = koinInject()

    LaunchedEffect(Unit) {
        runCatching { categoryRepo.importMissingDefaults() }
        runCatching { applyRecurring() }
    }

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

    LaunchedEffect(settings.livingTabEnabled) {
        ledgerScopeSelection.setLivingTabEnabled(settings.livingTabEnabled)
    }

    val darkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    BudgetBookTheme(darkTheme = darkTheme, accent = settings.accentPalette) {
        Surface(modifier = Modifier.fillMaxSize()) {
            AppNav(useIosTransitions = true)
        }
    }
}
