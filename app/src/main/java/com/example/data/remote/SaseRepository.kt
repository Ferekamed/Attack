package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.CustomerQuote
import com.example.data.model.QuoteLineItem
import com.example.data.model.QuoteStatus
import com.example.data.model.SavedVehicle
import com.example.data.vin.DecodedVinResult
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToLong

class SaseRepository(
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
            ?: throw IllegalStateException("Firestore erişimi için Google ile giriş yapılmalıdır.")
    }

    fun observeVehicles(userId: String): Flow<List<SavedVehicle>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Kullanıcı kimliği uyuşmuyor." }
        val path = "users/$uid/vehicles"
        emitAll(
            db.collection("users").document(uid).collection("vehicles")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedVehicle::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveVehicle(
        decoded: DecodedVinResult,
        plateNumber: String?,
        notes: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/vehicles/${decoded.vin}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("vehicles").document(decoded.vin)
            docPath = docRef.path

            val cleanPlate = plateNumber?.trim()?.take(16)?.takeIf { it.isNotEmpty() }
            val cleanNotes = notes?.trim()?.take(300)?.takeIf { it.isNotEmpty() }

            val existing = docRef.get().await()
            if (existing.exists()) {
                val updateMap = buildMap<String, Any> {
                    put("plateNumber", cleanPlate ?: "")
                    put("notes", cleanNotes ?: "")
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updateMap).await()
            } else {
                val createPayload = mapOf(
                    "userId" to uid,
                    "vin" to decoded.vin,
                    "make" to decoded.make.take(60).ifBlank { "Bilinmiyor" },
                    "model" to decoded.model.take(80).ifBlank { "Model" },
                    "modelYear" to decoded.modelYear.take(10),
                    "engineInfo" to decoded.engineInfo.take(120),
                    "fuelType" to decoded.fuelType.take(40),
                    "transmission" to decoded.transmission.take(60),
                    "bodyClass" to decoded.bodyClass.take(60),
                    "plantCountry" to decoded.plantCountry.take(60),
                    "plateNumber" to cleanPlate,
                    "notes" to cleanNotes,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateVehicleNotes(
        vehicleId: String,
        plateNumber: String,
        notes: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/vehicles/$vehicleId"
        return try {
            val uid = requireUserId()
            require(vehicleId.isNotBlank()) { "Araç kimliği boş olamaz." }
            val docRef = db.collection("users").document(uid).collection("vehicles").document(vehicleId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "plateNumber" to plateNumber.trim().take(16),
                    "notes" to notes.trim().take(300),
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

    suspend fun deleteVehicle(vehicleId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/vehicles/$vehicleId"
        return try {
            val uid = requireUserId()
            require(vehicleId.isNotBlank()) { "Araç kimliği boş olamaz." }
            val docRef = db.collection("users").document(uid).collection("vehicles").document(vehicleId)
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

    fun observeQuotes(userId: String): Flow<List<CustomerQuote>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Kullanıcı kimliği uyuşmuyor." }
        val path = "users/$uid/quotes"
        emitAll(
            db.collection("users").document(uid).collection("quotes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomerQuote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeQuoteItems(userId: String, quoteId: String): Flow<List<QuoteLineItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Kullanıcı kimliği uyuşmuyor." }
        require(quoteId.isNotBlank()) { "Teklif kimliği boş olamaz." }
        val path = "users/$uid/quotes/$quoteId/items"
        emitAll(
            db.collection("users").document(uid)
                .collection("quotes").document(quoteId)
                .collection("items")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        QuoteLineItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createQuote(
        customerName: String,
        customerPhone: String?,
        vin: String,
        vehicleTitle: String,
        marginPercent: Long
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quotes"
        return try {
            val uid = requireUserId()
            val cleanCustomer = customerName.trim().take(80)
            require(cleanCustomer.isNotEmpty()) { "Müşteri adı zorunludur." }
            val cleanVin = vin.trim().uppercase()
            require(cleanVin.length == 17) { "Geçerli 17 haneli şase numarası gereklidir." }
            val boundedMargin = marginPercent.coerceIn(0L, 200L)
            val cleanPhone = customerPhone?.trim()?.take(30)?.takeIf { it.isNotEmpty() }

            val docRef = db.collection("users").document(uid).collection("quotes").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "customerName" to cleanCustomer,
                "customerPhone" to cleanPhone,
                "vin" to cleanVin,
                "vehicleTitle" to vehicleTitle.trim().take(120).ifBlank { cleanVin },
                "status" to QuoteStatus.DRAFT.name,
                "marginPercent" to boundedMargin,
                "totalNetTry" to 0.0,
                "totalWithMarginTry" to 0.0,
                "itemCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addPartToQuote(
        quoteId: String,
        oemCode: String,
        partName: String,
        brand: String,
        quantity: Long,
        unitPriceTry: Double
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quotes/$quoteId/items"
        return try {
            val uid = requireUserId()
            require(quoteId.isNotBlank()) { "Teklif kimliği geçersiz." }
            val quoteRef = db.collection("users").document(uid).collection("quotes").document(quoteId)
            val quoteSnap = quoteRef.get().await()
            val status = quoteSnap.getString("status")
            if (status == QuoteStatus.APPROVED.name) {
                return Result.failure(IllegalStateException("Onaylanmış teklife parça eklenemez."))
            }

            val itemRef = quoteRef.collection("items").document()
            docPath = itemRef.path

            val safeQty = quantity.coerceIn(1L, 100L)
            val safePrice = unitPriceTry.coerceIn(0.0, 1_000_000.0)
            val itemPayload = mapOf(
                "userId" to uid,
                "oemCode" to oemCode.trim().take(40).ifBlank { "OEM" },
                "partName" to partName.trim().take(120).ifBlank { "Yedek Parça" },
                "brand" to brand.trim().take(60).ifBlank { "Orijinal" },
                "quantity" to safeQty,
                "unitPriceTry" to safePrice,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            itemRef.set(itemPayload).await()
            recalculateQuoteTotalsInternal(uid, quoteId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateQuoteItemQuantity(
        quoteId: String,
        itemId: String,
        newQuantity: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quotes/$quoteId/items/$itemId"
        return try {
            val uid = requireUserId()
            val safeQty = newQuantity.coerceIn(1L, 100L)
            val itemRef = db.collection("users").document(uid)
                .collection("quotes").document(quoteId)
                .collection("items").document(itemId)
            docPath = itemRef.path
            itemRef.update(
                mapOf(
                    "quantity" to safeQty,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recalculateQuoteTotalsInternal(uid, quoteId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeQuoteItem(quoteId: String, itemId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quotes/$quoteId/items/$itemId"
        return try {
            val uid = requireUserId()
            val itemRef = db.collection("users").document(uid)
                .collection("quotes").document(quoteId)
                .collection("items").document(itemId)
            docPath = itemRef.path
            itemRef.delete().await()
            recalculateQuoteTotalsInternal(uid, quoteId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateQuoteMeta(
        quoteId: String,
        customerName: String,
        customerPhone: String,
        marginPercent: Long,
        status: QuoteStatus
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quotes/$quoteId"
        return try {
            val uid = requireUserId()
            val quoteRef = db.collection("users").document(uid).collection("quotes").document(quoteId)
            docPath = quoteRef.path
            val snap = quoteRef.get().await()
            val currentNet = snap.getDouble("totalNetTry") ?: 0.0
            val boundedMargin = marginPercent.coerceIn(0L, 200L)
            val totalWithMargin = computeMarginTotal(currentNet, boundedMargin)

            quoteRef.update(
                mapOf(
                    "customerName" to customerName.trim().take(80).ifBlank { "Müşteri" },
                    "customerPhone" to customerPhone.trim().take(30),
                    "marginPercent" to boundedMargin,
                    "totalWithMarginTry" to totalWithMargin,
                    "status" to status.name,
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

    suspend fun deleteQuote(quoteId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quotes/$quoteId"
        return try {
            val uid = requireUserId()
            val quoteRef = db.collection("users").document(uid).collection("quotes").document(quoteId)
            docPath = quoteRef.path
            val itemsSnap = quoteRef.collection("items").get().await()
            for (itemDoc in itemsSnap.documents) {
                itemDoc.reference.delete().await()
            }
            quoteRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun recalculateQuoteTotalsInternal(uid: String, quoteId: String) {
        val quoteRef = db.collection("users").document(uid).collection("quotes").document(quoteId)
        val quoteSnap = quoteRef.get().await()
        if (!quoteSnap.exists()) return
        val marginPercent = (quoteSnap.getLong("marginPercent") ?: 20L).coerceIn(0L, 200L)

        val itemsSnap = quoteRef.collection("items").get().await()
        var netSum = 0.0
        for (doc in itemsSnap.documents) {
            val qty = (doc.getLong("quantity") ?: 1L).coerceIn(1L, 100L)
            val price = doc.getDouble("unitPriceTry") ?: 0.0
            netSum += qty * price
        }
        val roundedNet = (netSum * 100.0).roundToLong() / 100.0
        val totalWithMargin = computeMarginTotal(roundedNet, marginPercent)

        quoteRef.update(
            mapOf(
                "totalNetTry" to roundedNet,
                "totalWithMarginTry" to totalWithMargin,
                "itemCount" to itemsSnap.size().toLong().coerceIn(0L, 50L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private fun computeMarginTotal(net: Double, marginPercent: Long): Double {
        val raw = net * (1.0 + (marginPercent / 100.0))
        return (raw * 100.0).roundToLong() / 100.0
    }
}
