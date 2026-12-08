package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DirectionsCar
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.data.vin.DecodedVinResult
import com.example.data.vin.VinDecoderService
import com.example.ui.theme.AmberWorkshop
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.VinMonoTextStyle
import com.example.ui.viewmodel.VinLookupUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VinLookupScreen(
    vinInput: String,
    lookupState: VinLookupUiState,
    onVinInputChange: (String) -> Unit,
    onDecodeClick: () -> Unit,
    onQuickSampleClick: (String) -> Unit,
    onSaveToGarage: (plate: String?, notes: String?) -> Unit,
    onOpenEpcCatalog: () -> Unit,
    onCreateQuoteForVin: (customerName: String, phone: String?, vin: String, vehicleTitle: String, margin: Long) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    var showSaveDialog by remember { mutableStateOf(false) }
    var showQuoteDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // VIN Input Card
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "17 Haneli Şase (VIN) Sorgula",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "ISO 3779 standartlı anlık araç ve motor tanıma",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = if (vinInput.length == 17) {
                                EmeraldSuccess.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "${vinInput.length}/17",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (vinInput.length == 17) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = vinInput,
                        onValueChange = onVinInputChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vin_input_field"),
                        textStyle = VinMonoTextStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                        placeholder = {
                            Text(
                                text = "Örn: WVWZZZ1KZAW123456",
                                style = VinMonoTextStyle.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                )
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Search
                        ),
                        keyboardActions = KeyboardActions(onSearch = { onDecodeClick() }),
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (vinInput.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onVinInputChange("") },
                                        modifier = Modifier.testTag("vin_clear_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Clear,
                                            contentDescription = "Şase numarasını temizle"
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        val pasted = clipboardManager.getText()?.text
                                        if (!pasted.isNullOrBlank()) {
                                            onVinInputChange(pasted)
                                        }
                                    },
                                    modifier = Modifier.testTag("vin_paste_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentPaste,
                                        contentDescription = "Panodan şase yapıştır"
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp)
                    )

                    // Live VIN Anatomy Bar (WMI / VDS / VIS)
                    VinAnatomyStrip(vin = vinInput)

                    Button(
                        onClick = onDecodeClick,
                        enabled = vinInput.isNotBlank() && lookupState !is VinLookupUiState.Decoding,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("decode_vin_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (lookupState is VinLookupUiState.Decoding) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Şase Çözümleniyor...")
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Şaseyi Çözümle", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Quick Sample VINs
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Hızlı Test Şaseleri (Tek Dokunuş)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VinDecoderService.quickSamples.forEachIndexed { idx, sample ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    1.dp,
                                    if (vinInput == sample.vin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onQuickSampleClick(sample.vin) }
                                .testTag("quick_vin_sample_$idx")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text(
                                    text = sample.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = sample.subtitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Result Area
            AnimatedVisibility(visible = lookupState is VinLookupUiState.Error) {
                val err = (lookupState as? VinLookupUiState.Error)?.message ?: ""
                Surface(
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = "Hata",
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (lookupState is VinLookupUiState.Decoded) {
                DecodedVehicleCard(
                    vehicle = lookupState.vehicle,
                    onSaveToGarageClick = { showSaveDialog = true },
                    onOpenEpcClick = onOpenEpcCatalog,
                    onCreateQuoteClick = { showQuoteDialog = true }
                )
            } else if (lookupState is VinLookupUiState.Idle) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DirectionsCar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "Araç Kimliği Bekleniyor",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Ruhsatınızdaki 17 haneli şase numarasını girin veya yukarıdaki örnek araçlardan birine dokunun.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showSaveDialog && lookupState is VinLookupUiState.Decoded) {
        SaveVehicleDialog(
            vehicle = lookupState.vehicle,
            onDismiss = { showSaveDialog = false },
            onSave = { plate, notes ->
                showSaveDialog = false
                onSaveToGarage(plate, notes)
            }
        )
    }

    if (showQuoteDialog && lookupState is VinLookupUiState.Decoded) {
        val v = lookupState.vehicle
        CreateQuoteDialog(
            defaultVin = v.vin,
            defaultVehicleTitle = "${v.modelYear} ${v.make} ${v.model}".trim(),
            onDismiss = { showQuoteDialog = false },
            onCreate = { customerName, phone, margin ->
                showQuoteDialog = false
                onCreateQuoteForVin(
                    customerName,
                    phone,
                    v.vin,
                    "${v.modelYear} ${v.make} ${v.model}".trim(),
                    margin
                )
            }
        )
    }
}

@Composable
private fun VinAnatomyStrip(vin: String) {
    val wmi = vin.take(3).padEnd(3, '_')
    val vds = vin.drop(3).take(6).padEnd(6, '_')
    val vis = vin.drop(9).take(8).padEnd(8, '_')

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AnatomyPill(
            label = "WMI (1-3)",
            value = wmi,
            accent = CyanElectric,
            modifier = Modifier.weight(0.9f)
        )
        AnatomyPill(
            label = "VDS (4-9)",
            value = vds,
            accent = AmberWorkshop,
            modifier = Modifier.weight(1.25f)
        )
        AnatomyPill(
            label = "VIS (10-17)",
            value = vis,
            accent = EmeraldSuccess,
            modifier = Modifier.weight(1.45f)
        )
    }
}

@Composable
private fun AnatomyPill(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.1f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = accent
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DecodedVehicleCard(
    vehicle: DecodedVinResult,
    onSaveToGarageClick: () -> Unit,
    onOpenEpcClick: () -> Unit,
    onCreateQuoteClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = vehicle.sourceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${vehicle.modelYear} ${vehicle.make} ${vehicle.model}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = vehicle.vin,
                        style = VinMonoTextStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (vehicle.checkDigitValid == true) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Geçerli kontrol hanesi",
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpecBadge("Motor", vehicle.engineInfo)
                SpecBadge("Yakıt", vehicle.fuelType)
                SpecBadge("Şanzıman", vehicle.transmission)
                SpecBadge("Kasa", vehicle.bodyClass)
                SpecBadge("Üretim", vehicle.plantCountry)
                SpecBadge("Parça Grubu", vehicle.brandGroup.displayName)
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onOpenEpcClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_epc_from_vin_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("OEM Parça Kataloğunu & Şemaları Aç")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onSaveToGarageClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_vehicle_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Garaja Kaydet")
                    }

                    OutlinedButton(
                        onClick = onCreateQuoteClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("start_quote_from_vin_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Teklif Başlat")
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecBadge(label: String, value: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SaveVehicleDialog(
    vehicle: DecodedVinResult,
    onDismiss: () -> Unit,
    onSave: (plate: String?, notes: String?) -> Unit
) {
    var plate by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Aracı Garaja Kaydet") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${vehicle.modelYear} ${vehicle.make} ${vehicle.model}",
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedTextField(
                    value = plate,
                    onValueChange = { if (it.length <= 16) plate = it.uppercase() },
                    label = { Text("Plaka (İsteğe Bağlı)") },
                    placeholder = { Text("34 ABC 123") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_vehicle_plate_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 300) notes = it },
                    label = { Text("Servis / Parça Notu") },
                    placeholder = { Text("Örn: 120.000 km ağır bakım") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_vehicle_notes_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(plate, notes) },
                modifier = Modifier.testTag("confirm_save_vehicle_button")
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}

@Composable
fun CreateQuoteDialog(
    defaultVin: String,
    defaultVehicleTitle: String,
    onDismiss: () -> Unit,
    onCreate: (customerName: String, phone: String?, marginPercent: Long) -> Unit
) {
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var marginText by remember { mutableStateOf("20") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Müşteri Teklifi") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "$defaultVehicleTitle ($defaultVin)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { if (it.length <= 80) customerName = it },
                    label = { Text("Müşteri / Servis Adı *") },
                    placeholder = { Text("Örn: Yıldız Oto Servis") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quote_customer_name_input")
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { if (it.length <= 30) customerPhone = it },
                    label = { Text("Telefon (İsteğe Bağlı)") },
                    placeholder = { Text("0532 000 00 00") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quote_customer_phone_input")
                )
                OutlinedTextField(
                    value = marginText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(3)
                        marginText = digits
                    },
                    label = { Text("Kâr Marjı (%)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quote_margin_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val margin = (marginText.toLongOrNull() ?: 20L).coerceIn(0L, 200L)
                    onCreate(customerName, customerPhone.takeIf { it.isNotBlank() }, margin)
                },
                enabled = customerName.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_create_quote_button")
            ) {
                Text("Teklif Oluştur")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}
