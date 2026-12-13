package com.geonwoo.budget.util

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

actual fun isKoreanLocale(): Boolean = Locale.getDefault().language == "ko"

actual fun getAppLanguageTag(): String {
    val locales = AppCompatDelegate.getApplicationLocales()
    return if (locales.isEmpty) "" else locales[0]?.language.orEmpty()
}

actual fun setAppLanguageTag(tag: String) {
    val locales = if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList()
    else LocaleListCompat.forLanguageTags(tag)
    AppCompatDelegate.setApplicationLocales(locales)
}
