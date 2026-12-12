package com.ledgerops.counter.ui.owner

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ledgerops.counter.core.database.PricingType
import com.ledgerops.counter.core.database.ShelfEntity
import com.ledgerops.counter.core.designsystem.AppLanguage
import com.ledgerops.counter.core.designsystem.DirectionalTabContent
import com.ledgerops.counter.core.designsystem.GlidingSegmentedTabs
import com.ledgerops.counter.core.designsystem.AppIcon
import com.ledgerops.counter.core.designsystem.AppIcons
import com.ledgerops.counter.core.designsystem.AppPressScaleBox
import com.ledgerops.counter.core.designsystem.AppPrimaryButton
import com.ledgerops.counter.core.designsystem.AppSheetHeader
import com.ledgerops.counter.core.designsystem.AppSheetOverlay
import com.ledgerops.counter.core.designsystem.AppText
import com.ledgerops.counter.core.designsystem.AppTextField
import com.ledgerops.counter.core.designsystem.AppTheme
import com.ledgerops.counter.core.designsystem.AppTonalPill
import com.ledgerops.counter.core.designsystem.directionalSlideTransform
import com.ledgerops.counter.core.designsystem.appGlassSurface
import com.ledgerops.counter.ui.ActiveSheet
import java.io.File
import kotlin.math.roundToInt

