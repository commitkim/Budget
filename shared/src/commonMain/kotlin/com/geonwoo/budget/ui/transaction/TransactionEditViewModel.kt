package com.geonwoo.budget.ui.transaction

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.geonwoo.budget.data.datastore.AccentPalette
import com.geonwoo.budget.data.datastore.AppSettings
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.tx_msg_same_transfer_accounts
import com.geonwoo.budget.data.datastore.AppSettingsStore
import com.geonwoo.budget.ui.util.UiText
import com.geonwoo.budget.data.datastore.ThemeMode
import com.geonwoo.budget.data.repository.AccountRepository
import com.geonwoo.budget.data.repository.CategoryRepository
import com.geonwoo.budget.data.repository.TransactionRepository
import com.geonwoo.budget.domain.model.Account
import com.geonwoo.budget.domain.model.Category
import com.geonwoo.budget.domain.model.Transaction
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.domain.state.LedgerFilter
import com.geonwoo.budget.domain.state.LedgerScopeSelection
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.syntax.Syntax
import org.orbitmvi.orbit.viewmodel.orbitContainer
import com.geonwoo.budget.util.localDateFromEpochDay
import com.geonwoo.budget.util.minusDays
import com.geonwoo.budget.util.nowEpochMillis
import com.geonwoo.budget.util.plusDays
import com.geonwoo.budget.util.todayNow
import kotlinx.datetime.LocalDate

data class FrequentCombo(
    val category: Category,
    val account: Account
)

@Immutable
data class TxEditUiState(
    val editingId: Long? = null,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountText: String = "",
    val categoryId: Long? = null,
    val accountId: Long? = null,
    val toAccountId: Long? = null,
    val date: LocalDate = todayNow(),
    val memo: String = "",
    val canDelete: Boolean = false,
    val canSave: Boolean = false,
    val settings: AppSettings = AppSettings(null, null, false, false, ThemeMode.SYSTEM, AccentPalette.BLUE),
    val categories: List<Category> = emptyList(),
    val expenseCategories: List<Category> = emptyList(),
    val incomeCategories: List<Category> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val recentMemos: List<String> = emptyList(),
    val frequentCombos: List<FrequentCombo> = emptyList(),
)

sealed interface TxEditAction {
    data class SetType(val type: TransactionType) : TxEditAction
    data class SetAmount(val text: String) : TxEditAction
    data class AddQuickAmount(val delta: Long) : TxEditAction
    data object ClearAmount : TxEditAction
    data class ApplyCombo(val categoryId: Long, val accountId: Long) : TxEditAction
    data class SetCategory(val id: Long?) : TxEditAction
    data class SetAccount(val id: Long) : TxEditAction
    data class SetToAccount(val id: Long) : TxEditAction
    data class SetDate(val date: LocalDate) : TxEditAction
    data class SetMemo(val memo: String) : TxEditAction
    data class SetUseLastUsedDefaults(val enabled: Boolean) : TxEditAction
    data class SetDefaultSelection(val type: TransactionType, val categoryId: Long?, val accountId: Long?) : TxEditAction
    data class ApplyDutchPay(val reimbursedAmount: Long) : TxEditAction
    data object Save : TxEditAction
    data object Delete : TxEditAction
}

