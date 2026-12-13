package com.geonwoo.budget.ui.nav

import com.geonwoo.budget.util.toEpochDayLong
import kotlinx.datetime.LocalDate

object Routes {
    const val HOME = "home"
    const val CALENDAR = "calendar"
    const val STATS = "stats"
    const val ACCOUNTS = "accounts"
    const val MORE = "more"

    const val CATEGORIES = "categories"
    const val CATEGORY_EDIT = "category_edit?id={id}&type={type}"
    const val ACCOUNT_EDIT = "account_edit?id={id}"
    const val ACCOUNT_DETAIL = "account_detail/{id}"

    fun accountDetail(id: Long): String = "account_detail/$id"

    const val BUDGETS = "budgets"
    const val BUDGET_EDIT = "budget_edit?id={id}&categoryId={categoryId}"
    const val RECURRING = "recurring"
    const val RECURRING_EDIT = "recurring_edit?id={id}"
    const val SEARCH = "search"
    const val BACKUP = "backup"
    const val SECURITY = "security"
    const val THEME = "theme"
    const val NOTIFICATIONS = "notifications"

    const val TX_NEW = "tx_new?type={type}&date={date}"
    const val TX_EDIT = "tx_edit/{id}"

    fun categoryEdit(id: Long?, type: String): String {
        val idArg = id?.toString() ?: ""
        return "category_edit?id=$idArg&type=$type"
    }

    fun accountEdit(id: Long?): String {
        val idArg = id?.toString() ?: ""
        return "account_edit?id=$idArg"
    }

    fun budgetEdit(id: Long?, categoryId: Long?): String {
        val idArg = id?.toString() ?: ""
        val cArg = categoryId?.toString() ?: ""
        return "budget_edit?id=$idArg&categoryId=$cArg"
    }

    fun recurringEdit(id: Long?): String {
        val idArg = id?.toString() ?: ""
        return "recurring_edit?id=$idArg"
    }

    fun txNew(type: String, date: LocalDate? = null): String {
        val dateArg = date?.toEpochDayLong()?.toString() ?: ""
        return "tx_new?type=$type&date=$dateArg"
    }

    fun txEdit(id: Long): String = "tx_edit/$id"
}
