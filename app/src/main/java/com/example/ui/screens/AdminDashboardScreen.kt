package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ClothingCategory
import com.example.data.model.Coupon
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.StoreConfig
import com.example.data.model.UiState
import com.example.ui.components.ProductImage
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.util.DeliveryCalculator
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    productsState: UiState<List<Product>>,
    ordersState: UiState<List<Order>>,
    storeConfig: StoreConfig,
    coupons: List<Coupon>,
    isShowcaseFallback: Boolean,
    onBack: () -> Unit,
    onSeedCatalog: () -> Unit,
    onSaveProduct: (Product, Boolean) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onUpdateOrderStatus: (Order, OrderStatus, PaymentStatus?, String?) -> Unit,
    onSaveStoreConfig: (StoreConfig) -> Unit,
    onSaveCoupon: (Coupon, Boolean) -> Unit,
    onDeleteCoupon: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showNewProductDialog by remember { mutableStateOf(false) }
    var showNewCouponDialog by remember { mutableStateOf(false) }
    var rejectingOrder by remember { mutableStateOf<Order?>(null) }

    val tabs = listOf("Reports", "Orders", "Inventory", "Offers & Area")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Shop Owner Admin", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Store")
                    }
                },
                actions = {
                    if (isShowcaseFallback) {
                        TextButton(onClick = onSeedCatalog) {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sync Catalog")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedTab == 2) {
                FloatingActionButton(
                    onClick = { showNewProductDialog = true },
                    containerColor = ObsidianBlack,
                    contentColor = ChampagneGold,
                    modifier = Modifier.testTag("admin_add_product_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add New Clothing Item")
                }
            } else if (selectedTab == 3) {
                FloatingActionButton(
                    onClick = { showNewCouponDialog = true },
                    containerColor = ObsidianBlack,
                    contentColor = ChampagneGold,
                    modifier = Modifier.testTag("admin_add_coupon_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Create Discount Coupon")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, maxLines = 1) },
                        modifier = Modifier.testTag("admin_tab_$idx")
                    )
                }
            }

            val products = (productsState as? UiState.Success)?.data ?: emptyList()
            val orders = (ordersState as? UiState.Success)?.data ?: emptyList()

            when (selectedTab) {
                0 -> AdminSalesReportsTab(products = products, orders = orders, isLoading = ordersState is UiState.Loading)
                1 -> AdminOrdersTab(
                    orders = orders,
                    isLoading = ordersState is UiState.Loading,
                    onUpdateStatus = onUpdateOrderStatus,
                    onRejectClick = { rejectingOrder = it }
                )
                2 -> AdminInventoryTab(
                    products = products,
                    isShowcaseFallback = isShowcaseFallback,
                    onSeedCatalog = onSeedCatalog,
                    onEditProduct = { editingProduct = it },
                    onDeleteProduct = onDeleteProduct
                )
                3 -> AdminOffersAndDeliveryTab(
                    storeConfig = storeConfig,
                    coupons = coupons,
                    onSaveStoreConfig = onSaveStoreConfig,
                    onToggleCoupon = { c -> onSaveCoupon(c.copy(active = !c.active), false) },
                    onDeleteCoupon = onDeleteCoupon
                )
            }
        }
    }

    if (showNewProductDialog || editingProduct != null) {
        ProductEditorDialog(
            initialProduct = editingProduct,
            onDismiss = {
                showNewProductDialog = false
                editingProduct = null
            },
            onSave = { model, isNew ->
                onSaveProduct(model, isNew)
                showNewProductDialog = false
                editingProduct = null
            }
        )
    }

    if (showNewCouponDialog) {
        CouponEditorDialog(
            onDismiss = { showNewCouponDialog = false },
            onSave = { coupon ->
                onSaveCoupon(coupon, true)
                showNewCouponDialog = false
            }
        )
    }

    if (rejectingOrder != null) {
        val targetOrder = rejectingOrder!!
        var reason by remember { mutableStateOf("Selected size temporarily out of stock") }
        AlertDialog(
            onDismissRequest = { rejectingOrder = null },
            title = { Text("Reject Order #${targetOrder.id.takeLast(6).uppercase()}") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason for Customer") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateOrderStatus(targetOrder, OrderStatus.REJECTED, null, reason)
                        rejectingOrder = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = PureWhite)
                ) {
                    Text("Reject Order")
                }
            },
            dismissButton = {
                TextButton(onClick = { rejectingOrder = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminSalesReportsTab(
    products: List<Product>,
    orders: List<Order>,
    isLoading: Boolean
) {
    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val validOrders = orders.filter {
        val st = OrderStatus.fromRaw(it.status)
        st != OrderStatus.REJECTED && st != OrderStatus.CANCELLED
    }
    val totalRevenue = validOrders.sumOf { it.totalAmount }
    val pendingOrders = orders.count { OrderStatus.fromRaw(it.status) == OrderStatus.PLACED }
    val deliveredOrders = orders.count { OrderStatus.fromRaw(it.status) == OrderStatus.DELIVERED }
    val codRevenue = validOrders.filter { PaymentMethod.fromRaw(it.paymentMethod) == PaymentMethod.COD }.sumOf { it.totalAmount }
    val onlineRevenue = validOrders.filter { PaymentMethod.fromRaw(it.paymentMethod) == PaymentMethod.ONLINE_UPI }.sumOf { it.totalAmount }
    val lowStockProducts = products.filter { it.stock <= 5L }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Store Sales & Performance", style = MaterialTheme.typography.titleLarge)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricTile(
                    title = "Net Revenue",
                    value = DeliveryCalculator.formatInr(totalRevenue),
                    subtitle = "${validOrders.size} active/completed orders",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = "New Orders",
                    value = "$pendingOrders",
                    subtitle = "$deliveredOrders delivered",
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricTile(
                    title = "Online UPI Sales",
                    value = DeliveryCalculator.formatInr(onlineRevenue),
                    subtitle = "Digital collections",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = "COD Sales",
                    value = DeliveryCalculator.formatInr(codRevenue),
                    subtitle = "Cash on delivery",
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Inventory Health (${products.size} Styles)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Men: ${products.count { it.category == ClothingCategory.MEN.name }} • Women: ${products.count { it.category == ClothingCategory.WOMEN.name }} • Kids: ${products.count { it.category == ClothingCategory.KIDS.name }}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (lowStockProducts.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Low Stock Alerts (${lowStockProducts.size})", style = MaterialTheme.typography.labelLarge, color = CrimsonError)
                        lowStockProducts.forEach { prod ->
                            Text("• ${prod.name}: ${prod.stock} left", style = MaterialTheme.typography.bodySmall)
                        }
                    } else {
                        Text("All styles are comfortably stocked.", style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdminOrdersTab(
    orders: List<Order>,
    isLoading: Boolean,
    onUpdateStatus: (Order, OrderStatus, PaymentStatus?, String?) -> Unit,
    onRejectClick: (Order) -> Unit
) {
    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    if (orders.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text("No customer orders received yet.", style = MaterialTheme.typography.titleMedium)
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(orders, key = { it.id }) { order ->
            val st = OrderStatus.fromRaw(order.status)
            val payMethod = PaymentMethod.fromRaw(order.paymentMethod)
            val payStatus = PaymentStatus.fromRaw(order.paymentStatus)

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#${order.id.takeLast(8).uppercase()} • ${DeliveryCalculator.formatInr(order.totalAmount)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        StatusPill(
                            text = st.label,
                            isSuccess = st == OrderStatus.DELIVERED || st == OrderStatus.ACCEPTED,
                            isWarning = st == OrderStatus.PLACED || st == OrderStatus.PACKED || st == OrderStatus.OUT_FOR_DELIVERY,
                            isError = st == OrderStatus.REJECTED || st == OrderStatus.CANCELLED
                        )
                    }

                    Text(
                        text = "${order.customerName} • ${order.customerPhone}",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "${order.deliveryAddress}, PIN ${order.pinCode} (${order.distanceKm} km)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${payMethod.label} (${payStatus.label})${if (!order.paymentReference.isNullOrBlank()) " • Ref: ${order.paymentReference}" else ""}",
                        style = MaterialTheme.typography.bodySmall
                    )

                    HorizontalDivider()
                    order.items.forEach { item ->
                        Text(
                            text = "• ${item.quantity}x ${item.productName} (${item.size}, ${item.color}) — ${DeliveryCalculator.formatInr(item.unitPrice * item.quantity)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    if (payStatus == PaymentStatus.PAYMENT_SUBMITTED) {
                        OutlinedButton(
                            onClick = { onUpdateStatus(order, st, PaymentStatus.PAID, null) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Verify & Mark UPI Paid")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        when (st) {
                            OrderStatus.PLACED -> {
                                Button(
                                    onClick = { onUpdateStatus(order, OrderStatus.ACCEPTED, null, null) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = PureWhite),
                                    modifier = Modifier.weight(1f).testTag("accept_order_${order.id}")
                                ) { Text("Accept") }
                                OutlinedButton(
                                    onClick = { onRejectClick(order) },
                                    modifier = Modifier.weight(1f).testTag("reject_order_${order.id}")
                                ) { Text("Reject", color = CrimsonError) }
                            }
                            OrderStatus.ACCEPTED -> {
                                Button(
                                    onClick = { onUpdateStatus(order, OrderStatus.PACKED, null, null) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = PureWhite),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Mark Packed & Ready") }
                            }
                            OrderStatus.PACKED -> {
                                Button(
                                    onClick = { onUpdateStatus(order, OrderStatus.OUT_FOR_DELIVERY, null, null) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = PureWhite),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Dispatch (Out for Delivery)") }
                            }
                            OrderStatus.OUT_FOR_DELIVERY -> {
                                Button(
                                    onClick = {
                                        val finalPay = if (payMethod == PaymentMethod.COD) PaymentStatus.PAID else null
                                        onUpdateStatus(order, OrderStatus.DELIVERED, finalPay, null)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = PureWhite),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Mark Delivered") }
                            }
                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminInventoryTab(
    products: List<Product>,
    isShowcaseFallback: Boolean,
    onSeedCatalog: () -> Unit,
    onEditProduct: (Product) -> Unit,
    onDeleteProduct: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (isShowcaseFallback) {
            item {
                Button(
                    onClick = onSeedCatalog,
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = PureWhite),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Sync Starter 12 Styles to Firestore")
                }
            }
        }
        items(products, key = { it.id }) { prod ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProductImage(
                        imageUrl = prod.imageUrl,
                        contentDescription = prod.name,
                        modifier = Modifier.size(68.dp).clip(MaterialTheme.shapes.small)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(prod.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${ClothingCategory.fromRaw(prod.category).label} • ${DeliveryCalculator.formatInr(prod.price)} • Stock: ${prod.stock}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Sizes: ${prod.sizes.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(onClick = { onEditProduct(prod) }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit product")
                    }
                    IconButton(onClick = { onDeleteProduct(prod.id) }) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete product", tint = CrimsonError)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminOffersAndDeliveryTab(
    storeConfig: StoreConfig,
    coupons: List<Coupon>,
    onSaveStoreConfig: (StoreConfig) -> Unit,
    onToggleCoupon: (Coupon) -> Unit,
    onDeleteCoupon: (String) -> Unit
) {
    var shopName by remember(storeConfig.shopName) { mutableStateOf(storeConfig.shopName) }
    var shopAddress by remember(storeConfig.shopAddress) { mutableStateOf(storeConfig.shopAddress) }
    var shopPin by remember(storeConfig.shopPinCode) { mutableStateOf(storeConfig.shopPinCode) }
    var radiusKm by remember(storeConfig.deliveryRadiusKm) { mutableStateOf(storeConfig.deliveryRadiusKm.toFloat().coerceIn(5f, 10f)) }
    var baseFee by remember(storeConfig.baseDeliveryFee) { mutableStateOf(storeConfig.baseDeliveryFee.toInt().toString()) }
    var freeMin by remember(storeConfig.freeDeliveryMinOrder) { mutableStateOf(storeConfig.freeDeliveryMinOrder.toInt().toString()) }
    var eta by remember(storeConfig.estimatedDeliveryTime) { mutableStateOf(storeConfig.estimatedDeliveryTime) }
    var pinListText by remember(storeConfig.serviceablePinCodes) { mutableStateOf(storeConfig.serviceablePinCodes.joinToString(", ")) }
    var upiId by remember(storeConfig.upiId) { mutableStateOf(storeConfig.upiId) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Discount Coupons (${coupons.size})", style = MaterialTheme.typography.titleLarge)
        }
        items(coupons, key = { it.code }) { coupon ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(coupon.code, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(coupon.description, style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = coupon.active, onCheckedChange = { onToggleCoupon(coupon) })
                    IconButton(onClick = { onDeleteCoupon(coupon.code) }) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete coupon", tint = CrimsonError)
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text("Local Delivery & Store Config", style = MaterialTheme.typography.titleLarge)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text("Store Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = shopAddress, onValueChange = { shopAddress = it }, label = { Text("Store Address") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = shopPin,
                        onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) shopPin = it },
                        label = { Text("Shop 6-Digit PIN Code") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Local Delivery Radius: ${radiusKm.roundToInt()} km (5–10 km)", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = radiusKm,
                        onValueChange = { radiusKm = it },
                        valueRange = 5f..10f,
                        steps = 4
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = baseFee,
                            onValueChange = { if (it.all { c -> c.isDigit() }) baseFee = it },
                            label = { Text("Delivery Fee ₹") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = freeMin,
                            onValueChange = { if (it.all { c -> c.isDigit() }) freeMin = it },
                            label = { Text("Free Above ₹") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(value = eta, onValueChange = { eta = it }, label = { Text("Default Est. Delivery Time") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = pinListText, onValueChange = { pinListText = it }, label = { Text("Serviceable Nearby PINs (comma-separated)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = upiId, onValueChange = { upiId = it }, label = { Text("Shop UPI ID for Online Payments") }, modifier = Modifier.fillMaxWidth())

                    Button(
                        onClick = {
                            onSaveStoreConfig(
                                storeConfig.copy(
                                    shopName = shopName.trim().ifBlank { "Faraz Fashion" },
                                    shopAddress = shopAddress.trim(),
                                    shopPinCode = shopPin.trim(),
                                    deliveryRadiusKm = radiusKm.roundToInt().toDouble(),
                                    baseDeliveryFee = baseFee.toDoubleOrNull() ?: 49.0,
                                    freeDeliveryMinOrder = freeMin.toDoubleOrNull() ?: 999.0,
                                    estimatedDeliveryTime = eta.trim().ifBlank { "40 - 55 mins" },
                                    serviceablePinCodes = pinListText.split(",").map { it.trim() }.filter { it.length == 6 },
                                    upiId = upiId.trim().ifBlank { "farazfashion@upi" }
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = PureWhite),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_delivery_config_button")
                    ) {
                        Text("Save Delivery & Store Settings")
                    }
                }
            }
        }
    }
}
