@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.ledgerops.counter.core.designsystem

import android.animation.ValueAnimator
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
    background = Color(0xFFEBEAE6),
    surface = Color(0xFFF6F5F1),
    surfaceElevated = Color(0xFFF6F5F1),
    surfaceSubtle = Color(0xFFDFDDD6),
    surfaceHairline = Color(0x1C141413),
    ink = Color(0xFF141413),
    inkMuted = Color(0xFF575652),
    inkSubtle = Color(0xFF8A8882),
    primary = Color(0xFF141413),
    primaryInk = Color(0xFFF6F5F1),
    primarySoft = Color(0x14141413),
    secondary = Color(0xFFB45309),
    secondaryInk = Color(0xFFFFFFFF),
    secondarySoft = Color(0x1EB45309),
    price = Color(0xFF0A6C4F),
    priceSoft = Color(0x1C0A6C4F),
    danger = Color(0xFFB91C1C),
    dangerSoft = Color(0x1AB91C1C),
    cardBorder = Color(0x26141413),
    specularTop = Color(0x2A141413),
    specularMid = Color(0x18141413),
    specularBottom = Color(0x12141413),
    scrim = Color(0x88141413),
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
    primarySoft = Color(0xFF000000),
    secondary = Color(0xFFFBBF24),
    secondaryInk = Color(0xFF08080A),
    secondarySoft = Color(0x1EFBBF24),
    price = Color(0xFF34D399),
    priceSoft = Color(0x1E34D399),
    danger = Color(0xFFF87171),
    dangerSoft = Color(0x20F87171),
    cardBorder = Color(0x28FFFFFF),
    specularTop = Color(0x3DFFFFFF),
    specularMid = Color(0x12FFFFFF),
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
val LocalReducedMotion = staticCompositionLocalOf { false }

object AppTheme {
    val colors: AppColors @Composable get() = LocalAppColors.current
    val typography: AppTypography @Composable get() = LocalAppTypography.current
    val strings: AppStrings @Composable get() = LocalAppStrings.current
    val reducedMotion: Boolean @Composable get() = LocalReducedMotion.current
}

private fun isReducedMotionEnabled(context: Context): Boolean {
    val animEnabled = runCatching { ValueAnimator.areAnimatorsEnabled() }.getOrDefault(true)
    val scale = runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }.getOrDefault(1f)
    return !animEnabled || scale <= 0.01f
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
    val colors = if (useDark) DarkColors else LightColors
    val strings = if (language == AppLanguage.PA) AppStringsPa else AppStringsEn

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var reducedMotion by remember(context) { mutableStateOf(isReducedMotionEnabled(context)) }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                reducedMotion = isReducedMotionEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    CompositionLocalProvider(
        LocalAppColors provides colors,
        LocalAppTypography provides BaseTypography,
        LocalAppStrings provides strings,
        LocalReducedMotion provides reducedMotion,
    ) {
        content()
    }
}
