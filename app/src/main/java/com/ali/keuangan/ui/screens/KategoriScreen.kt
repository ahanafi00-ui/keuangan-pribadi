package com.ali.keuangan.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.unit.dp
import com.ali.keuangan.data.Category
import com.ali.keuangan.data.TransactionType
import com.ali.keuangan.ui.components.categoryIconFor
import com.ali.keuangan.ui.theme.GreenIncome
import com.ali.keuangan.ui.theme.GreenIncomeContainer
import com.ali.keuangan.ui.theme.RedExpense
import com.ali.keuangan.ui.theme.RedExpenseContainer
import com.ali.keuangan.viewmodel.KeuanganViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KategoriScreen(viewModel: KeuanganViewModel) {
    val categories by viewModel.categories.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var pendingDelete by remember { mutableStateOf<Category?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Kategori") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah kategori")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                SectionHeader("Pemasukan", GreenIncome)
            }
            items(categories.filter { it.type == TransactionType.PEMASUKAN }, key = { it.id }) { category ->
                CategoryRow(
                    category, GreenIncome, GreenIncomeContainer,
                    onEdit = { editingCategory = category },
                    onDelete = { pendingDelete = category }
                )
            }
            item {
                SectionHeader("Pengeluaran", RedExpense)
            }
            items(categories.filter { it.type == TransactionType.PENGELUARAN }, key = { it.id }) { category ->
                CategoryRow(
                    category, RedExpense, RedExpenseContainer,
                    onEdit = { editingCategory = category },
                    onDelete = { pendingDelete = category }
                )
            }
        }
    }

    if (showAddDialog) {
        CategoryDialog(
            title = "Kategori Baru",
            confirmLabel = "Tambah",
            initialName = "",
            initialType = TransactionType.PENGELUARAN,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, type ->
                viewModel.addCategory(name, type)
                showAddDialog = false
            }
        )
    }

    editingCategory?.let { category ->
        CategoryDialog(
            title = "Edit Kategori",
            confirmLabel = "Simpan",
            initialName = category.name,
            initialType = category.type,
            onDismiss = { editingCategory = null },
            onConfirm = { name, type ->
                viewModel.updateCategory(category, name, type)
                editingCategory = null
            }
        )
    }

    pendingDelete?.let { category ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Hapus kategori?") },
            text = { Text("Kategori \"${category.name}\" akan dihapus.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteCategory(category) {
                        errorMessage = "Kategori \"${category.name}\" masih dipakai transaksi, tidak bisa dihapus."
                    }
                    pendingDelete = null
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Batal") }
            }
        )
    }

    errorMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { errorMessage = null },
            title = { Text("Tidak bisa dihapus") },
            text = { Text(msg) },
            confirmButton = {
                TextButton(onClick = { errorMessage = null }) { Text("OK") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryDialog(
    title: String,
    confirmLabel: String,
    initialName: String,
    initialType: TransactionType,
    onDismiss: () -> Unit,
    onConfirm: (String, TransactionType) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var type by remember { mutableStateOf(initialType) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = type == TransactionType.PENGELUARAN,
                        onClick = { type = TransactionType.PENGELUARAN },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text("Pengeluaran") }
                    SegmentedButton(
                        selected = type == TransactionType.PEMASUKAN,
                        onClick = { type = TransactionType.PEMASUKAN },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text("Pemasukan") }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama kategori") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) onConfirm(name, type)
            }) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun SectionHeader(title: String, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)) {
        Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

@Composable
private fun CategoryRow(
    category: Category,
    tint: androidx.compose.ui.graphics.Color,
    containerColor: androidx.compose.ui.graphics.Color,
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
                modifier = Modifier.size(36.dp).background(containerColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(categoryIconFor(category.name), contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Text(category.name, modifier = Modifier.padding(start = 12.dp).weight(1f))
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit kategori")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Hapus kategori")
            }
        }
    }
}
