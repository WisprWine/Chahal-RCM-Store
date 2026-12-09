package com.chahal.rcmstore.core.database

import android.content.Context
import com.chahal.rcmstore.BuildConfig
import com.chahal.rcmstore.core.media.PhotoStorage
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

        val oilPhoto = photoStorage.copyAssetSeed("seed/cooking-oil.webp", "seed_oil.webp")
        val teaPhoto = photoStorage.copyAssetSeed("seed/assam-tea.webp", "seed_tea.webp")
        val attaPhoto = photoStorage.copyAssetSeed("seed/chakki-atta.webp", "seed_atta.webp")
        val dalPhoto = photoStorage.copyAssetSeed("seed/toor-dal.webp", "seed_dal.webp")
        val biscuitPhoto = photoStorage.copyAssetSeed("seed/jeera-biscuits.webp", "seed_biscuit.webp")
        val bhujiaPhoto = photoStorage.copyAssetSeed("seed/aloo-bhujia.webp", "seed_bhujia.webp")
        val detergentPhoto = photoStorage.copyAssetSeed("seed/detergent-pack.webp", "seed_detergent.webp")
        val soapPhoto = photoStorage.copyAssetSeed("seed/neem-soap.webp", "seed_soap.webp")

        val items = listOf(
            ItemEntity(
                id = "oil-1",
                photoPath = oilPhoto,
                mainName = "Health Guard Oil",
                altNames = "tel, oil, rice bran, cooking oil, sarson, ਤੇਲ",
                shelfId = "oil",
                favorite = true,
                barcode = "8901234500011",
                pricingType = PricingType.VARIANTS,
                sellingPrice = 165,
                wholesaleCost = 148,
                unitLabel = "1 Litre",
                updatedAt = now,
            ),
            ItemEntity(
                id = "tea-1",
                photoPath = teaPhoto,
                mainName = "Assam Masala Tea",
                altNames = "chai, patti, tea, chaha, ਚਾਹ, ਪੱਤੀ",
                shelfId = "counter",
                favorite = true,
                barcode = "8901234500028",
                pricingType = PricingType.VARIANTS,
                sellingPrice = 110,
                wholesaleCost = 92,
                unitLabel = "250 g",
                updatedAt = now - 10,
            ),
            ItemEntity(
                id = "atta-1",
                photoPath = attaPhoto,
                mainName = "Chakki Fresh Atta",
                altNames = "atta, flour, wheat, kanak, ਆਟਾ, ਕਣਕ",
                shelfId = "oil",
                favorite = true,
                pricingType = PricingType.SINGLE,
                sellingPrice = 210,
                wholesaleCost = 185,
                unitLabel = "5 kg Bag",
                updatedAt = now - 20,
            ),
            ItemEntity(
                id = "dal-1",
                photoPath = dalPhoto,
                mainName = "Toor Dal (Loose)",
                altNames = "dal, arhar, daal, peeli dal, ਦਾਲ",
                shelfId = "oil",
                favorite = false,
                pricingType = PricingType.LOOSE,
                sellingPrice = 140,
                wholesaleCost = 118,
                unitLabel = "per kg",
                updatedAt = now - 30,
            ),
            ItemEntity(
                id = "biscuit-1",
                photoPath = biscuitPhoto,
                mainName = "Butter Jeera Biscuits",
                altNames = "biscuit, jeera, biskut, ਬਿਸਕੁਟ",
                shelfId = "snacks",
                favorite = true,
                pricingType = PricingType.SINGLE,
                sellingPrice = 25,
                wholesaleCost = 20,
                unitLabel = "Family Pack",
                updatedAt = now - 40,
            ),
            ItemEntity(
                id = "bhujia-1",
                photoPath = bhujiaPhoto,
                mainName = "Aloo Bhujia Namkeen",
                altNames = "bhujia, namkeen, snack, sev, ਭੁਜੀਆ",
                shelfId = "snacks",
                favorite = false,
                pricingType = PricingType.VARIANTS,
                sellingPrice = 45,
                wholesaleCost = 36,
                unitLabel = "200 g",
                updatedAt = now - 50,
            ),
            ItemEntity(
                id = "detergent-1",
                photoPath = detergentPhoto,
                mainName = "Fresh Wash Detergent",
                altNames = "surf, washing powder, detergent, ਸਰਫ਼",
                shelfId = "home",
                favorite = false,
                pricingType = PricingType.SINGLE,
                sellingPrice = 95,
                wholesaleCost = 78,
                unitLabel = "1 kg Pack",
                updatedAt = now - 60,
            ),
            ItemEntity(
                id = "soap-1",
                photoPath = soapPhoto,
                mainName = "Neem Sandal Soap",
                altNames = "soap, sabun, neem, bath, ਸਾਬਣ",
                shelfId = "home",
                favorite = false,
                pricingType = PricingType.SINGLE,
                sellingPrice = 38,
                wholesaleCost = 30,
                unitLabel = "100 g Bar",
                updatedAt = now - 70,
            ),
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
            ),
        )

        db.toBuyDao().upsertAll(
            listOf(
                ToBuyEntity(UUID.randomUUID().toString(), oilPhoto, "Health Guard 1L, only 2 left on shelf", "Low Stock", "Mom", false, now, now),
                ToBuyEntity(UUID.randomUUID().toString(), biscuitPhoto, "Customer asked for ₹10 Jeera packs (1 carton)", "Customer Asked", "Dad", false, now - 5000, now - 5000),
                ToBuyEntity(UUID.randomUUID().toString(), detergentPhoto, "1kg Detergent Blue pouch, finish today", "Urgent", "Mom", false, now - 10000, now - 10000),
            ),
        )

        db.stockReturnDao().upsertAll(
            listOf(
                StockReturnEntity(UUID.randomUUID().toString(), bhujiaPhoto, "2 torn pouches from Tuesday delivery", "RCM Main Depot", "Damaged", 90, false, now, now),
                StockReturnEntity(UUID.randomUUID().toString(), soapPhoto, "Old batch box (6 bars) for exchange", "Ludhiana Distributor", "Expired", 228, false, now - 8000, now - 8000),
            ),
        )

        db.ledgerDao().upsertCreditors(
            listOf(
                CreditorEntity("sup-1", "RCM Main Depot", "Last bill #408 (Tuesday)", 6400, now),
                CreditorEntity("sup-2", "Gill Flour & Grains", "Atta + Toor Dal sack", 3250, now - 1000),
            ),
        )

        db.ledgerDao().upsertCustomers(
            listOf(
                CustomerEntity("cust-1", "Harpreet Singh", "Street 4, near Gurdwara", 460, now),
                CustomerEntity("cust-2", "Gurmeet Kaur", "Monthly ration family", 1240, now - 1000),
                CustomerEntity("cust-3", "Balwinder Ji", "Dairy shop next door", 185, now - 2000),
            ),
        )
    }
}
