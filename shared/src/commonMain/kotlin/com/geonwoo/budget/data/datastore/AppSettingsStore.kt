package com.geonwoo.budget.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.palette_blue
import budget.shared.generated.resources.palette_coral
import budget.shared.generated.resources.palette_emerald
import budget.shared.generated.resources.palette_indigo
import budget.shared.generated.resources.palette_mono
import budget.shared.generated.resources.palette_teal
import budget.shared.generated.resources.theme_dark
import budget.shared.generated.resources.theme_light
import budget.shared.generated.resources.theme_system
import com.geonwoo.budget.domain.model.LedgerScope
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.util.WidgetUpdater
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okio.Path.Companion.toPath
import org.jetbrains.compose.resources.StringResource

enum class ThemeMode(val labelRes: StringResource) {
    SYSTEM(Res.string.theme_system),
    LIGHT(Res.string.theme_light),
    DARK(Res.string.theme_dark)
}

enum class AccentPalette(
    val label: String,
    val labelRes: StringResource,
    val primaryHex: Long,
    val darkHex: Long,
    val softHex: Long,
    val bgLightHex: Long,
    val chipLightHex: Long
) {
    BLUE("에어리 블루", Res.string.palette_blue, 0xFF3182F6, 0xFF1E64D8, 0xFFDBEAFE, 0xFFFAFCFF, 0xFFEEF2F8),
    TEAL("민트 틸", Res.string.palette_teal, 0xFF46C1C6, 0xFF2FA4A9, 0xFFDCF2F2, 0xFFFAFCFC, 0xFFEFF5F6),
    INDIGO("인디고", Res.string.palette_indigo, 0xFF5B63E6, 0xFF434BC9, 0xFFE6E8FC, 0xFFFAFAFD, 0xFFF1F1FA),
    EMERALD("포레스트", Res.string.palette_emerald, 0xFF1E6F5C, 0xFF155243, 0xFFD1FAE5, 0xFFFDFCFA, 0xFFF5F2EC),
    CORAL("웜 코랄", Res.string.palette_coral, 0xFFF06452, 0xFFD44836, 0xFFFEE5E0, 0xFFFDFBFB, 0xFFF7F0ED),
    MONO("모노", Res.string.palette_mono, 0xFF374151, 0xFF1F2937, 0xFFE5E7EB, 0xFFFAFAFC, 0xFFF0F2F6)
}

data class AppSettings(
    val pinHash: String?,
    val pinSalt: String?,
    val lockEnabled: Boolean,
    val biometricEnabled: Boolean,
    val themeMode: ThemeMode,
    val accentPalette: AccentPalette = AccentPalette.BLUE,
    val useLastUsedDefaults: Boolean = true,
    val defaultExpenseCategoryId: Long? = null,
    val defaultExpenseAccountId: Long? = null,
    val defaultIncomeCategoryId: Long? = null,
    val defaultIncomeAccountId: Long? = null,
    val lastExpenseCategoryId: Long? = null,
    val lastExpenseAccountId: Long? = null,
    val lastIncomeCategoryId: Long? = null,
    val lastIncomeAccountId: Long? = null,
    val lastVerifiedAllowanceEpochDay: Long? = null,
    val lastVerifiedLivingEpochDay: Long? = null,
    val livingTabEnabled: Boolean = false
)

