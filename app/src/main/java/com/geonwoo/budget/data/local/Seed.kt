package com.geonwoo.budget.data.local

import androidx.compose.ui.graphics.Color
import com.geonwoo.budget.data.local.entity.AccountEntity
import com.geonwoo.budget.data.local.entity.CategoryEntity
import com.geonwoo.budget.domain.model.AccountType
import com.geonwoo.budget.domain.model.TransactionType
import com.geonwoo.budget.ui.theme.CatBlue
import com.geonwoo.budget.ui.theme.CatBrown
import com.geonwoo.budget.ui.theme.CatCoral
import com.geonwoo.budget.ui.theme.CatGraphite
import com.geonwoo.budget.ui.theme.CatGray
import com.geonwoo.budget.ui.theme.CatGreen
import com.geonwoo.budget.ui.theme.CatIndigo
import com.geonwoo.budget.ui.theme.CatLavender
import com.geonwoo.budget.ui.theme.CatMint
import com.geonwoo.budget.ui.theme.CatNavy
import com.geonwoo.budget.ui.theme.CatOlive
import com.geonwoo.budget.ui.theme.CatOrange
import com.geonwoo.budget.ui.theme.CatPeach
import com.geonwoo.budget.ui.theme.CatPink
import com.geonwoo.budget.ui.theme.CatPurple
import com.geonwoo.budget.ui.theme.CatRed
import com.geonwoo.budget.ui.theme.CatTeal
import com.geonwoo.budget.ui.theme.CatYellow

import java.util.Locale

object Seed {
    fun defaultCategories(isKorean: Boolean = Locale.getDefault().language == "ko"): List<CategoryEntity> {
        val expenseItems = if (isKorean) {
            listOf(
                Triple("식비", "restaurant", CatOrange),
                Triple("배달/야식", "delivery", CatCoral),
                Triple("카페/간식", "cafe", CatBrown),
                Triple("편의점", "store", CatMint),
                Triple("술", "bar", CatPurple),
                Triple("마트/생필품", "grocery", CatGreen),
                Triple("쇼핑", "shopping", CatPink),
                Triple("의류/패션", "clothes", CatLavender),
                Triple("가전/가구", "furniture", CatGraphite),
                Triple("교통", "transport", CatBlue),
                Triple("차량/주유", "car", CatNavy),
                Triple("주거/관리비", "home", CatOlive),
                Triple("통신/인터넷", "wifi", CatIndigo),
                Triple("공과금/세금", "utility", CatYellow),
                Triple("보험/금융", "shield", CatTeal),
                Triple("구독/OTT", "subscription", CatRed),
                Triple("의료/건강", "health", CatCoral),
                Triple("운동/취미", "fitness", CatGreen),
                Triple("문화/여가", "movie", CatPurple),
                Triple("교육/도서", "school", CatBlue),
                Triple("육아/가족", "child", CatPeach),
                Triple("반려동물", "pets", CatBrown),
                Triple("여행/숙박", "flight", CatTeal),
                Triple("모임/회비", "group", CatIndigo),
                Triple("경조/선물", "gift", CatPink),
                Triple("미용", "spa", CatLavender),
                Triple("기부/후원", "favorite", CatRed),
                Triple("기타", "more", CatGray)
            )
        } else {
            listOf(
                Triple("Food", "restaurant", CatOrange),
                Triple("Delivery", "delivery", CatCoral),
                Triple("Cafe & Snacks", "cafe", CatBrown),
                Triple("Convenience", "store", CatMint),
                Triple("Drinks", "bar", CatPurple),
                Triple("Groceries", "grocery", CatGreen),
                Triple("Shopping", "shopping", CatPink),
                Triple("Clothing", "clothes", CatLavender),
                Triple("Home Goods", "furniture", CatGraphite),
                Triple("Transit", "transport", CatBlue),
                Triple("Car & Fuel", "car", CatNavy),
                Triple("Housing", "home", CatOlive),
                Triple("Telecom", "wifi", CatIndigo),
                Triple("Utilities & Tax", "utility", CatYellow),
                Triple("Insurance", "shield", CatTeal),
                Triple("Subscriptions", "subscription", CatRed),
                Triple("Health", "health", CatCoral),
                Triple("Fitness & Hobby", "fitness", CatGreen),
                Triple("Entertainment", "movie", CatPurple),
                Triple("Education", "school", CatBlue),
                Triple("Family", "child", CatPeach),
                Triple("Pets", "pets", CatBrown),
                Triple("Travel", "flight", CatTeal),
                Triple("Social", "group", CatIndigo),
                Triple("Gifts", "gift", CatPink),
                Triple("Beauty", "spa", CatLavender),
                Triple("Charity", "favorite", CatRed),
                Triple("Other", "more", CatGray)
            )
        }.mapIndexed { index, (name, iconKey, color) ->
            CategoryEntity(
                name = name,
                type = TransactionType.EXPENSE,
                colorArgb = color.toArgbInt(),
                iconKey = iconKey,
                sortOrder = index,
                isDefault = true
            )
        }

        val incomeItems = if (isKorean) {
            listOf(
                Triple("급여", "wallet", CatBlue),
                Triple("부수입/알바", "money", CatTeal),
                Triple("용돈", "savings", CatGreen),
                Triple("보너스", "star", CatYellow),
                Triple("이자/투자", "trending", CatIndigo),
                Triple("배당/분배금", "bank", CatNavy),
                Triple("중고거래", "sell", CatOrange),
                Triple("정산/더치페이", "group", CatMint),
                Triple("환급/캐시백", "card", CatCoral),
                Triple("기타수입", "more", CatGray)
            )
        } else {
            listOf(
                Triple("Salary", "wallet", CatBlue),
                Triple("Side Income", "money", CatTeal),
                Triple("Allowance", "savings", CatGreen),
                Triple("Bonus", "star", CatYellow),
                Triple("Interest", "trending", CatIndigo),
                Triple("Dividends", "bank", CatNavy),
                Triple("Resale", "sell", CatOrange),
                Triple("Reimbursement", "group", CatMint),
                Triple("Cashback", "card", CatCoral),
                Triple("Other Income", "more", CatGray)
            )
        }.mapIndexed { index, (name, iconKey, color) ->
            CategoryEntity(
                name = name,
                type = TransactionType.INCOME,
                colorArgb = color.toArgbInt(),
                iconKey = iconKey,
                sortOrder = index,
                isDefault = true
            )
        }

        return expenseItems + incomeItems
    }

    fun defaultAccounts(isKorean: Boolean = Locale.getDefault().language == "ko"): List<AccountEntity> {
        return listOf(
            AccountEntity(
                id = 1L,
                name = if (isKorean) "현금" else "Cash",
                type = AccountType.CASH,
                initialBalance = 0L,
                colorArgb = CatGreen.toArgbInt(),
                iconKey = "wallet",
                sortOrder = 0,
                isArchived = false
            )
        )
    }
}

private fun Color.toArgbInt(): Int {
    return android.graphics.Color.argb(
        (alpha * 255).toInt().coerceIn(0, 255),
        (red * 255).toInt().coerceIn(0, 255),
        (green * 255).toInt().coerceIn(0, 255),
        (blue * 255).toInt().coerceIn(0, 255)
    )
}
