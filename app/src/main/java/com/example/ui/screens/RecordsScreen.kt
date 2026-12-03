package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import com.example.model.InventoryItem
import com.example.model.InventoryStatus
import com.example.model.StaffMember
import com.example.model.WorkspaceConfig
import com.example.ui.components.Base64Thumbnail
import com.example.ui.components.StatusPill
import com.example.ui.theme.GlassCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCyberColors
import com.example.util.AppStrings
import com.example.util.PrintAndExportHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordsScreen(
    strings: AppStrings,
    items: List<InventoryItem>,
    config: WorkspaceConfig,
    operator: StaffMember,
    todayDate: String,
    onQuickOpen: (InventoryItem) -> Unit,
    onPrintSticker: (InventoryItem) -> Unit,
    onDeleteItem: (InventoryItem) -> Unit,
    onOpenDetail: (InventoryItem) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val cyber = LocalCyberColors.current

    var selectedDate by remember { mutableStateOf(todayDate) }
    var filterByDate by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var branchFilter by remember(operator) {
        mutableStateOf(if (operator.isAdminRole) "ALL" else operator.branch)
    }

    val branchScopedItems by remember(items, operator) {
        derivedStateOf {
            if (operator.isAdminRole || operator.branch.equals("ALL", ignoreCase = true)) {
                items
            } else {
                items.filter { it.branch.equals(operator.branch, ignoreCase = true) }
            }
        }
    }

    // Daily Stock Counter KPIs for selectedDate
    val dailyInCount by remember(branchScopedItems, selectedDate) {
        derivedStateOf { branchScopedItems.count { it.inDate == selectedDate } }
    }
    val dailyOpenCount by remember(branchScopedItems, selectedDate) {
        derivedStateOf { branchScopedItems.count { it.openDate == selectedDate } }
    }
    val dailyDispatchCount by remember(branchScopedItems, selectedDate) {
        derivedStateOf {
            branchScopedItems.count {
                it.dispatchDate == selectedDate ||
                    it.deliveredDate == selectedDate ||
                    (it.status == InventoryStatus.PROVINCE.wireValue && it.openDate == selectedDate)
            }
        }
    }

    val filteredItems by remember(branchScopedItems, searchQuery, statusFilter, branchFilter, filterByDate, selectedDate) {
        derivedStateOf {
            branchScopedItems.filter { item ->
                val matchesBranch = branchFilter == "ALL" || item.branch.equals(branchFilter, ignoreCase = true)
                val matchesSearch = searchQuery.isBlank() ||
                    item.trackingCode.contains(searchQuery, ignoreCase = true) ||
                    item.carrier.contains(searchQuery, ignoreCase = true) ||
                    (item.provinceCompany?.contains(searchQuery, ignoreCase = true) == true)
                val matchesDate = !filterByDate ||
                    item.inDate == selectedDate ||
                    item.openDate == selectedDate ||
                    item.dispatchDate == selectedDate ||
                    item.deliveredDate == selectedDate
                val matchesStatus = when (statusFilter) {
                    "ALL" -> true
                    "DELIVERY_ALL" -> item.status == InventoryStatus.DISPATCHED.wireValue ||
                        item.status == InventoryStatus.DELIVERED.wireValue ||
                        item.status == InventoryStatus.PROVINCE.wireValue
                    else -> item.status == statusFilter
                }
                matchesBranch && matchesSearch && matchesDate && matchesStatus
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                            timeZone = TimeZone.getTimeZone("UTC")
                        }
                        selectedDate = sdf.format(Date(millis))
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.closeBtn) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Daily Counter Card
        item {
            GlassCard(borderColor = cyber.glassBorder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.dailyCounterTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("records_date_picker_btn")
                    ) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(selectedDate, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KpiBox(strings.dailyInLabel, dailyInCount, cyber.emeraldAccent, Modifier.weight(1f))
                    KpiBox(strings.dailyOpenedLabel, dailyOpenCount, cyber.amberAccent, Modifier.weight(1f))
                    KpiBox(strings.dailyDispatchedLabel, dailyDispatchCount, cyber.cyanAccent, Modifier.weight(1f))
                }
            }
        }

        // Search, Filters & Excel Export
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.searchHint, style = MaterialTheme.typography.bodySmall) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = cyber.cyanAccent,
                            unfocusedBorderColor = cyber.subtleBorder
                        ),
                        modifier = Modifier.weight(1f).testTag("records_search_input")
                    )
                    Button(
                        onClick = {
                            PrintAndExportHelper.exportInventoryToXlsx(context, filteredItems)
                                .onSuccess { onShowMessage("Exported ${filteredItems.size} items to .xlsx") }
                                .onFailure { err -> onShowMessage(err.localizedMessage ?: "Export failed") }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cyber.emeraldAccent,
                            contentColor = Color(0xFF022C22)
                        ),
                        modifier = Modifier.height(52.dp).testTag("records_export_excel_btn")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = strings.exportExcel, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(".xlsx", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Status filter chips
                val statuses = listOf(
                    "ALL" to strings.statusAll,
                    "IN_STOCK" to strings.statusInStock,
                    "OPENED" to strings.statusOpened,
                    "DELIVERY_ALL" to strings.statusDeliveryAll,
                    "DISPATCHED" to strings.statusDispatched,
                    "DELIVERED" to strings.statusDelivered,
                    "PROVINCE" to strings.statusProvince
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = filterByDate,
                        onClick = { filterByDate = !filterByDate },
                        label = { Text("📅 $selectedDate") }
                    )
                    statuses.forEach { (key, label) ->
                        FilterChip(
                            selected = statusFilter == key,
                            onClick = { statusFilter = key },
                            label = { Text(label) }
                        )
                    }
                }

                if (operator.isAdminRole) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = branchFilter == "ALL",
                            onClick = { branchFilter = "ALL" },
                            label = { Text("${strings.branchLabel}: ${strings.statusAll}") }
                        )
                        config.branches.forEach { br ->
                            FilterChip(
                                selected = branchFilter == br,
                                onClick = { branchFilter = br },
                                label = { Text(br) }
                            )
                        }
                    }
                }
            }
        }

        if (filteredItems.isEmpty()) {
            item {
                GlassCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Rounded.Inventory2,
                            contentDescription = null,
                            tint = cyber.textSecondary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(strings.emptyRecordsMsg, color = cyber.textSecondary)
                    }
                }
            }
        } else {
            items(filteredItems, key = { it.id }) { item ->
                InventoryRecordRow(
                    item = item,
                    strings = strings,
                    isAdmin = operator.isAdminRole,
                    onClick = { onOpenDetail(item) },
                    onQuickOpen = { onQuickOpen(item) },
                    onPrintSticker = { onPrintSticker(item) },
                    onDelete = { onDeleteItem(item) }
                )
            }
        }
    }
}

