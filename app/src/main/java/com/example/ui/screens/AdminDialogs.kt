package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ClothingCategory
import com.example.data.model.Coupon
import com.example.data.model.DiscountType
import com.example.data.model.Product
import com.example.ui.components.ProductImage
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.util.ImageUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductEditorDialog(
    initialProduct: Product?,
    onDismiss: () -> Unit,
    onSave: (Product, isNew: Boolean) -> Unit
) {
    val context = LocalContext.current
    val isNew = initialProduct == null

    var name by remember { mutableStateOf(initialProduct?.name ?: "") }
    var description by remember { mutableStateOf(initialProduct?.description ?: "") }
    var category by remember { mutableStateOf(ClothingCategory.fromRaw(initialProduct?.category)) }
    var subCategory by remember { mutableStateOf(initialProduct?.subCategory ?: "Apparel") }
    var priceText by remember { mutableStateOf(initialProduct?.price?.toInt()?.toString() ?: "") }
    var mrpText by remember { mutableStateOf(initialProduct?.originalPrice?.toInt()?.toString() ?: "") }
    var stockText by remember { mutableStateOf(initialProduct?.stock?.toString() ?: "15") }
    var selectedSizes by remember {
        mutableStateOf(initialProduct?.sizes?.toSet() ?: setOf("S", "M", "L", "XL"))
    }
    var colorsText by remember {
        mutableStateOf(initialProduct?.colors?.joinToString(", ") ?: "Obsidian Black, Ivory")
    }
    var imageUrl by remember {
        mutableStateOf(
            initialProduct?.imageUrl?.ifBlank { "drawable://img_cat_men" } ?: "drawable://img_cat_men"
        )
    }
    var featured by remember { mutableStateOf(initialProduct?.featured ?: true) }
    var active by remember { mutableStateOf(initialProduct?.active ?: true) }
    var photoStatus by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker per Google Play Policy
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = ImageUtils.compressUriToDataUri(context, uri)
            if (encoded != null && encoded.length <= 290_000) {
                imageUrl = encoded
                photoStatus = "Photo attached and optimized for cloud sync."
            } else {
                photoStatus = "Photo was too large or unreadable; try another image."
            }
        }
    }

    val priceVal = priceText.toDoubleOrNull() ?: 0.0
    val mrpVal = (mrpText.toDoubleOrNull() ?: priceVal).coerceAtLeast(priceVal)
    val stockVal = stockText.toLongOrNull() ?: 0L
    val parsedColors = colorsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("Obsidian Black") }
    val valid = name.trim().length >= 2 && priceVal > 0.0 && selectedSizes.isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isNew) "Add New Clothing Item" else "Edit Garment",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProductImage(
                        imageUrl = imageUrl,
                        contentDescription = "Garment preview",
                        modifier = Modifier
                            .size(74.dp)
                            .clip(MaterialTheme.shapes.small)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("pick_product_photo_button")
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pick Photo")
                        }
                        if (photoStatus != null) {
                            Text(photoStatus.orEmpty(), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // Quick studio presets
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "Men Studio" to "drawable://img_cat_men",
                        "Women Studio" to "drawable://img_cat_women",
                        "Kids Studio" to "drawable://img_cat_kids",
                        "Atelier Rack" to "drawable://img_hero_editorial"
                    ).forEach { (label, preset) ->
                        FilterChip(
                            selected = imageUrl == preset,
                            onClick = { imageUrl = preset },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_product_name_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Fabric & Fit Description") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Category", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClothingCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ObsidianBlack,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = subCategory,
                    onValueChange = { subCategory = it },
                    label = { Text("Subcategory (e.g. Shirts, Dresses)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { if (it.all { c -> c.isDigit() }) priceText = it },
                        label = { Text("Price (₹)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("admin_product_price_input")
                    )
                    OutlinedTextField(
                        value = mrpText,
                        onValueChange = { if (it.all { c -> c.isDigit() }) mrpText = it },
                        label = { Text("MRP (₹)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = stockText,
                    onValueChange = { if (it.all { c -> c.isDigit() }) stockText = it },
                    label = { Text("Available Stock Units") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_product_stock_input")
                )

                Text("Available Sizes", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("S", "M", "L", "XL", "XXL").forEach { sz ->
                        val picked = selectedSizes.contains(sz)
                        Surface(
                            color = if (picked) ObsidianBlack else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            shape = MaterialTheme.shapes.extraSmall,
                            modifier = Modifier
                                .size(width = 48.dp, height = 40.dp)
                                .clickable {
                                    selectedSizes = if (picked && selectedSizes.size > 1) {
                                        selectedSizes - sz
                                    } else {
                                        selectedSizes + sz
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(sz, color = if (picked) PureWhite else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = colorsText,
                    onValueChange = { colorsText = it },
                    label = { Text("Colors (comma-separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Featured on Home")
                    Switch(checked = featured, onCheckedChange = { featured = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Visible to Shoppers")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val model = (initialProduct ?: Product()).copy(
                        name = name.trim(),
                        description = description.trim(),
                        category = category.name,
                        subCategory = subCategory.trim().ifBlank { "Apparel" },
                        price = priceVal,
                        originalPrice = mrpVal,
                        sizes = listOf("S", "M", "L", "XL", "XXL").filter { selectedSizes.contains(it) },
                        colors = parsedColors,
                        stock = stockVal,
                        imageUrl = imageUrl,
                        featured = featured,
                        active = active
                    )
                    onSave(model, isNew)
                },
                enabled = valid,
                colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = PureWhite),
                modifier = Modifier.testTag("save_product_dialog_button")
            ) {
                Text(if (isNew) "Add Product" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CouponEditorDialog(
    onDismiss: () -> Unit,
    onSave: (Coupon) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var discountType by remember { mutableStateOf(DiscountType.PERCENT) }
    var valueText by remember { mutableStateOf("15") }
    var minOrderText by remember { mutableStateOf("999") }

    val valueNum = valueText.toDoubleOrNull() ?: 0.0
    val minOrderNum = minOrderText.toDoubleOrNull() ?: 0.0
    val valid = code.trim().length >= 3 && valueNum > 0.0 &&
        (discountType != DiscountType.PERCENT || valueNum <= 90.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Discount Coupon", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '_' } },
                    label = { Text("Coupon Code (e.g. EID20)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("coupon_editor_code")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Offer Description") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DiscountType.entries.forEach { type ->
                        FilterChip(
                            selected = discountType == type,
                            onClick = { discountType = type },
                            label = { Text(type.label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = valueText,
                        onValueChange = { if (it.all { c -> c.isDigit() }) valueText = it },
                        label = { Text(if (discountType == DiscountType.PERCENT) "Discount %" else "Flat ₹") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minOrderText,
                        onValueChange = { if (it.all { c -> c.isDigit() }) minOrderText = it },
                        label = { Text("Min Order ₹") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        Coupon(
                            id = code.trim().uppercase(),
                            code = code.trim().uppercase(),
                            description = description.trim().ifBlank { "Special Faraz Fashion offer" },
                            discountType = discountType.name,
                            discountValue = valueNum,
                            minOrderAmount = minOrderNum,
                            active = true
                        )
                    )
                },
                enabled = valid,
                colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = PureWhite),
                modifier = Modifier.testTag("save_coupon_dialog_button")
            ) {
                Text("Create Coupon")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
