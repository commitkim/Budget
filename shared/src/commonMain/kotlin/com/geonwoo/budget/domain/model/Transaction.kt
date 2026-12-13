package com.geonwoo.budget.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

data class Transaction(
    val id: Long,
    val type: TransactionType,
    val amount: Long,
    val categoryId: Long?,
    val accountId: Long?,
    val toAccountId: Long?,
    val transferGroupId: String?,
    val date: LocalDate,
    val time: LocalTime?,
    val memo: String,
    val createdAt: Long,
    val updatedAt: Long
)