fun createPreferencesDataStore(producePath: () -> String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(
        produceFile = { producePath().toPath() }
    )

class AppSettingsStore(
    private val dataStore: DataStore<Preferences>,
    private val widgetUpdater: WidgetUpdater = WidgetUpdater.NoOp,
) {
    private val keyHash = stringPreferencesKey("pin_hash")
    private val keySalt = stringPreferencesKey("pin_salt")
    private val keyLock = booleanPreferencesKey("lock_enabled")
    private val keyBiometric = booleanPreferencesKey("biometric_enabled")
    private val keyTheme = stringPreferencesKey("theme_mode")
    private val keyAccent = stringPreferencesKey("accent_palette")
    private val keyUseLastUsed = booleanPreferencesKey("use_last_used_defaults")

    private val keyDefExpCat = longPreferencesKey("default_expense_cat_id")
    private val keyDefExpAcc = longPreferencesKey("default_expense_acc_id")
    private val keyDefIncCat = longPreferencesKey("default_income_cat_id")
    private val keyDefIncAcc = longPreferencesKey("default_income_acc_id")

    private val keyLastExpCat = longPreferencesKey("last_expense_cat_id")
    private val keyLastExpAcc = longPreferencesKey("last_expense_acc_id")
    private val keyLastIncCat = longPreferencesKey("last_income_cat_id")
    private val keyLastIncAcc = longPreferencesKey("last_income_acc_id")
    private val keyVerifiedAllowance = longPreferencesKey("last_verified_allowance_day")
    private val keyVerifiedLiving = longPreferencesKey("last_verified_living_day")
    private val keyLivingTab = booleanPreferencesKey("living_tab_enabled")

    val flow: Flow<AppSettings> = dataStore.data.map { preferences ->
        val themeStr = preferences[keyTheme]
        val themeMode = if (themeStr != null) {
            runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.SYSTEM)
        } else {
            ThemeMode.SYSTEM
        }
        val accentStr = preferences[keyAccent]
        val accentPalette = if (accentStr != null) {
            runCatching { AccentPalette.valueOf(accentStr) }.getOrDefault(AccentPalette.BLUE)
        } else {
            AccentPalette.BLUE
        }
        AppSettings(
            pinHash = preferences[keyHash],
            pinSalt = preferences[keySalt],
            lockEnabled = preferences[keyLock] ?: false,
            biometricEnabled = preferences[keyBiometric] ?: false,
            themeMode = themeMode,
            accentPalette = accentPalette,
            useLastUsedDefaults = preferences[keyUseLastUsed] ?: true,
            defaultExpenseCategoryId = preferences[keyDefExpCat],
            defaultExpenseAccountId = preferences[keyDefExpAcc],
            defaultIncomeCategoryId = preferences[keyDefIncCat],
            defaultIncomeAccountId = preferences[keyDefIncAcc],
            lastExpenseCategoryId = preferences[keyLastExpCat],
            lastExpenseAccountId = preferences[keyLastExpAcc],
            lastIncomeCategoryId = preferences[keyLastIncCat],
            lastIncomeAccountId = preferences[keyLastIncAcc],
            lastVerifiedAllowanceEpochDay = preferences[keyVerifiedAllowance],
            lastVerifiedLivingEpochDay = preferences[keyVerifiedLiving],
            livingTabEnabled = preferences[keyLivingTab] ?: false
        )
    }

    suspend fun setPin(hash: String, salt: String) {
        dataStore.edit { prefs ->
            prefs[keyHash] = hash
            prefs[keySalt] = salt
            prefs[keyLock] = true
        }
    }

    suspend fun clearPin() {
        dataStore.edit { prefs ->
            prefs.remove(keyHash)
            prefs.remove(keySalt)
            prefs[keyLock] = false
            prefs[keyBiometric] = false
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[keyBiometric] = enabled
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[keyTheme] = mode.name
        }
        widgetUpdater.requestUpdate()
    }

    suspend fun setAccentPalette(palette: AccentPalette) {
        dataStore.edit { prefs ->
            prefs[keyAccent] = palette.name
        }
        widgetUpdater.requestUpdate()
    }

    suspend fun setUseLastUsedDefaults(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[keyUseLastUsed] = enabled
        }
    }

    suspend fun setDefaultSelection(
        type: TransactionType,
        categoryId: Long?,
        accountId: Long?
    ) {
        dataStore.edit { prefs ->
            when (type) {
                TransactionType.EXPENSE -> {
                    if (categoryId != null) prefs[keyDefExpCat] = categoryId else prefs.remove(keyDefExpCat)
                    if (accountId != null) prefs[keyDefExpAcc] = accountId else prefs.remove(keyDefExpAcc)
                }
                TransactionType.INCOME -> {
                    if (categoryId != null) prefs[keyDefIncCat] = categoryId else prefs.remove(keyDefIncCat)
                    if (accountId != null) prefs[keyDefIncAcc] = accountId else prefs.remove(keyDefIncAcc)
                }
                TransactionType.TRANSFER -> Unit
            }
        }
    }

    suspend fun recordLastUsed(
        type: TransactionType,
        categoryId: Long?,
        accountId: Long
    ) {
        dataStore.edit { prefs ->
            when (type) {
                TransactionType.EXPENSE -> {
                    if (categoryId != null) prefs[keyLastExpCat] = categoryId
                    prefs[keyLastExpAcc] = accountId
                }
                TransactionType.INCOME -> {
                    if (categoryId != null) prefs[keyLastIncCat] = categoryId
                    prefs[keyLastIncAcc] = accountId
                }
                TransactionType.TRANSFER -> Unit
            }
        }
    }

    suspend fun setLastVerifiedDate(scope: LedgerScope, epochDay: Long) {
        dataStore.edit { prefs ->
            when (scope) {
                LedgerScope.ALLOWANCE -> prefs[keyVerifiedAllowance] = epochDay
                LedgerScope.LIVING -> prefs[keyVerifiedLiving] = epochDay
            }
        }
    }

    suspend fun setLivingTabEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[keyLivingTab] = enabled
        }
    }
}
