package com.geonwoo.budget.domain.model

import budget.shared.generated.resources.Res
import budget.shared.generated.resources.scope_allowance
import budget.shared.generated.resources.scope_living
import org.jetbrains.compose.resources.StringResource

enum class LedgerScope(val label: String, val labelRes: StringResource) {
    ALLOWANCE("용돈", Res.string.scope_allowance),
    LIVING("생활비", Res.string.scope_living)
}
