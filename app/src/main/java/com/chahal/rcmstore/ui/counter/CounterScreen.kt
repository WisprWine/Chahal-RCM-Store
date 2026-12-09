package com.chahal.rcmstore.ui.counter

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.chahal.rcmstore.core.database.ItemWithVariants
import com.chahal.rcmstore.core.database.PricingType
import com.chahal.rcmstore.core.database.ShelfEntity
import com.chahal.rcmstore.core.designsystem.AppLanguage
import com.chahal.rcmstore.core.designsystem.SuryaIcon
import com.chahal.rcmstore.core.designsystem.SuryaIcons
import com.chahal.rcmstore.core.designsystem.SuryaMotion
import com.chahal.rcmstore.core.designsystem.SuryaPressScaleBox
import com.chahal.rcmstore.core.designsystem.SuryaPrimaryButton
import com.chahal.rcmstore.core.designsystem.SuryaSearchBar
import com.chahal.rcmstore.core.designsystem.SuryaText
import com.chahal.rcmstore.core.designsystem.SuryaTheme
import com.chahal.rcmstore.core.designsystem.bottomEdgeFade
import com.chahal.rcmstore.core.designsystem.fullBleedHorizontal
import com.chahal.rcmstore.core.designsystem.horizontalEdgeFade
import com.chahal.rcmstore.ui.StoreUiState
import java.io.File
import kotlin.math.roundToInt

@Composable
fun CounterScreen(
    state: StoreUiState,
    gridState: LazyGridState,
    onSearchChange: (String) -> Unit,
    onSelectShelf: (String) -> Unit,
    onTapItem: (ItemWithVariants, Offset) -> Unit,
    onDecrementItem: (String) -> Unit,
    onOpenUnlisted: () -> Unit,
    onScanBarcode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SuryaTheme.colors
    val strings = SuryaTheme.strings
    val q = state.searchQuery.trim().lowercase()

    val filtered = remember(state.items, state.selectedShelfId, q) {
        state.items.filter { iw ->
            val shelfMatches = q.isNotEmpty() || state.selectedShelfId == "all" || iw.item.shelfId == state.selectedShelfId
            if (!shelfMatches) return@filter false
            if (q.isEmpty()) return@filter true
            iw.item.mainName.lowercase().contains(q) ||
                iw.item.altNames.lowercase().contains(q) ||
                (iw.item.barcode?.lowercase()?.contains(q) == true)
        }
    }

    val fastSellers = remember(state.items) {
        state.items.filter { it.item.favorite }
    }

    val activeShelfObj = state.shelves.firstOrNull { it.id == state.selectedShelfId }
    val sectionLabel = when {
        q.isNotEmpty() -> "${filtered.size} ${if (filtered.size == 1) strings.itemSingular else strings.itemPlural}"
        state.selectedShelfId == "all" -> strings.allItemsHeading
        activeShelfObj != null -> if (state.prefs.language == AppLanguage.PA) activeShelfObj.namePa else activeShelfObj.nameEn
        else -> strings.allItemsHeading
    }

    val qtyByItemId = remember(state.basket) {
        state.basket.groupBy { it.itemId }.mapValues { (_, lines) -> lines.sumOf { it.qty } }
    }

    val scrollProgress = if (gridState.firstVisibleItemIndex > 0) 1f else {
        (gridState.firstVisibleItemScrollOffset / 90f).coerceIn(0f, 1f)
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        state = gridState,
        modifier = modifier
            .fillMaxSize()
            .bottomEdgeFade(84.dp),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 4.dp,
            bottom = if (state.basketCount > 0) 168.dp else 96.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(2) }, key = "large_title") {
            Column {
                SuryaText(
                    text = strings.storeName,
                    style = SuryaTheme.typography.largeTitle,
                    color = colors.ink,
                    maxLines = 1,
                    modifier = Modifier
                        .padding(bottom = 12.dp)
                        .alpha(1f - scrollProgress * 0.85f),
                )
                SuryaSearchBar(
                    query = state.searchQuery,
                    onQueryChange = onSearchChange,
                    placeholder = strings.searchPlaceholder,
                    clearLabel = strings.clear,
                    onScanBarcode = onScanBarcode,
                )
                Spacer(Modifier.height(12.dp))
                EdgeFadedShelfStrip(
                    shelves = state.shelves,
                    selectedId = state.selectedShelfId,
                    language = state.prefs.language,
                    allLabel = strings.allShelf,
                    onSelect = onSelectShelf,
                )
            }
        }

        if (q.isEmpty() && state.selectedShelfId == "all" && fastSellers.isNotEmpty()) {
            item(span = { GridItemSpan(2) }, key = "fast_sellers") {
                Column(modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        SuryaText(text = strings.fastSellers, style = SuryaTheme.typography.heading)
                        SuryaText(
                            text = "${fastSellers.size}",
                            style = SuryaTheme.typography.label,
                            color = colors.inkMuted,
                        )
                    }
                    LazyRow(
                        modifier = Modifier
                            .fullBleedHorizontal(16.dp)
                            .horizontalEdgeFade(leftWidth = 14.dp, rightWidth = 36.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 32.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(fastSellers, key = { "fast_${it.item.id}" }) { iw ->
                            val qty = qtyByItemId[iw.item.id] ?: 0
                            FastSellerCard(
                                item = iw,
                                qty = qty,
                                onTap = { center -> onTapItem(iw, center) },
                            )
                        }
                    }
                }
            }
        }

        item(span = { GridItemSpan(2) }, key = "section_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                SuryaText(text = sectionLabel, style = SuryaTheme.typography.heading)
                if (q.isEmpty()) {
                    val countWord = if (filtered.size == 1) strings.itemSingular else strings.itemPlural
                    SuryaText(
                        text = "${filtered.size} $countWord",
                        style = SuryaTheme.typography.label,
                        color = colors.inkMuted,
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item(span = { GridItemSpan(2) }, key = "empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SuryaText(text = strings.emptySearch, style = SuryaTheme.typography.heading)
                    SuryaText(
                        text = strings.emptySearchSub,
                        style = SuryaTheme.typography.body,
                        color = colors.inkMuted,
                    )
                    Spacer(Modifier.height(4.dp))
                    SuryaPrimaryButton(text = strings.quickUnlisted, onClick = onOpenUnlisted)
                }
            }
        } else {
            items(filtered, key = { it.item.id }) { iw ->
                val qty = qtyByItemId[iw.item.id] ?: 0
                CounterProductCard(
                    itemWithVariants = iw,
                    qty = qty,
                    onTap = { center -> onTapItem(iw, center) },
                    onDecrement = { onDecrementItem(iw.item.id) },
                )
            }
        }
    }
}

