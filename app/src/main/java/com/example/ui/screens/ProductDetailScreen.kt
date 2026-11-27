package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.ClothingCategory
import com.example.data.model.Product
import com.example.data.model.StoreConfig
import com.example.data.model.UserProfile
import com.example.ui.components.ProductImage
import com.example.ui.components.StatusPill
import com.example.ui.components.colorSwatchFor
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.util.DeliveryCalculator

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductDetailScreen(
    product: Product,
    isWishlisted: Boolean,
    storeConfig: StoreConfig,
    userProfile: UserProfile?,
    onBack: () -> Unit,
    onToggleWishlist: () -> Unit,
    onAddToCart: (size: String, color: String) -> Unit,
    onBuyNow: (size: String, color: String) -> Unit
) {
    BackHandler(onBack = onBack)

    val availableSizes = product.sizes.ifEmpty { listOf("S", "M", "L", "XL", "XXL") }
    val availableColors = product.colors.ifEmpty { listOf("Obsidian Black") }

    var selectedSize by remember(product.id) { mutableStateOf(availableSizes.first()) }
    var selectedColor by remember(product.id) { mutableStateOf(availableColors.first()) }

    val pinToCheck = userProfile?.pinCode?.takeIf { it.isNotBlank() } ?: storeConfig.shopPinCode
    val deliveryInfo = remember(storeConfig, pinToCheck, product.price) {
        DeliveryCalculator.evaluateDelivery(
            config = storeConfig,
            pinCode = pinToCheck,
            subtotal = product.price,
            customerLat = userProfile?.lat,
            customerLng = userProfile?.lng
        )
    }

    Scaffold(
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { onAddToCart(selectedSize, selectedColor) },
                        enabled = product.stock > 0L,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("add_to_cart_button")
                    ) {
                        Icon(Icons.Filled.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Add to Bag", style = MaterialTheme.typography.labelLarge)
                    }

                    Button(
                        onClick = { onBuyNow(selectedSize, selectedColor) },
                        enabled = product.stock > 0L,
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ObsidianBlack,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("buy_now_button")
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Buy Now", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.95f)
            ) {
                ProductImage(
                    imageUrl = product.imageUrl,
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = CircleShape,
                        color = PureWhite.copy(alpha = 0.9f),
                        shadowElevation = 2.dp
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = ObsidianBlack
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = PureWhite.copy(alpha = 0.9f),
                        shadowElevation = 2.dp
                    ) {
                        IconButton(
                            onClick = onToggleWishlist,
                            modifier = Modifier.testTag("detail_wishlist_button")
                        ) {
                            Icon(
                                imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Toggle wishlist",
                                tint = if (isWishlisted) MaterialTheme.colorScheme.error else ObsidianBlack
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill(text = "${ClothingCategory.fromRaw(product.category).label} • ${product.subCategory}")
                    if (product.stock > 0L) {
                        StatusPill(text = "In Stock (${product.stock})", isSuccess = true)
                    } else {
                        StatusPill(text = "Out of Stock", isError = true)
                    }
                }

                Text(
                    text = product.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = DeliveryCalculator.formatInr(product.price),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    if (product.originalPrice > product.price) {
                        Text(
                            text = DeliveryCalculator.formatInr(product.originalPrice),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = TextDecoration.LineThrough
                        )
                        StatusPill(text = "${product.discountPercent()}% OFF", isWarning = true)
                    }
                }

                HorizontalDivider()

                // Size Selector: S, M, L, XL, XXL
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Select Size: $selectedSize",
                        style = MaterialTheme.typography.titleSmall
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("S", "M", "L", "XL", "XXL").forEach { sizeOption ->
                            val isAvailable = availableSizes.any { it.equals(sizeOption, ignoreCase = true) }
                            val isSelected = selectedSize.equals(sizeOption, ignoreCase = true)
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = when {
                                    isSelected -> ObsidianBlack
                                    isAvailable -> MaterialTheme.colorScheme.surface
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) ObsidianBlack else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .size(width = 56.dp, height = 48.dp)
                                    .testTag("size_option_$sizeOption")
                                    .clickable(enabled = isAvailable) { selectedSize = sizeOption }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = sizeOption,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = when {
                                            isSelected -> PureWhite
                                            isAvailable -> MaterialTheme.colorScheme.onSurface
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                        },
                                        textDecoration = if (!isAvailable) TextDecoration.LineThrough else null
                                    )
                                }
                            }
                        }
                    }
                }

                // Color Selector
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Select Color: $selectedColor",
                        style = MaterialTheme.typography.titleSmall
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableColors.forEach { colorName ->
                            val isSelected = selectedColor == colorName
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isSelected) ObsidianBlack else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) ObsidianBlack else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("color_option_$colorName")
                                    .clickable { selectedColor = colorName }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(colorSwatchFor(colorName))
                                            .border(1.dp, PureWhite.copy(alpha = 0.7f), CircleShape)
                                    )
                                    Text(
                                        text = colorName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) PureWhite else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Local Delivery Promise Card
                Surface(
                    color = EmeraldContainer.copy(alpha = 0.7f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalShipping,
                            contentDescription = null,
                            tint = EmeraldSuccess
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Local Delivery to PIN $pinToCheck • Est. ${deliveryInfo.estimatedTime}",
                                style = MaterialTheme.typography.titleSmall,
                                color = EmeraldSuccess
                            )
                            Text(
                                text = if (deliveryInfo.isFreeDelivery)
                                    "Qualifies for FREE delivery!"
                                else
                                    "Delivery ${DeliveryCalculator.formatInr(storeConfig.baseDeliveryFee)} • Free above ${DeliveryCalculator.formatInr(storeConfig.freeDeliveryMinOrder)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ObsidianBlack
                            )
                        }
                    }
                }

                // Description
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Atelier Notes & Fabric", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = product.description.ifBlank { "Tailored local boutique craftsmanship from Faraz Fashion." },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
