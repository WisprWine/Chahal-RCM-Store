@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.ledgerops.counter.core.designsystem

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ledgerops.counter.R

enum class ThemePreference { SYSTEM, LIGHT, DARK }
enum class AppLanguage { EN, PA }

@Immutable
data class AppColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceSubtle: Color,
    val surfaceHairline: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkSubtle: Color,
    val primary: Color,
    val primaryInk: Color,
    val primarySoft: Color,
    val secondary: Color,
    val secondaryInk: Color,
    val secondarySoft: Color,
    val price: Color,
    val priceSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val cardBorder: Color,
    val specularTop: Color,
    val specularMid: Color,
    val specularBottom: Color,
    val scrim: Color,
)

private val LightColors = AppColors(
    isDark = false,
    background = Color(0xFFF6F7F9),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFEDEEF2),
    surfaceHairline = Color(0x16090A0D),
    ink = Color(0xFF090A0D),
    inkMuted = Color(0xFF6B6F7A),
    inkSubtle = Color(0xFF9EA2AD),
    primary = Color(0xFF090A0D),
    primaryInk = Color(0xFFFFFFFF),
    primarySoft = Color(0x12090A0D),
    secondary = Color(0xFFD97706),
    secondaryInk = Color(0xFFFFFFFF),
    secondarySoft = Color(0x18D97706),
    price = Color(0xFF059669),
    priceSoft = Color(0x16059669),
    danger = Color(0xFFDC2626),
    dangerSoft = Color(0x18DC2626),
    cardBorder = Color(0x14090A0D),
    specularTop = Color(0x1F090A0D),
    specularMid = Color(0x0E090A0D),
    specularBottom = Color(0x08090A0D),
    scrim = Color(0x7A090A0D),
)

private val DarkColors = AppColors(
    isDark = true,
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceElevated = Color(0xFF000000),
    surfaceSubtle = Color(0xFF000000),
    surfaceHairline = Color(0x1FFFFFFF),
    ink = Color(0xFFF6F7F9),
    inkMuted = Color(0xFF8E929B),
    inkSubtle = Color(0xFF5D5F66),
    primary = Color(0xFFFFFFFF),
    primaryInk = Color(0xFF08080A),
    primarySoft = Color(0x18FFFFFF),
    secondary = Color(0xFFFBBF24),
    secondaryInk = Color(0xFF08080A),
    secondarySoft = Color(0x1EFBBF24),
    price = Color(0xFF34D399),
    priceSoft = Color(0x1E34D399),
    danger = Color(0xFFF87171),
    dangerSoft = Color(0x20F87171),
    cardBorder = Color(0x24FFFFFF),
    specularTop = Color(0x38FFFFFF),
    specularMid = Color(0x10FFFFFF),
    specularBottom = Color(0x00FFFFFF),
    scrim = Color(0xCC000000),
)

private fun createGeistSansFamily(): FontFamily {
    val weights = listOf(
        FontWeight.Normal to 400,
        FontWeight.Medium to 500,
        FontWeight.SemiBold to 600,
        FontWeight.Bold to 700,
        FontWeight.ExtraBold to 800,
    )
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        FontFamily(
            weights.map { (fw, w) ->
                Font(
                    resId = R.font.geist,
                    weight = fw,
                    variationSettings = FontVariation.Settings(FontVariation.weight(w)),
                )
            } + listOf(
                Font(R.font.noto_sans_gurmukhi_medium, FontWeight.Normal),
                Font(R.font.noto_sans_gurmukhi_medium, FontWeight.Medium),
                Font(R.font.noto_sans_gurmukhi_semibold, FontWeight.SemiBold),
                Font(R.font.noto_sans_gurmukhi_bold, FontWeight.Bold),
                Font(R.font.noto_sans_gurmukhi_extrabold, FontWeight.ExtraBold),
            ),
        )
    } else {
        FontFamily(
            weights.map { (fw, _) -> Font(R.font.geist, fw) },
        )
    }
}

private fun createGeistSerifFamily(): FontFamily = FontFamily(
    Font(R.font.geist_serif, FontWeight.Normal),
    Font(R.font.geist_serif, FontWeight.Medium),
    Font(R.font.geist_serif, FontWeight.SemiBold),
    Font(R.font.geist_serif, FontWeight.Bold),
    Font(R.font.noto_sans_gurmukhi_medium, FontWeight.Normal),
    Font(R.font.noto_sans_gurmukhi_semibold, FontWeight.Medium),
    Font(R.font.noto_sans_gurmukhi_bold, FontWeight.SemiBold),
    Font(R.font.noto_sans_gurmukhi_bold, FontWeight.Bold),
)

