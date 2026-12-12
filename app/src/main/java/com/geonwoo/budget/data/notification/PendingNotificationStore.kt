package com.geonwoo.budget.data.notification

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PendingNotificationStore @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val file = File(context.filesDir, "pending_notifications.json")
    private val json = Json { ignoreUnknownKeys = true }
    private val _items = MutableStateFlow(readFromDisk())
    val items: StateFlow<List<PendingNotificationTx>> = _items.asStateFlow()

    private fun readFromDisk(): List<PendingNotificationTx> {
        if (!file.exists()) return emptyList()
        return runCatching {
            json.decodeFromString<List<PendingNotificationTx>>(file.readText())
        }.getOrDefault(emptyList())
    }

    private fun writeToDisk(list: List<PendingNotificationTx>) {
        runCatching {
            file.writeText(json.encodeToString(list))
        }
    }

    @Synchronized
    fun add(item: PendingNotificationTx) {
        val current = _items.value
        if (current.any { it.id == item.id }) return
        val next = (listOf(item) + current).take(50)
        _items.value = next
        writeToDisk(next)
    }

    @Synchronized
    fun remove(id: String) {
        val next = _items.value.filterNot { it.id == id }
        _items.value = next
        writeToDisk(next)
    }

    @Synchronized
    fun clear() {
        _items.value = emptyList()
        writeToDisk(emptyList())
    }
}
