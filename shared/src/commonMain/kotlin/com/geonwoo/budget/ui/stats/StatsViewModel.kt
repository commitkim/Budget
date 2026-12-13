package com.geonwoo.budget.ui.stats

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.stats_tab_asset
import budget.shared.generated.resources.stats_tab_expense
import budget.shared.generated.resources.stats_tab_income
import budget.shared.generated.resources.stats_top_weekday
import com.geonwoo.budget.ui.util.UiText
import com.geonwoo.budget.data.local.dao.CategoryTotal
import com.geonwoo.budget.data.repository.AccountRepository
import com.geonwoo.budget.data.repository.TransactionRepository
import com.geonwoo.budget.domain.model.Account
import com.geonwoo.budget.domain.model.AccountType
import com.geonwoo.budget.domain.model.Category
import com.geonwoo.budget.domain.model.LedgerScope
import com.geonwoo.budget.domain.model.CategoryNameLocalizer
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.domain.model.localizedName
import com.geonwoo.budget.domain.state.LedgerFilter
import com.geonwoo.budget.domain.state.LedgerScopeSelection
import com.geonwoo.budget.domain.state.MonthSelection
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import org.jetbrains.compose.resources.StringResource
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import com.geonwoo.budget.util.YearMonth
import com.geonwoo.budget.util.shortKo
import com.geonwoo.budget.util.todayNow
import kotlinx.datetime.LocalDate

enum class StatsTab(val label: String, val labelRes: StringResource) {
    EXPENSE("지출", Res.string.stats_tab_expense),
    INCOME("수입", Res.string.stats_tab_income),
    ASSET("자산", Res.string.stats_tab_asset),
}

data class MonthlyBalance(
    val yearMonth: YearMonth,
    val balance: Long,
)

data class MonthlyTrendPoint(
    val yearMonth: YearMonth,
    val income: Long,
    val expense: Long,
)

data class AccountChangeRow(
    val account: Account,
    val balance: Long,
    val monthDelta: Long,
)

data class DailyCumulativePoint(
    val day: Int,
    val currentCumulative: Long?,
    val previousCumulative: Long,
)

data class TopExpenseItem(
    val id: Long,
    val title: String,
    val categoryName: String,
    val colorArgb: Int,
    val iconKey: String?,
    val date: LocalDate,
    val amount: Long,
)

data class FrequentExpenseItem(
    val title: String,
    val count: Int,
    val totalAmount: Long,
    val colorArgb: Int,
    val iconKey: String?,
)

@Immutable
data class StatsUiState(
    val yearMonth: YearMonth = YearMonth.now(),
    val ledgerFilter: LedgerFilter = LedgerFilter.ALLOWANCE,
    val showLivingTab: Boolean = false,
    val tab: StatsTab = StatsTab.EXPENSE,
    val totals: List<CategoryTotal> = emptyList(),
    val total: Long = 0L,
    val prevMonthTotal: Long = 0L,
    val monthlyIncome: Long = 0L,
    val monthlyExpense: Long = 0L,
    val noSpendDays: Int = 0,
    val topSpendDayLabel: UiText? = null,
    val cumulativePacing: List<DailyCumulativePoint> = emptyList(),
    val pacingCompareDay: Int = 0,
    val pacingDeltaFromPrev: Long = 0L,
    val topExpenses: List<TopExpenseItem> = emptyList(),
    val frequentExpenses: List<FrequentExpenseItem> = emptyList(),
    val trend: List<MonthlyTrendPoint> = emptyList(),
    val assetPeriodMonths: Int = 6,
    val assetTrend: List<MonthlyBalance> = emptyList(),
    val netWorth: Long = 0L,
    val cashAndBankTotal: Long = 0L,
    val savingsAndInvestTotal: Long = 0L,
    val cardDebtTotal: Long = 0L,
    val accountChanges: List<AccountChangeRow> = emptyList(),
)

