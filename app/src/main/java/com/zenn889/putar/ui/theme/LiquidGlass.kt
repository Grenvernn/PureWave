package com.zenn889.putar.ui.theme

import androidx.compose.foundation.background
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

internal val LocalLiquidGlass = staticCompositionLocalOf { false }

private val glassReflection = Brush.linearGradient(
    0f to Color(0x409DEBF2),
    0.38f to Color(0x0DADEBFA),
    0.65f to Color.Transparent,
    1f to Color(0x339DADFF)
)

internal fun Modifier.glassReflection(enabled: Boolean): Modifier =
    if (enabled) background(glassReflection) else this
