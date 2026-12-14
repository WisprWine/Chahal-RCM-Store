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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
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
import com.ledgerops.counter.core.designsystem.appGlassSurface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class AmbientDust(
    val angle: Float,
    val radiusDp: Float,
    val speed: Float,
    val sizeDp: Float,
    val phase: Float,
)

/**
 * Calm 3-step Chahal setup:
 * - Step 0: Frameless transparent glass "C" + editorial welcome.
 * - Step 1: Role choice (Owner vs Counter Staff).
 * - Step 2: Clean Sign-In ONLY (admin-issued credentials) + quiet offline fallback.
 * - Fixed vertical container proportions + identical bottom footer height across all steps so moving
 *   from Step 1 -> Step 2 glides purely horizontally with ZERO sudden vertical shift.
 */
@Composable
fun OnboardingScreen(
    language: AppLanguage,
    initialStoreCode: String,
    authBusy: Boolean,
    authError: String?,
    authNotice: String?,
    splashActive: Boolean = false,
    onSetLanguage: (AppLanguage) -> Unit,
    onClearAuthFeedback: () -> Unit,
    onContinueOffline: (role: UserRole, displayName: String, storeCode: String, preloadSample: Boolean) -> Unit,
    onSignInSupabase: (email: String, password: String, storeCode: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings
    val feedback = LocalAppFeedback.current
    val haptics = LocalHapticFeedback.current
    var step by remember { mutableIntStateOf(0) }
    var selectedRole by remember { mutableStateOf(UserRole.ADMIN) }
    val storeCode = remember(initialStoreCode) { initialStoreCode.ifBlank { "CHAHAL-01" } }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    BackHandler(enabled = !splashActive && step > 0) {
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

    val reducedMotion = AppTheme.reducedMotion
    val chromeAlpha by animateFloatAsState(
        targetValue = if (splashActive) 0f else 1f,
        animationSpec = tween(durationMillis = if (reducedMotion) 120 else 420),
        label = "onboardingChromeReveal",
    )
    val pageBg = if (colors.isDark) Color.Black else colors.background
    val slideEase = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp),
        ) {
            // Consistent Fixed-Height Top Bar (identical 64.dp across steps)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .graphicsLayer { alpha = chromeAlpha },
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
                    repeat(3) { idx ->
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
                        0 -> WelcomeStep(chromeAlpha = chromeAlpha)
                        1 -> RoleStep(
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

            // Fixed-height bottom footer across ALL steps (128.dp exact across all steps)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .graphicsLayer { alpha = chromeAlpha }
                    .padding(top = 12.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (step < 2) {
                    AppPrimaryButton(
                        text = strings.continueBtn,
                        icon = AppIcons.ArrowRight,
                        enabled = true,
                        onClick = {
                            feedback?.tap()
                            step = (step + 1).coerceAtMost(2)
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
                    if (step == 2) {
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
private fun WelcomeStep(chromeAlpha: Float) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings
    val reducedMotion = AppTheme.reducedMotion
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(228.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (!reducedMotion) {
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
                modifier = Modifier.size(152.dp),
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
                AsyncImage(
                    model = R.drawable.chahal_emblem,
                    contentDescription = strings.storeName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        AppText(
            text = strings.storeName,
            style = AppTheme.typography.displayHero.copy(
                fontSize = 44.sp,
                lineHeight = 48.sp,
                letterSpacing = (-0.3).sp,
            ),
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(12.dp))

        AppText(
            text = "Fast counter billing, stock notes, and khata — built for every hand in the shop.",
            style = AppTheme.typography.body.copy(fontSize = 15.5.sp, lineHeight = 23.sp),
            color = colors.inkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 14.dp)
                .graphicsLayer { alpha = chromeAlpha },
        )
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
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "roleCheckScale",
    )

    AppPressScaleBox(
        onClick = onClick,
        scaleOnPress = 0.985f,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 22.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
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

    // Matches RoleStep exact top = 28.dp + spacing so transition NEVER shifts vertically!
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
