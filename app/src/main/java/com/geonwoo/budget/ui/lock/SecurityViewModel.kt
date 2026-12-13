package com.geonwoo.budget.ui.lock

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.security_msg_lock_disabled
import budget.shared.generated.resources.security_msg_pin_mismatch
import budget.shared.generated.resources.security_msg_pin_set
import com.geonwoo.budget.data.datastore.AppSettingsStore
import com.geonwoo.budget.data.security.PinHasher
import com.geonwoo.budget.ui.util.UiText
import dagger.hilt.android.lifecycle.HiltViewModel
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import javax.inject.Inject

enum class SetupStep {
    ENTER_NEW,
    CONFIRM
}

@Immutable
data class SecurityState(
    val lockEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val step: SetupStep = SetupStep.ENTER_NEW,
    val pin: String = "",
)

sealed interface SecurityAction {
    data class SetBiometric(val enabled: Boolean) : SecurityAction
    data class AppendDigit(val digit: Char) : SecurityAction
    data object Backspace : SecurityAction
    data object Reset : SecurityAction
    data object Disable : SecurityAction
}

sealed interface SecurityEvent {
    data class ShowMessage(val message: UiText) : SecurityEvent
}

@HiltViewModel
class SecurityViewModel @Inject constructor(
    private val store: AppSettingsStore
) : ViewModel(), OrbitContainerHost<SecurityState, SecurityState, SecurityEvent> {

    private var firstPin: String? = null

    override val container = orbitContainer<SecurityState, SecurityEvent>(SecurityState()) {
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

    fun onAction(action: SecurityAction) = intent {
        when (action) {
            is SecurityAction.SetBiometric -> store.setBiometricEnabled(action.enabled)
            is SecurityAction.AppendDigit -> {
                if (state.pin.length >= 4) return@intent
                val nextPin = state.pin + action.digit
                reduce { state.copy(pin = nextPin) }
                if (nextPin.length == 4) {
                    when (state.step) {
                        SetupStep.ENTER_NEW -> {
                            firstPin = nextPin
                            reduce { state.copy(pin = "", step = SetupStep.CONFIRM) }
                        }
                        SetupStep.CONFIRM -> {
                            if (nextPin != firstPin) {
                                postSideEffect(SecurityEvent.ShowMessage(UiText.Res(Res.string.security_msg_pin_mismatch)))
                                firstPin = null
                                reduce { state.copy(pin = "", step = SetupStep.ENTER_NEW) }
                            } else {
                                val salt = PinHasher.newSalt()
                                val hash = PinHasher.hash(nextPin, salt)
                                store.setPin(hash, PinHasher.encodeSalt(salt))
                                postSideEffect(SecurityEvent.ShowMessage(UiText.Res(Res.string.security_msg_pin_set)))
                                firstPin = null
                                reduce { state.copy(pin = "", step = SetupStep.ENTER_NEW) }
                            }
                        }
                    }
                }
            }
            SecurityAction.Backspace -> {
                if (state.pin.isNotEmpty()) {
                    reduce { state.copy(pin = state.pin.dropLast(1)) }
                }
            }
            SecurityAction.Reset -> {
                firstPin = null
                reduce { state.copy(pin = "", step = SetupStep.ENTER_NEW) }
            }
            SecurityAction.Disable -> {
                store.clearPin()
                postSideEffect(SecurityEvent.ShowMessage(UiText.Res(Res.string.security_msg_lock_disabled)))
            }
        }
    }
}
