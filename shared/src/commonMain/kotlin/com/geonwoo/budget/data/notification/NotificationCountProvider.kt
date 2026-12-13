package com.geonwoo.budget.data.notification

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

fun interface NotificationCountProvider {
    fun observeCount(): Flow<Int>

    companion object {
        val Empty: NotificationCountProvider = NotificationCountProvider { flowOf(0) }
    }
}
