package com.geonwoo.budget.domain.model

import kotlinx.datetime.LocalDate

enum class Frequency {
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY
}

data class RecurringRule(
    val id: Long,
    val type: TransactionType,
    val amount: Long,
    val categoryId: Long?,
    val accountId: Long?,
    val toAccountId: Long?,
    val memo: String,
    val frequency: Frequency,
    val intervalCount: Int,
    val dayOfMonthOrWeek: Int?,
    val startDate: LocalDate,
    val endDate: LocalDate?,
    val nextDueDate: LocalDate,
    val isActive: Boolean
)
