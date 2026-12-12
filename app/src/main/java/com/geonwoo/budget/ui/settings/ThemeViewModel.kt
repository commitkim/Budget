package com.geonwoo.budget.ui.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import com.geonwoo.budget.data.datastore.AccentPalette
import com.geonwoo.budget.data.datastore.AppSettingsStore
import com.geonwoo.budget.data.datastore.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import javax.inject.Inject

@Immutable
data class ThemeState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentPalette: AccentPalette = AccentPalette.BLUE,
)

sealed interface ThemeAction {
    data class SetMode(val mode: ThemeMode) : ThemeAction
    data class SetAccent(val palette: AccentPalette) : ThemeAction
}

sealed interface ThemeEvent

@HiltViewModel
class ThemeViewModel @Inject constructor(
    private val store: AppSettingsStore
) : ViewModel(), OrbitContainerHost<ThemeState, ThemeState, ThemeEvent> {

    override val container = orbitContainer<ThemeState, ThemeEvent>(ThemeState()) {
        repeatOnSubscription {
            store.flow.collect { settings ->
                reduce {
                    state.copy(
                        themeMode = settings.themeMode,
                        accentPalette = settings.accentPalette,
                    )
                }
            }
        }
    }

    fun onAction(action: ThemeAction) = intent {
        when (action) {
            is ThemeAction.SetMode -> store.setThemeMode(action.mode)
            is ThemeAction.SetAccent -> store.setAccentPalette(action.palette)
        }
    }
}
