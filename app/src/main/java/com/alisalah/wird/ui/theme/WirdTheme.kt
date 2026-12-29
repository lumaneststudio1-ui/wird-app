package com.alisalah.wird.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.alisalah.wird.R
import com.alisalah.wird.data.model.WirdPalette
import com.alisalah.wird.data.model.WirdThemeMode

val UiFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Bold)
)

val DhikrFontFamily = FontFamily(
    Font(R.font.amiri_regular, FontWeight.Normal),
    Font(R.font.amiri_bold, FontWeight.Bold)
)

val QuranFontFamily = FontFamily(
    Font(R.font.amiri_quran, FontWeight.Normal)
)

data class WirdExtraColors(
    val goldAccent: Color,
    val softSurface: Color,
    val subtleBorder: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val onHero: Color
)

val LocalWirdExtraColors = staticCompositionLocalOf {
    WirdExtraColors(
        goldAccent = Color(0xFF9A7B4F),
        softSurface = Color(0xFFEFECE4),
        subtleBorder = Color(0xFFD8D2C5),
        successContainer = Color(0xFFDCEEE5),
        onSuccessContainer = Color(0xFF144536),
        heroStart = Color(0xFF184A3B),
        heroEnd = Color(0xFF235D4B),
        onHero = Color(0xFFF7F5F0)
    )
}

private val SakinaLightScheme = lightColorScheme(
    primary = Color(0xFF1B5E4A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD8EBE3),
    onPrimaryContainer = Color(0xFF0E3529),
    secondary = Color(0xFF7A6A4F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEAE2D3),
    onSecondaryContainer = Color(0xFF332A1C),
    background = Color(0xFFF7F5F0),
    onBackground = Color(0xFF1B1F1D),
    surface = Color(0xFFF0EDE5),
    onSurface = Color(0xFF1B1F1D),
    surfaceVariant = Color(0xFFE6E1D6),
    onSurfaceVariant = Color(0xFF565E5A),
    outline = Color(0xFFD5CFC1),
    outlineVariant = Color(0xFFE3DEC8)
)

private val SakinaDarkScheme = darkColorScheme(
    primary = Color(0xFF83CEAE),
    onPrimary = Color(0xFF0A241B),
    primaryContainer = Color(0xFF1C3B30),
    onPrimaryContainer = Color(0xFFD3F2E4),
    secondary = Color(0xFFCBB68E),
    onSecondary = Color(0xFF2A2112),
    secondaryContainer = Color(0xFF342C1E),
    onSecondaryContainer = Color(0xFFECE0C8),
    background = Color(0xFF0F1412),
    onBackground = Color(0xFFEDEBE6),
    surface = Color(0xFF161D1A),
    onSurface = Color(0xFFEDEBE6),
    surfaceVariant = Color(0xFF202A25),
    onSurfaceVariant = Color(0xFFA0ABA5),
    outline = Color(0xFF2D3A34),
    outlineVariant = Color(0xFF212B27)
)

private val MidadLightScheme = lightColorScheme(
    primary = Color(0xFF18181B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE6E4DE),
    onPrimaryContainer = Color(0xFF111113),
    secondary = Color(0xFF9A7B4F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEFE7D8),
    onSecondaryContainer = Color(0xFF362A18),
    background = Color(0xFFFAF9F6),
    onBackground = Color(0xFF111113),
    surface = Color(0xFFF2F0EB),
    onSurface = Color(0xFF111113),
    surfaceVariant = Color(0xFFE8E5DE),
    onSurfaceVariant = Color(0xFF595960),
    outline = Color(0xFFDAD6CD),
    outlineVariant = Color(0xFFE6E3DC)
)

private val MidadDarkScheme = darkColorScheme(
    primary = Color(0xFFF4F4F5),
    onPrimary = Color(0xFF09090B),
    primaryContainer = Color(0xFF232329),
    onPrimaryContainer = Color(0xFFF4F4F5),
    secondary = Color(0xFFD4B37A),
    onSecondary = Color(0xFF241B0D),
    secondaryContainer = Color(0xFF2B2418),
    onSecondaryContainer = Color(0xFFF1E2C4),
    background = Color(0xFF09090B),
    onBackground = Color(0xFFFAFAFA),
    surface = Color(0xFF121215),
    onSurface = Color(0xFFFAFAFA),
    surfaceVariant = Color(0xFF1C1C21),
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0xFF29292F),
    outlineVariant = Color(0xFF1F1F24)
)

private val SaharLightScheme = lightColorScheme(
    primary = Color(0xFF243B55),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD8E3EE),
    onPrimaryContainer = Color(0xFF102235),
    secondary = Color(0xFFA0784D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEEE4D6),
    onSecondaryContainer = Color(0xFF382716),
    background = Color(0xFFF6F4EF),
    onBackground = Color(0xFF17212D),
    surface = Color(0xFFEDEAE2),
    onSurface = Color(0xFF17212D),
    surfaceVariant = Color(0xFFE3DFD4),
    onSurfaceVariant = Color(0xFF535E6C),
    outline = Color(0xFFD3CEC1),
    outlineVariant = Color(0xFFE2DDD1)
)

