package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.epc.EpcCatalogRepository
import com.example.data.epc.EpcPart
import com.example.data.epc.PartCategory
import com.example.data.model.CustomerQuote
import com.example.data.model.QuoteStatus
import com.example.data.vin.BrandGroup
import com.example.data.vin.DecodedVinResult
import com.example.ui.theme.AmberWorkshop
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.OemCodeTextStyle
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun EpcCatalogScreen(
    activeVehicle: DecodedVinResult?,
    selectedBrandGroup: BrandGroup,
    selectedCategory: PartCategory?,
    searchQuery: String,
    highlightedCallout: Int?,
    quotes: List<CustomerQuote>,
    onSelectBrandGroup: (BrandGroup) -> Unit,
    onSelectCategory: (PartCategory?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectCallout: (Int?) -> Unit,
    onCopyOemCode: (String) -> Unit,
    onAddPartToQuote: (quoteId: String, oemCode: String, partName: String, brand: String, qty: Long, price: Double) -> Unit,
    onCreateQuoteWithPart: (customerName: String, vin: String, vehicleTitle: String, oemCode: String, partName: String, brand: String, qty: Long, price: Double) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val allParts = remember(selectedBrandGroup, selectedCategory, searchQuery) {
        EpcCatalogRepository.queryParts(selectedBrandGroup, selectedCategory, searchQuery)
    }
    val displayedParts = remember(allParts, highlightedCallout) {
        if (highlightedCallout == null) {
            allParts
        } else {
            val matching = allParts.filter { it.calloutNumber == highlightedCallout }
            val rest = allParts.filter { it.calloutNumber != highlightedCallout }
            matching + rest
        }
    }
    val synonymHint = remember(searchQuery) {
        EpcCatalogRepository.getMatchedSynonymHint(searchQuery)
    }

    var partToAdd by remember { mutableStateOf<EpcPart?>(null) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                horizontal = 16.dp,
                vertical = 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Active Vehicle Banner
            if (activeVehicle != null) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DirectionsCar,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${activeVehicle.modelYear} ${activeVehicle.make} ${activeVehicle.model}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Şase: ${activeVehicle.vin} • ${activeVehicle.engineInfo}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Brand Group Selector
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BrandGroup.entries.forEach { group ->
                        FilterChip(
                            selected = selectedBrandGroup == group,
                            onClick = { onSelectBrandGroup(group) },
                            label = { Text(group.displayName) },
                            modifier = Modifier.testTag("brand_chip_${group.name.lowercase()}")
                        )
                    }
                }
            }

            // "Tamirci Dili" Search Field
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("epc_search_input"),
                        placeholder = {
                            Text("Tamirci dili veya OEM ara (örn: kuyruk farı, balata, yağ süzgeci)")
                        },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Aramayı temizle")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )

                    if (synonymHint != null) {
                        Surface(
                            color = AmberWorkshop.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = synonymHint,
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberWorkshop,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Category Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("Tümü") }
                    )
                    PartCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = {
                                onSelectCategory(if (selectedCategory == cat) null else cat)
                            },
                            label = { Text(cat.titleTr) }
                        )
                    }
                }
            }

            // Interactive Exploded EPC Diagram
            item {
                ExplodedEpcDiagramCard(
                    parts = allParts,
                    highlightedCallout = highlightedCallout,
                    onCalloutClick = onSelectCallout
                )
            }

            // Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "OEM & Muadil Parçalar (${displayedParts.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (highlightedCallout != null) {
                        TextButton(onClick = { onSelectCallout(null) }) {
                            Text("Şema Filtresini Kaldır (#$highlightedCallout)")
                        }
                    }
                }
            }

            if (displayedParts.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Eşleşen parça bulunamadı",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Arama kelimesini sadeleştirin veya başka bir kategori seçin.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(displayedParts, key = { "${it.brandGroup.name}_${it.oemCode}" }) { part ->
                    EpcPartCard(
                        part = part,
                        isHighlighted = highlightedCallout == part.calloutNumber,
                        onCopyClick = { code ->
                            clipboardManager.setText(AnnotatedString(code))
                            onCopyOemCode(code)
                        },
                        onAddToQuoteClick = { partToAdd = part }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (partToAdd != null) {
        val targetPart = partToAdd!!
        AddPartToQuoteDialog(
            part = targetPart,
            activeVehicle = activeVehicle,
            quotes = quotes.filter { it.statusEnum != QuoteStatus.APPROVED },
            onDismiss = { partToAdd = null },
            onAddToExistingQuote = { quoteId, brand, code, qty, price ->
                partToAdd = null
                onAddPartToQuote(quoteId, code, targetPart.nameTr, brand, qty, price)
            },
            onCreateNewQuoteAndAdd = { customerName, brand, code, qty, price ->
                partToAdd = null
                val vin = activeVehicle?.vin ?: "WVWZZZ1KZAW123456"
                val title = if (activeVehicle != null) {
                    "${activeVehicle.modelYear} ${activeVehicle.make} ${activeVehicle.model}"
                } else {
                    selectedBrandGroup.displayName
                }
                onCreateQuoteWithPart(customerName, vin, title, code, targetPart.nameTr, brand, qty, price)
            }
        )
    }
}

@Composable
private fun ExplodedEpcDiagramCard(
    parts: List<EpcPart>,
    highlightedCallout: Int?,
    onCalloutClick: (Int?) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Patlatılmış EPC Parça Şeması",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Numaraya dokun",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanElectric
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_epc_engine_bay),
                    contentDescription = "Patlatılmış motor ve fren EPC şeması",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                val widthPx = constraints.maxWidth.toFloat()
                val heightPx = constraints.maxHeight.toFloat()
                val distinctCallouts = parts.distinctBy { it.calloutNumber }

                distinctCallouts.forEach { part ->
                    val isSelected = highlightedCallout == part.calloutNumber
                    val badgeColor = if (isSelected) AmberWorkshop else CyanElectric
                    val xOffset = (part.diagramXFraction * widthPx).roundToInt() - 42
                    val yOffset = (part.diagramYFraction * heightPx).roundToInt() - 42

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(xOffset.coerceAtLeast(0), yOffset.coerceAtLeast(0)) }
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(badgeColor)
                            .border(2.dp, Color.White, CircleShape)
                            .clickable { onCalloutClick(part.calloutNumber) }
                            .testTag("diagram_callout_${part.calloutNumber}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${part.calloutNumber}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF0B1220),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EpcPartCard(
    part: EpcPart,
    isHighlighted: Boolean,
    onCopyClick: (String) -> Unit,
    onAddToQuoteClick: () -> Unit
) {
    val borderColor = if (isHighlighted) AmberWorkshop else MaterialTheme.colorScheme.outlineVariant

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = if (isHighlighted) 5.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(if (isHighlighted) 2.dp else 1.dp, borderColor, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = if (isHighlighted) AmberWorkshop else MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${part.calloutNumber}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF0B1220),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = part.nameTr,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = part.category.titleTr,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = formatTry(part.oemPriceTry),
                    style = MaterialTheme.typography.titleMedium,
                    color = EmeraldSuccess,
                    fontWeight = FontWeight.Bold
                )
            }

            // OEM Code Pill + Copy
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onCopyClick(part.oemCode) }
                        .testTag("copy_oem_${part.oemCode}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "OEM: ${part.oemCode}",
                            style = OemCodeTextStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "OEM kodunu kopyala",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                if (part.supersededCode != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "Güncel: ${part.supersededCode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Text(
                text = part.compatibilityNote,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Aftermarket Cross-References (Muadil Kodlar)
            if (part.alternatives.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Muadil / OE Karşılıklar:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        part.alternatives.forEach { alt ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onCopyClick(alt.code) }
                            ) {
                                Text(
                                    text = "${alt.brand} ${alt.code} • ${formatTry(alt.priceTry)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onAddToQuoteClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("add_part_to_quote_${part.oemCode}"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Teklife Ekle")
            }
        }
    }
}

