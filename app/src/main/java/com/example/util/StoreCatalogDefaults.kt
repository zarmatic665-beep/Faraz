package com.example.util

import com.example.data.model.ClothingCategory
import com.example.data.model.Coupon
import com.example.data.model.DiscountType
import com.example.data.model.Product
import com.example.data.model.StoreConfig

object StoreCatalogDefaults {

    val defaultStoreConfig = StoreConfig(
        id = "delivery",
        shopName = "Faraz Fashion",
        shopAddress = "Shop 14, Fashion Street, Main Market",
        shopPinCode = "400001",
        shopLat = 18.9388,
        shopLng = 72.8354,
        deliveryRadiusKm = 8.0,
        baseDeliveryFee = 49.0,
        freeDeliveryMinOrder = 999.0,
        estimatedDeliveryTime = "40 - 55 mins",
        serviceablePinCodes = listOf(
            "400001", "400002", "400003", "400004", "400005", "400008", "400011"
        ),
        upiId = "farazfashion@upi"
    )

    val starterCoupons = listOf(
        Coupon(
            id = "FARAZ10",
            code = "FARAZ10",
            description = "Flat 10% off on local boutique orders above ₹799",
            discountType = DiscountType.PERCENT.name,
            discountValue = 10.0,
            minOrderAmount = 799.0,
            active = true
        ),
        Coupon(
            id = "WELCOME200",
            code = "WELCOME200",
            description = "Flat ₹200 off on orders above ₹1,499",
            discountType = DiscountType.FLAT.name,
            discountValue = 200.0,
            minOrderAmount = 1499.0,
            active = true
        )
    )

