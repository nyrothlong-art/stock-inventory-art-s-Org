package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.model.DeliverySubTab
import com.example.model.InventoryItem
import com.example.model.InventoryStatus
import com.example.model.WorkspaceConfig
import com.example.ui.components.CameraBarcodeScanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.GlassCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCyberColors
import com.example.util.AppStrings

@Composable
fun DeliveryScreen(
    strings: AppStrings,
    config: WorkspaceConfig,
    subTab: DeliverySubTab,
    items: List<InventoryItem>,
    onSelectSubTab: (DeliverySubTab) -> Unit,
    onDeliveryScan: (code: String, subTab: DeliverySubTab, carrier: String, photoBase64: String?) -> Unit
) {
    val cyber = LocalCyberColors.current
    var selectedCarrier by remember(config.deliveryCarriers) {
        mutableStateOf(config.deliveryCarriers.firstOrNull() ?: "Motor")
    }
    var manualCode by remember { mutableStateOf("") }

    val recentDeliveryItems = remember(items, subTab) {
        val target = if (subTab == DeliverySubTab.DISPATCH) {
            InventoryStatus.DISPATCHED.wireValue
        } else {
            InventoryStatus.DELIVERED.wireValue
        }
        items.filter { it.status == target }.take(15)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sub-Tab Switcher: Dispatch vs Delivered
        GlassCard(borderColor = cyber.glassBorder) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SubTabPill(
                    label = strings.deliveryDispatchTab,
                    icon = Icons.Rounded.LocalShipping,
                    selected = subTab == DeliverySubTab.DISPATCH,
                    accent = cyber.cyanAccent,
                    onClick = { onSelectSubTab(DeliverySubTab.DISPATCH) },
                    modifier = Modifier.weight(1f).testTag("delivery_subtab_dispatch")
                )
                SubTabPill(
                    label = strings.deliveryDeliveredTab,
                    icon = Icons.Rounded.CheckCircle,
                    selected = subTab == DeliverySubTab.DELIVERED,
                    accent = cyber.indigoAccent,
                    onClick = { onSelectSubTab(DeliverySubTab.DELIVERED) },
                    modifier = Modifier.weight(1f).testTag("delivery_subtab_delivered")
                )
            }

            if (subTab == DeliverySubTab.DISPATCH) {
                Spacer(Modifier.height(10.dp))
                Text(strings.selectCarrier, style = MaterialTheme.typography.labelMedium, color = cyber.textSecondary)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    config.deliveryCarriers.forEach { carrier ->
                        FilterChip(
                            selected = carrier == selectedCarrier,
                            onClick = { selectedCarrier = carrier },
                            label = { Text(carrier, fontWeight = FontWeight.SemiBold) }
                        )
                    }
                }
            }
        }

        CameraBarcodeScanner(
            strings = strings,
            captureSnapshot = true,
            onBarcodeScanned = { code, photo ->
                onDeliveryScan(code, subTab, selectedCarrier, photo)
            }
        )

        GlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = manualCode,
                    onValueChange = { manualCode = it },
                    placeholder = { Text(strings.manualTrackingHint) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (manualCode.isNotBlank()) {
                                onDeliveryScan(manualCode.trim(), subTab, selectedCarrier, null)
                                manualCode = ""
                            }
                        }
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = cyber.cyanAccent,
                        unfocusedBorderColor = cyber.subtleBorder
                    ),
                    modifier = Modifier.weight(1f).testTag("delivery_manual_input")
                )
                Button(
                    onClick = {
                        if (manualCode.isNotBlank()) {
                            onDeliveryScan(manualCode.trim(), subTab, selectedCarrier, null)
                            manualCode = ""
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cyber.cyanAccent,
                        contentColor = Color(0xFF042029)
                    ),
                    modifier = Modifier.height(54.dp).testTag("delivery_manual_submit")
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = strings.submitScan)
                }
            }
        }

        // Recent Delivery Feed
        recentDeliveryItems.forEach { item ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cyber.glassSurface,
                border = BorderStroke(1.dp, cyber.subtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            item.trackingCode,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${item.carrier.ifBlank { "-" }} • ${item.dispatchTime ?: item.deliveredTime ?: item.inTime}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cyber.textSecondary
                        )
                    }
                    StatusPill(statusWire = item.status, strings = strings)
                }
            }
        }
    }
}

@Composable
private fun SubTabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else LocalCyberColors.current.glassSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) accent else LocalCyberColors.current.subtleBorder),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) accent else LocalCyberColors.current.textSecondary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accent else LocalCyberColors.current.textSecondary,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
