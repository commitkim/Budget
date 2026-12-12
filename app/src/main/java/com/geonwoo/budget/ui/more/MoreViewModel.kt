package com.geonwoo.budget.ui.more

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import com.geonwoo.budget.data.datastore.AccentPalette
import com.geonwoo.budget.data.datastore.AppSettings
import com.geonwoo.budget.data.datastore.AppSettingsStore
import com.geonwoo.budget.data.datastore.ThemeMode
import com.geonwoo.budget.data.notification.PendingNotificationStore
import com.geonwoo.budget.data.repository.AccountRepository
import com.geonwoo.budget.data.repository.CategoryRepository
import com.geonwoo.budget.data.repository.RecurringRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.combine
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import javax.inject.Inject

@Immutable
data class MoreSummaryUi(
    val settings: AppSettings = AppSettings(null, null, false, false, ThemeMode.SYSTEM, AccentPalette.BLUE),
    val pendingNotificationCount: Int = 0,
    val netWorth: Long = 0L,
    val accountCount: Int = 0,
    val categoryCount: Int = 0,
    val recurringCount: Int = 0,
)

sealed interface MoreAction
sealed interface MoreEvent

@HiltViewModel
class MoreViewModel @Inject constructor(
    private val settingsStore: AppSettingsStore,
    private val pendingNotificationStore: PendingNotificationStore,
    private val accountRepo: AccountRepository,
    private val categoryRepo: CategoryRepository,
    private val recurringRepo: RecurringRepository,
) : ViewModel(), OrbitContainerHost<MoreSummaryUi, MoreSummaryUi, MoreEvent> {

    override val container = orbitContainer<MoreSummaryUi, MoreEvent>(MoreSummaryUi()) {
        repeatOnSubscription {
            combine(
                settingsStore.flow,
                pendingNotificationStore.items,
                accountRepo.observeWithBalances(),
                categoryRepo.observeAll(),
                recurringRepo.observeAll(),
            ) { settings, pending, accounts, categories, rules ->
                val activeAccounts = accounts.filterNot { it.account.isArchived }
                MoreSummaryUi(
                    settings = settings,
                    pendingNotificationCount = pending.size,
                    netWorth = activeAccounts.sumOf { it.balance },
                    accountCount = activeAccounts.size,
                    categoryCount = categories.size,
                    recurringCount = rules.count { it.isActive },
                )
            }.collect { summary ->
                reduce { summary }
            }
        }
    }

    fun onAction(action: MoreAction) = Unit
}
