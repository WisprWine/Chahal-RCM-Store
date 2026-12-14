package com.ledgerops.counter.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.ledgerops.counter.R
import com.ledgerops.counter.core.auth.UserRole
import com.ledgerops.counter.core.designsystem.AppIcon
import com.ledgerops.counter.core.designsystem.AppIconCircleButton
import com.ledgerops.counter.core.designsystem.AppIcons
import com.ledgerops.counter.core.designsystem.AppLanguage
import com.ledgerops.counter.core.designsystem.AppPressScaleBox
import com.ledgerops.counter.core.designsystem.AppPrimaryButton
import com.ledgerops.counter.core.designsystem.AppSettingsDivider
import com.ledgerops.counter.core.designsystem.AppSettingsGroup
import com.ledgerops.counter.core.designsystem.AppText
import com.ledgerops.counter.core.designsystem.AppTextField
import com.ledgerops.counter.core.designsystem.AppTheme
import com.ledgerops.counter.core.designsystem.LocalAppFeedback
import com.ledgerops.counter.core.designsystem.LocalThemeMorph
import com.ledgerops.counter.core.designsystem.ThemePreference
import com.ledgerops.counter.core.designsystem.appGlassSurface
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private data class WelcomeInwardMote(
    val startAngle: Float,
    val startDistFactor: Float,
    val targetAngle: Float,
    val targetRadiusFactor: Float,
    val swirlRad: Float,
    val radiusDp: Float,
    val peakAlpha: Float,
    val delayFrac: Float,
    val durationFrac: Float,
    val driftNoise: Float,
)

private data class WelcomeExhaleMote(
    val angle: Float,
    val startRadiusFactor: Float,
    val endDistDp: Float,
    val radiusDp: Float,
    val peakAlpha: Float,
    val delayFrac: Float,
    val liftUpDp: Float,
)

private data class AmbientDust(
    val angle: Float,
    val radiusDp: Float,
    val speed: Float,
    val sizeDp: Float,
    val phase: Float,
)

/**
 * Unified Single-Canvas Startup + 4-Step Onboarding Flow:
 * - Step 0: Continuous arrival particle convergence -> emblem sheen -> "Chahal" rise -> seamless chrome wake-up
 *   (all rendered inside ONE widget tree so zero overlay swap, flicker, or pixel shift is possible).
 * - Step 1: Light Mode vs Dark Mode interactive showcase (triggers full-screen cosmic particle wave morph).
 * - Step 2: Role choice (Owner vs Counter Staff).
 * - Step 3: Clean Sign-In ONLY with Black background glassy-border Sign In CTA + quiet offline fallback.
 */
