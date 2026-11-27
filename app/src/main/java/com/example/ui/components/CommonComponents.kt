package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftAlabaster
import com.example.ui.theme.SoftGoldContainer
import com.example.util.DeliveryCalculator
import com.example.util.ImageUtils

@Composable
fun ProductImage(
    imageUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val drawableRes = remember(imageUrl) { ImageUtils.resolveDrawableRes(imageUrl) }
    val decodedBitmap = remember(imageUrl) {
        if (imageUrl.startsWith("data:image")) ImageUtils.decodeBase64Bitmap(imageUrl) else null
    }

    Box(
        modifier = modifier.background(SoftAlabaster),
        contentAlignment = Alignment.Center
    ) {
        when {
            drawableRes != null -> {
                Image(
                    painter = painterResource(id = drawableRes),
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = contentScale
                )
            }
            decodedBitmap != null -> {
                Image(
                    bitmap = decodedBitmap.asImageBitmap(),
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = contentScale
                )
            }
            imageUrl.startsWith("http://") || imageUrl.startsWith("https://") -> {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = contentScale
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Outlined.Checkroom,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

fun colorSwatchFor(name: String): Color {
    val lower = name.lowercase()
    return when {
        "black" in lower || "noir" in lower -> Color(0xFF121215)
        "ivory" in lower || "cream" in lower || "white" in lower -> Color(0xFFF6F2E8)
        "charcoal" in lower || "grey" in lower || "gray" in lower -> Color(0xFF4A4B52)
        "camel" in lower || "beige" in lower || "sand" in lower || "khaki" in lower -> Color(0xFFC39B6B)
        "gold" in lower || "champagne" in lower -> Color(0xFFD4AF5A)
        "navy" in lower || "blue" in lower || "denim" in lower -> Color(0xFF1F3456)
        "emerald" in lower || "green" in lower || "olive" in lower -> Color(0xFF285943)
        "rose" in lower || "pink" in lower || "maroon" in lower || "burgundy" in lower -> Color(0xFF8C3B4A)
        "red" in lower || "crimson" in lower -> Color(0xFFA62626)
        else -> Color(0xFF8D857B)
    }
}

@Composable
fun ProductCard(
    product: Product,
    isWishlisted: Boolean,
    onToggleWishlist: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val discountPct = product.discountPercent()
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("product_card_${product.id}")
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.85f)
            ) {
                ProductImage(
                    imageUrl = product.imageUrl,
                    contentDescription = product.name,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                )

                if (discountPct > 0) {
                    Surface(
                        color = ObsidianBlack,
                        contentColor = PureWhite,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "-$discountPct%",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onToggleWishlist,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("wishlist_toggle_${product.id}")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = PureWhite.copy(alpha = 0.88f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (isWishlisted) "Remove from wishlist" else "Add to wishlist",
                                tint = if (isWishlisted) CrimsonError else ObsidianBlack,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (product.stock <= 0L) {
                    Surface(
                        color = CrimsonContainer.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "OUT OF STOCK",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrimsonError,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                } else if (product.stock <= 5L) {
                    Surface(
                        color = SoftGoldContainer.copy(alpha = 0.95f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "Only ${product.stock} left",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianBlack,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = product.subCategory.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = DeliveryCalculator.formatInr(product.price),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (product.originalPrice > product.price) {
                        Text(
                            text = DeliveryCalculator.formatInr(product.originalPrice),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    product.colors.take(4).forEach { colorName ->
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(colorSwatchFor(colorName))
                                .border(0.75.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = product.sizes.joinToString("·"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun OrderStatusStepper(status: OrderStatus, modifier: Modifier = Modifier) {
    if (status == OrderStatus.REJECTED || status == OrderStatus.CANCELLED) {
        Surface(
            color = CrimsonContainer,
            shape = MaterialTheme.shapes.small,
            modifier = modifier.fillMaxWidth()
        ) {
            Text(
                text = if (status == OrderStatus.REJECTED) "Order Rejected by Store" else "Order Cancelled",
                style = MaterialTheme.typography.labelLarge,
                color = CrimsonError,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
        return
    }

    val steps = listOf(
        OrderStatus.PLACED to "Placed",
        OrderStatus.ACCEPTED to "Accepted",
        OrderStatus.PACKED to "Packed",
        OrderStatus.OUT_FOR_DELIVERY to "On Way",
        OrderStatus.DELIVERED to "Delivered"
    )
    val activeIdx = status.stepIndex.coerceIn(0, 4)

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .padding(horizontal = 18.dp)
                    .height(4.dp)
            ) {
                val trackY = size.height / 2f
                drawLine(
                    color = Color(0xFFE0DDD5),
                    start = Offset(0f, trackY),
                    end = Offset(size.width, trackY),
                    strokeWidth = 6f
                )
                val progressFraction = activeIdx / 4f
                drawLine(
                    color = EmeraldSuccess,
                    start = Offset(0f, trackY),
                    end = Offset(size.width * progressFraction, trackY),
                    strokeWidth = 6f
                )
            }
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                steps.forEachIndexed { idx, _ ->
                    val completed = idx <= activeIdx
                    val current = idx == activeIdx
                    Surface(
                        shape = CircleShape,
                        color = when {
                            completed -> EmeraldSuccess
                            else -> SoftAlabaster
                        },
                        border = if (current) {
                            androidx.compose.foundation.BorderStroke(2.dp, ChampagneGold)
                        } else null,
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (completed) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = PureWhite,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            steps.forEachIndexed { idx, (_, shortLabel) ->
                Text(
                    text = shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (idx <= activeIdx) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (idx == activeIdx) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    isSuccess: Boolean = false,
    isWarning: Boolean = false,
    isError: Boolean = false
) {
    val (bg, fg) = when {
        isSuccess -> EmeraldContainer to EmeraldSuccess
        isError -> CrimsonContainer to CrimsonError
        isWarning -> SoftGoldContainer to ObsidianBlack
        else -> SoftAlabaster to ObsidianBlack
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
