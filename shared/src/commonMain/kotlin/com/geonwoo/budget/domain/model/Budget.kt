package com.geonwoo.budget.domain.model

data class Budget(
    val id: Long,
    val categoryId: Long?,
    val yearMonth: String,
    val amount: Long,
    val ledgerScope: LedgerScope = LedgerScope.ALLOWANCE
)
