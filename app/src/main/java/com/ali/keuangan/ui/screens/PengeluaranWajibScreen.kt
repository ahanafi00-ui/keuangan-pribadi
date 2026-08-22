package com.ali.keuangan.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ali.keuangan.data.RecurringExpense
import com.ali.keuangan.data.TransactionType
import com.ali.keuangan.ui.components.categoryIconFor
import com.ali.keuangan.ui.theme.GreenIncome
import com.ali.keuangan.ui.theme.RedExpense
import com.ali.keuangan.ui.theme.RedExpenseContainer
import com.ali.keuangan.util.Formatters
import com.ali.keuangan.util.ThousandsVisualTransformation
import com.ali.keuangan.viewmodel.KeuanganViewModel
import com.ali.keuangan.viewmodel.RecurringExpenseUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PengeluaranWajibScreen(viewModel: KeuanganViewModel) {
    val items by viewModel.pengeluaranWajib.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<RecurringExpense?>(null) }
    var pendingDelete by remember { mutableStateOf<RecurringExpenseUiState?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Pengeluaran Wajib") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah pengeluaran wajib")
            }
        }
    ) { padding ->
        if (items.isEmpty()) {
            Box(
                Modifier.fillMaxWidth().padding(padding).padding(32.dp)
            ) {
                Text(
                    "Belum ada pengeluaran wajib.\nContoh: listrik, WiFi, sewa, cicilan. Tekan + untuk menambah.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().padding(padding),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items, key = { it.expense.id }) { item ->
                    RecurringExpenseRow(
                        item = item,
                        onTogglePaid = {
                            if (item.isPaidThisMonth) {
                                viewModel.unmarkRecurringAsPaid(item.expense)
                            } else {
                                viewModel.markRecurringAsPaid(item.expense)
                            }
                        },
                        onEdit = { editingItem = item.expense },
                        onDelete = { pendingDelete = item }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        RecurringExpenseDialog(
            viewModel = viewModel,
            existing = null,
            onDismiss = { showAddDialog = false }
        )
    }

    editingItem?.let { expense ->
        RecurringExpenseDialog(
            viewModel = viewModel,
            existing = expense,
            onDismiss = { editingItem = null }
        )
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Hapus pengeluaran wajib?") },
            text = { Text("\"${item.expense.name}\" akan dihapus dari daftar. Transaksi yang sudah tercatat sebelumnya tidak akan ikut terhapus.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteRecurringExpense(item.expense)
                    pendingDelete = null
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Batal") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecurringExpenseRow(
    item: RecurringExpenseUiState,
    onTogglePaid: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(40.dp).background(RedExpenseContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(categoryIconFor(item.expense.name), contentDescription = null, tint = RedExpense)
                }
                Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(item.expense.name, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        item.categoryName ?: "Tanpa kategori",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Hapus")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(Formatters.rupiah(item.expense.amount), style = MaterialTheme.typography.titleMedium)
                    if (item.isOverdue) {
                        AssistChip(
                            onClick = {},
                            label = { Text("Terlambat") },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = RedExpenseContainer,
                                labelColor = RedExpense
                            )
                        )
                    } else {
                        Text(
                            "Jatuh tempo tanggal ${item.expense.dueDay}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (item.isPaidThisMonth) {
                    OutlinedButton(onClick = onTogglePaid) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = GreenIncome)
                        Text("  Lunas")
                    }
                } else {
                    Button(onClick = onTogglePaid) {
                        Text("Tandai Lunas")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecurringExpenseDialog(
    viewModel: KeuanganViewModel,
    existing: RecurringExpense?,
    onDismiss: () -> Unit
) {
    val isEdit = existing != null
    val categories by viewModel.categories.collectAsState()
    val expenseCategories = categories.filter { it.type == TransactionType.PENGELUARAN }

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var amountText by remember { mutableStateOf(existing?.amount?.toString() ?: "") }
    var dueDayText by remember { mutableStateOf(existing?.dueDay?.toString() ?: "1") }
    var selectedCategoryId by remember { mutableStateOf(existing?.categoryId ?: expenseCategories.firstOrNull()?.id) }
    var menuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Edit Pengeluaran Wajib" else "Pengeluaran Wajib Baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama (misal: Listrik, WiFi)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                    label = { Text("Jumlah") },
                    prefix = { Text("Rp ") },
                    visualTransformation = ThousandsVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueDayText,
                    onValueChange = { input ->
                        val digits = input.filter { c -> c.isDigit() }
                        dueDayText = digits
                    },
                    label = { Text("Tanggal jatuh tempo (1-31)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                val selectedName = expenseCategories.firstOrNull { it.id == selectedCategoryId }?.name ?: ""
                ExposedDropdownMenuBox(
                    expanded = menuExpanded,
                    onExpandedChange = { menuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kategori") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        if (expenseCategories.isEmpty()) {
                            DropdownMenuItem(text = { Text("Belum ada kategori pengeluaran") }, onClick = {})
                        }
                        expenseCategories.forEach { category ->
                            DropdownMenuItem(
                                text = { Text(category.name) },
                                onClick = {
                                    selectedCategoryId = category.id
                                    menuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amount = amountText.toLongOrNull() ?: 0L
                val dueDay = dueDayText.toIntOrNull() ?: 1
                if (name.isNotBlank() && amount > 0) {
                    if (existing != null) {
                        viewModel.updateRecurringExpense(existing, name, amount, dueDay, selectedCategoryId)
                    } else {
                        viewModel.addRecurringExpense(name, amount, dueDay, selectedCategoryId)
                    }
                    onDismiss()
                }
            }) { Text(if (isEdit) "Simpan" else "Tambah") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
