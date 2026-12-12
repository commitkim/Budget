package com.geonwoo.budget.domain.state

import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class MonthSelection @Inject constructor() {
    private val _flow = MutableStateFlow(YearMonth.now())
    val flow: StateFlow<YearMonth> = _flow.asStateFlow()

    fun set(ym: YearMonth) {
        if (_flow.value != ym) {
            _flow.value = ym
        }
    }

    fun prev() {
        set(_flow.value.minusMonths(1L))
    }

    fun next() {
        set(_flow.value.plusMonths(1L))
    }
}
