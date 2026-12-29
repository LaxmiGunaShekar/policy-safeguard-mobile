package com.policysafeguard.mobile.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object PsColors {
    val Obsidian = Color(0xFF0F172A)
    val DeepIndigo = Color(0xFF1E1B4B)
    val Indigo = Color(0xFF4F46E5)
    val IndigoLight = Color(0xFF6366F1)
    val IndigoSoft = Color(0xFFEEF2FF)
    val IndigoBorder = Color(0xFFC7D2FE)
    val IndigoMuted = Color(0xFFA5B4FC)

    val SurfaceBg = Color(0xFFF1F5F9)
    val CardWhite = Color(0xFFFFFFFF)
    val Border = Color(0xFFE2E8F0)
    val TextPrimary = Color(0xFF0F172A)
    val TextSecondary = Color(0xFF475569)
    val TextMuted = Color(0xFF64748B)

    val Safe = Color(0xFF10B981)
    val SafeDark = Color(0xFF065F46)
    val SafeBg = Color(0xFFF0FDF4)
    val SafeBorder = Color(0xFFBBF7D0)

    val Caution = Color(0xFFF59E0B)
    val CautionDark = Color(0xFF92400E)
    val CautionBg = Color(0xFFFFFBEB)
    val CautionBorder = Color(0xFFFDE68A)

    val Danger = Color(0xFFEF4444)
    val DangerDark = Color(0xFF991B1B)
    val DangerBg = Color(0xFFFEF2F2)
    val DangerBorder = Color(0xFFFECACA)
}

private val LightColors = lightColorScheme(
    primary = PsColors.Indigo,
    onPrimary = Color.White,
    secondary = PsColors.Obsidian,
    onSecondary = Color.White,
    background = PsColors.SurfaceBg,
    onBackground = PsColors.TextPrimary,
    surface = PsColors.CardWhite,
    onSurface = PsColors.TextPrimary,
    error = PsColors.Danger,
    outline = PsColors.Border
)

@Composable
fun PolicySafeguardTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content
    )
}
