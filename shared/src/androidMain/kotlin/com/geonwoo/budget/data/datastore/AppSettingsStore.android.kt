package com.geonwoo.budget.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences

fun createAndroidAppSettingsDataStore(context: Context): DataStore<Preferences> =
    createPreferencesDataStore {
        context.filesDir.resolve("datastore/app_settings.preferences_pb").absolutePath
    }
