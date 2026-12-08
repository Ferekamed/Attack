package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.epc.EpcCatalogRepository
import com.example.data.epc.EpcPart
import com.example.data.epc.PartCategory
import com.example.data.model.CustomerQuote
import com.example.data.model.QuoteLineItem
import com.example.data.model.QuoteStatus
import com.example.data.model.SavedVehicle
import com.example.data.remote.SaseRepository
import com.example.data.vin.BrandGroup
import com.example.data.vin.DecodedVinResult
import com.example.data.vin.VinDecoderService
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface VinLookupUiState {
    data object Idle : VinLookupUiState
    data object Decoding : VinLookupUiState
    data class Decoded(val vehicle: DecodedVinResult) : VinLookupUiState
    data class Error(val message: String) : VinLookupUiState
}

class SaseViewModel(
    private val repository: SaseRepository,
    private val currentUserId: String
) : ViewModel() {

    // --- VIN Lookup State ---
    private val _vinInput = MutableStateFlow("")
    val vinInput: StateFlow<String> = _vinInput.asStateFlow()

    private val _vinLookupState = MutableStateFlow<VinLookupUiState>(VinLookupUiState.Idle)
    val vinLookupState: StateFlow<VinLookupUiState> = _vinLookupState.asStateFlow()

    // --- EPC Catalog State ---
    private val _selectedBrandGroup = MutableStateFlow(BrandGroup.VAG)
    val selectedBrandGroup: StateFlow<BrandGroup> = _selectedBrandGroup.asStateFlow()

    private val _selectedCategory = MutableStateFlow<PartCategory?>(null)
    val selectedCategory: StateFlow<PartCategory?> = _selectedCategory.asStateFlow()

    private val _epcSearchQuery = MutableStateFlow("")
    val epcSearchQuery: StateFlow<String> = _epcSearchQuery.asStateFlow()

    private val _highlightedCallout = MutableStateFlow<Int?>(null)
    val highlightedCallout: StateFlow<Int?> = _highlightedCallout.asStateFlow()

    // --- Active Quote Inspection ---
    private val _selectedQuoteId = MutableStateFlow<String?>(null)
    val selectedQuoteId: StateFlow<String?> = _selectedQuoteId.asStateFlow()

    // --- Feedback Banner / Snackbar ---
    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    // --- Firestore Real-Time Streams ---
    val vehiclesState: StateFlow<UiState<List<SavedVehicle>>> =
        repository.observeVehicles(currentUserId)
            .map<List<SavedVehicle>, UiState<List<SavedVehicle>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing vehicles", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Garaj verileri yüklenemedi."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val quotesState: StateFlow<UiState<List<CustomerQuote>>> =
        repository.observeQuotes(currentUserId)
            .map<List<CustomerQuote>, UiState<List<CustomerQuote>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing quotes", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Teklifler yüklenemedi."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedQuoteItemsState: StateFlow<UiState<List<QuoteLineItem>>> =
        _selectedQuoteId
            .flatMapLatest { quoteId ->
                if (quoteId.isNullOrBlank()) {
                    flowOf(UiState.Success(emptyList()))
                } else {
                    repository.observeQuoteItems(currentUserId, quoteId)
                        .map<List<QuoteLineItem>, UiState<List<QuoteLineItem>>> { UiState.Success(it) }
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            val rootError = firestoreError ?: error
                            Log.w(TAG, "Error observing quote items", rootError)
                            emit(UiState.Error(rootError.localizedMessage ?: "Teklif kalemleri yüklenemedi."))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    fun onVinInputChange(raw: String) {
        _vinInput.value = VinDecoderService.normalizeVin(raw)
        if (_vinLookupState.value is VinLookupUiState.Error) {
            _vinLookupState.value = VinLookupUiState.Idle
        }
    }

    fun decodeVin(vinOverride: String? = null) {
        val target = vinOverride?.let { VinDecoderService.normalizeVin(it) } ?: _vinInput.value
        _vinInput.value = target
        viewModelScope.launch {
            _vinLookupState.value = VinLookupUiState.Decoding
            val result = VinDecoderService.decode(target)
            result.fold(
                onSuccess = { decoded ->
                    _vinLookupState.value = VinLookupUiState.Decoded(decoded)
                    _selectedBrandGroup.value = decoded.brandGroup
                },
                onFailure = { error ->
                    _vinLookupState.value = VinLookupUiState.Error(
                        error.message ?: "Şase çözümlemesi başarısız oldu."
                    )
                }
            )
        }
    }

    fun loadSavedVehicleIntoCatalog(vehicle: SavedVehicle) {
        val decoded = DecodedVinResult(
            vin = vehicle.vin,
            wmi = vehicle.vin.take(3),
            vds = vehicle.vin.drop(3).take(6),
            vis = vehicle.vin.drop(9),
            make = vehicle.make,
            model = vehicle.model,
            modelYear = vehicle.modelYear,
            engineInfo = vehicle.engineInfo,
            fuelType = vehicle.fuelType,
            transmission = vehicle.transmission,
            bodyClass = vehicle.bodyClass,
            plantCountry = vehicle.plantCountry,
            manufacturerName = vehicle.make,
            brandGroup = VinDecoderService.resolveBrandGroup(vehicle.make),
            checkDigitValid = null,
            sourceLabel = "Garaj Kaydı"
        )
        _vinInput.value = vehicle.vin
        _vinLookupState.value = VinLookupUiState.Decoded(decoded)
        _selectedBrandGroup.value = decoded.brandGroup
    }

    fun saveCurrentVehicleToGarage(plateNumber: String?, notes: String?) {
        val decoded = (_vinLookupState.value as? VinLookupUiState.Decoded)?.vehicle ?: return
        viewModelScope.launch {
            repository.saveVehicle(decoded, plateNumber, notes).fold(
                onSuccess = { _actionMessage.value = "${decoded.make} ${decoded.model} garaja kaydedildi." },
                onFailure = { _actionMessage.value = it.localizedMessage ?: "Garaja kaydedilemedi." }
            )
        }
    }

    fun updateVehicleNotes(vehicleId: String, plateNumber: String, notes: String) {
        viewModelScope.launch {
            repository.updateVehicleNotes(vehicleId, plateNumber, notes).fold(
                onSuccess = { _actionMessage.value = "Araç bilgileri güncellendi." },
                onFailure = { _actionMessage.value = it.localizedMessage ?: "Güncelleme başarısız." }
            )
        }
    }

    fun deleteVehicle(vehicleId: String) {
        viewModelScope.launch {
            repository.deleteVehicle(vehicleId).fold(
                onSuccess = { _actionMessage.value = "Araç garajdan kaldırıldı." },
                onFailure = { _actionMessage.value = it.localizedMessage ?: "Silinemedi." }
            )
        }
    }

    fun selectBrandGroup(group: BrandGroup) {
        _selectedBrandGroup.value = group
        _highlightedCallout.value = null
    }

    fun selectCategory(category: PartCategory?) {
        _selectedCategory.value = category
        _highlightedCallout.value = null
    }

    fun onEpcSearchQueryChange(query: String) {
        _epcSearchQuery.value = query
    }

    fun selectCallout(calloutNumber: Int?) {
        _highlightedCallout.value = if (_highlightedCallout.value == calloutNumber) null else calloutNumber
    }

    fun getFilteredEpcParts(): List<EpcPart> {
        return EpcCatalogRepository.queryParts(
            brandGroup = _selectedBrandGroup.value,
            category = _selectedCategory.value,
            rawQuery = _epcSearchQuery.value
        )
    }

    fun selectQuote(quoteId: String?) {
        _selectedQuoteId.value = quoteId
    }

    fun createQuote(
        customerName: String,
        customerPhone: String?,
        vin: String,
        vehicleTitle: String,
        marginPercent: Long,
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.createQuote(customerName, customerPhone, vin, vehicleTitle, marginPercent).fold(
                onSuccess = { quoteId ->
                    _selectedQuoteId.value = quoteId
                    _actionMessage.value = "Yeni teklif oluşturuldu."
                    onCreated(quoteId)
                },
                onFailure = {
                    _actionMessage.value = it.localizedMessage ?: "Teklif oluşturulamadı."
                }
            )
        }
    }

    fun addPartToQuote(
        quoteId: String,
        oemCode: String,
        partName: String,
        brand: String,
        quantity: Long,
        unitPriceTry: Double
    ) {
        viewModelScope.launch {
            repository.addPartToQuote(quoteId, oemCode, partName, brand, quantity, unitPriceTry).fold(
                onSuccess = { _actionMessage.value = "$partName teklife eklendi." },
                onFailure = { _actionMessage.value = it.localizedMessage ?: "Parça eklenemedi." }
            )
        }
    }

    fun updateQuoteItemQuantity(quoteId: String, itemId: String, newQty: Long) {
        viewModelScope.launch {
            repository.updateQuoteItemQuantity(quoteId, itemId, newQty).onFailure {
                _actionMessage.value = it.localizedMessage ?: "Adet güncellenemedi."
            }
        }
    }

    fun removeQuoteItem(quoteId: String, itemId: String) {
        viewModelScope.launch {
            repository.removeQuoteItem(quoteId, itemId).onFailure {
                _actionMessage.value = it.localizedMessage ?: "Kalem silinemedi."
            }
        }
    }

    fun updateQuoteMeta(
        quoteId: String,
        customerName: String,
        customerPhone: String,
        marginPercent: Long,
        status: QuoteStatus
    ) {
        viewModelScope.launch {
            repository.updateQuoteMeta(quoteId, customerName, customerPhone, marginPercent, status).fold(
                onSuccess = { _actionMessage.value = "Teklif güncellendi (${status.labelTr})." },
                onFailure = { _actionMessage.value = it.localizedMessage ?: "Teklif güncellenemedi." }
            )
        }
    }

    fun deleteQuote(quoteId: String) {
        viewModelScope.launch {
            repository.deleteQuote(quoteId).fold(
                onSuccess = {
                    if (_selectedQuoteId.value == quoteId) {
                        _selectedQuoteId.value = null
                    }
                    _actionMessage.value = "Teklif silindi."
                },
                onFailure = { _actionMessage.value = it.localizedMessage ?: "Teklif silinemedi." }
            )
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun showMessage(msg: String) {
        _actionMessage.value = msg
    }

    private companion object {
        const val TAG = "SaseViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
