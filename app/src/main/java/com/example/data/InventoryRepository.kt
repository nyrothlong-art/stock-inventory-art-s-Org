package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AuditRecord
import com.example.model.CustomerIssue
import com.example.model.InventoryItem
import com.example.model.InventoryStatus
import com.example.model.ProvinceShipment
import com.example.model.StaffMember
import com.example.model.WarehouseReturn
import com.example.model.WorkspaceConfig
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class InventoryRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun safeDocId(): String = UUID.randomUUID().toString()

    // --- Real-time Observation Streams ---

    fun observeInventory(userId: String): Flow<List<InventoryItem>> = flow {
        val path = "users/$userId/inventory_items"
        emitAll(
            db.collection("users").document(userId).collection("inventory_items")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        InventoryItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                }
        )
    }

    fun observeShipments(userId: String): Flow<List<ProvinceShipment>> = flow {
        val path = "users/$userId/province_shipments"
        emitAll(
            db.collection("users").document(userId).collection("province_shipments")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ProvinceShipment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                }
        )
    }

    fun observeReturns(userId: String): Flow<List<WarehouseReturn>> = flow {
        val path = "users/$userId/warehouse_returns"
        emitAll(
            db.collection("users").document(userId).collection("warehouse_returns")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WarehouseReturn::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                }
        )
    }

    fun observeIssues(userId: String): Flow<List<CustomerIssue>> = flow {
        val path = "users/$userId/customer_issues"
        emitAll(
            db.collection("users").document(userId).collection("customer_issues")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomerIssue::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                }
        )
    }

    fun observeAudits(userId: String): Flow<List<AuditRecord>> = flow {
        val path = "users/$userId/audit_records"
        emitAll(
            db.collection("users").document(userId).collection("audit_records")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AuditRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                }
        )
    }

    fun observeStaff(userId: String): Flow<List<StaffMember>> = flow {
        val path = "users/$userId/staff_members"
        emitAll(
            db.collection("users").document(userId).collection("staff_members")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StaffMember::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                }
        )
    }

    fun observeConfig(userId: String): Flow<WorkspaceConfig> = flow {
        val path = "users/$userId/workspace/settings"
        emitAll(
            db.collection("users").document(userId).collection("workspace").document("settings")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            WorkspaceConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: WorkspaceConfig()
                    } else {
                        WorkspaceConfig()
                    }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, userId)
                }
        )
    }

    private fun handleFlowError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        userId: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // --- Mutations ---

    suspend fun ensureWorkspaceInitialized(
        userId: String,
        defaultOwnerName: String,
        defaultEmail: String
    ): Result<Unit> {
        val configPath = "users/$userId/workspace/settings"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }

            val configRef = db.collection("users").document(uid)
                .collection("workspace").document("settings")
            val configSnap = configRef.get().await()
            if (!configSnap.exists()) {
                configRef.set(WorkspaceConfig().toCreateMap()).await()
            }

            val staffCol = db.collection("users").document(uid).collection("staff_members")
            val staffSnap = staffCol.get().await()
            if (staffSnap.isEmpty) {
                val masterAdmin = StaffMember(
                    fullName = defaultOwnerName.ifBlank { "Master Admin" }.take(80),
                    username = "admin",
                    email = defaultEmail.take(120),
                    branch = "ALL",
                    role = "Admin",
                    approvalStatus = "APPROVED",
                    pinCode = "8888"
                )
                staffCol.document("master_admin").set(masterAdmin.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, configPath)
            Result.failure(e)
        }
    }

    suspend fun createInventoryItem(item: InventoryItem): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/inventory_items"
        return try {
            val uid = requireUserId()
            require(item.trackingCode.isNotBlank()) { "Tracking code cannot be empty." }
            val docId = safeDocId()
            val docRef = db.collection("users").document(uid)
                .collection("inventory_items").document(docId)
            docPath = docRef.path
            docRef.set(item.toCreateMap()).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateInventoryStatus(
        itemId: String,
        status: InventoryStatus,
        carrier: String? = null,
        photoBase64: String? = null,
        openDate: String? = null,
        openBy: String? = null,
        openTime: String? = null,
        dispatchDate: String? = null,
        dispatchBy: String? = null,
        dispatchTime: String? = null,
        deliveredDate: String? = null,
        deliveredBy: String? = null,
        deliveredTime: String? = null,
        provinceCompany: String? = null,
        provinceDest: String? = null,
        provinceReceiverPhone: String? = null,
        provinceSenderPhone: String? = null,
        provinceBatchId: String? = null,
        auditNote: String? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/inventory_items/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank()) { "Item ID must not be blank." }
            val docRef = db.collection("users").document(uid)
                .collection("inventory_items").document(itemId)
            docPath = docRef.path

            val updates = mutableMapOf<String, Any?>(
                "status" to status.wireValue,
                "carrier" to carrier?.take(64),
                "photoBase64" to photoBase64?.take(250_000),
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
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            val filtered = updates.filterValues { it != null } as Map<String, Any>
            docRef.update(filtered).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteInventoryItem(itemId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/inventory_items/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank()) { "Item ID must not be blank." }
            val docRef = db.collection("users").document(uid)
                .collection("inventory_items").document(itemId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createProvinceShipment(shipment: ProvinceShipment): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/province_shipments"
        return try {
            val uid = requireUserId()
            require(shipment.trackingCodes.isNotEmpty()) { "Shipment requires at least one tracking code." }
            val docId = safeDocId()
            val docRef = db.collection("users").document(uid)
                .collection("province_shipments").document(docId)
            docPath = docRef.path
            docRef.set(shipment.toCreateMap()).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createWarehouseReturn(entry: WarehouseReturn): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/warehouse_returns"
        return try {
            val uid = requireUserId()
            require(entry.trackingCode.isNotBlank() && entry.reason.isNotBlank()) {
                "Tracking code and reason are required."
            }
            val docRef = db.collection("users").document(uid)
                .collection("warehouse_returns").document(safeDocId())
            docPath = docRef.path
            docRef.set(entry.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWarehouseReturn(returnId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/warehouse_returns/$returnId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("warehouse_returns").document(returnId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createCustomerIssue(issue: CustomerIssue): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/customer_issues"
        return try {
            val uid = requireUserId()
            require(issue.trackingCode.isNotBlank()) { "Tracking code is required." }
            val docRef = db.collection("users").document(uid)
                .collection("customer_issues").document(safeDocId())
            docPath = docRef.path
            docRef.set(issue.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomerIssue(issueId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/customer_issues/$issueId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("customer_issues").document(issueId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createAuditRecord(record: AuditRecord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/audit_records"
        return try {
            val uid = requireUserId()
            require(record.trackingCode.isNotBlank()) { "Tracking code is required." }
            val docRef = db.collection("users").document(uid)
                .collection("audit_records").document(safeDocId())
            docPath = docRef.path
            docRef.set(record.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createStaffMember(member: StaffMember): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/staff_members"
        return try {
            val uid = requireUserId()
            require(member.fullName.isNotBlank() && member.username.isNotBlank()) {
                "Full name and username are required."
            }
            val docId = safeDocId()
            val docRef = db.collection("users").document(uid)
                .collection("staff_members").document(docId)
            docPath = docRef.path
            docRef.set(member.toCreateMap()).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateStaffApproval(staffId: String, approvalStatus: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/staff_members/$staffId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("staff_members").document(staffId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "approvalStatus" to approvalStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStaffMember(staffId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/staff_members/$staffId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("staff_members").document(staffId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateWorkspaceConfig(updates: Map<String, Any>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/workspace/settings"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("workspace").document("settings")
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(WorkspaceConfig().toCreateMap()).await()
            }
            val payload = updates.toMutableMap()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
