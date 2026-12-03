package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CustomerIssue
import com.example.model.IssueCategory
import com.example.model.StaffMember
import com.example.model.WarehouseReturn
import com.example.model.WorkspaceConfig
import com.example.ui.components.Base64Thumbnail
import com.example.ui.components.BranchSelectorChips
import com.example.ui.components.ScannerModalDialog
import com.example.ui.theme.GlassCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCyberColors
import com.example.util.AppStrings
import com.example.util.ImageHelper

@Composable
fun ReturnsScreen(
    strings: AppStrings,
    config: WorkspaceConfig,
    operator: StaffMember,
    returnsList: List<WarehouseReturn>,
    issuesList: List<CustomerIssue>,
    onSubmitReturn: (
        branch: String,
        trackingCode: String,
        reason: String,
        warehouseLocation: String,
        photoBase64: String?,
        onDone: () -> Unit
    ) -> Unit,
    onSubmitIssue: (
        branch: String,
        trackingCode: String,
        category: String,
        notes: String,
        photoBase64: String?,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteReturn: (String) -> Unit,
    onDeleteIssue: (String) -> Unit
) {
    val cyber = LocalCyberColors.current
    var activePane by remember { mutableIntStateOf(0) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WarehouseReturnsPane(strings, config, operator, returnsList, onSubmitReturn, onDeleteReturn)
                }
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CustomerIssuesPane(strings, config, operator, issuesList, onSubmitIssue, onDeleteIssue)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activePane == 0,
                        onClick = { activePane = 0 },
                        label = { Text(strings.warehouseReturnsTab, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.weight(1f).testTag("returns_tab_warehouse")
                    )
                    FilterChip(
                        selected = activePane == 1,
                        onClick = { activePane = 1 },
                        label = { Text(strings.customerIssuesTab, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.weight(1f).testTag("returns_tab_issues")
                    )
                }

                if (activePane == 0) {
                    WarehouseReturnsPane(strings, config, operator, returnsList, onSubmitReturn, onDeleteReturn)
                } else {
                    CustomerIssuesPane(strings, config, operator, issuesList, onSubmitIssue, onDeleteIssue)
                }
            }
        }
    }
}

