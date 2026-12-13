package com.geonwoo.budget.data.backup

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.backup_csv_header
import budget.shared.generated.resources.tx_expense
import budget.shared.generated.resources.tx_income
import budget.shared.generated.resources.tx_transfer
import com.geonwoo.budget.data.local.BudgetDatabase
import com.geonwoo.budget.data.local.entity.AccountEntity
import com.geonwoo.budget.data.local.entity.BudgetEntity
import com.geonwoo.budget.data.local.entity.CategoryEntity
import com.geonwoo.budget.data.local.entity.RecurringRuleEntity
import com.geonwoo.budget.data.local.entity.TransactionEntity
import com.geonwoo.budget.domain.model.AccountType
import com.geonwoo.budget.domain.model.CategoryNameLocalizer
import com.geonwoo.budget.domain.model.Frequency
import com.geonwoo.budget.domain.model.LedgerScope
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.util.WidgetUpdater
import com.geonwoo.budget.util.nowEpochMillis
import com.geonwoo.budget.util.localDateFromEpochDay
import com.geonwoo.budget.util.localTimeFromSecondOfDay
import com.geonwoo.budget.util.toEpochDayLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.getString

private const val SCHEMA_VERSION = 5

@Serializable
private data class BackupPayload(
    val schema: Int = SCHEMA_VERSION,
    val exportedAt: Long = 0L,
    val categories: List<BackupCategory> = emptyList(),
    val accounts: List<BackupAccount> = emptyList(),
    val transactions: List<BackupTransaction> = emptyList(),
    val budgets: List<BackupBudget> = emptyList(),
    val recurring_rules: List<BackupRecurringRule> = emptyList(),
)

@Serializable
private data class BackupCategory(
    val id: Long,
    val name: String,
    val type: String,
    val colorArgb: Int,
    val iconKey: String,
    val sortOrder: Int,
    val isDefault: Boolean,
)

@Serializable
private data class BackupAccount(
    val id: Long,
    val name: String,
    val type: String,
    val initialBalance: Long,
    val colorArgb: Int,
    val iconKey: String,
    val sortOrder: Int,
    val isArchived: Boolean,
    val ledgerScope: String = LedgerScope.ALLOWANCE.name,
    val billingDay: Int? = null,
    val monthlyTarget: Long? = null,
    val linkedAccountId: Long? = null,
)

