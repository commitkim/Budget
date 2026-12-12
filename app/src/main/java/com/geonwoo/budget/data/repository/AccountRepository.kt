package com.geonwoo.budget.data.repository

import com.geonwoo.budget.data.local.dao.AccountDao
import com.geonwoo.budget.data.local.entity.AccountEntity
import com.geonwoo.budget.domain.model.Account
import com.geonwoo.budget.domain.model.AccountType
import com.geonwoo.budget.domain.model.LedgerScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class AccountWithBalance(
    val account: Account,
    val balance: Long
)

@Singleton
class AccountRepository @Inject constructor(
    private val dao: AccountDao
) {
    fun observeActive(): Flow<List<Account>> =
        dao.observeActive().map { list -> list.map { it.toDomain() } }

    fun observeWithBalances(): Flow<List<AccountWithBalance>> =
        combine(dao.observeAll(), dao.observeBalances()) { accs, bals ->
            val map = bals.associateBy { it.id }
            accs.map { entity ->
                val domain = entity.toDomain()
                val balance = map[entity.id]?.balance ?: entity.initialBalance
                AccountWithBalance(domain, balance)
            }
        }

    suspend fun findById(id: Long): Account? = dao.findById(id)?.toDomain()

    suspend fun add(
        name: String,
        type: AccountType,
        initialBalance: Long,
        colorArgb: Int,
        iconKey: String,
        ledgerScope: LedgerScope = LedgerScope.ALLOWANCE,
        billingDay: Int? = null,
        monthlyTarget: Long? = null,
        linkedAccountId: Long? = null
    ): Long {
        val nextOrder = (dao.maxSortOrder() ?: -1) + 1
        return dao.insert(
            AccountEntity(
                id = 0L,
                name = name,
                type = type,
                initialBalance = initialBalance,
                colorArgb = colorArgb,
                iconKey = iconKey,
                sortOrder = nextOrder,
                isArchived = false,
                ledgerScope = ledgerScope,
                billingDay = billingDay,
                monthlyTarget = monthlyTarget,
                linkedAccountId = linkedAccountId
            )
        )
    }

    suspend fun update(account: Account) {
        dao.update(account.toEntity())
    }

    suspend fun delete(id: Long) {
        dao.delete(id)
    }

    suspend fun swapOrder(first: Account, second: Account) {
        dao.update(first.copy(sortOrder = second.sortOrder).toEntity())
        dao.update(second.copy(sortOrder = first.sortOrder).toEntity())
    }

    suspend fun updateOrder(ordered: List<Account>) {
        ordered.forEachIndexed { index, account ->
            if (account.sortOrder != index) {
                dao.update(account.copy(sortOrder = index).toEntity())
            }
        }
    }
}

private fun AccountEntity.toDomain(): Account = Account(
    id = id,
    name = name,
    type = type,
    initialBalance = initialBalance,
    colorArgb = colorArgb,
    iconKey = iconKey,
    sortOrder = sortOrder,
    isArchived = isArchived,
    ledgerScope = ledgerScope,
    billingDay = billingDay,
    monthlyTarget = monthlyTarget,
    linkedAccountId = linkedAccountId
)

private fun Account.toEntity(): AccountEntity = AccountEntity(
    id = id,
    name = name,
    type = type,
    initialBalance = initialBalance,
    colorArgb = colorArgb,
    iconKey = iconKey,
    sortOrder = sortOrder,
    isArchived = isArchived,
    ledgerScope = ledgerScope,
    billingDay = billingDay,
    monthlyTarget = monthlyTarget,
    linkedAccountId = linkedAccountId
)
