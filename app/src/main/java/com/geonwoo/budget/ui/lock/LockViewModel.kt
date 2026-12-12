package com.geonwoo.budget.ui.lock

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import com.geonwoo.budget.data.datastore.AppSettingsStore
import com.geonwoo.budget.data.security.PinHasher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import javax.inject.Inject

@Immutable
data class LockState(
    val lockEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val pin: String = "",
    val error: Boolean = false,
)

sealed interface LockAction {
    data object Reset : LockAction
    data class AppendDigit(val digit: Char) : LockAction
    data object Backspace : LockAction
    data object UnlockedByBiometric : LockAction
}

sealed interface LockEvent {
    data object Unlocked : LockEvent
}

@HiltViewModel
class LockViewModel @Inject constructor(
    private val store: AppSettingsStore
) : ViewModel(), OrbitContainerHost<LockState, LockState, LockEvent> {

    override val container = orbitContainer<LockState, LockEvent>(LockState()) {
        repeatOnSubscription {
            store.flow.collect { s ->
                reduce {
                    state.copy(
                        lockEnabled = s.lockEnabled,
                        biometricEnabled = s.biometricEnabled,
                    )
                }
            }
        }
    }

    fun onAction(action: LockAction) = intent {
        when (action) {
            LockAction.Reset -> reduce { state.copy(pin = "", error = false) }
            is LockAction.AppendDigit -> {
                if (state.pin.length >= 4) return@intent
                val nextPin = state.pin + action.digit
                reduce { state.copy(pin = nextPin, error = false) }
                if (nextPin.length == 4) {
                    delay(120L)
                    val s = store.flow.first()
                    val hash = s.pinHash
                    val salt = s.pinSalt?.let { PinHasher.decodeSalt(it) }
                    if (hash == null || salt == null || PinHasher.verify(nextPin, hash, salt)) {
                        postSideEffect(LockEvent.Unlocked)
                    } else {
                        reduce { state.copy(error = true, pin = "") }
                    }
                }
            }
            LockAction.Backspace -> {
                if (state.pin.isNotEmpty()) {
                    reduce { state.copy(pin = state.pin.dropLast(1), error = false) }
                }
            }
            LockAction.UnlockedByBiometric -> postSideEffect(LockEvent.Unlocked)
        }
    }
}
