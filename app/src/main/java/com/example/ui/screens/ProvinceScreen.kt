package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.ProvinceShipment
import com.example.model.WorkspaceConfig
import com.example.ui.components.CameraBarcodeScanner
import com.example.ui.theme.GlassCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCyberColors
import com.example.util.AppStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProvinceScreen(
    strings: AppStrings,
    config: WorkspaceConfig,
    shipments: List<ProvinceShipment>,
    onSaveShipment: (
        company: String,
        receiverPhone: String,
        senderPhone: String,
        destination: String,
        trackingCodes: List<String>,
        onSaved: (ProvinceShipment) -> Unit
    ) -> Unit,
    onOpenReceipt: (ProvinceShipment) -> Unit
) {
    val cyber = LocalCyberColors.current
    var selectedCompany by remember(config.provincialCompanies) {
        mutableStateOf(config.provincialCompanies.firstOrNull() ?: "VET")
    }
    var receiverPhone by remember { mutableStateOf("") }
    var senderPhone by remember { mutableStateOf("") }
    var destination by remember { mutableStateOf("") }
    var manualTracking by remember { mutableStateOf("") }
    val batchCodes = remember { mutableStateListOf<String>() }

    fun addCode(code: String) {
        val clean = code.trim()
        if (clean.isNotBlank() && !batchCodes.any { it.equals(clean, ignoreCase = true) }) {
            batchCodes.add(clean)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassCard(borderColor = cyber.glassBorder) {
            Text(strings.provinceCompanyLabel, style = MaterialTheme.typography.labelMedium, color = cyber.textSecondary)
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                config.provincialCompanies.forEach { comp ->
                    FilterChip(
                        selected = comp == selectedCompany,
                        onClick = { selectedCompany = comp },
                        label = { Text(comp, fontWeight = FontWeight.Bold) }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = receiverPhone,
                    onValueChange = { receiverPhone = it },
                    label = { Text(strings.receiverPhoneLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("province_receiver_phone")
                )
                OutlinedTextField(
                    value = senderPhone,
                    onValueChange = { senderPhone = it },
                    label = { Text(strings.senderPhoneLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("province_sender_phone")
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = destination,
                onValueChange = { destination = it },
                label = { Text(strings.destinationLabel) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("province_destination_input")
            )
        }

        // Continuous Batch Scanner
        CameraBarcodeScanner(
            strings = strings,
            captureSnapshot = false,
            onBarcodeScanned = { code, _ -> addCode(code) }
        )

        GlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = manualTracking,
                    onValueChange = { manualTracking = it },
                    placeholder = { Text(strings.manualTrackingHint) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            addCode(manualTracking)
                            manualTracking = ""
                        }
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("province_manual_tracking")
                )
                Button(
                    onClick = {
                        addCode(manualTracking)
                        manualTracking = ""
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = cyber.cyanAccent, contentColor = Color(0xFF042029)),
                    modifier = Modifier.height(52.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add")
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${strings.scannedPackagesCount}: ${batchCodes.size}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = cyber.purpleAccent
                )
                if (batchCodes.isNotEmpty()) {
                    OutlinedButton(onClick = { batchCodes.clear() }, shape = RoundedCornerShape(10.dp)) {
                        Text("Clear")
                    }
                }
            }

            if (batchCodes.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    batchCodes.forEach { code ->
                        InputChip(
                            selected = true,
                            onClick = { batchCodes.remove(code) },
                            label = { Text(code, fontFamily = JetBrainsMonoFamily) },
                            trailingIcon = {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp))
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    val codesSnapshot = batchCodes.toList()
                    onSaveShipment(
                        selectedCompany,
                        receiverPhone,
                        senderPhone,
                        destination,
                        codesSnapshot
                    ) { saved ->
                        batchCodes.clear()
                        receiverPhone = ""
                        senderPhone = ""
                        destination = ""
                        onOpenReceipt(saved)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = cyber.purpleAccent,
                    contentColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("province_save_print_btn")
            ) {
                Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.saveAndPrintReceipt, fontWeight = FontWeight.Bold)
            }
        }

        // Past Provincial Shipments
        shipments.take(12).forEach { ship ->
            Surface(
                onClick = { onOpenReceipt(ship) },
                shape = RoundedCornerShape(16.dp),
                color = cyber.glassSurface,
                border = BorderStroke(1.dp, cyber.subtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cyber.purpleAccent.copy(alpha = 0.16f),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            tint = cyber.purpleAccent,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${ship.company} → ${ship.destination}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${ship.receiverPhone} • ${ship.packageCount} pkgs • ${ship.createdDate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cyber.textSecondary
                        )
                    }
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = "Open Receipt", tint = cyber.cyanAccent)
                }
            }
        }
    }
}
