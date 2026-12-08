package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class SavedVehicle(
    @DocumentId val id: String = "",
    val userId: String = "",
    val vin: String = "",
    val make: String = "",
    val model: String = "",
    val modelYear: String = "",
    val engineInfo: String = "",
    val fuelType: String = "",
    val transmission: String = "",
    val bodyClass: String = "",
    val plantCountry: String = "",
    val plateNumber: String? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val displayTitle: String
        get() = listOf(modelYear, make, model).filter { it.isNotBlank() }.joinToString(" ")
}

enum class QuoteStatus(val labelTr: String) {
    DRAFT("Taslak"),
    SENT("Gönderildi"),
    APPROVED("Onaylandı");

    companion object {
        fun fromRaw(raw: String?): QuoteStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

@Keep
@IgnoreExtraProperties
data class CustomerQuote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String? = null,
    val vin: String = "",
    val vehicleTitle: String = "",
    val status: String = QuoteStatus.DRAFT.name,
    val marginPercent: Long = 20L,
    val totalNetTry: Double = 0.0,
    val totalWithMarginTry: Double = 0.0,
    val itemCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: QuoteStatus
        get() = QuoteStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class QuoteLineItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val oemCode: String = "",
    val partName: String = "",
    val brand: String = "",
    val quantity: Long = 1L,
    val unitPriceTry: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
