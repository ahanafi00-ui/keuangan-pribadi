package com.ali.keuangan.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import com.ali.keuangan.data.TransactionType
import com.ali.keuangan.data.TransactionWithCategory
import com.ali.keuangan.ui.components.categoryIconFor
import com.ali.keuangan.ui.theme.GreenIncome
import com.ali.keuangan.ui.theme.GreenIncomeContainer
import com.ali.keuangan.ui.theme.RedExpense
import com.ali.keuangan.ui.theme.RedExpenseContainer
import com.ali.keuangan.util.Formatters
import com.ali.keuangan.viewmodel.KeuanganViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransaksiScreen(
    viewModel: KeuanganViewModel,
    onAddClick: () -> Unit,
    onEditClick: (Long) -> Unit
) {
    val transactions by viewModel.transactions.collectAsState()
    var pendingDelete by remember { mutableStateOf<TransactionWithCategory?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Transaksi") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddClick,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Tambah") }
            )
        }
    ) { padding ->
        if (transactions.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Filled.ReceiptLong,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Belum ada transaksi.\nTekan tombol Tambah untuk mulai mencatat.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(transactions, key = { it.transaction.id }) { item ->
                    TransactionRow(
                        item = item,
                        onClick = { onEditClick(item.transaction.id) },
                        onDelete = { pendingDelete = item }
                    )
                }
            }
        }
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Hapus transaksi?") },
            text = { Text("Transaksi \"${item.categoryName ?: "-"}\" sebesar ${Formatters.rupiah(item.transaction.amount)} akan dihapus.") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    viewModel.deleteTransaction(item.transaction)
                    pendingDelete = null
                }) { Text("Hapus") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { pendingDelete = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun TransactionRow(
    item: TransactionWithCategory,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val isIncome = item.transaction.type == TransactionType.PEMASUKAN
    val containerColor = if (isIncome) GreenIncomeContainer else RedExpenseContainer
    val tint = if (isIncome) GreenIncome else RedExpense
    val icon = categoryIconFor(item.categoryName)
    val sign = if (isIncome) "+" else "-"

    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(44.dp).background(containerColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint)
            }
            Column(
                modifier = Modifier.padding(start = 12.dp).weight(1f)
            ) {
                Text(item.categoryName ?: "Tanpa kategori", style = MaterialTheme.typography.bodyLarge)
                if (item.transaction.note.isNotBlank()) {
                    Text(item.transaction.note, style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    Formatters.date(item.transaction.date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "$sign${Formatters.rupiah(item.transaction.amount)}",
                style = MaterialTheme.typography.bodyLarge,
                color = tint
            )
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Hapus")
            }
        }
    }
}
