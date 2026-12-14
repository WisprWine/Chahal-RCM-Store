package com.ledgerops.counter.ui

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shadow as TextShadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.ledgerops.counter.core.auth.UserRole
import com.ledgerops.counter.core.backdrop.Backdrop
import com.ledgerops.counter.core.backdrop.backdrops.layerBackdrop
import com.ledgerops.counter.core.backdrop.backdrops.rememberLayerBackdrop
import com.ledgerops.counter.core.backdrop.catalog.components.GlassNavConfig
import com.ledgerops.counter.core.backdrop.catalog.components.LiquidBottomTab
import com.ledgerops.counter.core.backdrop.catalog.components.LiquidBottomTabs
import com.ledgerops.counter.core.backdrop.drawBackdrop
import com.ledgerops.counter.core.backdrop.effects.blur
import com.ledgerops.counter.core.backdrop.effects.colorControls
import com.ledgerops.counter.core.backdrop.effects.lens
import com.ledgerops.counter.core.backdrop.highlight.Highlight
import com.ledgerops.counter.core.backdrop.highlight.HighlightStyle
import com.ledgerops.counter.core.backdrop.shadow.Shadow
import com.ledgerops.counter.core.database.PricingType
import com.ledgerops.counter.core.designsystem.AppLanguage
import com.ledgerops.counter.core.designsystem.AppSettingsDivider
import com.ledgerops.counter.core.designsystem.GlidingSegmentedTabs
import com.ledgerops.counter.core.designsystem.OneUiCollapsingScaffold
import com.ledgerops.counter.core.designsystem.ParticleStreamOverlay
import com.ledgerops.counter.core.designsystem.AppBadge
import com.ledgerops.counter.core.designsystem.AppIcon
import com.ledgerops.counter.core.designsystem.AppIconCircleButton
import com.ledgerops.counter.core.designsystem.AppIcons
import com.ledgerops.counter.core.designsystem.AppPressScaleBox
import com.ledgerops.counter.core.designsystem.AppPrimaryButton
import com.ledgerops.counter.core.designsystem.AppText
import com.ledgerops.counter.core.designsystem.AppTheme
import com.ledgerops.counter.core.designsystem.AppTonalPill
import com.ledgerops.counter.core.designsystem.RollingCounterText
import com.ledgerops.counter.core.designsystem.ThemePreference
import com.ledgerops.counter.core.designsystem.directionalSlideTransform
import com.ledgerops.counter.core.designsystem.LocalAppFeedback
import com.ledgerops.counter.core.designsystem.OneUiScrollCollapseState
import com.ledgerops.counter.core.designsystem.rememberOneUiCollapseState
import com.ledgerops.counter.core.designsystem.rememberParticleFlightController
import com.ledgerops.counter.core.designsystem.rememberAppFeedback
import com.ledgerops.counter.core.designsystem.appGlassSurface
import com.ledgerops.counter.core.media.CameraCaptureSheet
import com.ledgerops.counter.core.security.OwnerLockManager
import com.ledgerops.counter.ui.bills.BillsScreen
import com.ledgerops.counter.ui.bills.HeldBasketDetailSheet
import com.ledgerops.counter.ui.bills.SaleDetailSheet
import com.ledgerops.counter.ui.counter.CheckoutSheet
import com.ledgerops.counter.ui.counter.CounterScreen
import com.ledgerops.counter.ui.counter.LooseWeightSheet
import com.ledgerops.counter.ui.counter.UnlistedItemSheet
import com.ledgerops.counter.ui.counter.VariantPickerSheet
import com.ledgerops.counter.ui.owner.AddEditItemSheet
import com.ledgerops.counter.ui.owner.AddLedgerPartySheet
import com.ledgerops.counter.ui.owner.LedgerAdjustSheet
import com.ledgerops.counter.ui.owner.ManageShelvesSheet
import com.ledgerops.counter.ui.owner.OwnerVaultScreen
import com.ledgerops.counter.ui.owner.ReturnDetailSheet
import com.ledgerops.counter.ui.owner.SnapReturnSheet
import com.ledgerops.counter.ui.onboarding.OnboardingScreen
import com.ledgerops.counter.ui.onboarding.StartupSplashOverlay
import com.ledgerops.counter.ui.settings.UnifiedSettingsScreen
import com.ledgerops.counter.ui.tobuy.SnapToBuySheet
import com.ledgerops.counter.ui.tobuy.ToBuyDetailSheet
import com.ledgerops.counter.ui.tobuy.ToBuyScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class PhotoTarget { TO_BUY, RETURN, ITEM }

