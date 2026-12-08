package com.caprichooms.capricore.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.caprichooms.capricore.R

/**
 * Theme presets matching CapriCore v1.4.2's `apps/desktop/renderer/interface-theme.mjs`
 * and `apps/desktop/renderer/cyberpunk.css`.
 */
enum class CapriThemePreset(val id: String, val displayName: String) {
    CAPRI("capri", "Capri"),
    BLACKWALL("blackwall", "Blackwall"),
    AMETHYST("amethyst", "Amethyst"),
    OVERDRIVE("overdrive", "Overdrive"),
    CYBERPUNK_2077("cyberpunk-2077", "Cyberpunk 2077"),
}

@Immutable
data class CapriPalette(
    val preset: CapriThemePreset,
    val cyan: Color,
    val brightCyan: Color,
    val pink: Color,
    val background: Color,
    val deepBackdrop: Color,
    val panel: Color,
    val panelRaised: Color,
    val border: Color,
    val borderStrong: Color,
    val text: Color,
    val subtitleText: Color,
    val muted: Color,
    val gridLine: Color,
    val scanline: Color,
    val shadeMask: Color,
    val warningSurface: Color,
    val warningBorder: Color,
)

fun capriPaletteFor(preset: CapriThemePreset = CapriThemePreset.CAPRI): CapriPalette {
    return when (preset) {
        CapriThemePreset.CAPRI -> CapriPalette(
            preset = preset,
            cyan = Color(0xFF8EF5ED),
            brightCyan = Color(0xFFB3F6F3),
            pink = Color(0xFFFF3C68),
            background = Color(0xFF0C1D1B),
            deepBackdrop = Color(0xFF061019),
            panel = Color(0xD60B1D27),
            panelRaised = Color(0xEA10262E),
            border = Color(0x7080CBC8),
            borderStrong = Color(0xCC8EF5ED),
            text = Color(0xFFE1F6F5),
            subtitleText = Color(0xFFF8FBF6),
            muted = Color(0xFFB3C7D1),
            gridLine = Color(0x188EF5ED),
            scanline = Color(0x12000000),
            shadeMask = Color(0xA606121C),
            warningSurface = Color(0xFF351726),
            warningBorder = Color(0xFFFF779F),
        )

        CapriThemePreset.BLACKWALL -> CapriPalette(
            preset = preset,
            cyan = Color(0xFFF8879D),
            brightCyan = Color(0xFFFFA8BA),
            pink = Color(0xFFC364F5),
            background = Color(0xFF1F0A0F),
            deepBackdrop = Color(0xFF12060A),
            panel = Color(0xD62A0D14),
            panelRaised = Color(0xEA36111B),
            border = Color(0x78C85A72),
            borderStrong = Color(0xCCF8879D),
            text = Color(0xFFF7E4E8),
            subtitleText = Color(0xFFFBF6F7),
            muted = Color(0xFFD6B5BD),
            gridLine = Color(0x18F8879D),
            scanline = Color(0x14000000),
            shadeMask = Color(0xAD140509),
            warningSurface = Color(0xFF3D1320),
            warningBorder = Color(0xFFFF5C8A),
        )

        CapriThemePreset.AMETHYST -> CapriPalette(
            preset = preset,
            cyan = Color(0xFFBA90F5),
            brightCyan = Color(0xFFD5B8FF),
            pink = Color(0xFF42F5D7),
            background = Color(0xFF140D20),
            deepBackdrop = Color(0xFF0B0714),
            panel = Color(0xD61C1230),
            panelRaised = Color(0xEA251840),
            border = Color(0x759268CC),
            borderStrong = Color(0xCCBA90F5),
            text = Color(0xFFEDE5F9),
            subtitleText = Color(0xFFF7F4FC),
            muted = Color(0xFFC4B8D8),
            gridLine = Color(0x18BA90F5),
            scanline = Color(0x12000000),
            shadeMask = Color(0xA80C0717),
            warningSurface = Color(0xFF351726),
            warningBorder = Color(0xFFFF779F),
        )

        CapriThemePreset.OVERDRIVE -> CapriPalette(
            preset = preset,
            cyan = Color(0xFFF5D45C),
            brightCyan = Color(0xFFFFE585),
            pink = Color(0xFFFF407B),
            background = Color(0xFF1E1A09),
            deepBackdrop = Color(0xFF120F05),
            panel = Color(0xD629230C),
            panelRaised = Color(0xEA352E10),
            border = Color(0x75C9AE47),
            borderStrong = Color(0xCCF5D45C),
            text = Color(0xFFF8F3DD),
            subtitleText = Color(0xFFFDFBF2),
            muted = Color(0xFFD8D0AF),
            gridLine = Color(0x18F5D45C),
            scanline = Color(0x12000000),
            shadeMask = Color(0xAD141105),
            warningSurface = Color(0xFF351726),
            warningBorder = Color(0xFFFF779F),
        )

        CapriThemePreset.CYBERPUNK_2077 -> CapriPalette(
            preset = preset,
            cyan = Color(0xFF76EFE9),
            brightCyan = Color(0xFF9DF7F2),
            pink = Color(0xFFFA485A),
            background = Color(0xFF0C0E14),
            deepBackdrop = Color(0xFF07080C),
            panel = Color(0xDB2C0D12),
            panelRaised = Color(0xEB3B1018),
            border = Color(0x78E04657),
            borderStrong = Color(0xCC76EFE9),
            text = Color(0xFFE7F5F5),
            subtitleText = Color(0xFFF9FBFB),
            muted = Color(0xFFC2CFD3),
            gridLine = Color(0x1876EFE9),
            scanline = Color(0x16000000),
            shadeMask = Color(0xB3090A10),
            warningSurface = Color(0xFF3D1320),
            warningBorder = Color(0xFFFF779F),
        )
    }
}

val LocalCapriPalette = staticCompositionLocalOf { capriPaletteFor(CapriThemePreset.CAPRI) }

val Exo2FontFamily = FontFamily(
    Font(resId = R.font.exo2, weight = FontWeight.Normal),
    Font(resId = R.font.exo2, weight = FontWeight.Medium),
    Font(resId = R.font.exo2, weight = FontWeight.SemiBold),
    Font(resId = R.font.exo2, weight = FontWeight.Bold),
)

private val CapriTypography = Typography(
    titleMedium = TextStyle(
        fontFamily = Exo2FontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.5.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = Exo2FontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 23.sp,
        letterSpacing = 0.15.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = Exo2FontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = Exo2FontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.2.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = Exo2FontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 1.0.sp,
    ),
)

@Composable
fun CapriCoreTheme(
    preset: CapriThemePreset = CapriThemePreset.CAPRI,
    content: @Composable () -> Unit,
) {
    val palette = capriPaletteFor(preset)
    val colorScheme = darkColorScheme(
        primary = palette.cyan,
        onPrimary = palette.deepBackdrop,
        secondary = palette.pink,
        onSecondary = Color.White,
        background = palette.deepBackdrop,
        onBackground = palette.text,
        surface = palette.panel,
        onSurface = palette.text,
        surfaceVariant = palette.panelRaised,
        onSurfaceVariant = palette.muted,
        outline = palette.border,
        error = palette.warningBorder,
        onError = Color.White,
    )

    CompositionLocalProvider(LocalCapriPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CapriTypography,
            content = content,
        )
    }
}
