package com.chahal.rcmstore.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chahal.rcmstore.R

enum class ThemePreference { SYSTEM, LIGHT, DARK }
enum class AppLanguage { EN, PA }

@Immutable
data class SuryaColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val surfaceField: Color,
    val surfaceGlass: Color,
    val cardBorder: Color,
    val ink: Color,
    val inkMuted: Color,
    val primary: Color,
    val primaryInk: Color,
    val primarySoft: Color,
    val secondary: Color,
    val secondaryInk: Color,
    val secondarySoft: Color,
    val price: Color,
    val danger: Color,
    val dangerSoft: Color,
    val capsuleBg: Color,
    val capsuleInk: Color,
    val scrim: Color,
)

val SuryaLightColors = SuryaColors(
    isDark = false,
    background = Color(0xFFF3F6F4),
    surface = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFE7EEEA),
    surfaceField = Color(0x0E0D1B18),
    surfaceGlass = Color(0xCCF3F6F4),
    cardBorder = Color(0x140D1B18),
    ink = Color(0xFF0C1A17),
    inkMuted = Color(0xFF506660),
    primary = Color(0xFF0B6B5A),
    primaryInk = Color(0xFFFFFFFF),
    primarySoft = Color(0x1C0B6B5A),
    secondary = Color(0xFFD97706),
    secondaryInk = Color(0xFFFFFFFF),
    secondarySoft = Color(0x1FD97706),
    price = Color(0xFF0B6B5A),
    danger = Color(0xFFB91C1C),
    dangerSoft = Color(0x1AB91C1C),
    capsuleBg = Color(0xEB0C1C18),
    capsuleInk = Color(0xFFFFFFFF),
    scrim = Color(0x7A060C0A),
)

val SuryaDarkColors = SuryaColors(
    isDark = true,
    background = Color(0xFF070B0D),
    surface = Color(0xFF11181C),
    surfaceSubtle = Color(0xFF1A2429),
    surfaceField = Color(0x14FFFFFF),
    surfaceGlass = Color(0xCC090E11),
    cardBorder = Color(0x17FFFFFF),
    ink = Color(0xFFF2F7F5),
    inkMuted = Color(0xFF96ACA6),
    primary = Color(0xFF2DD4BF),
    primaryInk = Color(0xFF05211D),
    primarySoft = Color(0x242DD4BF),
    secondary = Color(0xFFFBBF24),
    secondaryInk = Color(0xFF1C1302),
    secondarySoft = Color(0x24FBBF24),
    price = Color(0xFF34D399),
    danger = Color(0xFFF87171),
    dangerSoft = Color(0x24F87171),
    capsuleBg = Color(0xEB141F24),
    capsuleInk = Color(0xFFF2F7F5),
    scrim = Color(0x99030608),
)

val SuryaFontFamily = FontFamily(
    Font(R.font.albert_sans_medium, FontWeight.Medium),
    Font(R.font.albert_sans_semibold, FontWeight.SemiBold),
    Font(R.font.albert_sans_bold, FontWeight.Bold),
    Font(R.font.albert_sans_extrabold, FontWeight.ExtraBold),
    Font(R.font.noto_sans_gurmukhi_medium, FontWeight.Medium),
    Font(R.font.noto_sans_gurmukhi_semibold, FontWeight.SemiBold),
    Font(R.font.noto_sans_gurmukhi_bold, FontWeight.Bold),
    Font(R.font.noto_sans_gurmukhi_extrabold, FontWeight.ExtraBold),
)

@Immutable
data class SuryaTypography(
    val largeTitle: TextStyle = TextStyle(
        fontFamily = SuryaFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 30.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.8).sp,
    ),
    val title: TextStyle = TextStyle(
        fontFamily = SuryaFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.4).sp,
    ),
    val heading: TextStyle = TextStyle(
        fontFamily = SuryaFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.25).sp,
    ),
    val bodyBold: TextStyle = TextStyle(
        fontFamily = SuryaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    val body: TextStyle = TextStyle(
        fontFamily = SuryaFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 21.sp,
    ),
    val label: TextStyle = TextStyle(
        fontFamily = SuryaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 17.sp,
    ),
    val priceLarge: TextStyle = TextStyle(
        fontFamily = SuryaFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum",
    ),
    val priceCard: TextStyle = TextStyle(
        fontFamily = SuryaFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 19.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum",
    ),
    val priceTabular: TextStyle = TextStyle(
        fontFamily = SuryaFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum",
    ),
)

