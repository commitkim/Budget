package com.geonwoo.budget.util

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource

@Composable
fun stringRes(resource: StringResource): String =
    org.jetbrains.compose.resources.stringResource(resource)

@Composable
fun stringRes(resource: StringResource, vararg formatArgs: Any): String =
    org.jetbrains.compose.resources.stringResource(resource, *formatArgs)
