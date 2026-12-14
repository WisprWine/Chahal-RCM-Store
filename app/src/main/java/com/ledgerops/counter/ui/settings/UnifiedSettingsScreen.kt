package com.ledgerops.counter.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.ledgerops.counter.BuildConfig
import com.ledgerops.counter.R
import com.ledgerops.counter.core.auth.UserRole
import com.ledgerops.counter.core.backdrop.catalog.components.GlassNavConfig
import com.ledgerops.counter.core.designsystem.AppBadge
import com.ledgerops.counter.core.designsystem.AppDangerButton
import com.ledgerops.counter.core.designsystem.AppIcon
import com.ledgerops.counter.core.designsystem.AppIconCircleButton
import com.ledgerops.counter.core.designsystem.AppIcons
import com.ledgerops.counter.core.designsystem.AppLanguage
import com.ledgerops.counter.core.designsystem.AppPressScaleBox
import com.ledgerops.counter.core.designsystem.AppPrimaryButton
import com.ledgerops.counter.core.designsystem.AppSettingsDivider
import com.ledgerops.counter.core.designsystem.AppSettingsGroup
import com.ledgerops.counter.core.designsystem.AppSettingsNavRow
import com.ledgerops.counter.core.designsystem.AppSwitch
import com.ledgerops.counter.core.designsystem.AppText
import com.ledgerops.counter.core.designsystem.AppTextField
import com.ledgerops.counter.core.designsystem.AppTheme
import com.ledgerops.counter.core.designsystem.AppTonalPill
import com.ledgerops.counter.core.designsystem.GlidingSegmentedTabs
import com.ledgerops.counter.core.designsystem.LocalAppFeedback
import com.ledgerops.counter.core.designsystem.LocalThemeMorph
import com.ledgerops.counter.core.designsystem.OneUiCollapsingScaffold
import com.ledgerops.counter.core.designsystem.ThemePreference
import com.ledgerops.counter.core.designsystem.appGlassSurface
import com.ledgerops.counter.core.designsystem.directionalSlideTransform
import com.ledgerops.counter.core.designsystem.rememberOneUiCollapseState
import com.ledgerops.counter.ui.StoreUiState
import java.util.Locale
import kotlin.math.roundToInt

private enum class SettingsPage {
    ROOT,
    ACCOUNT,
    APPEARANCE,
    LIQUID_GLASS,
    SHOP,
    ABOUT,
}

