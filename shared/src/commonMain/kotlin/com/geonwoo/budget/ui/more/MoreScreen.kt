package com.geonwoo.budget.ui.more

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.amount_won
import budget.shared.generated.resources.more_backup
import budget.shared.generated.resources.more_backup_sub
import budget.shared.generated.resources.more_budgets
import budget.shared.generated.resources.more_budgets_sub
import budget.shared.generated.resources.more_categories
import budget.shared.generated.resources.more_categories_sub
import budget.shared.generated.resources.more_hero_accounts
import budget.shared.generated.resources.more_hero_net_worth
import budget.shared.generated.resources.more_hero_title
import budget.shared.generated.resources.more_living_tab
import budget.shared.generated.resources.more_living_tab_sub
import budget.shared.generated.resources.more_lock_off
import budget.shared.generated.resources.more_lock_on
import budget.shared.generated.resources.more_notifications
import budget.shared.generated.resources.more_notifications_pending
import budget.shared.generated.resources.more_notifications_sub
import budget.shared.generated.resources.more_recurring
import budget.shared.generated.resources.more_recurring_sub
import budget.shared.generated.resources.more_section_app
import budget.shared.generated.resources.more_section_manage
import budget.shared.generated.resources.more_security
import budget.shared.generated.resources.more_security_sub
import budget.shared.generated.resources.more_theme
import budget.shared.generated.resources.more_title
import com.geonwoo.budget.ui.theme.CatBlue
import com.geonwoo.budget.ui.theme.CatCoral
import com.geonwoo.budget.ui.theme.CatGreen
import com.geonwoo.budget.ui.theme.CatIndigo
import com.geonwoo.budget.util.formatMoney
import com.geonwoo.budget.util.stringRes
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.orbitmvi.orbit.compose.collectAsState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreScreen(
    onCategories: () -> Unit,
    onBudgets: () -> Unit,
    onRecurring: () -> Unit,
    onBackup: () -> Unit,
    onSecurity: () -> Unit,
    onTheme: () -> Unit,
    onNotifications: () -> Unit,
    vm: MoreViewModel = koinViewModel(),
) {
    val ui by vm.collectAsState()
    val settings = ui.settings

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.more_title), fontWeight = FontWeight.SemiBold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            HeroSummaryCard(ui = ui)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(Res.string.more_section_manage),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickTile(
                        icon = Icons.Outlined.Category,
                        accent = CatCoral,
                        title = stringResource(Res.string.more_categories),
                        subtitle = stringResource(Res.string.more_categories_sub, ui.categoryCount),
                        onClick = onCategories,
                        modifier = Modifier.weight(1f)
                    )
                    QuickTile(
                        icon = Icons.Outlined.Savings,
                        accent = CatGreen,
                        title = stringResource(Res.string.more_budgets),
                        subtitle = stringResource(Res.string.more_budgets_sub),
                        onClick = onBudgets,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickTile(
                        icon = Icons.Outlined.Repeat,
                        accent = CatIndigo,
                        title = stringResource(Res.string.more_recurring),
                        subtitle = stringResource(Res.string.more_recurring_sub, ui.recurringCount),
                        onClick = onRecurring,
                        modifier = Modifier.weight(1f)
                    )
                    QuickTile(
                        icon = Icons.Outlined.NotificationsActive,
                        accent = CatBlue,
                        title = stringResource(Res.string.more_notifications),
                        subtitle = if (ui.pendingNotificationCount > 0) {
                            stringResource(Res.string.more_notifications_pending, ui.pendingNotificationCount)
                        } else {
                            stringResource(Res.string.more_notifications_sub)
                        },
                        highlightBadge = ui.pendingNotificationCount > 0,
                        onClick = onNotifications,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            SectionGroup(title = stringResource(Res.string.more_section_app)) {
                MenuItem(
                    icon = Icons.Outlined.Backup,
                    iconTint = CatBlue,
                    title = stringResource(Res.string.more_backup),
                    subtitle = stringResource(Res.string.more_backup_sub),
                    onClick = onBackup
                )
                SectionDivider()
                MenuItem(
                    icon = Icons.Outlined.Palette,
                    iconTint = Color(settings.accentPalette.primaryHex),
                    title = stringResource(Res.string.more_theme),
                    subtitle = "${stringRes(settings.themeMode.labelRes)} · ${stringRes(settings.accentPalette.labelRes)}",
                    trailing = {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color(settings.accentPalette.primaryHex))
                        )
                    },
                    onClick = onTheme
                )
                SectionDivider()
                MenuItem(
                    icon = Icons.Outlined.Lock,
                    iconTint = CatIndigo,
                    title = stringResource(Res.string.more_security),
                    subtitle = stringResource(Res.string.more_security_sub),
                    trailing = {
                        BadgePill(
                            text = stringResource(if (settings.lockEnabled) Res.string.more_lock_on else Res.string.more_lock_off),
                            containerColor = if (settings.lockEnabled) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            contentColor = if (settings.lockEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    },
                    onClick = onSecurity
                )
                SectionDivider()
                MenuItem(
                    icon = Icons.Outlined.Home,
                    iconTint = CatGreen,
                    title = stringResource(Res.string.more_living_tab),
                    subtitle = stringResource(Res.string.more_living_tab_sub),
                    trailing = {
                        Switch(
                            checked = settings.livingTabEnabled,
                            onCheckedChange = { vm.onAction(MoreAction.SetLivingTabEnabled(it)) }
                        )
                    },
                    showChevron = false,
                    onClick = { vm.onAction(MoreAction.SetLivingTabEnabled(!settings.livingTabEnabled)) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun HeroSummaryCard(ui: MoreSummaryUi) {
    val shape = RoundedCornerShape(20.dp)
    val tintTop = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .background(Brush.verticalGradient(listOf(tintTop, Color.Transparent)))
            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = stringResource(Res.string.more_hero_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(Res.string.more_hero_accounts, ui.accountCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            BadgePill(
                text = stringRes(ui.settings.accentPalette.labelRes),
                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                contentColor = MaterialTheme.colorScheme.primary
            )
        }
        Column {
            Text(
                text = stringResource(Res.string.more_hero_net_worth),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(Res.string.amount_won, formatMoney(ui.netWorth)),
                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlightBadge: Boolean = false,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = accent
                )
            }
            if (highlightBadge) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (highlightBadge) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SectionGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape),
            content = content
        )
    }
}

@Composable
private fun SectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 66.dp, end = 16.dp),
        thickness = 0.8.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    )
}

@Composable
private fun BadgePill(
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = contentColor,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(containerColor)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
private fun MenuItem(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    trailing: (@Composable () -> Unit)? = null,
    showChevron: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = iconTint
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (trailing != null) {
            trailing()
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
