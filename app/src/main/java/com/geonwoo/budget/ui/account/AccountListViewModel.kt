package com.geonwoo.budget.ui.account

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import com.geonwoo.budget.data.repository.AccountRepository
import com.geonwoo.budget.data.repository.TransactionRepository
import com.geonwoo.budget.domain.model.Account
import com.geonwoo.budget.domain.model.AccountType
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.util.range
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import java.time.YearMonth
import javax.inject.Inject

data class AccountGroup(
    val type: AccountType,
    val items: List<AccountSummary>,
    val groupTotal: Long,
)

data class AccountSummary(
    val account: Account,
    val balance: Long,
    val monthIncome: Long,
    val monthExpense: Long,
)

@Immutable
data class AccountListUiState(
    val yearMonth: YearMonth = YearMonth.now(),
    val groups: List<AccountGroup> = emptyList(),
    val total: Long = 0L,
    val cashAssets: Long = 0L,
    val cardDebt: Long = 0L,
    val monthIncome: Long = 0L,
    val monthExpense: Long = 0L,
)

sealed interface AccountListAction {
    data object PrevMonth : AccountListAction
    data object NextMonth : AccountListAction
    data class Move(val list: List<AccountSummary>, val index: Int, val delta: Int) : AccountListAction
    data class UpdateOrder(val ordered: List<AccountSummary>) : AccountListAction
}

sealed interface AccountListEvent

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AccountListViewModel @Inject constructor(
    private val accountRepo: AccountRepository,
    private val txRepo: TransactionRepository,
) : ViewModel(), OrbitContainerHost<AccountListUiState, AccountListUiState, AccountListEvent> {

    private val yearMonthFlow = MutableStateFlow(YearMonth.now())

    override val container = orbitContainer<AccountListUiState, AccountListEvent>(AccountListUiState()) {
        repeatOnSubscription {
            val monthFlow = yearMonthFlow.flatMapLatest { ym ->
                val (start, end) = ym.range()
                txRepo.observeAccountMonthTotals(start, end)
            }
            combine(
                yearMonthFlow,
                accountRepo.observeWithBalances(),
                monthFlow,
            ) { ym, balances, monthTotals ->
                val incomeMap = monthTotals
                    .filter { it.type == TransactionType.INCOME }
                    .associate { it.accountId to it.total }
                val expenseMap = monthTotals
                    .filter { it.type == TransactionType.EXPENSE }
                    .associate { it.accountId to it.total }

                val active = balances.filter { !it.account.isArchived }
                val summaries = active.map { awb ->
                    AccountSummary(
                        account = awb.account,
                        balance = awb.balance,
                        monthIncome = incomeMap[awb.account.id] ?: 0L,
                        monthExpense = expenseMap[awb.account.id] ?: 0L,
                    )
                }

                val groups = AccountType.entries.mapNotNull { type ->
                    val items = summaries.filter { it.account.type == type }
                    if (items.isEmpty()) {
                        null
                    } else {
                        AccountGroup(
                            type = type,
                            items = items.sortedBy { it.account.sortOrder },
                            groupTotal = items.sumOf { it.balance },
                        )
                    }
                }

                val currentTotal = summaries.sumOf { it.balance }
                val cashAssets = summaries.filter { it.account.type != AccountType.CARD }.sumOf { it.balance }
                val cardDebt = summaries.filter { it.account.type == AccountType.CARD }.sumOf { (-it.balance).coerceAtLeast(0L) }

                AccountListUiState(
                    yearMonth = ym,
                    groups = groups,
                    total = currentTotal,
                    cashAssets = cashAssets,
                    cardDebt = cardDebt,
                    monthIncome = summaries.sumOf { it.monthIncome },
                    monthExpense = summaries.sumOf { it.monthExpense },
                )
            }.collect { uiState ->
                reduce { uiState }
            }
        }
    }

    fun onAction(action: AccountListAction) = intent {
        when (action) {
            AccountListAction.PrevMonth -> yearMonthFlow.value = yearMonthFlow.value.minusMonths(1L)
            AccountListAction.NextMonth -> yearMonthFlow.value = yearMonthFlow.value.plusMonths(1L)
            is AccountListAction.Move -> {
                val targetIndex = action.index + action.delta
                if (action.index in action.list.indices && targetIndex in action.list.indices) {
                    accountRepo.swapOrder(action.list[action.index].account, action.list[targetIndex].account)
                }
            }
            is AccountListAction.UpdateOrder -> {
                accountRepo.updateOrder(action.ordered.map { it.account })
            }
        }
    }
}
