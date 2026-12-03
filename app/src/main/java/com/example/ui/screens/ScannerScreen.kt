package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.model.InventoryItem
import com.example.model.ScanMode
import com.example.model.StaffMember
import com.example.model.WorkspaceConfig
import com.example.ui.components.Base64Thumbnail
import com.example.ui.components.BranchSelectorChips
import com.example.ui.components.CameraBarcodeScanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.GlassCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCyberColors
import com.example.util.AppStrings

@Composable
fun ScannerScreen(
    strings: AppStrings,
    config: WorkspaceConfig,
    operator: StaffMember,
    scanMode: ScanMode,
    selectedBranch: String,
    lastScannedItem: InventoryItem?,
    onSetScanMode: (ScanMode) -> Unit,
    onSelectBranch: (String) -> Unit,
    onScanSubmitted: (code: String, photoBase64: String?) -> Unit,
    onOpenItemDetail: (InventoryItem) -> Unit
) {
    val cyber = LocalCyberColors.current
    var manualTracking by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Dual Mode Toggle: IN vs OUT
        GlassCard(borderColor = cyber.glassBorder) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModeButton(
                    title = strings.scanIn,
                    icon = Icons.Rounded.ArrowDownward,
                    selected = scanMode == ScanMode.IN,
                    accent = cyber.emeraldAccent,
                    onClick = { onSetScanMode(ScanMode.IN) },
                    modifier = Modifier.weight(1f).testTag("scan_mode_in_btn")
                )
                ModeButton(
                    title = strings.scanOut,
                    icon = Icons.Rounded.ArrowUpward,
                    selected = scanMode == ScanMode.OUT,
                    accent = cyber.amberAccent,
                    onClick = { onSetScanMode(ScanMode.OUT) },
                    modifier = Modifier.weight(1f).testTag("scan_mode_out_btn")
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = strings.branchLabel,
                style = MaterialTheme.typography.labelMedium,
                color = cyber.textSecondary
            )
            Spacer(Modifier.height(4.dp))
            BranchSelectorChips(
                branches = config.branches,
                selectedBranch = selectedBranch,
                lockedBranch = if (operator.isAdminRole) null else operator.branch,
                onSelectBranch = onSelectBranch
            )
        }

        // CameraX Continuous QR/Barcode Scanner with 2.0x Auto-Zoom & Snapshot
        CameraBarcodeScanner(
            strings = strings,
            captureSnapshot = true,
            onBarcodeScanned = { code, photoB64 ->
                onScanSubmitted(code, photoB64)
            }
        )

        // Manual / USB HID Scanner Input
        GlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = manualTracking,
                    onValueChange = { manualTracking = it },
                    placeholder = { Text(strings.manualTrackingHint, style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = cyber.cyanAccent)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (manualTracking.isNotBlank()) {
                                onScanSubmitted(manualTracking.trim(), null)
                                manualTracking = ""
                            }
                        }
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = cyber.cyanAccent,
                        unfocusedBorderColor = cyber.subtleBorder
                    ),
                    modifier = Modifier.weight(1f).testTag("manual_tracking_input")
                )

                Button(
                    onClick = {
                        if (manualTracking.isNotBlank()) {
                            onScanSubmitted(manualTracking.trim(), null)
                            manualTracking = ""
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cyber.cyanAccent,
                        contentColor = Color(0xFF042029)
                    ),
                    modifier = Modifier.height(54.dp).testTag("manual_tracking_submit")
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = strings.submitScan, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Last Scanned Pulse Card
        AnimatedVisibility(
            visible = lastScannedItem != null,
            enter = fadeIn() + scaleIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
        ) {
            if (lastScannedItem != null) {
                GlassCard(
                    borderColor = cyber.cyanAccent.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Base64Thumbnail(photoBase64 = lastScannedItem.photoBase64, size = 56.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.lastScanned,
                                style = MaterialTheme.typography.labelMedium,
                                color = cyber.cyanAccent
                            )
                            Text(
                                text = lastScannedItem.trackingCode,
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill(statusWire = lastScannedItem.status, strings = strings)
                                Text(
                                    text = lastScannedItem.branch,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cyber.textSecondary,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                            }
                        }
                        Button(
                            onClick = { onOpenItemDetail(lastScannedItem) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cyber.glassSurfaceElevated,
                                contentColor = cyber.cyanAccent
                            ),
                            modifier = Modifier.testTag("last_scanned_detail_btn")
                        ) {
                            Text(strings.viewDetails, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ModeButton(
    title: String,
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
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else LocalCyberColors.current.subtleBorder
        ),
        modifier = modifier.height(50.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) accent else LocalCyberColors.current.textSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accent else LocalCyberColors.current.textSecondary,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