@Composable
private fun EdgeFadedShelfStrip(
    shelves: List<ShelfEntity>,
    selectedId: String,
    language: AppLanguage,
    allLabel: String,
    onSelect: (String) -> Unit,
) {
    val colors = SuryaTheme.colors
    val density = LocalDensity.current
    val pillBounds = remember { mutableStateMapOf<String, Pair<Int, Int>>() }
    val scrollState = rememberScrollState()

    val activeBounds = pillBounds[selectedId]
    val targetLeft = with(density) { (activeBounds?.first ?: 0).toDp() }
    val targetWidth = with(density) { (activeBounds?.second ?: 0).toDp() }

    val animLeft by animateDpAsState(
        targetValue = targetLeft,
        animationSpec = tween(280, easing = SuryaMotion.IosEase),
        label = "shelfLeft",
    )
    val animWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = tween(280, easing = SuryaMotion.IosEase),
        label = "shelfWidth",
    )

    val allItems = remember(shelves, language, allLabel) {
        listOf("all" to allLabel) + shelves.map {
            it.id to (if (language == AppLanguage.PA) it.namePa else it.nameEn)
        }
    }

    Box(
        modifier = Modifier
            .fullBleedHorizontal(16.dp)
            .horizontalEdgeFade(leftWidth = 12.dp, rightWidth = 34.dp)
            .horizontalScroll(scrollState)
            .padding(start = 16.dp, end = 32.dp),
    ) {
        if (animWidth > 0.dp) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(animLeft.roundToPx(), 0) }
                    .width(animWidth)
                    .height(38.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            allItems.forEach { (id, label) ->
                val selected = id == selectedId
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(CircleShape)
                        .onGloballyPositioned { coords ->
                            pillBounds[id] = coords.positionInParentX() to coords.size.width
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelect(id) },
                        )
                        .padding(horizontal = 15.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    SuryaText(
                        text = label,
                        style = SuryaTheme.typography.label,
                        color = if (selected) colors.primaryInk else colors.inkMuted,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.layout.LayoutCoordinates.positionInParentX(): Int {
    val parent = parentLayoutCoordinates ?: return 0
    return parent.localPositionOf(this, Offset.Zero).x.roundToInt()
}

@Composable
private fun FastSellerCard(
    item: ItemWithVariants,
    qty: Int,
    onTap: (Offset) -> Unit,
) {
    val colors = SuryaTheme.colors
    val shape = RoundedCornerShape(20.dp)
    val borderColor = if (qty > 0) colors.primary else colors.cardBorder
    var cardCenter = Offset.Zero

    SuryaPressScaleBox(
        onClick = { onTap(cardCenter) },
        modifier = Modifier
            .width(134.dp)
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                cardCenter = Offset(pos.x + coords.size.width / 2f, pos.y + coords.size.height / 2f)
            }
            .shadow(if (colors.isDark) 0.dp else 4.dp, shape, ambientColor = Color.Black.copy(alpha = 0.08f))
            .clip(shape)
            .background(colors.surface)
            .border(if (qty > 0) 1.5.dp else 1.dp, borderColor, shape)
            .padding(start = 7.dp, end = 7.dp, top = 7.dp, bottom = 10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surfaceSubtle),
            ) {
                AsyncImage(
                    model = File(item.item.photoPath),
                    contentDescription = item.item.mainName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (qty > 0) {
                    CountFloatBadge(
                        qty = qty,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                    )
                }
            }
            SuryaText(
                text = item.item.mainName,
                style = SuryaTheme.typography.label,
                maxLines = 2,
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .height(34.dp),
            )
            SuryaText(
                text = "₹${item.item.sellingPrice}",
                style = SuryaTheme.typography.priceTabular,
                color = colors.price,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 3.dp),
            )
        }
    }
}

