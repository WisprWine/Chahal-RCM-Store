package com.ledgerops.counter.ui.counter

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import coil3.compose.AsyncImage
import com.ledgerops.counter.core.database.ItemWithVariants
import com.ledgerops.counter.core.database.PricingType
import com.ledgerops.counter.core.database.SaleLineSnapshot
import com.ledgerops.counter.core.database.ShelfEntity
import com.ledgerops.counter.core.designsystem.AppLanguage
import com.ledgerops.counter.core.designsystem.ParticleFlightController
import com.ledgerops.counter.core.designsystem.AppBadge
import com.ledgerops.counter.core.designsystem.AppIcon
import com.ledgerops.counter.core.designsystem.AppIcons
import com.ledgerops.counter.core.designsystem.AppPressScaleBox
import com.ledgerops.counter.core.designsystem.AppText
import com.ledgerops.counter.core.designsystem.AppTextField
import com.ledgerops.counter.core.designsystem.AppTheme
import com.ledgerops.counter.core.designsystem.AppTonalPill
import com.ledgerops.counter.core.designsystem.LocalAppFeedback
import com.ledgerops.counter.core.designsystem.RollingCounterText
import com.ledgerops.counter.core.designsystem.directionalSlideTransform
import com.ledgerops.counter.core.designsystem.fullBleedHorizontal
import com.ledgerops.counter.core.designsystem.horizontalEdgeFade
import com.ledgerops.counter.core.designsystem.appGlassSurface
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

private val AbsorbHorizontalScroll = object : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        Offset(x = available.x, y = 0f)

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
        Velocity(x = available.x, y = 0f)
}