sealed interface StatsAction {
    data class SetLedgerFilter(val filter: LedgerFilter) : StatsAction
    data class SetTab(val tab: StatsTab) : StatsAction
    data class SetAssetPeriod(val months: Int) : StatsAction
    data object PrevMonth : StatsAction
    data object NextMonth : StatsAction
    data class JumpTo(val date: LocalDate) : StatsAction
}

sealed interface StatsEvent

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModel(
    private val repo: TransactionRepository,
    private val accountRepo: AccountRepository,
    private val monthSelection: MonthSelection,
    private val ledgerScopeSelection: LedgerScopeSelection,
) : ViewModel(), OrbitContainerHost<StatsUiState, StatsUiState, StatsEvent> {

    private val tabFlow = MutableStateFlow(StatsTab.EXPENSE)
    private val assetPeriodMonthsFlow = MutableStateFlow(6)

    override val container = orbitContainer<StatsUiState, StatsEvent>(StatsUiState()) {
        repeatOnSubscription {
            val twelveMonthTxFlow = monthSelection.flow.flatMapLatest { ym ->
                val start = ym.minusMonths(11).atDay(1)
                val end = ym.atEndOfMonth()
                repo.observeBetween(start, end)
            }
            combine(
                monthSelection.flow,
                combine(ledgerScopeSelection.flow, ledgerScopeSelection.livingTabEnabled) { f, s -> f to s },
                tabFlow,
                assetPeriodMonthsFlow,
                combine(accountRepo.observeWithBalances(), twelveMonthTxFlow) { a, t -> a to t },
            ) { ym, (filter, showLiving), tab, periodMonths, (balances, txs) ->
                val activeAccs = balances.filter { !it.account.isArchived && filter.matches(it.account.ledgerScope) }
                val accScopeMap = balances.associate { it.account.id to it.account.ledgerScope }

                val scopedTxs = if (filter == LedgerFilter.ALL) {
                    txs
                } else {
                    txs.filter { item ->
                        val scope = item.transaction.accountId?.let { accScopeMap[it] } ?: LedgerScope.ALLOWANCE
                        filter.matches(scope)
                    }
                }

                val currentMonthTxs = scopedTxs.filter { YearMonth.from(it.transaction.date) == ym }
                val txType = if (tab == StatsTab.INCOME) TransactionType.INCOME else TransactionType.EXPENSE

                val categoryTotals = currentMonthTxs
                    .filter { it.transaction.type == txType }
                    .groupBy { it.category?.id }
                    .map { (catId, list) ->
                        val cat: Category? = list.firstNotNullOfOrNull { it.category }
                        CategoryTotal(
                            categoryId = catId,
                            categoryName = cat?.name,
                            colorArgb = cat?.colorArgb,
                            iconKey = cat?.iconKey,
                            type = txType,
                            total = list.sumOf { it.transaction.amount },
                            count = list.size,
                        )
                    }
                    .sortedByDescending { it.total }

                val total = categoryTotals.sumOf { it.total }
                val monthlyIncome = currentMonthTxs
                    .filter { it.transaction.type == TransactionType.INCOME }
                    .sumOf { it.transaction.amount }
                val monthlyExpense = currentMonthTxs
                    .filter { it.transaction.type == TransactionType.EXPENSE }
                    .sumOf { it.transaction.amount }

                val monthExpenses = currentMonthTxs.filter { it.transaction.type == TransactionType.EXPENSE }
                val today = todayNow()
                val elapsedDays = when {
                    ym == YearMonth.now() -> today.dayOfMonth
                    ym < YearMonth.now() -> ym.lengthOfMonth()
                    else -> 0
                }
                val spendDaysCount = monthExpenses.map { it.transaction.date }.distinct().size
                val noSpendDays = (elapsedDays - spendDaysCount).coerceAtLeast(0)

                val topDayEntry = monthExpenses
                    .groupBy { it.transaction.date.dayOfWeek }
                    .mapValues { (_, list) -> list.sumOf { it.transaction.amount } }
                    .maxByOrNull { it.value }
                val topSpendDayLabel = if (topDayEntry != null && monthlyExpense > 0L) {
                    val dayName = topDayEntry.key.shortKo()
                    val pct = ((topDayEntry.value * 100.0) / monthlyExpense).toInt()
                    UiText.Res(Res.string.stats_top_weekday, dayName, pct)
                } else {
                    null
                }

                val byYm = scopedTxs.groupBy { YearMonth.from(it.transaction.date) }
                val trend = (5 downTo 0).map { offset ->
                    val targetYm = ym.minusMonths(offset.toLong())
                    val list = byYm[targetYm].orEmpty()
                    MonthlyTrendPoint(
                        yearMonth = targetYm,
                        income = list.filter { it.transaction.type == TransactionType.INCOME }.sumOf { it.transaction.amount },
                        expense = list.filter { it.transaction.type == TransactionType.EXPENSE }.sumOf { it.transaction.amount },
                    )
                }
                val prevPoint = trend.firstOrNull { it.yearMonth == ym.minusMonths(1) }
                val prevMonthTotal = if (tab == StatsTab.INCOME) prevPoint?.income ?: 0L else prevPoint?.expense ?: 0L

                val prevYm = ym.minusMonths(1)
                val prevMonthExpenses = byYm[prevYm].orEmpty()
                    .filter { it.transaction.type == TransactionType.EXPENSE }
                val curDailyMap = monthExpenses
                    .groupBy { it.transaction.date.dayOfMonth }
                    .mapValues { (_, list) -> list.sumOf { it.transaction.amount } }
                val prevDailyMap = prevMonthExpenses
                    .groupBy { it.transaction.date.dayOfMonth }
                    .mapValues { (_, list) -> list.sumOf { it.transaction.amount } }

                val maxDays = ym.lengthOfMonth()
                val activeCutoffDay = when {
                    ym == YearMonth.now() -> today.dayOfMonth
                    ym < YearMonth.now() -> maxDays
                    else -> 0
                }
                var curRunning = 0L
                var prevRunning = 0L
                val cumulativePacing = (1..maxDays).map { day ->
                    prevRunning += prevDailyMap[day] ?: 0L
                    val curVal = if (day <= activeCutoffDay) {
                        curRunning += curDailyMap[day] ?: 0L
                        curRunning
                    } else {
                        null
                    }
                    DailyCumulativePoint(
                        day = day,
                        currentCumulative = curVal,
                        previousCumulative = prevRunning,
                    )
                }
                val pacingPoint = cumulativePacing.lastOrNull { it.currentCumulative != null }
                val pacingCompareDay = pacingPoint?.day ?: 0
                val pacingDeltaFromPrev = if (pacingPoint?.currentCumulative != null) {
                    pacingPoint.currentCumulative - pacingPoint.previousCumulative
                } else {
                    0L
                }

                val topExpenses = monthExpenses
                    .sortedByDescending { it.transaction.amount }
                    .take(5)
                    .map { item ->
                        val catName = item.category?.localizedName() ?: ""
                        val memo = item.transaction.memo.trim()
                        TopExpenseItem(
                            id = item.transaction.id,
                            title = memo.ifEmpty { catName },
                            categoryName = catName,
                            colorArgb = item.category?.colorArgb ?: 0xFF94A3B8.toInt(),
                            iconKey = item.category?.iconKey,
                            date = item.transaction.date,
                            amount = item.transaction.amount,
                        )
                    }

                val frequentExpenses = monthExpenses
                    .groupBy { item ->
                        item.transaction.memo.trim().ifEmpty { item.category?.localizedName() ?: "" }
                    }
                    .mapNotNull { (title, list) ->
                        if (list.size < 2) return@mapNotNull null
                        val firstCat = list.firstNotNullOfOrNull { it.category }
                        FrequentExpenseItem(
                            title = title,
                            count = list.size,
                            totalAmount = list.sumOf { it.transaction.amount },
                            colorArgb = firstCat?.colorArgb ?: 0xFF94A3B8.toInt(),
                            iconKey = firstCat?.iconKey,
                        )
                    }
                    .sortedWith(
                        compareByDescending<FrequentExpenseItem> { it.count }
                            .thenByDescending { it.totalAmount },
                    )
                    .take(5)

                val netWorth = activeAccs.sumOf { it.balance }
                val cashAndBankTotal = activeAccs
                    .filter { it.account.type == AccountType.CASH || it.account.type == AccountType.BANK || it.account.type == AccountType.OTHER }
                    .sumOf { it.balance }
                val savingsAndInvestTotal = activeAccs
                    .filter { it.account.type == AccountType.SAVINGS || it.account.type == AccountType.INVESTMENT }
                    .sumOf { it.balance }
                val cardDebtTotal = activeAccs
                    .filter { it.account.type == AccountType.CARD }
                    .sumOf { (-it.balance).coerceAtLeast(0L) }

                val nowYm = YearMonth.now()
                val monthlyNet = scopedTxs
                    .filter { it.transaction.type != TransactionType.TRANSFER }
                    .groupBy { YearMonth.from(it.transaction.date) }
                    .mapValues { (_, list) ->
                        list.sumOf { item ->
                            if (item.transaction.type == TransactionType.INCOME) item.transaction.amount else -item.transaction.amount
                        }
                    }

                val assetTrendDesc = mutableListOf<MonthlyBalance>()
                var bal = netWorth
                for (i in 0 until periodMonths) {
                    val target = nowYm.minusMonths(i.toLong())
                    assetTrendDesc.add(MonthlyBalance(target, bal))
                    bal -= monthlyNet[target] ?: 0L
                }

                val accountChanges = activeAccs.map { awb ->
                    val accId = awb.account.id
                    val delta = currentMonthTxs
                        .filter { it.transaction.type != TransactionType.TRANSFER && it.transaction.accountId == accId }
                        .sumOf { if (it.transaction.type == TransactionType.INCOME) it.transaction.amount else -it.transaction.amount }
                    AccountChangeRow(
                        account = awb.account,
                        balance = awb.balance,
                        monthDelta = delta,
                    )
                }.sortedByDescending { kotlin.math.abs(it.monthDelta) }

                StatsUiState(
                    yearMonth = ym,
                    ledgerFilter = filter,
                    showLivingTab = showLiving,
                    tab = tab,
                    totals = categoryTotals,
                    total = total,
                    prevMonthTotal = prevMonthTotal,
                    monthlyIncome = monthlyIncome,
                    monthlyExpense = monthlyExpense,
                    noSpendDays = noSpendDays,
                    topSpendDayLabel = topSpendDayLabel,
                    cumulativePacing = cumulativePacing,
                    pacingCompareDay = pacingCompareDay,
                    pacingDeltaFromPrev = pacingDeltaFromPrev,
                    topExpenses = topExpenses,
                    frequentExpenses = frequentExpenses,
                    trend = trend,
                    assetPeriodMonths = periodMonths,
                    assetTrend = assetTrendDesc.reversed(),
                    netWorth = netWorth,
                    cashAndBankTotal = cashAndBankTotal,
                    savingsAndInvestTotal = savingsAndInvestTotal,
                    cardDebtTotal = cardDebtTotal,
                    accountChanges = accountChanges,
                )
            }.collect { uiState ->
                reduce { uiState }
            }
        }
    }

    fun onAction(action: StatsAction) = intent {
        when (action) {
            is StatsAction.SetLedgerFilter -> ledgerScopeSelection.set(action.filter)
            is StatsAction.SetTab -> tabFlow.value = action.tab
            is StatsAction.SetAssetPeriod -> assetPeriodMonthsFlow.value = action.months
            StatsAction.PrevMonth -> monthSelection.prev()
            StatsAction.NextMonth -> monthSelection.next()
            is StatsAction.JumpTo -> monthSelection.set(YearMonth.from(action.date))
        }
    }
}
