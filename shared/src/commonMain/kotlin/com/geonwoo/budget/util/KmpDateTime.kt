package com.geonwoo.budget.util

import kotlin.jvm.JvmName
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

data class YearMonth(
    val year: Int,
    val monthNumber: Int,
) : Comparable<YearMonth> {

    init {
        require(monthNumber in 1..12) { "Invalid month: $monthNumber" }
    }

    fun atDay(dayOfMonth: Int): LocalDate = LocalDate(year, monthNumber, dayOfMonth)

    fun lengthOfMonth(): Int = when (monthNumber) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 30
    }

    fun atEndOfMonth(): LocalDate = LocalDate(year, monthNumber, lengthOfMonth())

    fun plusMonths(months: Long): YearMonth {
        if (months == 0L) return this
        val totalMonths = year.toLong() * 12L + (monthNumber - 1) + months
        val newYear = floorDiv(totalMonths, 12L).toInt()
        val newMonth = (floorMod(totalMonths, 12L) + 1L).toInt()
        return YearMonth(newYear, newMonth)
    }

    fun minusMonths(months: Long): YearMonth = plusMonths(-months)

    fun formatYm(): String {
        val m = if (monthNumber < 10) "0$monthNumber" else "$monthNumber"
        return "$year.$m"
    }

    fun formatIsoYm(): String {
        val m = if (monthNumber < 10) "0$monthNumber" else "$monthNumber"
        return "$year-$m"
    }

    fun range(): Pair<LocalDate, LocalDate> = atDay(1) to atEndOfMonth()

    override fun compareTo(other: YearMonth): Int {
        val y = year.compareTo(other.year)
        return if (y != 0) y else monthNumber.compareTo(other.monthNumber)
    }

    companion object {
        fun now(): YearMonth {
            val today = todayNow()
            return YearMonth(today.year, today.monthNumber)
        }

        fun of(year: Int, month: Int): YearMonth = YearMonth(year, month)

        fun from(date: LocalDate): YearMonth = YearMonth(date.year, date.monthNumber)

        fun parse(text: String): YearMonth {
            val parts = text.split("-")
            require(parts.size == 2) { "Invalid YearMonth: $text" }
            return YearMonth(parts[0].toInt(), parts[1].toInt())
        }
    }
}

private fun isLeapYear(year: Int): Boolean =
    (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

private fun floorDiv(x: Long, y: Long): Long {
    var r = x / y
    if ((x xor y) < 0 && r * y != x) r--
    return r
}

private fun floorMod(x: Long, y: Long): Long = x - floorDiv(x, y) * y

expect fun nowEpochMillis(): Long

@OptIn(kotlin.time.ExperimentalTime::class)
fun todayNow(): LocalDate =
    Instant.fromEpochMilliseconds(nowEpochMillis())
        .toLocalDateTime(TimeZone.currentSystemDefault()).date

@OptIn(kotlin.time.ExperimentalTime::class)
fun localTimeNow(): LocalTime =
    Instant.fromEpochMilliseconds(nowEpochMillis())
        .toLocalDateTime(TimeZone.currentSystemDefault()).time

fun LocalDate.toEpochDayLong(): Long = toEpochDays().toLong()

fun localDateFromEpochDay(epochDay: Long): LocalDate = LocalDate.fromEpochDays(epochDay.toInt())

fun LocalTime.toSecondOfDayInt(): Int = toSecondOfDay()

fun localTimeFromSecondOfDay(secondOfDay: Int): LocalTime = LocalTime.fromSecondOfDay(secondOfDay)

fun LocalDate.plusDays(days: Int): LocalDate = plus(days, DateTimeUnit.DAY)
fun LocalDate.minusDays(days: Int): LocalDate = minus(days, DateTimeUnit.DAY)
fun LocalDate.plusWeeks(weeks: Int): LocalDate = plus(weeks, DateTimeUnit.WEEK)
fun LocalDate.plusMonths(months: Int): LocalDate = plus(months, DateTimeUnit.MONTH)
fun LocalDate.minusMonths(months: Int): LocalDate = minus(months, DateTimeUnit.MONTH)
fun LocalDate.plusYears(years: Int): LocalDate = plus(years, DateTimeUnit.YEAR)

fun LocalDate.formatIsoKmp(): String = toString()

fun DayOfWeek.shortKo(): String = when (this) {
    DayOfWeek.MONDAY -> "월"
    DayOfWeek.TUESDAY -> "화"
    DayOfWeek.WEDNESDAY -> "수"
    DayOfWeek.THURSDAY -> "목"
    DayOfWeek.FRIDAY -> "금"
    DayOfWeek.SATURDAY -> "토"
    DayOfWeek.SUNDAY -> "일"
}

fun formatYm(ym: YearMonth): String = ym.formatYm()

fun LocalDate.formatMd(): String {
    return if (isKoreanLocale()) {
        "${monthNumber}월 ${dayOfMonth}일"
    } else {
        val m = month.name.lowercase().replaceFirstChar { it.uppercase() }.take(3)
        "$m $dayOfMonth"
    }
}

@JvmName("formatMdTop")
fun formatMd(date: LocalDate): String = date.formatMd()

fun LocalDate.formatIso(): String = toString()
@JvmName("formatIsoTop")
fun formatIso(date: LocalDate): String = date.formatIso()

fun LocalDate.dayOfWeekShortKo(): String =
    if (isKoreanLocale()) {
        dayOfWeek.shortKo()
    } else {
        dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }.take(3)
    }
@JvmName("dayOfWeekShortKoTop")
fun dayOfWeekShortKo(date: LocalDate): String = date.dayOfWeekShortKo()

fun range(ym: YearMonth): Pair<LocalDate, LocalDate> = ym.range()

fun firstDayOfWeekKo(): DayOfWeek = DayOfWeek.SUNDAY
