package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.InventoryRepository
import com.example.data.TelegramService
import com.example.data.extractFirestoreMessage
import com.example.model.AuditRecord
import com.example.model.AuditResult
import com.example.model.CustomerIssue
import com.example.model.DeliverySubTab
import com.example.model.InventoryItem
import com.example.model.InventoryStatus
import com.example.model.MainTab
import com.example.model.ProvinceShipment
import com.example.model.ScanMode
import com.example.model.StaffMember
import com.example.model.TelegramGroup
import com.example.model.WarehouseReturn
import com.example.model.WorkspaceConfig
import com.example.util.SoundAndSpeechHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class InventoryViewModel(
    private val repository: InventoryRepository,
    private val soundHelper: SoundAndSpeechHelper,
    private val currentUserId: String,
    ownerDisplayName: String,
    ownerEmail: String
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(MainTab.SCANNER)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _scanMode = MutableStateFlow(ScanMode.IN)
    val scanMode: StateFlow<ScanMode> = _scanMode.asStateFlow()

    private val _deliverySubTab = MutableStateFlow(DeliverySubTab.DISPATCH)
    val deliverySubTab: StateFlow<DeliverySubTab> = _deliverySubTab.asStateFlow()

    private val _selectedBranch = MutableStateFlow("Phnom Penh HQ")
    val selectedBranch: StateFlow<String> = _selectedBranch.asStateFlow()

    private val _activeOperator = MutableStateFlow(
        StaffMember(
            id = "master_admin",
            fullName = ownerDisplayName.ifBlank { "Master Admin" },
            username = "admin",
            email = ownerEmail,
            branch = "ALL",
            role = "Admin",
            approvalStatus = "APPROVED",
            pinCode = "8888"
        )
    )
    val activeOperator: StateFlow<StaffMember> = _activeOperator.asStateFlow()

    private val _lastScannedItem = MutableStateFlow<InventoryItem?>(null)
    val lastScannedItem: StateFlow<InventoryItem?> = _lastScannedItem.asStateFlow()

    private val _bannerMessage = MutableStateFlow<Pair<String, Boolean>?>(null)
    val bannerMessage: StateFlow<Pair<String, Boolean>?> = _bannerMessage.asStateFlow()

    private val _cloudConnected = MutableStateFlow(true)
    val cloudConnected: StateFlow<Boolean> = _cloudConnected.asStateFlow()

    val inventoryItems: StateFlow<List<InventoryItem>> = repository.observeInventory(currentUserId)
        .catch { err -> handleStreamError("inventory", err); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val provinceShipments: StateFlow<List<ProvinceShipment>> = repository.observeShipments(currentUserId)
        .catch { err -> handleStreamError("shipments", err); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val warehouseReturns: StateFlow<List<WarehouseReturn>> = repository.observeReturns(currentUserId)
        .catch { err -> handleStreamError("returns", err); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val customerIssues: StateFlow<List<CustomerIssue>> = repository.observeIssues(currentUserId)
        .catch { err -> handleStreamError("issues", err); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val auditRecords: StateFlow<List<AuditRecord>> = repository.observeAudits(currentUserId)
        .catch { err -> handleStreamError("audits", err); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val staffMembers: StateFlow<List<StaffMember>> = repository.observeStaff(currentUserId)
        .catch { err -> handleStreamError("staff", err); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val workspaceConfig: StateFlow<WorkspaceConfig> = repository.observeConfig(currentUserId)
        .catch { err -> handleStreamError("config", err); emit(WorkspaceConfig()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), WorkspaceConfig())

    init {
        viewModelScope.launch {
            repository.ensureWorkspaceInitialized(currentUserId, ownerDisplayName, ownerEmail)
                .onFailure { err ->
                    _bannerMessage.value = (err.localizedMessage ?: "Cloud sync warning") to true
                }
        }
    }

    private fun handleStreamError(streamName: String, error: Throwable) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w("InventoryVM", "Stream error ($streamName)", firestoreError ?: error)
        _cloudConnected.value = false
        _bannerMessage.value = extractFirestoreMessage(error, "Sync interrupted ($streamName)") to true
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(message: String, isError: Boolean = false) {
        _bannerMessage.value = message to isError
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun setScanMode(mode: ScanMode) {
        _scanMode.value = mode
    }

    fun setDeliverySubTab(subTab: DeliverySubTab) {
        _deliverySubTab.value = subTab
    }

    fun setSelectedBranch(branch: String) {
        _selectedBranch.value = branch
    }

    fun effectiveBranch(): String {
        val op = _activeOperator.value
        return if (!op.branch.equals("ALL", ignoreCase = true) && op.branch.isNotBlank()) {
            op.branch
        } else {
            _selectedBranch.value.ifBlank {
                workspaceConfig.value.branches.firstOrNull() ?: "Phnom Penh HQ"
            }
        }
    }

    fun todayDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    private fun nowTime(): String = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

    // --- Tab 1: Scanner (IN / OUT) ---
    fun processStockScan(rawCode: String, photoBase64: String?) {
        val code = rawCode.trim()
        if (code.isBlank()) return
        val cfg = workspaceConfig.value
        val actor = _activeOperator.value.fullName
        val branch = effectiveBranch()
        val date = todayDate()
        val time = nowTime()
        val mode = _scanMode.value

        viewModelScope.launch {
            val existing = inventoryItems.value.firstOrNull {
                it.trackingCode.equals(code, ignoreCase = true)
            }

            if (mode == ScanMode.IN) {
                if (existing != null && existing.status == InventoryStatus.IN_STOCK.wireValue) {
                    soundHelper.playErrorBeep(cfg.voiceMuted)
                    _lastScannedItem.value = existing
                    _bannerMessage.value = "Already IN STOCK: $code" to true
                    return@launch
                }
                val newItem = InventoryItem(
                    trackingCode = code,
                    branch = branch,
                    status = InventoryStatus.IN_STOCK.wireValue,
                    carrier = "",
                    photoBase64 = photoBase64,
                    inDate = date,
                    inBy = actor,
                    inTime = time
                )
                repository.createInventoryItem(newItem)
                    .onSuccess { newId ->
                        _cloudConnected.value = true
                        val saved = newItem.copy(id = newId)
                        _lastScannedItem.value = saved
                        soundHelper.playSuccessBeep(cfg.voiceMuted)
                        soundHelper.speakTracking(code, "Stock in", cfg.voiceMuted)
                        _bannerMessage.value = "Stock In: $code ($branch)" to false
                        sendTelegramIfEnabled(
                            "📦 <b>STOCK IN</b>\nTracking: <code>${TelegramService.escapeHtml(code)}</code>\nBranch: ${TelegramService.escapeHtml(branch)}\nBy: ${TelegramService.escapeHtml(actor)}\nTime: $date $time"
                        )
                    }
                    .onFailure { err ->
                        soundHelper.playErrorBeep(cfg.voiceMuted)
                        _bannerMessage.value = (err.localizedMessage ?: "Failed to save item") to true
                    }
            } else {
                // Scan OUT / OPEN
                if (existing != null) {
                    repository.updateInventoryStatus(
                        itemId = existing.id,
                        status = InventoryStatus.OPENED,
                        photoBase64 = photoBase64 ?: existing.photoBase64,
                        openDate = date,
                        openBy = actor,
                        openTime = time
                    ).onSuccess {
                        _cloudConnected.value = true
                        _lastScannedItem.value = existing.copy(
                            status = InventoryStatus.OPENED.wireValue,
                            openDate = date,
                            openBy = actor,
                            openTime = time
                        )
                        soundHelper.playSuccessBeep(cfg.voiceMuted)
                        soundHelper.speakTracking(code, "Opened", cfg.voiceMuted)
                        _bannerMessage.value = "Opened / Stock Out: $code" to false
                        sendTelegramIfEnabled(
                            "📤 <b>STOCK OUT / OPENED</b>\nTracking: <code>${TelegramService.escapeHtml(code)}</code>\nBranch: ${TelegramService.escapeHtml(existing.branch)}\nBy: ${TelegramService.escapeHtml(actor)}\nTime: $date $time"
                        )
                    }.onFailure { err ->
                        soundHelper.playErrorBeep(cfg.voiceMuted)
                        _bannerMessage.value = (err.localizedMessage ?: "Failed to update item") to true
                    }
                } else {
                    val directOut = InventoryItem(
                        trackingCode = code,
                        branch = branch,
                        status = InventoryStatus.OPENED.wireValue,
                        carrier = "",
                        photoBase64 = photoBase64,
                        inDate = date,
                        inBy = actor,
                        inTime = time,
                        openDate = date,
                        openBy = actor,
                        openTime = time
                    )
                    repository.createInventoryItem(directOut)
                        .onSuccess { newId ->
                            _lastScannedItem.value = directOut.copy(id = newId)
                            soundHelper.playSuccessBeep(cfg.voiceMuted)
                            soundHelper.speakTracking(code, "Opened", cfg.voiceMuted)
                            _bannerMessage.value = "Opened: $code" to false
                            sendTelegramIfEnabled(
                                "📤 <b>STOCK OUT / OPENED</b>\nTracking: <code>${TelegramService.escapeHtml(code)}</code>\nBranch: ${TelegramService.escapeHtml(branch)}\nBy: ${TelegramService.escapeHtml(actor)}"
                            )
                        }
                        .onFailure { err ->
                            soundHelper.playErrorBeep(cfg.voiceMuted)
                            _bannerMessage.value = (err.localizedMessage ?: "Failed to record open") to true
                        }
                }
            }
        }
    }

    fun quickOpenItem(item: InventoryItem) {
        val cfg = workspaceConfig.value
        val actor = _activeOperator.value.fullName
        val date = todayDate()
        val time = nowTime()
        viewModelScope.launch {
            repository.updateInventoryStatus(
                itemId = item.id,
                status = InventoryStatus.OPENED,
                openDate = date,
                openBy = actor,
                openTime = time
            ).onSuccess {
                soundHelper.playSuccessBeep(cfg.voiceMuted)
                _bannerMessage.value = "Opened: ${item.trackingCode}" to false
                sendTelegramIfEnabled(
                    "📤 <b>STOCK OUT / OPENED</b>\nTracking: <code>${TelegramService.escapeHtml(item.trackingCode)}</code>\nBy: ${TelegramService.escapeHtml(actor)}"
                )
            }.onFailure { err ->
                _bannerMessage.value = (err.localizedMessage ?: "Update failed") to true
            }
        }
    }

    fun deleteItem(item: InventoryItem) {
        if (!_activeOperator.value.isAdminRole) {
            _bannerMessage.value = "Admin role required to delete records" to true
            return
        }
        viewModelScope.launch {
            repository.deleteInventoryItem(item.id)
                .onSuccess { _bannerMessage.value = "Deleted: ${item.trackingCode}" to false }
                .onFailure { err -> _bannerMessage.value = (err.localizedMessage ?: "Delete failed") to true }
        }
    }

    // --- Tab 3: Delivery Operations ---
    fun processDeliveryScan(rawCode: String, subTab: DeliverySubTab, carrier: String, photoBase64: String?) {
        val code = rawCode.trim()
        if (code.isBlank()) return
        val cfg = workspaceConfig.value
        val actor = _activeOperator.value.fullName
        val branch = effectiveBranch()
        val date = todayDate()
        val time = nowTime()

        viewModelScope.launch {
            val existing = inventoryItems.value.firstOrNull {
                it.trackingCode.equals(code, ignoreCase = true)
            }
            val targetStatus = if (subTab == DeliverySubTab.DISPATCH) {
                InventoryStatus.DISPATCHED
            } else {
                InventoryStatus.DELIVERED
            }

            if (existing != null) {
                repository.updateInventoryStatus(
                    itemId = existing.id,
                    status = targetStatus,
                    carrier = if (subTab == DeliverySubTab.DISPATCH) carrier else existing.carrier.ifBlank { carrier },
                    photoBase64 = photoBase64 ?: existing.photoBase64,
                    dispatchDate = if (subTab == DeliverySubTab.DISPATCH) date else existing.dispatchDate,
                    dispatchBy = if (subTab == DeliverySubTab.DISPATCH) actor else existing.dispatchBy,
                    dispatchTime = if (subTab == DeliverySubTab.DISPATCH) time else existing.dispatchTime,
                    deliveredDate = if (subTab == DeliverySubTab.DELIVERED) date else existing.deliveredDate,
                    deliveredBy = if (subTab == DeliverySubTab.DELIVERED) actor else existing.deliveredBy,
                    deliveredTime = if (subTab == DeliverySubTab.DELIVERED) time else existing.deliveredTime
                ).onSuccess {
                    soundHelper.playSuccessBeep(cfg.voiceMuted)
                    soundHelper.speakTracking(code, targetStatus.wireValue, cfg.voiceMuted)
                    _bannerMessage.value = "${targetStatus.wireValue}: $code ($carrier)" to false
                    val emoji = if (subTab == DeliverySubTab.DISPATCH) "🚚" else "✅"
                    sendTelegramIfEnabled(
                        "$emoji <b>${targetStatus.wireValue}</b>\nTracking: <code>${TelegramService.escapeHtml(code)}</code>\nCarrier: ${TelegramService.escapeHtml(carrier)}\nBy: ${TelegramService.escapeHtml(actor)}\nTime: $date $time"
                    )
                }.onFailure { err ->
                    soundHelper.playErrorBeep(cfg.voiceMuted)
                    _bannerMessage.value = (err.localizedMessage ?: "Delivery update failed") to true
                }
            } else {
                val created = InventoryItem(
                    trackingCode = code,
                    branch = branch,
                    status = targetStatus.wireValue,
                    carrier = carrier,
                    photoBase64 = photoBase64,
                    inDate = date,
                    inBy = actor,
                    inTime = time,
                    dispatchDate = if (subTab == DeliverySubTab.DISPATCH) date else null,
                    dispatchBy = if (subTab == DeliverySubTab.DISPATCH) actor else null,
                    dispatchTime = if (subTab == DeliverySubTab.DISPATCH) time else null,
                    deliveredDate = if (subTab == DeliverySubTab.DELIVERED) date else null,
                    deliveredBy = if (subTab == DeliverySubTab.DELIVERED) actor else null,
                    deliveredTime = if (subTab == DeliverySubTab.DELIVERED) time else null
                )
                repository.createInventoryItem(created)
                    .onSuccess {
                        soundHelper.playSuccessBeep(cfg.voiceMuted)
                        soundHelper.speakTracking(code, targetStatus.wireValue, cfg.voiceMuted)
                        _bannerMessage.value = "${targetStatus.wireValue}: $code" to false
                        sendTelegramIfEnabled(
                            "🚚 <b>${targetStatus.wireValue}</b>\nTracking: <code>${TelegramService.escapeHtml(code)}</code>\nCarrier: ${TelegramService.escapeHtml(carrier)}"
                        )
                    }
                    .onFailure { err ->
                        soundHelper.playErrorBeep(cfg.voiceMuted)
                        _bannerMessage.value = (err.localizedMessage ?: "Create failed") to true
                    }
            }
        }
    }

    // --- Tab 4: Provincial Shipping ---
    fun saveProvincialShipment(
        company: String,
        receiverPhone: String,
        senderPhone: String,
        destination: String,
        trackingCodes: List<String>,
        onSaved: (ProvinceShipment) -> Unit
    ) {
        if (trackingCodes.isEmpty() || receiverPhone.isBlank() || destination.isBlank()) {
            _bannerMessage.value = "Receiver phone, destination, and at least 1 tracking required" to true
            return
        }
        val cfg = workspaceConfig.value
        val actor = _activeOperator.value.fullName
        val branch = effectiveBranch()
        val date = todayDate()
        val time = nowTime()
        val batchCode = "PROV-${SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())}"

        val shipment = ProvinceShipment(
            batchCode = batchCode,
            company = company,
            receiverPhone = receiverPhone.trim(),
            senderPhone = senderPhone.trim(),
            destination = destination.trim(),
            branch = branch,
            trackingCodes = trackingCodes,
            packageCount = trackingCodes.size.toLong(),
            createdDate = date,
            createdTime = time,
            createdBy = actor
        )

        viewModelScope.launch {
            repository.createProvinceShipment(shipment)
                .onSuccess { docId ->
                    // Update or create each tracking item in inventory as PROVINCE
                    for (code in trackingCodes) {
                        val existing = inventoryItems.value.firstOrNull {
                            it.trackingCode.equals(code, ignoreCase = true)
                        }
                        if (existing != null) {
                            repository.updateInventoryStatus(
                                itemId = existing.id,
                                status = InventoryStatus.PROVINCE,
                                carrier = company,
                                openDate = existing.openDate ?: date,
                                openBy = existing.openBy ?: actor,
                                openTime = existing.openTime ?: time,
                                provinceCompany = company,
                                provinceDest = destination.trim(),
                                provinceReceiverPhone = receiverPhone.trim(),
                                provinceSenderPhone = senderPhone.trim(),
                                provinceBatchId = batchCode
                            )
                        } else {
                            repository.createInventoryItem(
                                InventoryItem(
                                    trackingCode = code,
                                    branch = branch,
                                    status = InventoryStatus.PROVINCE.wireValue,
                                    carrier = company,
                                    inDate = date,
                                    inBy = actor,
                                    inTime = time,
                                    openDate = date,
                                    openBy = actor,
                                    openTime = time,
                                    provinceCompany = company,
                                    provinceDest = destination.trim(),
                                    provinceReceiverPhone = receiverPhone.trim(),
                                    provinceSenderPhone = senderPhone.trim(),
                                    provinceBatchId = batchCode
                                )
                            )
                        }
                    }

                    soundHelper.playSuccessBeep(cfg.voiceMuted)
                    val savedShipment = shipment.copy(id = docId)
                    onSaved(savedShipment)
                    _bannerMessage.value = "Saved shipment $batchCode (${trackingCodes.size} pkgs)" to false
                    sendTelegramIfEnabled(
                        "🚌 <b>PROVINCIAL SHIPPING</b>\nCompany: ${TelegramService.escapeHtml(company)}\nDest: ${TelegramService.escapeHtml(destination)}\nReceiver: ${TelegramService.escapeHtml(receiverPhone)}\nPackages: ${trackingCodes.size}\nCodes: <code>${TelegramService.escapeHtml(trackingCodes.joinToString(", "))}</code>"
                    )
                }
                .onFailure { err ->
                    soundHelper.playErrorBeep(cfg.voiceMuted)
                    _bannerMessage.value = (err.localizedMessage ?: "Failed to save shipment") to true
                }
        }
    }

    // --- Tab 5: Physical Stock Audit ---
    fun processAuditScan(rawCode: String) {
        val code = rawCode.trim()
        if (code.isBlank()) return
        val cfg = workspaceConfig.value
        val actor = _activeOperator.value.fullName
        val branch = effectiveBranch()
        val date = todayDate()
        val time = nowTime()

        val match = inventoryItems.value.firstOrNull {
            it.trackingCode.equals(code, ignoreCase = true)
        }
        val (result, invStatus) = when {
            match == null -> AuditResult.MISSING to "NONE"
            match.status == InventoryStatus.IN_STOCK.wireValue -> AuditResult.VERIFIED to match.status
            else -> AuditResult.WARNING to match.status
        }

        val record = AuditRecord(
            trackingCode = code,
            branch = branch,
            result = result.wireValue,
            inventoryStatus = invStatus,
            auditorName = actor,
            auditDate = date,
            auditTime = time
        )

        viewModelScope.launch {
            repository.createAuditRecord(record)
                .onSuccess {
                    if (result == AuditResult.VERIFIED) {
                        soundHelper.playSuccessBeep(cfg.voiceMuted)
                    } else {
                        soundHelper.playErrorBeep(cfg.voiceMuted)
                    }
                }
                .onFailure { err ->
                    _bannerMessage.value = (err.localizedMessage ?: "Audit log failed") to true
                }
        }
    }

    // --- Tab 6: Returns & Customer Issues ---
    fun submitWarehouseReturn(
        branch: String,
        trackingCode: String,
        reason: String,
        warehouseLocation: String,
        photoBase64: String?,
        onDone: () -> Unit
    ) {
        if (trackingCode.isBlank() || reason.isBlank()) {
            _bannerMessage.value = "Tracking code and return reason are required" to true
            return
        }
        val entry = WarehouseReturn(
            branch = branch,
            trackingCode = trackingCode.trim(),
            reason = reason.trim(),
            warehouseLocation = warehouseLocation.trim(),
            photoBase64 = photoBase64,
            recordedBy = _activeOperator.value.fullName,
            recordedDate = todayDate(),
            recordedTime = nowTime()
        )
        viewModelScope.launch {
            repository.createWarehouseReturn(entry)
                .onSuccess {
                    soundHelper.playSuccessBeep(workspaceConfig.value.voiceMuted)
                    _bannerMessage.value = "Return recorded: ${entry.trackingCode}" to false
                    onDone()
                }
                .onFailure { err ->
                    _bannerMessage.value = (err.localizedMessage ?: "Failed to save return") to true
                }
        }
    }

    fun submitCustomerIssue(
        branch: String,
        trackingCode: String,
        category: String,
        notes: String,
        photoBase64: String?,
        onDone: () -> Unit
    ) {
        if (trackingCode.isBlank()) {
            _bannerMessage.value = "Tracking code is required" to true
            return
        }
        val entry = CustomerIssue(
            branch = branch,
            trackingCode = trackingCode.trim(),
            category = category,
            notes = notes.trim(),
            photoBase64 = photoBase64,
            recordedBy = _activeOperator.value.fullName,
            recordedDate = todayDate(),
            recordedTime = nowTime()
        )
        viewModelScope.launch {
            repository.createCustomerIssue(entry)
                .onSuccess {
                    soundHelper.playSuccessBeep(workspaceConfig.value.voiceMuted)
                    _bannerMessage.value = "Issue logged: ${entry.trackingCode}" to false
                    onDone()
                }
                .onFailure { err ->
                    _bannerMessage.value = (err.localizedMessage ?: "Failed to save issue") to true
                }
        }
    }

    fun deleteReturn(id: String) {
        if (!_activeOperator.value.isAdminRole) return
        viewModelScope.launch { repository.deleteWarehouseReturn(id) }
    }

    fun deleteIssue(id: String) {
        if (!_activeOperator.value.isAdminRole) return
        viewModelScope.launch { repository.deleteCustomerIssue(id) }
    }

    // --- Tab 7 & Global Controls: Config, Master Data, Telegram, Staff ---
    fun toggleDarkTheme() {
        val next = !workspaceConfig.value.darkThemeEnabled
        viewModelScope.launch {
            repository.updateWorkspaceConfig(mapOf("darkThemeEnabled" to next))
        }
    }

    fun toggleLanguage() {
        val next = if (workspaceConfig.value.languageCode == "km") "en" else "km"
        viewModelScope.launch {
            repository.updateWorkspaceConfig(mapOf("languageCode" to next))
        }
    }

    fun toggleVoiceMuted() {
        val next = !workspaceConfig.value.voiceMuted
        viewModelScope.launch {
            repository.updateWorkspaceConfig(mapOf("voiceMuted" to next))
        }
    }

    fun updateTelegramConfig(enabled: Boolean, botToken: String, groups: List<TelegramGroup>) {
        viewModelScope.launch {
            repository.updateWorkspaceConfig(
                mapOf(
                    "telegramEnabled" to enabled,
                    "telegramBotToken" to botToken.trim(),
                    "telegramGroupEntries" to groups.map { it.encode() }
                )
            ).onSuccess {
                _bannerMessage.value = "Telegram settings saved" to false
            }.onFailure { err ->
                _bannerMessage.value = (err.localizedMessage ?: "Save failed") to true
            }
        }
    }

    fun testTelegramAlert(botToken: String, groups: List<TelegramGroup>) {
        viewModelScope.launch {
            TelegramService.sendHtmlAlert(
                botToken = botToken,
                groups = groups,
                htmlMessage = "✅ <b>${TelegramService.escapeHtml(workspaceConfig.value.appTitle)}</b>\nTest alert from Android Warehouse Terminal (${todayDate()} ${nowTime()})"
            ).onSuccess { count ->
                _bannerMessage.value = "Telegram test sent to $count group(s)!" to false
            }.onFailure { err ->
                _bannerMessage.value = (err.localizedMessage ?: "Telegram test failed") to true
            }
        }
    }

    private fun sendTelegramIfEnabled(html: String) {
        val cfg = workspaceConfig.value
        if (!cfg.telegramEnabled || cfg.telegramBotToken.isBlank()) return
        val groups = cfg.parsedTelegramGroups()
        if (groups.none { it.enabled }) return
        viewModelScope.launch {
            TelegramService.sendHtmlAlert(cfg.telegramBotToken, groups, html)
        }
    }

    fun updateMasterList(fieldKey: String, updatedList: List<String>) {
        if (updatedList.isEmpty()) return
        viewModelScope.launch {
            repository.updateWorkspaceConfig(mapOf(fieldKey to updatedList))
                .onFailure { err -> _bannerMessage.value = (err.localizedMessage ?: "Update failed") to true }
        }
    }

    fun updateBrandingAndPin(appTitle: String, adminPin: String) {
        if (appTitle.isBlank() || adminPin.isBlank()) return
        viewModelScope.launch {
            repository.updateWorkspaceConfig(
                mapOf(
                    "appTitle" to appTitle.trim().take(80),
                    "adminPin" to adminPin.trim().take(20)
                )
            ).onSuccess {
                _bannerMessage.value = "Branding & PIN updated" to false
            }
        }
    }

    fun registerStaffMember(
        fullName: String,
        username: String,
        email: String,
        branch: String,
        role: String,
        pinCode: String,
        autoApprove: Boolean
    ) {
        val member = StaffMember(
            fullName = fullName.trim(),
            username = username.trim(),
            email = email.trim(),
            branch = branch,
            role = role,
            approvalStatus = if (autoApprove) "APPROVED" else "PENDING",
            pinCode = pinCode.trim()
        )
        viewModelScope.launch {
            repository.createStaffMember(member)
                .onSuccess {
                    _bannerMessage.value = (if (autoApprove) "Staff created" else "Staff request submitted (Pending approval)") to false
                }
                .onFailure { err ->
                    _bannerMessage.value = (err.localizedMessage ?: "Failed to add staff") to true
                }
        }
    }

    fun approveStaff(staffId: String) {
        viewModelScope.launch {
            repository.updateStaffApproval(staffId, "APPROVED")
                .onSuccess { _bannerMessage.value = "Staff approved" to false }
        }
    }

    fun rejectStaff(staffId: String) {
        viewModelScope.launch {
            repository.updateStaffApproval(staffId, "REJECTED")
                .onSuccess { _bannerMessage.value = "Staff rejected" to false }
        }
    }

    fun deleteStaff(staffId: String) {
        if (staffId == "master_admin") return
        viewModelScope.launch { repository.deleteStaffMember(staffId) }
    }

    fun switchOperator(staff: StaffMember, pinAttempt: String): Boolean {
        val requiredPin = if (staff.id == "master_admin") workspaceConfig.value.adminPin else staff.pinCode
        if (requiredPin.isNotBlank() && pinAttempt != requiredPin) {
            _bannerMessage.value = "Invalid PIN for ${staff.username}" to true
            return false
        }
        if (staff.approvalStatus != "APPROVED") {
            _bannerMessage.value = "Account pending Admin approval" to true
            return false
        }
        _activeOperator.value = staff
        if (!staff.branch.equals("ALL", ignoreCase = true) && staff.branch.isNotBlank()) {
            _selectedBranch.value = staff.branch
        }
        _bannerMessage.value = "Active operator: ${staff.fullName} (${staff.role})" to false
        return true
    }
}