@Composable
fun UnifiedSettingsScreen(
    state: StoreUiState,
    onSetTheme: (ThemePreference) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetSound: (Boolean) -> Unit,
    onUpdateGlassConfig: (GlassNavConfig) -> Unit,
    onResetGlassConfig: () -> Unit,
    onAddShelf: (String) -> Unit,
    onMoveShelf: (index: Int, delta: Int) -> Unit,
    onPopulateMockData: () -> Unit,
    onSwitchLocalRole: (UserRole) -> Unit,
    onSwitchAccount: () -> Unit,
    onSignOut: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onInGlassSubpageChange: (Boolean) -> Unit,
    onClose: () -> Unit,
    isVisible: Boolean = true,
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings
    val feedback = LocalAppFeedback.current
    var page by remember { mutableStateOf(SettingsPage.ROOT) }
    var lastOrdinal by remember { mutableStateOf(0) }

    val collapseRoot = rememberOneUiCollapseState()
    val collapseAccount = rememberOneUiCollapseState()
    val collapseAppearance = rememberOneUiCollapseState()
    val collapseGlass = rememberOneUiCollapseState()
    val collapseShop = rememberOneUiCollapseState()
    val collapseAbout = rememberOneUiCollapseState()

    val scrollRoot = rememberScrollState()
    val scrollAccount = rememberScrollState()
    val scrollAppearance = rememberScrollState()
    val scrollGlass = rememberScrollState()
    val scrollShop = rememberScrollState()
    val scrollAbout = rememberScrollState()

    LaunchedEffect(page) {
        onInGlassSubpageChange(page == SettingsPage.LIQUID_GLASS)
    }

    fun navigateTo(target: SettingsPage) {
        feedback?.tap()
        lastOrdinal = page.ordinal
        page = target
    }

    fun navigateBack() {
        feedback?.tap()
        when (page) {
            SettingsPage.ROOT -> onClose()
            SettingsPage.LIQUID_GLASS -> {
                lastOrdinal = page.ordinal
                page = SettingsPage.APPEARANCE
            }
            else -> {
                lastOrdinal = page.ordinal
                page = SettingsPage.ROOT
            }
        }
    }

    val currentNavigateBack by rememberUpdatedState(::navigateBack)
    BackHandler(enabled = isVisible) {
        currentNavigateBack()
    }

    AnimatedContent(
        targetState = page,
        transitionSpec = {
            directionalSlideTransform<SettingsPage>(
                isForward = targetState.ordinal >= lastOrdinal,
                offsetFraction = 3,
            )
        },
        label = "unifiedSettingsSubPage",
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) { activePage ->
        val pageTitle = when (activePage) {
            SettingsPage.ROOT -> strings.settingsTitle
            SettingsPage.ACCOUNT -> strings.accountTitle
            SettingsPage.APPEARANCE -> strings.displayPrefs
            SettingsPage.LIQUID_GLASS -> strings.glassTitle
            SettingsPage.SHOP -> strings.shopShelvesTitle
            SettingsPage.ABOUT -> strings.aboutTitle
        }
        val activeCollapse = when (activePage) {
            SettingsPage.ROOT -> collapseRoot
            SettingsPage.ACCOUNT -> collapseAccount
            SettingsPage.APPEARANCE -> collapseAppearance
            SettingsPage.LIQUID_GLASS -> collapseGlass
            SettingsPage.SHOP -> collapseShop
            SettingsPage.ABOUT -> collapseAbout
        }
        val activeScroll = when (activePage) {
            SettingsPage.ROOT -> scrollRoot
            SettingsPage.ACCOUNT -> scrollAccount
            SettingsPage.APPEARANCE -> scrollAppearance
            SettingsPage.LIQUID_GLASS -> scrollGlass
            SettingsPage.SHOP -> scrollShop
            SettingsPage.ABOUT -> scrollAbout
        }
        val bottomSpace = if (activePage == SettingsPage.LIQUID_GLASS) 136.dp else 44.dp

        OneUiCollapsingScaffold(
            title = pageTitle,
            collapseState = activeCollapse,
            navigationIcon = {
                AppIconCircleButton(
                    icon = AppIcons.ChevronLeft,
                    contentDescription = "Back",
                    onClick = ::navigateBack,
                )
            },
            actions = {
                if (activePage == SettingsPage.LIQUID_GLASS) {
                    AppTonalPill(
                        text = "Reset",
                        onClick = {
                            feedback?.undo()
                            onResetGlassConfig()
                        },
                    )
                }
            },
        ) { topInsetPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(activeScroll)
                    .padding(horizontal = 20.dp)
                    .padding(top = topInsetPadding, bottom = bottomSpace)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                when (activePage) {
                    SettingsPage.ROOT -> SettingsRootContent(
                        state = state,
                        onSetSound = onSetSound,
                        onOpenPage = ::navigateTo,
                        onReplayOnboarding = {
                            feedback?.tap()
                            onReplayOnboarding()
                        },
                    )
                    SettingsPage.ACCOUNT -> SettingsAccountContent(
                        state = state,
                        onSwitchLocalRole = onSwitchLocalRole,
                        onSwitchAccount = {
                            feedback?.tap()
                            onSwitchAccount()
                        },
                        onSignOut = {
                            feedback?.tap()
                            onSignOut()
                        },
                    )
                    SettingsPage.APPEARANCE -> SettingsAppearanceContent(
                        state = state,
                        onSetTheme = onSetTheme,
                        onSetLanguage = onSetLanguage,
                        onSetSound = onSetSound,
                        onOpenLiquidGlass = { navigateTo(SettingsPage.LIQUID_GLASS) },
                    )
                    SettingsPage.LIQUID_GLASS -> SettingsLiquidGlassContent(
                        config = state.prefs.glassConfig,
                        onUpdateConfig = onUpdateGlassConfig,
                        onSetTheme = onSetTheme,
                    )
                    SettingsPage.SHOP -> SettingsShopContent(
                        state = state,
                        onAddShelf = { name ->
                            feedback?.confirm()
                            onAddShelf(name)
                        },
                        onMoveShelf = { idx, delta ->
                            feedback?.tap()
                            onMoveShelf(idx, delta)
                        },
                        onPopulateMockData = {
                            feedback?.confirm()
                            onPopulateMockData()
                        },
                    )
                    SettingsPage.ABOUT -> SettingsAboutContent(
                        onReplayOnboarding = {
                            feedback?.tap()
                            onReplayOnboarding()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsRootContent(
    state: StoreUiState,
    onSetSound: (Boolean) -> Unit,
    onOpenPage: (SettingsPage) -> Unit,
    onReplayOnboarding: () -> Unit,
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings
    val displayName = state.prefs.account.displayName.ifBlank {
        if (state.isAdmin) "Owner" else "Counter Staff"
    }
    val initial = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "C"
    val themeSummary = when (state.prefs.theme) {
        ThemePreference.SYSTEM -> strings.themeSystem
        ThemePreference.LIGHT -> strings.themeLight
        ThemePreference.DARK -> strings.themeDark
    }
    val langSummary = if (state.prefs.language == AppLanguage.PA) strings.langPunjabi else strings.langEnglish

    // Profile Identity Hero Row -> Account Sub-page
    AppSettingsGroup {
        AppPressScaleBox(
            onClick = { onOpenPage(SettingsPage.ACCOUNT) },
            scaleOnPress = 0.985f,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .appGlassSurface(shape = CircleShape, elevated = true),
                    contentAlignment = Alignment.Center,
                ) {
                    AppText(
                        text = initial,
                        style = AppTheme.typography.title.copy(fontSize = 20.sp),
                        color = colors.ink,
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    AppText(text = displayName, style = AppTheme.typography.title.copy(fontSize = 18.sp), maxLines = 1)
                    AppText(
                        text = state.prefs.account.email.ifBlank {
                            if (state.isAdmin) "Owner Account" else "Counter Account"
                        },
                        style = AppTheme.typography.label,
                        color = colors.inkMuted,
                        maxLines = 1,
                    )
                }
                AppBadge(
                    text = if (state.isAdmin) "OWNER" else "STAFF",
                    color = if (colors.isDark) Color.Black else colors.surfaceSubtle,
                    textColor = if (state.isAdmin) colors.price else colors.inkMuted,
                    glassBorder = true,
                )
                AppIcon(imageVector = AppIcons.ChevronRight, tint = colors.inkSubtle, size = 16.dp)
            }
        }
    }

    // Main Settings Groups
    AppSettingsGroup(title = "GENERAL") {
        AppSettingsNavRow(
            title = strings.displayPrefs,
            subtitle = "Theme, language & liquid glass",
            value = "$themeSummary, $langSummary",
            leadingIcon = AppIcons.Sliders,
            onClick = { onOpenPage(SettingsPage.APPEARANCE) },
        )
        AppSettingsDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .appGlassSurface(shape = RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(imageVector = AppIcons.Check, tint = colors.ink, size = 16.dp)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    AppText(text = strings.soundFeedback, style = AppTheme.typography.bodyBold)
                    AppText(text = "Crisp click on billing & undo", style = AppTheme.typography.label, color = colors.inkMuted)
                }
            }
            AppSwitch(
                checked = state.prefs.soundEnabled,
                onCheckedChange = onSetSound,
            )
        }
    }

    if (state.isAdmin) {
        AppSettingsGroup(title = "STORE") {
            AppSettingsNavRow(
                title = strings.shopShelvesTitle,
                subtitle = "Arrange counter sections & demo pack",
                value = "${state.shelves.size}",
                leadingIcon = AppIcons.CounterGrid,
                onClick = { onOpenPage(SettingsPage.SHOP) },
            )
        }
    }

    AppSettingsGroup(title = "INFO") {
        AppSettingsNavRow(
            title = "Replay Welcome",
            subtitle = "Watch startup & onboarding flow",
            leadingIcon = AppIcons.ArrowRight,
            onClick = onReplayOnboarding,
        )
        AppSettingsDivider()
        AppSettingsNavRow(
            title = "${strings.aboutTitle} ${strings.storeName}",
            subtitle = "Version & store setup",
            value = "v${BuildConfig.VERSION_NAME}",
            leadingIcon = AppIcons.Droplet,
            onClick = { onOpenPage(SettingsPage.ABOUT) },
        )
    }
}

@Composable
private fun SettingsAccountContent(
    state: StoreUiState,
    onSwitchLocalRole: (UserRole) -> Unit,
    onSwitchAccount: () -> Unit,
    onSignOut: () -> Unit,
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings
    val account = state.prefs.account
    val displayName = account.displayName.ifBlank { if (state.isAdmin) strings.ownerRoleTitle else strings.staffRoleTitle }

    AppSettingsGroup(title = "IDENTITY") {
        AccountInfoRow(label = "Name", value = displayName)
        AppSettingsDivider()
        if (account.email.isNotBlank()) {
            AccountInfoRow(label = "Email", value = account.email)
            AppSettingsDivider()
        }
        AccountInfoRow(
            label = "Access",
            value = if (state.isAdmin) "Owner (All tabs)" else "Staff (Counter, To Buy, Bills)",
            valueColor = if (state.isAdmin) colors.price else colors.ink,
        )
    }

    if (account.isOfflineLocal) {
        AppSettingsGroup(title = "LOCAL MODE ROLE") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppText(
                    text = "Switch role on this device",
                    style = AppTheme.typography.label,
                    color = colors.inkMuted,
                )
                GlidingSegmentedTabs(
                    items = listOf(UserRole.ADMIN to "Owner", UserRole.STAFF to "Staff"),
                    selected = account.role,
                    onSelect = onSwitchLocalRole,
                )
            }
        }
    }

    AppSettingsGroup(title = "SESSION") {
        AppPressScaleBox(
            onClick = onSwitchAccount,
            scaleOnPress = 0.985f,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppText(
                    text = if (account.isOfflineLocal) strings.signInBtn else strings.switchAccountLabel,
                    style = AppTheme.typography.bodyBold,
                )
                AppIcon(imageVector = AppIcons.ArrowRight, tint = colors.inkMuted, size = 16.dp)
            }
        }
    }

    AppDangerButton(
        text = strings.signOutLabel,
        onClick = onSignOut,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun AccountInfoRow(
    label: String,
    value: String,
    valueColor: Color = AppTheme.colors.ink,
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 15.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppText(text = label, style = AppTheme.typography.body, color = colors.inkMuted)
        AppText(text = value, style = AppTheme.typography.bodyBold, color = valueColor)
    }
}

@Composable
private fun SettingsAppearanceContent(
    state: StoreUiState,
    onSetTheme: (ThemePreference) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetSound: (Boolean) -> Unit,
    onOpenLiquidGlass: () -> Unit,
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings
    val feedback = LocalAppFeedback.current
    val themeMorph = LocalThemeMorph.current
    val systemDark = isSystemInDarkTheme()

    AppSettingsGroup(title = "THEME") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GlidingSegmentedTabs(
                items = listOf(
                    ThemePreference.SYSTEM to strings.themeSystem,
                    ThemePreference.LIGHT to strings.themeLight,
                    ThemePreference.DARK to strings.themeDark,
                ),
                selected = state.prefs.theme,
                onSelect = onSetTheme,
                onSelectWithOrigin = { pref, origin ->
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
                        onSetTheme(pref)
                    }
                },
            )
        }
    }

    AppSettingsGroup(title = "LANGUAGE") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GlidingSegmentedTabs(
                items = listOf(
                    AppLanguage.EN to strings.langEnglish,
                    AppLanguage.PA to strings.langPunjabi,
                ),
                selected = state.prefs.language,
                onSelect = onSetLanguage,
            )
        }
    }

    AppSettingsGroup(title = "NAVIGATION & FEEDBACK") {
        AppSettingsNavRow(
            title = strings.glassTitle,
            subtitle = "Tune bottom bar refraction, blur & clarity",
            value = if (state.prefs.glassConfig.enabled) "On" else "Off",
            leadingIcon = AppIcons.Droplet,
            onClick = onOpenLiquidGlass,
        )
        AppSettingsDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppText(text = strings.soundFeedback, style = AppTheme.typography.bodyBold)
            AppSwitch(checked = state.prefs.soundEnabled, onCheckedChange = onSetSound)
        }
    }
}

