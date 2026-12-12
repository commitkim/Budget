package com.geonwoo.budget.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryNameLocalizerTest {

    @Test
    fun `resolves default category names between Korean and English`() {
        assertEquals("Food", CategoryNameLocalizer.resolve("식비", isKorean = false))
        assertEquals("식비", CategoryNameLocalizer.resolve("Food", isKorean = true))
        assertEquals("Salary", CategoryNameLocalizer.resolve("급여", isKorean = false))
        assertEquals("급여", CategoryNameLocalizer.resolve("Salary", isKorean = true))
    }

    @Test
    fun `keeps custom category names unchanged`() {
        assertEquals("내 커스텀", CategoryNameLocalizer.resolve("내 커스텀", isKorean = false))
        assertEquals("My Custom", CategoryNameLocalizer.resolve("My Custom", isKorean = true))
    }

    @Test
    fun `Category localizedName extension resolves default and custom categories`() {
        val defaultCat = Category(1L, "교통", TransactionType.EXPENSE, 0, "transport", 0, isDefault = true)
        assertEquals("Transit", defaultCat.localizedName(isKorean = false))
        assertEquals("교통", defaultCat.localizedName(isKorean = true))

        val customCat = Category(2L, "반려식물", TransactionType.EXPENSE, 0, "more", 1, isDefault = false)
        assertEquals("반려식물", customCat.localizedName(isKorean = false))
    }
}
