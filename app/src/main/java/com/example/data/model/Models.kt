package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ClothingCategory(val label: String) {
    MEN("Men"),
    WOMEN("Women"),
    KIDS("Kids");

    companion object {
        fun fromRaw(raw: String?): ClothingCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEN
    }
}

enum class OrderStatus(val label: String, val stepIndex: Int) {
    PLACED("Order Placed", 0),
    ACCEPTED("Accepted by Store", 1),
    PACKED("Packed & Ready", 2),
    OUT_FOR_DELIVERY("Out for Delivery", 3),
    DELIVERED("Delivered", 4),
    REJECTED("Rejected", -1),
    CANCELLED("Cancelled", -1);

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PLACED
    }
}

enum class PaymentMethod(val label: String) {
    COD("Cash on Delivery"),
    ONLINE_UPI("Online Payment (UPI)");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COD
    }
}

enum class PaymentStatus(val label: String) {
    PENDING_COD("Pay on Delivery"),
    PAYMENT_SUBMITTED("UPI Ref Submitted"),
    PAID("Paid"),
    FAILED("Payment Failed"),
    REFUNDED("Refunded");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING_COD
    }
}

enum class DiscountType(val label: String) {
    PERCENT("Percentage (%)"),
    FLAT("Flat Amount (₹)");

    companion object {
        fun fromRaw(raw: String?): DiscountType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PERCENT
    }
}

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = ClothingCategory.MEN.name,
    val subCategory: String = "Apparel",
    val price: Double = 0.0,
    val originalPrice: Double = 0.0,
    val sizes: List<String> = listOf("S", "M", "L", "XL"),
    val colors: List<String> = listOf("Obsidian Black", "Ivory"),
    val stock: Long = 0L,
    val imageUrl: String = "",
    val featured: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun discountPercent(): Int {
        if (originalPrice <= price || originalPrice <= 0.0) return 0
        return (((originalPrice - price) / originalPrice) * 100.0).toInt().coerceIn(0, 95)
    }

    fun toCreateMap(): Map<String, Any> = mapOf(
        "name" to name.trim(),
        "description" to description.trim(),
        "category" to ClothingCategory.fromRaw(category).name,
        "subCategory" to subCategory.trim().ifBlank { "Apparel" },
        "price" to price,
        "originalPrice" to maxOf(originalPrice, price),
        "sizes" to sizes.ifEmpty { listOf("M", "L") }.take(5),
        "colors" to colors.ifEmpty { listOf("Obsidian Black") }.take(8),
        "stock" to stock.coerceAtLeast(0L),
        "imageUrl" to imageUrl,
        "featured" to featured,
        "active" to active,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.trim(),
        "description" to description.trim(),
        "category" to ClothingCategory.fromRaw(category).name,
        "subCategory" to subCategory.trim().ifBlank { "Apparel" },
        "price" to price,
        "originalPrice" to maxOf(originalPrice, price),
        "sizes" to sizes.ifEmpty { listOf("M", "L") }.take(5),
        "colors" to colors.ifEmpty { listOf("Obsidian Black") }.take(8),
        "stock" to stock.coerceAtLeast(0L),
        "imageUrl" to imageUrl,
        "featured" to featured,
        "active" to active,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class StoreConfig(
    @DocumentId val id: String = "delivery",
    val shopName: String = "Faraz Fashion",
    val shopAddress: String = "Shop 14, Fashion Street, Main Market",
    val shopPinCode: String = "400001",
    val shopLat: Double = 18.9388,
    val shopLng: Double = 72.8354,
    val deliveryRadiusKm: Double = 8.0,
    val baseDeliveryFee: Double = 49.0,
    val freeDeliveryMinOrder: Double = 999.0,
    val estimatedDeliveryTime: String = "40 - 55 mins",
    val serviceablePinCodes: List<String> = listOf(
        "400001", "400002", "400003", "400004", "400005", "400008", "400011"
    ),
    val upiId: String = "farazfashion@upi",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toWriteMap(): Map<String, Any> = mapOf(
        "shopName" to shopName.trim(),
        "shopAddress" to shopAddress.trim(),
        "shopPinCode" to shopPinCode.trim(),
        "shopLat" to shopLat,
        "shopLng" to shopLng,
        "deliveryRadiusKm" to deliveryRadiusKm.coerceIn(1.0, 25.0),
        "baseDeliveryFee" to baseDeliveryFee.coerceAtLeast(0.0),
        "freeDeliveryMinOrder" to freeDeliveryMinOrder.coerceAtLeast(0.0),
        "estimatedDeliveryTime" to estimatedDeliveryTime.trim(),
        "serviceablePinCodes" to serviceablePinCodes.map { it.trim() }.filter { it.isNotEmpty() }.take(100),
        "upiId" to upiId.trim(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Coupon(
    @DocumentId val id: String = "",
    val code: String = "",
    val description: String = "",
    val discountType: String = DiscountType.PERCENT.name,
    val discountValue: Double = 10.0,
    val minOrderAmount: Double = 499.0,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun calculateDiscount(subtotal: Double): Double {
        if (!active || subtotal < minOrderAmount) return 0.0
        return when (DiscountType.fromRaw(discountType)) {
            DiscountType.PERCENT -> ((subtotal * discountValue) / 100.0).coerceAtMost(subtotal)
            DiscountType.FLAT -> discountValue.coerceAtMost(subtotal)
        }
    }

    fun toCreateMap(): Map<String, Any> = mapOf(
        "code" to code.trim().uppercase(),
        "description" to description.trim(),
        "discountType" to DiscountType.fromRaw(discountType).name,
        "discountValue" to discountValue,
        "minOrderAmount" to minOrderAmount,
        "active" to active,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "code" to code.trim().uppercase(),
        "description" to description.trim(),
        "discountType" to DiscountType.fromRaw(discountType).name,
        "discountValue" to discountValue,
        "minOrderAmount" to minOrderAmount,
        "active" to active,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val addressLine: String = "",
    val landmark: String = "",
    val pinCode: String = "",
    val lat: Double? = null,
    val lng: Double? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WishlistItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productName: String = "",
    val price: Double = 0.0,
    val imageUrl: String = "",
    val category: String = ClothingCategory.MEN.name,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productName: String = "",
    val price: Double = 0.0,
    val imageUrl: String = "",
    val selectedSize: String = "M",
    val selectedColor: String = "Obsidian Black",
    val quantity: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val productId: String = "",
    val productName: String = "",
    val size: String = "M",
    val color: String = "Obsidian Black",
    val quantity: Long = 1L,
    val unitPrice: Double = 0.0,
    val imageUrl: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "productName" to productName,
        "size" to size,
        "color" to color,
        "quantity" to quantity,
        "unitPrice" to unitPrice,
        "imageUrl" to imageUrl
    )
}

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val pinCode: String = "",
    val distanceKm: Double = 0.0,
    val items: List<OrderLineItem> = emptyList(),
    val subtotal: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val discountAmount: Double = 0.0,
    val couponCode: String? = null,
    val totalAmount: Double = 0.0,
    val paymentMethod: String = PaymentMethod.COD.name,
    val paymentStatus: String = PaymentStatus.PENDING_COD.name,
    val paymentReference: String? = null,
    val status: String = OrderStatus.PLACED.name,
    val rejectionReason: String? = null,
    val estimatedDelivery: String = "45 mins",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminUser(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val addedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
