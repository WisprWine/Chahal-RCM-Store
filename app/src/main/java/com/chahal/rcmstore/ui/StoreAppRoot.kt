package com.chahal.rcmstore.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.chahal.rcmstore.core.designsystem.AppLanguage
import com.chahal.rcmstore.core.designsystem.SuryaIcon
import com.chahal.rcmstore.core.designsystem.SuryaIconCircleButton
import com.chahal.rcmstore.core.designsystem.SuryaIcons
import com.chahal.rcmstore.core.designsystem.SuryaMotion
import com.chahal.rcmstore.core.designsystem.SuryaPressScaleBox
import com.chahal.rcmstore.core.designsystem.SuryaRollingPrice
import com.chahal.rcmstore.core.designsystem.SuryaText
import com.chahal.rcmstore.core.designsystem.SuryaTheme
import com.chahal.rcmstore.core.designsystem.SuryaTonalPill
import com.chahal.rcmstore.core.designsystem.SuryaTopNavChrome
import com.chahal.rcmstore.core.designsystem.ThemePreference
import com.chahal.rcmstore.core.designsystem.rememberSuryaFeedback
import com.chahal.rcmstore.core.media.CameraCaptureSheet
import com.chahal.rcmstore.core.security.OwnerLockManager
import com.chahal.rcmstore.ui.bills.BillsScreen
import com.chahal.rcmstore.ui.counter.BarcodeScannerSheet
import com.chahal.rcmstore.ui.counter.CheckoutSheet
import com.chahal.rcmstore.ui.counter.CounterScreen
import com.chahal.rcmstore.ui.counter.LooseWeightSheet
import com.chahal.rcmstore.ui.counter.UnlistedItemSheet
import com.chahal.rcmstore.ui.counter.VariantPickerSheet
import com.chahal.rcmstore.ui.owner.AddEditItemSheet
import com.chahal.rcmstore.ui.owner.AddLedgerPartySheet
import com.chahal.rcmstore.ui.owner.OwnerVaultScreen
import com.chahal.rcmstore.ui.owner.SnapReturnSheet
import com.chahal.rcmstore.ui.tobuy.SnapToBuySheet
import com.chahal.rcmstore.ui.tobuy.ToBuyScreen
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class PhotoTarget { TO_BUY, RETURN, ITEM }

private data class FlyingParticle(
    val id: Long,
    val start: Offset,
    val end: Offset,
)

