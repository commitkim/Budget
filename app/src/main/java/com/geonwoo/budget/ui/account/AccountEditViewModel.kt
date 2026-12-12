package com.geonwoo.budget.ui.account

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.geonwoo.budget.R
import com.geonwoo.budget.data.repository.AccountRepository
import com.geonwoo.budget.domain.model.Account
import com.geonwoo.budget.domain.model.AccountType
import com.geonwoo.budget.domain.model.LedgerScope
import com.geonwoo.budget.domain.state.LedgerScopeSelection
import com.geonwoo.budget.ui.util.UiText
import com.geonwoo.budget.ui.component.iconKeys
import com.geonwoo.budget.ui.theme.CategoryPalette
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.map
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import javax.inject.Inject

@Immutable
data class AccountEditUiState(
    val editingId: Long? = null,
    val name: String = "",
    val type: AccountType = AccountType.CASH,
    val initialBalanceText: String = "",
    val colorArgb: Int = CategoryPalette[0].toArgb(),
    val iconKey: String = "wallet",
    val ledgerScope: LedgerScope = LedgerScope.ALLOWANCE,
    val billingDayText: String = "",
    val monthlyTargetText: String = "",
    val linkedAccountId: Long? = null,
    val linkableAccounts: List<Account> = emptyList(),
    val palette: List<Int> = CategoryPalette.map { it.toArgb() },
    val icons: List<String> = iconKeys,
)

sealed interface AccountEditAction {
    data class SetName(val value: String) : AccountEditAction
    data class SetType(val type: AccountType) : AccountEditAction
    data class SetInitialBalance(val value: String) : AccountEditAction
    data class SetColor(val colorArgb: Int) : AccountEditAction
    data class SetIcon(val iconKey: String) : AccountEditAction
    data class SetLedgerScope(val scope: LedgerScope) : AccountEditAction
    data class SetBillingDay(val value: String) : AccountEditAction
    data class SetMonthlyTarget(val value: String) : AccountEditAction
    data class SetLinkedAccount(val id: Long?) : AccountEditAction
    data object Save : AccountEditAction
    data object Delete : AccountEditAction
}

sealed interface AccountEditEvent {
    data object Done : AccountEditEvent
    data class Message(val text: UiText) : AccountEditEvent
}

@HiltViewModel
class AccountEditViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repo: AccountRepository,
    ledgerScopeSelection: LedgerScopeSelection,
) : ViewModel(), OrbitContainerHost<AccountEditUiState, AccountEditUiState, AccountEditEvent> {

    private val idArg: Long? = savedState.get<String>("id")?.toLongOrNull()

    override val container = orbitContainer<AccountEditUiState, AccountEditEvent>(
        AccountEditUiState(
            ledgerScope = ledgerScopeSelection.flow.value.toScopeOrDefault()
        )
    ) {
        if (idArg != null) {
            val a = repo.findById(idArg)
            if (a != null) {
                reduce {
                    state.copy(
                        editingId = a.id,
                        name = a.name,
                        type = a.type,
                        initialBalanceText = a.initialBalance.toString(),
                        colorArgb = a.colorArgb,
                        iconKey = a.iconKey,
                        ledgerScope = a.ledgerScope,
                        billingDayText = a.billingDay?.toString().orEmpty(),
                        monthlyTargetText = a.monthlyTarget?.toString().orEmpty(),
                        linkedAccountId = a.linkedAccountId,
                    )
                }
            }
        }
        repeatOnSubscription {
            repo.observeActive()
                .map { list -> list.filter { it.type != AccountType.CARD && it.id != idArg } }
                .collect { linkable ->
                    reduce { state.copy(linkableAccounts = linkable) }
                }
        }
    }

    fun onAction(action: AccountEditAction) = intent {
        when (action) {
            is AccountEditAction.SetName -> reduce { state.copy(name = action.value) }
            is AccountEditAction.SetType -> reduce { state.copy(type = action.type) }
            is AccountEditAction.SetInitialBalance -> {
                val cleaned = action.value.filter { it.isDigit() || it == '-' }
                reduce { state.copy(initialBalanceText = cleaned) }
            }
            is AccountEditAction.SetColor -> reduce { state.copy(colorArgb = action.colorArgb) }
            is AccountEditAction.SetIcon -> reduce { state.copy(iconKey = action.iconKey) }
            is AccountEditAction.SetLedgerScope -> reduce { state.copy(ledgerScope = action.scope) }
            is AccountEditAction.SetBillingDay -> {
                val digits = action.value.filter { it.isDigit() }.take(2)
                reduce { state.copy(billingDayText = digits) }
            }
            is AccountEditAction.SetMonthlyTarget -> {
                val digits = action.value.filter { it.isDigit() }.take(12)
                reduce { state.copy(monthlyTargetText = digits) }
            }
            is AccountEditAction.SetLinkedAccount -> reduce { state.copy(linkedAccountId = action.id) }
            AccountEditAction.Save -> save()
            AccountEditAction.Delete -> {
                val id = state.editingId ?: return@intent
                repo.delete(id)
                postSideEffect(AccountEditEvent.Done)
            }
        }
    }

    private suspend fun org.orbitmvi.orbit.syntax.Syntax<AccountEditUiState, AccountEditEvent>.save() {
        val s = state
        if (s.name.isBlank()) {
            postSideEffect(AccountEditEvent.Message(UiText.Res(R.string.acc_msg_enter_name)))
            return
        }
        val balance = s.initialBalanceText.toLongOrNull() ?: 0L
        val billingDay = if (s.type == AccountType.CARD) {
            s.billingDayText.toIntOrNull()?.coerceIn(1, 31)
        } else {
            null
        }
        val monthlyTarget = if (s.type == AccountType.CARD) {
            s.monthlyTargetText.toLongOrNull()?.takeIf { it > 0L }
        } else {
            null
        }
        val linkedAcc = if (s.type == AccountType.CARD) s.linkedAccountId else null

        if (s.editingId == null) {
            repo.add(
                name = s.name.trim(),
                type = s.type,
                initialBalance = balance,
                colorArgb = s.colorArgb,
                iconKey = s.iconKey,
                ledgerScope = s.ledgerScope,
                billingDay = billingDay,
                monthlyTarget = monthlyTarget,
                linkedAccountId = linkedAcc,
            )
        } else {
            val current = repo.findById(s.editingId) ?: return
            repo.update(
                Account(
                    id = current.id,
                    name = s.name.trim(),
                    type = s.type,
                    initialBalance = balance,
                    colorArgb = s.colorArgb,
                    iconKey = s.iconKey,
                    sortOrder = current.sortOrder,
                    isArchived = current.isArchived,
                    ledgerScope = s.ledgerScope,
                    billingDay = billingDay,
                    monthlyTarget = monthlyTarget,
                    linkedAccountId = linkedAcc,
                ),
            )
        }
        postSideEffect(AccountEditEvent.Done)
    }
}
