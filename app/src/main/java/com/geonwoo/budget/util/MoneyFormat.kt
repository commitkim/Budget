package com.geonwoo.budget.util

import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Locale

private val krwFormat: NumberFormat = NumberFormat.getNumberInstance(Locale.KOREA).apply {
    maximumFractionDigits = 0
}

private val signedFormat = DecimalFormat("+#,###;-#,###")

fun Long.formatMoney(): String = krwFormat.format(this)
@JvmName("formatMoneyTop")
fun formatMoney(amount: Long): String = amount.formatMoney()

fun Long.formatMoneySigned(): String = signedFormat.format(this)
@JvmName("formatMoneySignedTop")
fun formatMoneySigned(amount: Long): String = amount.formatMoneySigned()

fun Long.formatMoneyKrw(): String = "₩${krwFormat.format(this)}"
@JvmName("formatMoneyKrwTop")
fun formatMoneyKrw(amount: Long): String = amount.formatMoneyKrw()