@Composable
fun CounterScreen(
    topInsetPadding: Dp,
    bottomInsetPadding: Dp,
    shelves: List<ShelfEntity>,
    allItems: List<ItemWithVariants>,
    basket: List<SaleLineSnapshot>,
    searchQuery: String,
    selectedShelfId: String,
    language: AppLanguage,
    flightController: ParticleFlightController,
    onSearchChange: (String) -> Unit,
    onSelectShelf: (String) -> Unit,
    onTapItem: (ItemWithVariants, anchorKey: String) -> Unit,
    onDecrementItem: (ItemWithVariants, anchorKey: String) -> Unit,
    onOpenUnlisted: () -> Unit,
    onQuickAddToBuy: (String) -> Unit,
    onScrollBackwardChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings
    val feedback = LocalAppFeedback.current

    val q = searchQuery.trim().lowercase()
    val filteredItems = remember(allItems, selectedShelfId, q) {
        allItems.filter { entry ->
            val it = entry.item
            val shelfMatch = selectedShelfId == "all" || it.shelfId == selectedShelfId
            val queryMatch = q.isBlank() ||
                it.mainName.lowercase().contains(q) ||
                it.altNames.lowercase().contains(q)
            shelfMatch && queryMatch
        }
    }
    val fastSellers = remember(allItems) {
        allItems.filter { it.item.favorite }.ifEmpty { allItems.take(6) }
    }

    val qtyByItemId = remember(basket) {
        basket.groupBy { it.itemId }.mapValues { (_, lines) -> lines.sumOf { it.qty } }
    }

    val shelfTabs = remember(shelves, strings.allShelf, language) {
        buildList {
            add("all" to strings.allShelf)
            shelves.forEach { s ->
                add(s.id to if (language == AppLanguage.PA) s.namePa else s.nameEn)
            }
        }
    }

    val gridState = rememberLazyGridState()
    LaunchedEffect(gridState) {
        snapshotFlow { gridState.canScrollBackward }
            .distinctUntilChanged()
            .collect { onScrollBackwardChange(it) }
    }

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 22.dp,
            end = 22.dp,
            top = topInsetPadding + 14.dp,
            bottom = bottomInsetPadding,
        ),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // Search capsule + Quick "+ ₹" pill
        item(key = "search", contentType = "search", span = { GridItemSpan(2) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = strings.searchPlaceholder,
                    leadingIcon = AppIcons.Search,
                    trailing = if (searchQuery.isNotEmpty()) {
                        {
                            AppPressScaleBox(
                                onClick = {
                                    feedback?.tap()
                                    onSearchChange("")
                                },
                                modifier = Modifier.size(28.dp),
                            ) {
                                AppIcon(imageVector = AppIcons.Close, tint = colors.inkMuted, size = 15.dp)
                            }
                        }
                    } else {
                        null
                    },
                    modifier = Modifier.weight(1f),
                )

                AppTonalPill(
                    text = strings.quickUnlisted,
                    onClick = onOpenUnlisted,
                    containerColor = colors.surface,
                    contentColor = colors.ink,
                    modifier = Modifier.height(52.dp),
                )
            }
        }

        // Gliding Underlined Shelf Tabs with Horizontal Edge Fade
        item(key = "shelves", contentType = "shelves", span = { GridItemSpan(2) }) {
            UnderlinedShelfTabs(
                tabs = shelfTabs,
                selectedId = selectedShelfId,
                onSelect = onSelectShelf,
                modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
            )
        }

        // Frequently Sold Horizontal Rail (visible when viewing All with empty search)
        if (q.isBlank() && selectedShelfId == "all" && fastSellers.isNotEmpty()) {
            item(key = "fast_rail", contentType = "fast_rail", span = { GridItemSpan(2) }) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        AppText(
                            text = strings.fastSellers,
                            style = AppTheme.typography.title.copy(fontSize = 20.sp),
                        )
                        AppText(
                            text = "${fastSellers.size}",
                            style = AppTheme.typography.mono,
                            color = colors.inkMuted,
                        )
                    }

                    LazyRow(
                        modifier = Modifier
                            .fullBleedHorizontal(22.dp)
                            .systemGestureExclusion()
                            .nestedScroll(AbsorbHorizontalScroll)
                            .horizontalEdgeFade(leftWidth = 10.dp, rightWidth = 32.dp, backgroundColor = colors.background),
                        contentPadding = PaddingValues(horizontal = 22.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(fastSellers, key = { "fast_${it.item.id}" }, contentType = { "fast_card" }) { entry ->
                            val item = entry.item
                            val qty = qtyByItemId[item.id] ?: 0
                            val anchorKey = "fast_${item.id}"
                            FastSellerFadeCard(
                                entry = entry,
                                qty = qty,
                                anchorModifier = flightController.modifierForAnchor(anchorKey),
                                onTap = { onTapItem(entry, anchorKey) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }

        // Section Heading for Grid
        item(key = "all_heading", contentType = "heading", span = { GridItemSpan(2) }) {
            val headingTitle = if (selectedShelfId == "all") {
                strings.allItemsHeading
            } else {
                shelfTabs.firstOrNull { it.first == selectedShelfId }?.second ?: strings.allItemsHeading
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                AnimatedContent(
                    targetState = headingTitle,
                    transitionSpec = {
                        directionalSlideTransform<String>(isForward = true, offsetFraction = 8)
                    },
                    label = "shelfHeader",
                ) { title ->
                    AppText(
                        text = title,
                        style = AppTheme.typography.title.copy(fontSize = 20.sp),
                    )
                }
                RollingCounterText(
                    count = filteredItems.size,
                    formatter = { "$it ${if (it == 1) strings.itemSingular else strings.itemPlural}" },
                    style = AppTheme.typography.mono,
                    color = colors.inkMuted,
                )
            }
        }

        if (filteredItems.isEmpty()) {
            item(key = "empty_state", contentType = "empty", span = { GridItemSpan(2) }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .appGlassSurface(shape = RoundedCornerShape(24.dp), elevated = true)
                        .padding(horizontal = 22.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppText(text = strings.emptySearch, style = AppTheme.typography.heading)
                    AppText(
                        text = strings.emptySearchSub,
                        style = AppTheme.typography.body,
                        color = colors.inkMuted,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppTonalPill(
                            text = strings.quickUnlisted,
                            onClick = onOpenUnlisted,
                            containerColor = colors.primary,
                            contentColor = colors.primaryInk,
                        )
                        if (searchQuery.trim().isNotEmpty()) {
                            AppTonalPill(
                                text = strings.quickAddToBuyLabel,
                                icon = AppIcons.Plus,
                                onClick = { onQuickAddToBuy(searchQuery) },
                            )
                        }
                    }
                }
            }
        } else {
            items(filteredItems, key = { it.item.id }, contentType = { "product_card" }) { entry ->
                val item = entry.item
                val qty = qtyByItemId[item.id] ?: 0
                val anchorKey = "card_${item.id}"
                TallBleedCounterCard(
                    entry = entry,
                    qty = qty,
                    anchorModifier = flightController.modifierForAnchor(anchorKey),
                    onTap = { onTapItem(entry, anchorKey) },
                    onDecrement = { onDecrementItem(entry, anchorKey) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
private fun UnderlinedShelfTabs(
    tabs: List<Pair<String, String>>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val reducedMotion = AppTheme.reducedMotion
    val scrollState = rememberScrollState()
    val tabBounds = remember { mutableStateMapOf<String, Pair<Float, Float>>() }
    val activeBounds = tabBounds[selectedId]

    val indXState = animateFloatAsState(
        targetValue = activeBounds?.first ?: 0f,
        animationSpec = if (reducedMotion) tween(100) else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 460f),
        label = "tabIndX",
    )
    val indWState = animateFloatAsState(
        targetValue = activeBounds?.second ?: 0f,
        animationSpec = if (reducedMotion) tween(100) else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 460f),
        label = "tabIndW",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fullBleedHorizontal(22.dp)
                .nestedScroll(AbsorbHorizontalScroll)
                .horizontalEdgeFade(leftWidth = 10.dp, rightWidth = 30.dp, backgroundColor = colors.background)
                .horizontalScroll(scrollState)
                .padding(horizontal = 22.dp),
        ) {
            Column {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabs.forEach { (id, label) ->
                        val active = id == selectedId
                        AppPressScaleBox(
                            onClick = { onSelect(id) },
                            modifier = Modifier
                                .onGloballyPositioned { coords ->
                                    tabBounds[id] = coords.positionInParent().x to coords.size.width.toFloat()
                                }
                                .padding(vertical = 10.dp),
                        ) {
                            AppText(
                                text = label,
                                style = AppTheme.typography.body.copy(
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (active) colors.ink else colors.inkMuted,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Hairline base track + Draw-phase gliding underline (0 recompositions during glide)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .drawWithContent {
                            val w = indWState.value
                            if (w > 1f) {
                                drawRoundRect(
                                    color = colors.ink,
                                    topLeft = Offset(indXState.value, 0f),
                                    size = Size(w, size.height),
                                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                                )
                            }
                        },
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.6.dp)
                .background(colors.surfaceHairline),
        )
    }
}

@Composable
private fun FastSellerFadeCard(
    entry: ItemWithVariants,
    qty: Int,
    anchorModifier: Modifier,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val item = entry.item
    val displayPrice = remember(entry) {
        when (item.pricingType) {
            PricingType.VARIANTS -> entry.variants.minOfOrNull { it.sellingPrice } ?: item.sellingPrice
            PricingType.LOOSE -> item.sellingPrice
            PricingType.SINGLE -> item.sellingPrice
        }
    }
    val shape = RoundedCornerShape(22.dp)
    val scope = rememberCoroutineScope()
    val sheenSweep = remember { Animatable(1.6f) }
    val popProgress = remember { Animatable(1f) }

    val reducedMotion = AppTheme.reducedMotion
    AppPressScaleBox(
        onClick = {
            if (item.pricingType == PricingType.SINGLE && !reducedMotion) {
                scope.launch {
                    sheenSweep.snapTo(-0.35f)
                    sheenSweep.animateTo(1.55f, tween(480, easing = FastOutSlowInEasing))
                }
                scope.launch {
                    popProgress.snapTo(0f)
                    popProgress.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
                }
            }
            onTap()
        },
        modifier = modifier
            .then(anchorModifier)
            .width(134.dp)
            .height(176.dp)
            .appGlassSurface(shape = shape, elevated = true),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val hasPhoto = item.photoPath.isNotBlank()
            val cardTitleInk = if (hasPhoto || colors.isDark) Color.White else colors.ink
            val cardPriceInk = if (hasPhoto || colors.isDark) Color(0xFF34D399) else colors.price

            ProductFullBleedArt(
                photoPath = item.photoPath,
                title = item.mainName,
                modifier = Modifier.fillMaxSize(),
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (hasPhoto || colors.isDark) {
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.36f to Color.Black.copy(alpha = 0.10f),
                                0.68f to Color.Black.copy(alpha = 0.78f),
                                1.0f to Color.Black.copy(alpha = 0.94f),
                            )
                        } else {
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.45f to Color(0xFFE9E7E0).copy(alpha = 0.16f),
                                0.78f to Color(0xFFE9E7E0).copy(alpha = 0.88f),
                                1.0f to Color(0xFFE6E4DD).copy(alpha = 0.96f),
                            )
                        },
                    ),
            )

            AnimatedVisibility(
                visible = qty > 0,
                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.72f, animationSpec = spring(0.75f, 400f)),
                exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.72f, animationSpec = tween(140)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White)
                        .then(
                            if (!colors.isDark) Modifier.border(0.6.dp, Color(0x18090A0D), CircleShape) else Modifier,
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    RollingCounterText(
                        count = qty,
                        formatter = { "${it}×" },
                        style = AppTheme.typography.label.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                        color = Color(0xFF08080A),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                AppText(
                    text = item.mainName,
                    style = AppTheme.typography.cardTitle.copy(fontSize = 13.5.sp),
                    color = cardTitleInk,
                    maxLines = 2,
                )
                AppText(
                    text = if (item.pricingType == PricingType.LOOSE) "₹$displayPrice/kg" else "₹$displayPrice",
                    style = AppTheme.typography.priceCard.copy(fontSize = 15.5.sp),
                    color = cardPriceInk,
                    maxLines = 1,
                )
            }

            // Diagonal optical sheen sweep + floating +₹ pop reward (reads animatables ONLY in Draw/Layer phase)
            if (!reducedMotion) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val s = sheenSweep.value
                    if (s in -0.34f..1.52f) {
                        val bandW = size.width * 0.42f
                        val x = lerp(-bandW, size.width + bandW, s)
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.28f), Color.Transparent),
                                start = Offset(x - bandW, 0f),
                                end = Offset(x + bandW, size.height),
                            ),
                        )
                    }
                }
                AppBadge(
                    text = "+₹$displayPrice",
                    color = if (colors.isDark) Color.Black else Color.White,
                    textColor = if (colors.isDark) Color.White else colors.ink,
                    glassBorder = true,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .graphicsLayer {
                            val pop = popProgress.value
                            if (pop >= 0.99f) {
                                alpha = 0f
                            } else {
                                val popAlpha = if (pop < 0.22f) (pop / 0.22f) else 1f - ((pop - 0.22f) / 0.78f)
                                alpha = popAlpha.coerceIn(0f, 1f)
                                translationY = -36.dp.toPx() * pop
                                val sc = lerp(0.86f, 1.06f, (pop * 2.4f).coerceAtMost(1f))
                                scaleX = sc
                                scaleY = sc
                            }
                        },
                )
            }
        }
    }
}

