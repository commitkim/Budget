package com.geonwoo.budget.util

import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.languageCode

actual fun isKoreanLocale(): Boolean = NSLocale.currentLocale.languageCode == "ko"

actual fun getAppLanguageTag(): String = ""

actual fun setAppLanguageTag(tag: String) = Unit
