package com.geonwoo.budget.data.local

import androidx.room.TypeConverter
import com.geonwoo.budget.domain.model.AccountType
import com.geonwoo.budget.domain.model.Frequency
import com.geonwoo.budget.domain.model.LedgerScope
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.util.localDateFromEpochDay
import com.geonwoo.budget.util.localTimeFromSecondOfDay
import com.geonwoo.budget.util.toEpochDayLong
import com.geonwoo.budget.util.toSecondOfDayInt
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

class Converters {
    @TypeConverter
    fun fromLocalDate(d: LocalDate?): Long? = d?.toEpochDayLong()

    @TypeConverter
    fun toLocalDate(v: Long?): LocalDate? = v?.let { localDateFromEpochDay(it) }

    @TypeConverter
    fun fromLocalTime(t: LocalTime?): Int? = t?.toSecondOfDayInt()

    @TypeConverter
    fun toLocalTime(v: Int?): LocalTime? = v?.let { localTimeFromSecondOfDay(it) }

    @TypeConverter
    fun fromTransactionType(t: TransactionType): String = t.name

    @TypeConverter
    fun toTransactionType(v: String): TransactionType = TransactionType.valueOf(v)

    @TypeConverter
    fun fromAccountType(t: AccountType): String = t.name

    @TypeConverter
    fun toAccountType(v: String): AccountType = AccountType.valueOf(v)

    @TypeConverter
    fun fromFrequency(f: Frequency): String = f.name

    @TypeConverter
    fun toFrequency(v: String): Frequency = Frequency.valueOf(v)

    @TypeConverter
    fun fromLedgerScope(s: LedgerScope): String = s.name

    @TypeConverter
    fun toLedgerScope(v: String): LedgerScope = runCatching { LedgerScope.valueOf(v) }.getOrDefault(LedgerScope.ALLOWANCE)
}
