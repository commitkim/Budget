package com.geonwoo.budget.util

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import com.geonwoo.budget.util.YearMonth
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import java.util.Locale

class DateAndMoneyFormatTest {

    private lateinit var originalLocale: Locale

    @Before
    fun setUp() {
        originalLocale = Locale.getDefault()
    }

    @After
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun `formatYm formats year and month`() {
        val ym = YearMonth.of(2026, 3)
        assertEquals("2026.03", ym.formatYm())
        assertEquals("2026.03", formatYm(ym))
    }

    @Test
    fun `formatMd and formatIso format dates in Korean and English`() {
        val date = LocalDate(2026, 12, 5)
        Locale.setDefault(Locale.KOREA)
        assertEquals("12월 5일", date.formatMd())
        assertEquals("12월 5일", formatMd(date))

        Locale.setDefault(Locale.ENGLISH)
        assertEquals("Dec 5", date.formatMd())
        assertEquals("Dec 5", formatMd(date))

        assertEquals("2026-12-05", date.formatIso())
        assertEquals("2026-12-05", formatIso(date))
    }

    @Test
    fun `dayOfWeekShortKo returns localized short weekday`() {
        val saturday = LocalDate(2026, 12, 12)
        Locale.setDefault(Locale.KOREA)
        assertEquals("토", saturday.dayOfWeekShortKo())
        assertEquals("토", dayOfWeekShortKo(saturday))

        Locale.setDefault(Locale.ENGLISH)
        assertEquals("Sat", saturday.dayOfWeekShortKo())
    }

    @Test
    fun `range returns first and last day of month including leap year`() {
        val febLeap = YearMonth.of(2024, 2)
        assertEquals(LocalDate(2024, 2, 1) to LocalDate(2024, 2, 29), febLeap.range())
        assertEquals(LocalDate(2024, 2, 1) to LocalDate(2024, 2, 29), range(febLeap))

        val febCommon = YearMonth.of(2025, 2)
        assertEquals(LocalDate(2025, 2, 1) to LocalDate(2025, 2, 28), febCommon.range())
    }

    @Test
    fun `firstDayOfWeekKo returns Sunday`() {
        assertEquals(DayOfWeek.SUNDAY, firstDayOfWeekKo())
    }

    @Test
    fun `money formatting formats KRW amounts`() {
        assertEquals("0", 0L.formatMoney())
        assertEquals("12,345", 12345L.formatMoney())
        assertEquals("-1,000", (-1000L).formatMoney())

        assertEquals("+12,345", 12345L.formatMoneySigned())
        assertEquals("-12,345", (-12345L).formatMoneySigned())

        assertEquals("₩1,234,567", 1234567L.formatMoneyKrw())
        assertEquals("₩0", formatMoneyKrw(0L))
    }
}
