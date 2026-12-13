package com.geonwoo.budget.util

import kotlin.jvm.JvmName
import kotlin.math.abs
import kotlin.math.roundToLong

private fun formatWithCommas(absValue: Long): String {
    val digits = absValue.toString()
    val len = digits.length
    if (len <= 3) return digits
    return buildString(len + (len - 1) / 3) {
        val firstGroup = len % 3
        if (firstGroup > 0) {
            append(digits, 0, firstGroup)
            if (firstGroup < len) append(',')
        }
        var i = firstGroup
        while (i < len) {
            append(digits, i, i + 3)
            i += 3
            if (i < len) append(',')
        }
    }
}

fun Long.formatMoney(): String {
    val formatted = formatWithCommas(abs(this))
    return if (this < 0L) "-$formatted" else formatted
}

@JvmName("formatMoneyTop")
fun formatMoney(amount: Long): String = amount.formatMoney()

fun Long.formatMoneySigned(): String {
    val formatted = formatWithCommas(abs(this))
    return if (this < 0L) "-$formatted" else "+$formatted"
}

@JvmName("formatMoneySignedTop")
fun formatMoneySigned(amount: Long): String = amount.formatMoneySigned()

fun Long.formatMoneyKrw(): String = "₩${formatMoney()}"

@JvmName("formatMoneyKrwTop")
fun formatMoneyKrw(amount: Long): String = amount.formatMoneyKrw()

fun formatDecimal1(value: Double): String {
    val tenths = (value * 10.0).roundToLong()
    val sign = if (tenths < 0L) "-" else ""
    val absTenths = abs(tenths)
    return "$sign${absTenths / 10}.${absTenths % 10}"
}

fun formatDecimal0(value: Double): String = value.roundToLong().toString()