sealed interface TxEditEvent {
    data object Done : TxEditEvent
    data class Message(val text: UiText) : TxEditEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionEditViewModel(
    savedState: SavedStateHandle,
    private val txRepo: TransactionRepository,
    private val categoryRepo: CategoryRepository,
    private val accountRepo: AccountRepository,
    private val settingsStore: AppSettingsStore,
    private val ledgerScopeSelection: LedgerScopeSelection,
) : ViewModel(), OrbitContainerHost<TxEditUiState, TxEditUiState, TxEditEvent> {

    private val typeArg: TransactionType = savedState.get<String>("type")
        ?.let { runCatching { TransactionType.valueOf(it) }.getOrNull() }
        ?: TransactionType.EXPENSE

    private val idArg: Long? = savedState.get<Long>("id")

    private val dateArg: LocalDate? = savedState.get<String>("date")
        ?.toLongOrNull()
        ?.let { localDateFromEpochDay(it) }

    private val typeFlow = MutableStateFlow(typeArg)

    override val container = orbitContainer<TxEditUiState, TxEditEvent>(
        TxEditUiState(
            editingId = idArg,
            type = typeArg,
            date = dateArg ?: todayNow(),
            canDelete = idArg != null,
        )
    ) {
        if (idArg != null) {
            val existing = txRepo.findById(idArg)
            if (existing != null) {
                val t = existing.transaction
                typeFlow.value = t.type
                reduce {
                    state.copy(
                        editingId = t.id,
                        type = t.type,
                        amountText = t.amount.toString(),
                        categoryId = t.categoryId,
                        accountId = t.accountId,
                        toAccountId = t.toAccountId,
                        date = t.date,
                        memo = t.memo,
                        canDelete = true,
                        canSave = t.amount > 0,
                    )
                }
            }
        } else {
            applySmartDefaults(typeArg)
        }

        repeatOnSubscription {
            val recentTxFlow = txRepo.observeBetween(
                todayNow().minusDays(60),
                todayNow().plusDays(1)
            )
            val categoriesFlow = typeFlow.flatMapLatest { type ->
                if (type == TransactionType.TRANSFER) flowOf(emptyList())
                else categoryRepo.observeByType(type)
            }
            val recentMemosFlow = recentTxFlow.map { list ->
                list.asSequence()
                    .map { it.transaction.memo.trim() }
                    .filter { it.isNotEmpty() }
                    .groupingBy { it }
                    .eachCount()
                    .entries
                    .sortedByDescending { it.value }
                    .map { it.key }
                    .take(6)
            }
            val frequentCombosFlow = combine(
                recentTxFlow,
                typeFlow,
                accountRepo.observeActive(),
            ) { list, type, accs ->
                if (type == TransactionType.TRANSFER) return@combine emptyList()
                val accMap = accs.associateBy { it.id }
                list.asSequence()
                    .filter { it.transaction.type == type && it.category != null && it.transaction.accountId != null }
                    .mapNotNull { item ->
                        val cat = item.category ?: return@mapNotNull null
                        val acc = item.transaction.accountId?.let { accMap[it] } ?: return@mapNotNull null
                        (cat.id to acc.id) to FrequentCombo(cat, acc)
                    }
                    .groupingBy { it.first }
                    .fold(0 to null as FrequentCombo?) { accPair, elem ->
                        (accPair.first + 1) to elem.second
                    }
                    .values
                    .sortedByDescending { it.first }
                    .mapNotNull { it.second }
                    .take(3)
            }

            combine(
                settingsStore.flow,
                categoriesFlow,
                categoryRepo.observeByType(TransactionType.EXPENSE),
                categoryRepo.observeByType(TransactionType.INCOME),
                combine(
                    accountRepo.observeActive(),
                    recentMemosFlow,
                    frequentCombosFlow,
                ) { accs, memos, combos -> Triple(accs, memos, combos) },
            ) { settings, cats, expCats, incCats, (accs, memos, combos) ->
                Triple(settings, cats, Triple(expCats, incCats, Triple(accs, memos, combos)))
            }.collect { (settings, cats, rest) ->
                val (expCats, incCats, triple) = rest
                val (accs, memos, combos) = triple
                reduce {
                    state.copy(
                        settings = settings,
                        categories = cats,
                        expenseCategories = expCats,
                        incomeCategories = incCats,
                        accounts = accs,
                        recentMemos = memos,
                        frequentCombos = combos,
                    )
                }
            }
        }
    }

    fun onAction(action: TxEditAction) = intent {
        when (action) {
            is TxEditAction.SetType -> {
                typeFlow.value = action.type
                reduce {
                    val toAccId = if (action.type != TransactionType.TRANSFER) {
                        null
                    } else {
                        state.accounts.firstOrNull { it.id != state.accountId }?.id
                    }
                    val next = state.copy(
                        type = action.type,
                        categoryId = null,
                        toAccountId = toAccId,
                    )
                    next.copy(canSave = computeCanSave(next))
                }
                if (state.editingId == null) {
                    applySmartDefaults(action.type)
                }
            }
            is TxEditAction.SetAmount -> {
                val cleaned = action.text.filter { it.isDigit() || it == '+' || it == '-' }.take(20)
                reduce {
                    val next = state.copy(amountText = cleaned)
                    next.copy(canSave = computeCanSave(next))
                }
            }
            is TxEditAction.AddQuickAmount -> {
                val current = evalAmount(state.amountText) ?: 0L
                val nextAmt = (current + action.delta).coerceAtLeast(0L)
                reduce {
                    val next = state.copy(amountText = if (nextAmt == 0L) "" else nextAmt.toString())
                    next.copy(canSave = computeCanSave(next))
                }
            }
            TxEditAction.ClearAmount -> {
                reduce {
                    val next = state.copy(amountText = "")
                    next.copy(canSave = computeCanSave(next))
                }
            }
            is TxEditAction.ApplyCombo -> {
                reduce {
                    val next = state.copy(categoryId = action.categoryId, accountId = action.accountId)
                    next.copy(canSave = computeCanSave(next))
                }
            }
            is TxEditAction.SetCategory -> {
                reduce {
                    val next = state.copy(categoryId = action.id)
                    next.copy(canSave = computeCanSave(next))
                }
            }
            is TxEditAction.SetAccount -> {
                reduce {
                    val next = state.copy(accountId = action.id)
                    next.copy(canSave = computeCanSave(next))
                }
            }
            is TxEditAction.SetToAccount -> {
                reduce {
                    val next = state.copy(toAccountId = action.id)
                    next.copy(canSave = computeCanSave(next))
                }
            }
            is TxEditAction.SetDate -> reduce { state.copy(date = action.date) }
            is TxEditAction.SetMemo -> reduce { state.copy(memo = action.memo) }
            is TxEditAction.SetUseLastUsedDefaults -> settingsStore.setUseLastUsedDefaults(action.enabled)
            is TxEditAction.SetDefaultSelection -> settingsStore.setDefaultSelection(
                action.type,
                action.categoryId,
                action.accountId,
            )
            is TxEditAction.ApplyDutchPay -> {
                val current = evalAmount(state.amountText) ?: return@intent
                val nextAmt = (current - action.reimbursedAmount).coerceAtLeast(1L)
                val oldMemo = state.memo.trim()
                val tag = "(정산 반영)"
                val nextMemo = if (oldMemo.contains(tag)) oldMemo else listOf(oldMemo, tag).filter { it.isNotEmpty() }.joinToString(" ")
                reduce {
                    val next = state.copy(
                        amountText = nextAmt.toString(),
                        memo = nextMemo,
                    )
                    next.copy(canSave = computeCanSave(next))
                }
            }
            TxEditAction.Save -> save()
            TxEditAction.Delete -> {
                val id = state.editingId ?: return@intent
                txRepo.delete(id)
                postSideEffect(TxEditEvent.Done)
            }
        }
    }

    private suspend fun Syntax<TxEditUiState, TxEditEvent>.applySmartDefaults(type: TransactionType) {
        val allActiveAccounts = accountRepo.observeActive().first()
        val filter = ledgerScopeSelection.flow.value
        val scopedAccounts = if (filter == LedgerFilter.ALL) {
            allActiveAccounts
        } else {
            allActiveAccounts.filter { filter.matches(it.ledgerScope) }.ifEmpty { allActiveAccounts }
        }
        val activeAccounts = scopedAccounts
        val s = settingsStore.flow.first()
        val typeCats = if (type == TransactionType.TRANSFER) {
            emptyList()
        } else {
            categoryRepo.observeByType(type).first()
        }

        val resolvedAccId: Long? = when (type) {
            TransactionType.EXPENSE -> {
                val cand = if (s.useLastUsedDefaults) {
                    s.lastExpenseAccountId ?: s.defaultExpenseAccountId
                } else {
                    s.defaultExpenseAccountId
                }
                cand?.takeIf { id -> activeAccounts.any { it.id == id } }
                    ?: activeAccounts.firstOrNull()?.id
            }
            TransactionType.INCOME -> {
                val cand = if (s.useLastUsedDefaults) {
                    s.lastIncomeAccountId ?: s.defaultIncomeAccountId
                } else {
                    s.defaultIncomeAccountId
                }
                cand?.takeIf { id -> activeAccounts.any { it.id == id } }
                    ?: activeAccounts.firstOrNull()?.id
            }
            TransactionType.TRANSFER -> activeAccounts.firstOrNull()?.id
        }

        val resolvedCatId: Long? = when (type) {
            TransactionType.EXPENSE -> {
                val cand = if (s.useLastUsedDefaults) {
                    s.lastExpenseCategoryId ?: s.defaultExpenseCategoryId
                } else {
                    s.defaultExpenseCategoryId
                }
                cand?.takeIf { id -> typeCats.any { it.id == id } }
            }
            TransactionType.INCOME -> {
                val cand = if (s.useLastUsedDefaults) {
                    s.lastIncomeCategoryId ?: s.defaultIncomeCategoryId
                } else {
                    s.defaultIncomeCategoryId
                }
                cand?.takeIf { id -> typeCats.any { it.id == id } }
            }
            TransactionType.TRANSFER -> null
        }

        val toAccId = if (type == TransactionType.TRANSFER) {
            activeAccounts.firstOrNull { it.id != resolvedAccId }?.id
        } else {
            null
        }

        reduce {
            val next = state.copy(
                accountId = resolvedAccId,
                categoryId = resolvedCatId,
                toAccountId = toAccId,
            )
            next.copy(canSave = computeCanSave(next))
        }
    }

    private suspend fun Syntax<TxEditUiState, TxEditEvent>.save() {
        val s = state
        val amount = evalAmount(s.amountText) ?: return
        if (amount <= 0) return

        if (s.type == TransactionType.TRANSFER) {
            val from = s.accountId ?: return
            val to = s.toAccountId ?: return
            if (from == to) {
                postSideEffect(TxEditEvent.Message(UiText.Res(Res.string.tx_msg_same_transfer_accounts)))
                return
            }
            if (s.editingId == null) {
                txRepo.addTransfer(amount, from, to, s.date, s.memo.trim())
            } else {
                txRepo.updateTransfer(s.editingId, amount, from, to, s.date, s.memo.trim())
            }
        } else {
            val accId = s.accountId ?: return
            val now = nowEpochMillis()
            val t = Transaction(
                id = s.editingId ?: 0L,
                type = s.type,
                amount = amount,
                categoryId = s.categoryId,
                accountId = accId,
                toAccountId = null,
                transferGroupId = null,
                date = s.date,
                time = null,
                memo = s.memo.trim(),
                createdAt = now,
                updatedAt = now,
            )
            if (s.editingId == null) {
                txRepo.add(t)
            } else {
                txRepo.update(t)
            }
            settingsStore.recordLastUsed(s.type, s.categoryId, accId)
        }
        postSideEffect(TxEditEvent.Done)
    }

    private fun evalAmount(raw: String): Long? {
        if (raw.isBlank()) return null
        val simple = raw.toLongOrNull()
        if (simple != null) return simple
        var total = 0L
        var sign = 1L
        var num = 0L
        var hasDigit = false
        for (ch in raw) {
            when {
                ch.isDigit() -> {
                    num = num * 10 + (ch - '0')
                    hasDigit = true
                }
                ch == '+' || ch == '-' -> {
                    if (hasDigit) {
                        total += sign * num
                        num = 0L
                        hasDigit = false
                    }
                    sign = if (ch == '+') 1L else -1L
                }
            }
        }
        if (hasDigit) {
            total += sign * num
        }
        return total.takeIf { it > 0L }
    }

    private fun computeCanSave(s: TxEditUiState): Boolean {
        val amount = evalAmount(s.amountText) ?: 0L
        return when (s.type) {
            TransactionType.TRANSFER -> {
                amount > 0 && s.accountId != null && s.toAccountId != null && s.accountId != s.toAccountId
            }
            else -> amount > 0 && s.accountId != null
        }
    }
}
