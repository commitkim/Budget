package com.geonwoo.budget.domain.usecase

import com.geonwoo.budget.data.repository.RecurringRepository
import com.geonwoo.budget.data.repository.TransactionRepository
import com.geonwoo.budget.domain.model.RecurringRule
import com.geonwoo.budget.domain.model.Transaction
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.util.nowEpochMillis
import com.geonwoo.budget.util.todayNow
import kotlinx.datetime.LocalDate

class ApplyRecurringUseCase(
    private val recurringRepo: RecurringRepository,
    private val txRepo: TransactionRepository
) {
    suspend operator fun invoke(today: LocalDate = todayNow()): Int {
        var inserted = 0
        val due = recurringRepo.findDue(today)
        for (rule in due) {
            var current = rule
            val end = rule.endDate
            var safety = 0
            while (
                current.isActive &&
                current.nextDueDate <= today &&
                (end == null || current.nextDueDate <= end) &&
                safety < 120
            ) {
                addTransactionFromRule(current)
                inserted++
                safety++
                val next = recurringRepo.nextDueDate(current)
                val stillActive = end == null || next <= end
                current = current.copy(nextDueDate = next, isActive = stillActive)
            }
            recurringRepo.update(current)
        }
        return inserted
    }

    private suspend fun addTransactionFromRule(rule: RecurringRule) {
        if (rule.type == TransactionType.TRANSFER) {
            val from = rule.accountId ?: return
            val to = rule.toAccountId ?: return
            txRepo.addTransfer(
                amount = rule.amount,
                fromAccountId = from,
                toAccountId = to,
                date = rule.nextDueDate,
                memo = rule.memo
            )
        } else {
            val now = nowEpochMillis()
            txRepo.add(
                Transaction(
                    id = 0L,
                    type = rule.type,
                    amount = rule.amount,
                    categoryId = rule.categoryId,
                    accountId = rule.accountId,
                    toAccountId = null,
                    transferGroupId = null,
                    date = rule.nextDueDate,
                    time = null,
                    memo = rule.memo,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
    }
}
