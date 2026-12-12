package com.geonwoo.budget.domain.model

enum class AccountType {
    CASH,
    CARD,
    BANK,
    SAVINGS,
    INVESTMENT,
    OTHER
}

data class Account(
    val id: Long,
    val name: String,
    val type: AccountType,
    val initialBalance: Long,
    val colorArgb: Int,
    val iconKey: String,
    val sortOrder: Int,
    val isArchived: Boolean,
    val ledgerScope: LedgerScope = LedgerScope.ALLOWANCE,
    val billingDay: Int? = null,
    val monthlyTarget: Long? = null,
    val linkedAccountId: Long? = null
)
