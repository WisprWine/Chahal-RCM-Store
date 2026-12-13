package com.ledgerops.counter.ui.owner

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.ledgerops.counter.core.database.PricingType
import com.ledgerops.counter.core.database.ShelfEntity
import com.ledgerops.counter.core.designsystem.AppIcon
import com.ledgerops.counter.core.designsystem.AppIcons
import com.ledgerops.counter.core.designsystem.AppLanguage
import com.ledgerops.counter.core.designsystem.AppPressScaleBox
import com.ledgerops.counter.core.designsystem.AppPrimaryButton
import com.ledgerops.counter.core.designsystem.AppSettingsDivider
import com.ledgerops.counter.core.designsystem.AppSettingsGroup
import com.ledgerops.counter.core.designsystem.AppSheetHeader
import com.ledgerops.counter.core.designsystem.AppSheetOverlay
import com.ledgerops.counter.core.designsystem.AppText
import com.ledgerops.counter.core.designsystem.AppTextField
import com.ledgerops.counter.core.designsystem.AppTheme
import com.ledgerops.counter.core.designsystem.AppTonalPill
import com.ledgerops.counter.core.designsystem.DirectionalTabContent
import com.ledgerops.counter.core.designsystem.GlidingSegmentedTabs
import com.ledgerops.counter.core.designsystem.appGlassSurface
import com.ledgerops.counter.core.designsystem.horizontalEdgeFade
import com.ledgerops.counter.ui.ActiveSheet
import java.io.File
import kotlin.math.roundToInt