@Composable
private fun SettingsLiquidGlassContent(
    config: GlassNavConfig,
    onUpdateConfig: (GlassNavConfig) -> Unit,
    onSetTheme: (ThemePreference) -> Unit,
) {
    val colors = AppTheme.colors
    val feedback = LocalAppFeedback.current
    val themeMorph = LocalThemeMorph.current
    val systemDark = isSystemInDarkTheme()

    AppSettingsGroup(title = "SURFACE & CLARITY") {
        Box(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    AppText(text = "Liquid Glass Nav Shader", style = AppTheme.typography.bodyBold)
                    AppText(text = "Live bottom bar refraction & blur", style = AppTheme.typography.label, color = colors.inkMuted)
                }
                AppSwitch(
                    checked = config.enabled,
                    onCheckedChange = { onUpdateConfig(config.copy(enabled = it)) },
                )
            }
        }
        AppSettingsDivider()
        Box(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppText(text = "Preview Surface Mode", style = AppTheme.typography.bodyBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(ThemePreference.DARK to "Dark", ThemePreference.LIGHT to "Light").forEach { (pref, lbl) ->
                        val active = (pref == ThemePreference.DARK && colors.isDark) ||
                            (pref == ThemePreference.LIGHT && !colors.isDark)
                        var chipOrigin by remember(pref) { mutableStateOf<Offset?>(null) }
                        AppPressScaleBox(
                            onClick = {
                                if (themeMorph != null) {
                                    themeMorph.trigger(
                                        targetPref = pref,
                                        currentIsDark = colors.isDark,
                                        systemIsDark = systemDark,
                                        origin = chipOrigin,
                                        feedback = feedback,
                                        onCommit = onSetTheme,
                                    )
                                } else {
                                    feedback?.tap()
                                    onSetTheme(pref)
                                }
                            },
                            modifier = Modifier
                                .onGloballyPositioned { coords ->
                                    chipOrigin = coords.boundsInRoot().center
                                }
                                .appGlassSurface(
                                    shape = CircleShape,
                                    fillColor = if (active) colors.primary else colors.surfaceSubtle,
                                )
                                .padding(horizontal = 13.dp, vertical = 7.dp),
                        ) {
                            AppText(
                                text = lbl,
                                style = AppTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                                color = if (active) colors.primaryInk else colors.ink,
                            )
                        }
                    }
                }
            }
        }
        AppSettingsDivider()
        Box(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            GlassSliderRow(
                label = "Surface Tint Opacity",
                value = config.surfaceOpacity,
                range = 0.01f..0.85f,
                valueLabel = String.format(Locale.US, "%.2f", config.surfaceOpacity),
                onValueChange = { onUpdateConfig(config.copy(surfaceOpacity = it)) },
            )
        }
        AppSettingsDivider()
        Box(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            GlassSliderRow(
                label = "Blur Radius",
                value = config.blurRadiusDp.coerceIn(0f, 6f),
                range = 0f..6f,
                valueLabel = String.format(Locale.US, "%.1f dp", config.blurRadiusDp.coerceIn(0f, 6f)),
                onValueChange = { onUpdateConfig(config.copy(blurRadiusDp = it.coerceIn(0f, 6f))) },
            )
        }
        AppSettingsDivider()
        Box(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            GlassSliderRow(
                label = "Backdrop Vibrancy",
                value = config.vibrancy,
                range = 0.5f..2.5f,
                valueLabel = String.format(Locale.US, "%.2fx", config.vibrancy),
                onValueChange = { onUpdateConfig(config.copy(vibrancy = it)) },
            )
        }
        AppSettingsDivider()
        Box(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            GlassSliderRow(
                label = "Highlight Rim Alpha",
                value = config.highlightOpacity,
                range = 0f..1f,
                valueLabel = String.format(Locale.US, "%.2f", config.highlightOpacity),
                onValueChange = { onUpdateConfig(config.copy(highlightOpacity = it)) },
            )
        }
    }

    AppSettingsGroup(title = "REFRACTION LENS & PUCK") {
        Box(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            GlassSliderRow(
                label = "Lens Height",
                value = config.lensHeightDp,
                range = 0f..40f,
                valueLabel = "${config.lensHeightDp.roundToInt()} dp",
                onValueChange = { onUpdateConfig(config.copy(lensHeightDp = it)) },
            )
        }
        AppSettingsDivider()
        Box(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            GlassSliderRow(
                label = "Lens Refraction Amount",
                value = config.lensAmountDp,
                range = 0f..48f,
                valueLabel = "${config.lensAmountDp.roundToInt()} dp",
                onValueChange = { onUpdateConfig(config.copy(lensAmountDp = it)) },
            )
        }
        AppSettingsDivider()
        Box(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            GlassSliderRow(
                label = "Puck Tint Opacity",
                value = config.puckOpacity,
                range = 0.01f..0.45f,
                valueLabel = String.format(Locale.US, "%.2f", config.puckOpacity),
                onValueChange = { onUpdateConfig(config.copy(puckOpacity = it)) },
            )
        }
        AppSettingsDivider()
        Box(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            GlassSliderRow(
                label = "Puck Drag Magnification",
                value = config.pressScale,
                range = 1.0f..1.45f,
                valueLabel = String.format(Locale.US, "%.2fx", config.pressScale),
                onValueChange = { onUpdateConfig(config.copy(pressScale = it)) },
            )
        }
        AppSettingsDivider()
        Box(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    AppText(text = "3D Depth Shading", style = AppTheme.typography.bodyBold)
                    AppText(text = "Edge curvature refraction depth", style = AppTheme.typography.label, color = colors.inkMuted)
                }
                AppSwitch(
                    checked = config.depthEffect,
                    onCheckedChange = { onUpdateConfig(config.copy(depthEffect = it)) },
                )
            }
        }
        AppSettingsDivider()
        Box(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    AppText(text = "Chromatic Dispersion", style = AppTheme.typography.bodyBold)
                    AppText(text = "Off by default for clear glass", style = AppTheme.typography.label, color = colors.inkMuted)
                }
                AppSwitch(
                    checked = config.chromaticAberration,
                    onCheckedChange = { onUpdateConfig(config.copy(chromaticAberration = it)) },
                )
            }
        }
    }

    // Color Strip at bottom so dragging sliders visibly tests live refraction right above bar
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        listOf(
            Color(0xFFFFFFFF) to "White",
            Color(0xFF34D399) to "₹165",
            Color(0xFFFBBF24) to "Hold",
            Color(0xFF3B82F6) to "UPI",
        ).forEach { (c, lbl) ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(0.75.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                    .background(Brush.verticalGradient(listOf(c, c.copy(alpha = 0.35f)))),
                contentAlignment = Alignment.Center,
            ) {
                AppText(text = lbl, style = AppTheme.typography.bodyBold, color = Color(0xFF08080A))
            }
        }
    }
}

