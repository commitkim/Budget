package com.geonwoo.budget.domain.state

import androidx.annotation.StringRes
import com.geonwoo.budget.R
import com.geonwoo.budget.domain.model.LedgerScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class LedgerFilter(val label: String, @StringRes val labelRes: Int) {
    ALLOWANCE("용돈", R.string.scope_allowance),
    LIVING("생활비", R.string.scope_living),
    ALL("전체", R.string.scope_all);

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

@Singleton
class LedgerScopeSelection @Inject constructor() {
    private val _flow = MutableStateFlow(LedgerFilter.ALLOWANCE)
    val flow: StateFlow<LedgerFilter> = _flow.asStateFlow()

    fun set(filter: LedgerFilter) {
        _flow.value = filter
    }
}