@Composable
fun AddEditItemSheet(
    sheet: ActiveSheet.AddEditItem?,
    shelves: List<ShelfEntity>,
    language: AppLanguage,
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onScanBarcode: () -> Unit,
    onSave: (
        existingId: String?,
        photoPath: String,
        mainName: String,
        altNames: String,
        shelfId: String,
        favorite: Boolean,
        barcode: String?,
        pricingType: PricingType,
        sellingPrice: Int,
        wholesaleCost: Int?,
        unitLabel: String,
        variants: List<Pair<String, Int>>,
    ) -> Unit,
    onDeleteItem: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AppSheetOverlay(visible = sheet != null, onDismiss = onDismiss) {
        if (sheet == null) return@AppSheetOverlay
        val colors = AppTheme.colors
        val strings = AppTheme.strings
        val existing = sheet.existing

        var photoPath by remember(existing?.item?.id) { mutableStateOf(existing?.item?.photoPath ?: "") }
        var mainName by remember(existing?.item?.id) { mutableStateOf(existing?.item?.mainName ?: "") }
        var altNames by remember(existing?.item?.id) { mutableStateOf(existing?.item?.altNames ?: "") }
        var shelfId by remember(existing?.item?.id, shelves) {
            mutableStateOf(existing?.item?.shelfId ?: shelves.firstOrNull()?.id ?: "counter")
        }
        var favorite by remember(existing?.item?.id) { mutableStateOf(existing?.item?.favorite ?: false) }
        var barcode by remember(existing?.item?.id) { mutableStateOf(existing?.item?.barcode ?: "") }

        var pricingType by remember(existing?.item?.id) {
            mutableStateOf(existing?.item?.pricingType ?: PricingType.SINGLE)
        }
        var sellingPriceText by remember(existing?.item?.id) {
            mutableStateOf(existing?.item?.sellingPrice?.toString() ?: "")
        }
        var costText by remember(existing?.item?.id) {
            mutableStateOf(existing?.item?.wholesaleCost?.toString() ?: "")
        }
        var unitLabel by remember(existing?.item?.id) { mutableStateOf(existing?.item?.unitLabel ?: "") }
        var confirmDelete by remember(existing?.item?.id) { mutableStateOf(false) }

        val hasOptionalDataInitially = remember(existing?.item?.id) {
            existing != null && (
                existing.item.altNames.isNotBlank() ||
                    existing.item.wholesaleCost != null ||
                    !existing.item.barcode.isNullOrBlank() ||
                    existing.item.favorite
                )
        }
        var moreExpanded by remember(existing?.item?.id) { mutableStateOf(hasOptionalDataInitially) }
        val chevronDeg by animateFloatAsState(
            targetValue = if (moreExpanded) 180f else 0f,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = 400f),
            label = "moreDetailsChevron",
        )

        val variantRows = remember(existing?.item?.id) {
            mutableStateListOf<Pair<String, String>>().apply {
                if (existing != null && existing.variants.isNotEmpty()) {
                    existing.variants.forEach { add(it.label to it.sellingPrice.toString()) }
                } else {
                    add("Small" to "")
                    add("Large" to "")
                }
            }
        }

        LaunchedEffect(sheet.overridePhotoPath) {
            val overridePath = sheet.overridePhotoPath
            if (!overridePath.isNullOrBlank()) {
                photoPath = overridePath
            }
        }
        LaunchedEffect(sheet.scannedBarcode) {
            val scanned = sheet.scannedBarcode
            if (!scanned.isNullOrBlank()) {
                barcode = scanned
                moreExpanded = true
            }
        }

        AppSheetHeader(
            title = if (existing == null) strings.addProduct else strings.editProduct,
            closeLabel = strings.close,
            onClose = onDismiss,
        )

        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            // Clean Photo + Name Hero Row (tap square to shoot photo, subtle gallery link right underneath)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AppPressScaleBox(
                        onClick = onTakePhoto,
                        modifier = Modifier
                            .size(72.dp)
                            .appGlassSurface(shape = RoundedCornerShape(18.dp), elevated = true),
                    ) {
                        if (photoPath.isNotBlank()) {
                            AsyncImage(
                                model = File(photoPath),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                AppIcon(imageVector = AppIcons.Camera, tint = colors.ink, size = 22.dp)
                                AppText(
                                    text = "Photo",
                                    style = AppTheme.typography.label.copy(fontSize = 10.5.sp),
                                    color = colors.inkMuted,
                                )
                            }
                        }
                    }

                    AppText(
                        text = strings.pickGallery,
                        style = AppTheme.typography.label.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                        color = colors.inkMuted,
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onPickGallery,
                        ),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppTextField(
                        value = mainName,
                        onValueChange = { mainName = it },
                        placeholder = strings.photoMainName,
                    )

                    // Horizontal edge-faded shelf pill strip right beneath product name
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalEdgeFade(leftWidth = 4.dp, rightWidth = 18.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        shelves.forEach { shelf ->
                            val chosen = shelf.id == shelfId
                            val label = if (language == AppLanguage.PA) shelf.namePa else shelf.nameEn
                            AppPressScaleBox(
                                onClick = { shelfId = shelf.id },
                                modifier = Modifier
                                    .appGlassSurface(
                                        shape = CircleShape,
                                        fillColor = if (chosen) colors.primary else colors.surface,
                                    )
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                            ) {
                                AppText(
                                    text = label,
                                    style = AppTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (chosen) colors.primaryInk else colors.inkMuted,
                                )
                            }
                        }
                    }
                }
            }

            // Single unified 3-way Pricing Selector (replaces nested double tabs!)
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                GlidingSegmentedTabs(
                    items = listOf(
                        PricingType.SINGLE to strings.pricingSingle,
                        PricingType.VARIANTS to strings.pricingVariants,
                        PricingType.LOOSE to strings.pricingLoose,
                    ),
                    selected = pricingType,
                    onSelect = { pricingType = it },
                )

                DirectionalTabContent(targetState = pricingType) { activePricing ->
                    when (activePricing) {
                        PricingType.SINGLE -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AppTextField(
                                    value = sellingPriceText,
                                    onValueChange = { sellingPriceText = it.filter { c -> c.isDigit() } },
                                    placeholder = strings.photoSinglePrice,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                )
                                AppTextField(
                                    value = unitLabel,
                                    onValueChange = { unitLabel = it },
                                    placeholder = "Pack (e.g. 1L)",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        PricingType.VARIANTS -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                variantRows.forEachIndexed { idx, (lbl, pr) ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        AppTextField(
                                            value = lbl,
                                            onValueChange = { variantRows[idx] = it to pr },
                                            placeholder = strings.variantLabelHint,
                                            modifier = Modifier.weight(1.3f),
                                        )
                                        AppTextField(
                                            value = pr,
                                            onValueChange = {
                                                variantRows[idx] = lbl to it.filter { c -> c.isDigit() }
                                            },
                                            placeholder = strings.variantPriceHint,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (variantRows.size > 1) {
                                            AppPressScaleBox(
                                                onClick = { variantRows.removeAt(idx) },
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .appGlassSurface(shape = CircleShape),
                                            ) {
                                                AppIcon(
                                                    imageVector = AppIcons.Minus,
                                                    tint = colors.inkMuted,
                                                    size = 14.dp,
                                                )
                                            }
                                        }
                                    }
                                }
                                AppTonalPill(
                                    text = strings.addVariantRow,
                                    onClick = { variantRows.add("" to "") },
                                )
                            }
                        }

                        PricingType.LOOSE -> {
                            val kgRate = sellingPriceText.toIntOrNull() ?: 0
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                AppTextField(
                                    value = sellingPriceText,
                                    onValueChange = { sellingPriceText = it.filter { c -> c.isDigit() } },
                                    placeholder = strings.photoPerKgRate,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                )
                                if (kgRate > 0) {
                                    val p100 = (kgRate * 0.1).roundToInt().coerceAtLeast(1)
                                    val p250 = (kgRate * 0.25).roundToInt().coerceAtLeast(1)
                                    val p500 = (kgRate * 0.5).roundToInt().coerceAtLeast(1)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        AppText(text = "100g · ₹$p100", style = AppTheme.typography.mono, color = colors.inkMuted)
                                        AppText(text = "250g · ₹$p250", style = AppTheme.typography.mono, color = colors.inkMuted)
                                        AppText(text = "500g · ₹$p500", style = AppTheme.typography.mono, color = colors.price)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Progressive disclosure for optional details — keeps quick item creation ultra-clean!
            val optionalFilledCount = listOf(
                altNames.isNotBlank(),
                costText.isNotBlank(),
                barcode.isNotBlank(),
                favorite,
            ).count { it }

            AppSettingsGroup {
                AppPressScaleBox(
                    onClick = { moreExpanded = !moreExpanded },
                    scaleOnPress = 0.99f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 15.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            AppText(text = "More details", style = AppTheme.typography.bodyBold)
                            AppText(
                                text = if (optionalFilledCount > 0) {
                                    "$optionalFilledCount set · Local names, cost, barcode, popular"
                                } else {
                                    "Local names, wholesale cost, barcode & popular"
                                },
                                style = AppTheme.typography.label,
                                color = colors.inkMuted,
                            )
                        }
                        AppIcon(
                            imageVector = AppIcons.ChevronDown,
                            tint = colors.inkMuted,
                            size = 16.dp,
                            modifier = Modifier.graphicsLayer { rotationZ = chevronDeg },
                        )
                    }
                }

                AnimatedVisibility(
                    visible = moreExpanded,
                    enter = expandVertically(spring(0.86f, 380f)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(160)) + fadeOut(tween(110)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AppSettingsDivider(horizontalInset = 0.dp)

                        AppTextField(
                            value = altNames,
                            onValueChange = { altNames = it },
                            placeholder = strings.photoAltNames,
                        )

                        AppTextField(
                            value = costText,
                            onValueChange = { costText = it.filter { c -> c.isDigit() } },
                            placeholder = strings.photoCostOptional,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppTextField(
                                value = barcode,
                                onValueChange = { barcode = it },
                                placeholder = strings.photoBarcodeOptional,
                                modifier = Modifier.weight(1f),
                            )
                            AppTonalPill(
                                text = strings.scanBarcode,
                                icon = AppIcons.Barcode,
                                onClick = onScanBarcode,
                            )
                        }

                        AppPressScaleBox(
                            onClick = { favorite = !favorite },
                            scaleOnPress = 0.985f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AppText(text = strings.photoPinFavorite, style = AppTheme.typography.bodyBold)
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (favorite) colors.primary else Color.Transparent)
                                        .border(
                                            width = if (favorite) 0.dp else 1.dp,
                                            color = if (favorite) Color.Transparent else colors.cardBorder,
                                            shape = CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (favorite) {
                                        AppIcon(imageVector = AppIcons.Check, tint = colors.primaryInk, size = 13.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val parsedVariants = variantRows.mapNotNull { (lbl, pr) ->
                val p = pr.toIntOrNull()
                if (lbl.isNotBlank() && p != null && p > 0) lbl to p else null
            }
            val canSave = mainName.isNotBlank() && (
                (pricingType == PricingType.VARIANTS && parsedVariants.isNotEmpty()) ||
                    (pricingType != PricingType.VARIANTS && (sellingPriceText.toIntOrNull() ?: 0) > 0)
                )

            AppPrimaryButton(
                text = strings.save,
                enabled = canSave,
                height = 54.dp,
                onClick = {
                    onSave(
                        existing?.item?.id,
                        photoPath,
                        mainName,
                        altNames,
                        shelfId,
                        favorite,
                        barcode,
                        pricingType,
                        sellingPriceText.toIntOrNull() ?: 1,
                        costText.toIntOrNull(),
                        if (pricingType == PricingType.LOOSE) "kg" else unitLabel,
                        parsedVariants,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )

            if (existing != null) {
                if (!confirmDelete) {
                    AppPressScaleBox(
                        onClick = { confirmDelete = true },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(vertical = 4.dp),
                    ) {
                        AppText(
                            text = strings.delete,
                            style = AppTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.danger,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .appGlassSurface(shape = RoundedCornerShape(18.dp), fillColor = colors.dangerSoft)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AppText(text = strings.confirmDeleteTitle, style = AppTheme.typography.bodyBold, color = colors.danger)
                        AppText(text = strings.confirmDeleteSub, style = AppTheme.typography.label)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AppTonalPill(
                                text = strings.cancel,
                                onClick = { confirmDelete = false },
                                containerColor = colors.surface,
                                contentColor = colors.ink,
                            )
                            AppTonalPill(
                                text = strings.delete,
                                onClick = { onDeleteItem(existing.item.id) },
                                containerColor = colors.danger,
                                contentColor = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }
}