@Serializable
private data class BackupTransaction(
    val id: Long,
    val type: String,
    val amount: Long,
    val categoryId: Long? = null,
    val accountId: Long? = null,
    val toAccountId: Long? = null,
    val transferGroupId: String? = null,
    val date: Long,
    val time: Int? = null,
    val memo: String = "",
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
private data class BackupBudget(
    val id: Long,
    val categoryId: Long? = null,
    val yearMonth: String,
    val amount: Long,
    val ledgerScope: String = LedgerScope.ALLOWANCE.name,
)

@Serializable
private data class BackupRecurringRule(
    val id: Long,
    val type: String,
    val amount: Long,
    val categoryId: Long? = null,
    val accountId: Long? = null,
    val toAccountId: Long? = null,
    val memo: String = "",
    val frequency: String,
    val intervalCount: Int,
    val dayOfMonthOrWeek: Int? = null,
    val startDate: Long,
    val endDate: Long? = null,
    val nextDueDate: Long,
    val isActive: Boolean,
)

@OptIn(ExperimentalSerializationApi::class)
private val backupJson = Json {
    prettyPrint = true
    encodeDefaults = true
    explicitNulls = false
    ignoreUnknownKeys = true
}

class BackupRepository(
    private val db: BudgetDatabase,
    private val widgetUpdater: WidgetUpdater = WidgetUpdater.NoOp,
) {
    suspend fun exportJsonString(): Result<Pair<String, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val categories = db.categoryDao().observeAll().first()
            val accounts = db.accountDao().observeAll().first()
            val transactions = db.transactionDao()
                .observeBetween(LocalDate(-99999, 1, 1), LocalDate(99999, 12, 31))
                .first()
                .map { it.transaction }
            val budgets = db.budgetDao().observeAll().first()
            val rules = db.recurringRuleDao().observeAll().first()

            val payload = BackupPayload(
                schema = SCHEMA_VERSION,
                exportedAt = nowEpochMillis(),
                categories = categories.map { it.toBackup() },
                accounts = accounts.map { it.toBackup() },
                transactions = transactions.map { it.toBackup() },
                budgets = budgets.map { it.toBackup() },
                recurring_rules = rules.map { it.toBackup() },
            )
            backupJson.encodeToString(BackupPayload.serializer(), payload) to transactions.size
        }
    }

    suspend fun importJsonString(text: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = backupJson.decodeFromString(BackupPayload.serializer(), text)
            val categories = payload.categories.map { it.toEntity() }
            val accounts = payload.accounts.map { it.toEntity() }
            val transactions = payload.transactions.map { it.toEntity() }
            val budgets = payload.budgets.map { it.toEntity() }
            val rules = payload.recurring_rules.map { it.toEntity() }

            db.useWriterConnection { transactor ->
                transactor.immediateTransaction {
                    db.transactionDao().deleteAll()
                    db.budgetDao().deleteAll()
                    db.recurringRuleDao().deleteAll()
                    db.accountDao().deleteAll()
                    db.categoryDao().deleteAll()

                    if (categories.isNotEmpty()) db.categoryDao().insertAll(categories)
                    if (accounts.isNotEmpty()) db.accountDao().insertAll(accounts)
                    if (transactions.isNotEmpty()) db.transactionDao().insertAll(transactions)
                    val budgetDao = db.budgetDao()
                    for (b in budgets) budgetDao.insert(b)
                    val ruleDao = db.recurringRuleDao()
                    for (r in rules) ruleDao.insert(r)
                }
            }
            widgetUpdater.requestUpdate()
            transactions.size
        }
    }

    suspend fun exportCsvString(): Result<Pair<String, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val categories = db.categoryDao().observeAll().first().associateBy { it.id }
            val accounts = db.accountDao().observeAll().first().associateBy { it.id }
            val transactions = db.transactionDao()
                .observeBetween(LocalDate(-99999, 1, 1), LocalDate(99999, 12, 31))
                .first()
                .map { it.transaction }
                .sortedByDescending { it.date }

            val header = getString(Res.string.backup_csv_header)
            val expenseLabel = getString(Res.string.tx_expense)
            val incomeLabel = getString(Res.string.tx_income)
            val transferLabel = getString(Res.string.tx_transfer)

            val sb = StringBuilder()
            sb.append('\uFEFF')
            sb.appendLine(header)
            for (t in transactions) {
                val typeLabel = when (t.type) {
                    TransactionType.EXPENSE -> expenseLabel
                    TransactionType.INCOME -> incomeLabel
                    TransactionType.TRANSFER -> transferLabel
                }
                val catName = t.categoryId?.let { categories[it]?.name }?.let { CategoryNameLocalizer.resolve(it) } ?: ""
                val accName = t.accountId?.let { accounts[it]?.name } ?: ""
                val toAccName = t.toAccountId?.let { accounts[it]?.name } ?: ""
                sb.append(t.date.toString()).append(',')
                    .append(typeLabel).append(',')
                    .append(csvEscape(catName)).append(',')
                    .append(csvEscape(accName)).append(',')
                    .append(csvEscape(toAccName)).append(',')
                    .append(t.amount).append(',')
                    .append(csvEscape(t.memo))
                    .appendLine()
            }
            sb.toString() to transactions.size
        }
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\r\n", " ").replace("\n", " ")
        return if (clean.contains(',') || clean.contains('"')) {
            "\"" + clean.replace("\"", "\"\"") + "\""
        } else {
            clean
        }
    }

    private fun CategoryEntity.toBackup() = BackupCategory(
        id = id,
        name = name,
        type = type.name,
        colorArgb = colorArgb,
        iconKey = iconKey,
        sortOrder = sortOrder,
        isDefault = isDefault,
    )

    private fun AccountEntity.toBackup() = BackupAccount(
        id = id,
        name = name,
        type = type.name,
        initialBalance = initialBalance,
        colorArgb = colorArgb,
        iconKey = iconKey,
        sortOrder = sortOrder,
        isArchived = isArchived,
        ledgerScope = ledgerScope.name,
        billingDay = billingDay,
        monthlyTarget = monthlyTarget,
        linkedAccountId = linkedAccountId,
    )

    private fun TransactionEntity.toBackup() = BackupTransaction(
        id = id,
        type = type.name,
        amount = amount,
        categoryId = categoryId,
        accountId = accountId,
        toAccountId = toAccountId,
        transferGroupId = transferGroupId,
        date = date.toEpochDayLong(),
        time = time?.toSecondOfDay(),
        memo = memo,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    private fun BudgetEntity.toBackup() = BackupBudget(
        id = id,
        categoryId = categoryId,
        yearMonth = yearMonth,
        amount = amount,
        ledgerScope = ledgerScope.name,
    )

    private fun RecurringRuleEntity.toBackup() = BackupRecurringRule(
        id = id,
        type = type.name,
        amount = amount,
        categoryId = categoryId,
        accountId = accountId,
        toAccountId = toAccountId,
        memo = memo,
        frequency = frequency.name,
        intervalCount = intervalCount,
        dayOfMonthOrWeek = dayOfMonthOrWeek,
        startDate = startDate.toEpochDayLong(),
        endDate = endDate?.toEpochDayLong(),
        nextDueDate = nextDueDate.toEpochDayLong(),
        isActive = isActive,
    )

    private fun BackupCategory.toEntity() = CategoryEntity(
        id = id,
        name = name,
        type = TransactionType.valueOf(type),
        colorArgb = colorArgb,
        iconKey = iconKey,
        sortOrder = sortOrder,
        isDefault = isDefault,
    )

    private fun BackupAccount.toEntity() = AccountEntity(
        id = id,
        name = name,
        type = AccountType.valueOf(type),
        initialBalance = initialBalance,
        colorArgb = colorArgb,
        iconKey = iconKey,
        sortOrder = sortOrder,
        isArchived = isArchived,
        ledgerScope = runCatching { LedgerScope.valueOf(ledgerScope) }.getOrDefault(LedgerScope.ALLOWANCE),
        billingDay = billingDay,
        monthlyTarget = monthlyTarget,
        linkedAccountId = linkedAccountId,
    )

    private fun BackupTransaction.toEntity() = TransactionEntity(
        id = id,
        type = TransactionType.valueOf(type),
        amount = amount,
        categoryId = categoryId,
        accountId = accountId,
        toAccountId = toAccountId,
        transferGroupId = transferGroupId?.ifEmpty { null },
        date = localDateFromEpochDay(date),
        time = time?.let { localTimeFromSecondOfDay(it) },
        memo = memo,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    private fun BackupBudget.toEntity() = BudgetEntity(
        id = id,
        categoryId = categoryId,
        yearMonth = yearMonth,
        amount = amount,
        ledgerScope = runCatching { LedgerScope.valueOf(ledgerScope) }.getOrDefault(LedgerScope.ALLOWANCE),
    )

    private fun BackupRecurringRule.toEntity() = RecurringRuleEntity(
        id = id,
        type = TransactionType.valueOf(type),
        amount = amount,
        categoryId = categoryId,
        accountId = accountId,
        toAccountId = toAccountId,
        memo = memo,
        frequency = Frequency.valueOf(frequency),
        intervalCount = intervalCount,
        dayOfMonthOrWeek = dayOfMonthOrWeek,
        startDate = localDateFromEpochDay(startDate),
        endDate = endDate?.let { localDateFromEpochDay(it) },
        nextDueDate = localDateFromEpochDay(nextDueDate),
        isActive = isActive,
    )
}
