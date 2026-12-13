package com.geonwoo.budget.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.geonwoo.budget.domain.model.AccountType
import com.geonwoo.budget.domain.model.LedgerScope

@Entity(
    tableName = "accounts",
    indices = [
        Index(value = ["sortOrder"])
    ]
)
data class AccountEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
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
