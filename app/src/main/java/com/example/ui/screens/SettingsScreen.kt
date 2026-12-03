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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.model.ApprovalStatus
import com.example.model.StaffMember
import com.example.model.TelegramGroup
import com.example.model.WorkspaceConfig
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalCyberColors
import com.example.util.AppStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    strings: AppStrings,
    config: WorkspaceConfig,
    operator: StaffMember,
    staffMembers: List<StaffMember>,
    googleEmail: String,
    databaseId: String,
    onUpdateTelegram: (Boolean, String, List<TelegramGroup>) -> Unit,
    onTestTelegram: (String, List<TelegramGroup>) -> Unit,
    onUpdateMasterList: (String, List<String>) -> Unit,
    onUpdateBrandingAndPin: (String, String) -> Unit,
    onRegisterStaff: (String, String, String, String, String, String, Boolean) -> Unit,
    onApproveStaff: (String) -> Unit,
    onRejectStaff: (String) -> Unit,
    onDeleteStaff: (String) -> Unit,
    onSwitchOperator: (StaffMember, String) -> Boolean,
    onSignOutGoogle: () -> Unit
) {
    val cyber = LocalCyberColors.current
    var switchTarget by remember { mutableStateOf<StaffMember?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var showStaffSignUpDialog by remember { mutableStateOf(false) }

    if (switchTarget != null) {
        val target = switchTarget!!
        AlertDialog(
            onDismissRequest = { switchTarget = null; pinInput = "" },
            title = { Text("${strings.switchOperatorBtn}: ${target.fullName}") },
            text = {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it },
                    label = { Text("PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (onSwitchOperator(target, pinInput)) {
                        switchTarget = null
                        pinInput = ""
                    }
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { switchTarget = null; pinInput = "" }) { Text(strings.closeBtn) }
            }
        )
    }

    if (showStaffSignUpDialog) {
        RegisterStaffDialog(
            strings = strings,
            branches = config.branches,
            roles = config.customRoles,
            isAdminCreator = operator.isAdminRole,
            onDismiss = { showStaffSignUpDialog = false },
            onSubmit = { name, user, email, br, role, pin, autoApprove ->
                onRegisterStaff(name, user, email, br, role, pin, autoApprove)
                showStaffSignUpDialog = false
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!operator.isAdminRole) {
            GlassCard(borderColor = cyber.amberAccent) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = cyber.amberAccent, modifier = Modifier.size(32.dp))
                Spacer(Modifier.height(8.dp))
                Text(strings.adminRequiredNotice, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                val adminStaff = staffMembers.firstOrNull { it.isAdminRole }
                if (adminStaff != null) {
                    Button(
                        onClick = { switchTarget = adminStaff },
                        colors = ButtonDefaults.buttonColors(containerColor = cyber.cyanAccent, contentColor = Color(0xFF042029))
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Switch to ${adminStaff.fullName}")
                    }
                }
            }
        } else {
            // 1. Telegram Bot & Multi-Group Alerts
            var tgEnabled by remember(config.telegramEnabled) { mutableStateOf(config.telegramEnabled) }
            var tgToken by remember(config.telegramBotToken) { mutableStateOf(config.telegramBotToken) }
            val tgGroups = remember(config.telegramGroupEntries) {
                mutableStateListOf<TelegramGroup>().apply { addAll(config.parsedTelegramGroups()) }
            }
            var newGroupId by remember { mutableStateOf("") }
            var newGroupLabel by remember { mutableStateOf("") }

            GlassCard(borderColor = cyber.glassBorder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.telegramSettingsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = cyber.cyanAccent)
                    Switch(checked = tgEnabled, onCheckedChange = { tgEnabled = it })
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = tgToken,
                    onValueChange = { tgToken = it },
                    label = { Text(strings.botTokenLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("settings_telegram_token")
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newGroupId,
                        onValueChange = { newGroupId = it },
                        label = { Text("Chat ID (-100...)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = newGroupLabel,
                        onValueChange = { newGroupLabel = it },
                        label = { Text("Label") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(0.8f)
                    )
                    Button(
                        onClick = {
                            if (newGroupId.isNotBlank()) {
                                tgGroups.add(TelegramGroup(newGroupId.trim(), newGroupLabel.ifBlank { "Warehouse" }, true))
                                newGroupId = ""
                                newGroupLabel = ""
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = strings.addGroupBtn)
                    }
                }
                tgGroups.forEachIndexed { idx, grp ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = grp.enabled,
                            onCheckedChange = { checked -> tgGroups[idx] = grp.copy(enabled = checked) }
                        )
                        Text("${grp.label} (${grp.chatId})", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        IconButton(onClick = { tgGroups.removeAt(idx) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = cyber.roseAccent)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onTestTelegram(tgToken, tgGroups.toList()) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("settings_telegram_test_btn")
                    ) {
                        Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.testAlertBtn)
                    }
                    Button(
                        onClick = { onUpdateTelegram(tgEnabled, tgToken, tgGroups.toList()) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = cyber.cyanAccent, contentColor = Color(0xFF042029)),
                        modifier = Modifier.weight(1f).testTag("settings_telegram_save_btn")
                    ) {
                        Text(strings.saveRecord, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 2. Master Data CRUD
            GlassCard {
                Text(strings.masterDataTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                MasterListEditor(strings.branchesTitle, config.branches) {
                    onUpdateMasterList("branches", it)
                }
                MasterListEditor(strings.carriersTitle, config.deliveryCarriers) {
                    onUpdateMasterList("deliveryCarriers", it)
                }
                MasterListEditor(strings.provCompaniesTitle, config.provincialCompanies) {
                    onUpdateMasterList("provincialCompanies", it)
                }
                MasterListEditor(strings.rolesTitle, config.customRoles) {
                    onUpdateMasterList("customRoles", it)
                }
            }

            // 3. Staff & Approvals
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.staffManagementTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Button(
                        onClick = { showStaffSignUpDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("settings_register_staff_btn")
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.registerStaffBtn, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Spacer(Modifier.height(8.dp))
                staffMembers.forEach { stf ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cyber.glassSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (stf.id == operator.id) cyber.cyanAccent else cyber.subtleBorder
                        ),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${stf.fullName} (@${stf.username})", fontWeight = FontWeight.Bold)
                                Text(
                                    "${stf.role} • ${stf.branch} • ${stf.approvalStatus}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cyber.textSecondary
                                )
                            }
                            if (stf.approvalStatus == ApprovalStatus.PENDING.wireValue) {
                                IconButton(onClick = { onApproveStaff(stf.id) }) {
                                    Icon(Icons.Rounded.Check, contentDescription = strings.approveBtn, tint = cyber.emeraldAccent)
                                }
                                IconButton(onClick = { onRejectStaff(stf.id) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = strings.rejectBtn, tint = cyber.roseAccent)
                                }
                            } else if (stf.approvalStatus == ApprovalStatus.APPROVED.wireValue && stf.id != operator.id) {
                                IconButton(onClick = { switchTarget = stf }) {
                                    Icon(Icons.Rounded.SwapHoriz, contentDescription = strings.switchOperatorBtn, tint = cyber.cyanAccent)
                                }
                            }
                            if (stf.id != "master_admin") {
                                IconButton(onClick = { onDeleteStaff(stf.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = strings.deleteLabel, tint = cyber.roseAccent)
                                }
                            }
                        }
                    }
                }
            }

            // 4. Branding & Security
            var titleDraft by remember(config.appTitle) { mutableStateOf(config.appTitle) }
            var pinDraft by remember(config.adminPin) { mutableStateOf(config.adminPin) }
            GlassCard {
                Text(strings.brandingSecurityTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = titleDraft,
                    onValueChange = { titleDraft = it },
                    label = { Text(strings.appTitleLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = pinDraft,
                    onValueChange = { pinDraft = it },
                    label = { Text(strings.adminPinLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onUpdateBrandingAndPin(titleDraft, pinDraft) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.saveRecord, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 5. Cloud Sync & Google Account Card (visible to all)
        GlassCard(borderColor = cyber.emeraldAccent.copy(alpha = 0.45f)) {
            Text(strings.cloudOnline, style = MaterialTheme.typography.titleMedium, color = cyber.emeraldAccent, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text("Google Account: $googleEmail", style = MaterialTheme.typography.bodySmall)
            Text("Firestore DB: $databaseId", style = MaterialTheme.typography.labelSmall, color = cyber.textSecondary)
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onSignOutGoogle,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("settings_sign_out_btn")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = cyber.roseAccent)
                Spacer(Modifier.width(8.dp))
                Text(strings.signOutBtn, color = cyber.roseAccent, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MasterListEditor(
    title: String,
    items: List<String>,
    onUpdate: (List<String>) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = LocalCyberColors.current.cyanAccent)
        Spacer(Modifier.height(4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items.forEach { entry ->
                InputChip(
                    selected = true,
                    onClick = {
                        if (items.size > 1) onUpdate(items.filterNot { it == entry })
                    },
                    label = { Text(entry) },
                    trailingIcon = {
                        if (items.size > 1) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp))
                        }
                    }
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Add $title...") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    val clean = draft.trim()
                    if (clean.isNotBlank() && !items.contains(clean)) {
                        onUpdate(items + clean)
                        draft = ""
                    }
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add")
            }
        }
    }
}

@Composable
private fun RegisterStaffDialog(
    strings: AppStrings,
    branches: List<String>,
    roles: List<String>,
    isAdminCreator: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String, String, Boolean) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var branch by remember { mutableStateOf(branches.firstOrNull() ?: "Phnom Penh HQ") }
    var role by remember { mutableStateOf(roles.firstOrNull { !it.equals("Admin", true) } ?: "Staff") }
    var pin by remember { mutableStateOf("") }
    var autoApprove by remember { mutableStateOf(isAdminCreator) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.registerStaffBtn) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true)
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, singleLine = true)
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Gmail") }, singleLine = true)
                OutlinedTextField(value = pin, onValueChange = { pin = it }, label = { Text("Operator PIN") }, singleLine = true)
                Text(strings.branchLabel, style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (listOf("ALL") + branches).forEach { br ->
                        FilterChip(selected = branch == br, onClick = { branch = br }, label = { Text(br) })
                    }
                }
                Text(strings.rolesTitle, style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    roles.forEach { rl ->
                        FilterChip(selected = role == rl, onClick = { role = rl }, label = { Text(rl) })
                    }
                }
                if (isAdminCreator) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = autoApprove, onCheckedChange = { autoApprove = it })
                        Text("Approve immediately")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (fullName.isNotBlank() && username.isNotBlank()) {
                        onSubmit(fullName, username, email, branch, role, pin, autoApprove)
                    }
                }
            ) { Text(strings.saveRecord) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.closeBtn) }
        }
    )
}
