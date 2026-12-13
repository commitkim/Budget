package com.geonwoo.budget.data.mapper

import com.geonwoo.budget.data.local.dao.TransactionWithCategory
import com.geonwoo.budget.data.local.entity.AccountEntity
import com.geonwoo.budget.data.local.entity.CategoryEntity
import com.geonwoo.budget.data.local.entity.TransactionEntity
import com.geonwoo.budget.domain.model.Account
import com.geonwoo.budget.domain.model.Category
import com.geonwoo.budget.domain.model.Transaction

data class TransactionWithCategoryDomain(
    val transaction: Transaction,
    val category: Category?,
    val account: Account?,
    val toAccount: Account?
)

fun CategoryEntity.toDomain(): Category = Category(
    id = id,
    name = name,
    type = type,
    colorArgb = colorArgb,
    iconKey = iconKey,
    sortOrder = sortOrder,
    isDefault = isDefault
)

fun Category.toEntity(): CategoryEntity = CategoryEntity(
    id = id,
    name = name,
    type = type,
    colorArgb = colorArgb,
    iconKey = iconKey,
    sortOrder = sortOrder,
    isDefault = isDefault
)

fun AccountEntity.toDomain(): Account = Account(
    id = id,
    name = name,
    type = type,
    initialBalance = initialBalance,
    colorArgb = colorArgb,
    iconKey = iconKey,
    sortOrder = sortOrder,
    isArchived = isArchived
)

fun Account.toEntity(): AccountEntity = AccountEntity(
    id = id,
    name = name,
    type = type,
    initialBalance = initialBalance,
    colorArgb = colorArgb,
    iconKey = iconKey,
    sortOrder = sortOrder,
    isArchived = isArchived
)

fun TransactionEntity.toDomain(): Transaction = Transaction(
    id = id,
    type = type,
    amount = amount,
    categoryId = categoryId,
    accountId = accountId,
    toAccountId = toAccountId,
    transferGroupId = transferGroupId,
    date = date,
    time = time,
    memo = memo,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Transaction.toEntity(): TransactionEntity = TransactionEntity(
    id = id,
    type = type,
    amount = amount,
    categoryId = categoryId,
    accountId = accountId,
    toAccountId = toAccountId,
    transferGroupId = transferGroupId,
    date = date,
    time = time,
    memo = memo,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun TransactionWithCategory.toDomain(): TransactionWithCategoryDomain = TransactionWithCategoryDomain(
    transaction = transaction.toDomain(),
    category = category?.toDomain(),
    account = account?.toDomain(),
    toAccount = toAccount?.toDomain()
)
