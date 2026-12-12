package com.geonwoo.budget.widget

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.geonwoo.budget.MainActivity
import com.geonwoo.budget.data.datastore.AccentPalette
import com.geonwoo.budget.data.datastore.ThemeMode
import com.geonwoo.budget.util.formatMoney
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.YearMonth

private val ExpenseColor = Color(0xFFE5523A)
private val IncomeColor = Color(0xFF3B82C6)
private val KEY_SHOW_ASSETS = booleanPreferencesKey("show_assets")

private data class AccountBalanceItem(
    val name: String,
    val balance: Long,
)

private data class WidgetColors(
    val brand: Color,
    val cardBg: Color,
    val subCardBg: Color,
    val onSurface: Color,
    val muted: Color,
    val trackBg: Color,
    val expenseChipBg: Color,
    val incomeChipBg: Color,
)

private fun resolveColors(
    accent: AccentPalette,
    isDark: Boolean,
): WidgetColors = WidgetColors(
    brand = Color(accent.primaryHex),
    cardBg = if (isDark) Color(0xFF161B21) else Color.White,
    subCardBg = if (isDark) Color(0xFF1E242C) else Color(accent.bgLightHex),
    onSurface = if (isDark) Color(0xFFE9ECF1) else Color(0xFF1F2933),
    muted = if (isDark) Color(0xFFA8B0BC) else Color(0xFF6B7280),
    trackBg = if (isDark) Color(0xFF2A313A) else Color(accent.chipLightHex),
    expenseChipBg = if (isDark) Color(0xFF331E1C) else Color(0xFFFDECE9),
    incomeChipBg = if (isDark) Color(0xFF1B2B3E) else Color(0xFFE7F0FA),
)

private fun cp(c: Color): ColorProvider = ColorProvider(c)

class ToggleAssetVisibilityAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        updateAppWidgetState(context, glanceId) { prefs ->
            prefs[KEY_SHOW_ASSETS] = !(prefs[KEY_SHOW_ASSETS] ?: false)
        }
        SummaryWidget().update(context, glanceId)
    }
}

class RefreshWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        SummaryWidget().update(context, glanceId)
    }
}

class SummaryWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    companion object {
        private val updateScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun requestUpdate(context: Context) {
            val appCtx = context.applicationContext
            updateScope.launch {
                runCatching { SummaryWidget().updateAll(appCtx) }
            }
        }
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val ep = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java
        )
        val settings = ep.appSettingsStore().flow.first()
        val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val isDark = when (settings.themeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> systemDark
        }
        val colors = resolveColors(settings.accentPalette, isDark)

        val ym = YearMonth.now()
        val accountItems = ep.accountRepository().observeWithBalances().first()
            .filterNot { it.account.isArchived }
            .map { AccountBalanceItem(name = it.account.name, balance = it.balance) }

        provideContent {
            val prefs = currentState<Preferences>()
            val showAssets = prefs[KEY_SHOW_ASSETS] ?: false
            Content(
                ym = ym,
                accountItems = accountItems,
                showAssets = showAssets,
                colors = colors,
            )
        }
    }

    @Composable
    private fun Content(
        ym: YearMonth,
        accountItems: List<AccountBalanceItem>,
        showAssets: Boolean,
        colors: WidgetColors,
    ) {
        val ctx = LocalContext.current
        val size = LocalSize.current
        val maxAccounts = when {
            size.height >= 230.dp -> 6
            size.height >= 190.dp -> 5
            size.height >= 150.dp -> 4
            else -> 3
        }

        val openAppIntent = Intent(ctx, MainActivity::class.java).apply {
            data = Uri.parse("budget://home")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val addExpenseIntent = Intent(ctx, MainActivity::class.java).apply {
            data = Uri.parse("budget://quick_tx/EXPENSE")
            putExtra("quick_tx_type", "EXPENSE")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val addIncomeIntent = Intent(ctx, MainActivity::class.java).apply {
            data = Uri.parse("budget://quick_tx/INCOME")
            putExtra("quick_tx_type", "INCOME")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(colors.cardBg)
                .cornerRadius(18.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .clickable(actionStartActivity(openAppIntent))
        ) {
            // Header: YearMonth + Refresh
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${ym.year}.${"%02d".format(ym.monthValue)}",
                    style = TextStyle(
                        color = cp(colors.muted),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                Text(
                    text = ctx.getString(com.geonwoo.budget.R.string.widget_refresh),
                    style = TextStyle(
                        color = cp(colors.muted),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = GlanceModifier
                        .background(colors.subCardBg)
                        .cornerRadius(8.dp)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .clickable(actionRunCallback<RefreshWidgetAction>())
                )
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            // Per-account Asset Section (hidden by default, tap to toggle)
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .background(colors.subCardBg)
                    .cornerRadius(12.dp)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .clickable(actionRunCallback<ToggleAssetVisibilityAction>())
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ctx.getString(com.geonwoo.budget.R.string.widget_assets),
                        style = TextStyle(
                            color = cp(colors.muted),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Text(
                        text = ctx.getString(
                            if (showAssets) com.geonwoo.budget.R.string.widget_hide
                            else com.geonwoo.budget.R.string.widget_show
                        ),
                        style = TextStyle(
                            color = cp(colors.brand),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                if (accountItems.isNotEmpty()) {
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    val visible = accountItems.take(maxAccounts)
                    visible.forEach { acc ->
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .padding(vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = acc.name,
                                style = TextStyle(
                                    color = cp(colors.onSurface),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                maxLines = 1,
                                modifier = GlanceModifier.defaultWeight()
                            )
                            Text(
                                text = if (showAssets) {
                                    ctx.getString(com.geonwoo.budget.R.string.amount_won, acc.balance.formatMoney())
                                } else {
                                    ctx.getString(com.geonwoo.budget.R.string.widget_masked_amount)
                                },
                                style = TextStyle(
                                    color = cp(if (showAssets && acc.balance < 0L) ExpenseColor else colors.onSurface),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                    }
                    val remaining = accountItems.size - visible.size
                    if (remaining > 0) {
                        Text(
                            text = ctx.getString(com.geonwoo.budget.R.string.widget_more_accounts, remaining),
                            style = TextStyle(
                                color = cp(colors.muted),
                                fontSize = 10.sp
                            )
                        )
                    }
                }
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            // Bottom Full-Width Quick Action Buttons
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                Box(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .background(colors.expenseChipBg)
                        .cornerRadius(10.dp)
                        .padding(vertical = 8.dp)
                        .clickable(actionStartActivity(addExpenseIntent)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ctx.getString(com.geonwoo.budget.R.string.widget_quick_expense),
                        style = TextStyle(
                            color = cp(ExpenseColor),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Spacer(modifier = GlanceModifier.width(8.dp))
                Box(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .background(colors.incomeChipBg)
                        .cornerRadius(10.dp)
                        .padding(vertical = 8.dp)
                        .clickable(actionStartActivity(addIncomeIntent)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ctx.getString(com.geonwoo.budget.R.string.widget_quick_income),
                        style = TextStyle(
                            color = cp(IncomeColor),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

class SummaryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SummaryWidget()
}
