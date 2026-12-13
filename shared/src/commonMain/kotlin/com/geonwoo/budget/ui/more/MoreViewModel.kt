package com.geonwoo.budget.ui.more

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import com.geonwoo.budget.data.datastore.AccentPalette
import com.geonwoo.budget.data.datastore.AppSettings
import com.geonwoo.budget.data.datastore.AppSettingsStore
import com.geonwoo.budget.data.datastore.ThemeMode
import com.geonwoo.budget.data.notification.NotificationCountProvider
import com.geonwoo.budget.data.repository.AccountRepository
import com.geonwoo.budget.data.repository.CategoryRepository
import com.geonwoo.budget.data.repository.RecurringRepository
import com.geonwoo.budget.domain.state.LedgerScopeSelection
import kotlinx.coroutines.flow.combine
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer

@Immutable
data class MoreSummaryUi(
    val settings: AppSettings = AppSettings(null, null, false, false, ThemeMode.SYSTEM, AccentPalette.BLUE),
    val pendingNotificationCount: Int = 0,
    val netWorth: Long = 0L,
    val accountCount: Int = 0,
    val categoryCount: Int = 0,
    val recurringCount: Int = 0,
)

sealed interface MoreAction {
    data class SetLivingTabEnabled(val enabled: Boolean) : MoreAction
}
sealed interface MoreEvent

class MoreViewModel(
    private val settingsStore: AppSettingsStore,
    private val ledgerScopeSelection: LedgerScopeSelection,
    private val notificationCountProvider: NotificationCountProvider,
    private val accountRepo: AccountRepository,
    private val categoryRepo: CategoryRepository,
    private val recurringRepo: RecurringRepository,
) : ViewModel(), OrbitContainerHost<MoreSummaryUi, MoreSummaryUi, MoreEvent> {

    override val container = orbitContainer<MoreSummaryUi, MoreEvent>(MoreSummaryUi()) {
        repeatOnSubscription {
            combine(
                settingsStore.flow,
                notificationCountProvider.observeCount(),
                accountRepo.observeWithBalances(),
                categoryRepo.observeAll(),
                recurringRepo.observeAll(),
            ) { settings, pendingCount, accounts, categories, rules ->
                val activeAccounts = accounts.filterNot { it.account.isArchived }
                MoreSummaryUi(
                    settings = settings,
                    pendingNotificationCount = pendingCount,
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

    fun onAction(action: MoreAction) {
        when (action) {
            is MoreAction.SetLivingTabEnabled -> intent {
                settingsStore.setLivingTabEnabled(action.enabled)
                ledgerScopeSelection.setLivingTabEnabled(action.enabled)
            }
        }
    }
}
