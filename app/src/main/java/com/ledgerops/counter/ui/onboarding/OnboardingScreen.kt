package com.ledgerops.counter.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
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
import com.ledgerops.counter.core.designsystem.AppIcons
import com.ledgerops.counter.core.designsystem.AppLanguage
import com.ledgerops.counter.core.designsystem.AppPressScaleBox
import com.ledgerops.counter.core.designsystem.AppPrimaryButton
import com.ledgerops.counter.core.designsystem.AppSettingsDivider
import com.ledgerops.counter.core.designsystem.AppSettingsGroup
import com.ledgerops.counter.core.designsystem.AppText
import com.ledgerops.counter.core.designsystem.AppTextField
import com.ledgerops.counter.core.designsystem.AppTheme
import com.ledgerops.counter.core.designsystem.GlidingSegmentedTabs
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private enum class AuthTab { SIGN_IN, CREATE }

private data class AmbientDust(
    val angle: Float,
    val radiusDp: Float,
    val speed: Float,
    val sizeDp: Float,
    val phase: Float,
)

/**
 * Calm, minimalist 3-step Chahal onboarding:
 * - Zero eyebrow badges, zero aurora blobs, zero logo borders, zero form clutter.
 * - Step 0: Frameless sculptural emblem + quiet editorial welcome.
 * - Step 1: Clean two-row phone role selection (Owner vs Counter Staff).
 * - Step 2: Single-focus Sign In / Create Account with understated "Continue offline" beneath.
 */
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

    var authTab by remember { mutableStateOf(AuthTab.SIGN_IN) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var advancedExpanded by remember { mutableStateOf(false) }
    var serverUrl by remember { mutableStateOf(initialSupabaseUrl) }
    var serverKey by remember { mutableStateOf(initialSupabaseKey) }

    val hasPreconfiguredSupabase = initialSupabaseUrl.isNotBlank() && initialSupabaseKey.isNotBlank()

    // Crisp tactile error shake on auth failure
    val errorShake = remember { Animatable(0f) }
    LaunchedEffect(authError) {
        if (!authError.isNullOrBlank()) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            listOf(-12f, 12f, -8f, 8f, -4f, 0f).forEach { target ->
                errorShake.animateTo(target, tween(42))
            }
        }
    }

    val ambient = rememberInfiniteTransition(label = "onboardingDust")
    val driftPhase by ambient.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
        label = "driftPhase",
    )

    val pageBg = if (colors.isDark) Color.Black else colors.background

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
            // Ultra-minimal top bar: quiet Back text, razor-thin 3-dot progress, quiet language toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.width(68.dp), contentAlignment = Alignment.CenterStart) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = step > 0,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(120)),
                    ) {
                        AppPressScaleBox(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClearAuthFeedback()
                                step = (step - 1).coerceAtLeast(0)
                            },
                            modifier = Modifier.padding(vertical = 8.dp),
                        ) {
                            AppText(
                                text = "Back",
                                style = AppTheme.typography.body.copy(fontWeight = FontWeight.Medium),
                                color = colors.inkMuted,
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(3) { idx ->
                        val active = idx == step
                        val w by animateDpAsState(
                            targetValue = if (active) 22.dp else 6.dp,
                            animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
                            label = "stepDotW",
                        )
                        Box(
                            modifier = Modifier
                                .width(w)
                                .height(4.dp)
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
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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

            // Clean directional step transition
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
                            slideInHorizontally(spring(0.92f, 360f)) { if (forward) it / 4 else -it / 4 } +
                                fadeIn(tween(240, easing = FastOutSlowInEasing))
                            ) togetherWith (
                            slideOutHorizontally(spring(0.94f, 400f)) { if (forward) -it / 5 else it / 5 } +
                                fadeOut(tween(150))
                            )
                    },
                    label = "onboardingSteps",
                    modifier = Modifier.fillMaxSize(),
                ) { activeStep ->
                    when (activeStep) {
                        0 -> WelcomeStep(driftPhase = driftPhase)
                        1 -> RoleStep(
                            selectedRole = selectedRole,
                            onSelectRole = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedRole = it
                            },
                        )
                        else -> AccountStep(
                            authTab = authTab,
                            email = email,
                            password = password,
                            passwordVisible = passwordVisible,
                            displayName = displayName,
                            storeCode = storeCode,
                            hasPreconfiguredSupabase = hasPreconfiguredSupabase,
                            advancedExpanded = advancedExpanded,
                            serverUrl = serverUrl,
                            serverKey = serverKey,
                            authBusy = authBusy,
                            authError = authError,
                            authNotice = authNotice,
                            errorShakeOffset = errorShake.value,
                            onAuthTabChange = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClearAuthFeedback()
                                authTab = it
                            },
                            onEmailChange = { email = it },
                            onPasswordChange = { password = it },
                            onTogglePasswordVisible = { passwordVisible = !passwordVisible },
                            onDisplayNameChange = { displayName = it },
                            onStoreCodeChange = { storeCode = it.uppercase() },
                            onToggleAdvanced = { advancedExpanded = !advancedExpanded },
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
                                val fallbackName = displayName.ifBlank {
                                    if (selectedRole == UserRole.ADMIN) "Owner" else "Counter"
                                }
                                onContinueOffline(selectedRole, fallbackName, storeCode, true)
                            },
                        )
                    }
                }
            }

            // Bottom single primary button for steps 0 & 1
            if (step < 2) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 22.dp),
                ) {
                    AppPrimaryButton(
                        text = "Continue",
                        icon = AppIcons.ArrowRight,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            step = (step + 1).coerceAtMost(2)
                        },
                        height = 56.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun WelcomeStep(driftPhase: Float) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings

    // Staggered editorial entrance (emblem -> title -> subtitle)
    val emblemReveal = remember { Animatable(0f) }
    val titleReveal = remember { Animatable(0f) }
    val subReveal = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        emblemReveal.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        delay(100L)
        titleReveal.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        delay(200L)
        subReveal.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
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
            .padding(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Frameless sculptural glass "C" floating silently with gentle micro-white stardust
        Box(
            modifier = Modifier
                .size(236.dp)
                .graphicsLayer {
                    alpha = emblemReveal.value
                    val sc = lerp(0.92f, 1f, emblemReveal.value)
                    scaleX = sc
                    scaleY = sc
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                dust.forEach { d ->
                    val theta = d.angle + driftPhase * d.speed
                    val r = d.radiusDp.dp.toPx() + sin(driftPhase * 1.5f + d.phase) * 5.dp.toPx()
                    val twinkle = 0.14f + 0.38f * (0.5f + 0.5f * sin(driftPhase * 2f + d.phase))
                    drawCircle(
                        color = particleColor.copy(alpha = twinkle),
                        radius = d.sizeDp.dp.toPx(),
                        center = Offset(cx + cos(theta) * r, cy + sin(theta) * r),
                    )
                }
            }

            // Sculptural transparent glass "C" — zero circle or box backdrop in either theme
            Box(
                modifier = Modifier.size(152.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val backGlow = if (colors.isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.40f)
                    drawCircle(
                        brush = androidx.compose.ui.graphics.Brush.radialGradient(
                            0.0f to backGlow,
                            1.0f to Color.Transparent,
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.minDimension * 0.50f,
                        ),
                    )
                }
                Image(
                    painter = painterResource(id = R.drawable.chahal_emblem),
                    contentDescription = strings.storeName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        AppText(
            text = strings.storeName,
            style = AppTheme.typography.displayHero.copy(fontSize = 44.sp, lineHeight = 48.sp),
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer {
                alpha = titleReveal.value
                translationY = (1f - titleReveal.value) * 14.dp.toPx()
            },
        )

        Spacer(Modifier.height(12.dp))

        AppText(
            text = "Fast counter billing, stock notes, and khata — designed for every hand in the shop.",
            style = AppTheme.typography.body.copy(fontSize = 15.5.sp, lineHeight = 23.sp),
            color = colors.inkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 14.dp)
                .graphicsLayer {
                    alpha = subReveal.value
                    translationY = (1f - subReveal.value) * 12.dp.toPx()
                },
        )
    }
}

@Composable
private fun RoleStep(
    selectedRole: UserRole,
    onSelectRole: (UserRole) -> Unit,
) {
    val colors = AppTheme.colors
    val headerReveal = remember { Animatable(0f) }
    val cardReveal = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        headerReveal.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        delay(90L)
        cardReveal.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 36.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.graphicsLayer {
                alpha = headerReveal.value
                translationY = (1f - headerReveal.value) * 14.dp.toPx()
            },
        ) {
            AppText(
                text = "Who uses this phone?",
                style = AppTheme.typography.displayHero.copy(fontSize = 34.sp, lineHeight = 40.sp),
            )
            AppText(
                text = "Counter Staff phones keep the Owner tab completely hidden so billing stays simple.",
                style = AppTheme.typography.body.copy(fontSize = 15.sp, lineHeight = 22.sp),
                color = colors.inkMuted,
            )
        }

        Box(
            modifier = Modifier.graphicsLayer {
                alpha = cardReveal.value
                translationY = (1f - cardReveal.value) * 16.dp.toPx()
            },
        ) {
            AppSettingsGroup {
                RoleOptionRow(
                    title = "Owner",
                    subtitle = "Counter, To Buy, Bills, plus locked Owner Vault for prices, returns & khata.",
                    selected = selectedRole == UserRole.ADMIN,
                    onClick = { onSelectRole(UserRole.ADMIN) },
                )
                AppSettingsDivider()
                RoleOptionRow(
                    title = "Counter Staff",
                    subtitle = "Clean Counter, To Buy & Bills only. Sensitive owner tools stay hidden.",
                    selected = selectedRole == UserRole.STAFF,
                    onClick = { onSelectRole(UserRole.STAFF) },
                )
            }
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
private fun AccountStep(
    authTab: AuthTab,
    email: String,
    password: String,
    passwordVisible: Boolean,
    displayName: String,
    storeCode: String,
    hasPreconfiguredSupabase: Boolean,
    advancedExpanded: Boolean,
    serverUrl: String,
    serverKey: String,
    authBusy: Boolean,
    authError: String?,
    authNotice: String?,
    errorShakeOffset: Float,
    onAuthTabChange: (AuthTab) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisible: () -> Unit,
    onDisplayNameChange: (String) -> Unit,
    onStoreCodeChange: (String) -> Unit,
    onToggleAdvanced: () -> Unit,
    onServerUrlChange: (String) -> Unit,
    onServerKeyChange: (String) -> Unit,
    onSubmitCloudAuth: () -> Unit,
    onContinueOffline: () -> Unit,
) {
    val colors = AppTheme.colors
    val headerReveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        headerReveal.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 28.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.graphicsLayer {
                alpha = headerReveal.value
                translationY = (1f - headerReveal.value) * 12.dp.toPx()
            },
        ) {
            AnimatedContent(
                targetState = authTab,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "authHeading",
            ) { tab ->
                AppText(
                    text = if (tab == AuthTab.SIGN_IN) "Sign in" else "Create account",
                    style = AppTheme.typography.displayHero.copy(fontSize = 34.sp, lineHeight = 40.sp),
                )
            }
            AppText(
                text = "Sync items, bills, and khata cleanly across your family phones.",
                style = AppTheme.typography.body.copy(fontSize = 15.sp, lineHeight = 22.sp),
                color = colors.inkMuted,
            )
        }

        GlidingSegmentedTabs(
            items = listOf(AuthTab.SIGN_IN to "Sign In", AuthTab.CREATE to "Create Account"),
            selected = authTab,
            onSelect = onAuthTabChange,
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AnimatedVisibility(
                visible = authTab == AuthTab.CREATE,
                enter = expandVertically(spring(0.88f, 380f)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(110)),
            ) {
                AppTextField(
                    value = displayName,
                    onValueChange = onDisplayNameChange,
                    placeholder = "Your name",
                )
            }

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

            if (!hasPreconfiguredSupabase) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onToggleAdvanced,
                        )
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppText(
                        text = "Server settings",
                        style = AppTheme.typography.label,
                        color = colors.inkMuted,
                    )
                    AppIcon(
                        imageVector = if (advancedExpanded) AppIcons.ChevronUp else AppIcons.ChevronDown,
                        tint = colors.inkMuted,
                        size = 15.dp,
                    )
                }

                AnimatedVisibility(
                    visible = advancedExpanded,
                    enter = expandVertically(spring(0.88f, 380f)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(160)) + fadeOut(tween(110)),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppTextField(
                            value = storeCode,
                            onValueChange = onStoreCodeChange,
                            placeholder = "Store code (e.g. CHAHAL-01)",
                        )
                        AppTextField(
                            value = serverUrl,
                            onValueChange = onServerUrlChange,
                            placeholder = "Supabase URL",
                        )
                        AppTextField(
                            value = serverKey,
                            onValueChange = onServerKeyChange,
                            placeholder = "Supabase anon key",
                        )
                    }
                }
            }
        }

        if (!authError.isNullOrBlank()) {
            AppText(
                text = authError,
                style = AppTheme.typography.label.copy(fontWeight = FontWeight.Medium),
                color = colors.danger,
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .graphicsLayer { translationX = errorShakeOffset },
            )
        }

        if (!authNotice.isNullOrBlank()) {
            AppText(
                text = authNotice,
                style = AppTheme.typography.label.copy(fontWeight = FontWeight.Medium),
                color = colors.price,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AppPrimaryButton(
                text = when {
                    authBusy -> "Connecting…"
                    authTab == AuthTab.SIGN_IN -> "Sign In"
                    else -> "Create Account"
                },
                icon = AppIcons.ArrowRight,
                enabled = !authBusy && email.isNotBlank() && password.length >= 6,
                onClick = onSubmitCloudAuth,
                height = 56.dp,
                modifier = Modifier.fillMaxWidth(),
            )

            AppPressScaleBox(
                onClick = onContinueOffline,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                AppText(
                    text = "Continue offline instead",
                    style = AppTheme.typography.body.copy(fontWeight = FontWeight.Medium),
                    color = colors.inkMuted,
                )
            }
        }
    }
}