@Immutable
data class SuryaRadii(
    val card: Dp = 22.dp,
    val cardInset: Dp = 15.dp,
    val sheet: Dp = 28.dp,
    val control: Dp = 14.dp,
    val button: Dp = 16.dp,
    val pill: Dp = 999.dp,
)

object SuryaMotion {
    val IosEase = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)
    val OutEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
}

val LocalSuryaColors = staticCompositionLocalOf { SuryaLightColors }
val LocalSuryaTypography = staticCompositionLocalOf { SuryaTypography() }
val LocalSuryaRadii = staticCompositionLocalOf { SuryaRadii() }
val LocalSuryaStrings = staticCompositionLocalOf { SuryaStringsEn }

object SuryaTheme {
    val colors: SuryaColors
        @Composable get() = LocalSuryaColors.current
    val typography: SuryaTypography
        @Composable get() = LocalSuryaTypography.current
    val radii: SuryaRadii
        @Composable get() = LocalSuryaRadii.current
    val strings: SuryaStrings
        @Composable get() = LocalSuryaStrings.current
}

@Composable
fun SuryaTheme(
    themePreference: ThemePreference,
    language: AppLanguage,
    content: @Composable () -> Unit,
) {
    val isDark = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }
    val target = if (isDark) SuryaDarkColors else SuryaLightColors
    val animSpec = tween<Color>(durationMillis = 240, easing = SuryaMotion.OutEase)

    val animatedColors = SuryaColors(
        isDark = isDark,
        background = animateColorAsState(target.background, animSpec, label = "bg").value,
        surface = animateColorAsState(target.surface, animSpec, label = "surface").value,
        surfaceSubtle = animateColorAsState(target.surfaceSubtle, animSpec, label = "surfaceSubtle").value,
        surfaceField = animateColorAsState(target.surfaceField, animSpec, label = "surfaceField").value,
        surfaceGlass = animateColorAsState(target.surfaceGlass, animSpec, label = "surfaceGlass").value,
        cardBorder = animateColorAsState(target.cardBorder, animSpec, label = "cardBorder").value,
        ink = animateColorAsState(target.ink, animSpec, label = "ink").value,
        inkMuted = animateColorAsState(target.inkMuted, animSpec, label = "inkMuted").value,
        primary = animateColorAsState(target.primary, animSpec, label = "primary").value,
        primaryInk = animateColorAsState(target.primaryInk, animSpec, label = "primaryInk").value,
        primarySoft = animateColorAsState(target.primarySoft, animSpec, label = "primarySoft").value,
        secondary = animateColorAsState(target.secondary, animSpec, label = "secondary").value,
        secondaryInk = animateColorAsState(target.secondaryInk, animSpec, label = "secondaryInk").value,
        secondarySoft = animateColorAsState(target.secondarySoft, animSpec, label = "secondarySoft").value,
        price = animateColorAsState(target.price, animSpec, label = "price").value,
        danger = animateColorAsState(target.danger, animSpec, label = "danger").value,
        dangerSoft = animateColorAsState(target.dangerSoft, animSpec, label = "dangerSoft").value,
        capsuleBg = animateColorAsState(target.capsuleBg, animSpec, label = "capsuleBg").value,
        capsuleInk = animateColorAsState(target.capsuleInk, animSpec, label = "capsuleInk").value,
        scrim = target.scrim,
    )

    val strings = if (language == AppLanguage.PA) SuryaStringsPa else SuryaStringsEn

    CompositionLocalProvider(
        LocalSuryaColors provides animatedColors,
        LocalSuryaTypography provides SuryaTypography(),
        LocalSuryaRadii provides SuryaRadii(),
        LocalSuryaStrings provides strings,
        content = content,
    )
}