@Composable
private fun KpiBox(label: String, count: Int, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = LocalCyberColors.current.textSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun InventoryRecordRow(
    item: InventoryItem,
    strings: AppStrings,
    isAdmin: Boolean,
    onClick: () -> Unit,
    onQuickOpen: () -> Unit,
    onPrintSticker: () -> Unit,
    onDelete: () -> Unit
) {
    val cyber = LocalCyberColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = cyber.glassSurface,
        border = BorderStroke(1.dp, cyber.subtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Base64Thumbnail(photoBase64 = item.photoBase64, size = 50.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.trackingCode,
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(statusWire = item.status, strings = strings)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = cyber.glassSurfaceElevated
                        ) {
                            Text(
                                text = item.branch,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                        if (item.carrier.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = cyber.indigoAccent.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = item.carrier,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cyber.indigoAccent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = "IN: ${item.inDate} ${item.inTime} (${item.inBy})" +
                    (if (!item.openTime.isNullOrBlank()) " • OPEN: ${item.openTime}" else "") +
                    (if (!item.dispatchTime.isNullOrBlank()) " • DISP: ${item.dispatchTime}" else "") +
                    (if (!item.deliveredTime.isNullOrBlank()) " • DELIV: ${item.deliveredTime}" else ""),
                style = MaterialTheme.typography.bodySmall,
                color = cyber.textSecondary
            )

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onPrintSticker,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = strings.printSticker, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.printSticker, style = MaterialTheme.typography.labelMedium)
                }
                if (item.status == InventoryStatus.IN_STOCK.wireValue) {
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onQuickOpen,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cyber.amberAccent,
                            contentColor = Color.Black
                        )
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = strings.quickOpen, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.quickOpen, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
                if (isAdmin) {
                    Spacer(Modifier.width(4.dp))
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = strings.deleteLabel, tint = cyber.roseAccent)
                    }
                }
            }
        }
    }
}
