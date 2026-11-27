package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ClothingCategory
import com.example.data.model.Coupon
import com.example.data.model.Product
import com.example.data.model.StoreConfig
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
import com.example.ui.components.ProductCard
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftAlabaster
import com.example.ui.theme.SoftGoldContainer
import com.example.ui.viewmodel.CatalogFilterState
import com.example.ui.viewmodel.ProductSortOption
import com.example.util.DeliveryCalculator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopHomeScreen(
    productsState: UiState<List<Product>>,
    filteredProducts: List<Product>,
    filterState: CatalogFilterState,
    storeConfig: StoreConfig,
    coupons: List<Coupon>,
    userProfile: UserProfile?,
    wishlist: List<WishlistItem>,
    isShowcaseFallback: Boolean,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (ClothingCategory?) -> Unit,
    onSelectSize: (String?) -> Unit,
    onSelectColor: (String?) -> Unit,
    onSelectSort: (ProductSortOption) -> Unit,
    onClearFilters: () -> Unit,
    onApplyCoupon: (String) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onProductClick: (Product) -> Unit,
    onUpdatePinQuick: (String) -> Unit
) {
    var showFilters by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }

    val activePin = userProfile?.pinCode?.takeIf { it.isNotBlank() } ?: storeConfig.shopPinCode
    val deliveryCheck = remember(storeConfig, activePin, userProfile) {
        DeliveryCalculator.evaluateDelivery(
            config = storeConfig,
            pinCode = activePin,
            subtotal = storeConfig.freeDeliveryMinOrder,
            customerLat = userProfile?.lat,
            customerLng = userProfile?.lng
        )
    }

    val wishlistedIds = remember(wishlist) { wishlist.map { it.productId }.toSet() }
    val allSizes = listOf("S", "M", "L", "XL", "XXL")
    val popularColors = listOf("Obsidian Black", "Ivory", "Charcoal", "Sand Camel", "Midnight Navy", "Champagne")

    Column(modifier = Modifier.fillMaxSize()) {
        // Editorial Brand Header & Local PIN Indicator
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "FARAZ FASHION",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = storeConfig.shopAddress,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        color = if (deliveryCheck.isServiceable) EmeraldContainer else SoftGoldContainer,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .testTag("pin_selector_chip")
                            .clickable { showPinDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = "Delivery PIN Code",
                                tint = if (deliveryCheck.isServiceable) EmeraldSuccess else ObsidianBlack,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "PIN $activePin • ${storeConfig.deliveryRadiusKm.toInt()}km",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (deliveryCheck.isServiceable) EmeraldSuccess else ObsidianBlack
                            )
                        }
                    }
                }

                // Search & Filter Toggle Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = filterState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Search shirts, dresses, kurtas...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (filterState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("search_products_input")
                    )

                    Surface(
                        color = if (showFilters || filterState.selectedSize != null || filterState.selectedColor != null)
                            ObsidianBlack else SoftAlabaster,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("toggle_filters_button")
                            .clickable { showFilters = !showFilters }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.FilterList,
                                contentDescription = "Filter clothes",
                                tint = if (showFilters || filterState.selectedSize != null || filterState.selectedColor != null)
                                    PureWhite else ObsidianBlack
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = showFilters) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Filter by Size & Color", style = MaterialTheme.typography.labelLarge)
                            TextButton(onClick = onClearFilters) {
                                Text("Reset All")
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(allSizes) { sz ->
                                val selected = filterState.selectedSize == sz
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectSize(sz) },
                                    label = { Text(sz) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ObsidianBlack,
                                        selectedLabelColor = PureWhite
                                    )
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(popularColors) { clr ->
                                val selected = filterState.selectedColor == clr
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectColor(clr) },
                                    label = { Text(clr) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ObsidianBlack,
                                        selectedLabelColor = PureWhite
                                    )
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(ProductSortOption.entries) { sort ->
                                FilterChip(
                                    selected = filterState.sortOption == sort,
                                    onClick = { onSelectSort(sort) },
                                    label = { Text(sort.label) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (productsState is UiState.Loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 162.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (isShowcaseFallback) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Surface(
                            color = SoftGoldContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Curated Boutique Showcase — Orders sync live to Faraz Fashion.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ObsidianBlack,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Editorial Hero Banner
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(178.dp)
                            .clip(MaterialTheme.shapes.large)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_editorial),
                            contentDescription = "New Season Editorial Collection",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            ObsidianBlack.copy(alpha = 0.85f),
                                            ObsidianBlack.copy(alpha = 0.35f),
                                            ObsidianBlack.copy(alpha = 0.1f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = ChampagneGold,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "FREE DELIVERY ABOVE ${DeliveryCalculator.formatInr(storeConfig.freeDeliveryMinOrder)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ObsidianBlack,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "Autumn Atelier\nCollection",
                                style = MaterialTheme.typography.headlineMedium,
                                color = PureWhite
                            )
                            Text(
                                text = "Delivered in ${deliveryCheck.estimatedTime} within ${storeConfig.deliveryRadiusKm.toInt()} km",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.88f)
                            )
                        }
                    }
                }

                // Active Store Coupons Strip
                val activeCoupons = coupons.filter { it.active }
                if (activeCoupons.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(activeCoupons, key = { it.code }) { coupon ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = MaterialTheme.shapes.small,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, ChampagneGold),
                                    modifier = Modifier
                                        .testTag("coupon_banner_${coupon.code}")
                                        .clickable { onApplyCoupon(coupon.code) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.LocalOffer,
                                            contentDescription = null,
                                            tint = ChampagneGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "CODE: ${coupon.code}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = coupon.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Category Selector Pills (All / Men / Women / Kids)
                item(span = { GridItemSpan(maxLineSpan) }) {
                    val categories: List<Pair<ClothingCategory?, String>> = listOf(
                        null to "All Styles",
                        ClothingCategory.MEN to "Men",
                        ClothingCategory.WOMEN to "Women",
                        ClothingCategory.KIDS to "Kids"
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories) { (cat, title) ->
                            val selected = filterState.selectedCategory == cat
                            Surface(
                                color = if (selected) ObsidianBlack else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(50),
                                border = if (!selected) androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline
                                ) else null,
                                modifier = Modifier
                                    .testTag("category_chip_${cat?.name ?: "ALL"}")
                                    .clickable { onSelectCategory(cat) }
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }

                if (filteredProducts.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Checkroom,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(44.dp)
                            )
                            Text("No garments match your filters", style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = onClearFilters) {
                                Text("Clear Filters")
                            }
                        }
                    }
                } else {
                    items(filteredProducts, key = { it.id }) { product ->
                        ProductCard(
                            product = product,
                            isWishlisted = wishlistedIds.contains(product.id),
                            onToggleWishlist = { onToggleWishlist(product) },
                            onClick = { onProductClick(product) }
                        )
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        PinVerificationDialog(
            currentPin = activePin,
            storeConfig = storeConfig,
            onDismiss = { showPinDialog = false },
            onConfirmPin = { newPin ->
                onUpdatePinQuick(newPin)
                showPinDialog = false
            }
        )
    }
}

@Composable
private fun PinVerificationDialog(
    currentPin: String,
    storeConfig: StoreConfig,
    onDismiss: () -> Unit,
    onConfirmPin: (String) -> Unit
) {
    var pinInput by remember { mutableStateOf(currentPin) }
    val previewCheck = remember(pinInput, storeConfig) {
        DeliveryCalculator.evaluateDelivery(storeConfig, pinInput, storeConfig.freeDeliveryMinOrder)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Check Local Delivery PIN", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "We deliver within ${storeConfig.deliveryRadiusKm.toInt()} km of ${storeConfig.shopAddress} (Shop PIN ${storeConfig.shopPinCode}).",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) pinInput = it },
                    label = { Text("6-Digit PIN Code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    color = if (previewCheck.isServiceable) EmeraldContainer else SoftGoldContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = previewCheck.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (previewCheck.isServiceable) EmeraldSuccess else ObsidianBlack,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmPin(pinInput) },
                enabled = pinInput.length == 6
            ) {
                Text("Save PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
