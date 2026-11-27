package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Product
import com.example.data.model.WishlistItem
import com.example.ui.components.ProductImage
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.util.DeliveryCalculator

@Composable
fun WishlistScreen(
    wishlist: List<WishlistItem>,
    products: List<Product>,
    onProductClick: (Product) -> Unit,
    onMoveToBag: (Product) -> Unit,
    onRemoveWishlist: (Product) -> Unit
) {
    if (wishlist.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.FavoriteBorder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(60.dp)
            )
            Spacer(Modifier.height(14.dp))
            Text("Your Wishlist is Empty", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Tap the heart icon on any garment to save it for later.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Saved Wishlist (${wishlist.size})", style = MaterialTheme.typography.headlineMedium)
        }
        items(wishlist, key = { it.id }) { wish ->
            val matchedProduct = products.firstOrNull { it.id == wish.productId }
                ?: Product(
                    id = wish.productId,
                    name = wish.productName,
                    price = wish.price,
                    originalPrice = wish.price,
                    imageUrl = wish.imageUrl,
                    category = wish.category,
                    stock = 1L
                )

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onProductClick(matchedProduct) }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProductImage(
                        imageUrl = wish.imageUrl,
                        contentDescription = wish.productName,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(MaterialTheme.shapes.small)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(wish.productName, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = DeliveryCalculator.formatInr(wish.price),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Button(
                            onClick = { onMoveToBag(matchedProduct) },
                            colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = PureWhite),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("wishlist_add_bag_${wish.productId}")
                        ) {
                            Text("Move to Bag", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    IconButton(onClick = { onRemoveWishlist(matchedProduct) }) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove from wishlist")
                    }
                }
            }
        }
    }
}