@Composable
private fun AddPartToQuoteDialog(
    part: EpcPart,
    activeVehicle: DecodedVinResult?,
    quotes: List<CustomerQuote>,
    onDismiss: () -> Unit,
    onAddToExistingQuote: (quoteId: String, brand: String, code: String, qty: Long, price: Double) -> Unit,
    onCreateNewQuoteAndAdd: (customerName: String, brand: String, code: String, qty: Long, price: Double) -> Unit
) {
    // Options: OEM or one of the alternatives
    val brandOptions = remember(part) {
        buildList {
            add(Triple("Orijinal OEM", part.oemCode, part.oemPriceTry))
            part.alternatives.forEach { add(Triple(it.brand, it.code, it.priceTry)) }
        }
    }
    var selectedBrandIdx by remember { mutableIntStateOf(0) }
    var quantity by remember { mutableIntStateOf(1) }
    var selectedQuoteId by remember { mutableStateOf(quotes.firstOrNull()?.id) }
    var newCustomerName by remember { mutableStateOf("") }
    var createNewMode by remember { mutableStateOf(quotes.isEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Teklife Parça Ekle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(part.nameTr, style = MaterialTheme.typography.titleMedium)

                Text("Marka / Seçenek:", style = MaterialTheme.typography.labelMedium)
                brandOptions.forEachIndexed { idx, (brand, code, price) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedBrandIdx = idx }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedBrandIdx == idx,
                            onClick = { selectedBrandIdx = idx }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("$brand ($code)", style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(formatTry(price), style = MaterialTheme.typography.labelLarge)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Adet:", style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = { if (quantity > 1) quantity-- }) { Text("-") }
                    Text("$quantity", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { if (quantity < 50) quantity++ }) { Text("+") }
                }

                if (quotes.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !createNewMode,
                            onClick = { createNewMode = false },
                            label = { Text("Mevcut Teklif") }
                        )
                        FilterChip(
                            selected = createNewMode,
                            onClick = { createNewMode = true },
                            label = { Text("Yeni Teklif") }
                        )
                    }
                }

                if (!createNewMode && quotes.isNotEmpty()) {
                    quotes.take(3).forEach { q ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedQuoteId = q.id }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedQuoteId == q.id,
                                onClick = { selectedQuoteId = q.id }
                            )
                            Column {
                                Text(q.customerName, style = MaterialTheme.typography.bodyMedium)
                                Text(q.vehicleTitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = newCustomerName,
                        onValueChange = { if (it.length <= 80) newCustomerName = it },
                        label = { Text("Yeni Müşteri Adı *") },
                        placeholder = { Text(activeVehicle?.make ?: "Örn: Ahmet Usta") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            val (brand, code, price) = brandOptions[selectedBrandIdx]
            Button(
                onClick = {
                    if (!createNewMode && selectedQuoteId != null) {
                        onAddToExistingQuote(selectedQuoteId!!, brand, code, quantity.toLong(), price)
                    } else if (newCustomerName.trim().isNotEmpty()) {
                        onCreateNewQuoteAndAdd(newCustomerName.trim(), brand, code, quantity.toLong(), price)
                    }
                },
                enabled = (!createNewMode && selectedQuoteId != null) || newCustomerName.trim().isNotEmpty()
            ) {
                Text("Ekle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}

fun formatTry(amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale("tr", "TR")).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }
    return "₺${formatter.format(amount)}"
}
