package com.geonwoo.budget.di

import androidx.room.Room
import androidx.room.RoomDatabase
import com.geonwoo.budget.data.datastore.createIosAppSettingsDataStore
import com.geonwoo.budget.data.local.BudgetDatabase
import com.geonwoo.budget.util.WidgetUpdater
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
actual fun platformModule(): Module = module {
    single { createIosAppSettingsDataStore() }
    single<RoomDatabase.Builder<BudgetDatabase>> {
        val dir = NSFileManager.defaultManager.URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = false,
            error = null
        )
        val dbPath = requireNotNull(dir).path + "/budgetbook.db"
        Room.databaseBuilder<BudgetDatabase>(name = dbPath)
    }
    single { WidgetUpdater.NoOp }
}

fun initKoinIos() {
    initKoin()
}
