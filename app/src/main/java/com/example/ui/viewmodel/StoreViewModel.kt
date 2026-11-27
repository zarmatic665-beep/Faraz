package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
import com.example.data.repository.StoreRepository
import com.example.util.DeliveryCalculator
import com.example.util.DeliveryEligibility
import com.example.util.StoreCatalogDefaults
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ProductSortOption(val label: String) {
    FEATURED("Featured"),
    PRICE_LOW_HIGH("Price: Low to High"),
    PRICE_HIGH_LOW("Price: High to Low")
}

data class CatalogFilterState(
    val searchQuery: String = "",
    val selectedCategory: ClothingCategory? = null,
    val selectedSize: String? = null,
    val selectedColor: String? = null,
    val sortOption: ProductSortOption = ProductSortOption.FEATURED
)

class StoreViewModel(
    private val repository: StoreRepository,
    private val currentUserId: String,
    private val currentUser: FirebaseUser?
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(repository.isBootstrappedOwner(currentUser))
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _filterState = MutableStateFlow(CatalogFilterState())
    val filterState: StateFlow<CatalogFilterState> = _filterState.asStateFlow()

    private val _appliedCouponCode = MutableStateFlow<String?>(null)
    val appliedCouponCode: StateFlow<String?> = _appliedCouponCode.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    // Direct buy-now single item override for instant checkout
    private val _buyNowItem = MutableStateFlow<CartItem?>(null)
    val buyNowItem: StateFlow<CartItem?> = _buyNowItem.asStateFlow()

    init {
        viewModelScope.launch {
            val adminVerified = repository.checkIsAdmin(currentUser)
            _isAdmin.value = adminVerified
            if (currentUser != null) {
                repository.ensureUserProfileAndSeedIfAdmin(currentUser, adminVerified)
            }
        }
    }

    private fun <T> unwrapFirestoreError(error: Throwable, tag: String): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(tag, "Firestore stream error", root)
        return root
    }

    val productsState: StateFlow<UiState<List<Product>>> = repository.observeProducts()
        .map<List<Product>, UiState<List<Product>>> { list ->
            // If store owner hasn't signed in yet to sync catalog to Firestore, show curated showcase
            val effective = list.ifEmpty { StoreCatalogDefaults.starterProducts }
            UiState.Success(effective)
        }
        .catch { error ->
            val root = unwrapFirestoreError<List<Product>>(error, "ProductsStream")
            emit(UiState.Error(root.localizedMessage ?: "Failed to load catalog"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val isUsingShowcaseFallback: StateFlow<Boolean> = repository.observeProducts()
        .map { it.isEmpty() }
        .catch { emit(false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val storeConfig: StateFlow<StoreConfig> = repository.observeStoreConfig()
        .catch { error ->
            unwrapFirestoreError<StoreConfig>(error, "ConfigStream")
            emit(StoreCatalogDefaults.defaultStoreConfig)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StoreCatalogDefaults.defaultStoreConfig)

    val coupons: StateFlow<List<Coupon>> = repository.observeCoupons()
        .map { it.ifEmpty { StoreCatalogDefaults.starterCoupons } }
        .catch { error ->
            unwrapFirestoreError<List<Coupon>>(error, "CouponStream")
            emit(StoreCatalogDefaults.starterCoupons)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StoreCatalogDefaults.starterCoupons)

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            unwrapFirestoreError<UserProfile?>(error, "ProfileStream")
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val wishlist: StateFlow<List<WishlistItem>> = repository.observeWishlist(currentUserId)
        .catch { error ->
            unwrapFirestoreError<List<WishlistItem>>(error, "WishlistStream")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val cart: StateFlow<List<CartItem>> = repository.observeCart(currentUserId)
        .catch { error ->
            unwrapFirestoreError<List<CartItem>>(error, "CartStream")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val customerOrdersState: StateFlow<UiState<List<Order>>> = repository.observeCustomerOrders(currentUserId)
        .map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError<List<Order>>(error, "CustomerOrdersStream")
            emit(UiState.Error(root.localizedMessage ?: "Failed to load your orders"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val adminOrdersState: StateFlow<UiState<List<Order>>> = combine(
        isAdmin,
        repository.observeAdminOrders()
            .map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError<List<Order>>(error, "AdminOrdersStream")
                emit(UiState.Error(root.localizedMessage ?: "Failed to load store orders"))
            }
    ) { admin, state ->
        if (admin) state else UiState.Success(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val filteredProducts: StateFlow<List<Product>> = combine(productsState, _filterState) { prodState, filter ->
        val all = (prodState as? UiState.Success)?.data ?: emptyList()
        val query = filter.searchQuery.trim().lowercase()
        val filtered = all.filter { p ->
            p.active &&
                (filter.selectedCategory == null || ClothingCategory.fromRaw(p.category) == filter.selectedCategory) &&
                (filter.selectedSize == null || p.sizes.any { it.equals(filter.selectedSize, ignoreCase = true) }) &&
                (filter.selectedColor == null || p.colors.any { it.contains(filter.selectedColor, ignoreCase = true) }) &&
                (query.isBlank() ||
                    p.name.lowercase().contains(query) ||
                    p.subCategory.lowercase().contains(query) ||
                    p.description.lowercase().contains(query))
        }
        when (filter.sortOption) {
            ProductSortOption.FEATURED -> filtered.sortedByDescending { it.featured }
            ProductSortOption.PRICE_LOW_HIGH -> filtered.sortedBy { it.price }
            ProductSortOption.PRICE_HIGH_LOW -> filtered.sortedByDescending { it.price }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun updateSearchQuery(query: String) {
        _filterState.value = _filterState.value.copy(searchQuery = query)
    }

    fun selectCategory(category: ClothingCategory?) {
        _filterState.value = _filterState.value.copy(selectedCategory = category)
    }

    fun selectSizeFilter(size: String?) {
        val next = if (_filterState.value.selectedSize == size) null else size
        _filterState.value = _filterState.value.copy(selectedSize = next)
    }

    fun selectColorFilter(color: String?) {
        val next = if (_filterState.value.selectedColor == color) null else color
        _filterState.value = _filterState.value.copy(selectedColor = next)
    }

    fun setSortOption(option: ProductSortOption) {
        _filterState.value = _filterState.value.copy(sortOption = option)
    }

    fun clearFilters() {
        _filterState.value = CatalogFilterState()
    }

    fun applyCouponCode(code: String) {
        val clean = code.trim().uppercase()
        if (clean.isBlank()) {
            _appliedCouponCode.value = null
            return
        }
        val match = coupons.value.firstOrNull { it.code.equals(clean, ignoreCase = true) && it.active }
        if (match != null) {
            _appliedCouponCode.value = match.code
            _snackbarEvents.tryEmit("Coupon ${match.code} applied")
        } else {
            _snackbarEvents.tryEmit("Coupon $clean is invalid or expired")
        }
    }

    fun removeCoupon() {
        _appliedCouponCode.value = null
    }

    fun setBuyNowProduct(product: Product, size: String, color: String) {
        _buyNowItem.value = CartItem(
            id = "buy_now_${product.id}",
            userId = currentUserId,
            productId = product.id,
            productName = product.name,
            price = product.price,
            imageUrl = product.imageUrl,
            selectedSize = size,
            selectedColor = color,
            quantity = 1L
        )
    }

    fun clearBuyNow() {
        _buyNowItem.value = null
    }

    fun evaluateDelivery(pinCode: String, subtotal: Double, lat: Double?, lng: Double?): DeliveryEligibility {
        return DeliveryCalculator.evaluateDelivery(
            config = storeConfig.value,
            pinCode = pinCode,
            subtotal = subtotal,
            customerLat = lat,
            customerLng = lng
        )
    }

    fun toggleWishlist(product: Product) {
        val already = wishlist.value.any { it.productId == product.id }
        viewModelScope.launch {
            val res = repository.toggleWishlist(currentUserId, product, already)
            if (res.isSuccess) {
                _snackbarEvents.tryEmit(if (already) "Removed from Wishlist" else "Saved to Wishlist")
            } else {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Could not update wishlist")
            }
        }
    }

    fun addToCart(product: Product, size: String, color: String, quantity: Int = 1) {
        viewModelScope.launch {
            val res = repository.addToCart(currentUserId, product, size, color, quantity)
            if (res.isSuccess) {
                _snackbarEvents.tryEmit("${product.name} ($size) added to bag")
            } else {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to add to bag")
            }
        }
    }

    fun updateCartQuantity(item: CartItem, delta: Long) {
        viewModelScope.launch {
            val res = repository.updateCartQuantity(currentUserId, item.id, item.quantity + delta)
            if (res.isFailure) {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Could not update quantity")
            }
        }
    }

    fun removeFromCart(item: CartItem) {
        viewModelScope.launch {
            repository.removeFromCart(currentUserId, item.id)
        }
    }

    fun saveCustomerProfile(
        displayName: String,
        phoneNumber: String,
        addressLine: String,
        landmark: String,
        pinCode: String,
        lat: Double? = null,
        lng: Double? = null,
        silent: Boolean = false
    ) {
        viewModelScope.launch {
            val res = repository.updateUserProfile(
                userId = currentUserId,
                displayName = displayName,
                phoneNumber = phoneNumber,
                addressLine = addressLine,
                landmark = landmark,
                pinCode = pinCode,
                lat = lat,
                lng = lng
            )
            if (!silent) {
                _snackbarEvents.tryEmit(
                    if (res.isSuccess) "Delivery details saved"
                    else res.exceptionOrNull()?.localizedMessage ?: "Could not save profile"
                )
            }
        }
    }

    fun placeOrder(
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        pinCode: String,
        lat: Double?,
        lng: Double?,
        paymentMethod: PaymentMethod,
        paymentStatus: PaymentStatus,
        paymentReference: String?,
        onSuccess: (String) -> Unit
    ) {
        val checkoutItems = _buyNowItem.value?.let { listOf(it) } ?: cart.value
        if (checkoutItems.isEmpty()) {
            _snackbarEvents.tryEmit("Your shopping bag is empty")
            return
        }
        val subtotal = checkoutItems.sumOf { it.price * it.quantity }
        val eligibility = evaluateDelivery(pinCode, subtotal, lat, lng)
        if (!eligibility.isServiceable) {
            _snackbarEvents.tryEmit(eligibility.statusMessage)
            return
        }
        val couponObj = _appliedCouponCode.value?.let { code ->
            coupons.value.firstOrNull { it.code.equals(code, ignoreCase = true) && it.active }
        }
        val discount = couponObj?.calculateDiscount(subtotal) ?: 0.0
        val total = (subtotal - discount + eligibility.deliveryFee).coerceAtLeast(1.0)

        viewModelScope.launch {
            _isBusy.value = true
            // Persist customer contact & address details concurrently
            repository.updateUserProfile(
                userId = currentUserId,
                displayName = customerName,
                phoneNumber = customerPhone,
                addressLine = deliveryAddress,
                landmark = userProfile.value?.landmark ?: "",
                pinCode = pinCode,
                lat = lat,
                lng = lng
            )
            val lineItems = checkoutItems.map {
                OrderLineItem(
                    productId = it.productId,
                    productName = it.productName,
                    size = it.selectedSize,
                    color = it.selectedColor,
                    quantity = it.quantity,
                    unitPrice = it.price,
                    imageUrl = it.imageUrl
                )
            }
            val itemsToClear = if (_buyNowItem.value != null) emptyList() else cart.value
            val res = repository.placeOrder(
                userId = currentUserId,
                customerName = customerName,
                customerPhone = customerPhone,
                deliveryAddress = deliveryAddress,
                pinCode = pinCode,
                distanceKm = eligibility.distanceKm,
                items = lineItems,
                subtotal = subtotal,
                deliveryFee = eligibility.deliveryFee,
                discountAmount = discount,
                couponCode = if (discount > 0.0) couponObj?.code else null,
                totalAmount = total,
                paymentMethod = paymentMethod,
                paymentStatus = paymentStatus,
                paymentReference = paymentReference,
                estimatedDelivery = eligibility.estimatedTime,
                clearUserCartItems = itemsToClear
            )
            _isBusy.value = false
            if (res.isSuccess) {
                _buyNowItem.value = null
                _appliedCouponCode.value = null
                val orderId = res.getOrNull().orEmpty()
                _snackbarEvents.tryEmit("Order placed successfully!")
                onSuccess(orderId)
            } else {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to place order")
            }
        }
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            val res = repository.cancelOrder(currentUserId, orderId)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Order cancelled" else res.exceptionOrNull()?.localizedMessage ?: "Cannot cancel order"
            )
        }
    }

    // --- ADMIN ACTIONS ---

    fun saveProduct(product: Product, isNew: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveProduct(product, isNew)
            _isBusy.value = false
            if (res.isSuccess) {
                _snackbarEvents.tryEmit(if (isNew) "Product added to store" else "Product updated")
                onDone()
            } else {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to save product")
            }
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            val res = repository.deleteProduct(productId)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Product removed" else res.exceptionOrNull()?.localizedMessage ?: "Failed to delete product"
            )
        }
    }

    fun updateOrderStatus(
        order: Order,
        newStatus: OrderStatus,
        newPaymentStatus: PaymentStatus? = null,
        rejectionReason: String? = null
    ) {
        viewModelScope.launch {
            val res = repository.updateOrderStatus(order, newStatus, newPaymentStatus, rejectionReason)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Order updated to ${newStatus.label}"
                else res.exceptionOrNull()?.localizedMessage ?: "Failed to update order"
            )
        }
    }

    fun saveStoreConfig(config: StoreConfig) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveStoreConfig(config)
            _isBusy.value = false
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Local delivery settings saved"
                else res.exceptionOrNull()?.localizedMessage ?: "Failed to save settings"
            )
        }
    }

    fun saveCoupon(coupon: Coupon, isNew: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.saveCoupon(coupon, isNew)
            if (res.isSuccess) {
                _snackbarEvents.tryEmit("Coupon ${coupon.code.uppercase()} saved")
                onDone()
            } else {
                _snackbarEvents.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to save coupon")
            }
        }
    }

    fun deleteCoupon(couponId: String) {
        viewModelScope.launch {
            val res = repository.deleteCoupon(couponId)
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Coupon deleted" else res.exceptionOrNull()?.localizedMessage ?: "Failed to delete coupon"
            )
        }
    }

    fun seedCatalogNow() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.seedStoreDefaultsIfNeeded()
            _isBusy.value = false
            _snackbarEvents.tryEmit(
                if (res.isSuccess) "Boutique catalog synced to Firestore"
                else res.exceptionOrNull()?.localizedMessage ?: "Failed to sync catalog"
            )
        }
    }
}
