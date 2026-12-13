package com.geonwoo.budget.ui.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.home_card_billing_subtitle
import budget.shared.generated.resources.home_card_billing_title
import budget.shared.generated.resources.home_recurring_default_title
import budget.shared.generated.resources.home_recurring_subtitle
import com.geonwoo.budget.data.mapper.TransactionWithCategoryDomain
import com.geonwoo.budget.ui.util.UiText
import com.geonwoo.budget.data.repository.AccountRepository
import com.geonwoo.budget.data.repository.BudgetRepository
import com.geonwoo.budget.data.repository.RecurringRepository
import com.geonwoo.budget.data.repository.TransactionRepository
import com.geonwoo.budget.domain.model.AccountType
import com.geonwoo.budget.domain.model.LedgerScope
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.domain.state.LedgerFilter
import com.geonwoo.budget.domain.state.LedgerScopeSelection
import com.geonwoo.budget.domain.state.MonthSelection
import com.geonwoo.budget.util.formatMoney
import com.geonwoo.budget.util.range
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import com.geonwoo.budget.util.YearMonth
import com.geonwoo.budget.util.minusDays
import com.geonwoo.budget.util.todayNow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

data class LivingPaceInfo(
    val budgetAmount: Long?,
    val monthSpent: Long,
    val weekSpent: Long,
    val dailyRecommended: Long?,
    val remainingDays: Int,
)

data class UpcomingReminder(
    val id: String,
    val title: UiText,
    val subtitle: UiText,
    val daysUntil: Int,
    val accountId: Long? = null,
)

@Immutable
data class HomeUiState(
    val yearMonth: YearMonth = YearMonth.now(),
    val ledgerFilter: LedgerFilter = LedgerFilter.ALLOWANCE,
    val showLivingTab: Boolean = false,
    val income: Long = 0L,
    val expense: Long = 0L,
    val transactions: List<TransactionWithCategoryDomain> = emptyList(),
    val livingPace: LivingPaceInfo? = null,
    val reminders: List<UpcomingReminder> = emptyList(),
)

sealed interface HomeAction {
    data class SetLedgerFilter(val filter: LedgerFilter) : HomeAction
    data object PrevMonth : HomeAction
    data object NextMonth : HomeAction
    data class JumpTo(val date: LocalDate) : HomeAction
}