@Composable
fun StoreAppRoot(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    SuryaTheme(
        themePreference = state.prefs.theme,
        language = state.prefs.language,
    ) {
        val colors = SuryaTheme.colors
        val strings = SuryaTheme.strings
        val feedback = rememberSuryaFeedback(state.prefs.soundEnabled)
        val hazeState = rememberHazeState()
        val scope = rememberCoroutineScope()
        val activity = LocalContext.current as? FragmentActivity

        val counterGridState = rememberLazyGridState()
        val toBuyListState = rememberLazyListState()
        val billsListState = rememberLazyListState()
        val ownerListState = rememberLazyListState()

        var cameraTarget by remember { mutableStateOf<PhotoTarget?>(null) }
        var galleryTarget by remember { mutableStateOf<PhotoTarget?>(null) }
        var checkoutTargetPos by remember { mutableStateOf(Offset.Zero) }
        val flyingParticles = remember { mutableStateListOf<FlyingParticle>() }

        val galleryPicker = rememberLauncherForActivityResult(
            ActivityResultContracts.PickVisualMedia(),
        ) { uri ->
            val target = galleryTarget ?: return@rememberLauncherForActivityResult
            galleryTarget = null
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                val path = viewModel.importUriAsWebp(uri)
                applyCapturedPhoto(target, path, viewModel)
            }
        }

        // Auto-clear toast
        LaunchedEffect(state.toastMessage) {
            if (state.toastMessage != null) {
                delay(1900)
                viewModel.clearToast()
            }
        }

        val isScrolled = when (state.activeTab) {
            MainTab.COUNTER -> counterGridState.firstVisibleItemIndex > 0 || counterGridState.firstVisibleItemScrollOffset > 28
            MainTab.TO_BUY -> toBuyListState.firstVisibleItemIndex > 0 || toBuyListState.firstVisibleItemScrollOffset > 28
            MainTab.BILLS -> billsListState.firstVisibleItemIndex > 0 || billsListState.firstVisibleItemScrollOffset > 28
            MainTab.OWNER -> ownerListState.firstVisibleItemIndex > 0 || ownerListState.firstVisibleItemScrollOffset > 28
        }

        val hasOverlay = state.activeSheet != null || cameraTarget != null
        val contentScale by animateFloatAsState(
            targetValue = if (hasOverlay) 0.955f else 1f,
            animationSpec = tween(300, easing = SuryaMotion.IosEase),
            label = "sheetScaleBack",
        )
        val contentCorner by animateDpAsState(
            targetValue = if (hasOverlay) 26.dp else 0.dp,
            animationSpec = tween(300, easing = SuryaMotion.IosEase),
            label = "sheetCornerBack",
        )

        // Predictive back handling for Display Popover & Tab return
        val backState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
        NavigationBackHandler(
            state = backState,
            isBackEnabled = state.displayMenuOpen || (!hasOverlay && state.activeTab != MainTab.COUNTER),
            onBackCompleted = {
                when {
                    state.displayMenuOpen -> viewModel.toggleDisplayMenu(false)
                    state.activeTab != MainTab.COUNTER -> viewModel.selectTab(MainTab.COUNTER)
                }
            },
        )

        val navTitle = when (state.activeTab) {
            MainTab.COUNTER -> strings.storeName
            MainTab.TO_BUY -> strings.toBuyTitle
            MainTab.BILLS -> strings.billsTitle
            MainTab.OWNER -> strings.ownerVaultTitle
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = contentScale
                        scaleY = contentScale
                        alpha = if (hasOverlay) 0.78f else 1f
                    }
                    .clip(RoundedCornerShape(contentCorner))
                    .background(colors.background),
            ) {
                // Main Content Layer (hazeSource for top chrome, capsule, and bottom tab bar)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(hazeState),
                ) {
                    AnimatedContent(
                        targetState = state.activeTab,
                        transitionSpec = {
                            fadeIn(tween(200, easing = SuryaMotion.OutEase))
                                .togetherWith(fadeOut(tween(140, easing = SuryaMotion.OutEase)))
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(top = 54.dp),
                        label = "tabSwitch",
                    ) { tab ->
                        when (tab) {
                            MainTab.COUNTER -> CounterScreen(
                                state = state,
                                gridState = counterGridState,
                                onSearchChange = viewModel::setSearchQuery,
                                onSelectShelf = { id ->
                                    feedback.tap()
                                    viewModel.selectShelf(id)
                                },
                                onTapItem = { iw, center ->
                                    feedback.tap()
                                    if (iw.item.pricingType == com.chahal.rcmstore.core.database.PricingType.SINGLE &&
                                        checkoutTargetPos != Offset.Zero &&
                                        center != Offset.Zero
                                    ) {
                                        flyingParticles.add(
                                            FlyingParticle(System.nanoTime(), center, checkoutTargetPos),
                                        )
                                    }
                                    viewModel.onItemTapped(iw)
                                },
                                onDecrementItem = { itemId ->
                                    feedback.undo()
                                    viewModel.decrementItem(itemId)
                                },
                                onOpenUnlisted = {
                                    feedback.tap()
                                    viewModel.openUnlistedSheet()
                                },
                                onScanBarcode = {
                                    feedback.tap()
                                    viewModel.openBarcodeScanner(forItemEditor = false)
                                },
                            )

                            MainTab.TO_BUY -> ToBuyScreen(
                                state = state,
                                listState = toBuyListState,
                                onSelectFilter = {
                                    feedback.tap()
                                    viewModel.setToBuyFilter(it)
                                },
                                onOpenSnap = {
                                    feedback.tap()
                                    viewModel.openSnapToBuy()
                                },
                                onToggleBought = { item ->
                                    if (!item.bought) feedback.confirm() else feedback.tap()
                                    viewModel.toggleToBuyBought(item)
                                },
                            )

                            MainTab.BILLS -> BillsScreen(
                                state = state,
                                listState = billsListState,
                                onResumeHeld = { held ->
                                    feedback.confirm()
                                    viewModel.resumeHeldBasket(held)
                                },
                            )

                            MainTab.OWNER -> OwnerVaultScreen(
                                state = state,
                                listState = ownerListState,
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
                                onToggleReturnCredited = { ret ->
                                    if (!ret.credited) feedback.confirm() else feedback.tap()
                                    viewModel.toggleReturnCredited(ret)
                                },
                                onOpenAddCreditor = {
                                    feedback.tap()
                                    viewModel.openAddCreditor()
                                },
                                onPayCreditor = { id, amt ->
                                    feedback.confirm()
                                    viewModel.payCreditor(id, amt)
                                },
                                onOpenAddCustomer = {
                                    feedback.tap()
                                    viewModel.openAddCustomer()
                                },
                                onCollectCustomer = { id, amt ->
                                    feedback.confirm()
                                    viewModel.collectFromCustomer(id, amt)
                                },
                                onOpenAddEditItem = { iw ->
                                    feedback.tap()
                                    viewModel.openAddEditItem(iw)
                                },
                                onAddShelf = { name ->
                                    feedback.confirm()
                                    viewModel.addShelf(name)
                                },
                                onMoveShelf = { idx, delta ->
                                    feedback.tap()
                                    viewModel.moveShelf(idx, delta)
                                },
                                onSetTheme = {
                                    feedback.tap()
                                    viewModel.setTheme(it)
                                },
                                onSetLanguage = {
                                    feedback.tap()
                                    viewModel.setLanguage(it)
                                },
                                onSetSound = {
                                    feedback.tap()
                                    viewModel.setSoundEnabled(it)
                                },
                                onChangePin = {
                                    feedback.confirm()
                                    viewModel.updateOwnerPin(it)
                                },
                                onSaveSyncConfig = { code, url, key ->
                                    feedback.confirm()
                                    viewModel.updateSyncConfig(code, url, key)
                                },
                                onSyncNow = {
                                    feedback.tap()
                                    viewModel.syncNow()
                                },
                            )
                        }
                    }
                }

                // Sticky Frosted Top Navigation Chrome
                SuryaTopNavChrome(
                    title = navTitle,
                    isScrolled = isScrolled,
                    hazeState = hazeState,
                    modifier = Modifier.align(Alignment.TopCenter),
                ) {
                    if (state.activeTab == MainTab.COUNTER) {
                        SuryaTonalPill(
                            text = strings.hold,
                            onClick = {
                                feedback.tap()
                                viewModel.parkCurrentBasket()
                            },
                            containerColor = if (state.heldBaskets.isNotEmpty()) colors.secondary else colors.surfaceField,
                            contentColor = if (state.heldBaskets.isNotEmpty()) colors.secondaryInk else colors.ink,
                        )
                        SuryaTonalPill(
                            text = strings.quickUnlisted,
                            onClick = {
                                feedback.tap()
                                viewModel.openUnlistedSheet()
                            },
                        )
                    } else if (state.activeTab == MainTab.OWNER && state.ownerUnlocked) {
                        SuryaTonalPill(
                            text = strings.lockShort,
                            icon = SuryaIcons.Lock,
                            onClick = {
                                feedback.tap()
                                viewModel.lockOwnerVault()
                            },
                            containerColor = colors.surfaceField,
                            contentColor = colors.ink,
                        )
                    }

                    SuryaIconCircleButton(
                        icon = SuryaIcons.Sliders,
                        onClick = {
                            feedback.tap()
                            viewModel.toggleDisplayMenu()
                        },
                    )
                }

                // Floating Frosted Checkout Capsule
                AnimatedVisibility(
                    visible = state.activeTab == MainTab.COUNTER && state.basketCount > 0,
                    enter = slideInVertically(tween(260, easing = SuryaMotion.IosEase)) { it } + fadeIn(tween(200)),
                    exit = slideOutVertically(tween(200, easing = SuryaMotion.IosEase)) { it } + fadeOut(tween(160)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(start = 14.dp, end = 14.dp, bottom = 78.dp),
                ) {
                    val capsuleShape = CircleShape
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(18.dp, capsuleShape)
                            .clip(capsuleShape)
                            .hazeEffect(
                                state = hazeState,
                                style = HazeStyle(
                                    backgroundColor = colors.capsuleBg,
                                    tint = HazeTint(colors.capsuleBg),
                                    blurRadius = 24.dp,
                                ),
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.14f), capsuleShape)
                            .padding(7.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SuryaPressScaleBox(
                            enabled = state.canUndo,
                            onClick = {
                                feedback.undo()
                                viewModel.undoBasket()
                            },
                            modifier = Modifier
                                .height(46.dp)
                                .clip(CircleShape)
                                .background(
                                    if (state.canUndo) colors.secondary else colors.secondary.copy(alpha = 0.42f),
                                )
                                .padding(horizontal = 15.dp),
                        ) {
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                SuryaIcon(imageVector = SuryaIcons.Undo, tint = colors.secondaryInk, size = 16.dp)
                                SuryaText(
                                    text = strings.undo,
                                    style = SuryaTheme.typography.label,
                                    color = colors.secondaryInk,
                                )
                            }
                        }

                        SuryaPressScaleBox(
                            onClick = {
                                feedback.tap()
                                viewModel.openCheckout()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .onGloballyPositioned { coords ->
                                    val pos = coords.positionInRoot()
                                    checkoutTargetPos = Offset(
                                        pos.x + coords.size.width * 0.8f,
                                        pos.y + coords.size.height / 2f,
                                    )
                                }
                                .clip(CircleShape)
                                .background(colors.primary)
                                .padding(horizontal = 16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    SuryaText(
                                        text = strings.checkout,
                                        style = SuryaTheme.typography.bodyBold,
                                        color = colors.primaryInk,
                                    )
                                    val countWord = if (state.basketCount == 1) strings.itemSingular else strings.itemPlural
                                    SuryaText(
                                        text = "${state.basketCount} $countWord",
                                        style = SuryaTheme.typography.label,
                                        color = colors.primaryInk.copy(alpha = 0.88f),
                                    )
                                }
                                SuryaRollingPrice(
                                    amount = state.basketTotal,
                                    style = SuryaTheme.typography.title,
                                    color = colors.primaryInk,
                                )
                            }
                        }
                    }
                }

                // Frosted Glass Bottom Tab Bar
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .hazeEffect(
                            state = hazeState,
                            style = HazeStyle(
                                backgroundColor = colors.background,
                                tint = HazeTint(colors.surfaceGlass),
                                blurRadius = 26.dp,
                            ),
                        )
                        .navigationBarsPadding()
                        .height(68.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.cardBorder),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val tabs = listOf(
                            Triple(MainTab.COUNTER, SuryaIcons.CounterGrid, strings.navCounter),
                            Triple(MainTab.TO_BUY, SuryaIcons.Camera, strings.navToBuy),
                            Triple(MainTab.BILLS, SuryaIcons.Receipt, strings.navBills),
                            Triple(MainTab.OWNER, SuryaIcons.Lock, strings.navOwner),
                        )
                        tabs.forEach { (tab, icon, label) ->
                            val selected = state.activeTab == tab
                            SuryaPressScaleBox(
                                onClick = {
                                    feedback.tap()
                                    viewModel.selectTab(tab)
                                },
                                pressedScale = 0.92f,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) colors.primarySoft else Color.Transparent),
                            ) {
                                Column(
                                    modifier = Modifier.align(Alignment.Center),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    SuryaIcon(
                                        imageVector = icon,
                                        tint = if (selected) colors.primary else colors.inkMuted,
                                        size = 21.dp,
                                    )
                                    SuryaText(
                                        text = label,
                                        style = SuryaTheme.typography.label,
                                        color = if (selected) colors.primary else colors.inkMuted,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                // Display Popover (Light/Dark + EN/PA)
                if (state.displayMenuOpen) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { viewModel.toggleDisplayMenu(false) },
                            ),
                    ) {
                        val popShape = RoundedCornerShape(20.dp)
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .statusBarsPadding()
                                .padding(top = 56.dp, end = 14.dp)
                                .width(232.dp)
                                .shadow(20.dp, popShape)
                                .clip(popShape)
                                .background(colors.surface)
                                .border(1.dp, colors.cardBorder, popShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {},
                                )
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SuryaText(text = strings.displayPrefs, style = SuryaTheme.typography.label, color = colors.inkMuted)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceSubtle)
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                listOf(
                                    ThemePreference.SYSTEM to strings.themeSystem,
                                    ThemePreference.LIGHT to strings.themeLight,
                                    ThemePreference.DARK to strings.themeDark,
                                ).forEach { (pref, lbl) ->
                                    val active = state.prefs.theme == pref
                                    SuryaPressScaleBox(
                                        onClick = {
                                            feedback.tap()
                                            viewModel.setTheme(pref)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (active) colors.surface else Color.Transparent),
                                    ) {
                                        SuryaText(
                                            text = lbl,
                                            style = SuryaTheme.typography.label,
                                            color = if (active) colors.ink else colors.inkMuted,
                                            modifier = Modifier.align(Alignment.Center),
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceSubtle)
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                listOf(
                                    AppLanguage.EN to strings.langEnglish,
                                    AppLanguage.PA to strings.langPunjabi,
                                ).forEach { (lang, lbl) ->
                                    val active = state.prefs.language == lang
                                    SuryaPressScaleBox(
                                        onClick = {
                                            feedback.tap()
                                            viewModel.setLanguage(lang)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (active) colors.surface else Color.Transparent),
                                    ) {
                                        SuryaText(
                                            text = lbl,
                                            style = SuryaTheme.typography.label,
                                            color = if (active) colors.ink else colors.inkMuted,
                                            modifier = Modifier.align(Alignment.Center),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Flying +1 Parcel Particles
            flyingParticles.forEach { particle ->
                FlyingDotOverlay(
                    particle = particle,
                    onFinished = { flyingParticles.remove(particle) },
                )
            }

            // Toast Pill
            AnimatedVisibility(
                visible = state.toastMessage != null,
                enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { -it },
                exit = fadeOut(tween(160)) + slideOutVertically(tween(160)) { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .shadow(16.dp, CircleShape)
                        .clip(CircleShape)
                        .background(colors.capsuleBg)
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                ) {
                    SuryaText(
                        text = state.toastMessage.orEmpty(),
                        style = SuryaTheme.typography.label,
                        color = colors.capsuleInk,
                    )
                }
            }

            // Active Modal Sheets
            VariantPickerSheet(
                sheet = state.activeSheet as? ActiveSheet.VariantPicker,
                onSelectLine = {
                    feedback.tap()
                    viewModel.addLine(it)
                },
                onDismiss = viewModel::dismissSheet,
            )

            LooseWeightSheet(
                sheet = state.activeSheet as? ActiveSheet.LooseWeightPicker,
                onSelectLine = {
                    feedback.tap()
                    viewModel.addLine(it)
                },
                onDismiss = viewModel::dismissSheet,
            )

            UnlistedItemSheet(
                visible = state.activeSheet is ActiveSheet.UnlistedItem,
                onAddUnlisted = {
                    feedback.tap()
                    viewModel.addLine(it)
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
                onConfirmSale = {
                    feedback.confirm()
                    viewModel.completeSale()
                },
                onDoneReset = {
                    feedback.tap()
                    viewModel.finishSaleAndClearBasket()
                },
                onDismiss = viewModel::dismissSheet,
            )

            BarcodeScannerSheet(
                visible = state.activeSheet is ActiveSheet.BarcodeScanner,
                onBarcodeDetected = { code ->
                    feedback.confirm()
                    val forEditor = (state.activeSheet as? ActiveSheet.BarcodeScanner)?.forItemEditor == true
                    viewModel.onBarcodeDetected(code, forEditor)
                },
                onDismiss = viewModel::dismissSheet,
            )

            SnapToBuySheet(
                sheet = state.activeSheet as? ActiveSheet.SnapToBuy,
                onUpdate = viewModel::updateSnapToBuy,
                onTakePhoto = { cameraTarget = PhotoTarget.TO_BUY },
                onPickGallery = {
                    galleryTarget = PhotoTarget.TO_BUY
                    galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onSave = { path, label, tag ->
                    feedback.confirm()
                    viewModel.saveToBuyNote(path, label, tag)
                },
                onDismiss = viewModel::dismissSheet,
            )

            SnapReturnSheet(
                sheet = state.activeSheet as? ActiveSheet.SnapReturn,
                onUpdate = viewModel::updateSnapReturn,
                onTakePhoto = { cameraTarget = PhotoTarget.RETURN },
                onPickGallery = {
                    galleryTarget = PhotoTarget.RETURN
                    galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onSave = { path, label, supplier, reason, value ->
                    feedback.confirm()
                    viewModel.saveStockReturn(path, label, supplier, reason, value)
                },
                onDismiss = viewModel::dismissSheet,
            )

            AddEditItemSheet(
                sheet = state.activeSheet as? ActiveSheet.AddEditItem,
                shelves = state.shelves,
                language = state.prefs.language,
                onTakePhoto = { cameraTarget = PhotoTarget.ITEM },
                onPickGallery = {
                    galleryTarget = PhotoTarget.ITEM
                    galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onScanBarcode = { viewModel.openBarcodeScanner(forItemEditor = true) },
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

            AddLedgerPartySheet(
                visible = state.activeSheet is ActiveSheet.AddCreditor,
                title = strings.addSupplier,
                nameHint = strings.supplierPlaceholder,
                onSave = { name, note, bal ->
                    feedback.confirm()
                    viewModel.saveCreditor(name, note, bal)
                },
                onDismiss = viewModel::dismissSheet,
            )

            AddLedgerPartySheet(
                visible = state.activeSheet is ActiveSheet.AddCustomer,
                title = strings.addCustomer,
                nameHint = "Customer Name",
                onSave = { name, note, bal ->
                    feedback.confirm()
                    viewModel.saveCustomer(name, note, bal)
                },
                onDismiss = viewModel::dismissSheet,
            )

            // Camera Capture Sheet (highest overlay)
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
                        galleryTarget = target
                        galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                },
                onDismiss = { cameraTarget = null },
            )
        }
    }
}

private fun applyCapturedPhoto(target: PhotoTarget, savedPath: String, viewModel: MainViewModel) {
    when (target) {
        PhotoTarget.TO_BUY -> viewModel.updateSnapToBuy { it.copy(photoPath = savedPath) }
        PhotoTarget.RETURN -> viewModel.updateSnapReturn { it.copy(photoPath = savedPath) }
        PhotoTarget.ITEM -> viewModel.updateAddEditItemPhoto(savedPath)
    }
}

@Composable
private fun FlyingDotOverlay(
    particle: FlyingParticle,
    onFinished: () -> Unit,
) {
    val colors = SuryaTheme.colors
    val animPos = remember(particle.id) { Animatable(particle.start, Offset.VectorConverter) }
    val animAlpha = remember(particle.id) { Animatable(1f) }

    LaunchedEffect(particle.id) {
        launch {
            animPos.animateTo(
                particle.end,
                tween(durationMillis = 360, easing = SuryaMotion.IosEase),
            )
        }
        launch {
            delay(180)
            animAlpha.animateTo(0f, tween(durationMillis = 180))
        }
        delay(370)
        onFinished()
    }

    Box(
        modifier = Modifier
            .offset { IntOffset(animPos.value.x.roundToInt() - 12, animPos.value.y.roundToInt() - 12) }
            .size(24.dp)
            .alpha(animAlpha.value)
            .clip(CircleShape)
            .background(colors.secondary),
        contentAlignment = Alignment.Center,
    ) {
        SuryaText(text = "+1", style = SuryaTheme.typography.label, color = colors.secondaryInk)
    }
}