@Composable
private fun SettingsShopContent(
    state: StoreUiState,
    onAddShelf: (String) -> Unit,
    onMoveShelf: (index: Int, delta: Int) -> Unit,
    onPopulateMockData: () -> Unit,
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings
    var shelfNameText by remember { mutableStateOf("") }

    AppSettingsGroup(title = strings.shelfOrder.uppercase()) {
        state.shelves.forEachIndexed { idx, shelf ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppText(
                    text = if (state.prefs.language == AppLanguage.PA) shelf.namePa else shelf.nameEn,
                    style = AppTheme.typography.bodyBold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppIconCircleButton(
                        icon = AppIcons.ChevronUp,
                        contentDescription = "Move Up",
                        onClick = { onMoveShelf(idx, -1) },
                    )
                    AppIconCircleButton(
                        icon = AppIcons.ChevronDown,
                        contentDescription = "Move Down",
                        onClick = { onMoveShelf(idx, 1) },
                    )
                }
            }
            AppSettingsDivider()
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppTextField(
                value = shelfNameText,
                onValueChange = { shelfNameText = it },
                placeholder = strings.shelfNameHint,
                modifier = Modifier.weight(1f),
            )
            AppTonalPill(
                text = strings.addShelf,
                enabled = shelfNameText.isNotBlank(),
                onClick = {
                    if (shelfNameText.isNotBlank()) {
                        onAddShelf(shelfNameText)
                        shelfNameText = ""
                    }
                },
            )
        }
    }

    AppSettingsGroup(title = "DEMO DATA") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                AppText(text = "Sample Store Catalogue", style = AppTheme.typography.bodyBold)
                AppText(
                    text = "Load ready-to-test products, shelves, held baskets, bills & khata tabs.",
                    style = AppTheme.typography.label,
                    color = colors.inkMuted,
                )
            }
            AppPrimaryButton(
                text = "Load Demo Pack",
                icon = AppIcons.Plus,
                onClick = onPopulateMockData,
                height = 46.dp,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SettingsAboutContent(onReplayOnboarding: () -> Unit) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AsyncImage(
            model = R.drawable.chahal_emblem,
            contentDescription = strings.storeName,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(88.dp),
        )
        AppText(
            text = strings.storeName,
            style = AppTheme.typography.displayHero.copy(fontSize = 30.sp),
        )
        AppText(
            text = "Version ${BuildConfig.VERSION_NAME}",
            style = AppTheme.typography.label,
            color = colors.inkMuted,
        )
    }

    AppSettingsGroup(title = "DETAILS") {
        AccountInfoRow(label = "Store", value = "Chahal")
        AppSettingsDivider()
        AccountInfoRow(label = "Currency", value = "INR (₹)")
        AppSettingsDivider()
        AccountInfoRow(label = "Billing Mode", value = "Offline-First")
    }

    AppSettingsGroup(title = "WALKTHROUGH") {
        AppSettingsNavRow(
            title = "Replay Welcome",
            subtitle = "Preview the Chahal startup & onboarding experience",
            leadingIcon = AppIcons.ArrowRight,
            onClick = onReplayOnboarding,
        )
    }
}

