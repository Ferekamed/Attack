package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.SavedVehicle
import com.example.ui.theme.VinMonoTextStyle
import com.example.ui.viewmodel.UiState

@Composable
fun GarageScreen(
    vehiclesState: UiState<List<SavedVehicle>>,
    onGoToVinLookup: () -> Unit,
    onOpenCatalogForVehicle: (SavedVehicle) -> Unit,
    onUpdateVehicleNotes: (vehicleId: String, plate: String, notes: String) -> Unit,
    onDeleteVehicle: (vehicleId: String) -> Unit,
    onCreateQuoteForVehicle: (customerName: String, phone: String?, vin: String, title: String, margin: Long) -> Unit
) {
    var editingVehicle by remember { mutableStateOf<SavedVehicle?>(null) }
    var quoteTargetVehicle by remember { mutableStateOf<SavedVehicle?>(null) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        when (vehiclesState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            is UiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = vehiclesState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            is UiState.Success -> {
                val vehicles = vehiclesState.data
                if (vehicles.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 520.dp)
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DirectionsCar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Garajınız Henüz Boş",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Sorguladığınız araçları plaka ve servis notlarıyla buraya kaydederek parça kataloglarına tek tıkla dönebilirsiniz.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onGoToVinLookup,
                            modifier = Modifier.testTag("empty_garage_lookup_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Şase Sorgula")
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                text = "Kayıtlı Araçlar (${vehicles.size})",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        items(vehicles, key = { it.id }) { vehicle ->
                            SavedVehicleCard(
                                vehicle = vehicle,
                                onOpenCatalogClick = { onOpenCatalogForVehicle(vehicle) },
                                onEditClick = { editingVehicle = vehicle },
                                onCreateQuoteClick = { quoteTargetVehicle = vehicle },
                                onDeleteClick = { onDeleteVehicle(vehicle.id) }
                            )
                        }
                        item { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }

    if (editingVehicle != null) {
        val target = editingVehicle!!
        EditVehicleNotesDialog(
            vehicle = target,
            onDismiss = { editingVehicle = null },
            onSave = { plate, notes ->
                editingVehicle = null
                onUpdateVehicleNotes(target.id, plate, notes)
            }
        )
    }

    if (quoteTargetVehicle != null) {
        val target = quoteTargetVehicle!!
        CreateQuoteDialog(
            defaultVin = target.vin,
            defaultVehicleTitle = target.displayTitle,
            onDismiss = { quoteTargetVehicle = null },
            onCreate = { customerName, phone, margin ->
                quoteTargetVehicle = null
                onCreateQuoteForVehicle(customerName, phone, target.vin, target.displayTitle, margin)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedVehicleCard(
    vehicle: SavedVehicle,
    onOpenCatalogClick: () -> Unit,
    onEditClick: () -> Unit,
    onCreateQuoteClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .testTag("garage_vehicle_card_${vehicle.vin}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (!vehicle.plateNumber.isNullOrBlank()) {
                        TurkishPlateBadge(plate = vehicle.plateNumber)
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Text(
                        text = vehicle.displayTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = vehicle.vin,
                        style = VinMonoTextStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row {
                    IconButton(onClick = onEditClick) {
                        Icon(Icons.Filled.Edit, contentDescription = "Plaka ve notu düzenle")
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = "Aracı garajdan sil",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (vehicle.engineInfo.isNotBlank()) InfoTag(vehicle.engineInfo)
                if (vehicle.fuelType.isNotBlank()) InfoTag(vehicle.fuelType)
                if (vehicle.transmission.isNotBlank()) InfoTag(vehicle.transmission)
                if (vehicle.plantCountry.isNotBlank()) InfoTag(vehicle.plantCountry)
            }

            if (!vehicle.notes.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Not: ${vehicle.notes}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenCatalogClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Katalog")
                }

                OutlinedButton(
                    onClick = onCreateQuoteClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Teklif Oluştur")
                }
            }
        }
    }
}

@Composable
private fun TurkishPlateBadge(plate: String) {
    Row(
        modifier = Modifier
            .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
            .background(Color.White, RoundedCornerShape(6.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .background(Color(0xFF1D4ED8), RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp))
                .padding(horizontal = 6.dp, vertical = 3.dp)
        ) {
            Text(
                text = "TR",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = plate,
            style = MaterialTheme.typography.labelLarge,
            color = Color(0xFF0F172A),
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun InfoTag(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun EditVehicleNotesDialog(
    vehicle: SavedVehicle,
    onDismiss: () -> Unit,
    onSave: (plate: String, notes: String) -> Unit
) {
    var plate by remember { mutableStateOf(vehicle.plateNumber ?: "") }
    var notes by remember { mutableStateOf(vehicle.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Araç Bilgilerini Düzenle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(vehicle.displayTitle, style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = plate,
                    onValueChange = { if (it.length <= 16) plate = it.uppercase() },
                    label = { Text("Plaka") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 300) notes = it },
                    label = { Text("Servis / Parça Notu") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(plate, notes) }) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}