    val starterProducts = listOf(
        Product(
            id = "ff_men_01",
            name = "Merino Knit Polo & Tailored Set",
            description = "Fine-gauge breathable merino knit polo paired with pleated charcoal drape trousers. Crafted for crisp everyday tailoring.",
            category = ClothingCategory.MEN.name,
            subCategory = "Polos & Trousers",
            price = 2199.0,
            originalPrice = 2999.0,
            sizes = listOf("S", "M", "L", "XL", "XXL"),
            colors = listOf("Obsidian Black", "Charcoal", "Ivory"),
            stock = 18,
            imageUrl = "drawable://img_cat_men",
            featured = true,
            active = true
        ),
        Product(
            id = "ff_men_02",
            name = "Sovereign Linen Mandarin Shirt",
            description = "Pure Belgian-blend woven linen shirt with concealed placket and relaxed modern silhouette.",
            category = ClothingCategory.MEN.name,
            subCategory = "Shirts",
            price = 1499.0,
            originalPrice = 1999.0,
            sizes = listOf("S", "M", "L", "XL"),
            colors = listOf("Ivory", "Obsidian Black", "Sand Camel"),
            stock = 24,
            imageUrl = "drawable://img_cat_men",
            featured = true,
            active = true
        ),
        Product(
            id = "ff_men_03",
            name = "Structured Atelier Wool Blazer",
            description = "Single-breasted structured blazer with satin lining, notch lapels, and horn buttons.",
            category = ClothingCategory.MEN.name,
            subCategory = "Blazers",
            price = 4499.0,
            originalPrice = 5999.0,
            sizes = listOf("M", "L", "XL", "XXL"),
            colors = listOf("Obsidian Black", "Midnight Navy"),
            stock = 9,
            imageUrl = "drawable://img_hero_editorial",
            featured = true,
            active = true
        ),
        Product(
            id = "ff_men_04",
            name = "Pleated Stretch Chino Trousers",
            description = "Tapered comfort-stretch cotton twill chinos designed for sharp office-to-evening versatility.",
            category = ClothingCategory.MEN.name,
            subCategory = "Trousers",
            price = 1699.0,
            originalPrice = 2299.0,
            sizes = listOf("S", "M", "L", "XL", "XXL"),
            colors = listOf("Charcoal", "Sand Camel", "Obsidian Black"),
            stock = 30,
            imageUrl = "drawable://img_cat_men",
            featured = false,
            active = true
        ),
        Product(
            id = "ff_women_01",
            name = "Ivory Draped Silk Midi Dress",
            description = "Fluid cowl-neck satin midi dress finished with a sculptural champagne-gold waist clasp.",
            category = ClothingCategory.WOMEN.name,
            subCategory = "Dresses",
            price = 3299.0,
            originalPrice = 4499.0,
            sizes = listOf("S", "M", "L", "XL"),
            colors = listOf("Ivory", "Champagne", "Obsidian Black"),
            stock = 14,
            imageUrl = "drawable://img_cat_women",
            featured = true,
            active = true
        ),
        Product(
            id = "ff_women_02",
            name = "Belted Camel Atelier Trench",
            description = "Double-faced wool-blend trench coat with self-tie waist belt and storm-flap tailoring.",
            category = ClothingCategory.WOMEN.name,
            subCategory = "Outerwear",
            price = 4299.0,
            originalPrice = 5499.0,
            sizes = listOf("S", "M", "L", "XL"),
            colors = listOf("Sand Camel", "Obsidian Black"),
            stock = 11,
            imageUrl = "drawable://img_hero_editorial",
            featured = true,
            active = true
        ),
        Product(
            id = "ff_women_03",
            name = "Cowl Neck Ivory Silk Blouse",
            description = "Soft-drape mulberry blend blouse with French cuffs, designed for effortless evening layering.",
            category = ClothingCategory.WOMEN.name,
            subCategory = "Tops",
            price = 1899.0,
            originalPrice = 2499.0,
            sizes = listOf("S", "M", "L", "XL", "XXL"),
            colors = listOf("Ivory", "Champagne", "Rosewood"),
            stock = 22,
            imageUrl = "drawable://img_hero_editorial",
            featured = false,
            active = true
        ),
        Product(
            id = "ff_women_04",
            name = "Tailored Noir Co-ord Set",
            description = "Two-piece minimalist tunic and wide-leg palazzo tailored in wrinkle-resistant crepe.",
            category = ClothingCategory.WOMEN.name,
            subCategory = "Co-ords",
            price = 2799.0,
            originalPrice = 3499.0,
            sizes = listOf("S", "M", "L", "XL"),
            colors = listOf("Obsidian Black", "Emerald", "Ivory"),
            stock = 16,
            imageUrl = "drawable://img_cat_women",
            featured = false,
            active = true
        ),
        Product(
            id = "ff_kids_01",
            name = "Organic Cream Knit Cardigan Set",
            description = "Ultra-soft combed cotton cable cardigan with wooden buttons, paired with soft tee and cuffed denim.",
            category = ClothingCategory.KIDS.name,
            subCategory = "Sets",
            price = 1299.0,
            originalPrice = 1699.0,
            sizes = listOf("S", "M", "L"),
            colors = listOf("Ivory", "Sand Camel"),
            stock = 25,
            imageUrl = "drawable://img_cat_kids",
            featured = true,
            active = true
        ),
        Product(
            id = "ff_kids_02",
            name = "Junior Heritage Denim Jeans",
            description = "Cuffed stretch organic denim with adjustable comfort waistband for active all-day play.",
            category = ClothingCategory.KIDS.name,
            subCategory = "Denim",
            price = 899.0,
            originalPrice = 1199.0,
            sizes = listOf("S", "M", "L", "XL"),
            colors = listOf("Midnight Navy", "Charcoal"),
            stock = 28,
            imageUrl = "drawable://img_cat_kids",
            featured = false,
            active = true
        ),
        Product(
            id = "ff_kids_03",
            name = "Junior Festivity Linen Kurta",
            description = "Breathable festive cotton-linen kurta with soft mandarin collar and contrast piping.",
            category = ClothingCategory.KIDS.name,
            subCategory = "Ethnic",
            price = 999.0,
            originalPrice = 1399.0,
            sizes = listOf("S", "M", "L"),
            colors = listOf("Ivory", "Champagne", "Midnight Navy"),
            stock = 20,
            imageUrl = "drawable://img_cat_kids",
            featured = true,
            active = true
        ),
        Product(
            id = "ff_kids_04",
            name = "Pure Cotton Everyday Tee Trio",
            description = "Combed 100% organic cotton breathable crew-neck tees in signature monochrome tones.",
            category = ClothingCategory.KIDS.name,
            subCategory = "T-Shirts",
            price = 799.0,
            originalPrice = 1099.0,
            sizes = listOf("S", "M", "L", "XL"),
            colors = listOf("Ivory", "Obsidian Black", "Charcoal"),
            stock = 35,
            imageUrl = "drawable://img_cat_kids",
            featured = false,
            active = true
        )
    )
}
