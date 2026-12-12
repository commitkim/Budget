package com.geonwoo.budget.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val ymFormatter = DateTimeFormatter.ofPattern("yyyy.MM", Locale.ROOT)
private val mdFormatterKo = DateTimeFormatter.ofPattern("M월 d일", Locale.KOREA)
private val mdFormatterEn = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
private val isoFormatter = DateTimeFormatter.ISO_LOCAL_DATE

fun YearMonth.formatYm(): String = format(ymFormatter)
@JvmName("formatYmTop")
fun formatYm(ym: YearMonth): String = ym.formatYm()

fun LocalDate.formatMd(): String {
    val locale = Locale.getDefault()
    return if (locale.language == "ko") format(mdFormatterKo) else format(mdFormatterEn)
}
@JvmName("formatMdTop")
fun formatMd(date: LocalDate): String = date.formatMd()

fun LocalDate.formatIso(): String = format(isoFormatter)
@JvmName("formatIsoTop")
fun formatIso(date: LocalDate): String = date.formatIso()

fun LocalDate.dayOfWeekShortKo(): String =
    dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
@JvmName("dayOfWeekShortKoTop")
fun dayOfWeekShortKo(date: LocalDate): String = date.dayOfWeekShortKo()

fun YearMonth.range(): Pair<LocalDate, LocalDate> = atDay(1) to atEndOfMonth()
@JvmName("rangeTop")
fun range(ym: YearMonth): Pair<LocalDate, LocalDate> = ym.range()

fun firstDayOfWeekKo(): DayOfWeek = DayOfWeek.SUNDAY
