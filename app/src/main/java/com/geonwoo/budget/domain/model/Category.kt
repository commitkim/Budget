package com.geonwoo.budget.domain.model

data class Category(
    val id: Long,
    val name: String,
    val type: TransactionType,
    val colorArgb: Int,
    val iconKey: String,
    val sortOrder: Int,
    val isDefault: Boolean
)