val GeistSansFamily = createGeistSansFamily()
val GeistSerifFamily = createGeistSerifFamily()

@Immutable
data class AppTypography(
    val displayHero: TextStyle,
    val title: TextStyle,
    val heading: TextStyle,
    val body: TextStyle,
    val bodyBold: TextStyle,
    val label: TextStyle,
    val cardTitle: TextStyle,
    val priceCard: TextStyle,
    val priceLarge: TextStyle,
    val priceTabular: TextStyle,
    val kpiHero: TextStyle,
    val button: TextStyle,
    val tab: TextStyle,
    val mono: TextStyle,
)

private val BaseTypography = AppTypography(
    displayHero = TextStyle(
        fontFamily = GeistSerifFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 38.sp,
        lineHeight = 42.sp,
        letterSpacing = (-1.1).sp,
    ),
    title = TextStyle(
        fontFamily = GeistSerifFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 23.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.5).sp,
    ),
    heading = TextStyle(
        fontFamily = GeistSerifFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.25).sp,
    ),
    body = TextStyle(
        fontFamily = GeistSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.15).sp,
    ),
    bodyBold = TextStyle(
        fontFamily = GeistSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.15).sp,
    ),
    label = TextStyle(
        fontFamily = GeistSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = (-0.05).sp,
    ),
    cardTitle = TextStyle(
        fontFamily = GeistSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.5.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.2).sp,
    ),
    priceCard = TextStyle(
        fontFamily = GeistSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum",
    ),
    priceLarge = TextStyle(
        fontFamily = GeistSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.6).sp,
        fontFeatureSettings = "tnum",
    ),
    priceTabular = TextStyle(
        fontFamily = GeistSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum",
    ),
    kpiHero = TextStyle(
        fontFamily = GeistSerifFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 42.sp,
        lineHeight = 44.sp,
        letterSpacing = (-1.3).sp,
        fontFeatureSettings = "tnum",
    ),
    button = TextStyle(
        fontFamily = GeistSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.15).sp,
    ),
    tab = TextStyle(
        fontFamily = GeistSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.sp,
    ),
    mono = TextStyle(
        fontFamily = FontFamily(Font(R.font.geist_mono, FontWeight.Medium)),
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum",
    ),
)

val LocalAppColors = staticCompositionLocalOf { LightColors }
val LocalAppTypography = staticCompositionLocalOf { BaseTypography }
val LocalAppStrings = staticCompositionLocalOf { AppStringsEn }

object AppTheme {
    val colors: AppColors @Composable get() = LocalAppColors.current
    val typography: AppTypography @Composable get() = LocalAppTypography.current
    val strings: AppStrings @Composable get() = LocalAppStrings.current
}

@Composable
fun AppTheme(
    themePreference: ThemePreference,
    language: AppLanguage,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themePreference) {
        ThemePreference.SYSTEM -> systemDark
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
    }
    val target = if (useDark) DarkColors else LightColors
    val animSpec = tween<Color>(durationMillis = 240)
    val bg by animateColorAsState(target.background, animSpec, label = "bg")
    val surface by animateColorAsState(target.surface, animSpec, label = "surface")
    val surfaceElevated by animateColorAsState(target.surfaceElevated, animSpec, label = "elev")
    val surfaceSubtle by animateColorAsState(target.surfaceSubtle, animSpec, label = "subtle")
    val ink by animateColorAsState(target.ink, animSpec, label = "ink")
    val inkMuted by animateColorAsState(target.inkMuted, animSpec, label = "muted")
    val primary by animateColorAsState(target.primary, animSpec, label = "primary")
    val primaryInk by animateColorAsState(target.primaryInk, animSpec, label = "primaryInk")
    val price by animateColorAsState(target.price, animSpec, label = "price")

    val colors = target.copy(
        background = bg,
        surface = surface,
        surfaceElevated = surfaceElevated,
        surfaceSubtle = surfaceSubtle,
        ink = ink,
        inkMuted = inkMuted,
        primary = primary,
        primaryInk = primaryInk,
        price = price,
    )
    val strings = if (language == AppLanguage.PA) AppStringsPa else AppStringsEn

    CompositionLocalProvider(
        LocalAppColors provides colors,
        LocalAppTypography provides BaseTypography,
        LocalAppStrings provides strings,
    ) {
        content()
    }
}
