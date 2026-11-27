package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.CartItem
import com.example.data.model.Coupon
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.StoreConfig
import com.example.data.model.UserProfile
import com.example.ui.components.ProductImage
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftGoldContainer
import com.example.util.DeliveryCalculator
import com.google.android.gms.location.LocationServices

@SuppressLint("MissingPermission")
@Composable
fun CartCheckoutScreen(
    cartItems: List<CartItem>,
    buyNowItem: CartItem?,
    storeConfig: StoreConfig,
    coupons: List<Coupon>,
    appliedCouponCode: String?,
    userProfile: UserProfile?,
    isBusy: Boolean,
    onUpdateQuantity: (CartItem, Long) -> Unit,
    onRemoveCartItem: (CartItem) -> Unit,
    onClearBuyNow: () -> Unit,
    onApplyCoupon: (String) -> Unit,
    onRemoveCoupon: () -> Unit,
    onPlaceOrder: (
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        pinCode: String,
        lat: Double?,
        lng: Double?,
        paymentMethod: PaymentMethod,
        paymentStatus: PaymentStatus,
        paymentReference: String?
    ) -> Unit,
    onBrowseShop: () -> Unit
) {
    val context = LocalContext.current
    val effectiveItems = buyNowItem?.let { listOf(it) } ?: cartItems

    var customerName by remember(userProfile?.displayName) { mutableStateOf(userProfile?.displayName ?: "") }
    var customerPhone by remember(userProfile?.phoneNumber) { mutableStateOf(userProfile?.phoneNumber ?: "") }
    var deliveryAddress by remember(userProfile?.addressLine) { mutableStateOf(userProfile?.addressLine ?: "") }
    var pinCode by remember(userProfile?.pinCode) {
        mutableStateOf(userProfile?.pinCode?.takeIf { it.isNotBlank() } ?: storeConfig.shopPinCode)
    }
    var customerLat by remember(userProfile?.lat) { mutableStateOf(userProfile?.lat) }
    var customerLng by remember(userProfile?.lng) { mutableStateOf(userProfile?.lng) }
    var locationNotice by remember { mutableStateOf<String?>(null) }

    var couponInput by remember { mutableStateOf(appliedCouponCode ?: "") }
    LaunchedEffect(appliedCouponCode) {
        if (appliedCouponCode != null) couponInput = appliedCouponCode
    }

    var paymentMethod by remember { mutableStateOf(PaymentMethod.COD) }
    var upiReference by remember { mutableStateOf("") }
    var upiStatusMessage by remember { mutableStateOf<String?>(null) }
    var upiAppPaid by remember { mutableStateOf(false) }

    val fusedLocationClient = remember(context) {
        LocationServices.getFusedLocationProviderClient(context)
    }

    val fetchCoarseLocation: () -> Unit = {
        fusedLocationClient.lastLocation
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    customerLat = loc.latitude
                    customerLng = loc.longitude
                    locationNotice = "GPS coordinates captured for radius verification."
                } else {
                    locationNotice = "GPS unavailable right now; verifying via 6-digit PIN code."
                }
            }
            .addOnFailureListener {
                locationNotice = "Could not fetch GPS; verifying via 6-digit PIN code."
            }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            fetchCoarseLocation()
        } else {
            locationNotice = "Location permission denied. PIN code will verify your delivery area."
        }
    }

    val upiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val responseStr = result.data?.getStringExtra("response").orEmpty()
        val parsedStatus = responseStr.split("&")
            .mapNotNull { part ->
                val kv = part.split("=")
                if (kv.size == 2) kv[0].lowercase() to kv[1] else null
            }
            .toMap()

        val statusVal = parsedStatus["status"]?.uppercase().orEmpty()
        val txnRef = parsedStatus["txnref"] ?: parsedStatus["txnid"] ?: ""
        if (result.resultCode == Activity.RESULT_OK && statusVal == "SUCCESS") {
            upiAppPaid = true
            if (txnRef.isNotBlank()) upiReference = txnRef
            upiStatusMessage = "UPI payment confirmed (${txnRef.ifBlank { "Ref received" }})."
        } else {
            upiAppPaid = false
            upiStatusMessage = "UPI app closed without completion. You can enter your UTR reference or pay via COD."
        }
    }

    if (effectiveItems.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.ShoppingBag,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(64.dp)
            )
            Spacer(Modifier.height(14.dp))
            Text("Your Shopping Bag is Empty", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Explore tailored Men's, Women's, and Kids' styles from Faraz Fashion.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onBrowseShop,
                colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = PureWhite),
                modifier = Modifier.testTag("empty_bag_browse_button")
            ) {
                Text("Explore Collection")
            }
        }
        return
    }

    val subtotal = effectiveItems.sumOf { it.price * it.quantity }
    val deliveryCheck = remember(storeConfig, pinCode, subtotal, customerLat, customerLng) {
        DeliveryCalculator.evaluateDelivery(
            config = storeConfig,
            pinCode = pinCode,
            subtotal = subtotal,
            customerLat = customerLat,
            customerLng = customerLng
        )
    }
    val activeCoupon = coupons.firstOrNull { it.code.equals(appliedCouponCode, ignoreCase = true) && it.active }
    val discountAmount = activeCoupon?.calculateDiscount(subtotal) ?: 0.0
    val totalAmount = (subtotal - discountAmount + deliveryCheck.deliveryFee).coerceAtLeast(1.0)

    val canPlaceOrder = !isBusy &&
        deliveryCheck.isServiceable &&
        customerName.trim().length >= 2 &&
        customerPhone.trim().length >= 10 &&
        deliveryAddress.trim().length >= 6 &&
        (paymentMethod == PaymentMethod.COD || upiAppPaid || upiReference.trim().length >= 6)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (buyNowItem != null) "Express Buy Now" else "Shopping Bag (${effectiveItems.sumOf { it.quantity }})",
                    style = MaterialTheme.typography.headlineMedium
                )
                if (buyNowItem != null) {
                    TextButton(onClick = onClearBuyNow) {
                        Text("Use Full Bag")
                    }
                }
            }
        }

        // Free Delivery Progress Bar
        item {
            val progress = if (storeConfig.freeDeliveryMinOrder > 0.0) {
                (subtotal / storeConfig.freeDeliveryMinOrder).toFloat().coerceIn(0f, 1f)
            } else 1f
            Surface(
                color = if (deliveryCheck.isFreeDelivery) EmeraldContainer else SoftGoldContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalShipping,
                            contentDescription = null,
                            tint = if (deliveryCheck.isFreeDelivery) EmeraldSuccess else ObsidianBlack,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (deliveryCheck.isFreeDelivery)
                                "Unlocked FREE Local Home Delivery!"
                            else
                                "Add ${DeliveryCalculator.formatInr(deliveryCheck.amountForFreeDelivery)} more for FREE delivery",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (deliveryCheck.isFreeDelivery) EmeraldSuccess else ObsidianBlack
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = if (deliveryCheck.isFreeDelivery) EmeraldSuccess else ObsidianBlack,
                        trackColor = PureWhite,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }
        }

        // Bag Line Items
        items(effectiveItems, key = { it.id }) { item ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProductImage(
                        imageUrl = item.imageUrl,
                        contentDescription = item.productName,
                        modifier = Modifier
                            .size(80.dp)
                            .clip(MaterialTheme.shapes.small)
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(item.productName, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Size: ${item.selectedSize}  •  Color: ${item.selectedColor}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = DeliveryCalculator.formatInr(item.price * item.quantity),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    if (buyNowItem == null) {
                        Column(horizontalAlignment = Alignment.End) {
                            IconButton(onClick = { onRemoveCartItem(item) }) {
                                Icon(
                                    Icons.Filled.DeleteOutline,
                                    contentDescription = "Remove item",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = { onUpdateQuantity(item, -1L) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity")
                                }
                                Text(
                                    text = "${item.quantity}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                IconButton(
                                    onClick = { onUpdateQuantity(item, 1L) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Increase quantity")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Coupon / Offer Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = ChampagneGold)
                        Text("Offers & Discount Coupons", style = MaterialTheme.typography.titleMedium)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = couponInput,
                            onValueChange = { couponInput = it.uppercase() },
                            label = { Text("Enter Coupon Code") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("coupon_code_input")
                        )
                        if (appliedCouponCode != null) {
                            OutlinedButton(onClick = {
                                couponInput = ""
                                onRemoveCoupon()
                            }) {
                                Text("Remove")
                            }
                        } else {
                            Button(
                                onClick = { onApplyCoupon(couponInput) },
                                enabled = couponInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = PureWhite),
                                modifier = Modifier.testTag("apply_coupon_button")
                            ) {
                                Text("Apply")
                            }
                        }
                    }

                    if (discountAmount > 0.0 && activeCoupon != null) {
                        Text(
                            text = "Applied ${activeCoupon.code}: Saving ${DeliveryCalculator.formatInr(discountAmount)}!",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldSuccess
                        )
                    } else if (appliedCouponCode != null && activeCoupon != null && subtotal < activeCoupon.minOrderAmount) {
                        Text(
                            text = "${activeCoupon.code} requires min order of ${DeliveryCalculator.formatInr(activeCoupon.minOrderAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonError
                        )
                    }
                }
            }
        }

        // Local Delivery Address & PIN Code Verification
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Local Delivery Details", style = MaterialTheme.typography.titleMedium)
                        TextButton(
                            onClick = {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    fetchCoarseLocation()
                                } else {
                                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                }
                            },
                            modifier = Modifier.testTag("use_gps_button")
                        ) {
                            Icon(Icons.Filled.GpsFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Verify GPS")
                        }
                    }

                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_name_input")
                    )

                    OutlinedTextField(
                        value = customerPhone,
                        onValueChange = { if (it.length <= 15) customerPhone = it },
                        label = { Text("Mobile Number (for rider updates)") },
                        placeholder = { Text("10-digit mobile number") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_phone_input")
                    )

                    OutlinedTextField(
                        value = deliveryAddress,
                        onValueChange = { deliveryAddress = it },
                        label = { Text("House / Flat, Street & Locality") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_address_input")
                    )

                    OutlinedTextField(
                        value = pinCode,
                        onValueChange = { if (it.length <= 6 && it.all { ch -> ch.isDigit() }) pinCode = it },
                        label = { Text("6-Digit Delivery PIN Code") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_pin_input")
                    )

                    if (locationNotice != null) {
                        Text(
                            text = locationNotice.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        color = if (deliveryCheck.isServiceable) EmeraldContainer else CrimsonContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = deliveryCheck.statusMessage,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = if (deliveryCheck.isServiceable) EmeraldSuccess else CrimsonError,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        // Payment Method Card (COD + Online UPI Intent)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Payments, contentDescription = null)
                        Text("Payment Method", style = MaterialTheme.typography.titleMedium)
                    }

                    // COD Option
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(
                            1.dp,
                            if (paymentMethod == PaymentMethod.COD) ObsidianBlack else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_cod_option")
                            .clickable { paymentMethod = PaymentMethod.COD }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = paymentMethod == PaymentMethod.COD,
                                onClick = { paymentMethod = PaymentMethod.COD }
                            )
                            Column {
                                Text("Cash on Delivery (COD)", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Pay cash or UPI to our local rider upon delivery",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Online UPI Option
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(
                            1.dp,
                            if (paymentMethod == PaymentMethod.ONLINE_UPI) ObsidianBlack else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_upi_option")
                            .clickable { paymentMethod = PaymentMethod.ONLINE_UPI }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(
                                    selected = paymentMethod == PaymentMethod.ONLINE_UPI,
                                    onClick = { paymentMethod = PaymentMethod.ONLINE_UPI }
                                )
                                Column {
                                    Text("Online Payment (UPI / GPay / PhonePe)", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "Pay directly to ${storeConfig.upiId}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (paymentMethod == PaymentMethod.ONLINE_UPI) {
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = {
                                        val upiUri = Uri.Builder()
                                            .scheme("upi")
                                            .authority("pay")
                                            .appendQueryParameter("pa", storeConfig.upiId)
                                            .appendQueryParameter("pn", storeConfig.shopName)
                                            .appendQueryParameter("tn", "Faraz Fashion Order")
                                            .appendQueryParameter("am", "%.2f".format(totalAmount))
                                            .appendQueryParameter("cu", "INR")
                                            .build()
                                        val intent = Intent(Intent.ACTION_VIEW, upiUri)
                                        try {
                                            upiLauncher.launch(intent)
                                        } catch (_: ActivityNotFoundException) {
                                            upiStatusMessage = "No UPI app installed on this device. Pay ${DeliveryCalculator.formatInr(totalAmount)} to ${storeConfig.upiId} and enter your 12-digit UTR below."
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("launch_upi_button")
                                ) {
                                    Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Pay ${DeliveryCalculator.formatInr(totalAmount)} via UPI App")
                                }

                                Spacer(Modifier.height(8.dp))

                                OutlinedTextField(
                                    value = upiReference,
                                    onValueChange = { upiReference = it },
                                    label = { Text("UPI Transaction / UTR Reference") },
                                    placeholder = { Text("Min 6 chars (e.g. UTR42910384)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("upi_reference_input")
                                )

                                if (upiStatusMessage != null) {
                                    Spacer(Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (upiAppPaid) {
                                            Icon(
                                                Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = EmeraldSuccess,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = upiStatusMessage.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (upiAppPaid) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Order Summary & Place Order CTA
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Order Summary", style = MaterialTheme.typography.titleMedium)
                    SummaryRow("Subtotal", DeliveryCalculator.formatInr(subtotal))
                    SummaryRow(
                        label = "Local Delivery (${deliveryCheck.distanceKm} km)",
                        value = if (deliveryCheck.isFreeDelivery) "FREE" else DeliveryCalculator.formatInr(deliveryCheck.deliveryFee),
                        highlightGreen = deliveryCheck.isFreeDelivery
                    )
                    if (discountAmount > 0.0) {
                        SummaryRow(
                            label = "Coupon (${activeCoupon?.code})",
                            value = "-${DeliveryCalculator.formatInr(discountAmount)}",
                            highlightGreen = true
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Payable", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(
                            text = DeliveryCalculator.formatInr(totalAmount),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    Button(
                        onClick = {
                            val payStatus = when {
                                paymentMethod == PaymentMethod.COD -> PaymentStatus.PENDING_COD
                                upiAppPaid -> PaymentStatus.PAID
                                else -> PaymentStatus.PAYMENT_SUBMITTED
                            }
                            onPlaceOrder(
                                customerName,
                                customerPhone,
                                deliveryAddress,
                                pinCode,
                                customerLat,
                                customerLng,
                                paymentMethod,
                                payStatus,
                                upiReference.takeIf { paymentMethod == PaymentMethod.ONLINE_UPI }
                            )
                        },
                        enabled = canPlaceOrder,
                        colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = PureWhite),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("place_order_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = PureWhite, strokeWidth = 2.dp)
                        } else {
                            Text(
                                text = "Place Order • ${DeliveryCalculator.formatInr(totalAmount)}",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    if (!canPlaceOrder && !isBusy) {
                        Text(
                            text = when {
                                !deliveryCheck.isServiceable -> "Delivery PIN must be within ${storeConfig.deliveryRadiusKm.toInt()} km."
                                customerPhone.trim().length < 10 -> "Enter a 10-digit mobile number to proceed."
                                deliveryAddress.trim().length < 6 -> "Enter your full delivery address."
                                paymentMethod == PaymentMethod.ONLINE_UPI && !upiAppPaid && upiReference.trim().length < 6 ->
                                    "Complete UPI payment or enter your UTR reference (min 6 chars)."
                                else -> "Please complete delivery details above."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, highlightGreen: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (highlightGreen) EmeraldSuccess else MaterialTheme.colorScheme.onSurface
        )
    }
}
