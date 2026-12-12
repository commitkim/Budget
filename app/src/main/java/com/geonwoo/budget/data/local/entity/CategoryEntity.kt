package com.geonwoo.budget.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.geonwoo.budget.domain.model.TransactionType

@Entity(
    tableName = "categories",
    indices = [
        Index(value = ["type"]),
        Index(value = ["sortOrder"])
    ]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val type: TransactionType,
    val colorArgb: Int,
    val iconKey: String,
    val sortOrder: Int,
    val isDefault: Boolean
)