@Composable
fun OnboardingScreen(
    themePreference: ThemePreference,
    language: AppLanguage,
    initialStoreCode: String,
    authBusy: Boolean,
    authError: String?,
    authNotice: String?,
    onSetTheme: (ThemePreference) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onClearAuthFeedback: () -> Unit,
    onContinueOffline: (role: UserRole, displayName: String, storeCode: String, preloadSample: Boolean) -> Unit,
    onSignInSupabase: (email: String, password: String, storeCode: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings
    val feedback = LocalAppFeedback.current
    val themeMorph = LocalThemeMorph.current
    val systemDark = isSystemInDarkTheme()
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var step by remember { mutableIntStateOf(0) }
    var selectedRole by remember { mutableStateOf(UserRole.ADMIN) }
    val storeCode = remember(initialStoreCode) { initialStoreCode.ifBlank { "CHAHAL-01" } }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    // Continuous Step-0 arrival timeline runs inside THIS single root composable (never a separate overlay!)
    val reducedMotion = AppTheme.reducedMotion
    var arrivalCompleted by remember { mutableStateOf(reducedMotion) }
    val introTimeline = remember { Animatable(if (reducedMotion) 1f else 0f) }
    var emblemRootCenter by remember { mutableStateOf<Offset?>(null) }
    val silkyEase = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            introTimeline.snapTo(1f)
            arrivalCompleted = true
        } else if (!arrivalCompleted) {
            introTimeline.animateTo(1f, tween(durationMillis = 2350, easing = LinearEasing))
            arrivalCompleted = true
        }
    }

    val rawT = if (arrivalCompleted) 1f else introTimeline.value
    val chromePhase = ((rawT - 0.66f) / 0.34f).coerceIn(0f, 1f)
    val step0ChromeAlpha = if (arrivalCompleted) 1f else silkyEase.transform(chromePhase)
    val effectiveChromeAlpha = if (step > 0) 1f else step0ChromeAlpha

    BackHandler(enabled = step > 0) {
        feedback?.tap()
        onClearAuthFeedback()
        step = (step - 1).coerceAtLeast(0)
    }

    val errorShake = remember { Animatable(0f) }
    LaunchedEffect(authError) {
        if (!authError.isNullOrBlank()) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            listOf(-12f, 12f, -8f, 8f, -4f, 0f).forEach { target ->
                errorShake.animateTo(target, tween(42))
            }
        }
    }

    val pageBg = if (colors.isDark) Color.Black else colors.background
    val particleTint = if (colors.isDark) Color.White else Color(0xFF141413)
    val slideEase = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }

    val inwardMotes = remember {
        val rng = Random(20261214L)
        List(260) {
            val cArc = lerp(0.58f, (2f * PI.toFloat()) - 0.58f, rng.nextFloat())
            WelcomeInwardMote(
                startAngle = rng.nextFloat() * (2f * PI.toFloat()),
                startDistFactor = 0.20f + rng.nextFloat() * 0.48f,
                targetAngle = cArc,
                targetRadiusFactor = 0.62f + rng.nextFloat() * 0.42f,
                swirlRad = (0.95f + rng.nextFloat() * 1.65f) * if (rng.nextBoolean()) 1f else -1f,
                radiusDp = 0.34f + rng.nextFloat() * 0.95f,
                peakAlpha = 0.28f + rng.nextFloat() * 0.66f,
                delayFrac = rng.nextFloat() * 0.14f,
                durationFrac = 0.36f + rng.nextFloat() * 0.16f,
                driftNoise = (rng.nextFloat() - 0.5f) * 18f,
            )
        }
    }

    val exhaleMotes = remember {
        val rng = Random(987654321L)
        List(90) {
            WelcomeExhaleMote(
                angle = rng.nextFloat() * (2f * PI.toFloat()),
                startRadiusFactor = 0.72f + rng.nextFloat() * 0.30f,
                endDistDp = 96f + rng.nextFloat() * 110f,
                radiusDp = 0.35f + rng.nextFloat() * 0.85f,
                peakAlpha = 0.24f + rng.nextFloat() * 0.52f,
                delayFrac = 0.42f + rng.nextFloat() * 0.16f,
                liftUpDp = 8f + rng.nextFloat() * 24f,
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = step == 0 && !arrivalCompleted && rawT > 0.20f && rawT < 0.80f,
                onClick = {
                    scope.launch {
                        introTimeline.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
                        arrivalCompleted = true
                    }
                },
            ),
    ) {
        // Full-screen arrival particle stream anchored straight to Step 0's live emblem coordinate
        if (step == 0 && !reducedMotion && !arrivalCompleted) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = rawT
                val cx = emblemRootCenter?.x ?: (size.width / 2f)
                val cy = emblemRootCenter?.y ?: (size.height / 2f - 48.dp.toPx())
                val maxSpan = size.minDimension
                val baseC = 54.dp.toPx()
                val ripplePhase = ((t - 0.40f) / 0.44f).coerceIn(0f, 1f)

                inwardMotes.forEach { m ->
                    val local = ((t - m.delayFrac) / m.durationFrac).coerceIn(0f, 1f)
                    if (local > 0f && local < 1f) {
                        val ease = 1f - (1f - local).pow(3)
                        val curR = lerp(maxSpan * m.startDistFactor, baseC * m.targetRadiusFactor, ease)
                        val theta = lerp(m.startAngle, m.targetAngle, ease) + (1f - ease) * m.swirlRad
                        val x = cx + cos(theta) * curR + sin(local * PI.toFloat()) * m.driftNoise.dp.toPx()
                        val y = cy + sin(theta) * curR
                        val fadeIn = (local / 0.22f).coerceIn(0f, 1f)
                        val fadeOut = if (local > 0.62f) 1f - ((local - 0.62f) / 0.38f) else 1f
                        val a = (m.peakAlpha * fadeIn * fadeOut).coerceIn(0f, 1f)
                        if (a > 0.01f) {
                            drawCircle(
                                color = particleTint.copy(alpha = a),
                                radius = m.radiusDp.dp.toPx() * lerp(1.15f, 0.45f, ease),
                                center = Offset(x, y),
                            )
                        }
                    }
                }

                if (ripplePhase > 0.01f && ripplePhase < 0.99f) {
                    val rEase = 1f - (1f - ripplePhase).pow(2)
                    val r = lerp(52.dp.toPx(), 172.dp.toPx(), rEase)
                    val rippleAlpha = (1f - ripplePhase).pow(1.4f) * (if (colors.isDark) 0.24f else 0.16f)
                    drawCircle(
                        color = particleTint.copy(alpha = rippleAlpha),
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(width = lerp(1.3.dp.toPx(), 0.35.dp.toPx(), ripplePhase)),
                    )
                }

                if (t > 0.40f) {
                    exhaleMotes.forEach { m ->
                        val local = ((t - m.delayFrac) / 0.42f).coerceIn(0f, 1f)
                        if (local > 0f && local < 1f) {
                            val ease = 1f - (1f - local).pow(2.4f)
                            val curR = lerp(baseC * m.startRadiusFactor, m.endDistDp.dp.toPx(), ease)
                            val x = cx + cos(m.angle) * curR
                            val y = cy + sin(m.angle) * curR - m.liftUpDp.dp.toPx() * ease
                            val fadeIn = (local / 0.16f).coerceIn(0f, 1f)
                            val fadeOut = 1f - local.pow(1.6f)
                            val a = (m.peakAlpha * fadeIn * fadeOut).coerceIn(0f, 1f)
                            if (a > 0.01f) {
                                drawCircle(
                                    color = particleTint.copy(alpha = a),
                                    radius = m.radiusDp.dp.toPx() * (1f - ease * 0.45f),
                                    center = Offset(x, y),
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp),
        ) {
            // Fixed-Height Top Bar (64.dp across all 4 steps)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .graphicsLayer { alpha = effectiveChromeAlpha },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.width(68.dp), contentAlignment = Alignment.CenterStart) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = step > 0,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(120)),
                    ) {
                        AppIconCircleButton(
                            icon = AppIcons.ChevronLeft,
                            contentDescription = "Back",
                            onClick = {
                                feedback?.tap()
                                onClearAuthFeedback()
                                step = (step - 1).coerceAtLeast(0)
                            },
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(4) { idx ->
                        val active = idx == step
                        val wState = animateDpAsState(
                            targetValue = if (active) 22.dp else 6.dp,
                            animationSpec = tween(durationMillis = if (reducedMotion) 120 else 220, easing = FastOutSlowInEasing),
                            label = "stepDotW",
                        )
                        Box(
                            modifier = Modifier
                                .height(4.dp)
                                .layout { measurable, constraints ->
                                    val wPx = wState.value.roundToPx()
                                    val p = measurable.measure(constraints.copy(minWidth = wPx, maxWidth = wPx))
                                    layout(p.width, p.height) { p.place(0, 0) }
                                }
                                .clip(CircleShape)
                                .background(
                                    when {
                                        active -> colors.ink
                                        idx < step -> colors.inkMuted
                                        else -> colors.cardBorder
                                    },
                                ),
                        )
                    }
                }

                Box(modifier = Modifier.width(68.dp), contentAlignment = Alignment.CenterEnd) {
                    AppPressScaleBox(
                        enabled = effectiveChromeAlpha > 0.6f,
                        onClick = {
                            feedback?.tap()
                            onSetLanguage(if (language == AppLanguage.PA) AppLanguage.EN else AppLanguage.PA)
                        },
                        modifier = Modifier.padding(vertical = 8.dp),
                    ) {
                        AppText(
                            text = if (language == AppLanguage.PA) "English" else "ਪੰਜਾਬੀ",
                            style = AppTheme.typography.label.copy(fontWeight = FontWeight.Medium),
                            color = colors.inkMuted,
                        )
                    }
                }
            }

            // Locked-height stage: pure horizontal slide with zero vertical jump
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                        } else {
                            val forward = targetState >= initialState
                            (
                                slideInHorizontally(tween(320, easing = slideEase)) { if (forward) it else -it } +
                                    fadeIn(tween(240, easing = slideEase))
                                ) togetherWith (
                                slideOutHorizontally(tween(220, easing = slideEase)) { if (forward) -it / 2 else it / 2 } +
                                    fadeOut(tween(160))
                                )
                        }
                    },
                    label = "onboardingSteps",
                    modifier = Modifier.fillMaxSize(),
                ) { activeStep ->
                    when (activeStep) {
                        0 -> WelcomeStep(
                            timelineProgress = rawT,
                            arrivalCompleted = arrivalCompleted,
                            chromeAlpha = step0ChromeAlpha,
                            onEmblemCentered = { emblemRootCenter = it },
                        )
                        1 -> ThemeStep(
                            language = language,
                            currentTheme = themePreference,
                            onSelectThemeWithOrigin = { pref, origin ->
                                if (themeMorph != null) {
                                    themeMorph.trigger(
                                        targetPref = pref,
                                        currentIsDark = colors.isDark,
                                        systemIsDark = systemDark,
                                        origin = origin,
                                        feedback = feedback,
                                        onCommit = onSetTheme,
                                    )
                                } else {
                                    feedback?.tap()
                                    onSetTheme(pref)
                                }
                            },
                        )
                        2 -> RoleStep(
                            selectedRole = selectedRole,
                            onSelectRole = {
                                feedback?.tap()
                                selectedRole = it
                            },
                        )
                        else -> LoginStep(
                            email = email,
                            password = password,
                            passwordVisible = passwordVisible,
                            authError = authError,
                            authNotice = authNotice,
                            errorShakeOffset = errorShake.value,
                            onEmailChange = { email = it },
                            onPasswordChange = { password = it },
                            onTogglePasswordVisible = {
                                feedback?.tap()
                                passwordVisible = !passwordVisible
                            },
                        )
                    }
                }
            }

            // Fixed-height bottom footer across ALL 4 steps (128.dp exact)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .graphicsLayer {
                        alpha = effectiveChromeAlpha
                        translationY = if (step == 0 && !reducedMotion) (1f - effectiveChromeAlpha) * 18f else 0f
                    }
                    .padding(top = 12.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (step < 3) {
                    AppPrimaryButton(
                        text = strings.continueBtn,
                        icon = AppIcons.ArrowRight,
                        enabled = effectiveChromeAlpha > 0.5f,
                        onClick = {
                            feedback?.tap()
                            step = (step + 1).coerceAtMost(3)
                        },
                        height = 56.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    val canSignIn = !authBusy && email.isNotBlank() && password.length >= 6
                    val signInBg = if (colors.isDark) Color.Black else colors.surfaceElevated
                    val signInFg = if (canSignIn) colors.ink else colors.inkMuted
                    AppPressScaleBox(
                        onClick = {
                            feedback?.confirm()
                            onSignInSupabase(email, password, storeCode)
                        },
                        enabled = canSignIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .appGlassSurface(
                                shape = CircleShape,
                                elevated = true,
                                fillColor = signInBg,
                                borderWidth = 0.85.dp,
                            )
                            .graphicsLayer { alpha = if (canSignIn) 1f else 0.55f }
                            .padding(horizontal = 20.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (!authBusy) {
                                AppIcon(imageVector = AppIcons.ArrowRight, tint = signInFg, size = 18.dp)
                            }
                            AppText(
                                text = if (authBusy) "Signing in…" else strings.signInBtn,
                                style = AppTheme.typography.button,
                                color = signInFg,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (step == 3) {
                        AppPressScaleBox(
                            onClick = {
                                val fallbackName = if (selectedRole == UserRole.ADMIN) "Owner" else "Counter Staff"
                                onContinueOffline(selectedRole, fallbackName, storeCode, true)
                            },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        ) {
                            AppText(
                                text = strings.continueOfflineBtn,
                                style = AppTheme.typography.label.copy(fontWeight = FontWeight.Medium),
                                color = colors.inkMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep(
    timelineProgress: Float,
    arrivalCompleted: Boolean,
    chromeAlpha: Float,
    onEmblemCentered: (Offset) -> Unit,
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings
    val reducedMotion = AppTheme.reducedMotion
    val silkyEase = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
    val driftState = if (reducedMotion) {
        remember { mutableStateOf(0f) }
    } else {
        val ambient = rememberInfiniteTransition(label = "onboardingDust")
        ambient.animateFloat(
            initialValue = 0f,
            targetValue = 2f * PI.toFloat(),
            animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
            label = "driftPhase",
        )
    }

    val dust = remember {
        val rng = Random(918273L)
        List(46) {
            AmbientDust(
                angle = rng.nextFloat() * (2f * PI.toFloat()),
                radiusDp = 64f + rng.nextFloat() * 58f,
                speed = (0.20f + rng.nextFloat() * 0.35f) * if (rng.nextBoolean()) 1f else -1f,
                sizeDp = 0.45f + rng.nextFloat() * 0.85f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
            )
        }
    }

    val particleColor = if (colors.isDark) Color.White else Color(0xFF141413)
    val logoPhase = ((timelineProgress - 0.16f) / 0.44f).coerceIn(0f, 1f)
    val logoEase = if (arrivalCompleted || reducedMotion) 1f else silkyEase.transform(logoPhase)
    val titlePhase = ((timelineProgress - 0.42f) / 0.36f).coerceIn(0f, 1f)
    val titleEase = if (arrivalCompleted || reducedMotion) 1f else silkyEase.transform(titlePhase)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(228.dp)
                .onGloballyPositioned { coords ->
                    onEmblemCentered(coords.boundsInRoot().center)
                },
            contentAlignment = Alignment.Center,
        ) {
            if (!reducedMotion && chromeAlpha > 0.01f) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = chromeAlpha },
                ) {
                    val phase = driftState.value
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    dust.forEach { d ->
                        val theta = d.angle + phase * d.speed
                        val r = d.radiusDp.dp.toPx() + sin(phase * 1.5f + d.phase) * 5.dp.toPx()
                        val twinkle = 0.14f + 0.38f * (0.5f + 0.5f * sin(phase * 2f + d.phase))
                        drawCircle(
                            color = particleColor.copy(alpha = twinkle),
                            radius = d.sizeDp.dp.toPx(),
                            center = Offset(cx + cos(theta) * r, cy + sin(theta) * r),
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(228.dp)
                    .graphicsLayer { alpha = logoEase },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val backGlow = if (colors.isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.40f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to backGlow,
                            1.0f to Color.Transparent,
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.minDimension * 0.50f,
                        ),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(152.dp)
                    .graphicsLayer {
                        alpha = logoEase
                        val sc = if (arrivalCompleted || reducedMotion) 1f else lerp(0.82f, 1f, logoEase)
                        scaleX = sc
                        scaleY = sc
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        if (!arrivalCompleted && !reducedMotion) {
                            val sheenPhase = ((timelineProgress - 0.40f) / 0.38f).coerceIn(0f, 1f)
                            if (sheenPhase > 0.01f && sheenPhase < 0.99f) {
                                val bandW = size.width * 0.36f
                                val sweepX = lerp(-bandW, size.width + bandW, sheenPhase)
                                val glintAlpha = sin(sheenPhase * PI.toFloat()) * (if (colors.isDark) 0.42f else 0.50f)
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = glintAlpha),
                                            Color.Transparent,
                                        ),
                                        start = Offset(sweepX - bandW, 0f),
                                        end = Offset(sweepX + bandW, size.height),
                                    ),
                                    blendMode = BlendMode.SrcAtop,
                                )
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.chahal_emblem),
                    contentDescription = strings.storeName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .clipToBounds()
                .padding(vertical = 2.dp),
        ) {
            AppText(
                text = strings.storeName,
                style = AppTheme.typography.displayHero.copy(
                    fontSize = 44.sp,
                    lineHeight = 48.sp,
                    letterSpacing = (-0.3).sp,
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = titleEase
                    if (!arrivalCompleted && !reducedMotion) {
                        translationY = lerp(34.dp.toPx(), 0f, titleEase)
                        scaleX = lerp(1.06f, 1f, titleEase)
                    }
                },
            )
        }

        Spacer(Modifier.height(12.dp))

        AppText(
            text = "Fast counter billing, stock notes, and khata — built for every hand in the shop.",
            style = AppTheme.typography.body.copy(fontSize = 15.5.sp, lineHeight = 23.sp),
            color = colors.inkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 14.dp)
                .graphicsLayer {
                    alpha = chromeAlpha
                    if (!arrivalCompleted && !reducedMotion) {
                        translationY = (1f - chromeAlpha) * 14f
                    }
                },
        )
    }
}

@Composable
private fun ThemeStep(
    language: AppLanguage,
    currentTheme: ThemePreference,
    onSelectThemeWithOrigin: (ThemePreference, Offset?) -> Unit,
) {
    val colors = AppTheme.colors
    val heading = if (language == AppLanguage.PA) "ਦਿੱਖ ਚੁਣੋ" else "Choose your look"
    val subheading = if (language == AppLanguage.PA) {
        "ਡਾਰਕ ਜਾਂ ਲਾਈਟ ਮੋਡ ਚੁਣੋ — ਬਾਅਦ ਵਿੱਚ ਸੈਟਿੰਗਾਂ ਵਿੱਚ ਬਦਲ ਸਕਦੇ ਹੋ।"
    } else {
        "Pick Dark or Light mode for your shop counter — switch anytime in Settings."
    }

    val isDarkActive = when (currentTheme) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> colors.isDark
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 28.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppText(
                text = heading,
                style = AppTheme.typography.displayHero.copy(fontSize = 34.sp, lineHeight = 40.sp),
            )
            AppText(
                text = subheading,
                style = AppTheme.typography.body.copy(fontSize = 15.sp, lineHeight = 22.sp),
                color = colors.inkMuted,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ThemePreviewCard(
                title = if (language == AppLanguage.PA) "ਡਾਰਕ ਮੋਡ" else "Dark",
                subtitle = if (language == AppLanguage.PA) "ਸ਼ੁੱਧ ਕਾਲਾ ਗਲਾਸ" else "Pure OLED glass",
                isDarkCard = true,
                selected = isDarkActive,
                onClick = { origin -> onSelectThemeWithOrigin(ThemePreference.DARK, origin) },
                modifier = Modifier.weight(1f),
            )
            ThemePreviewCard(
                title = if (language == AppLanguage.PA) "ਲਾਈਟ ਮੋਡ" else "Light",
                subtitle = if (language == AppLanguage.PA) "ਦਿਨ ਦੀ ਰੌਸ਼ਨੀ ਲਈ" else "Warm daylight",
                isDarkCard = false,
                selected = !isDarkActive,
                onClick = { origin -> onSelectThemeWithOrigin(ThemePreference.LIGHT, origin) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ThemePreviewCard(
    title: String,
    subtitle: String,
    isDarkCard: Boolean,
    selected: Boolean,
    onClick: (Offset?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    var centerOrigin by remember { mutableStateOf<Offset?>(null) }
    val checkScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.55f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "themeCheckScale",
    )

    val previewBg = if (isDarkCard) Color(0xFF000000) else Color(0xFFF4F1EA)
    val previewCardBg = if (isDarkCard) Color(0xFF0A0A0D) else Color(0xFFFFFFFF)
    val previewLinePrimary = if (isDarkCard) Color(0xFFFFFFFF) else Color(0xFF141413)
    val previewLineMuted = if (isDarkCard) Color(0xFF52525B) else Color(0xFFA1A1AA)
    val previewPillBg = if (isDarkCard) Color(0xFFFFFFFF) else Color(0xFF141413)

    AppPressScaleBox(
        onClick = { onClick(centerOrigin) },
        scaleOnPress = 0.97f,
        modifier = modifier
            .onGloballyPositioned { coords ->
                centerOrigin = coords.boundsInRoot().center
            }
            .appGlassSurface(
                shape = RoundedCornerShape(24.dp),
                elevated = selected,
                fillColor = if (selected) colors.surfaceElevated else colors.surface,
                borderWidth = if (selected) 1.4.dp else 0.7.dp,
            )
            .padding(14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Mini UI preview window inside the choice card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(previewBg)
                    .border(
                        width = 0.75.dp,
                        color = if (isDarkCard) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(16.dp),
                    )
                    .padding(12.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.46f)
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(previewLinePrimary),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(2) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(previewCardBg)
                                        .border(
                                            width = 0.5.dp,
                                            color = if (isDarkCard) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.07f),
                                            shape = RoundedCornerShape(10.dp),
                                        )
                                        .padding(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .fillMaxWidth(0.62f)
                                            .height(5.dp)
                                            .clip(CircleShape)
                                            .background(previewLineMuted),
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .clip(CircleShape)
                            .background(previewPillBg),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    AppText(text = title, style = AppTheme.typography.title.copy(fontSize = 17.sp), color = colors.ink)
                    AppText(text = subtitle, style = AppTheme.typography.label, color = colors.inkMuted)
                }

                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (selected) colors.primary else Color.Transparent)
                        .border(
                            width = if (selected) 0.dp else 1.2.dp,
                            color = if (selected) Color.Transparent else colors.cardBorder,
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        AppIcon(
                            imageVector = AppIcons.Check,
                            tint = colors.primaryInk,
                            size = 12.dp,
                            modifier = Modifier.graphicsLayer {
                                scaleX = checkScale
                                scaleY = checkScale
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleStep(
    selectedRole: UserRole,
    onSelectRole: (UserRole) -> Unit,
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 28.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppText(
                text = strings.roleHeading,
                style = AppTheme.typography.displayHero.copy(fontSize = 34.sp, lineHeight = 40.sp),
            )
            AppText(
                text = strings.roleSub,
                style = AppTheme.typography.body.copy(fontSize = 15.sp, lineHeight = 22.sp),
                color = colors.inkMuted,
            )
        }

        AppSettingsGroup {
            RoleOptionRow(
                title = strings.ownerRoleTitle,
                subtitle = "Counter, To Buy, Bills, plus Owner Vault for prices, returns & khata.",
                selected = selectedRole == UserRole.ADMIN,
                onClick = { onSelectRole(UserRole.ADMIN) },
            )
            AppSettingsDivider()
            RoleOptionRow(
                title = strings.staffRoleTitle,
                subtitle = "Clean Counter, To Buy & Bills only. Private owner tools stay hidden.",
                selected = selectedRole == UserRole.STAFF,
                onClick = { onSelectRole(UserRole.STAFF) },
            )
        }
    }
}

@Composable
private fun RoleOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    val checkScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.55f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "roleCheckScale",
    )

    AppPressScaleBox(
        onClick = onClick,
        scaleOnPress = 0.985f,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AppText(
                    text = title,
                    style = AppTheme.typography.title.copy(fontSize = 19.sp),
                    color = colors.ink,
                )
                AppText(
                    text = subtitle,
                    style = AppTheme.typography.body.copy(fontSize = 14.sp, lineHeight = 20.sp),
                    color = colors.inkMuted,
                )
            }

            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.primary else Color.Transparent)
                    .border(
                        width = if (selected) 0.dp else 1.2.dp,
                        color = if (selected) Color.Transparent else colors.cardBorder,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    AppIcon(
                        imageVector = AppIcons.Check,
                        tint = colors.primaryInk,
                        size = 13.dp,
                        modifier = Modifier.graphicsLayer {
                            scaleX = checkScale
                            scaleY = checkScale
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LoginStep(
    email: String,
    password: String,
    passwordVisible: Boolean,
    authError: String?,
    authNotice: String?,
    errorShakeOffset: Float,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisible: () -> Unit,
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 28.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppText(
                text = strings.signInHeading,
                style = AppTheme.typography.displayHero.copy(fontSize = 34.sp, lineHeight = 40.sp),
            )
            AppText(
                text = strings.signInSub,
                style = AppTheme.typography.body.copy(fontSize = 15.sp, lineHeight = 22.sp),
                color = colors.inkMuted,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            AppTextField(
                value = email,
                onValueChange = onEmailChange,
                placeholder = "Email",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            )

            AppTextField(
                value = password,
                onValueChange = onPasswordChange,
                placeholder = "Password",
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailing = {
                    if (password.isNotEmpty()) {
                        AppText(
                            text = if (passwordVisible) "Hide" else "Show",
                            style = AppTheme.typography.label.copy(fontWeight = FontWeight.Medium),
                            color = colors.inkMuted,
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onTogglePasswordVisible,
                                )
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                        )
                    }
                },
            )
        }

        if (!authError.isNullOrBlank()) {
            AppText(
                text = authError,
                style = AppTheme.typography.label.copy(fontWeight = FontWeight.Medium),
                color = colors.danger,
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .graphicsLayer { translationX = errorShakeOffset },
            )
        }

        if (!authNotice.isNullOrBlank()) {
            AppText(
                text = authNotice,
                style = AppTheme.typography.label.copy(fontWeight = FontWeight.Medium),
                color = colors.price,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}
