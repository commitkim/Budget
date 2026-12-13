package com.geonwoo.budget.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.amount_won_signed_minus
import budget.shared.generated.resources.amount_won_signed_plus
import budget.shared.generated.resources.tx_transfer
import budget.shared.generated.resources.uncategorized
import org.jetbrains.compose.resources.stringResource
import com.geonwoo.budget.data.mapper.TransactionWithCategoryDomain
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.domain.model.localizedName
import com.geonwoo.budget.ui.theme.Expense
import com.geonwoo.budget.ui.theme.Income
import com.geonwoo.budget.util.dayOfWeekShortKo
import com.geonwoo.budget.util.formatMd
import com.geonwoo.budget.util.formatMoney
import kotlin.jvm.JvmName
import kotlinx.datetime.LocalDate

data class DailyGroup(
    val date: LocalDate,
    val items: List<TransactionWithCategoryDomain>,
    val income: Long,
    val expense: Long
)

@JvmName("groupByDayTop")
fun groupByDay(items: List<TransactionWithCategoryDomain>): List<DailyGroup> = items.groupByDay()

fun List<TransactionWithCategoryDomain>.groupByDay(): List<DailyGroup> {
    return groupBy { it.transaction.date }
        .entries
        .sortedByDescending { it.key }
        .map { (date, items) ->
            val income = items
                .filter { it.transaction.type == TransactionType.INCOME }
                .sumOf { it.transaction.amount }
            val expense = items
                .filter { it.transaction.type == TransactionType.EXPENSE }
                .sumOf { it.transaction.amount }
            DailyGroup(
                date = date,
                items = items,
                income = income,
                expense = expense
            )
        }
}

fun LazyListScope.transactionDailyList(
    groups: List<DailyGroup>,
    onClick: (Long) -> Unit
) {
    for (group in groups) {
        item(key = "h_${group.date}") {
            DayHeader(group = group)
        }
        item(key = "c_${group.date}") {
            DailyTransactionCard(items = group.items, onClick = onClick)
        }
    }
}

@Composable
fun DailyTransactionCard(
    items: List<TransactionWithCategoryDomain>,
    onClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape)
    ) {
        items.forEachIndexed { idx, row ->
            TransactionRow(
                row = row,
                onClick = { onClick(row.transaction.id) }
            )
            if (idx < items.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 68.dp, end = 16.dp),
                    thickness = 0.8.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
private fun DayHeader(group: DailyGroup) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = group.date.formatMd(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = group.date.dayOfWeekShortKo(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.weight(1f))
        if (group.income > 0) {
            Text(
                text = stringResource(Res.string.amount_won_signed_plus, formatMoney(group.income)),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = Income
            )
            Spacer(modifier = Modifier.width(10.dp))
        }
        if (group.expense > 0) {
            Text(
                text = stringResource(Res.string.amount_won_signed_minus, formatMoney(group.expense)),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = Expense
            )
        }
    }
}

@Composable
fun TransactionRow(
    row: TransactionWithCategoryDomain,
    onClick: () -> Unit
) {
    val color = when (row.transaction.type) {
        TransactionType.INCOME -> Income
        TransactionType.EXPENSE -> Expense
        TransactionType.TRANSFER -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val catColor = row.category?.let { Color(it.colorArgb) }
            ?: MaterialTheme.colorScheme.primary
        CategoryIcon(
            iconKey = row.category?.iconKey ?: "more",
            color = catColor,
            size = 40
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val title = row.category?.localizedName() ?: when (row.transaction.type) {
                TransactionType.TRANSFER -> stringResource(Res.string.tx_transfer)
                else -> stringResource(Res.string.uncategorized)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            val subText = listOfNotNull(
                row.account?.name?.takeIf { it.isNotBlank() },
                row.transaction.memo.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            if (subText.isNotEmpty()) {
                Text(
                    text = subText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
        val sign = when (row.transaction.type) {
            TransactionType.EXPENSE -> "-"
            TransactionType.INCOME -> "+"
            TransactionType.TRANSFER -> ""
        }
        Text(
            text = sign + formatMoney(row.transaction.amount),
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}
