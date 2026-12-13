package com.geonwoo.budget.util

fun interface WidgetUpdater {
    fun requestUpdate()

    companion object {
        val NoOp: WidgetUpdater = WidgetUpdater {}
    }
}
