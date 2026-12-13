package com.geonwoo.budget.ui.account

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.acc_msg_card_settled
import budget.shared.generated.resources.acc_msg_no_bank_for_card
import com.geonwoo.budget.data.mapper.TransactionWithCategoryDomain
import com.geonwoo.budget.ui.util.UiText
import com.geonwoo.budget.util.formatMoney
import com.geonwoo.budget.data.repository.AccountRepository
import com.geonwoo.budget.data.repository.TransactionRepository
import com.geonwoo.budget.domain.model.Account
import com.geonwoo.budget.domain.model.AccountType
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.util.range
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import com.geonwoo.budget.util.YearMonth
import com.geonwoo.budget.util.todayNow

@Immutable
data class AccountDetailUiState(
    val accountId: Long = 0L,
    val account: Account? = null,
    val balance: Long = 0L,
    val yearMonth: YearMonth = YearMonth.now(),
    val monthIncome: Long = 0L,
    val monthExpense: Long = 0L,
    val transactions: List<TransactionWithCategoryDomain> = emptyList(),
)

sealed interface AccountDetailAction {
    data object PrevMonth : AccountDetailAction
    data object NextMonth : AccountDetailAction
    data object SettleCardBill : AccountDetailAction
}

sealed interface AccountDetailEvent {
    data class ShowMessage(val message: UiText) : AccountDetailEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class AccountDetailViewModel(
    savedState: SavedStateHandle,
    private val accountRepo: AccountRepository,
    private val txRepo: TransactionRepository,
) : ViewModel(), OrbitContainerHost<AccountDetailUiState, AccountDetailUiState, AccountDetailEvent> {

    private val accountId: Long = savedState.get<Long>("id") ?: 0L
    private val yearMonthFlow = MutableStateFlow(YearMonth.now())

    override val container = orbitContainer<AccountDetailUiState, AccountDetailEvent>(
        AccountDetailUiState(accountId = accountId)
    ) {
        repeatOnSubscription {
            val accountInfo = accountRepo.observeWithBalances()
                .map { list -> list.find { it.account.id == accountId } }
            val txFlow = yearMonthFlow.flatMapLatest { ym ->
                val (start, end) = ym.range()
                txRepo.observeForAccount(accountId, start, end)
            }
            combine(
                yearMonthFlow,
                accountInfo,
                txFlow,
            ) { ym, info, tx ->
                var income = 0L
                var expense = 0L
                tx.forEach { item ->
                    val t = item.transaction
                    if (t.accountId == accountId) {
                        when (t.type) {
                            TransactionType.INCOME -> income += t.amount
                            TransactionType.EXPENSE -> expense += t.amount
                            TransactionType.TRANSFER -> Unit
                        }
                    }
                }
                AccountDetailUiState(
                    accountId = accountId,
                    account = info?.account,
                    balance = info?.balance ?: 0L,
                    yearMonth = ym,
                    monthIncome = income,
                    monthExpense = expense,
                    transactions = tx,
                )
            }.collect { uiState ->
                reduce { uiState }
            }
        }
    }

    fun onAction(action: AccountDetailAction) = intent {
        when (action) {
            AccountDetailAction.PrevMonth -> yearMonthFlow.value = yearMonthFlow.value.minusMonths(1L)
            AccountDetailAction.NextMonth -> yearMonthFlow.value = yearMonthFlow.value.plusMonths(1L)
            AccountDetailAction.SettleCardBill -> {
                val card = state.account ?: return@intent
                if (card.type != AccountType.CARD || state.balance >= 0L) return@intent
                val amount = -state.balance
                val active = accountRepo.observeActive().first()
                val fromId = card.linkedAccountId?.takeIf { id -> active.any { it.id == id } }
                    ?: active.firstOrNull { it.type != AccountType.CARD && it.id != card.id }?.id
                if (fromId == null) {
                    postSideEffect(AccountDetailEvent.ShowMessage(UiText.Res(Res.string.acc_msg_no_bank_for_card)))
                    return@intent
                }
                txRepo.addTransfer(
                    amount = amount,
                    fromAccountId = fromId,
                    toAccountId = card.id,
                    date = todayNow(),
                    memo = "${card.name} 카드대금 결제"
                )
                postSideEffect(AccountDetailEvent.ShowMessage(UiText.Res(Res.string.acc_msg_card_settled, formatMoney(amount))))
            }
        }
    }
}
