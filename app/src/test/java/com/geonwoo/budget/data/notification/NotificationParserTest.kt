package com.geonwoo.budget.data.notification

import com.geonwoo.budget.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationParserTest {

    @Test
    fun `parses expense notification with comma-separated amount`() {
        val parsed = NotificationParser.parse(
            id = "n1",
            packageName = "com.shcard.smartpay",
            appLabel = "신한카드",
            title = "[Web발신] 신한카드 승인",
            text = "스타벅스 12,500원 일시불",
            receivedAt = 1000L
        )
        assertNotNull(parsed)
        assertEquals(12500L, parsed!!.amount)
        assertEquals(TransactionType.EXPENSE, parsed.type)
        assertEquals("신한카드 승인 스타벅스 일시불", parsed.memo)
    }

    @Test
    fun `parses income notification`() {
        val parsed = NotificationParser.parse(
            id = "n2",
            packageName = "com.kakaobank.channel",
            appLabel = "카카오뱅크",
            title = "입금 안내",
            text = "홍길동 50000원 입금",
            receivedAt = 2000L
        )
        assertNotNull(parsed)
        assertEquals(50000L, parsed!!.amount)
        assertEquals(TransactionType.INCOME, parsed.type)
    }

    @Test
    fun `treats withdrawal containing income keyword as expense`() {
        val parsed = NotificationParser.parse(
            id = "n3",
            packageName = "com.wooribank.smart",
            appLabel = "우리은행",
            title = "출금 알림",
            text = "입금계좌로 10,000원 출금",
            receivedAt = 3000L
        )
        assertNotNull(parsed)
        assertEquals(TransactionType.EXPENSE, parsed!!.type)
    }

    @Test
    fun `ignores non-financial or zero-amount notifications`() {
        assertFalse(NotificationParser.isLikelyFinancial("com.example.chat", "안녕 1000원"))
        assertTrue(NotificationParser.isLikelyFinancial("com.kakaopay.app", "카카오페이 1,000원"))

        assertNull(
            NotificationParser.parse(
                id = "n4",
                packageName = "com.example.chat",
                appLabel = "Chat",
                title = "메시지",
                text = "오늘 5시에 보자",
                receivedAt = 4000L
            )
        )
        assertNull(
            NotificationParser.parse(
                id = "n5",
                packageName = "com.kakaopay.app",
                appLabel = "카카오페이",
                title = "결제",
                text = "0원 결제",
                receivedAt = 5000L
            )
        )
    }
}