private enum class ItemFormCategory { PACKAGED, LOOSE }
private enum class PackagedVariantMode { SINGLE, VARIANTS }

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

        val initialType = existing?.item?.pricingType ?: PricingType.SINGLE
        var formCategory by remember(existing?.item?.id) {
            mutableStateOf(if (initialType == PricingType.LOOSE) ItemFormCategory.LOOSE else ItemFormCategory.PACKAGED)
        }
        var packagedMode by remember(existing?.item?.id) {
            mutableStateOf(if (initialType == PricingType.VARIANTS) PackagedVariantMode.VARIANTS else PackagedVariantMode.SINGLE)
        }
        var sellingPriceText by remember(existing?.item?.id) {
            mutableStateOf(existing?.item?.sellingPrice?.toString() ?: "")
        }
        var costText by remember(existing?.item?.id) {
            mutableStateOf(existing?.item?.wholesaleCost?.toString() ?: "")
        }
        var unitLabel by remember(existing?.item?.id) { mutableStateOf(existing?.item?.unitLabel ?: "") }
        var confirmDelete by remember(existing?.item?.id) { mutableStateOf(false) }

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
            }
        }

        val resolvedPricingType = when (formCategory) {
            ItemFormCategory.LOOSE -> PricingType.LOOSE
            ItemFormCategory.PACKAGED -> when (packagedMode) {
                PackagedVariantMode.SINGLE -> PricingType.SINGLE
                PackagedVariantMode.VARIANTS -> PricingType.VARIANTS
            }
        }

        AppSheetHeader(
            title = if (existing == null) strings.addProduct else strings.editProduct,
            closeLabel = strings.close,
            onClose = onDismiss,
        )

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .appGlassSurface(shape = RoundedCornerShape(18.dp), fillColor = colors.surfaceSubtle)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .appGlassSurface(shape = RoundedCornerShape(14.dp), fillColor = colors.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    if (photoPath.isNotBlank()) {
                        AsyncImage(
                            model = File(photoPath),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        AppIcon(imageVector = AppIcons.Camera, tint = colors.inkMuted, size = 26.dp)
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppPrimaryButton(
                        text = strings.takePhoto,
                        icon = AppIcons.Camera,
                        onClick = onTakePhoto,
                        height = 42.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    AppTonalPill(
                        text = strings.pickGallery,
                        onClick = onPickGallery,
                        containerColor = colors.surface,
                        contentColor = colors.ink,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            AppTextField(
                value = mainName,
                onValueChange = { mainName = it },
                placeholder = strings.photoMainName,
            )

            AppTextField(
                value = altNames,
                onValueChange = { altNames = it },
                placeholder = strings.photoAltNames,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                shelves.forEach { shelf ->
                    val chosen = shelf.id == shelfId
                    val label = if (language == AppLanguage.PA) shelf.namePa else shelf.nameEn
                    AppPressScaleBox(
                        onClick = { shelfId = shelf.id },
                        modifier = Modifier
                            .appGlassSurface(
                                shape = CircleShape,
                                fillColor = if (chosen) colors.primary else colors.surfaceSubtle,
                            )
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                    ) {
                        AppText(
                            text = label,
                            style = AppTheme.typography.label.copy(fontWeight = FontWeight.SemiBold),
                            color = if (chosen) colors.primaryInk else colors.ink,
                        )
                    }
                }
            }

            // Primary Item Sale Style: Packaged vs Sold Loose
            GlidingSegmentedTabs(
                items = listOf(
                    ItemFormCategory.PACKAGED to strings.packagedMode,
                    ItemFormCategory.LOOSE to strings.pricingLoose,
                ),
                selected = formCategory,
                onSelect = { formCategory = it },
            )

            DirectionalTabContent(targetState = formCategory) { activeCategory ->
                when (activeCategory) {
                    ItemFormCategory.PACKAGED -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            GlidingSegmentedTabs(
                                items = listOf(
                                    PackagedVariantMode.SINGLE to strings.pricingSingle,
                                    PackagedVariantMode.VARIANTS to strings.pricingVariants,
                                ),
                                selected = packagedMode,
                                onSelect = { packagedMode = it },
                            )

                            AnimatedContent(
                                targetState = packagedMode,
                                transitionSpec = {
                                    directionalSlideTransform<PackagedVariantMode>(
                                        isForward = targetState.ordinal >= initialState.ordinal,
                                        offsetFraction = 5,
                                    )
                                },
                                label = "pkgMode",
                            ) { mode ->
                                when (mode) {
                                    PackagedVariantMode.SINGLE -> {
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
                                                placeholder = "Unit (e.g. 1L)",
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }

                                    PackagedVariantMode.VARIANTS -> {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                                                .appGlassSurface(
                                                                    shape = CircleShape,
                                                                    fillColor = colors.surfaceSubtle,
                                                                ),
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
                                }
                            }
                        }
                    }

                    ItemFormCategory.LOOSE -> {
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
                                        .appGlassSurface(shape = RoundedCornerShape(14.dp), fillColor = colors.surface)
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    AppText(text = "100g = ₹$p100", style = AppTheme.typography.mono, color = colors.inkMuted)
                                    AppText(text = "250g = ₹$p250", style = AppTheme.typography.mono, color = colors.inkMuted)
                                    AppText(text = "500g = ₹$p500", style = AppTheme.typography.mono, color = colors.price)
                                }
                            }
                        }
                    }
                }
            }

            AppTextField(
                value = costText,
                onValueChange = { costText = it.filter { c -> c.isDigit() } },
                placeholder = strings.photoCostOptional,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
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
                modifier = Modifier
                    .fillMaxWidth()
                    .appGlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        fillColor = if (favorite) colors.primarySoft else colors.surfaceSubtle,
                    )
                    .then(
                        if (favorite) {
                            Modifier.border(1.dp, colors.primary, RoundedCornerShape(16.dp))
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 16.dp, vertical = 13.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppText(text = strings.photoPinFavorite, style = AppTheme.typography.bodyBold)
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (favorite) colors.primary else colors.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (favorite) {
                            AppIcon(imageVector = AppIcons.Check, tint = colors.primaryInk, size = 14.dp)
                        }
                    }
                }
            }

            val parsedVariants = variantRows.mapNotNull { (lbl, pr) ->
                val p = pr.toIntOrNull()
                if (lbl.isNotBlank() && p != null && p > 0) lbl to p else null
            }
            val canSave = mainName.isNotBlank() && (
                (resolvedPricingType == PricingType.VARIANTS && parsedVariants.isNotEmpty()) ||
                    (resolvedPricingType != PricingType.VARIANTS && (sellingPriceText.toIntOrNull() ?: 0) > 0)
                )

            Spacer(Modifier.height(2.dp))
            AppPrimaryButton(
                text = strings.save,
                enabled = canSave,
                onClick = {
                    onSave(
                        existing?.item?.id,
                        photoPath,
                        mainName,
                        altNames,
                        shelfId,
                        favorite,
                        barcode,
                        resolvedPricingType,
                        sellingPriceText.toIntOrNull() ?: 1,
                        costText.toIntOrNull(),
                        if (resolvedPricingType == PricingType.LOOSE) "kg" else unitLabel,
                        parsedVariants,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )

            if (existing != null) {
                if (!confirmDelete) {
                    AppTonalPill(
                        text = strings.delete,
                        onClick = { confirmDelete = true },
                        containerColor = colors.dangerSoft,
                        contentColor = colors.danger,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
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
                                contentColor = colors.primaryInk,
                            )
                        }
                    }
                }
            }
        }
    }
}