@Composable
private fun GlassSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onValueChange: (Float) -> Unit,
) {
    val colors = AppTheme.colors
    val feedback = LocalAppFeedback.current
    val density = LocalDensity.current
    val thumbSizePx = with(density) { 20.dp.toPx() }
    val fraction = ((value - range.start) / (range.endInclusive - range.start).coerceAtLeast(1e-4f)).coerceIn(0f, 1f)
    var trackWidthPx by remember { mutableFloatStateOf(1f) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppText(text = label, style = AppTheme.typography.bodyBold)
            AppText(text = valueLabel, style = AppTheme.typography.mono, color = colors.price)
        }
        fun updateForX(x: Float) {
            val f = (x / trackWidthPx).coerceIn(0f, 1f)
            onValueChange(range.start + f * (range.endInclusive - range.start))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(range) {
                    detectTapGestures { offset ->
                        feedback?.tap()
                        updateForX(offset.x)
                    }
                }
                .pointerInput(range) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        updateForX(change.position.x)
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.cardBorder),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
            )
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val travel = (trackWidthPx - thumbSizePx).coerceAtLeast(0f)
                        translationX = (trackWidthPx * fraction - thumbSizePx * 0.5f).coerceIn(0f, travel)
                    }
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(colors.primary)
                    .border(2.dp, colors.background, CircleShape),
            )
        }
    }
}