@Composable
private fun WarehouseReturnsPane(
    strings: AppStrings,
    config: WorkspaceConfig,
    operator: StaffMember,
    returnsList: List<WarehouseReturn>,
    onSubmitReturn: (String, String, String, String, String?, () -> Unit) -> Unit,
    onDeleteReturn: (String) -> Unit
) {
    val context = LocalContext.current
    val cyber = LocalCyberColors.current

    var branch by remember(operator, config.branches) {
        mutableStateOf(
            if (!operator.isAdminRole && operator.branch != "ALL") operator.branch
            else config.branches.firstOrNull() ?: "Phnom Penh HQ"
        )
    }
    var trackingCode by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var photoBase64 by remember { mutableStateOf<String?>(null) }
    var showScanner by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoBase64 = ImageHelper.uriToCompressedBase64(context, uri)
        }
    }

    if (showScanner) {
        ScannerModalDialog(
            strings = strings,
            onScanned = { code, photo ->
                trackingCode = code
                if (photoBase64 == null) photoBase64 = photo
            },
            onDismiss = { showScanner = false }
        )
    }

    GlassCard(borderColor = cyber.glassBorder) {
        Text(strings.warehouseReturnsTab, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = cyber.amberAccent)
        Spacer(Modifier.height(8.dp))
        BranchSelectorChips(
            branches = config.branches,
            selectedBranch = branch,
            lockedBranch = if (operator.isAdminRole) null else operator.branch,
            onSelectBranch = { branch = it }
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = trackingCode,
                onValueChange = { trackingCode = it },
                label = { Text("Tracking Code") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("return_tracking_input")
            )
            OutlinedButton(
                onClick = { showScanner = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(52.dp).testTag("return_scan_barcode_btn")
            ) {
                Icon(Icons.Rounded.QrCodeScanner, contentDescription = strings.scanBarcodeBtn)
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = reason,
            onValueChange = { reason = it },
            label = { Text(strings.returnReasonLabel) },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("return_reason_input")
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = location,
            onValueChange = { location = it },
            label = { Text(strings.warehouseLocationLabel) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("return_location_input")
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.attachPhoto)
            }
            if (photoBase64 != null) {
                Base64Thumbnail(photoBase64 = photoBase64, size = 44.dp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                onSubmitReturn(branch, trackingCode, reason, location, photoBase64) {
                    trackingCode = ""
                    reason = ""
                    location = ""
                    photoBase64 = null
                }
            },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = cyber.amberAccent, contentColor = Color.Black),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("return_save_btn")
        ) {
            Text(strings.saveRecord, fontWeight = FontWeight.Bold)
        }
    }

    returnsList.forEach { entry ->
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cyber.glassSurface,
            border = BorderStroke(1.dp, cyber.subtleBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Base64Thumbnail(photoBase64 = entry.photoBase64, size = 46.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(entry.trackingCode, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                    Text("${entry.reason} • Rack: ${entry.warehouseLocation.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                    Text("${entry.branch} • ${entry.recordedDate} ${entry.recordedTime}", style = MaterialTheme.typography.labelSmall, color = cyber.textSecondary)
                }
                if (operator.isAdminRole) {
                    IconButton(onClick = { onDeleteReturn(entry.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = strings.deleteLabel, tint = cyber.roseAccent)
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerIssuesPane(
    strings: AppStrings,
    config: WorkspaceConfig,
    operator: StaffMember,
    issuesList: List<CustomerIssue>,
    onSubmitIssue: (String, String, String, String, String?, () -> Unit) -> Unit,
    onDeleteIssue: (String) -> Unit
) {
    val context = LocalContext.current
    val cyber = LocalCyberColors.current

    var branch by remember(operator, config.branches) {
        mutableStateOf(
            if (!operator.isAdminRole && operator.branch != "ALL") operator.branch
            else config.branches.firstOrNull() ?: "Phnom Penh HQ"
        )
    }
    var trackingCode by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(IssueCategory.DAMAGED.wireValue) }
    var notes by remember { mutableStateOf("") }
    var photoBase64 by remember { mutableStateOf<String?>(null) }
    var showScanner by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoBase64 = ImageHelper.uriToCompressedBase64(context, uri)
        }
    }

    if (showScanner) {
        ScannerModalDialog(
            strings = strings,
            onScanned = { code, photo ->
                trackingCode = code
                if (photoBase64 == null) photoBase64 = photo
            },
            onDismiss = { showScanner = false }
        )
    }

    GlassCard(borderColor = cyber.glassBorder) {
        Text(strings.customerIssuesTab, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = cyber.roseAccent)
        Spacer(Modifier.height(8.dp))
        BranchSelectorChips(
            branches = config.branches,
            selectedBranch = branch,
            lockedBranch = if (operator.isAdminRole) null else operator.branch,
            onSelectBranch = { branch = it }
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = trackingCode,
                onValueChange = { trackingCode = it },
                label = { Text("Tracking Code") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("issue_tracking_input")
            )
            OutlinedButton(
                onClick = { showScanner = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(52.dp).testTag("issue_scan_barcode_btn")
            ) {
                Icon(Icons.Rounded.QrCodeScanner, contentDescription = strings.scanBarcodeBtn)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(strings.issueCategoryLabel, style = MaterialTheme.typography.labelMedium, color = cyber.textSecondary)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IssueCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat.wireValue,
                    onClick = { category = cat.wireValue },
                    label = { Text(cat.wireValue) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text(strings.issueNotesLabel) },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("issue_notes_input")
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.attachPhoto)
            }
            if (photoBase64 != null) {
                Base64Thumbnail(photoBase64 = photoBase64, size = 44.dp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                onSubmitIssue(branch, trackingCode, category, notes, photoBase64) {
                    trackingCode = ""
                    notes = ""
                    photoBase64 = null
                }
            },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = cyber.roseAccent, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("issue_save_btn")
        ) {
            Text(strings.saveRecord, fontWeight = FontWeight.Bold)
        }
    }

    issuesList.forEach { issue ->
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cyber.glassSurface,
            border = BorderStroke(1.dp, cyber.subtleBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Base64Thumbnail(photoBase64 = issue.photoBase64, size = 46.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(issue.trackingCode, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                        Surface(shape = RoundedCornerShape(6.dp), color = cyber.roseAccent.copy(alpha = 0.16f)) {
                            Text(
                                issue.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = cyber.roseAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (issue.notes.isNotBlank()) {
                        Text(issue.notes, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("${issue.branch} • ${issue.recordedDate} ${issue.recordedTime}", style = MaterialTheme.typography.labelSmall, color = cyber.textSecondary)
                }
                if (operator.isAdminRole) {
                    IconButton(onClick = { onDeleteIssue(issue.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = strings.deleteLabel, tint = cyber.roseAccent)
                    }
                }
            }
        }
    }
}
