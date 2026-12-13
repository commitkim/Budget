package com.geonwoo.budget.ui.calendar

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.cal_msg_adjusted_and_verified
import budget.shared.generated.resources.cal_msg_verified_until
import com.geonwoo.budget.data.datastore.AppSettingsStore
import com.geonwoo.budget.ui.util.UiText
import com.geonwoo.budget.util.formatMd
import com.geonwoo.budget.util.formatMoney
import com.geonwoo.budget.data.mapper.TransactionWithCategoryDomain
import com.geonwoo.budget.data.repository.AccountRepository
import com.geonwoo.budget.data.repository.AccountWithBalance
import com.geonwoo.budget.data.repository.TransactionRepository
import com.geonwoo.budget.domain.model.LedgerScope
import com.geonwoo.budget.domain.model.Transaction
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.domain.state.LedgerFilter
import com.geonwoo.budget.domain.state.LedgerScopeSelection
import com.geonwoo.budget.domain.state.MonthSelection
import com.geonwoo.budget.util.range
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import com.geonwoo.budget.util.YearMonth
import com.geonwoo.budget.util.localDateFromEpochDay
import com.geonwoo.budget.util.nowEpochMillis
import com.geonwoo.budget.util.plusDays
import com.geonwoo.budget.util.toEpochDayLong
import com.geonwoo.budget.util.todayNow
import kotlinx.datetime.LocalDate
import kotlin.math.abs

data class DayCellSummary(
    val date: LocalDate,
    val income: Long,
    val expense: Long,
)

@Immutable
data class CalendarUiState(
    val yearMonth: YearMonth = YearMonth.now(),
    val ledgerFilter: LedgerFilter = LedgerFilter.ALLOWANCE,
    val showLivingTab: Boolean = false,
    val cells: Map<LocalDate, DayCellSummary> = emptyMap(),
    val totalIncome: Long = 0L,
    val totalExpense: Long = 0L,
    val selectedDate: LocalDate = todayNow(),
    val selectedItems: List<TransactionWithCategoryDomain> = emptyList(),
    val lastVerifiedDate: LocalDate? = null,
    val balanceAtSelectedDate: Long = 0L,
    val accountBalancesAtSelectedDate: List<AccountWithBalance> = emptyList(),
)

sealed interface CalendarAction {
    data class MarkVerified(val date: LocalDate) : CalendarAction
    data class ReconcileWithActual(val accountId: Long, val actualBalance: Long, val date: LocalDate) : CalendarAction
    data object PrevMonth : CalendarAction
    data object NextMonth : CalendarAction
    data class GoToMonth(val target: YearMonth) : CalendarAction
    data class JumpTo(val date: LocalDate) : CalendarAction
    data class SelectDate(val date: LocalDate) : CalendarAction
    data class SetLedgerFilter(val filter: LedgerFilter) : CalendarAction
}

