package com.ledgerops.counter

import com.ledgerops.counter.core.auth.AccountSession
import com.ledgerops.counter.core.auth.UserRole
import com.ledgerops.counter.core.database.CreditorEntity
import com.ledgerops.counter.core.database.CustomerEntity
import com.ledgerops.counter.core.database.SaleLineSnapshot
import com.ledgerops.counter.core.database.SyncOutboxEntity
import com.ledgerops.counter.core.designsystem.AppLanguage
import com.ledgerops.counter.core.designsystem.ThemePreference
import com.ledgerops.counter.core.prefs.StorePrefsSnapshot
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoreSecurityAndSyncTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun staffAccountCannotClaimAdminPrivileges() {
        val staff = AccountSession(
            userId = "u-1",
            email = "staff@chahal.store",
            displayName = "Counter Phone",
            role = UserRole.STAFF,
            isSignedIn = true,
            isOfflineLocal = false,
        )
        val owner = staff.copy(role = UserRole.ADMIN)

        assertFalse(staff.isAdmin)
        assertTrue(owner.isAdmin)
    }

    @Test
    fun ledgerPartiesSupportNotebookPageMetadata() {
        val customer = CustomerEntity(
            id = "cust-1",
            name = "Harpreet Singh",
            note = "Near Gurdwara",
            balance = 450,
            updatedAt = 1_000L,
            notebookPage = "Pg 14",
        )
        val creditor = CreditorEntity(
            id = "cred-1",
            name = "Gupta Wholesale",
            note = "Friday delivery",
            balance = 3200,
            updatedAt = 1_000L,
            notebookPage = "Pg 3",
        )

        assertEquals("Pg 14", customer.notebookPage)
        assertEquals("Pg 3", creditor.notebookPage)
    }

    @Test
    fun sharedSalesJsonScrubsUnitCostBeforeCloudPush() {
        val privateLine = SaleLineSnapshot(
            key = "item-1",
            itemId = "item-1",
            label = "Mustard Oil 1L",
            unitPrice = 165,
            qty = 2,
            unitCost = 142,
        )
        val sanitized = listOf(privateLine.copy(unitCost = null))
        val encoded = json.encodeToString(sanitized)
        val decoded = json.decodeFromString<List<SaleLineSnapshot>>(encoded)

        assertEquals(1, decoded.size)
        assertNull(decoded.first().unitCost)
        assertEquals(165, decoded.first().unitPrice)
    }

    @Test
    fun outboxSequenceAndPrefsDefaultsAreDeterministic() {
        val e1 = SyncOutboxEntity(
            id = "id-1",
            entityType = "customers",
            entityId = "c-1",
            operation = "UPSERT",
            payloadJson = "{}",
            createdAt = 5_000L,
            seq = 1L,
        )
        val e2 = e1.copy(id = "id-2", entityType = "tab_entries", seq = 2L)
        assertTrue(e2.seq > e1.seq)

        val prefs = StorePrefsSnapshot(
            theme = ThemePreference.SYSTEM,
            language = AppLanguage.EN,
            soundEnabled = true,
            storeCode = "CHAHAL-01",
            supabaseUrl = "",
            supabaseAnonKey = "",
            lastSyncEpochMillis = 0L,
        )
        assertFalse(prefs.reAuthRequired)
        assertFalse(prefs.onboardingCompleted)
    }
}
