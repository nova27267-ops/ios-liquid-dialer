package com.liquidglass.dialer.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.liquidglass.dialer.data.GlassStyle
import com.liquidglass.dialer.data.ThemeMode

@Immutable
data class ApplePalette(
    val isDark: Boolean,
    val pageBackground: Color,
    val groupedCardBg: Color,
    val separator: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val iosBlue: Color,
    val iosGreen: Color,
    val iosRed: Color,
    val glassTop: Color,
    val glassMid: Color,
    val glassBot: Color,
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
    glassStyle: GlassStyle
): ApplePalette {
    val systemDark = isSystemInDarkTheme()
    val dark = when (themeMode) {
        ThemeMode.NIGHT -> true
        ThemeMode.DAY -> false
        ThemeMode.AUTO -> systemDark
    }
    val tinted = glassStyle == GlassStyle.TINTED

    return if (dark) {
        ApplePalette(
            isDark = true,
            pageBackground = Color(0xFF000000),
            groupedCardBg = Color(0xFF1C1C1E),
            separator = Color(0xFF38383A),
            primaryText = Color(0xFFFFFFFF),
            secondaryText = Color(0xFF8E8E93),
            iosBlue = Color(0xFF0A84FF),
            iosGreen = Color(0xFF30D158),
            iosRed = Color(0xFFFF453A),
            glassTop = Color(0xFF2C2C2E).copy(alpha = if (tinted) 0.92f else 0.72f),
            glassMid = Color(0xFF1C1C1E).copy(alpha = if (tinted) 0.88f else 0.62f),
            glassBot = Color(0xFF2C2C2E).copy(alpha = if (tinted) 0.90f else 0.68f),
            glassRimStart = Color.White.copy(alpha = 0.44f),
            glassRimMid = Color.White.copy(alpha = 0.10f),
            glassRimEnd = Color.White.copy(alpha = 0.24f),
            glassLensFill = Color.White.copy(alpha = 0.18f),
            keyFill = Color(0xFF2C2C2E).copy(alpha = if (tinted) 0.94f else 0.80f),
            keyPressedFill = Color(0xFF636366),
            keyRim = Color.White.copy(alpha = 0.22f)
        )
    } else {
        ApplePalette(
            isDark = false,
            pageBackground = Color(0xFFFFFFFF),
            groupedCardBg = Color(0xFFF2F2F7),
            separator = Color(0xFFE5E5EA),
            primaryText = Color(0xFF000000),
            secondaryText = Color(0xFF6E6E73),
            iosBlue = Color(0xFF007AFF),
            iosGreen = Color(0xFF34C759),
            iosRed = Color(0xFFFF3B30),
            glassTop = Color.White.copy(alpha = if (tinted) 0.96f else 0.82f),
            glassMid = Color(0xFFF2F2F7).copy(alpha = if (tinted) 0.92f else 0.72f),
            glassBot = Color.White.copy(alpha = if (tinted) 0.95f else 0.78f),
            glassRimStart = Color.White.copy(alpha = 0.98f),
            glassRimMid = Color(0xFFCBD5E1).copy(alpha = 0.45f),
            glassRimEnd = Color.White.copy(alpha = 0.90f),
            glassLensFill = Color(0xFF000000).copy(alpha = 0.08f),
            keyFill = Color(0xFFE5E5EA).copy(alpha = if (tinted) 0.96f else 0.84f),
            keyPressedFill = Color(0xFFC7C7CC),
            keyRim = Color.White.copy(alpha = 0.88f)
        )
    }
}
