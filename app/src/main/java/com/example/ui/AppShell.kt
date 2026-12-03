package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AssignmentReturn
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.InventoryRepository
import com.example.model.InventoryItem
import com.example.model.MainTab
import com.example.model.ProvinceShipment
import com.example.ui.components.ItemDetailDialog
import com.example.ui.components.ItemStickerDialog
import com.example.ui.components.ThermalReceiptDialog
import com.example.ui.screens.AuditScreen
import com.example.ui.screens.DeliveryScreen
import com.example.ui.screens.ProvinceScreen
import com.example.ui.screens.RecordsScreen
import com.example.ui.screens.ReturnsScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CyberGlassBackground
import com.example.ui.theme.LocalCyberColors
import com.example.ui.theme.StockInventoryTheme
import com.example.util.SoundAndSpeechHelper
import com.example.util.stringsFor
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var localDarkTheme by remember { mutableStateOf(true) }
    var localLang by remember { mutableStateOf("km") }

    val user = currentUser
    if (user == null) {
        StockInventoryTheme(darkTheme = localDarkTheme) {
            AuthScreen(
                isDark = localDarkTheme,
                langCode = localLang,
                onToggleTheme = { localDarkTheme = !localDarkTheme },
                onToggleLang = { localLang = if (localLang == "km") "en" else "km" },
                onAuthSuccess = {}
            )
        }
    } else {
        val uid = user.uid
        key(uid) {
            MainWorkspace(
                currentUserId = uid,
                ownerName = user.displayName ?: user.email?.substringBefore("@") ?: "Admin",
                ownerEmail = user.email.orEmpty()
            )
        }
    }
}

