package com.geonwoo.budget.ui.nav

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.geonwoo.budget.ui.account.AccountDetailScreen
import com.geonwoo.budget.ui.account.AccountEditScreen
import com.geonwoo.budget.ui.account.AccountListScreen
import com.geonwoo.budget.ui.budget.BudgetEditScreen
import com.geonwoo.budget.ui.budget.BudgetListScreen
import com.geonwoo.budget.ui.calendar.CalendarScreen
import com.geonwoo.budget.ui.category.CategoryEditScreen
import com.geonwoo.budget.ui.category.CategoryListScreen
import com.geonwoo.budget.ui.home.HomeScreen
import com.geonwoo.budget.ui.more.MoreScreen
import com.geonwoo.budget.ui.recurring.RecurringEditScreen
import com.geonwoo.budget.ui.recurring.RecurringListScreen
import com.geonwoo.budget.ui.search.SearchScreen
import com.geonwoo.budget.ui.settings.BackupScreen
import com.geonwoo.budget.ui.settings.ThemeScreen
import com.geonwoo.budget.ui.stats.StatsScreen
import com.geonwoo.budget.ui.transaction.TransactionEditScreen
import com.geonwoo.budget.util.todayNow
import kotlinx.datetime.LocalDate

@Composable
fun AppNav(
    quickTxType: String? = null,
    onQuickTxHandled: () -> Unit = {},
    useIosTransitions: Boolean = false,
    notificationsScreen: @Composable (onBack: () -> Unit) -> Unit = { PlatformFeatureNoticeScreen("알림 인식", it) },
    securityScreen: @Composable (onBack: () -> Unit) -> Unit = { PlatformFeatureNoticeScreen("앱 잠금", it) },
) {
    val nav = rememberNavController()
    LaunchedEffect(quickTxType) {
        if (quickTxType != null) {
            nav.navigate(Routes.txNew(quickTxType, todayNow()))
            onQuickTxHandled()
        }
    }
    val current by nav.currentBackStackEntryAsState()
    val currentRoute = current?.destination?.route
    val showBottom = BottomTab.entries.any { it.route == currentRoute }

    val tabRoutes = BottomTab.entries.map { it.route }.toSet()
    val modalRoutes = setOf(Routes.TX_NEW, Routes.TX_EDIT)

    Scaffold(
        bottomBar = {
            AnimatedVisibility(
                visible = showBottom,
                enter = slideInVertically(tween(200)) { it } + fadeIn(tween(180)),
                exit = slideOutVertically(tween(160)) { it } + fadeOut(tween(140))
            ) {
                AppBottomBar(navController = nav)
            }
        },
        contentWindowInsets = WindowInsets.navigationBars
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.CALENDAR,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            enterTransition = {
                val target = targetState.destination.route
                when {
                    target in tabRoutes -> fadeIn(tween(160))
                    useIosTransitions -> slideInHorizontally(tween(300)) { it }
                    target in modalRoutes -> slideInVertically(tween(260)) { it / 4 } + fadeIn(tween(200))
                    else -> slideInHorizontally(tween(240)) { it / 3 } + fadeIn(tween(200))
                }
            },
            exitTransition = {
                val target = targetState.destination.route
                val initial = initialState.destination.route
                when {
                    target in tabRoutes && initial in tabRoutes -> fadeOut(tween(140))
                    useIosTransitions -> slideOutHorizontally(tween(300)) { -it / 4 }
                    else -> fadeOut(tween(180))
                }
            },
            popEnterTransition = {
                val initial = initialState.destination.route
                val target = targetState.destination.route
                when {
                    initial in tabRoutes && target in tabRoutes -> fadeIn(tween(160))
                    useIosTransitions -> slideInHorizontally(tween(280, easing = LinearEasing)) { -it / 4 }
                    initial in tabRoutes -> fadeIn(tween(160))
                    else -> fadeIn(tween(200))
                }
            },
            popExitTransition = {
                val initial = initialState.destination.route
                when {
                    initial in tabRoutes -> fadeOut(tween(140))
                    useIosTransitions -> slideOutHorizontally(tween(280, easing = LinearEasing)) { it }
                    initial in modalRoutes -> slideOutVertically(tween(220)) { it / 4 } + fadeOut(tween(180))
                    else -> slideOutHorizontally(tween(220)) { it / 3 } + fadeOut(tween(180))
                }
            }
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onClickTx = { id -> nav.navigate(Routes.txEdit(id)) },
                    onAdd = { nav.navigate(Routes.txNew("EXPENSE", todayNow())) },
                    onSearch = { nav.navigate(Routes.SEARCH) },
                    onOpenAccount = { id -> nav.navigate(Routes.accountDetail(id)) }
                )
            }
            composable(Routes.CALENDAR) {
                CalendarScreen(
                    onClickTx = { id -> nav.navigate(Routes.txEdit(id)) },
                    onAdd = { date -> nav.navigate(Routes.txNew("EXPENSE", date)) },
                    onSearch = { nav.navigate(Routes.SEARCH) }
                )
            }
            composable(Routes.STATS) {
                StatsScreen()
            }
            composable(Routes.ACCOUNTS) {
                AccountListScreen(
                    onAdd = { nav.navigate(Routes.accountEdit(null)) },
                    onOpenDetail = { id -> nav.navigate(Routes.accountDetail(id)) }
                )
            }
            composable(
                route = Routes.ACCOUNT_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) {
                AccountDetailScreen(
                    onBack = { nav.popBackStack() },
                    onEdit = { id -> nav.navigate(Routes.accountEdit(id)) },
                    onClickTx = { txId -> nav.navigate(Routes.txEdit(txId)) }
                )
            }
            composable(Routes.MORE) {
                MoreScreen(
                    onCategories = { nav.navigate(Routes.CATEGORIES) },
                    onBudgets = { nav.navigate(Routes.BUDGETS) },
                    onRecurring = { nav.navigate(Routes.RECURRING) },
                    onBackup = { nav.navigate(Routes.BACKUP) },
                    onSecurity = { nav.navigate(Routes.SECURITY) },
                    onTheme = { nav.navigate(Routes.THEME) },
                    onNotifications = { nav.navigate(Routes.NOTIFICATIONS) }
                )
            }
            composable(Routes.NOTIFICATIONS) {
                notificationsScreen { nav.popBackStack() }
            }
            composable(Routes.SEARCH) {
                SearchScreen(
                    onBack = { nav.popBackStack() },
                    onClickTx = { id -> nav.navigate(Routes.txEdit(id)) }
                )
            }
            composable(Routes.BACKUP) {
                BackupScreen(onBack = { nav.popBackStack() })
            }
            composable(Routes.SECURITY) {
                securityScreen { nav.popBackStack() }
            }
            composable(Routes.THEME) {
                ThemeScreen(
                    onBack = { nav.popBackStack() }
                )
            }
            composable(
                route = Routes.TX_NEW,
                arguments = listOf(
                    navArgument("type") {
                        type = NavType.StringType
                        defaultValue = "EXPENSE"
                    },
                    navArgument("date") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) {
                TransactionEditScreen(
                    onDone = { nav.popBackStack() }
                )
            }
            composable(
                route = Routes.TX_EDIT,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) {
                TransactionEditScreen(
                    onDone = { nav.popBackStack() }
                )
            }
            composable(Routes.CATEGORIES) {
                CategoryListScreen(
                    onBack = { nav.popBackStack() },
                    onAdd = { type -> nav.navigate(Routes.categoryEdit(null, type.name)) },
                    onEdit = { id, type -> nav.navigate(Routes.categoryEdit(id, type.name)) }
                )
            }
            composable(
                route = Routes.CATEGORY_EDIT,
                arguments = listOf(
                    navArgument("id") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("type") {
                        type = NavType.StringType
                        defaultValue = "EXPENSE"
                    }
                )
            ) {
                CategoryEditScreen(
                    onDone = { nav.popBackStack() }
                )
            }
            composable(
                route = Routes.ACCOUNT_EDIT,
                arguments = listOf(
                    navArgument("id") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) {
                AccountEditScreen(
                    onDone = { nav.popBackStack() }
                )
            }
            composable(Routes.BUDGETS) {
                BudgetListScreen(
                    onBack = { nav.popBackStack() },
                    onAdd = { catId -> nav.navigate(Routes.budgetEdit(null, catId)) },
                    onEdit = { id -> nav.navigate(Routes.budgetEdit(id, null)) }
                )
            }
            composable(
                route = Routes.BUDGET_EDIT,
                arguments = listOf(
                    navArgument("id") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("categoryId") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) {
                BudgetEditScreen(
                    onDone = { nav.popBackStack() }
                )
            }
            composable(Routes.RECURRING) {
                RecurringListScreen(
                    onBack = { nav.popBackStack() },
                    onAdd = { nav.navigate(Routes.recurringEdit(null)) },
                    onEdit = { id -> nav.navigate(Routes.recurringEdit(id)) }
                )
            }
            composable(
                route = Routes.RECURRING_EDIT,
                arguments = listOf(
                    navArgument("id") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) {
                RecurringEditScreen(
                    onDone = { nav.popBackStack() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlatformFeatureNoticeScreen(
    title: String,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "뒤로"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "이 기능은 iOS 버전을 준비 중입니다.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