sealed interface CalendarEvent {
    data class ShowMessage(val message: UiText) : CalendarEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModel(
    private val repo: TransactionRepository,
    private val accountRepo: AccountRepository,
    private val monthSelection: MonthSelection,
    private val ledgerScopeSelection: LedgerScopeSelection,
    private val settingsStore: AppSettingsStore,
) : ViewModel(), OrbitContainerHost<CalendarUiState, CalendarUiState, CalendarEvent> {

    private val today: LocalDate = todayNow()
    private val selectedDateFlow = MutableStateFlow(today)

    override val container = orbitContainer<CalendarUiState, CalendarEvent>(
        CalendarUiState(
            yearMonth = YearMonth.from(today),
            selectedDate = today,
        )
    ) {
        repeatOnSubscription {
            kotlinx.coroutines.coroutineScope {
                launch {
                    monthSelection.flow.collect { ym ->
                        val current = selectedDateFlow.value
                        if (YearMonth.from(current) != ym) {
                            selectedDateFlow.value = if (ym == YearMonth.from(todayNow())) {
                                todayNow()
                            } else {
                                ym.atDay(1)
                            }
                        }
                    }
                }

                val txFlow = monthSelection.flow.flatMapLatest { ym ->
                    val (start, end) = range(ym)
                    repo.observeBetween(start, end)
                }

                val afterSelectedTxFlow = selectedDateFlow.flatMapLatest { date ->
                    repo.observeBetween(date.plusDays(1), LocalDate(99999, 12, 31))
                }

                combine(
                    monthSelection.flow,
                    combine(ledgerScopeSelection.flow, ledgerScopeSelection.livingTabEnabled) { f, s -> f to s },
                    combine(accountRepo.observeWithBalances(), settingsStore.flow) { a, s -> a to s },
                    combine(txFlow, afterSelectedTxFlow) { m, a -> m to a },
                    selectedDateFlow,
                ) { ym, (filter, showLiving), (accs, settings), (tx, afterTx), selDate ->
                    val accScopeMap = accs.associate { it.account.id to it.account.ledgerScope }
                    val filteredTx = if (filter == LedgerFilter.ALL) {
                        tx
                    } else {
                        tx.filter { item ->
                            val scope = item.transaction.accountId?.let { accScopeMap[it] } ?: LedgerScope.ALLOWANCE
                            filter.matches(scope)
                        }
                    }
                    val cells = linkedMapOf<LocalDate, DayCellSummary>()
                    var totalIncome = 0L
                    var totalExpense = 0L
                    for (item in filteredTx) {
                        val t = item.transaction
                        val current = cells[t.date] ?: DayCellSummary(t.date, 0L, 0L)
                        val updated = when (t.type) {
                            TransactionType.INCOME -> {
                                totalIncome += t.amount
                                current.copy(income = current.income + t.amount)
                            }
                            TransactionType.EXPENSE -> {
                                totalExpense += t.amount
                                current.copy(expense = current.expense + t.amount)
                            }
                            TransactionType.TRANSFER -> current
                        }
                        cells[t.date] = updated
                    }
                    val items = filteredTx.filter { it.transaction.date == selDate }

                    val deltaAfterByAcc = mutableMapOf<Long, Long>()
                    afterTx.forEach { item ->
                        val t = item.transaction
                        val accId = t.accountId
                        if (accId != null) {
                            val change = when (t.type) {
                                TransactionType.INCOME -> t.amount
                                TransactionType.EXPENSE -> -t.amount
                                TransactionType.TRANSFER -> -t.amount
                            }
                            deltaAfterByAcc[accId] = (deltaAfterByAcc[accId] ?: 0L) + change
                        }
                        val toAccId = t.toAccountId
                        if (toAccId != null && t.type == TransactionType.TRANSFER) {
                            deltaAfterByAcc[toAccId] = (deltaAfterByAcc[toAccId] ?: 0L) + t.amount
                        }
                    }

                    val scopedAccounts = accs
                        .filter { !it.account.isArchived && filter.matches(it.account.ledgerScope) }
                        .map { awb ->
                            val balAtDate = awb.balance - (deltaAfterByAcc[awb.account.id] ?: 0L)
                            awb.copy(balance = balAtDate)
                        }

                    val lastVerifiedEpoch = when (filter) {
                        LedgerFilter.LIVING -> settings.lastVerifiedLivingEpochDay
                        LedgerFilter.ALLOWANCE -> settings.lastVerifiedAllowanceEpochDay
                        LedgerFilter.ALL -> listOfNotNull(
                            settings.lastVerifiedAllowanceEpochDay,
                            settings.lastVerifiedLivingEpochDay
                        ).minOrNull()
                    }
                    val lastVerifiedDate = lastVerifiedEpoch?.let { localDateFromEpochDay(it) }

                    CalendarUiState(
                        yearMonth = ym,
                        ledgerFilter = filter,
                        showLivingTab = showLiving,
                        cells = cells,
                        totalIncome = totalIncome,
                        totalExpense = totalExpense,
                        selectedDate = selDate,
                        selectedItems = items,
                        lastVerifiedDate = lastVerifiedDate,
                        balanceAtSelectedDate = scopedAccounts.sumOf { it.balance },
                        accountBalancesAtSelectedDate = scopedAccounts,
                    )
                }.collect { uiState ->
                    reduce { uiState }
                }
            }
        }
    }

    fun onAction(action: CalendarAction) = intent {
        when (action) {
            is CalendarAction.MarkVerified -> {
                val filter = ledgerScopeSelection.flow.value
                if (filter == LedgerFilter.ALL) {
                    settingsStore.setLastVerifiedDate(LedgerScope.ALLOWANCE, action.date.toEpochDayLong())
                    settingsStore.setLastVerifiedDate(LedgerScope.LIVING, action.date.toEpochDayLong())
                } else {
                    settingsStore.setLastVerifiedDate(filter.toScopeOrDefault(), action.date.toEpochDayLong())
                }
                postSideEffect(CalendarEvent.ShowMessage(UiText.Res(Res.string.cal_msg_verified_until, action.date.formatMd())))
            }
            is CalendarAction.ReconcileWithActual -> {
                val currentAccBalance = state.accountBalancesAtSelectedDate
                    .firstOrNull { it.account.id == action.accountId }?.balance ?: return@intent
                val diff = action.actualBalance - currentAccBalance
                if (diff != 0L) {
                    val now = nowEpochMillis()
                    repo.add(
                        Transaction(
                            id = 0L,
                            type = if (diff > 0L) TransactionType.INCOME else TransactionType.EXPENSE,
                            amount = abs(diff),
                            categoryId = null,
                            accountId = action.accountId,
                            toAccountId = null,
                            transferGroupId = null,
                            date = action.date,
                            time = null,
                            memo = "잔액 보정",
                            createdAt = now,
                            updatedAt = now,
                        )
                    )
                }
                val filter = ledgerScopeSelection.flow.value
                if (filter == LedgerFilter.ALL) {
                    settingsStore.setLastVerifiedDate(LedgerScope.ALLOWANCE, action.date.toEpochDayLong())
                    settingsStore.setLastVerifiedDate(LedgerScope.LIVING, action.date.toEpochDayLong())
                } else {
                    settingsStore.setLastVerifiedDate(filter.toScopeOrDefault(), action.date.toEpochDayLong())
                }
                postSideEffect(
                    CalendarEvent.ShowMessage(
                        if (diff == 0L) UiText.Res(Res.string.cal_msg_verified_until, action.date.formatMd())
                        else UiText.Res(Res.string.cal_msg_adjusted_and_verified, formatMoney(diff))
                    )
                )
            }
            CalendarAction.PrevMonth -> monthSelection.set(monthSelection.flow.value.minusMonths(1))
            CalendarAction.NextMonth -> monthSelection.set(monthSelection.flow.value.plusMonths(1))
            is CalendarAction.GoToMonth -> monthSelection.set(action.target)
            is CalendarAction.JumpTo -> {
                monthSelection.set(YearMonth.from(action.date))
                selectedDateFlow.value = action.date
            }
            is CalendarAction.SelectDate -> selectedDateFlow.value = action.date
            is CalendarAction.SetLedgerFilter -> ledgerScopeSelection.set(action.filter)
        }
    }
}