@Composable
private fun MainWorkspace(
    currentUserId: String,
    ownerName: String,
    ownerEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val soundHelper = remember(context) { SoundAndSpeechHelper(context) }

    DisposableEffect(soundHelper) {
        onDispose { soundHelper.release() }
    }

    val viewModel: InventoryViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                InventoryViewModel(
                    repository = InventoryRepository(db),
                    soundHelper = soundHelper,
                    currentUserId = currentUserId,
                    ownerDisplayName = ownerName,
                    ownerEmail = ownerEmail
                )
            }
        }
    )

    val config by viewModel.workspaceConfig.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val scanMode by viewModel.scanMode.collectAsStateWithLifecycle()
    val deliverySubTab by viewModel.deliverySubTab.collectAsStateWithLifecycle()
    val selectedBranch by viewModel.selectedBranch.collectAsStateWithLifecycle()
    val operator by viewModel.activeOperator.collectAsStateWithLifecycle()
    val lastScannedItem by viewModel.lastScannedItem.collectAsStateWithLifecycle()
    val banner by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val cloudConnected by viewModel.cloudConnected.collectAsStateWithLifecycle()

    val inventoryItems by viewModel.inventoryItems.collectAsStateWithLifecycle()
    val shipments by viewModel.provinceShipments.collectAsStateWithLifecycle()
    val returnsList by viewModel.warehouseReturns.collectAsStateWithLifecycle()
    val issuesList by viewModel.customerIssues.collectAsStateWithLifecycle()
    val auditRecords by viewModel.auditRecords.collectAsStateWithLifecycle()
    val staffMembers by viewModel.staffMembers.collectAsStateWithLifecycle()

    var detailItem by remember { mutableStateOf<InventoryItem?>(null) }
    var stickerItem by remember { mutableStateOf<InventoryItem?>(null) }
    var receiptShipment by remember { mutableStateOf<ProvinceShipment?>(null) }

    val strings = stringsFor(config.languageCode)

    // Auto-dismiss transient toast/banner
    LaunchedEffect(banner) {
        if (banner != null) {
            delay(3200)
            viewModel.clearBanner()
        }
    }

    // BackHandler returns secondary tabs back to Scanner
    BackHandler(enabled = selectedTab != MainTab.SCANNER) {
        viewModel.selectTab(MainTab.SCANNER)
    }

    StockInventoryTheme(darkTheme = config.darkThemeEnabled) {
        val cyber = LocalCyberColors.current

        if (detailItem != null) {
            ItemDetailDialog(
                item = detailItem!!,
                strings = strings,
                onPrintSticker = { item ->
                    detailItem = null
                    stickerItem = item
                },
                onDismiss = { detailItem = null }
            )
        }
        if (stickerItem != null) {
            ItemStickerDialog(
                item = stickerItem!!,
                appTitle = config.appTitle,
                strings = strings,
                onDismiss = { stickerItem = null }
            )
        }
        if (receiptShipment != null) {
            ThermalReceiptDialog(
                shipment = receiptShipment!!,
                appTitle = config.appTitle,
                strings = strings,
                onDismiss = { receiptShipment = null }
            )
        }

        val tabs = remember(strings) {
            listOf(
                Triple(MainTab.SCANNER, strings.tabScanner, Icons.Rounded.QrCodeScanner),
                Triple(MainTab.RECORDS, strings.tabRecords, Icons.AutoMirrored.Rounded.ListAlt),
                Triple(MainTab.DELIVERY, strings.tabDelivery, Icons.Rounded.LocalShipping),
                Triple(MainTab.PROVINCE, strings.tabProvince, Icons.Rounded.ReceiptLong),
                Triple(MainTab.AUDIT, strings.tabAudit, Icons.Rounded.FactCheck),
                Triple(MainTab.RETURNS, strings.tabReturns, Icons.AutoMirrored.Rounded.AssignmentReturn),
                Triple(MainTab.SETTINGS, strings.tabSettings, Icons.Rounded.Settings)
            )
        }

        CyberGlassBackground {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 720.dp

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        Surface(
                            color = cyber.glassSurface,
                            border = BorderStroke(1.dp, cyber.subtleBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.statusBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = config.appTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = (if (cloudConnected) cyber.emeraldAccent else cyber.amberAccent).copy(alpha = 0.16f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        if (cloudConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                                        contentDescription = null,
                                                        tint = if (cloudConnected) cyber.emeraldAccent else cyber.amberAccent,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = if (cloudConnected) strings.cloudOnline else strings.cloudSyncing,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (cloudConnected) cyber.emeraldAccent else cyber.amberAccent
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${operator.role}: ${operator.fullName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cyber.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { viewModel.toggleVoiceMuted() },
                                            modifier = Modifier.testTag("header_voice_toggle")
                                        ) {
                                            Icon(
                                                if (config.voiceMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                                contentDescription = "Voice Toggle",
                                                tint = if (config.voiceMuted) cyber.textSecondary else cyber.cyanAccent
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.toggleLanguage() },
                                            modifier = Modifier.testTag("header_lang_toggle")
                                        ) {
                                            Icon(Icons.Rounded.Translate, contentDescription = "Language", tint = cyber.cyanAccent)
                                        }
                                        IconButton(
                                            onClick = { viewModel.toggleDarkTheme() },
                                            modifier = Modifier.testTag("header_theme_toggle")
                                        ) {
                                            Icon(
                                                if (config.darkThemeEnabled) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                                contentDescription = "Theme",
                                                tint = cyber.amberAccent
                                            )
                                        }
                                    }
                                }

                                AnimatedVisibility(visible = banner != null) {
                                    if (banner != null) {
                                        val (msg, isErr) = banner!!
                                        val col = if (isErr) cyber.roseAccent else cyber.emeraldAccent
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = col.copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, col.copy(alpha = 0.5f)),
                                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                                        ) {
                                            Text(
                                                text = msg,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = col,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    },
                    bottomBar = {
                        if (!useRail) {
                            Surface(
                                color = cyber.glassSurface,
                                border = BorderStroke(1.dp, cyber.subtleBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .navigationBarsPadding()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    tabs.forEach { (tab, label, icon) ->
                                        val selected = selectedTab == tab
                                        Surface(
                                            onClick = { viewModel.selectTab(tab) },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selected) cyber.cyanAccent.copy(alpha = 0.18f) else Color.Transparent,
                                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Icon(
                                                    icon,
                                                    contentDescription = label,
                                                    tint = if (selected) cyber.cyanAccent else cyber.textSecondary,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (selected) cyber.cyanAccent else cyber.textSecondary,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = cyber.glassSurface,
                                modifier = Modifier.fillMaxHeight().navigationBarsPadding()
                            ) {
                                tabs.forEach { (tab, label, icon) ->
                                    NavigationRailItem(
                                        selected = selectedTab == tab,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = { Icon(icon, contentDescription = label) },
                                        label = { Text(label, maxLines = 1) },
                                        modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            when (selectedTab) {
                                MainTab.SCANNER -> ScannerScreen(
                                    strings = strings,
                                    config = config,
                                    operator = operator,
                                    scanMode = scanMode,
                                    selectedBranch = viewModel.effectiveBranch(),
                                    lastScannedItem = lastScannedItem,
                                    onSetScanMode = viewModel::setScanMode,
                                    onSelectBranch = viewModel::setSelectedBranch,
                                    onScanSubmitted = viewModel::processStockScan,
                                    onOpenItemDetail = { detailItem = it }
                                )
                                MainTab.RECORDS -> RecordsScreen(
                                    strings = strings,
                                    items = inventoryItems,
                                    config = config,
                                    operator = operator,
                                    todayDate = viewModel.todayDate(),
                                    onQuickOpen = viewModel::quickOpenItem,
                                    onPrintSticker = { stickerItem = it },
                                    onDeleteItem = viewModel::deleteItem,
                                    onOpenDetail = { detailItem = it },
                                    onShowMessage = { msg -> viewModel.showBanner(msg) }
                                )
                                MainTab.DELIVERY -> DeliveryScreen(
                                    strings = strings,
                                    config = config,
                                    subTab = deliverySubTab,
                                    items = inventoryItems,
                                    onSelectSubTab = viewModel::setDeliverySubTab,
                                    onDeliveryScan = viewModel::processDeliveryScan
                                )
                                MainTab.PROVINCE -> ProvinceScreen(
                                    strings = strings,
                                    config = config,
                                    shipments = shipments,
                                    onSaveShipment = viewModel::saveProvincialShipment,
                                    onOpenReceipt = { receiptShipment = it }
                                )
                                MainTab.AUDIT -> AuditScreen(
                                    strings = strings,
                                    auditRecords = auditRecords,
                                    onAuditScan = viewModel::processAuditScan
                                )
                                MainTab.RETURNS -> ReturnsScreen(
                                    strings = strings,
                                    config = config,
                                    operator = operator,
                                    returnsList = returnsList,
                                    issuesList = issuesList,
                                    onSubmitReturn = viewModel::submitWarehouseReturn,
                                    onSubmitIssue = viewModel::submitCustomerIssue,
                                    onDeleteReturn = viewModel::deleteReturn,
                                    onDeleteIssue = viewModel::deleteIssue
                                )
                                MainTab.SETTINGS -> SettingsScreen(
                                    strings = strings,
                                    config = config,
                                    operator = operator,
                                    staffMembers = staffMembers,
                                    googleEmail = ownerEmail,
                                    databaseId = context.getString(R.string.firestore_database_id),
                                    onUpdateTelegram = viewModel::updateTelegramConfig,
                                    onTestTelegram = viewModel::testTelegramAlert,
                                    onUpdateMasterList = viewModel::updateMasterList,
                                    onUpdateBrandingAndPin = viewModel::updateBrandingAndPin,
                                    onRegisterStaff = viewModel::registerStaffMember,
                                    onApproveStaff = viewModel::approveStaff,
                                    onRejectStaff = viewModel::rejectStaff,
                                    onDeleteStaff = viewModel::deleteStaff,
                                    onSwitchOperator = viewModel::switchOperator,
                                    onSignOutGoogle = { signOutUser(credentialManager, scope) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
