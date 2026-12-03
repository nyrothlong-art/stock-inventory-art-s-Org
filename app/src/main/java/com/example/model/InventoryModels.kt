package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class InventoryStatus(val wireValue: String) {
    IN_STOCK("IN_STOCK"),
    OPENED("OPENED"),
    DISPATCHED("DISPATCHED"),
    DELIVERED("DELIVERED"),
    PROVINCE("PROVINCE");

    companion object {
        fun fromWire(raw: String?): InventoryStatus =
            entries.firstOrNull { it.wireValue == raw } ?: IN_STOCK
    }
}

enum class IssueCategory(val wireValue: String) {
    DAMAGED("DAMAGED"),
    WRONG_COLOR("WRONG_COLOR"),
    WRONG_SIZE("WRONG_SIZE"),
    OTHER("OTHER");

    companion object {
        fun fromWire(raw: String?): IssueCategory =
            entries.firstOrNull { it.wireValue == raw } ?: OTHER
    }
}

enum class AuditResult(val wireValue: String) {
    VERIFIED("VERIFIED"),
    WARNING("WARNING"),
    MISSING("MISSING");

    companion object {
        fun fromWire(raw: String?): AuditResult =
            entries.firstOrNull { it.wireValue == raw } ?: MISSING
    }
}

enum class ApprovalStatus(val wireValue: String) {
    APPROVED("APPROVED"),
    PENDING("PENDING"),
    REJECTED("REJECTED");

    companion object {
        fun fromWire(raw: String?): ApprovalStatus =
            entries.firstOrNull { it.wireValue == raw } ?: PENDING
    }
}

enum class ScanMode { IN, OUT }

enum class DeliverySubTab { DISPATCH, DELIVERED }