@Composable
fun StoreAppRoot(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    AppTheme(
        themePreference = state.prefs.theme,
        language = state.prefs.language,
    ) {
        val colors = AppTheme.colors
        val strings = AppTheme.strings
        val feedback = rememberAppFeedback(state.prefs.soundEnabled)
        val layerBackdrop = rememberLayerBackdrop()
        val flightController = rememberParticleFlightController()
        val scope = rememberCoroutineScope()
        val context = LocalContext.current
        val activity = context as? FragmentActivity
        val view = LocalView.current

        SideEffect {
            val window = (context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !colors.isDark
            controller.isAppearanceLightNavigationBars = !colors.isDark
        }

        var cameraTarget by remember { mutableStateOf<PhotoTarget?>(null) }
        var galleryTarget by remember { mutableStateOf<PhotoTarget?>(null) }
        var suppressNextResumeSplash by remember { mutableStateOf(false) }

        val galleryPicker = rememberLauncherForActivityResult(
            ActivityResultContracts.PickVisualMedia(),
        ) { uri ->
            suppressNextResumeSplash = false
            val target = galleryTarget ?: return@rememberLauncherForActivityResult
            galleryTarget = null
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                val path = viewModel.importUriAsWebp(uri)
                applyCapturedPhoto(target, path, viewModel)
            }
        }

        // Auto-clear transient toast
        LaunchedEffect(state.toastMessage) {
            if (state.toastMessage != null) {
                delay(2000)
                viewModel.clearToast()
            }
        }

        val reducedMotion = AppTheme.reducedMotion
        val showSettings = state.activeSheet is ActiveSheet.Settings
        var inGlassSubpage by remember { mutableStateOf(false) }
        LaunchedEffect(showSettings) {
            if (!showSettings) inGlassSubpage = false
        }
        val hasModalOverlay = (state.activeSheet != null && !showSettings) || cameraTarget != null
        val modalBackShape = remember { RoundedCornerShape(28.dp) }
        val contentScaleState = animateFloatAsState(
            targetValue = if (hasModalOverlay && !reducedMotion) 0.98f else 1f,
            animationSpec = tween(durationMillis = if (reducedMotion) 0 else if (hasModalOverlay) 240 else 160),
            label = "sheetScaleBack",
        )
        val contentAlphaState = animateFloatAsState(
            targetValue = if (hasModalOverlay) 0.72f else 1f,
            animationSpec = tween(durationMillis = if (reducedMotion) 120 else if (hasModalOverlay) 220 else 150),
            label = "sheetAlphaBack",
        )

        val backState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
        NavigationBackHandler(
            state = backState,
            isBackEnabled = !showSettings &&
                !hasModalOverlay &&
                state.prefs.onboardingCompleted &&
                (state.activeTab != MainTab.COUNTER),
            onBackCompleted = {
                feedback.tap()
                when {
                    state.activeTab == MainTab.OWNER && state.showPinPad -> viewModel.togglePinPad(false)
                    state.activeTab == MainTab.OWNER && state.ownerUnlocked && state.ownerSubTab != OwnerSubTab.RETURNS ->
                        viewModel.selectOwnerSubTab(OwnerSubTab.RETURNS)
                    state.activeTab != MainTab.COUNTER -> viewModel.selectTab(MainTab.COUNTER)
                }
            },
        )

        val collapseCounter = rememberOneUiCollapseState()
        val collapseToBuy = rememberOneUiCollapseState()
        val collapseBills = rememberOneUiCollapseState()
        val collapseOwner = rememberOneUiCollapseState()
        val collapseStates = remember(collapseCounter, collapseToBuy, collapseBills, collapseOwner) {
            mapOf(
                MainTab.COUNTER to collapseCounter,
                MainTab.TO_BUY to collapseToBuy,
                MainTab.BILLS to collapseBills,
                MainTab.OWNER to collapseOwner,
            )
        }
        val tabScrolledMap = remember { mutableStateMapOf<MainTab, Boolean>() }
        val activeCollapseState = collapseStates.getValue(state.activeTab)
        val activeTabScrolled = tabScrolledMap[state.activeTab] == true

        val visibleTabs = remember(state.isAdmin) { state.visibleTabs }
        val targetPageIndex = visibleTabs.indexOf(state.activeTab).coerceAtLeast(0)
        val pageSlideOffsetState = animateFloatAsState(
            targetValue = targetPageIndex.toFloat(),
            animationSpec = if (reducedMotion) tween(120) else spring(dampingRatio = 1.0f, stiffness = 480f),
            label = "tabSlideFloat",
        )
        var showStartupSplash by rememberSaveable { mutableStateOf(true) }
        var splashIteration by remember { mutableIntStateOf(1) }
        var splashIsResumeReplay by remember { mutableStateOf(false) }
        var onboardingReplayKey by remember { mutableIntStateOf(0) }
        var wasAppInBackground by remember { mutableStateOf(false) }
        val lifecycleOwner = LocalLifecycleOwner.current

        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_STOP -> {
                        wasAppInBackground = true
                    }
                    Lifecycle.Event.ON_START -> {
                        if (wasAppInBackground) {
                            wasAppInBackground = false
                            if (suppressNextResumeSplash) {
                                suppressNextResumeSplash = false
                            } else {
                                splashIsResumeReplay = true
                                splashIteration += 1
                                showStartupSplash = true
                            }
                        }
                    }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }

        val headerTitle = when (state.activeTab) {
            MainTab.COUNTER -> strings.storeName
            MainTab.TO_BUY -> strings.toBuyTitle
            MainTab.BILLS -> strings.billsTitle
            MainTab.OWNER -> strings.ownerVaultTitle
        }
        val headerSubtitle = when (state.activeTab) {
            MainTab.COUNTER -> ""
            MainTab.TO_BUY -> strings.toBuySub
            MainTab.BILLS -> strings.billsSub
            MainTab.OWNER -> if (state.ownerUnlocked) strings.ownerVaultSub else ""
        }

        val dockVisible by remember(state.activeTab, showSettings, hasModalOverlay, state.basket) {
            derivedStateOf {
                state.activeTab == MainTab.COUNTER &&
                    !showSettings &&
                    !hasModalOverlay &&
                    (state.basket.isNotEmpty() || flightController.hasActiveReverseBursts || flightController.pendingDrainRs > 0)
            }
        }

        LaunchedEffect(state.activeTab) {
            if (state.activeTab != MainTab.COUNTER) {
                flightController.clearImmediate()
            }
        }

        LaunchedEffect(dockVisible) {
            if (!dockVisible) {
                flightController.clearDockGeometry()
            }
        }

        // Bottom content clearance keeps grid items scrollable past floating glass bar (+ checkout capsule if active)
        val bottomInsetClearance = if (dockVisible) 182.dp else 112.dp

        CompositionLocalProvider(LocalAppFeedback provides feedback) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = contentScaleState.value
                        scaleX = s
                        scaleY = s
                        alpha = contentAlphaState.value
                        shape = if (hasModalOverlay) modalBackShape else RectangleShape
                        clip = hasModalOverlay
                    }
                    .background(colors.background),
            ) {
                // Everything inside this box is sampled cleanly by the Convx LiquidBottomTabs shader!
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(layerBackdrop),
                ) {
                    OneUiCollapsingScaffold(
                        title = headerTitle,
                        subtitle = headerSubtitle,
                        collapseState = activeCollapseState,
                        forceTopFade = activeTabScrolled,
                        actions = {
                            if (state.activeTab == MainTab.COUNTER && (state.basket.isNotEmpty() || state.heldBaskets.isNotEmpty())) {
                                val holdBounce = remember { Animatable(1f) }
                                LaunchedEffect(state.heldBaskets.size) {
                                    if (state.heldBaskets.isNotEmpty()) {
                                        holdBounce.snapTo(1.18f)
                                        holdBounce.animateTo(1f, spring(dampingRatio = 0.56f, stiffness = 420f))
                                    }
                                }
                                AppIconCircleButton(
                                    icon = AppIcons.Hold,
                                    contentDescription = strings.hold,
                                    badgeCount = state.heldBaskets.size,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = holdBounce.value
                                        scaleY = holdBounce.value
                                    },
                                    onClick = {
                                        if (state.basket.isNotEmpty()) {
                                            feedback.confirm()
                                            flightController.clearImmediate()
                                            viewModel.parkCurrentBasket()
                                        } else {
                                            feedback.tap()
                                            viewModel.selectTab(MainTab.BILLS)
                                        }
                                    },
                                )
                            }

                            if (state.ownerUnlocked && state.activeTab == MainTab.OWNER) {
                                AppIconCircleButton(
                                    icon = AppIcons.Lock,
                                    contentDescription = strings.lockShort,
                                    onClick = {
                                        feedback.tap()
                                        viewModel.lockOwnerVault()
                                    },
                                )
                            }

                            AppIconCircleButton(
                                icon = AppIcons.Settings,
                                contentDescription = "Settings",
                                active = showSettings,
                                onClick = {
                                    feedback.tap()
                                    viewModel.openSettings()
                                },
                            )
                        },
                    ) { topInsetPadding ->
                        val density = LocalDensity.current
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxSize()
                                .clipToBounds(),
                        ) {
                            val pageWidthPx = with(density) { maxWidth.toPx() }
                            visibleTabs.forEachIndexed { pageIdx, tabEntry ->
                                val isPageVisible by remember(pageIdx, pageSlideOffsetState) {
                                    derivedStateOf { abs(pageIdx.toFloat() - pageSlideOffsetState.value) < 1.02f }
                                }
                                if (isPageVisible) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                translationX = (pageIdx.toFloat() - pageSlideOffsetState.value) * pageWidthPx
                                            },
                                    ) {
                                        when (tabEntry) {
                                MainTab.COUNTER -> CounterScreen(
                                    topInsetPadding = topInsetPadding,
                                    bottomInsetPadding = bottomInsetClearance,
                                    shelves = state.shelves,
                                    allItems = state.items,
                                    basket = state.basket,
                                    searchQuery = state.searchQuery,
                                    selectedShelfId = state.selectedShelfId,
                                    language = state.prefs.language,
                                    flightController = flightController,
                                    onScrollBackwardChange = { tabScrolledMap[MainTab.COUNTER] = it },
                                    onSearchChange = viewModel::setSearchQuery,
                                    onSelectShelf = { id ->
                                        feedback.tap()
                                        viewModel.selectShelf(id)
                                    },
                                    onTapItem = { entry, anchorKey ->
                                        feedback.tap()
                                        if (entry.item.pricingType == PricingType.SINGLE) {
                                            flightController.launchForward(anchorKey, entry.item.sellingPrice)
                                        }
                                        viewModel.onItemTapped(entry)
                                    },
                                    onDecrementItem = { entry, anchorKey ->
                                        feedback.undo()
                                        val lastUnitPrice = state.basket.lastOrNull { it.itemId == entry.item.id }?.unitPrice
                                            ?: entry.item.sellingPrice
                                        flightController.launchReverse(anchorKey, lastUnitPrice)
                                        viewModel.decrementItem(entry.item.id)
                                    },
                                    onOpenUnlisted = {
                                        feedback.tap()
                                        viewModel.openUnlistedSheet()
                                    },
                                    onQuickAddToBuy = { query ->
                                        feedback.confirm()
                                        viewModel.quickAddToBuyFromSearch(query)
                                    },
                                )

                                MainTab.TO_BUY -> ToBuyScreen(
                                    topInsetPadding = topInsetPadding,
                                    bottomInsetPadding = bottomInsetClearance,
                                    state = state,
                                    onScrollBackwardChange = { tabScrolledMap[MainTab.TO_BUY] = it },
                                    onSelectFilter = {
                                        feedback.tap()
                                        viewModel.setToBuyFilter(it)
                                    },
                                    onOpenSnap = {
                                        feedback.tap()
                                        viewModel.openSnapToBuy()
                                    },
                                    onOpenDetail = { entry ->
                                        feedback.tap()
                                        viewModel.openToBuyDetail(entry)
                                    },
                                    onToggleBought = { item ->
                                        if (!item.bought) feedback.confirm() else feedback.tap()
                                        viewModel.toggleToBuyBought(item)
                                    },
                                )

                                MainTab.BILLS -> BillsScreen(
                                    topInsetPadding = topInsetPadding,
                                    bottomInsetPadding = bottomInsetClearance,
                                    state = state,
                                    onScrollBackwardChange = { tabScrolledMap[MainTab.BILLS] = it },
                                    onOpenHeldDetail = { held ->
                                        feedback.tap()
                                        viewModel.openHeldBasketDetail(held)
                                    },
                                    onOpenSaleDetail = { sale ->
                                        feedback.tap()
                                        viewModel.openSaleDetail(sale)
                                    },
                                )

                                MainTab.OWNER -> OwnerVaultScreen(
                                    topInsetPadding = topInsetPadding,
                                    bottomInsetPadding = bottomInsetClearance,
                                    state = state,
                                    onScrollBackwardChange = { tabScrolledMap[MainTab.OWNER] = it },
                                    onRequestBiometricUnlock = {
                                        feedback.tap()
                                        if (activity != null) {
                                            OwnerLockManager.promptUnlock(
                                                activity = activity,
                                                title = strings.ownerVaultTitle,
                                                subtitle = strings.ownerVaultSub,
                                                onUnlocked = {
                                                    feedback.confirm()
                                                    viewModel.unlockOwnerBiometric()
                                                },
                                                onFallbackToPin = { viewModel.togglePinPad(true) },
                                            )
                                        } else {
                                            viewModel.togglePinPad(true)
                                        }
                                    },
                                    onTogglePinPad = {
                                        feedback.tap()
                                        viewModel.togglePinPad(it)
                                    },
                                    onPinKey = { k ->
                                        val unlocked = viewModel.onPinKey(k)
                                        if (unlocked) feedback.confirm() else feedback.tap()
                                    },
                                    onSelectSubTab = {
                                        feedback.tap()
                                        viewModel.selectOwnerSubTab(it)
                                    },
                                    onOpenSnapReturn = {
                                        feedback.tap()
                                        viewModel.openSnapReturn()
                                    },
                                    onOpenReturnDetail = { ret ->
                                        feedback.tap()
                                        viewModel.openReturnDetail(ret)
                                    },
                                    onOpenAddCreditor = {
                                        feedback.tap()
                                        viewModel.openAddCreditor()
                                    },
                                    onOpenAddCustomer = {
                                        feedback.tap()
                                        viewModel.openAddCustomer()
                                    },
                                    onOpenLedgerAdjust = { isSup, id, name, note, page, bal ->
                                        feedback.tap()
                                        viewModel.openLedgerAdjust(isSup, id, name, note, page, bal)
                                    },
                                    onOpenAddEditItem = { iw ->
                                        feedback.tap()
                                        viewModel.openAddEditItem(iw)
                                    },
                                    onOpenManageShelves = {
                                        feedback.tap()
                                        viewModel.openManageShelves()
                                    },
                                )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Full-screen Unified Settings Overlay with sub-pages (kept inside layerBackdrop so Appearance -> Liquid Glass refracts live!)
                    AnimatedVisibility(
                        visible = showSettings,
                        enter = if (reducedMotion) {
                            fadeIn(tween(150))
                        } else {
                            slideInHorizontally(spring(dampingRatio = 1f, stiffness = 420f)) { it / 3 } + fadeIn(tween(220))
                        },
                        exit = if (reducedMotion) {
                            fadeOut(tween(120))
                        } else {
                            slideOutHorizontally(tween(190)) { it / 3 } + fadeOut(tween(140))
                        },
                    ) {
                        UnifiedSettingsScreen(
                            state = state,
                            onSetTheme = {
                                feedback.tap()
                                viewModel.setTheme(it)
                            },
                            onSetLanguage = {
                                feedback.tap()
                                viewModel.setLanguage(it)
                            },
                            onSetSound = viewModel::setSoundEnabled,
                            onUpdateGlassConfig = viewModel::updateGlassConfig,
                            onResetGlassConfig = viewModel::resetGlassConfig,
                            onAddShelf = {
                                feedback.confirm()
                                viewModel.addShelf(it)
                            },
                            onMoveShelf = { idx, delta ->
                                feedback.tap()
                                viewModel.moveShelf(idx, delta)
                            },
                            onPopulateMockData = {
                                feedback.confirm()
                                viewModel.populateMockData()
                            },
                            onSwitchLocalRole = {
                                feedback.tap()
                                viewModel.switchLocalRole(it)
                            },
                            onSwitchAccount = {
                                feedback.tap()
                                viewModel.openOnboarding()
                            },
                            onSignOut = {
                                feedback.undo()
                                viewModel.signOut()
                            },
                            onReplayOnboarding = {
                                feedback.tap()
                                splashIsResumeReplay = false
                                splashIteration += 1
                                showStartupSplash = true
                                onboardingReplayKey += 1
                                viewModel.openOnboarding()
                            },
                            onInGlassSubpageChange = { inGlassSubpage = it },
                            onClose = viewModel::dismissSheet,
                        )
                    }
                }

                // Bottom Chrome Stack: Snug Docked Checkout Capsule (8.dp gap) + Convx Liquid Glass Floating Nav Bar
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 22.dp)
                        .padding(bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AnimatedVisibility(
                        visible = dockVisible,
                        enter = if (reducedMotion) fadeIn(tween(140)) else slideInVertically(tween(220)) { it / 2 } + fadeIn(tween(180)),
                        exit = if (reducedMotion) fadeOut(tween(110)) else slideOutVertically(tween(160)) { it / 2 } + fadeOut(tween(140)),
                    ) {
                        val itemWord = if (state.basketCount == 1) strings.itemSingular else strings.itemPlural
                        val cfg = state.prefs.glassConfig
                        val islandTextShadow = remember(colors.isDark) {
                            if (colors.isDark) {
                                TextShadow(
                                    color = Color.Black.copy(alpha = 0.72f),
                                    offset = Offset(0f, 1.5f),
                                    blurRadius = 5f,
                                )
                            } else {
                                TextShadow(
                                    color = Color.White.copy(alpha = 0.86f),
                                    offset = Offset(0f, 0.5f),
                                    blurRadius = 5f,
                                )
                            }
                        }
                        val secondaryIslandText =
                            if (colors.isDark) Color.White.copy(alpha = 0.78f) else Color(0xFF232220)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AnimatedVisibility(
                                visible = state.canUndo,
                                enter = if (reducedMotion) {
                                    fadeIn(tween(120)) + expandHorizontally(tween(120))
                                } else {
                                    fadeIn(tween(180)) +
                                        scaleIn(initialScale = 0.98f, animationSpec = tween(180)) +
                                        expandHorizontally(animationSpec = spring(dampingRatio = 1.0f, stiffness = 420f))
                                },
                                exit = if (reducedMotion) {
                                    fadeOut(tween(100)) + shrinkHorizontally(tween(100))
                                } else {
                                    fadeOut(tween(140)) +
                                        scaleOut(targetScale = 0.98f, animationSpec = tween(140)) +
                                        shrinkHorizontally(animationSpec = tween(140))
                                },
                            ) {
                                AppPressScaleBox(
                                    onClick = {
                                        feedback.undo()
                                        val delta = viewModel.undoBasket()
                                        if (delta != null && delta.deltaRs != 0 && delta.itemId != null) {
                                            val anchorKey = flightController.findAnchorForItem(delta.itemId)
                                            if (delta.deltaRs < 0) {
                                                flightController.launchReverse(anchorKey, -delta.deltaRs)
                                            } else {
                                                flightController.launchForward(anchorKey, delta.deltaRs)
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .size(62.dp)
                                        .liquidGlassCapsuleSurface(
                                            backdrop = layerBackdrop,
                                            config = cfg,
                                            isDark = colors.isDark,
                                        ),
                                ) {
                                    AppIcon(imageVector = AppIcons.Undo, tint = colors.ink, size = 20.dp)
                                }
                            }

                            Row(
                                modifier = flightController.modifierForDock()
                                    .weight(1f)
                                    .height(62.dp)
                                    .graphicsLayer {
                                        translationY = flightController.dockSpringY
                                        scaleX = flightController.dockSpringScale
                                        scaleY = flightController.dockSpringScale
                                    }
                                    .liquidGlassCapsuleSurface(
                                        backdrop = layerBackdrop,
                                        config = cfg,
                                        isDark = colors.isDark,
                                    )
                                    .padding(start = 18.dp, end = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    DockTotalAmountText(
                                        basketTotal = state.basketTotal,
                                        flightController = flightController,
                                        islandTextShadow = islandTextShadow,
                                        modifier = flightController.modifierForAmountTarget(),
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        RollingCounterText(
                                            count = state.basketCount,
                                            style = AppTheme.typography.label.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                shadow = islandTextShadow,
                                            ),
                                            color = secondaryIslandText,
                                        )
                                        AppText(
                                            text = itemWord,
                                            style = AppTheme.typography.label.copy(shadow = islandTextShadow),
                                            color = secondaryIslandText,
                                        )
                                    }
                                }

                                AppPrimaryButton(
                                    text = strings.checkout,
                                    icon = AppIcons.ArrowRight,
                                    onClick = {
                                        feedback.tap()
                                        viewModel.openCheckout()
                                    },
                                    height = 44.dp,
                                )
                            }
                        }
                    }

                    // Role-aware Liquid Glass Floating Capsule Navigation Bar
                    // Non-admin (STAFF) accounts NEVER see the Owner tab!
                    val allNavItems = remember(strings) {
                        listOf(
                            Triple(MainTab.COUNTER, strings.navCounter, AppIcons.CounterGrid),
                            Triple(MainTab.TO_BUY, strings.navToBuy, AppIcons.Camera),
                            Triple(MainTab.BILLS, strings.navBills, AppIcons.Receipt),
                            Triple(MainTab.OWNER, strings.navOwner, AppIcons.Lock),
                        )
                    }
                    val navItems = remember(allNavItems, visibleTabs) {
                        allNavItems.filter { it.first in visibleTabs }
                    }
                    val pendingToBuyCount = remember(state.toBuyNotes) { state.toBuyNotes.count { !it.bought } }
                    val selectedIndex = visibleTabs.indexOf(state.activeTab).coerceIn(0, (navItems.lastIndex).coerceAtLeast(0))
                    val navInactiveTint =
                        if (colors.isDark) Color.White.copy(alpha = 0.78f) else Color(0xFF262522)
                    val navTextShadow = remember(colors.isDark) {
                        if (colors.isDark) {
                            TextShadow(
                                color = Color.Black.copy(alpha = 0.72f),
                                offset = Offset(0f, 1.5f),
                                blurRadius = 5f,
                            )
                        } else {
                            TextShadow(
                                color = Color.White.copy(alpha = 0.84f),
                                offset = Offset(0f, 0.5f),
                                blurRadius = 4f,
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = !showSettings || inGlassSubpage,
                        enter = if (reducedMotion) fadeIn(tween(120)) else fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 3 },
                        exit = if (reducedMotion) fadeOut(tween(100)) else fadeOut(tween(140)) + slideOutVertically(tween(160)) { it / 3 },
                    ) {
                        LiquidBottomTabs(
                            selectedTabIndex = { selectedIndex },
                            onTabSelected = { idx ->
                                val picked = visibleTabs.getOrNull(idx) ?: return@LiquidBottomTabs
                                if (picked != state.activeTab) {
                                    feedback.tap()
                                    viewModel.selectTab(picked)
                                }
                            },
                            backdrop = layerBackdrop,
                            tabsCount = navItems.size,
                            isDark = colors.isDark,
                            activeTint = colors.ink,
                            config = state.prefs.glassConfig,
                            modifier = Modifier.fillMaxWidth(),
                            height = 62.dp,
                        ) {
                            navItems.forEach { (tab, label, icon) ->
                                val selected = state.activeTab == tab
                                val badge = when (tab) {
                                    MainTab.TO_BUY -> pendingToBuyCount
                                    MainTab.BILLS -> state.heldBaskets.size
                                    else -> 0
                                }

                                LiquidBottomTab {
                                    Box {
                                        AppIcon(
                                            imageVector = icon,
                                            tint = navInactiveTint,
                                            size = 19.dp,
                                        )
                                        if (badge > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .offset(x = 6.dp, y = (-3).dp)
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.secondary),
                                            )
                                        }
                                    }
                                    AppText(
                                        text = label,
                                        style = AppTheme.typography.tab.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            shadow = navTextShadow,
                                        ),
                                        color = navInactiveTint,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                // 360 Pure White Micro-Particle Forward + Reverse Animation Canvas Layer (Counter only)
                if (state.activeTab == MainTab.COUNTER) {
                    ParticleStreamOverlay(
                        controller = flightController,
                        isDark = colors.isDark,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Dynamic-Island style floating glass toast pill
            AnimatedVisibility(
                visible = state.toastMessage != null,
                enter = if (reducedMotion) {
                    fadeIn(tween(120))
                } else {
                    fadeIn(tween(180)) +
                        scaleIn(initialScale = 0.98f, animationSpec = tween(200)) +
                        slideInVertically(spring(dampingRatio = 1.0f, stiffness = 420f)) { -it }
                },
                exit = if (reducedMotion) {
                    fadeOut(tween(100))
                } else {
                    fadeOut(tween(140)) +
                        scaleOut(targetScale = 0.98f, animationSpec = tween(140)) +
                        slideOutVertically(tween(140)) { -it }
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .appGlassSurface(
                            shape = CircleShape,
                            elevated = true,
                            fillColor = if (colors.isDark) Color.Black else colors.surface,
                            borderWidth = 0.85.dp,
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(colors.price),
                    )
                    AppText(
                        text = state.toastMessage.orEmpty(),
                        style = AppTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.ink,
                    )
                }
            }

            // Modal Bottom Sheets
            VariantPickerSheet(
                sheet = state.activeSheet as? ActiveSheet.VariantPicker,
                onSelectLine = { line ->
                    feedback.tap()
                    flightController.launchForward(line.itemId?.let { "card_$it" } ?: "card_fallback", line.unitPrice * line.qty)
                    viewModel.addLine(line)
                },
                onDismiss = viewModel::dismissSheet,
            )

            LooseWeightSheet(
                sheet = state.activeSheet as? ActiveSheet.LooseWeightPicker,
                onSelectLine = { line ->
                    feedback.tap()
                    flightController.launchForward(line.itemId?.let { "card_$it" } ?: "card_fallback", line.unitPrice * line.qty)
                    viewModel.addLine(line)
                },
                onDismiss = viewModel::dismissSheet,
            )

            UnlistedItemSheet(
                visible = state.activeSheet is ActiveSheet.UnlistedItem,
                onAddUnlisted = { line ->
                    feedback.tap()
                    flightController.launchForward("unlisted", line.unitPrice * line.qty)
                    viewModel.addLine(line)
                },
                onDismiss = viewModel::dismissSheet,
            )

            CheckoutSheet(
                sheet = state.activeSheet as? ActiveSheet.Checkout,
                basket = state.basket,
                basketTotal = state.basketTotal,
                customers = state.customers,
                onUpdateSheet = { transform ->
                    feedback.tap()
                    viewModel.updateCheckoutSheet(transform)
                },
                onAdjustBasketLine = { key, delta ->
                    if (delta > 0) feedback.tap() else feedback.undo()
                    viewModel.adjustBasketLine(key, delta)
                },
                onOpenAddCustomer = {
                    feedback.tap()
                    viewModel.openAddCustomer()
                },
                onConfirmSale = {
                    feedback.confirm()
                    viewModel.completeSale()
                },
                onDoneReset = {
                    feedback.tap()
                    flightController.clearImmediate()
                    viewModel.finishSaleAndClearBasket()
                },
                onDismiss = viewModel::dismissSheet,
            )

            SnapToBuySheet(
                sheet = state.activeSheet as? ActiveSheet.SnapToBuy,
                onUpdate = viewModel::updateSnapToBuy,
                onTakePhoto = { cameraTarget = PhotoTarget.TO_BUY },
                onPickGallery = {
                    suppressNextResumeSplash = true
                    galleryTarget = PhotoTarget.TO_BUY
                    galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onSave = { path, label, tag ->
                    feedback.confirm()
                    viewModel.saveToBuyNote(path, label, tag)
                },
                onDismiss = viewModel::dismissSheet,
            )

            ToBuyDetailSheet(
                sheet = state.activeSheet as? ActiveSheet.ToBuyDetail,
                onToggleBought = { item ->
                    if (!item.bought) feedback.confirm() else feedback.tap()
                    viewModel.toggleToBuyBought(item)
                },
                onDeleteNote = { id ->
                    feedback.undo()
                    viewModel.deleteToBuyNote(id)
                },
                onDismiss = viewModel::dismissSheet,
            )

            HeldBasketDetailSheet(
                sheet = state.activeSheet as? ActiveSheet.HeldBasketDetail,
                onResumeHeld = { held ->
                    feedback.confirm()
                    flightController.clearImmediate()
                    viewModel.resumeHeldBasket(held)
                },
                onDismiss = viewModel::dismissSheet,
            )

            SaleDetailSheet(
                sheet = state.activeSheet as? ActiveSheet.SaleDetail,
                onDismiss = viewModel::dismissSheet,
            )

            SnapReturnSheet(
                sheet = state.activeSheet as? ActiveSheet.SnapReturn,
                onUpdate = viewModel::updateSnapReturn,
                onTakePhoto = { cameraTarget = PhotoTarget.RETURN },
                onPickGallery = {
                    suppressNextResumeSplash = true
                    galleryTarget = PhotoTarget.RETURN
                    galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onSave = { path, label, supplier, reason, value ->
                    feedback.confirm()
                    viewModel.saveStockReturn(path, label, supplier, reason, value)
                },
                onDismiss = viewModel::dismissSheet,
            )

            ReturnDetailSheet(
                sheet = state.activeSheet as? ActiveSheet.ReturnDetail,
                onToggleCredited = { ret ->
                    if (!ret.credited) feedback.confirm() else feedback.tap()
                    viewModel.toggleReturnCredited(ret)
                },
                onDeleteReturn = { id ->
                    feedback.undo()
                    viewModel.deleteStockReturn(id)
                },
                onDismiss = viewModel::dismissSheet,
            )

            AddEditItemSheet(
                sheet = state.activeSheet as? ActiveSheet.AddEditItem,
                shelves = state.shelves,
                language = state.prefs.language,
                onTakePhoto = { cameraTarget = PhotoTarget.ITEM },
                onPickGallery = {
                    suppressNextResumeSplash = true
                    galleryTarget = PhotoTarget.ITEM
                    galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onSave = { id, photo, name, alt, shelfId, fav, barcode, pricing, price, cost, unit, variants ->
                    feedback.confirm()
                    viewModel.saveItem(id, photo, name, alt, shelfId, fav, barcode, pricing, price, cost, unit, variants)
                },
                onDeleteItem = { itemId ->
                    feedback.undo()
                    viewModel.removeItem(itemId)
                },
                onDismiss = viewModel::dismissSheet,
            )

            ManageShelvesSheet(
                visible = state.activeSheet is ActiveSheet.ManageShelves,
                shelves = state.shelves,
                language = state.prefs.language,
                onAddShelf = { name ->
                    feedback.confirm()
                    viewModel.addShelf(name)
                },
                onRenameShelf = { id, newName ->
                    feedback.confirm()
                    viewModel.renameShelf(id, newName)
                },
                onDeleteShelf = { id ->
                    feedback.undo()
                    viewModel.deleteShelf(id)
                },
                onMoveShelf = { idx, delta ->
                    feedback.tap()
                    viewModel.moveShelf(idx, delta)
                },
                onDismiss = viewModel::dismissSheet,
            )

            AddLedgerPartySheet(
                visible = state.activeSheet is ActiveSheet.AddCreditor,
                title = strings.addSupplier,
                nameHint = strings.supplierPlaceholder,
                onSave = { name, note, page, bal ->
                    feedback.confirm()
                    viewModel.saveCreditor(name, note, page, bal)
                },
                onDismiss = viewModel::dismissSheet,
            )

            AddLedgerPartySheet(
                visible = state.activeSheet is ActiveSheet.AddCustomer,
                title = strings.addCustomer,
                nameHint = "Customer Name",
                onSave = { name, note, page, bal ->
                    feedback.confirm()
                    viewModel.saveCustomer(name, note, page, bal)
                },
                onDismiss = viewModel::dismissSheet,
            )

            LedgerAdjustSheet(
                sheet = state.activeSheet as? ActiveSheet.LedgerAdjust,
                creditorTxns = state.creditorTxns,
                tabEntries = state.tabEntries,
                onConfirm = { isSup, id, amt ->
                    feedback.confirm()
                    if (isSup) viewModel.payCreditor(id, amt) else viewModel.collectFromCustomer(id, amt)
                },
                onUpdateDetails = { isSup, id, name, note, page ->
                    feedback.confirm()
                    if (isSup) {
                        viewModel.updateCreditorDetails(id, name, note, page)
                    } else {
                        viewModel.updateCustomerDetails(id, name, note, page)
                    }
                },
                onDeleteParty = { isSup, id ->
                    feedback.undo()
                    if (isSup) viewModel.deleteCreditor(id) else viewModel.deleteCustomer(id)
                },
                onDismiss = viewModel::dismissSheet,
            )

            CameraCaptureSheet(
                visible = cameraTarget != null,
                cacheDir = viewModel.photoStorage.cameraCacheDir,
                onPhotoCapturedFile = { file ->
                    val target = cameraTarget ?: return@CameraCaptureSheet
                    cameraTarget = null
                    scope.launch {
                        val savedPath = viewModel.importCameraFileAsWebp(file)
                        feedback.confirm()
                        applyCapturedPhoto(target, savedPath, viewModel)
                    }
                },
                onPickFromGallery = {
                    val target = cameraTarget
                    cameraTarget = null
                    if (target != null) {
                        suppressNextResumeSplash = true
                        galleryTarget = target
                        galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                },
                onDismiss = { cameraTarget = null },
            )

            // Full-Screen Animated Onboarding Flow (shows on first run or when switching accounts)
            AnimatedVisibility(
                visible = !state.prefs.onboardingCompleted,
                enter = if (reducedMotion || showStartupSplash) {
                    fadeIn(tween(1))
                } else {
                    fadeIn(tween(260)) + scaleIn(initialScale = 0.985f, animationSpec = tween(260))
                },
                exit = if (reducedMotion) {
                    fadeOut(tween(120))
                } else {
                    fadeOut(tween(180)) + scaleOut(targetScale = 1.01f, animationSpec = tween(180))
                },
            ) {
                key(onboardingReplayKey) {
                    OnboardingScreen(
                        language = state.prefs.language,
                        initialStoreCode = state.prefs.storeCode,
                        authBusy = state.authBusy,
                        authError = state.authError,
                        authNotice = state.authNotice,
                        splashActive = showStartupSplash,
                        onSetLanguage = viewModel::setLanguage,
                        onClearAuthFeedback = viewModel::clearAuthFeedback,
                        onContinueOffline = { role, name, code, preload ->
                            feedback.confirm()
                            viewModel.continueOfflineOnboarding(role, name, code, preload)
                        },
                        onSignInSupabase = { email, pwd, code ->
                            feedback.tap()
                            viewModel.signInWithSupabase(email, pwd, storeCode = code)
                        },
                    )
                }
            }

            // Signature Startup Launch & Resume Reveal (full splash on cold start; brief reveal on resume)
            key(splashIteration) {
                StartupSplashOverlay(
                    visible = showStartupSplash,
                    onboardingPending = !state.prefs.onboardingCompleted,
                    isResumeReplay = splashIsResumeReplay,
                    onFinished = { showStartupSplash = false },
                )
            }
        }
        }
    }
}

@Composable
private fun DockTotalAmountText(
    basketTotal: Int,
    flightController: com.ledgerops.counter.core.designsystem.ParticleFlightController,
    islandTextShadow: TextShadow,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val rawDisplayedTotal = (basketTotal - flightController.pendingFlyRs + flightController.pendingDrainRs)
        .coerceAtLeast(0)
    val displayedTotal by animateIntAsState(
        targetValue = rawDisplayedTotal,
        animationSpec = tween(durationMillis = if (flightController.hasActiveBursts) 16 else 240),
        label = "dockAmountAnimated",
    )
    AppText(
        text = "₹$displayedTotal",
        style = AppTheme.typography.priceLarge.copy(
            fontSize = 23.sp,
            shadow = islandTextShadow,
        ),
        color = colors.price,
        modifier = modifier,
    )
}

private fun Modifier.liquidGlassCapsuleSurface(
    backdrop: Backdrop,
    config: GlassNavConfig,
    isDark: Boolean,
): Modifier {
    val fillTint =
        if (isDark) Color(0xFF060608).copy(alpha = config.surfaceOpacity.coerceIn(0.01f, 0.90f))
        else Color(0xFFFAF9F7).copy(alpha = (config.surfaceOpacity + 0.38f).coerceIn(0.48f, 0.72f))
    return drawBackdrop(
        backdrop = backdrop,
        shape = { CircleShape },
        effects = {
            if (config.enabled) {
                colorControls(
                    brightness = if (isDark) -0.10f else 0.30f,
                    contrast = if (isDark) 0.86f else 0.56f,
                    saturation = if (isDark) config.vibrancy else (config.vibrancy * 0.60f).coerceIn(0.85f, 1.45f),
                )
                val clampedBlur = config.blurRadiusDp.coerceIn(0f, 6f)
                if (clampedBlur > 0.15f) {
                    blur(clampedBlur.dp.toPx())
                }
                val maxSafeH = minOf(size.width, size.height) * 0.48f
                val hPx = minOf(config.lensHeightDp.dp.toPx(), maxSafeH)
                val aPx = config.lensAmountDp.dp.toPx()
                if (hPx > 0.5f && aPx > 0.5f) {
                    lens(
                        refractionHeight = hPx,
                        refractionAmount = aPx,
                        depthEffect = config.depthEffect,
                        chromaticAberration = config.chromaticAberration,
                    )
                }
            }
        },
        highlight = {
            Highlight(
                width = 0.85.dp,
                blurRadius = 1.dp,
                alpha = config.highlightOpacity.coerceIn(0f, 1f),
                style = HighlightStyle.Default(
                    color = Color.White.copy(alpha = if (isDark) 0.58f else 0.96f),
                ),
            )
        },
        shadow = {
            Shadow(
                radius = if (isDark) 20.dp else 18.dp,
                color = if (isDark) Color.Black.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.11f),
            )
        },
        onDrawSurface = {
            drawRect(fillTint)
            drawRect(
                Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(
                            Color.White.copy(alpha = 0.05f),
                            Color.Black.copy(alpha = 0.16f),
                            Color.Black.copy(alpha = 0.24f),
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.36f),
                            Color.White.copy(alpha = 0.10f),
                        )
                    },
                ),
            )
        },
    ).then(
        if (!isDark) Modifier.border(0.75.dp, Color(0x1E141413), CircleShape) else Modifier,
    )
}

private fun applyCapturedPhoto(target: PhotoTarget, savedPath: String, viewModel: MainViewModel) {
    when (target) {
        PhotoTarget.TO_BUY -> viewModel.updateSnapToBuy { it.copy(photoPath = savedPath) }
        PhotoTarget.RETURN -> viewModel.updateSnapReturn { it.copy(photoPath = savedPath) }
        PhotoTarget.ITEM -> viewModel.updateAddEditItemPhoto(savedPath)
    }
}
