package com.geonwoo.budget.domain.state

import com.geonwoo.budget.domain.model.LedgerScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.geonwoo.budget.util.YearMonth

class DomainStateTest {

    @Test
    fun `MonthSelection set prev next updates state`() {
        val selection = MonthSelection()
        val base = YearMonth.of(2026, 1)
        selection.set(base)
        assertEquals(base, selection.flow.value)

        selection.prev()
        assertEquals(YearMonth.of(2025, 12), selection.flow.value)

        selection.next()
        assertEquals(base, selection.flow.value)

        // Setting same value should keep state intact
        selection.set(base)
        assertEquals(base, selection.flow.value)
    }

    @Test
    fun `LedgerFilter matches and converts toScopeOrDefault`() {
        assertTrue(LedgerFilter.ALL.matches(LedgerScope.ALLOWANCE))
        assertTrue(LedgerFilter.ALL.matches(LedgerScope.LIVING))

        assertTrue(LedgerFilter.ALLOWANCE.matches(LedgerScope.ALLOWANCE))
        assertFalse(LedgerFilter.ALLOWANCE.matches(LedgerScope.LIVING))

        assertTrue(LedgerFilter.LIVING.matches(LedgerScope.LIVING))
        assertFalse(LedgerFilter.LIVING.matches(LedgerScope.ALLOWANCE))

        assertEquals(LedgerScope.ALLOWANCE, LedgerFilter.ALLOWANCE.toScopeOrDefault())
        assertEquals(LedgerScope.ALLOWANCE, LedgerFilter.ALL.toScopeOrDefault())
        assertEquals(LedgerScope.LIVING, LedgerFilter.LIVING.toScopeOrDefault())
    }

    @Test
    fun `LedgerScopeSelection updates filter`() {
        val selection = LedgerScopeSelection()
        assertEquals(LedgerFilter.ALLOWANCE, selection.flow.value)

        selection.set(LedgerFilter.LIVING)
        assertEquals(LedgerFilter.LIVING, selection.flow.value)

        selection.set(LedgerFilter.ALL)
        assertEquals(LedgerFilter.ALL, selection.flow.value)
    }

    @Test
    fun `LedgerScopeSelection livingTabEnabled defaults to false and resets LIVING when disabled`() {
        val selection = LedgerScopeSelection()
        assertFalse(selection.livingTabEnabled.value)

        selection.setLivingTabEnabled(true)
        assertTrue(selection.livingTabEnabled.value)
        selection.set(LedgerFilter.LIVING)
        assertEquals(LedgerFilter.LIVING, selection.flow.value)

        selection.setLivingTabEnabled(false)
        assertFalse(selection.livingTabEnabled.value)
        assertEquals(LedgerFilter.ALLOWANCE, selection.flow.value)
    }
}