enum class MainTab {
    SCANNER,
    RECORDS,
    DELIVERY,
    PROVINCE,
    AUDIT,
    RETURNS,
    SETTINGS
}

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val trackingCode: String = "",
    val branch: String = "",
    val status: String = InventoryStatus.IN_STOCK.wireValue,
    val carrier: String = "",
    val photoBase64: String? = null,
    val inDate: String = "",
    val inBy: String = "",
    val inTime: String = "",
    val openDate: String? = null,
    val openBy: String? = null,
    val openTime: String? = null,
    val dispatchDate: String? = null,
    val dispatchBy: String? = null,
    val dispatchTime: String? = null,
    val deliveredDate: String? = null,
    val deliveredBy: String? = null,
    val deliveredTime: String? = null,
    val provinceCompany: String? = null,
    val provinceDest: String? = null,
    val provinceReceiverPhone: String? = null,
    val provinceSenderPhone: String? = null,
    val provinceBatchId: String? = null,
    val auditNote: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "trackingCode" to trackingCode.take(128),
            "branch" to branch.take(64),
            "status" to InventoryStatus.fromWire(status).wireValue,
            "carrier" to carrier.take(64),
            "photoBase64" to photoBase64?.take(250_000),
            "inDate" to inDate.take(20),
            "inBy" to inBy.take(80),
            "inTime" to inTime.take(40),
            "openDate" to openDate?.take(20),
            "openBy" to openBy?.take(80),
            "openTime" to openTime?.take(40),
            "dispatchDate" to dispatchDate?.take(20),
            "dispatchBy" to dispatchBy?.take(80),
            "dispatchTime" to dispatchTime?.take(40),
            "deliveredDate" to deliveredDate?.take(20),
            "deliveredBy" to deliveredBy?.take(80),
            "deliveredTime" to deliveredTime?.take(40),
            "provinceCompany" to provinceCompany?.take(64),
            "provinceDest" to provinceDest?.take(120),
            "provinceReceiverPhone" to provinceReceiverPhone?.take(32),
            "provinceSenderPhone" to provinceSenderPhone?.take(32),
            "provinceBatchId" to provinceBatchId?.take(64),
            "auditNote" to auditNote?.take(200),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class ProvinceShipment(
    @DocumentId val id: String = "",
    val batchCode: String = "",
    val company: String = "",
    val receiverPhone: String = "",
    val senderPhone: String = "",
    val destination: String = "",
    val branch: String = "",
    val trackingCodes: List<String> = emptyList(),
    val packageCount: Long = 0L,
    val createdDate: String = "",
    val createdTime: String = "",
    val createdBy: String = "",
    val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "batchCode" to batchCode.take(64),
        "company" to company.take(64),
        "receiverPhone" to receiverPhone.take(32),
        "senderPhone" to senderPhone.take(32),
        "destination" to destination.take(120),
        "branch" to branch.take(64),
        "trackingCodes" to trackingCodes.take(200),
        "packageCount" to packageCount.coerceIn(1L, 500L),
        "createdDate" to createdDate.take(20),
        "createdTime" to createdTime.take(40),
        "createdBy" to createdBy.take(80),
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class WarehouseReturn(
    @DocumentId val id: String = "",
    val branch: String = "",
    val trackingCode: String = "",
    val reason: String = "",
    val warehouseLocation: String = "",
    val photoBase64: String? = null,
    val recordedBy: String = "",
    val recordedDate: String = "",
    val recordedTime: String = "",
    val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "branch" to branch.take(64),
            "trackingCode" to trackingCode.take(128),
            "reason" to reason.take(300),
            "warehouseLocation" to warehouseLocation.take(120),
            "photoBase64" to photoBase64?.take(250_000),
            "recordedBy" to recordedBy.take(80),
            "recordedDate" to recordedDate.take(20),
            "recordedTime" to recordedTime.take(40),
            "createdAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class CustomerIssue(
    @DocumentId val id: String = "",
    val branch: String = "",
    val trackingCode: String = "",
    val category: String = IssueCategory.DAMAGED.wireValue,
    val notes: String = "",
    val photoBase64: String? = null,
    val recordedBy: String = "",
    val recordedDate: String = "",
    val recordedTime: String = "",
    val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "branch" to branch.take(64),
            "trackingCode" to trackingCode.take(128),
            "category" to IssueCategory.fromWire(category).wireValue,
            "notes" to notes.take(400),
            "photoBase64" to photoBase64?.take(250_000),
            "recordedBy" to recordedBy.take(80),
            "recordedDate" to recordedDate.take(20),
            "recordedTime" to recordedTime.take(40),
            "createdAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class AuditRecord(
    @DocumentId val id: String = "",
    val trackingCode: String = "",
    val branch: String = "",
    val result: String = AuditResult.VERIFIED.wireValue,
    val inventoryStatus: String = "",
    val auditorName: String = "",
    val auditDate: String = "",
    val auditTime: String = "",
    val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "trackingCode" to trackingCode.take(128),
        "branch" to branch.take(64),
        "result" to AuditResult.fromWire(result).wireValue,
        "inventoryStatus" to inventoryStatus.take(32),
        "auditorName" to auditorName.take(80),
        "auditDate" to auditDate.take(20),
        "auditTime" to auditTime.take(40),
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class StaffMember(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val branch: String = "",
    val role: String = "Staff",
    val approvalStatus: String = ApprovalStatus.PENDING.wireValue,
    val pinCode: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val isAdminRole: Boolean
        get() = role.equals("Admin", ignoreCase = true)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "fullName" to fullName.take(80),
        "username" to username.take(40),
        "email" to email.take(120),
        "branch" to branch.take(64),
        "role" to role.take(40),
        "approvalStatus" to ApprovalStatus.fromWire(approvalStatus).wireValue,
        "pinCode" to pinCode.take(20),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

data class TelegramGroup(
    val chatId: String,
    val label: String,
    val enabled: Boolean
) {
    fun encode(): String = "${chatId.replace("|", "")}|${label.replace("|", "")}|${if (enabled) "1" else "0"}"

    companion object {
        fun decode(raw: String): TelegramGroup {
            val parts = raw.split("|")
            return TelegramGroup(
                chatId = parts.getOrElse(0) { "" }.trim(),
                label = parts.getOrElse(1) { "Group" }.ifBlank { "Group" },
                enabled = parts.getOrElse(2) { "1" } == "1"
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class WorkspaceConfig(
    @DocumentId val id: String = "",
    val appTitle: String = "Stock Inventory Ultimate Pro",
    val adminPin: String = "8888",
    val branches: List<String> = listOf("Phnom Penh HQ", "Siem Reap", "Battambang", "Sihanoukville"),
    val deliveryCarriers: List<String> = listOf("Motor", "Tuk Tuk", "Car", "J&T", "VET", "Metfone"),
    val provincialCompanies: List<String> = listOf("VET", "J&T", "Larryta", "Capitol", "Sorya", "Taxi"),
    val customRoles: List<String> = listOf("Admin", "Staff", "Operator", "Manager", "Auditor"),
    val telegramEnabled: Boolean = false,
    val telegramBotToken: String = "",
    val telegramGroupEntries: List<String> = emptyList(),
    val languageCode: String = "km",
    val darkThemeEnabled: Boolean = true,
    val voiceMuted: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun parsedTelegramGroups(): List<TelegramGroup> =
        telegramGroupEntries.mapNotNull { entry ->
            val g = TelegramGroup.decode(entry)
            if (g.chatId.isBlank()) null else g
        }

    fun toCreateMap(): Map<String, Any> = mapOf(
        "appTitle" to appTitle.ifBlank { "Stock Inventory Ultimate Pro" }.take(80),
        "adminPin" to adminPin.ifBlank { "8888" }.take(20),
        "branches" to branches.ifEmpty { listOf("Phnom Penh HQ") }.take(50),
        "deliveryCarriers" to deliveryCarriers.ifEmpty { listOf("Motor") }.take(50),
        "provincialCompanies" to provincialCompanies.ifEmpty { listOf("VET") }.take(50),
        "customRoles" to customRoles.ifEmpty { listOf("Admin", "Staff") }.take(30),
        "telegramEnabled" to telegramEnabled,
        "telegramBotToken" to telegramBotToken.take(200),
        "telegramGroupEntries" to telegramGroupEntries.take(30),
        "languageCode" to if (languageCode == "en") "en" else "km",
        "darkThemeEnabled" to darkThemeEnabled,
        "voiceMuted" to voiceMuted,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
