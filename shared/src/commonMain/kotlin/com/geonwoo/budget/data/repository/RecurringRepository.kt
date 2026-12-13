package com.geonwoo.budget.data.repository

import com.geonwoo.budget.data.local.dao.RecurringRuleDao
import com.geonwoo.budget.data.local.entity.RecurringRuleEntity
import com.geonwoo.budget.domain.model.Frequency
import com.geonwoo.budget.domain.model.RecurringRule
import com.geonwoo.budget.util.YearMonth
import com.geonwoo.budget.util.plusDays
import com.geonwoo.budget.util.plusMonths
import com.geonwoo.budget.util.plusWeeks
import com.geonwoo.budget.util.plusYears
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

class RecurringRepository(
    private val dao: RecurringRuleDao
) {
    fun observeAll(): Flow<List<RecurringRule>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun findById(id: Long): RecurringRule? = dao.findById(id)?.toDomain()

    suspend fun upsert(rule: RecurringRule): Long {
        val entity = rule.toEntity()
        return if (rule.id == 0L) {
            dao.insert(entity)
        } else {
            dao.update(entity)
            rule.id
        }
    }

    suspend fun delete(id: Long) {
        dao.delete(id)
    }

    suspend fun findDue(until: LocalDate): List<RecurringRule> =
        dao.findDue(until).map { it.toDomain() }

    suspend fun update(rule: RecurringRule) {
        dao.update(rule.toEntity())
    }

    fun nextDueDate(rule: RecurringRule, after: LocalDate = rule.nextDueDate): LocalDate {
        val n = rule.intervalCount.coerceAtLeast(1)
        return when (rule.frequency) {
            Frequency.DAILY -> after.plusDays(n)
            Frequency.WEEKLY -> after.plusWeeks(n)
            Frequency.MONTHLY -> {
                val candidate = after.plusMonths(n)
                val maxDay = YearMonth.from(candidate).lengthOfMonth()
                val day = rule.dayOfMonthOrWeek?.coerceIn(1, maxDay)
                if (day != null) LocalDate(candidate.year, candidate.monthNumber, day) else candidate
            }
            Frequency.YEARLY -> after.plusYears(n)
        }
    }
}

private fun RecurringRuleEntity.toDomain(): RecurringRule = RecurringRule(
    id = id,
    type = type,
    amount = amount,
    categoryId = categoryId,
    accountId = accountId,
    toAccountId = toAccountId,
    memo = memo,
    frequency = frequency,
    intervalCount = intervalCount,
    dayOfMonthOrWeek = dayOfMonthOrWeek,
    startDate = startDate,
    endDate = endDate,
    nextDueDate = nextDueDate,
    isActive = isActive
)

private fun RecurringRule.toEntity(): RecurringRuleEntity = RecurringRuleEntity(
    id = id,
    type = type,
    amount = amount,
    categoryId = categoryId,
    accountId = accountId,
    toAccountId = toAccountId,
    memo = memo,
    frequency = frequency,
    intervalCount = intervalCount,
    dayOfMonthOrWeek = dayOfMonthOrWeek,
    startDate = startDate,
    endDate = endDate,
    nextDueDate = nextDueDate,
    isActive = isActive
)
