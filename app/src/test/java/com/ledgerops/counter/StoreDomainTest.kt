package com.ledgerops.counter

import com.ledgerops.counter.core.backdrop.catalog.components.GlassNavConfig
import com.ledgerops.counter.core.database.SaleLineSnapshot
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class StoreDomainTest {
    @Test
    fun looseWeightPriceCalculationIsAccurate() {
        val perKgRate = 140
        val p250 = (perKgRate * 0.25).roundToInt()
        val p500 = (perKgRate * 0.5).roundToInt()
        assertEquals(35, p250)
        assertEquals(70, p500)
        // Reverse calculation: ₹70 at ₹140/kg = ~500g
        val gramsFor70 = ((70.0 / perKgRate.toDouble()) * 1000.0).roundToInt()
        assertEquals(500, gramsFor70)
    }

    @Test
    fun saleLineSnapshotRoundTripSerialization() {
        val json = Json { ignoreUnknownKeys = true }
        val lines = listOf(
            SaleLineSnapshot(key = "oil-1_1l", itemId = "oil-1", label = "Health Guard Oil (1L)", unitPrice = 165, qty = 2, unitCost = 148),
            SaleLineSnapshot(key = "biscuit-1", itemId = "biscuit-1", label = "Butter Jeera Biscuits", unitPrice = 25, qty = 1, unitCost = 20),
        )
        val encoded = json.encodeToString(lines)
        val decoded = json.decodeFromString<List<SaleLineSnapshot>>(encoded)
        assertEquals(lines, decoded)
        assertEquals(355, decoded.sumOf { it.unitPrice * it.qty })
    }

    @Test
    fun liquidGlassDefaultsAreClearWithDispersionDisabled() {
        val defaults = GlassNavConfig()
        assertTrue(defaults.enabled)
        assertFalse(defaults.chromaticAberration)
        assertTrue(defaults.depthEffect)
        assertEquals(0.16f, defaults.surfaceOpacity)
        assertEquals(5.5f, defaults.blurRadiusDp)
        assertEquals(36f, defaults.lensHeightDp)
        assertEquals(40f, defaults.lensAmountDp)
    }
}
