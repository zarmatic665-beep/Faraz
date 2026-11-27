package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.StoreConfig
import com.example.data.model.UserProfile
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftGoldContainer
import com.example.util.DeliveryCalculator

@Composable
fun ProfileScreen(
    userEmail: String,
    userProfile: UserProfile?,
    storeConfig: StoreConfig,
    isAdmin: Boolean,
    onSaveProfile: (name: String, phone: String, address: String, landmark: String, pin: String) -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onSignOut: () -> Unit
) {
    var displayName by remember(userProfile?.displayName) { mutableStateOf(userProfile?.displayName ?: "") }
    var phoneNumber by remember(userProfile?.phoneNumber) { mutableStateOf(userProfile?.phoneNumber ?: "") }
    var addressLine by remember(userProfile?.addressLine) { mutableStateOf(userProfile?.addressLine ?: "") }
    var landmark by remember(userProfile?.landmark) { mutableStateOf(userProfile?.landmark ?: "") }
    var pinCode by remember(userProfile?.pinCode) { mutableStateOf(userProfile?.pinCode ?: "") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Account & Delivery Profile", style = MaterialTheme.typography.headlineMedium)
        }

        // Shop Owner Admin Entry Card
        if (isAdmin) {
            item {
                Surface(
                    color = ObsidianBlack,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = ChampagneGold)
                            Text(
                                text = "Shop Owner Admin Access",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                        }
                        Text(
                            text = "Manage clothing inventory, upload product photos, accept/reject incoming orders, view sales reports, and configure local delivery radius.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.8f)
                        )
                        Button(
                            onClick = onOpenAdminDashboard,
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = ObsidianBlack),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_admin_dashboard_button")
                        ) {
                            Text("Open Admin Dashboard", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Customer Contact & Address Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Customer Details", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(text = if (isAdmin) "Owner" else "Verified")
                    }

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = { if (it.length <= 15) phoneNumber = it },
                        label = { Text("Mobile Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = addressLine,
                        onValueChange = { addressLine = it },
                        label = { Text("Delivery Address") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = landmark,
                        onValueChange = { landmark = it },
                        label = { Text("Landmark") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pinCode,
                        onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) pinCode = it },
                        label = { Text("6-Digit PIN Code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = { onSaveProfile(displayName, phoneNumber, addressLine, landmark, pinCode) },
                        colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = PureWhite),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_profile_button")
                    ) {
                        Text("Save Delivery Details")
                    }
                }
            }
        }

        // Physical Boutique Store Info Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SoftGoldContainer.copy(alpha = 0.5f)),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Storefront, contentDescription = null, tint = ObsidianBlack)
                        Text(storeConfig.shopName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    Text(storeConfig.shopAddress, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "Shop PIN: ${storeConfig.shopPinCode} • Local Radius: ${storeConfig.deliveryRadiusKm.toInt()} km",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Delivery Fee: ${DeliveryCalculator.formatInr(storeConfig.baseDeliveryFee)} (Free above ${DeliveryCalculator.formatInr(storeConfig.freeDeliveryMinOrder)})",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
