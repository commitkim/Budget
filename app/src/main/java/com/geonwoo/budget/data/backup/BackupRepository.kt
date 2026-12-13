package com.geonwoo.budget.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.geonwoo.budget.R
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
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import com.geonwoo.budget.util.localDateFromEpochDay
import com.geonwoo.budget.util.localTimeFromSecondOfDay
import com.geonwoo.budget.util.toEpochDayLong
import kotlinx.datetime.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

private const val SCHEMA_VERSION = 5

@Singleton
class BackupRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val db: BudgetDatabase
) {
    suspend fun export(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val categories = db.categoryDao().observeAll().first()
            val accounts = db.accountDao().observeAll().first()
            val transactions = db.transactionDao()
                .observeBetween(LocalDate(-99999, 1, 1), LocalDate(99999, 12, 31))
                .first()
                .map { it.transaction }
            val budgets = db.budgetDao().observeAll().first()
            val rules = db.recurringRuleDao().observeAll().first()

            val root = JSONObject().apply {
                put("schema", SCHEMA_VERSION)
                put("exportedAt", System.currentTimeMillis())
                put("categories", JSONArray(categories.map { toJson(it) }))
                put("accounts", JSONArray(accounts.map { toJson(it) }))
                put("transactions", JSONArray(transactions.map { toJson(it) }))
                put("budgets", JSONArray(budgets.map { toJson(it) }))
                put("recurring_rules", JSONArray(rules.map { toJson(it) }))
            }

            val out = context.contentResolver.openOutputStream(uri, "wt")
                ?: error(context.getString(R.string.backup_err_open_out))
            out.use {
                it.write(root.toString(2).toByteArray(Charsets.UTF_8))
            }
            transactions.size
        }
    }

    suspend fun import(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use {
                it.readBytes().toString(Charsets.UTF_8)
            } ?: error(context.getString(R.string.backup_err_open_in))

            val root = JSONObject(text)
            db.withTransaction {
                db.clearAllTables()

                root.optJSONArray("categories")?.let { arr ->
                    val list = (0 until arr.length()).map { categoryFrom(arr.getJSONObject(it)) }
                    if (list.isNotEmpty()) db.categoryDao().insertAll(list)
                }
                root.optJSONArray("accounts")?.let { arr ->
                    val list = (0 until arr.length()).map { accountFrom(arr.getJSONObject(it)) }
                    if (list.isNotEmpty()) db.accountDao().insertAll(list)
                }
                root.optJSONArray("transactions")?.let { arr ->
                    val list = (0 until arr.length()).map { transactionFrom(arr.getJSONObject(it)) }
                    if (list.isNotEmpty()) db.transactionDao().insertAll(list)
                }
                root.optJSONArray("budgets")?.let { arr ->
                    val dao = db.budgetDao()
                    for (i in 0 until arr.length()) {
                        dao.insert(budgetFrom(arr.getJSONObject(i)))
                    }
                }
                root.optJSONArray("recurring_rules")?.let { arr ->
                    val dao = db.recurringRuleDao()
                    for (i in 0 until arr.length()) {
                        dao.insert(ruleFrom(arr.getJSONObject(i)))
                    }
                }
            }
            root.optJSONArray("transactions")?.length() ?: 0
        }
    }

    private fun toJson(c: CategoryEntity) = JSONObject().apply {
        put("id", c.id)
        put("name", c.name)
        put("type", c.type.name)
        put("colorArgb", c.colorArgb)
        put("iconKey", c.iconKey)
        put("sortOrder", c.sortOrder)
        put("isDefault", c.isDefault)
    }

    private fun toJson(a: AccountEntity) = JSONObject().apply {
        put("id", a.id)
        put("name", a.name)
        put("type", a.type.name)
        put("initialBalance", a.initialBalance)
        put("colorArgb", a.colorArgb)
        put("iconKey", a.iconKey)
        put("sortOrder", a.sortOrder)
        put("isArchived", a.isArchived)
        put("ledgerScope", a.ledgerScope.name)
        putOpt("billingDay", a.billingDay)
        putOpt("monthlyTarget", a.monthlyTarget)
        putOpt("linkedAccountId", a.linkedAccountId)
    }

    private fun toJson(t: TransactionEntity) = JSONObject().apply {
        put("id", t.id)
        put("type", t.type.name)
        put("amount", t.amount)
        putOpt("categoryId", t.categoryId)
        putOpt("accountId", t.accountId)
        putOpt("toAccountId", t.toAccountId)
        putOpt("transferGroupId", t.transferGroupId)
        put("date", t.date.toEpochDayLong())
        putOpt("time", t.time?.toSecondOfDay())
        put("memo", t.memo)
        put("createdAt", t.createdAt)
        put("updatedAt", t.updatedAt)
    }

    private fun toJson(b: BudgetEntity) = JSONObject().apply {
        put("id", b.id)
        putOpt("categoryId", b.categoryId)
        put("yearMonth", b.yearMonth)
        put("amount", b.amount)
        put("ledgerScope", b.ledgerScope.name)
    }

    private fun toJson(r: RecurringRuleEntity) = JSONObject().apply {
        put("id", r.id)
        put("type", r.type.name)
        put("amount", r.amount)
        putOpt("categoryId", r.categoryId)
        putOpt("accountId", r.accountId)
        putOpt("toAccountId", r.toAccountId)
        put("memo", r.memo)
        put("frequency", r.frequency.name)
        put("intervalCount", r.intervalCount)
        putOpt("dayOfMonthOrWeek", r.dayOfMonthOrWeek)
        put("startDate", r.startDate.toEpochDayLong())
        putOpt("endDate", r.endDate?.toEpochDayLong())
        put("nextDueDate", r.nextDueDate.toEpochDayLong())
        put("isActive", r.isActive)
    }

    private fun categoryFrom(o: JSONObject) = CategoryEntity(
        id = o.getLong("id"),
        name = o.getString("name"),
        type = TransactionType.valueOf(o.getString("type")),
        colorArgb = o.getInt("colorArgb"),
        iconKey = o.getString("iconKey"),
        sortOrder = o.getInt("sortOrder"),
        isDefault = o.getBoolean("isDefault")
    )

    private fun accountFrom(o: JSONObject) = AccountEntity(
        id = o.getLong("id"),
        name = o.getString("name"),
        type = AccountType.valueOf(o.getString("type")),
        initialBalance = o.getLong("initialBalance"),
        colorArgb = o.getInt("colorArgb"),
        iconKey = o.getString("iconKey"),
        sortOrder = o.getInt("sortOrder"),
        isArchived = o.getBoolean("isArchived"),
        ledgerScope = o.optString("ledgerScope", LedgerScope.ALLOWANCE.name)
            .let { runCatching { LedgerScope.valueOf(it) }.getOrDefault(LedgerScope.ALLOWANCE) },
        billingDay = o.optIntOrNull("billingDay"),
        monthlyTarget = o.optLongOrNull("monthlyTarget"),
        linkedAccountId = o.optLongOrNull("linkedAccountId")
    )

    private fun transactionFrom(o: JSONObject): TransactionEntity {
        val transferGroupId = if (o.isNull("transferGroupId")) {
            null
        } else {
            o.optString("transferGroupId").ifEmpty { null }
        }
        val timeSeconds = o.optIntOrNull("time")
        return TransactionEntity(
            id = o.getLong("id"),
            type = TransactionType.valueOf(o.getString("type")),
            amount = o.getLong("amount"),
            categoryId = o.optLongOrNull("categoryId"),
            accountId = o.optLongOrNull("accountId"),
            toAccountId = o.optLongOrNull("toAccountId"),
            transferGroupId = transferGroupId,
            date = localDateFromEpochDay(o.getLong("date")),
            time = timeSeconds?.let { localTimeFromSecondOfDay(it) },
            memo = o.optString("memo", ""),
            createdAt = o.getLong("createdAt"),
            updatedAt = o.getLong("updatedAt")
        )
    }

    private fun budgetFrom(o: JSONObject) = BudgetEntity(
        id = o.getLong("id"),
        categoryId = o.optLongOrNull("categoryId"),
        yearMonth = o.getString("yearMonth"),
        amount = o.getLong("amount"),
        ledgerScope = o.optString("ledgerScope", LedgerScope.ALLOWANCE.name)
            .let { runCatching { LedgerScope.valueOf(it) }.getOrDefault(LedgerScope.ALLOWANCE) }
    )

    private fun ruleFrom(o: JSONObject): RecurringRuleEntity {
        val endEpochDay = o.optLongOrNull("endDate")
        return RecurringRuleEntity(
            id = o.getLong("id"),
            type = TransactionType.valueOf(o.getString("type")),
            amount = o.getLong("amount"),
            categoryId = o.optLongOrNull("categoryId"),
            accountId = o.optLongOrNull("accountId"),
            toAccountId = o.optLongOrNull("toAccountId"),
            memo = o.optString("memo", ""),
            frequency = Frequency.valueOf(o.getString("frequency")),
            intervalCount = o.getInt("intervalCount"),
            dayOfMonthOrWeek = o.optIntOrNull("dayOfMonthOrWeek"),
            startDate = localDateFromEpochDay(o.getLong("startDate")),
            endDate = endEpochDay?.let { localDateFromEpochDay(it) },
            nextDueDate = localDateFromEpochDay(o.getLong("nextDueDate")),
            isActive = o.getBoolean("isActive")
        )
    }

    suspend fun exportCsv(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val categories = db.categoryDao().observeAll().first().associateBy { it.id }
            val accounts = db.accountDao().observeAll().first().associateBy { it.id }
            val transactions = db.transactionDao()
                .observeBetween(LocalDate(-99999, 1, 1), LocalDate(99999, 12, 31))
                .first()
                .map { it.transaction }
                .sortedByDescending { it.date }

            val sb = StringBuilder()
            sb.append('\uFEFF')
            sb.appendLine(context.getString(R.string.backup_csv_header))
            for (t in transactions) {
                val typeLabel = when (t.type) {
                    TransactionType.EXPENSE -> context.getString(R.string.tx_expense)
                    TransactionType.INCOME -> context.getString(R.string.tx_income)
                    TransactionType.TRANSFER -> context.getString(R.string.tx_transfer)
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

            val out = context.contentResolver.openOutputStream(uri, "wt")
                ?: error(context.getString(R.string.backup_err_open_out))
            out.use {
                it.write(sb.toString().toByteArray(Charsets.UTF_8))
            }
            transactions.size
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
}

private fun JSONObject.optLongOrNull(key: String): Long? =
    if (isNull(key)) null else optLong(key)

private fun JSONObject.optIntOrNull(key: String): Int? =
    if (isNull(key)) null else optInt(key)
