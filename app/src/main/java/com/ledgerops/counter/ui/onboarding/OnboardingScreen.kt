package com.ledgerops.counter.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.ledgerops.counter.core.auth.UserRole
import com.ledgerops.counter.core.designsystem.AppBadge
import com.ledgerops.counter.core.designsystem.AppIcon
import com.ledgerops.counter.core.designsystem.AppIcons
import com.ledgerops.counter.core.designsystem.AppLanguage
import com.ledgerops.counter.core.designsystem.AppPressScaleBox
import com.ledgerops.counter.core.designsystem.AppPrimaryButton
import com.ledgerops.counter.core.designsystem.AppSettingsDivider
import com.ledgerops.counter.core.designsystem.AppSettingsGroup
import com.ledgerops.counter.core.designsystem.AppText
import com.ledgerops.counter.core.designsystem.AppTextField
import com.ledgerops.counter.core.designsystem.AppTheme
import com.ledgerops.counter.core.designsystem.AppTonalPill
import com.ledgerops.counter.core.designsystem.GlidingSegmentedTabs
import com.ledgerops.counter.core.designsystem.RollingCounterText
import com.ledgerops.counter.core.designsystem.appGlassSurface
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class AuthTab { SIGN_IN, CREATE }

@Composable
fun OnboardingScreen(
    language: AppLanguage,
    initialStoreCode: String,
    initialSupabaseUrl: String,
    initialSupabaseKey: String,
    authBusy: Boolean,
    authError: String?,
    authNotice: String?,
    onSetLanguage: (AppLanguage) -> Unit,
    onClearAuthFeedback: () -> Unit,
    onContinueOffline: (role: UserRole, displayName: String, storeCode: String, preloadSample: Boolean) -> Unit,
    onSignInSupabase: (email: String, password: String, url: String, key: String, storeCode: String) -> Unit,
    onSignUpSupabase: (email: String, password: String, displayName: String, storeCode: String, url: String, key: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val haptics = LocalHapticFeedback.current
    var step by remember { mutableIntStateOf(0) }
    var selectedRole by remember { mutableStateOf(UserRole.ADMIN) }
    var displayName by remember { mutableStateOf("") }
    var storeCode by remember { mutableStateOf(initialStoreCode.ifBlank { "CHAHAL-01" }) }
    var preloadSample by remember { mutableStateOf(true) }

    var authTab by remember { mutableStateOf(AuthTab.SIGN_IN) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var serverExpanded by remember { mutableStateOf(false) }
    var serverUrl by remember { mutableStateOf(initialSupabaseUrl) }
    var serverKey by remember { mutableStateOf(initialSupabaseKey) }

    val hasPreconfiguredSupabase = initialSupabaseUrl.isNotBlank() && initialSupabaseKey.isNotBlank()

    // Gentle error shake animation
    val errorShake = remember { Animatable(0f) }
    LaunchedEffect(authError) {
        if (!authError.isNullOrBlank()) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            listOf(-14f, 14f, -10f, 10f, -5f, 0f).forEach { target ->
                errorShake.animateTo(target, tween(45))
            }
        }
    }

    val ambient = rememberInfiniteTransition(label = "onboardingAmbient")
    val driftPhase by ambient.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "driftPhase",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        // Subtle animated atmospheric aurora glow behind onboarding content
        Canvas(modifier = Modifier.fillMaxSize()) {
            val ax = size.width * (0.5f + 0.16f * cos(driftPhase))
            val ay = size.height * (0.20f + 0.04f * sin(driftPhase))
            val accent = when (step) {
                0 -> colors.price
                1 -> Color(0xFF38BDF8)
                2 -> if (selectedRole == UserRole.ADMIN) colors.price else colors.secondary
                else -> colors.price
            }
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to accent.copy(alpha = if (colors.isDark) 0.16f else 0.12f),
                    0.55f to accent.copy(alpha = if (colors.isDark) 0.05f else 0.04f),
                    1.0f to Color.Transparent,
                    center = Offset(ax, ay),
                    radius = size.minDimension * 0.72f,
                ),
                radius = size.minDimension * 0.72f,
                center = Offset(ax, ay),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp),
        ) {
            // Top bar: Back pill, Animated progress pills, Language switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.width(84.dp), contentAlignment = Alignment.CenterStart) {
                    AnimatedVisibility(
                        visible = step > 0,
                        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.85f),
                        exit = fadeOut(tween(140)),
                    ) {
                        AppTonalPill(
                            text = "Back",
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClearAuthFeedback()
                                step = (step - 1).coerceAtLeast(0)
                            },
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(4) { idx ->
                        val active = idx == step
                        val w by animateDpAsState(
                            targetValue = if (active) 28.dp else 7.dp,
                            animationSpec = spring(dampingRatio = 0.76f, stiffness = 420f),
                            label = "dotW",
                        )
                        Box(
                            modifier = Modifier
                                .width(w)
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        active -> colors.primary
                                        idx < step -> colors.price
                                        else -> colors.cardBorder
                                    },
                                ),
                        )
                    }
                }

                Box(modifier = Modifier.width(84.dp), contentAlignment = Alignment.CenterEnd) {
                    AppTonalPill(
                        text = if (language == AppLanguage.PA) "EN" else "ਪੰਜਾਬੀ",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSetLanguage(if (language == AppLanguage.PA) AppLanguage.EN else AppLanguage.PA)
                        },
                    )
                }
            }

            // Main kinetic horizontal step stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        (
                            slideInHorizontally(spring(0.84f, 340f)) { if (forward) it / 3 else -it / 3 } +
                                fadeIn(tween(240)) +
                                scaleIn(initialScale = 0.96f, animationSpec = tween(260))
                            ) togetherWith (
                            slideOutHorizontally(spring(0.90f, 380f)) { if (forward) -it / 3 else it / 3 } +
                                fadeOut(tween(160))
                            )
                    },
                    label = "onboardingStepSlide",
                    modifier = Modifier.fillMaxSize(),
                ) { activeStep ->
                    when (activeStep) {
                        0 -> OnboardingWelcomeStep(driftPhase = driftPhase)
                        1 -> OnboardingInteractiveDemoStep()
                        2 -> OnboardingRoleStep(
                            selectedRole = selectedRole,
                            displayName = displayName,
                            storeCode = storeCode,
                            onSelectRole = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedRole = it
                            },
                            onDisplayNameChange = { displayName = it },
                            onStoreCodeChange = { storeCode = it.uppercase() },
                        )
                        else -> OnboardingAccountStep(
                            selectedRole = selectedRole,
                            authTab = authTab,
                            email = email,
                            password = password,
                            displayName = displayName,
                            storeCode = storeCode,
                            preloadSample = preloadSample,
                            hasPreconfiguredSupabase = hasPreconfiguredSupabase,
                            serverExpanded = serverExpanded,
                            serverUrl = serverUrl,
                            serverKey = serverKey,
                            authBusy = authBusy,
                            authError = authError,
                            authNotice = authNotice,
                            errorShakeOffset = errorShake.value,
                            onAuthTabChange = {
                                onClearAuthFeedback()
                                authTab = it
                            },
                            onEmailChange = { email = it },
                            onPasswordChange = { password = it },
                            onDisplayNameChange = { displayName = it },
                            onStoreCodeChange = { storeCode = it.uppercase() },
                            onTogglePreload = { preloadSample = !preloadSample },
                            onToggleServerExpanded = { serverExpanded = !serverExpanded },
                            onServerUrlChange = { serverUrl = it },
                            onServerKeyChange = { serverKey = it },
                            onSubmitCloudAuth = {
                                if (authTab == AuthTab.SIGN_IN) {
                                    onSignInSupabase(email, password, serverUrl, serverKey, storeCode)
                                } else {
                                    onSignUpSupabase(email, password, displayName, storeCode, serverUrl, serverKey)
                                }
                            },
                            onContinueOffline = {
                                onContinueOffline(selectedRole, displayName, storeCode, preloadSample)
                            },
                        )
                    }
                }
            }

            // Bottom Navigation CTA (Steps 0..2 advance cleanly; Step 3 handles auth CTAs inside)
            if (step < 3) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppPrimaryButton(
                        text = when (step) {
                            0 -> "Get Started"
                            1 -> "Choose Phone Role"
                            else -> "Continue to Account"
                        },
                        icon = AppIcons.ArrowRight,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            step = (step + 1).coerceAtMost(3)
                        },
                        height = 56.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun OnboardingWelcomeStep(driftPhase: Float) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        reveal.animateTo(1f, spring(dampingRatio = 0.84f, stiffness = 260f))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Animated sculptural glass prism & rising particle constellation
        Box(
            modifier = Modifier
                .size(230.dp)
                .graphicsLayer {
                    scaleX = lerp(0.88f, 1f, reveal.value)
                    scaleY = lerp(0.88f, 1f, reveal.value)
                    alpha = reveal.value
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(230.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val baseInk = if (colors.isDark) Color.White else colors.ink

                // Orbital specular ellipses
                drawCircle(
                    color = baseInk.copy(alpha = 0.08f),
                    radius = 96.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx()),
                )
                drawCircle(
                    color = colors.price.copy(alpha = 0.16f),
                    radius = 68.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx()),
                )

                // Floating live starlight motes orbiting gently
                repeat(28) { idx ->
                    val a = (idx.toFloat() / 28f) * (2f * PI.toFloat()) + driftPhase * if (idx % 2 == 0) 0.35f else -0.25f
                    val r = (54f + (idx % 5) * 14f).dp.toPx()
                    val x = cx + cos(a) * r
                    val y = cy + sin(a) * r
                    val pulse = 0.45f + 0.50f * (0.5f + 0.5f * sin(driftPhase * 2f + idx))
                    drawCircle(
                        color = if (idx % 3 == 0) colors.price.copy(alpha = pulse) else baseInk.copy(alpha = pulse * 0.72f),
                        radius = (1.1f + (idx % 3) * 0.55f).dp.toPx(),
                        center = Offset(x, y),
                    )
                }

                // Glowing glass C badge centerpiece
                val arcR = 40.dp.toPx()
                drawCircle(
                    color = colors.surface,
                    radius = 52.dp.toPx(),
                    center = Offset(cx, cy),
                )
                drawCircle(
                    color = baseInk.copy(alpha = 0.18f),
                    radius = 52.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx()),
                )
                drawArc(
                    color = colors.price.copy(alpha = 0.35f),
                    startAngle = -46f,
                    sweepAngle = -268f,
                    useCenter = false,
                    topLeft = Offset(cx - arcR, cy - arcR),
                    size = androidx.compose.ui.geometry.Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round),
                )
                drawArc(
                    color = baseInk,
                    startAngle = -46f,
                    sweepAngle = -268f,
                    useCenter = false,
                    topLeft = Offset(cx - arcR, cy - arcR),
                    size = androidx.compose.ui.geometry.Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        AppBadge(
            text = "FAMILY COUNTER SUITE",
            color = colors.surface,
            textColor = colors.price,
        )

        Spacer(Modifier.height(14.dp))

        AppText(
            text = "Welcome to ${strings.storeName}",
            style = AppTheme.typography.displayHero.copy(fontSize = 36.sp, lineHeight = 42.sp),
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer {
                alpha = reveal.value
                translationY = (1f - reveal.value) * 20f
            },
        )

        Spacer(Modifier.height(12.dp))

        AppText(
            text = "Fast, clear, offline-first billing crafted for every hand in the shop—with live multi-phone sync.",
            style = AppTheme.typography.body.copy(fontSize = 15.5.sp, lineHeight = 23.sp),
            color = colors.inkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

@Composable
private fun OnboardingInteractiveDemoStep() {
    val colors = AppTheme.colors
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var demoCount by remember { mutableIntStateOf(1) }
    val pulse = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        pulse.animateTo(1f, tween(680, easing = FastOutSlowInEasing))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Interactive live card + glowing particle arc + animated total preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = pulse.value
                if (t in 0.02f..0.98f) {
                    val start = Offset(size.width * 0.5f, size.height * 0.34f)
                    val end = Offset(size.width * 0.34f, size.height * 0.78f)
                    val baseInk = if (colors.isDark) Color.White else colors.ink
                    repeat(34) { i ->
                        val local = ((t - i * 0.012f) / 0.56f).coerceIn(0f, 1f)
                        if (local > 0f && local < 1f) {
                            val inv = 1f - local
                            val ctrl = Offset(
                                (start.x + end.x) * 0.5f + sin(i * 1.4f) * 38.dp.toPx(),
                                minOf(start.y, end.y) - 42.dp.toPx(),
                            )
                            val x = inv * inv * start.x + 2 * inv * local * ctrl.x + local * local * end.x
                            val y = inv * inv * start.y + 2 * inv * local * ctrl.y + local * local * end.y
                            val alpha = sin(local * PI.toFloat()).coerceIn(0f, 1f)
                            drawCircle(
                                color = if (i % 3 == 0) colors.price.copy(alpha = alpha) else baseInk.copy(alpha = alpha * 0.85f),
                                radius = (1.2f + (i % 3) * 0.5f).dp.toPx(),
                                center = Offset(x, y),
                            )
                        }
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                AppPressScaleBox(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        demoCount = (demoCount % 9) + 1
                        scope.launch {
                            pulse.snapTo(0f)
                            pulse.animateTo(1f, tween(680, easing = FastOutSlowInEasing))
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .appGlassSurface(shape = RoundedCornerShape(22.dp), elevated = true)
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            AppText(text = "Health Guard Oil · 1L", style = AppTheme.typography.bodyBold)
                            AppText(text = "Tap card to feel the counter", style = AppTheme.typography.label, color = colors.inkMuted)
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(0.8.dp, colors.cardBorder, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppIcon(imageVector = AppIcons.Plus, tint = Color(0xFF08080A), size = 16.dp)
                        }
                    }
                }

                // Mini liquid-style checkout dock preview
                Row(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .appGlassSurface(shape = CircleShape, elevated = true)
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RollingCounterText(
                            count = demoCount * 165,
                            formatter = { "₹$it" },
                            style = AppTheme.typography.priceLarge.copy(fontSize = 22.sp),
                            color = colors.price,
                        )
                        RollingCounterText(
                            count = demoCount,
                            formatter = { if (it == 1) "1 item" else "$it items" },
                            style = AppTheme.typography.label,
                            color = colors.inkMuted,
                        )
                    }
                    AppBadge(
                        text = "Checkout →",
                        color = colors.primary,
                        textColor = colors.primaryInk,
                        glassBorder = false,
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        AppText(
            text = "Built for older eyes &\nbusy counter rush",
            style = AppTheme.typography.displayHero.copy(fontSize = 31.sp, lineHeight = 37.sp),
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(12.dp))

        AppText(
            text = "Big product photos, single-tap billing, instant Undo, and unmistakable cash change callouts—working 100% offline.",
            style = AppTheme.typography.body.copy(fontSize = 15.sp, lineHeight = 22.sp),
            color = colors.inkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

@Composable
private fun OnboardingRoleStep(
    selectedRole: UserRole,
    displayName: String,
    storeCode: String,
    onSelectRole: (UserRole) -> Unit,
    onDisplayNameChange: (String) -> Unit,
    onStoreCodeChange: (String) -> Unit,
) {
    val colors = AppTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Spacer(Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppBadge(
                text = "ROLE & ACCESS",
                color = colors.surface,
                textColor = colors.price,
            )
            AppText(
                text = "Who is using this phone?",
                style = AppTheme.typography.displayHero.copy(fontSize = 30.sp, lineHeight = 36.sp),
            )
            AppText(
                text = "Non-admin accounts automatically hide the Owner Vault tab so parents stay in a clean, simple counter.",
                style = AppTheme.typography.body,
                color = colors.inkMuted,
            )
        }

        RoleChoiceCard(
            title = "Store Admin (Owner)",
            subtitle = "Counter, To Buy, Bills + locked Owner Vault for prices, wholesale costs, returns & khata.",
            badge = "4 TABS · FULL ACCESS",
            selected = selectedRole == UserRole.ADMIN,
            onClick = { onSelectRole(UserRole.ADMIN) },
        )

        RoleChoiceCard(
            title = "Counter Staff (Parents)",
            subtitle = "Distraction-free Counter, To Buy & Bills only. Owner tab is completely hidden.",
            badge = "3 TABS · COUNTER ONLY",
            selected = selectedRole == UserRole.STAFF,
            onClick = { onSelectRole(UserRole.STAFF) },
        )

        AppSettingsGroup(title = "PHONE PROFILE") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppTextField(
                    value = displayName,
                    onValueChange = onDisplayNameChange,
                    placeholder = if (selectedRole == UserRole.ADMIN) "Your name (e.g. Owner)" else "Counter name (e.g. Dad / Counter 1)",
                )
                AppTextField(
                    value = storeCode,
                    onValueChange = onStoreCodeChange,
                    placeholder = "Store code (e.g. CHAHAL-01)",
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun RoleChoiceCard(
    title: String,
    subtitle: String,
    badge: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(22.dp)
    AppPressScaleBox(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .appGlassSurface(
                shape = shape,
                elevated = selected,
                fillColor = colors.surface,
                borderWidth = if (selected) 1.3.dp else 0.5.dp,
            )
            .then(
                if (selected) Modifier.border(1.4.dp, colors.price, shape) else Modifier,
            )
            .padding(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AppBadge(
                    text = badge,
                    color = if (selected) colors.priceSoft else colors.surface,
                    textColor = if (selected) colors.price else colors.inkMuted,
                )
                AppText(text = title, style = AppTheme.typography.title.copy(fontSize = 19.sp))
                AppText(text = subtitle, style = AppTheme.typography.body, color = colors.inkMuted)
            }

            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.price else colors.surface)
                    .border(1.dp, if (selected) colors.price else colors.cardBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    AppIcon(imageVector = AppIcons.Check, tint = Color.White, size = 14.dp)
                }
            }
        }
    }
}

@Composable
private fun OnboardingAccountStep(
    selectedRole: UserRole,
    authTab: AuthTab,
    email: String,
    password: String,
    displayName: String,
    storeCode: String,
    preloadSample: Boolean,
    hasPreconfiguredSupabase: Boolean,
    serverExpanded: Boolean,
    serverUrl: String,
    serverKey: String,
    authBusy: Boolean,
    authError: String?,
    authNotice: String?,
    errorShakeOffset: Float,
    onAuthTabChange: (AuthTab) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onDisplayNameChange: (String) -> Unit,
    onStoreCodeChange: (String) -> Unit,
    onTogglePreload: () -> Unit,
    onToggleServerExpanded: () -> Unit,
    onServerUrlChange: (String) -> Unit,
    onServerKeyChange: (String) -> Unit,
    onSubmitCloudAuth: () -> Unit,
    onContinueOffline: () -> Unit,
) {
    val colors = AppTheme.colors
    val roleLabel = if (selectedRole == UserRole.ADMIN) "Store Admin" else "Counter Staff"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AppBadge(
                text = "CLOUD SYNC & ACCOUNTS",
                color = colors.surface,
                textColor = colors.price,
            )
            AppText(
                text = "Sign in or start offline",
                style = AppTheme.typography.displayHero.copy(fontSize = 29.sp, lineHeight = 35.sp),
            )
            AppText(
                text = "Connect your Supabase family account for instant multi-phone sync, or start offline right now.",
                style = AppTheme.typography.body,
                color = colors.inkMuted,
            )
        }

        GlidingSegmentedTabs(
            items = listOf(AuthTab.SIGN_IN to "Sign In", AuthTab.CREATE to "Create Account"),
            selected = authTab,
            onSelect = onAuthTabChange,
        )

        AppSettingsGroup {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (authTab == AuthTab.CREATE) {
                    AppTextField(
                        value = displayName,
                        onValueChange = onDisplayNameChange,
                        placeholder = "Full name",
                    )
                    AppTextField(
                        value = storeCode,
                        onValueChange = onStoreCodeChange,
                        placeholder = "Store code (e.g. CHAHAL-01)",
                    )
                }
                AppTextField(
                    value = email,
                    onValueChange = onEmailChange,
                    placeholder = "Email address",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                )
                AppTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    placeholder = "Password (6+ characters)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )

                if (!hasPreconfiguredSupabase) {
                    AppPressScaleBox(
                        onClick = onToggleServerExpanded,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppText(
                                text = "Supabase Project URL & Key",
                                style = AppTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.inkMuted,
                            )
                            AppIcon(
                                imageVector = if (serverExpanded) AppIcons.ChevronUp else AppIcons.ChevronDown,
                                tint = colors.inkMuted,
                                size = 16.dp,
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = serverExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            AppTextField(
                                value = serverUrl,
                                onValueChange = onServerUrlChange,
                                placeholder = "https://your-project.supabase.co",
                            )
                            AppTextField(
                                value = serverKey,
                                onValueChange = onServerKeyChange,
                                placeholder = "Supabase anon public key",
                            )
                        }
                    }
                }

                if (!authError.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { translationX = errorShakeOffset }
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.dangerSoft)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        AppText(text = authError, style = AppTheme.typography.label, color = colors.danger)
                    }
                }

                if (!authNotice.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.priceSoft)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        AppText(text = authNotice, style = AppTheme.typography.label, color = colors.price)
                    }
                }

                AppPrimaryButton(
                    text = when {
                        authBusy -> "Connecting…"
                        authTab == AuthTab.SIGN_IN -> "Sign In with Supabase"
                        else -> "Create Family Account"
                    },
                    icon = AppIcons.ArrowRight,
                    enabled = !authBusy && email.isNotBlank() && password.length >= 6,
                    onClick = onSubmitCloudAuth,
                    height = 50.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Seamless instant offline start (perfect until Supabase keys are plugged in!)
        AppSettingsGroup(title = "QUICK OFFLINE START") {
            AppPressScaleBox(
                onClick = onTogglePreload,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                        AppText(text = "Preload Sample Store Items", style = AppTheme.typography.bodyBold)
                        AppText(
                            text = "Start with 14 ready-to-test products & shelves",
                            style = AppTheme.typography.label,
                            color = colors.inkMuted,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (preloadSample) colors.price else colors.surface)
                            .border(1.dp, if (preloadSample) colors.price else colors.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (preloadSample) {
                            AppIcon(imageVector = AppIcons.Check, tint = Color.White, size = 13.dp)
                        }
                    }
                }
            }
            AppSettingsDivider()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                AppPressScaleBox(
                    onClick = onContinueOffline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .appGlassSurface(shape = CircleShape, fillColor = colors.surface, borderWidth = 0.85.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppText(
                            text = "Continue Offline as $roleLabel",
                            style = AppTheme.typography.button,
                            color = colors.ink,
                        )
                        AppIcon(imageVector = AppIcons.ArrowRight, tint = colors.ink, size = 17.dp)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}
