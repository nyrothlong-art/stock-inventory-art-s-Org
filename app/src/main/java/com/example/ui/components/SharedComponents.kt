package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.InventoryItem
import com.example.model.InventoryStatus
import com.example.model.ProvinceShipment
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCyberColors
import com.example.util.AppStrings
import com.example.util.BarcodeGenerator
import com.example.util.ImageHelper
import com.example.util.PrintAndExportHelper

@Composable
fun StatusPill(
    statusWire: String,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val cyber = LocalCyberColors.current
    val status = InventoryStatus.fromWire(statusWire)
    val (label, color) = when (status) {
        InventoryStatus.IN_STOCK -> strings.statusInStock to cyber.emeraldAccent
        InventoryStatus.OPENED -> strings.statusOpened to cyber.amberAccent
        InventoryStatus.DISPATCHED -> strings.statusDispatched to cyber.cyanAccent
        InventoryStatus.DELIVERED -> strings.statusDelivered to cyber.indigoAccent
        InventoryStatus.PROVINCE -> strings.statusProvince to cyber.purpleAccent
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun BranchSelectorChips(
    branches: List<String>,
    selectedBranch: String,
    lockedBranch: String?,
    onSelectBranch: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cyber = LocalCyberColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val visibleBranches = if (lockedBranch != null && !lockedBranch.equals("ALL", ignoreCase = true)) {
            listOf(lockedBranch)
        } else {
            branches
        }
        visibleBranches.forEach { branch ->
            val selected = branch == selectedBranch
            FilterChip(
                selected = selected,
                onClick = { onSelectBranch(branch) },
                label = { Text(branch, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = cyber.cyanAccent.copy(alpha = 0.22f),
                    selectedLabelColor = cyber.cyanAccent
                )
            )
        }
    }
}

@Composable
fun Base64Thumbnail(
    photoBase64: String?,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val cyber = LocalCyberColors.current
    val imageBitmap = remember(photoBase64) { ImageHelper.decodeBase64ToImageBitmap(photoBase64) }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = cyber.glassSurfaceElevated,
        border = BorderStroke(1.dp, cyber.subtleBorder),
        modifier = modifier.size(size)
    ) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = "Item Snapshot",
                contentScale = ContentScale.Crop,
                modifier = Modifier.clip(RoundedCornerShape(12.dp))
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Rounded.Inventory2,
                    contentDescription = "No Photo",
                    tint = cyber.textSecondary.copy(alpha = 0.6f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun ItemDetailDialog(
    item: InventoryItem,
    strings: AppStrings,
    onPrintSticker: (InventoryItem) -> Unit,
    onDismiss: () -> Unit
) {
    val cyber = LocalCyberColors.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, cyber.glassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.trackingCode,
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = cyber.cyanAccent,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn)
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(statusWire = item.status, strings = strings)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = cyber.glassSurfaceElevated
                    ) {
                        Text(
                            text = item.branch,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                val img = remember(item.photoBase64) { ImageHelper.decodeBase64ToImageBitmap(item.photoBase64) }
                if (img != null) {
                    Spacer(Modifier.height(12.dp))
                    Image(
                        bitmap = img,
                        contentDescription = "Item Photo Evidence",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }

                Spacer(Modifier.height(14.dp))
                AuditLine("IN", "${item.inDate} ${item.inTime}", item.inBy, cyber.emeraldAccent)
                if (!item.openTime.isNullOrBlank()) {
                    AuditLine("OPENED", "${item.openDate.orEmpty()} ${item.openTime}", item.openBy.orEmpty(), cyber.amberAccent)
                }
                if (!item.dispatchTime.isNullOrBlank()) {
                    AuditLine("DISPATCH (${item.carrier})", "${item.dispatchDate.orEmpty()} ${item.dispatchTime}", item.dispatchBy.orEmpty(), cyber.cyanAccent)
                }
                if (!item.deliveredTime.isNullOrBlank()) {
                    AuditLine("DELIVERED", "${item.deliveredDate.orEmpty()} ${item.deliveredTime}", item.deliveredBy.orEmpty(), cyber.indigoAccent)
                }
                if (!item.provinceCompany.isNullOrBlank()) {
                    AuditLine(
                        "PROVINCE (${item.provinceCompany})",
                        "${item.provinceDest.orEmpty()} • ${item.provinceReceiverPhone.orEmpty()}",
                        item.provinceBatchId.orEmpty(),
                        cyber.purpleAccent
                    )
                }

                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(strings.closeBtn)
                    }
                    Button(
                        onClick = { onPrintSticker(item) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cyber.cyanAccent,
                            contentColor = Color(0xFF042029)
                        )
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.printSticker, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditLine(stage: String, timestamp: String, actor: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.08f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(stage, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold)
            Column(horizontalAlignment = Alignment.End) {
                Text(timestamp, style = MaterialTheme.typography.labelSmall)
                if (actor.isNotBlank()) {
                    Text(actor, style = MaterialTheme.typography.bodySmall, color = LocalCyberColors.current.textSecondary)
                }
            }
        }
    }
}

@Composable
fun ItemStickerDialog(
    item: InventoryItem,
    appTitle: String,
    strings: AppStrings,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val cyber = LocalCyberColors.current
    val barcodeBmp = remember(item.trackingCode) {
        BarcodeGenerator.generateCode128Bitmap(item.trackingCode, 560, 140)?.asImageBitmap()
    }
    val qrBmp = remember(item.trackingCode) {
        BarcodeGenerator.generateQrBitmap(item.trackingCode, 220)?.asImageBitmap()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(appTitle, style = MaterialTheme.typography.titleMedium, color = Color.Black, fontWeight = FontWeight.Bold)
                    Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFE2E8F0)) {
                        Text(
                            item.branch,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.Black,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFFCBD5E1))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.trackingCode,
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("Status: ${item.status}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF334155))
                        Text("Date: ${item.inDate}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF334155))
                    }
                    if (qrBmp != null) {
                        Image(bitmap = qrBmp, contentDescription = "QR Code", modifier = Modifier.size(84.dp))
                    }
                }
                if (barcodeBmp != null) {
                    Spacer(Modifier.height(10.dp))
                    Image(
                        bitmap = barcodeBmp,
                        contentDescription = "CODE128 Barcode",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .background(Color.White)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text(strings.closeBtn, color = Color.Black)
                    }
                    Button(
                        onClick = { PrintAndExportHelper.printItemSticker(context, item, appTitle) },
                        modifier = Modifier.weight(1f).testTag("print_sticker_confirm_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = cyber.cyanAccent, contentColor = Color(0xFF042029))
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.printNow, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ThermalReceiptDialog(
    shipment: ProvinceShipment,
    appTitle: String,
    strings: AppStrings,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val cyber = LocalCyberColors.current
    val barcodeBmp = remember(shipment.batchCode) {
        BarcodeGenerator.generateCode128Bitmap(shipment.batchCode, 560, 120)?.asImageBitmap()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = appTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = strings.printReceiptTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF475569),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF94A3B8))

                ReceiptRow("Company", shipment.company)
                ReceiptRow("Branch", shipment.branch)
                ReceiptRow("Date", "${shipment.createdDate} ${shipment.createdTime}")
                ReceiptRow("Receiver", shipment.receiverPhone)
                ReceiptRow("Sender", shipment.senderPhone.ifBlank { "-" })
                ReceiptRow("Destination", shipment.destination)

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF94A3B8))

                shipment.trackingCodes.forEachIndexed { index, code ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${index + 1}.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF475569))
                        Text(
                            code,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF94A3B8))
                Text(
                    text = "${strings.scannedPackagesCount}: ${shipment.packageCount}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )

                if (barcodeBmp != null) {
                    Spacer(Modifier.height(10.dp))
                    Image(
                        bitmap = barcodeBmp,
                        contentDescription = "Batch Barcode",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth().height(64.dp)
                    )
                    Text(
                        shipment.batchCode,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Black,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text(strings.closeBtn, color = Color.Black)
                    }
                    Button(
                        onClick = { PrintAndExportHelper.printThermalReceipt(context, shipment, appTitle) },
                        modifier = Modifier.weight(1f).testTag("print_receipt_confirm_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = cyber.cyanAccent, contentColor = Color(0xFF042029))
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.printNow, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Color(0xFF475569))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color.Black)
    }
}

@Composable
fun ScannerModalDialog(
    strings: AppStrings,
    onScanned: (String, String?) -> Unit,
    onDismiss: () -> Unit
) {
    val cyber = LocalCyberColors.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, cyber.glassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.scanBarcodeBtn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn)
                    }
                }
                CameraBarcodeScanner(
                    strings = strings,
                    captureSnapshot = true,
                    onBarcodeScanned = { code, photo ->
                        onScanned(code, photo)
                        onDismiss()
                    }
                )
            }
        }
    }
}
