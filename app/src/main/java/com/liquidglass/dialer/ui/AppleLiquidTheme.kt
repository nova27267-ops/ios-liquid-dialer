package com.liquidglass.dialer.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liquidglass.dialer.data.GlassStyle
import com.liquidglass.dialer.data.ThemeMode

@Immutable
data class ApplePalette(
    val isDark: Boolean,
    val reduceTransparency: Boolean,
    val blurRadius: Dp,
    val pageBackground: Color,
    val groupedCardBg: Color,
    val separator: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val iosBlue: Color,
    val iosGreen: Color,
    val iosRed: Color,
    val hazeTint: Color,
    val glassRimStart: Color,
    val glassRimMid: Color,
    val glassRimEnd: Color,
    val glassLensFill: Color,
    val keyFill: Color,
    val keyPressedFill: Color,
    val keyRim: Color
)

@Composable
fun rememberApplePalette(
    themeMode: ThemeMode,
    glassStyle: GlassStyle,
    glassIntensity: Float = 0.55f,
    reduceTransparency: Boolean = false
): ApplePalette {
    val systemDark = isSystemInDarkTheme()
    val dark = when (themeMode) {
        ThemeMode.NIGHT -> true
        ThemeMode.DAY -> false
        ThemeMode.AUTO -> systemDark
    }
    val intensity = glassIntensity.coerceIn(0f, 1f)
    val tintedBoost = if (glassStyle == GlassStyle.TINTED) 0.22f else 0f
    val computedBlur = (14f + intensity * 20f).dp

    val animSpec = tween<Color>(durationMillis = 280)
    val pageBg by animateColorAsState(if (dark) Color(0xFF000000) else Color(0xFFF2F2F7), animSpec, label = "bg")
    val cardBg by animateColorAsState(if (dark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF), animSpec, label = "card")
    val sep by animateColorAsState(if (dark) Color(0xFF333336) else Color(0xFFE5E5EA), animSpec, label = "sep")
    val text1 by animateColorAsState(if (dark) Color(0xFFFFFFFF) else Color(0xFF000000), animSpec, label = "t1")
    val text2 by animateColorAsState(if (dark) Color(0xFF8E8E93) else Color(0xFF6E6E73), animSpec, label = "t2")

    val darkTintAlpha = if (reduceTransparency) 0.94f else (0.24f + intensity * 0.42f + tintedBoost).coerceIn(0.20f, 0.88f)
    val lightTintAlpha = if (reduceTransparency) 0.95f else (0.36f + intensity * 0.38f + tintedBoost).coerceIn(0.32f, 0.90f)

    val hazeTint by animateColorAsState(
        if (dark) Color(0xFF161618).copy(alpha = darkTintAlpha)
        else Color(0xFFFFFFFF).copy(alpha = lightTintAlpha),
        animSpec,
        label = "hazeTint"
    )

    return ApplePalette(
        isDark = dark,
        reduceTransparency = reduceTransparency,
        blurRadius = computedBlur,
        pageBackground = pageBg,
        groupedCardBg = cardBg,
        separator = sep,
        primaryText = text1,
        secondaryText = text2,
        iosBlue = if (dark) Color(0xFF0A84FF) else Color(0xFF007AFF),
        iosGreen = if (dark) Color(0xFF30D158) else Color(0xFF34C759),
        iosRed = if (dark) Color(0xFFFF453A) else Color(0xFFFF3B30),
        hazeTint = hazeTint,
        glassRimStart = if (dark) Color.White.copy(alpha = 0.48f) else Color.White.copy(alpha = 0.98f),
        glassRimMid = if (dark) Color.White.copy(alpha = 0.12f) else Color(0xFF94A3B8).copy(alpha = 0.28f),
        glassRimEnd = if (dark) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.88f),
        glassLensFill = if (dark) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.08f),
        keyFill = if (dark) Color(0xFF2C2C2E).copy(alpha = if (reduceTransparency) 0.96f else 0.72f)
                  else Color(0xFFE5E5EA).copy(alpha = if (reduceTransparency) 0.96f else 0.82f),
        keyPressedFill = if (dark) Color(0xFF636366) else Color(0xFFC7C7CC),
        keyRim = if (dark) Color.White.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.90f)
    )
}
