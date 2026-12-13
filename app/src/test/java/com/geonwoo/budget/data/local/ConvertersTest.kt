package com.geonwoo.budget.data.local

import com.geonwoo.budget.domain.model.AccountType
import com.geonwoo.budget.domain.model.Frequency
import com.geonwoo.budget.domain.model.LedgerScope
import com.geonwoo.budget.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

class ConvertersTest {
    private val converters = Converters()

    @Test
    fun `date and time converters round-trip`() {
        val date = LocalDate(2026, 6, 15)
        val epochDay = converters.fromLocalDate(date)
        assertEquals(date, converters.toLocalDate(epochDay))
        assertNull(converters.fromLocalDate(null))
        assertNull(converters.toLocalDate(null))

        val time = LocalTime(14, 30, 5)
        val seconds = converters.fromLocalTime(time)
        assertEquals(time, converters.toLocalTime(seconds))
        assertNull(converters.fromLocalTime(null))
        assertNull(converters.toLocalTime(null))
    }

    @Test
    fun `enum converters round-trip and fallback`() {
        TransactionType.entries.forEach {
            assertEquals(it, converters.toTransactionType(converters.fromTransactionType(it)))
        }
        AccountType.entries.forEach {
            assertEquals(it, converters.toAccountType(converters.fromAccountType(it)))
        }
        Frequency.entries.forEach {
            assertEquals(it, converters.toFrequency(converters.fromFrequency(it)))
        }
        LedgerScope.entries.forEach {
            assertEquals(it, converters.toLedgerScope(converters.fromLedgerScope(it)))
        }
        assertEquals(LedgerScope.ALLOWANCE, converters.toLedgerScope("UNKNOWN"))
    }
}
