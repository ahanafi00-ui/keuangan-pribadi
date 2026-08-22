package com.ali.keuangan.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ali.keuangan.data.AssetType
import com.ali.keuangan.data.Investment
import com.ali.keuangan.ui.components.assetTypeLabel
import com.ali.keuangan.ui.components.investmentIconFor
import com.ali.keuangan.ui.components.quantityUnitFor
import com.ali.keuangan.ui.components.symbolHintFor
import com.ali.keuangan.ui.theme.GradientEnd
import com.ali.keuangan.ui.theme.GradientStart
import com.ali.keuangan.ui.theme.GreenIncome
import com.ali.keuangan.ui.theme.GreenIncomeContainer
import com.ali.keuangan.ui.theme.RedExpense
import com.ali.keuangan.util.Formatters
import com.ali.keuangan.viewmodel.KeuanganViewModel
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvestasiScreen(viewModel: KeuanganViewModel) {
    val items by viewModel.investments.collectAsState()
    val refreshingIds by viewModel.refreshingInvestmentIds.collectAsState()
    val error by viewModel.investmentError.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<Investment?>(null) }
    var pendingDelete by remember { mutableStateOf<Investment?>(null) }

    val totalPortfolioValue = items.sumOf { (it.lastPriceIdr ?: 0.0) * it.quantity }
    val hasHoldings = items.any { it.quantity > 0 }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Investasi") },
                actions = {
                    IconButton(onClick = { viewModel.refreshAllInvestments() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh semua harga")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah investasi")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Text(
                "Harga untuk referensi saja, bukan rekomendasi beli/jual. Emas mengacu harga spot dunia per gram, bisa beda dari harga counter Antam/toko.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp, 12.dp, 16.dp, 0.dp)
            )

            if (hasHoldings) {
                PortfolioValueCard(
                    total = totalPortfolioValue,
                    modifier = Modifier.fillMaxWidth().padding(16.dp, 12.dp, 16.dp, 0.dp)
                )
            }

            if (items.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Filled.ShowChart,
                            contentDescription = null,
                            modifier = Modifier.size(56.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Belum ada yang dipantau.\nTambahkan emas, kripto, saham, atau kurs untuk lihat harga real-time — isi \"jumlah dimiliki\" kalau mau dihitung sebagai kepemilikan.",
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items, key = { it.id }) { item ->
                        InvestmentRow(
                            item = item,
                            isRefreshing = refreshingIds.contains(item.id),
                            onRefresh = { viewModel.refreshInvestmentPrice(item) },
                            onEdit = { editingItem = item },
                            onDelete = { pendingDelete = item }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        InvestmentDialog(
            existing = null,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, type, symbol, quantity ->
                viewModel.addInvestment(name, type, symbol, quantity)
                showAddDialog = false
            }
        )
    }

    editingItem?.let { item ->
        InvestmentDialog(
            existing = item,
            onDismiss = { editingItem = null },
            onConfirm = { name, type, symbol, quantity ->
                viewModel.updateInvestment(item, name, type, symbol, quantity)
                editingItem = null
            }
        )
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Berhenti pantau?") },
            text = { Text("\"${item.name}\" akan dihapus dari watchlist.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteInvestment(item)
                    pendingDelete = null
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Batal") }
            }
        )
    }

    error?.let { message ->
        AlertDialog(
            onDismissRequest = { viewModel.clearInvestmentError() },
            title = { Text("Gagal ambil harga") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearInvestmentError() }) { Text("OK") }
            }
        )
    }
}

@Composable
private fun PortfolioValueCard(total: Double, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(GradientStart, GradientEnd)))
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = Color.White)
                Text(
                    "  Total Nilai Kepemilikan",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
            Text(
                Formatters.rupiah(total),
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun InvestmentRow(
    item: Investment,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onEdit() },
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(GreenIncomeContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(investmentIconFor(item.type), contentDescription = null, tint = GreenIncome)
            }
            Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    assetTypeLabel(item.type) + if (item.symbol.isNotBlank()) " · ${item.symbol}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (item.lastPriceIdr != null) {
                    Text(Formatters.rupiah(item.lastPriceIdr), style = MaterialTheme.typography.titleMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ChangeBadge(item.lastChangePercent)
                        if (item.lastUpdated != null) {
                            Text(
                                "  ·  ${Formatters.relativeTime(item.lastUpdated)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Text(
                        "Belum ada data harga",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (item.quantity > 0) {
                    Text(
                        "Dimiliki: ${formatQuantity(item.quantity)} ${quantityUnitFor(item.type)}" +
                            if (item.lastPriceIdr != null) " · Nilai: ${Formatters.rupiah(item.quantity * item.lastPriceIdr)}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit")
            }
            if (isRefreshing) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh harga")
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Hapus")
            }
        }
    }
}

private fun formatQuantity(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()

@Composable
private fun ChangeBadge(percent: Double?) {
    if (percent == null) return
    val isUp = percent >= 0
    val color = if (isUp) GreenIncome else RedExpense
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (isUp) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp)
        )
        Text(
            "${String.format("%.2f", kotlin.math.abs(percent))}%",
            style = MaterialTheme.typography.bodySmall,
            color = color
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InvestmentDialog(
    existing: Investment?,
    onDismiss: () -> Unit,
    onConfirm: (name: String, type: AssetType, symbol: String, quantity: Double) -> Unit
) {
    val isEdit = existing != null
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: AssetType.KRIPTO) }
    var symbol by remember { mutableStateOf(existing?.symbol ?: "") }
    var quantityText by remember {
        mutableStateOf(existing?.quantity?.takeIf { it > 0 }?.let { formatQuantity(it) } ?: "")
    }
    var typeMenuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Edit Investasi" else "Pantau Investasi Baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ExposedDropdownMenuBox(
                    expanded = typeMenuExpanded,
                    onExpandedChange = { typeMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = assetTypeLabel(type),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Jenis aset") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeMenuExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = typeMenuExpanded,
                        onDismissRequest = { typeMenuExpanded = false }
                    ) {
                        AssetType.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(assetTypeLabel(option)) },
                                onClick = {
                                    type = option
                                    typeMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama (buat display, bebas)") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (type != AssetType.EMAS) {
                    OutlinedTextField(
                        value = symbol,
                        onValueChange = { symbol = it },
                        label = { Text("Kode / simbol") },
                        keyboardOptions = if (type == AssetType.SAHAM || type == AssetType.KURS) {
                            KeyboardOptions(capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Characters)
                        } else {
                            KeyboardOptions.Default
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text(
                    symbolHintFor(type),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { input ->
                        // Izinkan digit + maksimal satu titik desimal (misal 2.5 gram).
                        val filtered = input.filter { it.isDigit() || it == '.' }
                        quantityText = if (filtered.count { it == '.' } > 1) quantityText else filtered
                    },
                    label = { Text("Jumlah dimiliki (opsional)") },
                    suffix = { Text(quantityUnitFor(type)) },
                    keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                    supportingText = { Text("Kosongkan kalau cuma mau pantau harga, tanpa dihitung sebagai kepemilikan.") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank() && (type == AssetType.EMAS || symbol.isNotBlank())) {
                    val quantity = quantityText.toDoubleOrNull() ?: 0.0
                    onConfirm(name, type, symbol, quantity)
                }
            }) { Text(if (isEdit) "Simpan" else "Tambah") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