private val SaharDarkScheme = darkColorScheme(
    primary = Color(0xFF98B9DC),
    onPrimary = Color(0xFF0B1A2B),
    primaryContainer = Color(0xFF1D2E42),
    onPrimaryContainer = Color(0xFFDCE9F7),
    secondary = Color(0xFFD8B68A),
    onSecondary = Color(0xFF291D0F),
    secondaryContainer = Color(0xFF33281B),
    onSecondaryContainer = Color(0xFFF2E2CC),
    background = Color(0xFF0D131C),
    onBackground = Color(0xFFEEF0F4),
    surface = Color(0xFF141D29),
    onSurface = Color(0xFFEEF0F4),
    surfaceVariant = Color(0xFF1D2939),
    onSurfaceVariant = Color(0xFF97A5B8),
    outline = Color(0xFF2A384B),
    outlineVariant = Color(0xFF1F2B3C)
)

private fun colorSchemeFor(palette: WirdPalette, dark: Boolean): ColorScheme = when (palette) {
    WirdPalette.SAKINA -> if (dark) SakinaDarkScheme else SakinaLightScheme
    WirdPalette.MIDAD -> if (dark) MidadDarkScheme else MidadLightScheme
    WirdPalette.SAHAR -> if (dark) SaharDarkScheme else SaharLightScheme
}

private fun extraColorsFor(palette: WirdPalette, dark: Boolean): WirdExtraColors = when (palette) {
    WirdPalette.SAKINA -> if (dark) {
        WirdExtraColors(
            goldAccent = Color(0xFFCBB68E),
            softSurface = Color(0xFF161D1A),
            subtleBorder = Color(0xFF28342F),
            successContainer = Color(0xFF1B3A2E),
            onSuccessContainer = Color(0xFF9EE0C2),
            heroStart = Color(0xFF162C24),
            heroEnd = Color(0xFF1D3A30),
            onHero = Color(0xFFF1EFEA)
        )
    } else {
        WirdExtraColors(
            goldAccent = Color(0xFF8C754F),
            softSurface = Color(0xFFF0EDE5),
            subtleBorder = Color(0xFFDDD7C9),
            successContainer = Color(0xFFD8EFE4),
            onSuccessContainer = Color(0xFF134636),
            heroStart = Color(0xFF194C3C),
            heroEnd = Color(0xFF256450),
            onHero = Color(0xFFF7F5F0)
        )
    }
    WirdPalette.MIDAD -> if (dark) {
        WirdExtraColors(
            goldAccent = Color(0xFFD4B37A),
            softSurface = Color(0xFF121215),
            subtleBorder = Color(0xFF25252B),
            successContainer = Color(0xFF1E2923),
            onSuccessContainer = Color(0xFFB5E3C7),
            heroStart = Color(0xFF151519),
            heroEnd = Color(0xFF1E1E24),
            onHero = Color(0xFFFAFAFA)
        )
    } else {
        WirdExtraColors(
            goldAccent = Color(0xFF9A7B4F),
            softSurface = Color(0xFFF2F0EB),
            subtleBorder = Color(0xFFE0DDD5),
            successContainer = Color(0xFFE2ECE6),
            onSuccessContainer = Color(0xFF183C2E),
            heroStart = Color(0xFF18181B),
            heroEnd = Color(0xFF2A2A30),
            onHero = Color(0xFFFAF9F6)
        )
    }
    WirdPalette.SAHAR -> if (dark) {
        WirdExtraColors(
            goldAccent = Color(0xFFD8B68A),
            softSurface = Color(0xFF141D29),
            subtleBorder = Color(0xFF253346),
            successContainer = Color(0xFF19303B),
            onSuccessContainer = Color(0xFFA7D9D2),
            heroStart = Color(0xFF152233),
            heroEnd = Color(0xFF1E3148),
            onHero = Color(0xFFF0F2F6)
        )
    } else {
        WirdExtraColors(
            goldAccent = Color(0xFFA0784D),
            softSurface = Color(0xFFEDEAE2),
            subtleBorder = Color(0xFFDBD6C9),
            successContainer = Color(0xFFDCEAE7),
            onSuccessContainer = Color(0xFF1B4540),
            heroStart = Color(0xFF1E3249),
            heroEnd = Color(0xFF2C4766),
            onHero = Color(0xFFF6F4EF)
        )
    }
}

private val WirdTypography = Typography(
    displaySmall = TextStyle(fontFamily = UiFontFamily, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontFamily = UiFontFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 34.sp),
    headlineSmall = TextStyle(fontFamily = UiFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 29.sp),
    titleLarge = TextStyle(fontFamily = UiFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = UiFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontFamily = UiFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 21.sp),
    bodyLarge = TextStyle(fontFamily = UiFontFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = UiFontFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontFamily = UiFontFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = UiFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = UiFontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = UiFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 15.sp)
)

@Composable
fun WirdTheme(
    palette: WirdPalette,
    themeMode: WirdThemeMode,
    content: @Composable (isDark: Boolean) -> Unit
) {
    val isDark = when (themeMode) {
        WirdThemeMode.SYSTEM -> isSystemInDarkTheme()
        WirdThemeMode.LIGHT -> false
        WirdThemeMode.DARK -> true
    }
    val scheme = colorSchemeFor(palette, isDark)
    val extras = extraColorsFor(palette, isDark)

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalWirdExtraColors provides extras
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = WirdTypography
        ) {
            content(isDark)
        }
    }
}
