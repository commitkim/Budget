package com.geonwoo.budget.ui.recurring

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.rec_msg_check_transfer_accounts
import budget.shared.generated.resources.rec_msg_enter_amount
import com.geonwoo.budget.data.repository.AccountRepository
import com.geonwoo.budget.ui.util.UiText
import com.geonwoo.budget.data.repository.CategoryRepository
import com.geonwoo.budget.data.repository.RecurringRepository
import com.geonwoo.budget.domain.model.Account
import com.geonwoo.budget.domain.model.Category
import com.geonwoo.budget.domain.model.Frequency
import com.geonwoo.budget.domain.model.RecurringRule
import com.geonwoo.budget.domain.model.TransactionType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import com.geonwoo.budget.util.todayNow
import kotlinx.datetime.LocalDate

@Immutable
data class RecurringEditUiState(
    val editingId: Long? = null,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountText: String = "",
    val memo: String = "",
    val categoryId: Long? = null,
    val accountId: Long? = null,
    val toAccountId: Long? = null,
    val frequency: Frequency = Frequency.MONTHLY,
    val intervalCount: Int = 1,
    val dayOfMonthOrWeek: Int? = todayNow().dayOfMonth,
    val startDate: LocalDate = todayNow(),
    val endDate: LocalDate? = null,
    val isActive: Boolean = true,
    val canDelete: Boolean = false,
    val categories: List<Category> = emptyList(),
    val accounts: List<Account> = emptyList(),
)

sealed interface RecurringEditAction {
    data class SetType(val type: TransactionType) : RecurringEditAction
    data class SetAmount(val value: String) : RecurringEditAction
    data class SetMemo(val value: String) : RecurringEditAction
    data class SetCategory(val id: Long?) : RecurringEditAction
    data class SetAccount(val id: Long) : RecurringEditAction
    data class SetToAccount(val id: Long) : RecurringEditAction
    data class SetFrequency(val frequency: Frequency) : RecurringEditAction
    data class SetInterval(val interval: Int) : RecurringEditAction
    data class SetDay(val day: Int?) : RecurringEditAction
    data class SetStartDate(val date: LocalDate) : RecurringEditAction
    data class SetEndDate(val date: LocalDate?) : RecurringEditAction
    data class SetActive(val active: Boolean) : RecurringEditAction
    data object Save : RecurringEditAction
    data object Delete : RecurringEditAction
}

sealed interface RecurringEditEvent {
    data object Done : RecurringEditEvent
    data class Message(val text: UiText) : RecurringEditEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class RecurringEditViewModel(
    savedState: SavedStateHandle,
    private val repo: RecurringRepository,
    private val categoryRepo: CategoryRepository,
    private val accountRepo: AccountRepository,
) : ViewModel(), OrbitContainerHost<RecurringEditUiState, RecurringEditUiState, RecurringEditEvent> {

    private val idArg: Long? = savedState.get<String>("id")?.toLongOrNull()
    private val typeFlow = MutableStateFlow(TransactionType.EXPENSE)

    override val container = orbitContainer<RecurringEditUiState, RecurringEditEvent>(
        RecurringEditUiState(
            editingId = idArg,
            canDelete = idArg != null,
        )
    ) {
        if (idArg != null) {
            val r = repo.findById(idArg)
            if (r != null) {
                typeFlow.value = r.type
                reduce {
                    state.copy(
                        editingId = r.id,
                        type = r.type,
                        amountText = r.amount.toString(),
                        memo = r.memo,
                        categoryId = r.categoryId,
                        accountId = r.accountId,
                        toAccountId = r.toAccountId,
                        frequency = r.frequency,
                        intervalCount = r.intervalCount,
                        dayOfMonthOrWeek = r.dayOfMonthOrWeek,
                        startDate = r.startDate,
                        endDate = r.endDate,
                        isActive = r.isActive,
                        canDelete = true,
                    )
                }
            }
        }
        repeatOnSubscription {
            val categoriesFlow = typeFlow.flatMapLatest { type ->
                if (type == TransactionType.TRANSFER) flowOf(emptyList())
                else categoryRepo.observeByType(type)
            }
            combine(categoriesFlow, accountRepo.observeActive()) { cats, accs ->
                cats to accs
            }.collect { (cats, accs) ->
                reduce { state.copy(categories = cats, accounts = accs) }
            }
        }
    }

    fun onAction(action: RecurringEditAction) = intent {
        when (action) {
            is RecurringEditAction.SetType -> {
                typeFlow.value = action.type
                reduce { state.copy(type = action.type) }
            }
            is RecurringEditAction.SetAmount -> {
                val cleaned = action.value.filter { it.isDigit() }
                reduce { state.copy(amountText = cleaned) }
            }
            is RecurringEditAction.SetMemo -> reduce { state.copy(memo = action.value) }
            is RecurringEditAction.SetCategory -> reduce { state.copy(categoryId = action.id) }
            is RecurringEditAction.SetAccount -> reduce { state.copy(accountId = action.id) }
            is RecurringEditAction.SetToAccount -> reduce { state.copy(toAccountId = action.id) }
            is RecurringEditAction.SetFrequency -> reduce { state.copy(frequency = action.frequency) }
            is RecurringEditAction.SetInterval -> reduce { state.copy(intervalCount = action.interval.coerceAtLeast(1)) }
            is RecurringEditAction.SetDay -> reduce { state.copy(dayOfMonthOrWeek = action.day) }
            is RecurringEditAction.SetStartDate -> reduce { state.copy(startDate = action.date) }
            is RecurringEditAction.SetEndDate -> reduce { state.copy(endDate = action.date) }
            is RecurringEditAction.SetActive -> reduce { state.copy(isActive = action.active) }
            RecurringEditAction.Save -> save()
            RecurringEditAction.Delete -> {
                val id = state.editingId ?: return@intent
                repo.delete(id)
                postSideEffect(RecurringEditEvent.Done)
            }
        }
    }

    private suspend fun org.orbitmvi.orbit.syntax.Syntax<RecurringEditUiState, RecurringEditEvent>.save() {
        val s = state
        val amount = s.amountText.toLongOrNull() ?: 0L
        if (amount <= 0L) {
            postSideEffect(RecurringEditEvent.Message(UiText.Res(Res.string.rec_msg_enter_amount)))
            return
        }
        if (s.type == TransactionType.TRANSFER &&
            (s.accountId == null || s.toAccountId == null || s.accountId == s.toAccountId)
        ) {
            postSideEffect(RecurringEditEvent.Message(UiText.Res(Res.string.rec_msg_check_transfer_accounts)))
            return
        }
        val rule = RecurringRule(
            id = s.editingId ?: 0L,
            type = s.type,
            amount = amount,
            categoryId = if (s.type == TransactionType.TRANSFER) null else s.categoryId,
            accountId = s.accountId,
            toAccountId = if (s.type == TransactionType.TRANSFER) s.toAccountId else null,
            memo = s.memo.trim(),
            frequency = s.frequency,
            intervalCount = s.intervalCount,
            dayOfMonthOrWeek = s.dayOfMonthOrWeek,
            startDate = s.startDate,
            endDate = s.endDate,
            nextDueDate = s.startDate,
            isActive = s.isActive,
        )
        repo.upsert(rule)
        postSideEffect(RecurringEditEvent.Done)
    }
}
