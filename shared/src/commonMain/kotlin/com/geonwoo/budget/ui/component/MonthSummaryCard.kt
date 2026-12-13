package com.geonwoo.budget.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import budget.shared.generated.resources.Res
import budget.shared.generated.resources.home_balance
import budget.shared.generated.resources.home_expense
import budget.shared.generated.resources.home_income
import org.jetbrains.compose.resources.stringResource
import com.geonwoo.budget.ui.theme.Expense
import com.geonwoo.budget.ui.theme.Income
import com.geonwoo.budget.util.formatMoney

@Composable
fun MonthSummaryCard(
    income: Long,
    expense: Long,
    modifier: Modifier = Modifier
) {
    val total = income - expense
    val shape = RoundedCornerShape(20.dp)
    val cardBg = MaterialTheme.colorScheme.surfaceContainer
    val tintTop = MaterialTheme.colorScheme.primary.copy(alpha = 0.07f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(cardBg)
            .background(Brush.verticalGradient(listOf(tintTop, Color.Transparent)))
            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape)
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SummaryItem(
            label = stringResource(Res.string.home_income),
            amount = income,
            color = Income,
            modifier = Modifier.weight(1f)
        )
        VerticalDivider()
        SummaryItem(
            label = stringResource(Res.string.home_expense),
            amount = expense,
            color = Expense,
            modifier = Modifier.weight(1f)
        )
        VerticalDivider()
        SummaryItem(
            label = stringResource(Res.string.home_balance),
            amount = total,
            color = if (total >= 0) MaterialTheme.colorScheme.onSurface else Expense,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SummaryItem(
    label: String,
    amount: Long,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = formatMoney(amount),
            style = MaterialTheme.typography.titleLarge.copy(
                fontFeatureSettings = "tnum"
            ),
            color = color
        )
    }
}

@Composable
private fun VerticalDivider() {
    Spacer(
        modifier = Modifier
            .padding(horizontal = 6.dp)
            .width(1.dp)
            .height(28.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}
