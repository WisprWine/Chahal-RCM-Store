package com.chahal.rcmstore.ui.owner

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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.chahal.rcmstore.core.database.PricingType
import com.chahal.rcmstore.core.database.ShelfEntity
import com.chahal.rcmstore.core.designsystem.AppLanguage
import com.chahal.rcmstore.core.designsystem.SuryaIcon
import com.chahal.rcmstore.core.designsystem.SuryaIcons
import com.chahal.rcmstore.core.designsystem.SuryaPressScaleBox
import com.chahal.rcmstore.core.designsystem.SuryaPrimaryButton
import com.chahal.rcmstore.core.designsystem.SuryaSheetHeader
import com.chahal.rcmstore.core.designsystem.SuryaSheetOverlay
import com.chahal.rcmstore.core.designsystem.SuryaText
import com.chahal.rcmstore.core.designsystem.SuryaTextField
import com.chahal.rcmstore.core.designsystem.SuryaTheme
import com.chahal.rcmstore.core.designsystem.SuryaTonalPill
import com.chahal.rcmstore.ui.ActiveSheet
import java.io.File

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
    SuryaSheetOverlay(visible = sheet != null, onDismiss = onDismiss) {
        if (sheet == null) return@SuryaSheetOverlay
        val colors = SuryaTheme.colors
        val strings = SuryaTheme.strings
        val existing = sheet.existing

        var photoPath by remember(existing?.item?.id) { mutableStateOf(existing?.item?.photoPath ?: "") }
        var mainName by remember(existing?.item?.id) { mutableStateOf(existing?.item?.mainName ?: "") }
        var altNames by remember(existing?.item?.id) { mutableStateOf(existing?.item?.altNames ?: "") }
        var shelfId by remember(existing?.item?.id, shelves) {
            mutableStateOf(existing?.item?.shelfId ?: shelves.firstOrNull()?.id ?: "counter")
        }
        var favorite by remember(existing?.item?.id) { mutableStateOf(existing?.item?.favorite ?: false) }
        var barcode by remember(existing?.item?.id) { mutableStateOf(existing?.item?.barcode ?: "") }
        var pricingType by remember(existing?.item?.id) { mutableStateOf(existing?.item?.pricingType ?: PricingType.SINGLE) }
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

        SuryaSheetHeader(
            title = if (existing == null) strings.addProduct else strings.editProduct,
            closeLabel = strings.close,
            onClose = onDismiss,
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surfaceSubtle)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface),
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
                        SuryaIcon(imageVector = SuryaIcons.Camera, tint = colors.inkMuted, size = 28.dp)
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SuryaPrimaryButton(
                        text = strings.takePhoto,
                        icon = SuryaIcons.Camera,
                        onClick = onTakePhoto,
                        height = 42.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SuryaTonalPill(
                        text = strings.pickGallery,
                        onClick = onPickGallery,
                        containerColor = colors.surface,
                        contentColor = colors.ink,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            SuryaTextField(
                value = mainName,
                onValueChange = { mainName = it },
                placeholder = strings.photoMainName,
            )

            SuryaTextField(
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
                    SuryaPressScaleBox(
                        onClick = { shelfId = shelf.id },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (chosen) colors.primary else colors.surfaceSubtle)
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                    ) {
                        SuryaText(
                            text = label,
                            style = SuryaTheme.typography.label,
                            color = if (chosen) colors.primaryInk else colors.ink,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surfaceSubtle)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    PricingType.SINGLE to strings.pricingSingle,
                    PricingType.VARIANTS to strings.pricingVariants,
                    PricingType.LOOSE to strings.pricingLoose,
                ).forEach { (type, label) ->
                    val active = pricingType == type
                    SuryaPressScaleBox(
                        onClick = { pricingType = type },
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) colors.surface else androidx.compose.ui.graphics.Color.Transparent),
                    ) {
                        SuryaText(
                            text = label,
                            style = SuryaTheme.typography.label,
                            color = if (active) colors.primary else colors.inkMuted,
                            modifier = Modifier.align(Alignment.Center),
                            maxLines = 1,
                        )
                    }
                }
            }

            when (pricingType) {
                PricingType.SINGLE -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SuryaTextField(
                            value = sellingPriceText,
                            onValueChange = { sellingPriceText = it.filter { c -> c.isDigit() } },
                            placeholder = strings.photoSinglePrice,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        SuryaTextField(
                            value = unitLabel,
                            onValueChange = { unitLabel = it },
                            placeholder = "Unit (e.g. 1 kg)",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                PricingType.LOOSE -> {
                    SuryaTextField(
                        value = sellingPriceText,
                        onValueChange = { sellingPriceText = it.filter { c -> c.isDigit() } },
                        placeholder = strings.photoPerKgRate,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
                PricingType.VARIANTS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        variantRows.forEachIndexed { idx, (lbl, pr) ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SuryaTextField(
                                    value = lbl,
                                    onValueChange = { variantRows[idx] = it to pr },
                                    placeholder = strings.variantLabelHint,
                                    modifier = Modifier.weight(1.3f),
                                )
                                SuryaTextField(
                                    value = pr,
                                    onValueChange = { variantRows[idx] = lbl to it.filter { c -> c.isDigit() } },
                                    placeholder = strings.variantPriceHint,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        SuryaTonalPill(
                            text = strings.addVariantRow,
                            onClick = { variantRows.add("" to "") },
                        )
                    }
                }
            }

            SuryaTextField(
                value = costText,
                onValueChange = { costText = it.filter { c -> c.isDigit() } },
                placeholder = strings.photoCostOptional,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                SuryaTextField(
                    value = barcode,
                    onValueChange = { barcode = it },
                    placeholder = strings.photoBarcodeOptional,
                    modifier = Modifier.weight(1f),
                )
                SuryaTonalPill(
                    text = strings.scanBarcode,
                    icon = SuryaIcons.Barcode,
                    onClick = onScanBarcode,
                )
            }

            SuryaPressScaleBox(
                onClick = { favorite = !favorite },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (favorite) colors.primarySoft else colors.surfaceSubtle)
                    .border(
                        width = 1.dp,
                        color = if (favorite) colors.primary else colors.cardBorder,
                        shape = RoundedCornerShape(14.dp),
                    )
                    .padding(horizontal = 14.dp, vertical = 13.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SuryaText(text = strings.photoPinFavorite, style = SuryaTheme.typography.bodyBold)
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (favorite) colors.primary else colors.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (favorite) {
                            SuryaIcon(imageVector = SuryaIcons.Check, tint = colors.primaryInk, size = 15.dp)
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

            SuryaPrimaryButton(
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
                        pricingType,
                        sellingPriceText.toIntOrNull() ?: 1,
                        costText.toIntOrNull(),
                        unitLabel,
                        parsedVariants,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )

            if (existing != null) {
                if (!confirmDelete) {
                    SuryaTonalPill(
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
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.dangerSoft)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SuryaText(text = strings.confirmDeleteTitle, style = SuryaTheme.typography.bodyBold, color = colors.danger)
                        SuryaText(text = strings.confirmDeleteSub, style = SuryaTheme.typography.label, color = colors.ink)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SuryaTonalPill(
                                text = strings.cancel,
                                onClick = { confirmDelete = false },
                                containerColor = colors.surface,
                                contentColor = colors.ink,
                            )
                            SuryaTonalPill(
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
