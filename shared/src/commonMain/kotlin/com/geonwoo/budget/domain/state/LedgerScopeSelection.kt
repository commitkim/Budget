package com.geonwoo.budget.domain.state

import budget.shared.generated.resources.Res
import budget.shared.generated.resources.scope_all
import budget.shared.generated.resources.scope_allowance
import budget.shared.generated.resources.scope_living
import com.geonwoo.budget.domain.model.LedgerScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.jetbrains.compose.resources.StringResource

enum class LedgerFilter(val label: String, val labelRes: StringResource) {
    ALLOWANCE("용돈", Res.string.scope_allowance),
    LIVING("생활비", Res.string.scope_living),
    ALL("전체", Res.string.scope_all);

    fun matches(scope: LedgerScope): Boolean = when (this) {
        ALL -> true
        ALLOWANCE -> scope == LedgerScope.ALLOWANCE
        LIVING -> scope == LedgerScope.LIVING
    }

    fun toScopeOrDefault(): LedgerScope = when (this) {
        LIVING -> LedgerScope.LIVING
        else -> LedgerScope.ALLOWANCE
    }
}

class LedgerScopeSelection {
    private val _flow = MutableStateFlow(LedgerFilter.ALLOWANCE)
    val flow: StateFlow<LedgerFilter> = _flow.asStateFlow()

    private val _livingTabEnabled = MutableStateFlow(false)
    val livingTabEnabled: StateFlow<Boolean> = _livingTabEnabled.asStateFlow()

    fun set(filter: LedgerFilter) {
        _flow.value = filter
    }

    fun setLivingTabEnabled(enabled: Boolean) {
        _livingTabEnabled.value = enabled
        if (!enabled && _flow.value == LedgerFilter.LIVING) {
            _flow.value = LedgerFilter.ALLOWANCE
        }
    }
}
