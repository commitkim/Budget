package com.geonwoo.budget.data.notification

import com.geonwoo.budget.domain.model.TransactionType
import kotlinx.serialization.Serializable

@Serializable
data class PendingNotificationTx(
    val id: String,
    val packageName: String,
    val appLabel: String,
    val rawText: String,
    val amount: Long,
    val memo: String,
    val type: TransactionType,
    val receivedAt: Long
)

object NotificationParser {
    private val amountRegex = Regex("""([0-9]{1,3}(?:,[0-9]{3})+|[0-9]+)\s*원""")
    private val keywordsExpense = listOf("결제", "승인", "출금", "이체", "사용", "체크", "신용", "일시불")
    private val keywordsIncome = listOf("입금", "급여", "환급", "적립", "캐시백")

    private val knownPrefixes = setOf(
        "com.kakaopay", "com.naverfin", "viva.republica.toss", "com.shcard", "com.kbcard",
        "com.hyundaicard", "com.samsung", "com.shinhan", "com.kbankwith", "com.kakaobank",
        "com.nonghyup", "com.wooribank", "com.hana", "com.ibk", "net.ib.android.smcard",
        "com.lcacApp", "com.lotte"
    )

    fun isLikelyFinancial(packageName: String, fullText: String): Boolean {
        val hasAmount = amountRegex.containsMatchIn(fullText)
        if (!hasAmount) return false
        val hasKeyword = keywordsExpense.any { fullText.contains(it) } ||
            keywordsIncome.any { fullText.contains(it) }
        val knownApp = knownPrefixes.any { packageName.startsWith(it) }
        return hasKeyword || knownApp
    }

    fun parse(
        id: String,
        packageName: String,
        appLabel: String,
        title: String,
        text: String,
        receivedAt: Long
    ): PendingNotificationTx? {
        val combined = listOf(title, text).filter { it.isNotBlank() }.joinToString(" ")
        if (!isLikelyFinancial(packageName, combined)) return null

        val match = amountRegex.find(combined) ?: return null
        val amount = match.groupValues[1].replace(",", "").toLongOrNull() ?: return null
        if (amount <= 0L) return null

        val type = if (keywordsIncome.any { combined.contains(it) } && !combined.contains("출금")) {
            TransactionType.INCOME
        } else {
            TransactionType.EXPENSE
        }

        val cleanedMemo = combined
            .replace(match.value, "")
            .replace(Regex("""\[.*?]"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(40)
            .ifBlank { appLabel }

        return PendingNotificationTx(
            id = id,
            packageName = packageName,
            appLabel = appLabel,
            rawText = combined.take(160),
            amount = amount,
            memo = cleanedMemo,
            type = type,
            receivedAt = receivedAt
        )
    }
}
