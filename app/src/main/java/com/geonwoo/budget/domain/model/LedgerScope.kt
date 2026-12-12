package com.geonwoo.budget.domain.model

import androidx.annotation.StringRes
import com.geonwoo.budget.R

enum class LedgerScope(val label: String, @StringRes val labelRes: Int) {
    ALLOWANCE("용돈", R.string.scope_allowance),
    LIVING("생활비", R.string.scope_living)
}
