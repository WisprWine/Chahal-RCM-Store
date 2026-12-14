package com.ledgerops.counter.core.database

import android.content.Context
import com.ledgerops.counter.BuildConfig
import com.ledgerops.counter.core.media.PhotoStorage
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

object DevSeedData {
    suspend fun ensureSeeded(
        context: Context,
        db: StoreDatabase,
        photoStorage: PhotoStorage,
    ) {
        val now = System.currentTimeMillis()
        if (db.shelfDao().count() == 0) {
            db.shelfDao().upsertAll(
                listOf(
                    ShelfEntity("counter", "Counter", "ਕਾਊਂਟਰ", 0, now),
                    ShelfEntity("oil", "Oil & Atta", "ਤੇਲ ਤੇ ਆਟਾ", 1, now),
                    ShelfEntity("snacks", "Tea & Snacks", "ਚਾਹ ਤੇ ਸਨੈਕਸ", 2, now),
                    ShelfEntity("home", "Home & Bath", "ਘਰੇਲੂ ਤੇ ਸਾਬਣ", 3, now),
                ),
            )
        }

        if (!BuildConfig.IS_DEV || db.itemDao().count() > 0) return
        populateMockPack(db, photoStorage)
    }

    /** Seeds a rich multi-category store dataset (works in both Dev & Prod on demand). */
    suspend fun populateMockPack(
        db: StoreDatabase,
        photoStorage: PhotoStorage,
    ) {
        val now = System.currentTimeMillis()
        db.shelfDao().upsertAll(
            listOf(
                ShelfEntity("counter", "Counter", "ਕਾਊਂਟਰ", 0, now),
                ShelfEntity("oil", "Oil & Atta", "ਤੇਲ ਤੇ ਆਟਾ", 1, now),
                ShelfEntity("grains", "Grains & Dal", "ਦਾਲਾਂ ਤੇ ਚੌਲ", 2, now),
                ShelfEntity("snacks", "Tea & Snacks", "ਚਾਹ ਤੇ ਸਨੈਕਸ", 3, now),
                ShelfEntity("home", "Home & Bath", "ਘਰੇਲੂ ਤੇ ਸਾਬਣ", 4, now),
                ShelfEntity("drinks", "Cold Drinks", "ਠੰਡੇ ਪੀਣ", 5, now),
            ),
        )

        val oilPhoto = photoStorage.copyAssetSeed("seed/cooking-oil.webp", "seed_oil.webp")
        val teaPhoto = photoStorage.copyAssetSeed("seed/assam-tea.webp", "seed_tea.webp")
        val attaPhoto = photoStorage.copyAssetSeed("seed/chakki-atta.webp", "seed_atta.webp")
        val dalPhoto = photoStorage.copyAssetSeed("seed/toor-dal.webp", "seed_dal.webp")
        val biscuitPhoto = photoStorage.copyAssetSeed("seed/jeera-biscuits.webp", "seed_biscuit.webp")
        val bhujiaPhoto = photoStorage.copyAssetSeed("seed/aloo-bhujia.webp", "seed_bhujia.webp")
        val detergentPhoto = photoStorage.copyAssetSeed("seed/detergent-pack.webp", "seed_detergent.webp")
        val soapPhoto = photoStorage.copyAssetSeed("seed/neem-soap.webp", "seed_soap.webp")

        val items = listOf(
            ItemEntity("oil-1", oilPhoto, "Health Guard Oil", "tel, oil, rice bran, cooking oil, sarson, ਤੇਲ", "oil", true, "8901234500011", PricingType.VARIANTS, 165, 148, "1 Litre", true, now),
            ItemEntity("tea-1", teaPhoto, "Assam Masala Tea", "chai, patti, tea, chaha, ਚਾਹ, ਪੱਤੀ", "counter", true, "8901234500028", PricingType.VARIANTS, 110, 92, "250 g", true, now - 10),
            ItemEntity("atta-1", attaPhoto, "Chakki Fresh Atta", "atta, flour, wheat, kanak, ਆਟਾ, ਕਣਕ", "oil", true, null, PricingType.SINGLE, 210, 185, "5 kg Bag", true, now - 20),
            ItemEntity("dal-1", dalPhoto, "Toor Dal (Loose)", "dal, arhar, daal, peeli dal, ਦਾਲ", "grains", false, null, PricingType.LOOSE, 140, 118, "kg", true, now - 30),
            ItemEntity("rice-1", attaPhoto, "Basmati Tukda Rice", "chawal, rice, basmati, ਚੌਲ", "grains", true, null, PricingType.LOOSE, 95, 78, "kg", true, now - 35),
            ItemEntity("sugar-1", attaPhoto, "Desi Khand / Sugar", "chini, sugar, khand, ਖੰਡ", "grains", false, null, PricingType.LOOSE, 48, 41, "kg", true, now - 38),
            ItemEntity("biscuit-1", biscuitPhoto, "Butter Jeera Biscuits", "biscuit, jeera, biskut, ਬਿਸਕੁਟ", "snacks", true, null, PricingType.SINGLE, 25, 20, "Family Pack", true, now - 40),
            ItemEntity("bhujia-1", bhujiaPhoto, "Aloo Bhujia Namkeen", "bhujia, namkeen, snack, sev, ਭੁਜੀਆ", "snacks", false, null, PricingType.VARIANTS, 45, 36, "200 g", true, now - 50),
            ItemEntity("detergent-1", detergentPhoto, "Fresh Wash Detergent", "surf, washing powder, detergent, ਸਰਫ਼", "home", false, null, PricingType.SINGLE, 95, 78, "1 kg Pack", true, now - 60),
            ItemEntity("soap-1", soapPhoto, "Neem Sandal Soap", "soap, sabun, neem, bath, ਸਾਬਣ", "home", false, null, PricingType.VARIANTS, 38, 30, "100 g Bar", true, now - 70),
            ItemEntity("ghee-1", oilPhoto, "Pure Cow Desi Ghee", "ghee, butter, desi gheo, ਘਿਓ", "oil", true, null, PricingType.VARIANTS, 340, 298, "500 ml", true, now - 80),
            ItemEntity("masala-1", teaPhoto, "Whole Garam Masala", "masala, spices, ਮਸਾਲਾ", "counter", false, null, PricingType.SINGLE, 60, 44, "100 g Box", true, now - 90),
            ItemEntity("chana-1", dalPhoto, "Kabuli Chana (Loose)", "chole, chana, white gram, ਛੋਲੇ", "grains", false, null, PricingType.LOOSE, 130, 108, "kg", true, now - 95),
            ItemEntity("soda-1", bhujiaPhoto, "Lemon Masala Soda", "drink, nimbu, cold drink, soda", "drinks", true, null, PricingType.VARIANTS, 20, 15, "250 ml", true, now - 100),
        )
        db.itemDao().upsertItems(items)

        db.itemDao().upsertVariants(
            listOf(
                ItemVariantEntity("oil-500", "oil-1", "500 ml Pouch", 85, 76, null, 0, now),
                ItemVariantEntity("oil-1l", "oil-1", "1 Litre Pack", 165, 148, null, 1, now),
                ItemVariantEntity("oil-5l", "oil-1", "5 Litre Jar", 810, 740, null, 2, now),
                ItemVariantEntity("tea-100", "tea-1", "100g Pack", 45, 38, null, 0, now),
                ItemVariantEntity("tea-250", "tea-1", "250g Pack", 110, 92, null, 1, now),
                ItemVariantEntity("tea-500", "tea-1", "500g Family", 215, 182, null, 2, now),
                ItemVariantEntity("bhujia-s", "bhujia-1", "Small ₹10 Pack", 10, 8, null, 0, now),
                ItemVariantEntity("bhujia-m", "bhujia-1", "200g Pack", 45, 36, null, 1, now),
                ItemVariantEntity("bhujia-l", "bhujia-1", "500g Party", 105, 86, null, 2, now),
                ItemVariantEntity("soap-1b", "soap-1", "Single Bar", 38, 30, null, 0, now),
                ItemVariantEntity("soap-4b", "soap-1", "4-Bar Bundle", 142, 114, null, 1, now),
                ItemVariantEntity("ghee-200", "ghee-1", "200 ml", 145, 126, null, 0, now),
                ItemVariantEntity("ghee-500", "ghee-1", "500 ml", 340, 298, null, 1, now),
                ItemVariantEntity("ghee-1l", "ghee-1", "1 Litre Tin", 660, 580, null, 2, now),
                ItemVariantEntity("soda-s", "soda-1", "250 ml Bottle", 20, 15, null, 0, now),
                ItemVariantEntity("soda-l", "soda-1", "750 ml Bottle", 45, 34, null, 1, now),
                ItemVariantEntity("soda-2l", "soda-1", "2 Litre Party", 95, 72, null, 2, now),
            ),
        )

        db.toBuyDao().upsertAll(
            listOf(
                ToBuyEntity("tb-1", oilPhoto, "Health Guard 1L, only 2 left on shelf", "Low Stock", "Mom", false, now, now),
                ToBuyEntity("tb-2", biscuitPhoto, "Customer asked for ₹10 Jeera packs (1 carton)", "Customer Asked", "Dad", false, now - 5000, now - 5000),
                ToBuyEntity("tb-3", detergentPhoto, "1kg Detergent Blue pouch, finish today", "Urgent", "Mom", false, now - 10000, now - 10000),
                ToBuyEntity("tb-4", teaPhoto, "Assam 250g packs (2 dozen)", "Low Stock", "Counter", false, now - 18000, now - 18000),
                ToBuyEntity("tb-5", attaPhoto, "Chakki 5kg bags delivered morning", "Low Stock", "Dad", true, now - 85000, now - 25000),
            ),
        )

        db.stockReturnDao().upsertAll(
            listOf(
                StockReturnEntity("sr-1", bhujiaPhoto, "2 torn pouches from Tuesday delivery", "Main Depot", "Damaged", 90, false, now, now),
                StockReturnEntity("sr-2", soapPhoto, "Old batch box (6 bars) for exchange", "Ludhiana Distributor", "Expired", 228, false, now - 8000, now - 8000),
                StockReturnEntity("sr-3", oilPhoto, "Leaking 500ml pouch sealed bag", "Main Depot", "Damaged", 85, true, now - 90000, now - 30000),
            ),
        )

        db.ledgerDao().upsertCreditors(
            listOf(
                CreditorEntity("sup-1", "Main Depot", "Last bill #408 (Tuesday)", 6400, now, notebookPage = "Pg 3"),
                CreditorEntity("sup-2", "Gill Flour & Grains", "Atta + Toor Dal sack", 3250, now - 1000, notebookPage = "Pg 8"),
                CreditorEntity("sup-3", "Ludhiana Beverage Co.", "Cold drink crates", 1850, now - 2000, notebookPage = "Pg 12"),
            ),
        )

        db.ledgerDao().upsertCustomers(
            listOf(
                CustomerEntity("cust-1", "Harpreet Singh", "Street 4, near Gurdwara", 460, now, notebookPage = "Pg 14"),
                CustomerEntity("cust-2", "Gurmeet Kaur", "Monthly ration family", 1240, now - 1000, notebookPage = "Pg 22"),
                CustomerEntity("cust-3", "Balwinder Ji", "Dairy shop next door", 185, now - 2000, notebookPage = "Pg 7"),
                CustomerEntity("cust-4", "Sukhdev Tractor", "Village road workshop", 720, now - 3000, notebookPage = "Pg 31"),
            ),
        )

        val heldLines = listOf(
            SaleLineSnapshot("oil-1_oil-1l", "oil-1", "Health Guard Oil (1 Litre Pack)", 165, 2, 148),
            SaleLineSnapshot("dal-1_500g", "dal-1", "Toor Dal (Loose) (500 g)", 70, 1, 59),
            SaleLineSnapshot("biscuit-1", "biscuit-1", "Butter Jeera Biscuits", 25, 2, 20),
        )
        db.saleDao().insertHeldBasket(
            HeldBasketEntity(
                id = "held-mock-1",
                createdAt = now - 420_000,
                linesJson = Json.encodeToString(heldLines),
                totalAmount = heldLines.sumOf { it.unitPrice * it.qty },
                itemCount = heldLines.sumOf { it.qty },
            ),
        )

        val sale1Lines = listOf(
            SaleLineSnapshot("atta-1", "atta-1", "Chakki Fresh Atta", 210, 1, 185),
            SaleLineSnapshot("tea-1_tea-250", "tea-1", "Assam Masala Tea (250g Pack)", 110, 1, 92),
        )
        val sale2Lines = listOf(
            SaleLineSnapshot("oil-1_oil-1l", "oil-1", "Health Guard Oil (1 Litre Pack)", 165, 2, 148),
            SaleLineSnapshot("soap-1_soap-4b", "soap-1", "Neem Sandal Soap (4-Bar Bundle)", 142, 1, 114),
        )
        val sale3Lines = listOf(
            SaleLineSnapshot("ghee-1_ghee-500", "ghee-1", "Pure Cow Desi Ghee (500 ml)", 340, 1, 298),
            SaleLineSnapshot("sugar-1_2000g", "sugar-1", "Desi Khand / Sugar (2 kg)", 96, 1, 82),
        )
        db.saleDao().insertSale(SaleEntity("sale-m1", now - 900_000, "Counter", Json.encodeToString(sale1Lines), "Chakki Fresh Atta + Assam Masala Tea", 320, 277, PaymentMethod.CASH, 500, 180, null))
        db.saleDao().insertSale(SaleEntity("sale-m2", now - 2_400_000, "Counter", Json.encodeToString(sale2Lines), "2× Health Guard Oil + Neem Soap 4-Bar", 472, 410, PaymentMethod.UPI, 472, 0, null))
        db.saleDao().insertSale(SaleEntity("sale-m3", now - 4_800_000, "Counter", Json.encodeToString(sale3Lines), "Pure Cow Desi Ghee + Sugar 2kg", 436, 380, PaymentMethod.TAB, 0, 0, "cust-1"))
    }
}
