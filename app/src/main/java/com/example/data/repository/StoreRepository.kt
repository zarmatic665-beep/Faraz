package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CartItem
import com.example.data.model.ClothingCategory
import com.example.data.model.Coupon
import com.example.data.model.Order
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.StoreConfig
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
import com.example.util.StoreCatalogDefaults
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val OWNER_ADMIN_EMAIL = "faraazkhan7755@gmail.com"

class StoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before continuing.")
    }

    private fun handleStreamError(error: Throwable, uid: String, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    fun isBootstrappedOwner(user: FirebaseUser?): Boolean {
        if (user == null) return false
        return user.isEmailVerified && user.email?.equals(OWNER_ADMIN_EMAIL, ignoreCase = true) == true
    }

    suspend fun checkIsAdmin(user: FirebaseUser?): Boolean {
        if (user == null) return false
        if (isBootstrappedOwner(user)) return true
        return try {
            val snap = db.collection("admins").document(user.uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    fun observeProducts(): Flow<List<Product>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("products")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.featured }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, "products")
                    throw error
                }
        )
    }

    fun observeStoreConfig(): Flow<StoreConfig> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("store_config").document("delivery")
                .snapshots()
                .map { snap ->
                    snap.toObject(StoreConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: StoreCatalogDefaults.defaultStoreConfig
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.GET, "store_config/delivery")
                    throw error
                }
        )
    }

    fun observeCoupons(): Flow<List<Coupon>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("coupons")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Coupon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, "coupons")
                    throw error
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User profile scope mismatch" }
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.GET, "users/$uid")
                    throw error
                }
        )
    }

    fun observeWishlist(userId: String): Flow<List<WishlistItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Wishlist scope mismatch" }
        emitAll(
            db.collection("users").document(uid).collection("wishlist")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WishlistItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, "users/$uid/wishlist")
                    throw error
                }
        )
    }

    fun observeCart(userId: String): Flow<List<CartItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Cart scope mismatch" }
        emitAll(
            db.collection("users").document(uid).collection("cart")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, "users/$uid/cart")
                    throw error
                }
        )
    }

    fun observeCustomerOrders(userId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Order scope mismatch" }
        emitAll(
            db.collection("orders")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, "orders")
                    throw error
                }
        )
    }

    fun observeAdminOrders(): Flow<List<Order>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("orders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    handleStreamError(error, uid, OperationType.LIST, "orders")
                    throw error
                }
        )
    }

    suspend fun ensureUserProfileAndSeedIfAdmin(user: FirebaseUser, isAdmin: Boolean): Result<Unit> {
        val uid = user.uid
        return try {
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to (user.displayName?.take(80)?.ifBlank { "Valued Shopper" } ?: "Valued Shopper"),
                    "email" to (user.email?.take(120) ?: ""),
                    "phoneNumber" to "",
                    "addressLine" to "",
                    "landmark" to "",
                    "pinCode" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(payload).await()
            }

            if (isAdmin) {
                seedStoreDefaultsIfNeeded()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun seedStoreDefaultsIfNeeded(): Result<Unit> {
        return try {
            val configRef = db.collection("store_config").document("delivery")
            if (!configRef.get().await().exists()) {
                configRef.set(StoreCatalogDefaults.defaultStoreConfig.toWriteMap()).await()
            }

            val productsSnap = db.collection("products").limit(1).get().await()
            if (productsSnap.isEmpty) {
                val batch = db.batch()
                StoreCatalogDefaults.starterProducts.forEach { product ->
                    val ref = db.collection("products").document(product.id)
                    batch.set(ref, product.toCreateMap())
                }
                StoreCatalogDefaults.starterCoupons.forEach { coupon ->
                    val ref = db.collection("coupons").document(coupon.id)
                    batch.set(ref, coupon.toCreateMap())
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "products")
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        userId: String,
        displayName: String,
        phoneNumber: String,
        addressLine: String,
        landmark: String,
        pinCode: String,
        lat: Double? = null,
        lng: Double? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val cleanName = displayName.trim().ifBlank { "Shopper" }.take(80)
            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "phoneNumber" to phoneNumber.trim().take(20),
                "addressLine" to addressLine.trim().take(250),
                "landmark" to landmark.trim().take(120),
                "pinCode" to pinCode.trim().take(10),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (lat != null && lng != null) {
                updates["lat"] = lat
                updates["lng"] = lng
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleWishlist(userId: String, product: Product, currentlyWishlisted: Boolean): Result<Unit> {
        val safeProdId = product.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val path = "users/$userId/wishlist/$safeProdId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Wishlist scope mismatch" }
            val docRef = db.collection("users").document(uid).collection("wishlist").document(safeProdId)
            if (currentlyWishlisted) {
                docRef.delete().await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "productId" to safeProdId,
                    "productName" to product.name.take(100),
                    "price" to product.price,
                    "imageUrl" to product.imageUrl,
                    "category" to ClothingCategory.fromRaw(product.category).name,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addToCart(
        userId: String,
        product: Product,
        size: String,
        color: String,
        quantity: Int = 1
    ): Result<Unit> {
        val sanitizedKey = "${product.id}_${size}_${color}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        val path = "users/$userId/cart/$sanitizedKey"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cart scope mismatch" }
            val docRef = db.collection("users").document(uid).collection("cart").document(sanitizedKey)
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val prevQty = existingSnap.getLong("quantity") ?: 1L
                val nextQty = (prevQty + quantity).coerceIn(1L, 20L)
                docRef.update(
                    mapOf(
                        "quantity" to nextQty,
                        "price" to product.price,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "productId" to product.id,
                    "productName" to product.name.take(100),
                    "price" to product.price,
                    "imageUrl" to product.imageUrl,
                    "selectedSize" to size.take(10),
                    "selectedColor" to color.take(40),
                    "quantity" to quantity.toLong().coerceIn(1L, 20L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCartQuantity(userId: String, cartItemId: String, newQuantity: Long): Result<Unit> {
        val path = "users/$userId/cart/$cartItemId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cart scope mismatch" }
            val docRef = db.collection("users").document(uid).collection("cart").document(cartItemId)
            if (newQuantity <= 0L) {
                docRef.delete().await()
            } else {
                docRef.update(
                    mapOf(
                        "quantity" to newQuantity.coerceIn(1L, 20L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFromCart(userId: String, cartItemId: String): Result<Unit> {
        val path = "users/$userId/cart/$cartItemId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cart scope mismatch" }
            db.collection("users").document(uid).collection("cart").document(cartItemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun placeOrder(
        userId: String,
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        pinCode: String,
        distanceKm: Double,
        items: List<OrderLineItem>,
        subtotal: Double,
        deliveryFee: Double,
        discountAmount: Double,
        couponCode: String?,
        totalAmount: Double,
        paymentMethod: PaymentMethod,
        paymentStatus: PaymentStatus,
        paymentReference: String?,
        estimatedDelivery: String,
        clearUserCartItems: List<CartItem>
    ): Result<String> {
        val orderId = "ord_${System.currentTimeMillis()}_${(1000..9999).random()}"
        val path = "orders/$orderId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Order scope mismatch" }
            require(items.isNotEmpty()) { "Order must contain at least one item" }
            require(customerPhone.trim().length >= 5) { "Valid mobile number required" }
            require(deliveryAddress.trim().length >= 5) { "Full delivery address required" }
            require(Regex("^[0-9]{6}$").matches(pinCode.trim())) { "Valid 6-digit PIN code required" }

            val payload = mapOf(
                "userId" to uid,
                "customerName" to customerName.trim().take(80).ifBlank { "Customer" },
                "customerPhone" to customerPhone.trim().take(20),
                "deliveryAddress" to deliveryAddress.trim().take(300),
                "pinCode" to pinCode.trim(),
                "distanceKm" to distanceKm.coerceIn(0.0, 100.0),
                "items" to items.take(50).map { it.toMap() },
                "subtotal" to subtotal,
                "deliveryFee" to deliveryFee,
                "discountAmount" to discountAmount,
                "couponCode" to couponCode?.trim()?.uppercase()?.take(20)?.ifBlank { null },
                "totalAmount" to totalAmount.coerceAtLeast(1.0),
                "paymentMethod" to paymentMethod.name,
                "paymentStatus" to paymentStatus.name,
                "paymentReference" to paymentReference?.trim()?.take(100)?.ifBlank { null },
                "status" to OrderStatus.PLACED.name,
                "estimatedDelivery" to estimatedDelivery.take(60),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            db.collection("orders").document(orderId).set(payload).await()

            if (clearUserCartItems.isNotEmpty()) {
                val batch = db.batch()
                clearUserCartItems.forEach { cartItem ->
                    val ref = db.collection("users").document(uid).collection("cart").document(cartItem.id)
                    batch.delete(ref)
                }
                batch.commit().await()
            }

            Result.success(orderId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelOrder(userId: String, orderId: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Order scope mismatch" }
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to OrderStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN OPERATIONS ---

    suspend fun saveProduct(product: Product, isNew: Boolean): Result<Unit> {
        val docId = if (isNew || product.id.isBlank()) {
            "prod_${System.currentTimeMillis()}_${(100..999).random()}"
        } else {
            product.id
        }
        val path = "products/$docId"
        return try {
            requireUserId()
            require(product.name.trim().length >= 2) { "Product name must be at least 2 characters" }
            require(product.price > 0) { "Selling price must be greater than 0" }
            val ref = db.collection("products").document(docId)
            if (isNew || product.id.isBlank()) {
                ref.set(product.toCreateMap()).await()
            } else {
                ref.update(product.toUpdateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            db.collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        order: Order,
        newStatus: OrderStatus,
        newPaymentStatus: PaymentStatus? = null,
        rejectionReason: String? = null
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (newPaymentStatus != null) {
                updates["paymentStatus"] = newPaymentStatus.name
            }
            if (!rejectionReason.isNullOrBlank()) {
                updates["rejectionReason"] = rejectionReason.trim().take(200)
            }
            db.collection("orders").document(order.id).update(updates).await()

            // Decrement stock when shop owner accepts a newly placed order
            if (OrderStatus.fromRaw(order.status) == OrderStatus.PLACED && newStatus == OrderStatus.ACCEPTED) {
                order.items.forEach { item ->
                    val prodRef = db.collection("products").document(item.productId)
                    val snap = prodRef.get().await()
                    if (snap.exists()) {
                        val currentStock = snap.getLong("stock") ?: 0L
                        val updatedStock = (currentStock - item.quantity).coerceAtLeast(0L)
                        prodRef.update(
                            mapOf(
                                "stock" to updatedStock,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStoreConfig(config: StoreConfig): Result<Unit> {
        val path = "store_config/delivery"
        return try {
            requireUserId()
            require(Regex("^[0-9]{6}$").matches(config.shopPinCode.trim())) { "Shop PIN code must be 6 digits" }
            db.collection("store_config").document("delivery").set(config.toWriteMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCoupon(coupon: Coupon, isNew: Boolean): Result<Unit> {
        val cleanCode = coupon.code.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "")
        val path = "coupons/$cleanCode"
        return try {
            requireUserId()
            require(cleanCode.length >= 2) { "Coupon code must be at least 2 characters" }
            val ref = db.collection("coupons").document(cleanCode)
            val normalized = coupon.copy(code = cleanCode)
            if (isNew || !ref.get().await().exists()) {
                ref.set(normalized.toCreateMap()).await()
            } else {
                ref.update(normalized.toUpdateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCoupon(couponId: String): Result<Unit> {
        val path = "coupons/$couponId"
        return try {
            requireUserId()
            db.collection("coupons").document(couponId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
