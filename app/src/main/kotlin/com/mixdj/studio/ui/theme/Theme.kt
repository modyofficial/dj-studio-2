package com.mixdj.studio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.mixdj.studio.core.AppAccent

object StudioColors {
    val Void = Color(0xFF050507)
    val Surface = Color(0xFF0C0C11)
    val SurfaceAlt = Color(0xFF13131B)
    val Card = Color(0xFF161620)
    val CardElevated = Color(0xFF1E1E2B)
    val Border = Color(0xFF28283A)
    val BorderSoft = Color(0xFF1E1E2C)
    val TextPrimary = Color(0xFFF5F7FA)
    val TextSecondary = Color(0xFF9EA5B8)
    val TextMuted = Color(0xFF676E82)
    val Success = Color(0xFF22C55E)
    val Warning = Color(0xFFF59E0B)
    val Danger = Color(0xFFEF4444)
}

data class StudioAccentPalette(
    val primary: Color,
    val secondary: Color,
    val primarySoft: Color,
    val secondarySoft: Color,
)

val LocalStudioAccent = staticCompositionLocalOf {
    StudioAccentPalette(
        primary = Color(0xFFFF2A36),
        secondary = Color(0xFF00D4FF),
        primarySoft = Color(0x28FF2A36),
        secondarySoft = Color(0x2400D4FF),
    )
}

@Composable
fun MixDjStudioTheme(
    accent: AppAccent = AppAccent.CYBER_CRIMSON,
    content: @Composable () -> Unit,
) {
    val primary = Color(accent.primaryHex)
    val secondary = Color(accent.secondaryHex)
    val palette = StudioAccentPalette(
        primary = primary,
        secondary = secondary,
        primarySoft = primary.copy(alpha = 0.16f),
        secondarySoft = secondary.copy(alpha = 0.14f),
    )
    val scheme = darkColorScheme(
        primary = primary,
        secondary = secondary,
        tertiary = secondary,
        background = StudioColors.Void,
        surface = StudioColors.Surface,
        surfaceVariant = StudioColors.Card,
        onPrimary = Color.White,
        onSecondary = Color(0xFF050507),
        onBackground = StudioColors.TextPrimary,
        onSurface = StudioColors.TextPrimary,
        onSurfaceVariant = StudioColors.TextSecondary,
        outline = StudioColors.Border,
    )
    CompositionLocalProvider(LocalStudioAccent provides palette) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