@Composable
private fun CounterProductCard(
    itemWithVariants: ItemWithVariants,
    qty: Int,
    onTap: (Offset) -> Unit,
    onDecrement: () -> Unit,
) {
    val item = itemWithVariants.item
    val colors = SuryaTheme.colors
    val strings = SuryaTheme.strings
    val shape = RoundedCornerShape(SuryaTheme.radii.card)
    val borderColor = if (qty > 0) colors.primary else colors.cardBorder
    var cardCenter = Offset.Zero

    val unitHint = when (item.pricingType) {
        PricingType.VARIANTS -> "${itemWithVariants.variants.size} ${strings.sizesTag}"
        PricingType.LOOSE -> strings.looseTag
        PricingType.SINGLE -> item.unitLabel
    }
    val priceText = if (item.pricingType == PricingType.LOOSE) {
        "₹${item.sellingPrice} ${strings.perKgSuffix}"
    } else {
        "₹${item.sellingPrice}"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                cardCenter = Offset(pos.x + coords.size.width / 2f, pos.y + coords.size.height / 2f)
            }
            .shadow(if (colors.isDark) 0.dp else 4.dp, shape, ambientColor = Color.Black.copy(alpha = 0.08f))
            .clip(shape)
            .background(colors.surface)
            .border(if (qty > 0) 1.5.dp else 1.dp, borderColor, shape),
    ) {
        SuryaPressScaleBox(
            onClick = { onTap(cardCenter) },
            pressedScale = 0.97f,
            modifier = Modifier.padding(start = 7.dp, end = 7.dp, top = 7.dp, bottom = 10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.04f)
                        .clip(RoundedCornerShape(SuryaTheme.radii.cardInset))
                        .background(colors.surfaceSubtle),
                ) {
                    AsyncImage(
                        model = File(item.photoPath),
                        contentDescription = item.mainName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (qty > 0) {
                        CountFloatBadge(
                            qty = qty,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(7.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SuryaText(
                        text = item.mainName,
                        style = SuryaTheme.typography.bodyBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.height(40.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        SuryaText(
                            text = priceText,
                            style = SuryaTheme.typography.priceCard,
                            color = colors.price,
                            maxLines = 1,
                        )
                        if (unitHint.isNotBlank()) {
                            SuryaText(
                                text = unitHint,
                                style = SuryaTheme.typography.label,
                                color = colors.inkMuted,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = qty > 0,
            enter = expandVertically(tween(220, easing = SuryaMotion.IosEase)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180, easing = SuryaMotion.IosEase)) + fadeOut(tween(140)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 7.dp, end = 7.dp, bottom = 7.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surfaceSubtle),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SuryaPressScaleBox(
                    onClick = onDecrement,
                    modifier = Modifier
                        .width(48.dp)
                        .height(44.dp),
                ) {
                    SuryaIcon(
                        imageVector = SuryaIcons.Minus,
                        tint = colors.ink,
                        size = 18.dp,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    SuryaText(
                        text = "$qty",
                        style = SuryaTheme.typography.priceTabular,
                        color = colors.ink,
                    )
                }
                SuryaPressScaleBox(
                    onClick = { onTap(cardCenter) },
                    modifier = Modifier
                        .width(48.dp)
                        .height(44.dp)
                        .background(colors.primary),
                ) {
                    SuryaIcon(
                        imageVector = SuryaIcons.Plus,
                        tint = colors.primaryInk,
                        size = 18.dp,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }
    }
}

@Composable
private fun CountFloatBadge(qty: Int, modifier: Modifier = Modifier) {
    val colors = SuryaTheme.colors
    Box(
        modifier = modifier
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(colors.secondary)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        SuryaText(
            text = "$qty",
            style = SuryaTheme.typography.label,
            color = colors.secondaryInk,
            maxLines = 1,
        )
    }
}