sealed interface HomeEvent

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val repo: TransactionRepository,
    private val accountRepo: AccountRepository,
    private val budgetRepo: BudgetRepository,
    private val recurringRepo: RecurringRepository,
    private val monthSelection: MonthSelection,
    private val ledgerScopeSelection: LedgerScopeSelection,
) : ViewModel(), OrbitContainerHost<HomeUiState, HomeUiState, HomeEvent> {

    override val container = orbitContainer<HomeUiState, HomeEvent>(HomeUiState()) {
        repeatOnSubscription {
            val txFlow = monthSelection.flow.flatMapLatest { ym ->
                val (start, end) = range(ym)
                repo.observeBetween(start, end)
            }
            val budgetsFlow = monthSelection.flow.flatMapLatest { ym ->
                budgetRepo.observeForMonth(ym.formatIsoYm())
            }
            combine(
                monthSelection.flow,
                combine(ledgerScopeSelection.flow, ledgerScopeSelection.livingTabEnabled) { f, s -> f to s },
                combine(accountRepo.observeWithBalances(), recurringRepo.observeAll()) { a, r -> a to r },
                txFlow,
                budgetsFlow,
            ) { ym, (filter, showLiving), (accs, rules), tx, budgets ->
                val accScopeMap = accs.associate { it.account.id to it.account.ledgerScope }
                val filteredTx = if (filter == LedgerFilter.ALL) {
                    tx
                } else {
                    tx.filter { item ->
                        val scope = item.transaction.accountId?.let { accScopeMap[it] } ?: LedgerScope.ALLOWANCE
                        filter.matches(scope)
                    }
                }

                val income = filteredTx
                    .filter { it.transaction.type == TransactionType.INCOME }
                    .sumOf { it.transaction.amount }
                val expense = filteredTx
                    .filter { it.transaction.type == TransactionType.EXPENSE }
                    .sumOf { it.transaction.amount }

                val today = todayNow()

                val livingPace = if (filter == LedgerFilter.LIVING) {
                    val livingBudget = budgets
                        .filter { it.ledgerScope == LedgerScope.LIVING && it.categoryId == null }
                        .sumOf { it.amount }
                        .takeIf { it > 0L }
                    val weekStart = today.minusDays(today.dayOfWeek.ordinal)
                    val weekSpent = filteredTx
                        .filter {
                            it.transaction.type == TransactionType.EXPENSE &&
                                it.transaction.date >= weekStart &&
                                it.transaction.date <= today
                        }
                        .sumOf { it.transaction.amount }
                    val remainingDays = if (ym == YearMonth.now()) {
                        (ym.lengthOfMonth() - today.dayOfMonth + 1).coerceAtLeast(1)
                    } else {
                        ym.lengthOfMonth()
                    }
                    val dailyRec = livingBudget?.let { b -> ((b - expense).coerceAtLeast(0L)) / remainingDays }
                    LivingPaceInfo(
                        budgetAmount = livingBudget,
                        monthSpent = expense,
                        weekSpent = weekSpent,
                        dailyRecommended = dailyRec,
                        remainingDays = remainingDays,
                    )
                } else {
                    null
                }

                val reminders = buildList {
                    accs.filter { !it.account.isArchived && filter.matches(it.account.ledgerScope) }
                        .forEach { awb ->
                            val a = awb.account
                            val day = a.billingDay
                            if (a.type == AccountType.CARD && day != null && awb.balance < 0L) {
                                val thisMonthLen = YearMonth.from(today).lengthOfMonth()
                                val candidate = LocalDate(today.year, today.monthNumber, day.coerceAtMost(thisMonthLen))
                                val nextBill = if (candidate >= today) {
                                    candidate
                                } else {
                                    val nextYm = YearMonth.from(today).plusMonths(1)
                                    nextYm.atDay(day.coerceAtMost(nextYm.lengthOfMonth()))
                                }
                                val days = today.daysUntil(nextBill)
                                if (days in 0..5) {
                                    add(
                                        UpcomingReminder(
                                            id = "card_${a.id}",
                                            title = UiText.Res(Res.string.home_card_billing_title, a.name),
                                            subtitle = UiText.Res(Res.string.home_card_billing_subtitle, formatMoney(-awb.balance)),
                                            daysUntil = days,
                                            accountId = a.id,
                                        )
                                    )
                                }
                            }
                        }
                    rules.filter { it.isActive }.forEach { rule ->
                        val days = today.daysUntil(rule.nextDueDate)
                        if (days in 0..5) {
                            add(
                                UpcomingReminder(
                                    id = "rule_${rule.id}",
                                    title = if (rule.memo.isBlank()) UiText.Res(Res.string.home_recurring_default_title) else UiText.Plain(rule.memo),
                                    subtitle = UiText.Res(Res.string.home_recurring_subtitle, formatMoney(rule.amount)),
                                    daysUntil = days,
                                    accountId = null,
                                )
                            )
                        }
                    }
                }.sortedBy { it.daysUntil }.take(3)

                HomeUiState(
                    yearMonth = ym,
                    ledgerFilter = filter,
                    showLivingTab = showLiving,
                    income = income,
                    expense = expense,
                    transactions = filteredTx,
                    livingPace = livingPace,
                    reminders = reminders,
                )
            }.collect { uiState ->
                reduce { uiState }
            }
        }
    }

    fun onAction(action: HomeAction) = intent {
        when (action) {
            is HomeAction.SetLedgerFilter -> ledgerScopeSelection.set(action.filter)
            HomeAction.PrevMonth -> monthSelection.prev()
            HomeAction.NextMonth -> monthSelection.next()
            is HomeAction.JumpTo -> monthSelection.set(YearMonth.from(action.date))
        }
    }
}