@Composable
private fun TallBleedCounterCard(
    entry: ItemWithVariants,
    qty: Int,
    anchorModifier: Modifier,
    onTap: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val strings = AppTheme.strings
    val feedback = LocalAppFeedback.current
    val item = entry.item
    val minPrice = remember(entry) {
        when (item.pricingType) {
            PricingType.VARIANTS -> entry.variants.minOfOrNull { it.sellingPrice } ?: item.sellingPrice
            else -> item.sellingPrice
        }
    }
    val priceDisplay = when (item.pricingType) {
        PricingType.VARIANTS -> "₹$minPrice+"
        PricingType.LOOSE -> "₹$minPrice"
        PricingType.SINGLE -> "₹$minPrice"
    }
    val subMeta = when (item.pricingType) {
        PricingType.VARIANTS -> entry.variants.joinToString(", ") { it.label }.ifBlank { strings.sizesTag }
        PricingType.LOOSE -> "Loose, ₹$minPrice/kg"
        PricingType.SINGLE -> item.unitLabel.ifBlank { "1 unit" }
    }

    val reducedMotion = AppTheme.reducedMotion
    val shape = RoundedCornerShape(24.dp)
    val scope = rememberCoroutineScope()
    val sheenSweep = remember { Animatable(1.6f) }
    val popProgress = remember { Animatable(1f) }
    val cardKick = remember { Animatable(1f) }
    var lastPopPositive by remember { mutableStateOf(true) }
    val glowBorderState = animateFloatAsState(
        targetValue = if (qty > 0) 1f else 0f,
        label = "cardActive",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(3f / 4.35f)
            .graphicsLayer {
                scaleX = cardKick.value
                scaleY = cardKick.value
            }
            .appGlassSurface(shape = shape, elevated = true)
            .drawWithContent {
                drawContent()
                val glow = glowBorderState.value
                if (glow > 0.05f) {
                    val radiusPx = 24.dp.toPx()
                    drawRoundRect(
                        color = colors.primary.copy(alpha = 0.55f * glow),
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                        style = Stroke(width = 1.25.dp.toPx()),
                    )
                }
            },
    ) {
        AppPressScaleBox(
            onClick = {
                if (item.pricingType == PricingType.SINGLE && !reducedMotion) {
                    lastPopPositive = true
                    scope.launch {
                        sheenSweep.snapTo(-0.35f)
                        sheenSweep.animateTo(1.55f, tween(500, easing = FastOutSlowInEasing))
                    }
                    scope.launch {
                        popProgress.snapTo(0f)
                        popProgress.animateTo(1f, tween(660, easing = FastOutSlowInEasing))
                    }
                    scope.launch {
                        cardKick.snapTo(1.02f)
                        cardKick.animateTo(1f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f))
                    }
                }
                onTap()
            },
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val hasPhoto = item.photoPath.isNotBlank()
                val lightCleanCard = !hasPhoto && !colors.isDark
                val metaInk = if (lightCleanCard) colors.inkMuted else Color.White.copy(alpha = 0.68f)
                val titleInk = if (lightCleanCard) colors.ink else Color.White
                val priceInk = if (lightCleanCard) colors.price else Color(0xFF34D399)

                ProductFullBleedArt(
                    photoPath = item.photoPath,
                    title = item.mainName,
                    modifier = Modifier.fillMaxSize(),
                )

                // Bottom fade so overlaid text stays crystal sharp on any photo or light card
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (lightCleanCard) {
                                Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.42f to Color(0xFFE9E7E0).copy(alpha = 0.16f),
                                    0.72f to Color(0xFFE9E7E0).copy(alpha = 0.88f),
                                    1.0f to Color(0xFFE6E4DD).copy(alpha = 0.96f),
                                )
                            } else {
                                Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.34f to Color.Black.copy(alpha = 0.08f),
                                    0.60f to Color.Black.copy(alpha = 0.68f),
                                    0.84f to Color.Black.copy(alpha = 0.90f),
                                    1.0f to Color.Black.copy(alpha = 0.97f),
                                )
                            },
                        ),
                )

                // Top corner tag pill: black glassy border in Dark mode, crisp white card pill in Light mode
                if (item.pricingType != PricingType.SINGLE) {
                    AppBadge(
                        text = if (item.pricingType == PricingType.VARIANTS) {
                            "${entry.variants.size} ${strings.sizesTag}"
                        } else {
                            strings.looseTag
                        },
                        color = if (colors.isDark) Color.Black else Color.White,
                        textColor = if (colors.isDark) Color.White else colors.ink,
                        glassBorder = true,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp),
                    )
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AppText(
                        text = subMeta,
                        style = AppTheme.typography.label.copy(fontSize = 11.5.sp),
                        color = metaInk,
                        maxLines = 1,
                    )
                    AppText(
                        text = item.mainName,
                        style = AppTheme.typography.cardTitle,
                        color = titleInk,
                        maxLines = 2,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(spring(dampingRatio = 0.80f, stiffness = 360f)),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            AppText(
                                text = priceDisplay,
                                style = AppTheme.typography.priceCard,
                                color = priceInk,
                                maxLines = 1,
                            )
                        }

                        if (qty == 0) {
                            Box(
                                modifier = anchorModifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .then(
                                        if (!colors.isDark) Modifier.border(0.85.dp, Color(0x28141413), CircleShape) else Modifier,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                AppIcon(
                                    imageVector = AppIcons.Plus,
                                    tint = Color(0xFF08080A),
                                    size = 16.dp,
                                )
                            }
                        } else {
                            Row(
                                modifier = anchorModifier
                                    .height(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .then(
                                        if (!colors.isDark) Modifier.border(0.85.dp, Color(0x28141413), CircleShape) else Modifier,
                                    )
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                AppPressScaleBox(
                                    onClick = {
                                        lastPopPositive = false
                                        if (!reducedMotion) {
                                            scope.launch {
                                                popProgress.snapTo(0f)
                                                popProgress.animateTo(1f, tween(580, easing = FastOutSlowInEasing))
                                            }
                                        }
                                        onDecrement()
                                    },
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color.White),
                                ) {
                                    AppIcon(imageVector = AppIcons.Minus, tint = Color(0xFF08080A), size = 14.dp)
                                }
                                RollingCounterText(
                                    count = qty,
                                    style = AppTheme.typography.priceTabular.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color(0xFF08080A),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color.White),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AppIcon(imageVector = AppIcons.Plus, tint = Color(0xFF08080A), size = 14.dp)
                                }
                            }
                        }
                    }
                }

                // Diagonal crystal shimmer + floating +₹/-₹ reward deferred to Draw/Layer phase
                if (!reducedMotion) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val s = sheenSweep.value
                        if (s in -0.34f..1.52f) {
                            val bandW = size.width * 0.38f
                            val x = lerp(-bandW, size.width + bandW, s)
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.24f),
                                        Color.Transparent,
                                    ),
                                    start = Offset(x - bandW, 0f),
                                    end = Offset(x + bandW, size.height),
                                ),
                            )
                        }
                    }
                    val travelDp = if (lastPopPositive) -44.dp else 20.dp
                    AppBadge(
                        text = if (lastPopPositive) "+₹$minPrice" else "-₹$minPrice",
                        color = if (colors.isDark) Color.Black else Color.White,
                        textColor = if (lastPopPositive) colors.price else colors.danger,
                        glassBorder = true,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .graphicsLayer {
                                val pop = popProgress.value
                                if (pop >= 0.99f) {
                                    alpha = 0f
                                } else {
                                    val popAlpha = if (pop < 0.20f) (pop / 0.20f) else 1f - ((pop - 0.20f) / 0.80f)
                                    alpha = popAlpha.coerceIn(0f, 1f)
                                    translationY = travelDp.toPx() * pop
                                    val sc = lerp(0.84f, 1.08f, (pop * 2.5f).coerceAtMost(1f))
                                    scaleX = sc
                                    scaleY = sc
                                }
                            },
                    )
                }
            }
        }
    }
}

@Composable
fun ProductFullBleedArt(
    photoPath: String,
    title: String,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    if (photoPath.isNotBlank()) {
        val photoFile = remember(photoPath) { File(photoPath) }
        AsyncImage(
            model = photoFile,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        val initial = title.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "C"
        Box(
            modifier = modifier.background(
                Brush.linearGradient(
                    colors = if (colors.isDark) {
                        listOf(Color(0xFF060608), Color(0xFF000000))
                    } else {
                        listOf(Color(0xFFF6F5F1), Color(0xFFE4E2DA))
                    },
                ),
            ),
            contentAlignment = Alignment.Center,
        ) {
            AppText(
                text = initial,
                style = AppTheme.typography.displayHero.copy(fontSize = 46.sp),
                color = if (colors.isDark) Color.White.copy(alpha = 0.24f) else Color(0xFF141413).copy(alpha = 0.14f),
            )
        }
    }
}
