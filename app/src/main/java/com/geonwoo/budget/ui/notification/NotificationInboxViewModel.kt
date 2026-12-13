package com.geonwoo.budget.ui.notification

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.notif_msg_no_account
import budget.shared.generated.resources.notif_msg_recorded
import com.geonwoo.budget.data.datastore.AppSettingsStore
import com.geonwoo.budget.ui.util.UiText
import com.geonwoo.budget.data.notification.PaymentNotificationListenerService
import com.geonwoo.budget.data.notification.PendingNotificationStore
import com.geonwoo.budget.data.notification.PendingNotificationTx
import com.geonwoo.budget.data.repository.AccountRepository
import com.geonwoo.budget.data.repository.CategoryRepository
import com.geonwoo.budget.data.repository.TransactionRepository
import com.geonwoo.budget.domain.model.Transaction
import com.geonwoo.budget.domain.model.TransactionType
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import javax.inject.Inject

@Immutable
data class NotificationInboxState(
    val items: List<PendingNotificationTx> = emptyList(),
    val isListenerEnabled: Boolean = false,
)

sealed interface NotificationInboxAction {
    data object RefreshPermission : NotificationInboxAction
    data class Register(val item: PendingNotificationTx) : NotificationInboxAction
    data class Dismiss(val id: String) : NotificationInboxAction
    data object ClearAll : NotificationInboxAction
}

sealed interface NotificationInboxEvent {
    data class ShowMessage(val message: UiText) : NotificationInboxEvent
}

@HiltViewModel
class NotificationInboxViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val store: PendingNotificationStore,
    private val txRepo: TransactionRepository,
    private val accountRepo: AccountRepository,
    private val categoryRepo: CategoryRepository,
    private val settingsStore: AppSettingsStore,
) : ViewModel(), OrbitContainerHost<NotificationInboxState, NotificationInboxState, NotificationInboxEvent> {

    override val container = orbitContainer<NotificationInboxState, NotificationInboxEvent>(
        NotificationInboxState(isListenerEnabled = checkListenerEnabled())
    ) {
        repeatOnSubscription {
            store.items.collect { list ->
                reduce { state.copy(items = list) }
            }
        }
    }

    fun onAction(action: NotificationInboxAction) = intent {
        when (action) {
            NotificationInboxAction.RefreshPermission -> {
                reduce { state.copy(isListenerEnabled = checkListenerEnabled()) }
            }
            is NotificationInboxAction.Register -> register(action.item)
            is NotificationInboxAction.Dismiss -> store.remove(action.id)
            NotificationInboxAction.ClearAll -> store.clear()
        }
    }

    private fun checkListenerEnabled(): Boolean {
        val flat = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        val cn = ComponentName(context, PaymentNotificationListenerService::class.java)
        return flat.split(':').any { ComponentName.unflattenFromString(it) == cn }
    }

    private suspend fun org.orbitmvi.orbit.syntax.Syntax<NotificationInboxState, NotificationInboxEvent>.register(
        item: PendingNotificationTx
    ) {
        val activeAccounts = accountRepo.observeActive().first()
        val s = settingsStore.flow.first()
        val matchedAccount = activeAccounts.firstOrNull { acc ->
            item.appLabel.contains(acc.name, ignoreCase = true) ||
                acc.name.contains(item.appLabel, ignoreCase = true)
        }
        val accountId = matchedAccount?.id ?: when (item.type) {
            TransactionType.EXPENSE -> {
                val cand = if (s.useLastUsedDefaults) s.lastExpenseAccountId ?: s.defaultExpenseAccountId else s.defaultExpenseAccountId
                cand?.takeIf { id -> activeAccounts.any { it.id == id } } ?: activeAccounts.firstOrNull()?.id
            }
            TransactionType.INCOME -> {
                val cand = if (s.useLastUsedDefaults) s.lastIncomeAccountId ?: s.defaultIncomeAccountId else s.defaultIncomeAccountId
                cand?.takeIf { id -> activeAccounts.any { it.id == id } } ?: activeAccounts.firstOrNull()?.id
            }
            TransactionType.TRANSFER -> activeAccounts.firstOrNull()?.id
        }
        if (accountId == null) {
            postSideEffect(NotificationInboxEvent.ShowMessage(UiText.Res(Res.string.notif_msg_no_account)))
            return
        }
        val typeCats = if (item.type == TransactionType.TRANSFER) {
            emptyList()
        } else {
            categoryRepo.observeByType(item.type).first()
        }
        val matchedCategoryId = matchCategoryId(item.rawText, typeCats.map { it.id to it.name })
        val date = Instant.fromEpochMilliseconds(item.receivedAt)
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .date
        val now = System.currentTimeMillis()
        txRepo.add(
            Transaction(
                id = 0L,
                type = item.type,
                amount = item.amount,
                categoryId = matchedCategoryId,
                accountId = accountId,
                toAccountId = null,
                transferGroupId = null,
                date = date,
                time = null,
                memo = item.memo,
                createdAt = now,
                updatedAt = now,
            )
        )
        store.remove(item.id)
        postSideEffect(NotificationInboxEvent.ShowMessage(UiText.Res(Res.string.notif_msg_recorded)))
    }

    private fun matchCategoryId(text: String, categories: List<Pair<Long, String>>): Long? {
        val rules = listOf(
            listOf("스타벅스", "투썸", "이디야", "메가커피", "컴포즈", "카페", "커피") to listOf("카페", "Cafe"),
            listOf("배달의민족", "배민", "요기요", "쿠팡이츠") to listOf("배달", "Delivery"),
            listOf("GS25", "CU", "세븐일레븐", "이마트", "홈플러스", "롯데마트", "다이소", "올리브영") to listOf("마트", "Groceries"),
            listOf("택시", "카카오T", "버스", "지하철", "티머니", "코레일", "SRT") to listOf("교통", "Transit"),
            listOf("주유", "GS칼텍스", "SK에너지", "현대오일뱅크", "하이패스") to listOf("차량", "Car"),
            listOf("넷플릭스", "유튜브", "스포티파이", "멜론", "티빙", "웨이브", "쿠팡와우", "구독") to listOf("구독", "Subscriptions"),
            listOf("병원", "약국", "의원", "치과", "한의원") to listOf("의료", "Health"),
            listOf("식당", "김밥", "국밥", "치킨", "피자", "버거", "맥도날드") to listOf("식비", "Food"),
        )
        for ((keywords, catHints) in rules) {
            if (keywords.any { text.contains(it, ignoreCase = true) }) {
                categories.firstOrNull { (_, name) ->
                    catHints.any { hint -> name.contains(hint, ignoreCase = true) }
                }?.let { return it.first }
            }
        }
        return categories.firstOrNull { (_, name) -> text.contains(name, ignoreCase = true) }?.first
    }
}
