package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.EntryType
import com.example.data.model.ExcelChunkDoc
import com.example.data.model.ExcelRowItem
import com.example.data.model.PastWeekSummary
import com.example.data.model.RouteEntry
import com.example.data.model.SundayArchiveItem
import com.example.data.model.UserSettings
import com.google.firebase.Firebase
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

class GoScannerRepository(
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

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeRoutes(userId: String): Flow<List<RouteEntry>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/routes"
        emitAll(
            userDoc(userId).collection("routes")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RouteEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSettings(userId: String): Flow<UserSettings> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/settings/preferences"
        emitAll(
            userDoc(userId).collection("settings").document("preferences")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: UserSettings(userId = userId)
                    } else {
                        UserSettings(userId = userId)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePastWeeks(userId: String): Flow<List<PastWeekSummary>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/pastWeeks"
        emitAll(
            userDoc(userId).collection("pastWeeks")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PastWeekSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSundayArchive(userId: String): Flow<List<SundayArchiveItem>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/sundayArchive"
        emitAll(
            userDoc(userId).collection("sundayArchive")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SundayArchiveItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeExcelChunks(userId: String): Flow<List<ExcelChunkDoc>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/excelChunks"
        emitAll(
            userDoc(userId).collection("excelChunks")
                .orderBy("chunkIndex", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ExcelChunkDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addRoutesBatch(entries: List<RouteEntry>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/routes"
        return try {
            val uid = requireUserId()
            if (entries.isEmpty()) return Result.success(Unit)
            val routesCol = userDoc(uid).collection("routes")
            entries.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { entry ->
                    val cleanCode = entry.numero.trim().take(32)
                    require(cleanCode.isNotEmpty()) { "Código no puede estar vacío" }
                    require(entry.fecha.length == 10) { "Formato de fecha inválido" }
                    val safeTipo = EntryType.fromRaw(entry.tipo).name
                    val docRef = routesCol.document()
                    docPath = docRef.path
                    val payload = mapOf<String, Any?>(
                        "userId" to uid,
                        "fecha" to entry.fecha,
                        "numero" to cleanCode,
                        "tipo" to safeTipo,
                        "repetido" to entry.repetido,
                        "manual" to entry.manual,
                        "precioEspecial" to entry.precioEspecial?.coerceIn(0.0, 10000.0),
                        "nota" to entry.nota?.trim()?.take(500)?.takeIf { it.isNotEmpty() },
                        "notaMasiva" to entry.notaMasiva?.trim()?.take(200)?.takeIf { it.isNotEmpty() },
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    batch.set(docRef, payload)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateRoute(
        routeId: String,
        numero: String,
        tipo: EntryType,
        repetido: Boolean,
        precioEspecial: Double?,
        nota: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/routes/$routeId"
        return try {
            val uid = requireUserId()
            require(routeId.isNotBlank()) { "ID de ruta inválido" }
            val cleanCode = numero.trim().take(32)
            require(cleanCode.isNotEmpty()) { "El código no puede estar vacío" }
            val docRef = userDoc(uid).collection("routes").document(routeId)
            docPath = docRef.path
            val updateMap = mapOf<String, Any?>(
                "numero" to cleanCode,
                "tipo" to tipo.name,
                "repetido" to repetido,
                "precioEspecial" to precioEspecial?.coerceIn(0.0, 10000.0),
                "nota" to nota?.trim()?.take(500)?.takeIf { it.isNotEmpty() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun applyDayMassEdit(
        routeIds: List<String>,
        precioEspecial: Double?,
        notaMasiva: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/routes"
        return try {
            val uid = requireUserId()
            if (routeIds.isEmpty()) return Result.success(Unit)
            val routesCol = userDoc(uid).collection("routes")
            routeIds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id ->
                    val docRef = routesCol.document(id)
                    docPath = docRef.path
                    val updates = mutableMapOf<String, Any?>(
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (precioEspecial != null) {
                        updates["precioEspecial"] = precioEspecial.coerceIn(0.0, 10000.0)
                    }
                    if (!notaMasiva.isNullOrBlank()) {
                        updates["notaMasiva"] = notaMasiva.trim().take(200)
                    }
                    batch.update(docRef, updates)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun restoreDayRoutes(entries: List<RouteEntry>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/routes"
        return try {
            val uid = requireUserId()
            if (entries.isEmpty()) return Result.success(Unit)
            val routesCol = userDoc(uid).collection("routes")
            entries.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { entry ->
                    if (entry.id.isNotBlank()) {
                        val docRef = routesCol.document(entry.id)
                        docPath = docRef.path
                        batch.update(
                            docRef,
                            mapOf(
                                "precioEspecial" to entry.precioEspecial?.coerceIn(0.0, 10000.0),
                                "notaMasiva" to entry.notaMasiva?.trim()?.take(200),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRoutesByIds(routeIds: List<String>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/routes"
        return try {
            val uid = requireUserId()
            if (routeIds.isEmpty()) return Result.success(Unit)
            val routesCol = userDoc(uid).collection("routes")
            routeIds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id ->
                    if (id.isNotBlank()) {
                        val docRef = routesCol.document(id)
                        docPath = docRef.path
                        batch.delete(docRef)
                    }
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveSettings(
        precioPorPedido: Double? = null,
        metaSemanal: Double? = null,
        sufijoDistrito: String? = null,
        darkMode: Boolean? = null,
        lastWeekTotal: Double? = null,
        lastWeekClosedAt: Long? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/settings/preferences"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("settings").document("preferences")
            docPath = docRef.path
            val cachedSnap = runCatching { docRef.get(com.google.firebase.firestore.Source.CACHE).await() }.getOrNull()
            val exists = if (cachedSnap != null && cachedSnap.exists()) {
                true
            } else {
                docRef.get().await().exists()
            }
            if (!exists) {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "precioPorPedido" to (precioPorPedido ?: 5.0).coerceIn(0.0, 10000.0),
                    "metaSemanal" to (metaSemanal ?: 500.0).coerceIn(0.0, 1000000.0),
                    "sufijoDistrito" to (sufijoDistrito ?: "Miraflores").trim().take(100),
                    "darkMode" to (darkMode ?: false),
                    "lastWeekTotal" to lastWeekTotal?.coerceIn(0.0, 1000000.0),
                    "lastWeekClosedAt" to lastWeekClosedAt?.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any?>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                precioPorPedido?.let { updates["precioPorPedido"] = it.coerceIn(0.0, 10000.0) }
                metaSemanal?.let { updates["metaSemanal"] = it.coerceIn(0.0, 1000000.0) }
                sufijoDistrito?.let { updates["sufijoDistrito"] = it.trim().take(100) }
                darkMode?.let { updates["darkMode"] = it }
                lastWeekTotal?.let { updates["lastWeekTotal"] = it.coerceIn(0.0, 1000000.0) }
                lastWeekClosedAt?.let { updates["lastWeekClosedAt"] = it.coerceAtLeast(0L) }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveExcelFile(sheetName: String, rows: List<ExcelRowItem>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/excelChunks"
        return try {
            val uid = requireUserId()
            val sheetId = UUID.randomUUID().toString().replace("-", "")
            val cleanName = sheetName.trim().take(200).ifEmpty { "planilla.xlsx" }
            val col = userDoc(uid).collection("excelChunks")
            rows.chunked(200).forEachIndexed { idx, chunk ->
                val docRef = col.document()
                docPath = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "sheetId" to sheetId,
                    "sheetName" to cleanName,
                    "chunkIndex" to idx.toLong(),
                    "rows" to chunk.map { it.toMap() },
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearAllExcelChunks(chunkIds: List<String>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/excelChunks"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("excelChunks")
            chunkIds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id ->
                    if (id.isNotBlank()) {
                        val docRef = col.document(id)
                        docPath = docRef.path
                        batch.delete(docRef)
                    }
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearSundayArchive(archiveIds: List<String>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sundayArchive"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("sundayArchive")
            archiveIds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id ->
                    if (id.isNotBlank()) {
                        val docRef = col.document(id)
                        docPath = docRef.path
                        batch.delete(docRef)
                    }
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun closeWeekAndClear(
        closedAtIso: String,
        totalAuditado: Double,
        metaSemanal: Double,
        totalItemsCount: Int,
        sundayItems: List<RouteEntry>,
        routeIdsToDelete: List<String>,
        excelChunkIdsToDelete: List<String>
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/pastWeeks"
        return try {
            val uid = requireUserId()
            val nowMillis = System.currentTimeMillis()
            val expiryMillis = nowMillis + 48L * 60L * 60L * 1000L

            // 1. Add past week summary
            val weekRef = userDoc(uid).collection("pastWeeks").document()
            docPath = weekRef.path
            weekRef.set(
                mapOf(
                    "userId" to uid,
                    "closedAtIso" to closedAtIso.take(40),
                    "total" to totalAuditado.coerceIn(0.0, 1000000.0),
                    "meta" to metaSemanal.coerceIn(0.0, 1000000.0),
                    "count" to totalItemsCount.toLong().coerceIn(0L, 100000L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // 2. Save Sunday archive items (48h)
            if (sundayItems.isNotEmpty()) {
                val archCol = userDoc(uid).collection("sundayArchive")
                sundayItems.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { entry ->
                        val docRef = archCol.document()
                        docPath = docRef.path
                        batch.set(
                            docRef,
                            mapOf(
                                "userId" to uid,
                                "codigo" to entry.numero.take(32),
                                "tipo" to EntryType.fromRaw(entry.tipo).name,
                                "manual" to entry.manual,
                                "expiresAtMillis" to expiryMillis,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.commit().await()
                }
            }

            // 3. Update settings with last week notch info
            saveSettings(
                lastWeekTotal = totalAuditado,
                lastWeekClosedAt = nowMillis
            ).getOrThrow()

            // 4. Delete current week routes and Excel chunks
            deleteRoutesByIds(routeIdsToDelete).getOrThrow()
            clearAllExcelChunks(excelChunkIdsToDelete).getOrThrow()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearAllCurrentData(
        routeIds: List<String>,
        excelChunkIds: List<String>
    ): Result<Unit> {
        return try {
            deleteRoutesByIds(routeIds).getOrThrow()
            clearAllExcelChunks(excelChunkIds).getOrThrow()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun replaceAllRoutesFromBackup(
        existingRouteIds: List<String>,
        restoredRoutes: List<RouteEntry>
    ): Result<Unit> {
        return try {
            deleteRoutesByIds(existingRouteIds).getOrThrow()
            addRoutesBatch(restoredRoutes).getOrThrow()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
