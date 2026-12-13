package com.geonwoo.budget.ui.util

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

sealed interface UiText {
    data class Plain(val value: String) : UiText
    data class Res(
        val res: StringResource,
        val args: List<Any> = emptyList(),
    ) : UiText {
        constructor(res: StringResource, vararg args: Any) : this(res, args.toList())
    }
}

@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Plain -> value
    is UiText.Res -> if (args.isEmpty()) {
        stringResource(res)
    } else {
        stringResource(res, *args.toTypedArray())
    }
}

suspend fun UiText.resolveString(): String = when (this) {
    is UiText.Plain -> value
    is UiText.Res -> if (args.isEmpty()) {
        getString(res)
    } else {
        getString(res, *args.toTypedArray())
    }
}
