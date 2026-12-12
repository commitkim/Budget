package com.geonwoo.budget.domain.model

import java.util.Locale

object CategoryNameLocalizer {
    private val pairs: List<Pair<String, String>> = listOf(
        // Expense
        "식비" to "Food",
        "배달/야식" to "Delivery",
        "카페/간식" to "Cafe & Snacks",
        "편의점" to "Convenience",
        "술" to "Drinks",
        "마트/생필품" to "Groceries",
        "쇼핑" to "Shopping",
        "의류/패션" to "Clothing",
        "가전/가구" to "Home Goods",
        "교통" to "Transit",
        "차량/주유" to "Car & Fuel",
        "주거/관리비" to "Housing",
        "통신/인터넷" to "Telecom",
        "공과금/세금" to "Utilities & Tax",
        "보험/금융" to "Insurance",
        "구독/OTT" to "Subscriptions",
        "의료/건강" to "Health",
        "운동/취미" to "Fitness & Hobby",
        "문화/여가" to "Entertainment",
        "교육/도서" to "Education",
        "육아/가족" to "Family",
        "반려동물" to "Pets",
        "여행/숙박" to "Travel",
        "모임/회비" to "Social",
        "경조/선물" to "Gifts",
        "미용" to "Beauty",
        "기부/후원" to "Charity",
        "기타" to "Other",
        // Income
        "급여" to "Salary",
        "부수입/알바" to "Side Income",
        "용돈" to "Allowance",
        "보너스" to "Bonus",
        "이자/투자" to "Interest",
        "배당/분배금" to "Dividends",
        "중고거래" to "Resale",
        "정산/더치페이" to "Reimbursement",
        "환급/캐시백" to "Cashback",
        "기타수입" to "Other Income",
    )

    private val koToEn: Map<String, String> = pairs.toMap()
    private val enToKo: Map<String, String> = pairs.associate { (ko, en) -> en to ko }

    fun resolve(name: String, isKorean: Boolean = Locale.getDefault().language == "ko"): String =
        if (isKorean) enToKo[name] ?: name else koToEn[name] ?: name
}

fun Category.localizedName(isKorean: Boolean = Locale.getDefault().language == "ko"): String =
    CategoryNameLocalizer.resolve(name, isKorean)
