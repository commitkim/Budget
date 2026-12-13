package com.geonwoo.budget.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.geonwoo.budget.domain.model.Frequency
import com.geonwoo.budget.domain.model.TransactionType
import kotlinx.datetime.LocalDate

@Entity(
    tableName = "recurring_rules",
    indices = [
        Index(value = ["nextDueDate"]),
        Index(value = ["isActive"])
    ]
)
data class RecurringRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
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
