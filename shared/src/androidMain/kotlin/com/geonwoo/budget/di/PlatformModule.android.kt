package com.geonwoo.budget.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import com.geonwoo.budget.data.datastore.createAndroidAppSettingsDataStore
import com.geonwoo.budget.data.local.BudgetDatabase
import com.geonwoo.budget.util.WidgetUpdater
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun platformModule(): Module = module {
    single { createAndroidAppSettingsDataStore(get()) }
    single<RoomDatabase.Builder<BudgetDatabase>> {
        val context: Context = get()
        Room.databaseBuilder(
            context = context,
            klass = BudgetDatabase::class.java,
            name = context.getDatabasePath("budgetbook.db").absolutePath
        )
    }
    single { WidgetUpdater.NoOp }
}
