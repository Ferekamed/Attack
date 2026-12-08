package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomerQuote
import com.example.data.model.QuoteLineItem
import com.example.data.model.QuoteStatus
import com.example.ui.theme.AmberWorkshop
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.OemCodeTextStyle
import com.example.ui.viewmodel.UiState
import kotlin.math.roundToLong

@Composable
fun QuotesScreen(
    quotesState: UiState<List<CustomerQuote>>,
    selectedQuoteId: String?,
    selectedQuoteItemsState: UiState<List<QuoteLineItem>>,
    defaultVinForNewQuote: String,
    defaultVehicleTitleForNewQuote: String,
    onSelectQuote: (String?) -> Unit,
    onCreateQuote: (customerName: String, phone: String?, vin: String, vehicleTitle: String, marginPercent: Long) -> Unit,
    onAddCustomPart: (quoteId: String, oemCode: String, partName: String, brand: String, qty: Long, unitPrice: Double) -> Unit,
    onUpdateItemQty: (quoteId: String, itemId: String, newQty: Long) -> Unit,
    onRemoveItem: (quoteId: String, itemId: String) -> Unit,
    onUpdateQuoteMeta: (quoteId: String, customerName: String, phone: String, marginPercent: Long, status: QuoteStatus) -> Unit,
    onDeleteQuote: (quoteId: String) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    val selectedQuote = remember(quotesState, selectedQuoteId) {
        if (selectedQuoteId == null || quotesState !is UiState.Success) null
        else quotesState.data.firstOrNull { it.id == selectedQuoteId }
    }

    if (selectedQuote != null) {
        BackHandler {
            onSelectQuote(null)
        }
        QuoteDetailView(
            quote = selectedQuote,
            itemsState = selectedQuoteItemsState,
            onBack = { onSelectQuote(null) },
            onAddCustomPart = { code, name, brand, qty, price ->
                onAddCustomPart(selectedQuote.id, code, name, brand, qty, price)
            },
            onUpdateItemQty = { itemId, newQty ->
                onUpdateItemQty(selectedQuote.id, itemId, newQty)
            },
            onRemoveItem = { itemId ->
                onRemoveItem(selectedQuote.id, itemId)
            },
            onUpdateQuoteMeta = { name, phone, margin, status ->
                onUpdateQuoteMeta(selectedQuote.id, name, phone, margin, status)
            },
            onDeleteQuote = {
                onDeleteQuote(selectedQuote.id)
            }
        )
        return
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        when (quotesState) {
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
                        text = quotesState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            is UiState.Success -> {
                val quotes = quotesState.data
                if (quotes.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 520.dp)
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Henüz Müşteri Teklifi Yok",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "OEM parça kataloğundan veya buradan yeni bir teklif başlatarak kâr marjlı fiyatlandırma oluşturun.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier.testTag("empty_create_quote_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Yeni Teklif Oluştur")
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = 88.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                text = "Müşteri Teklifleri (${quotes.size})",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        items(quotes, key = { it.id }) { quote ->
                            QuoteSummaryCard(
                                quote = quote,
                                onClick = { onSelectQuote(quote.id) },
                                onDeleteClick = { onDeleteQuote(quote.id) }
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("fab_new_quote"),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Yeni teklif oluştur")
        }
    }

    if (showCreateDialog) {
        CreateQuoteDialog(
            defaultVin = defaultVinForNewQuote,
            defaultVehicleTitle = defaultVehicleTitleForNewQuote,
            onDismiss = { showCreateDialog = false },
            onCreate = { customerName, phone, margin ->
                showCreateDialog = false
                onCreateQuote(
                    customerName,
                    phone,
                    defaultVinForNewQuote,
                    defaultVehicleTitleForNewQuote,
                    margin
                )
            }
        )
    }
}

@Composable
private fun QuoteSummaryCard(
    quote: CustomerQuote,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val status = quote.statusEnum
    val statusColor = when (status) {
        QuoteStatus.DRAFT -> CyanElectric
        QuoteStatus.SENT -> AmberWorkshop
        QuoteStatus.APPROVED -> EmeraldSuccess
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("quote_card_${quote.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = quote.customerName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${quote.vehicleTitle} • ${quote.vin}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = statusColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = status.labelTr,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${quote.itemCount} parça kalemi • +%${quote.marginPercent} kâr",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatTry(quote.totalWithMarginTry),
                        style = MaterialTheme.typography.titleLarge,
                        color = EmeraldSuccess,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "Teklifi sil",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun QuoteDetailView(
    quote: CustomerQuote,
    itemsState: UiState<List<QuoteLineItem>>,
    onBack: () -> Unit,
    onAddCustomPart: (oemCode: String, partName: String, brand: String, qty: Long, unitPrice: Double) -> Unit,
    onUpdateItemQty: (itemId: String, newQty: Long) -> Unit,
    onRemoveItem: (itemId: String) -> Unit,
    onUpdateQuoteMeta: (customerName: String, phone: String, marginPercent: Long, status: QuoteStatus) -> Unit,
    onDeleteQuote: () -> Unit
) {
    val context = LocalContext.current
    val isLocked = quote.statusEnum == QuoteStatus.APPROVED
    var sliderMargin by remember(quote.id, quote.marginPercent) {
        mutableFloatStateOf(quote.marginPercent.toFloat())
    }
    var showAddPartDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("quote_detail_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                        }
                        Column {
                            Text(
                                text = quote.customerName,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "${quote.vehicleTitle} • ${quote.vin}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDeleteQuote) {
                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = "Teklifi sil",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (isLocked) {
                item {
                    Surface(
                        color = EmeraldSuccess.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = EmeraldSuccess)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Bu teklif müşteri tarafından onaylandı ve kilitlendi.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmeraldSuccess
                            )
                        }
                    }
                }
            }

            // Status & Margin Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Teklif Durumu", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuoteStatus.entries.forEach { st ->
                                FilterChip(
                                    selected = quote.statusEnum == st,
                                    enabled = !isLocked,
                                    onClick = {
                                        onUpdateQuoteMeta(
                                            quote.customerName,
                                            quote.customerPhone ?: "",
                                            sliderMargin.roundToLong(),
                                            st
                                        )
                                    },
                                    label = { Text(st.labelTr) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Kâr Marjı", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "%${sliderMargin.roundToLong()}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Slider(
                            value = sliderMargin,
                            onValueChange = { sliderMargin = it },
                            onValueChangeFinished = {
                                if (!isLocked) {
                                    onUpdateQuoteMeta(
                                        quote.customerName,
                                        quote.customerPhone ?: "",
                                        sliderMargin.roundToLong(),
                                        quote.statusEnum
                                    )
                                }
                            },
                            enabled = !isLocked,
                            valueRange = 0f..100f
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Net Parça Maliyeti", style = MaterialTheme.typography.bodyMedium)
                            Text(formatTry(quote.totalNetTry), style = MaterialTheme.typography.titleMedium)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Müşteri Teklif Toplamı", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = formatTry(quote.totalWithMarginTry),
                                style = MaterialTheme.typography.headlineMedium,
                                color = EmeraldSuccess,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Line Items Header + Add Custom Part
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Parça Kalemleri", style = MaterialTheme.typography.titleMedium)
                    if (!isLocked) {
                        TextButton(
                            onClick = { showAddPartDialog = true },
                            modifier = Modifier.testTag("add_custom_part_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Özel Parça Ekle")
                        }
                    }
                }
            }

            when (itemsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        Text(itemsState.message, color = MaterialTheme.colorScheme.error)
                    }
                }

                is UiState.Success -> {
                    val items = itemsState.data
                    if (items.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                            ) {
                                Text(
                                    text = "Henüz parça eklenmedi. Parça Kataloğu sekmesinden veya 'Özel Parça Ekle' butonundan parça ekleyebilirsiniz.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(items, key = { it.id }) { item ->
                            QuoteLineItemCard(
                                item = item,
                                isLocked = isLocked,
                                onDecrement = {
                                    if (item.quantity > 1L) onUpdateItemQty(item.id, item.quantity - 1L)
                                },
                                onIncrement = {
                                    if (item.quantity < 100L) onUpdateItemQty(item.id, item.quantity + 1L)
                                },
                                onDelete = { onRemoveItem(item.id) }
                            )
                        }

                        // Share Quote Button
                        item {
                            OutlinedButton(
                                onClick = {
                                    val shareText = buildQuoteShareText(quote, items)
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Şase TR Parça Teklifi - ${quote.vehicleTitle}")
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Teklifi Paylaş"))
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("share_quote_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Teklifi WhatsApp / Mesaj ile Paylaş")
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showAddPartDialog) {
        AddCustomPartDialog(
            onDismiss = { showAddPartDialog = false },
            onAdd = { code, name, brand, qty, price ->
                showAddPartDialog = false
                onAddCustomPart(code, name, brand, qty, price)
            }
        )
    }
}

@Composable
private fun QuoteLineItemCard(
    item: QuoteLineItem,
    isLocked: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.partName, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${item.brand} • ${item.oemCode}",
                    style = OemCodeTextStyle,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Birim: ${formatTry(item.unitPriceTry)} • Ara Toplam: ${formatTry(item.unitPriceTry * item.quantity)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!isLocked) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDecrement) { Text("-") }
                    Text("${item.quantity}", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = onIncrement) { Text("+") }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = "Kalemi sil",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            } else {
                Text(
                    text = "x${item.quantity}",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun AddCustomPartDialog(
    onDismiss: () -> Unit,
    onAdd: (oemCode: String, partName: String, brand: String, qty: Long, price: Double) -> Unit
) {
    var oemCode by remember { mutableStateOf("") }
    var partName by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("Orijinal") }
    var qtyText by remember { mutableStateOf("1") }
    var priceText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Teklife Özel Parça Ekle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = partName,
                    onValueChange = { if (it.length <= 120) partName = it },
                    label = { Text("Parça Adı *") },
                    placeholder = { Text("Örn: Arka Amortisör") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = oemCode,
                    onValueChange = { if (it.length <= 40) oemCode = it.uppercase() },
                    label = { Text("OEM / Parça Kodu *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = brand,
                    onValueChange = { if (it.length <= 60) brand = it },
                    label = { Text("Marka") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Adet") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { c -> c.isDigit() || c == '.' }.take(9) },
                        label = { Text("Birim Fiyat (₺) *") },
                        singleLine = true,
                        modifier = Modifier.weight(1.5f)
                    )
                }
            }
        },
        confirmButton = {
            val price = priceText.toDoubleOrNull()
            val qty = (qtyText.toLongOrNull() ?: 1L).coerceIn(1L, 100L)
            Button(
                onClick = {
                    onAdd(oemCode.trim(), partName.trim(), brand.trim().ifBlank { "Orijinal" }, qty, price ?: 0.0)
                },
                enabled = partName.isNotBlank() && oemCode.isNotBlank() && price != null && price >= 0.0
            ) {
                Text("Ekle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}

private fun buildQuoteShareText(quote: CustomerQuote, items: List<QuoteLineItem>): String {
    val lines = buildString {
        appendLine("*ŞASE TR - PARÇA TEKLİFİ*")
        appendLine("Müşteri: ${quote.customerName}")
        appendLine("Araç: ${quote.vehicleTitle}")
        appendLine("Şase (VIN): ${quote.vin}")
        appendLine("Durum: ${quote.statusEnum.labelTr}")
        appendLine("----------------------------")
        items.forEachIndexed { index, item ->
            val lineTotal = item.unitPriceTry * item.quantity * (1.0 + quote.marginPercent / 100.0)
            appendLine("${index + 1}. ${item.partName}")
            appendLine("   Marka/Kod: ${item.brand} (${item.oemCode}) x${item.quantity} -> ${formatTry(lineTotal)}")
        }
        appendLine("----------------------------")
        appendLine("TOPLAM TEKLİF: ${formatTry(quote.totalWithMarginTry)}")
    }
    return lines
}
