package com.ali.keuangan.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ali.keuangan.data.TransactionType
import com.ali.keuangan.ui.theme.GreenIncome
import com.ali.keuangan.ui.theme.GreenIncomeContainer
import com.ali.keuangan.ui.theme.RedExpense
import com.ali.keuangan.ui.theme.RedExpenseContainer
import com.ali.keuangan.util.Formatters
import com.ali.keuangan.util.ThousandsVisualTransformation
import com.ali.keuangan.viewmodel.KeuanganViewModel
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormTransaksiScreen(
    viewModel: KeuanganViewModel,
    transactionId: Long,
    onDone: () -> Unit
) {
    val isEdit = transactionId != -1L
    val transactions by viewModel.transactions.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val context = LocalContext.current

    var type by rememberSaveable { mutableStateOf(TransactionType.PENGELUARAN) }
    var amountText by rememberSaveable { mutableStateOf("") }
    var selectedCategoryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var dateMillis by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }
    var note by rememberSaveable { mutableStateOf("") }
    var amountError by remember { mutableStateOf<String?>(null) }
    var loadedExisting by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(transactions) {
        if (isEdit && !loadedExisting) {
            transactions.firstOrNull { it.transaction.id == transactionId }?.let { existing ->
                type = existing.transaction.type
                amountText = existing.transaction.amount.toString()
                selectedCategoryId = existing.transaction.categoryId
                dateMillis = existing.transaction.date
                note = existing.transaction.note
                loadedExisting = true
            }
        }
    }

    val categoriesForType = categories.filter { it.type == type }
    LaunchedEffect(type, categoriesForType) {
        if (selectedCategoryId == null || categoriesForType.none { it.id == selectedCategoryId }) {
            selectedCategoryId = categoriesForType.firstOrNull()?.id
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit Transaksi" else "Tambah Transaksi") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val typeColor = if (type == TransactionType.PENGELUARAN) RedExpense else GreenIncome
            val typeContainerColor = if (type == TransactionType.PENGELUARAN) RedExpenseContainer else GreenIncomeContainer

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = type == TransactionType.PENGELUARAN,
                    onClick = { type = TransactionType.PENGELUARAN },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = RedExpenseContainer,
                        activeContentColor = RedExpense
                    )
                ) { Text("Pengeluaran") }
                SegmentedButton(
                    selected = type == TransactionType.PEMASUKAN,
                    onClick = { type = TransactionType.PEMASUKAN },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = GreenIncomeContainer,
                        activeContentColor = GreenIncome
                    )
                ) { Text("Pemasukan") }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    amountText = input.filter { it.isDigit() }
                    amountError = null
                },
                label = { Text("Jumlah") },
                prefix = { Text("Rp ") },
                visualTransformation = ThousandsVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = amountError != null,
                supportingText = { amountError?.let { Text(it) } },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = typeColor,
                    focusedLabelColor = typeColor,
                    cursorColor = typeColor,
                    focusedContainerColor = typeContainerColor.copy(alpha = 0.25f)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            var categoryMenuExpanded by remember { mutableStateOf(false) }
            val selectedCategoryName = categoriesForType.firstOrNull { it.id == selectedCategoryId }?.name ?: ""
            ExposedDropdownMenuBox(
                expanded = categoryMenuExpanded,
                onExpandedChange = { categoryMenuExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedCategoryName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Kategori") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = categoryMenuExpanded,
                    onDismissRequest = { categoryMenuExpanded = false }
                ) {
                    if (categoriesForType.isEmpty()) {
                        DropdownMenuItem(text = { Text("Belum ada kategori") }, onClick = {})
                    }
                    categoriesForType.forEach { category ->
                        DropdownMenuItem(
                            text = { Text(category.name) },
                            onClick = {
                                selectedCategoryId = category.id
                                categoryMenuExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
                    DatePickerDialog(
                        context,
                        { _, year, month, dayOfMonth ->
                            val newCal = Calendar.getInstance().apply { timeInMillis = dateMillis }
                            newCal.set(year, month, dayOfMonth)
                            dateMillis = newCal.timeInMillis
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    ).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Tanggal: ${Formatters.date(dateMillis)}") }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Catatan (opsional)") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val amount = amountText.toLongOrNull()
                        if (amount == null || amount <= 0L) {
                            amountError = "Masukkan jumlah yang valid"
                            return@Button
                        }
                        if (isEdit) {
                            transactions.firstOrNull { it.transaction.id == transactionId }?.let { existing ->
                                viewModel.updateTransaction(
                                    existing.transaction.copy(
                                        type = type,
                                        amount = amount,
                                        date = dateMillis,
                                        note = note,
                                        categoryId = selectedCategoryId
                                    )
                                )
                            }
                        } else {
                            viewModel.addTransaction(type, amount, dateMillis, note, selectedCategoryId)
                        }
                        onDone()
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Simpan") }

                if (isEdit) {
                    TextButton(
                        onClick = {
                            transactions.firstOrNull { it.transaction.id == transactionId }?.let {
                                viewModel.deleteTransaction(it.transaction)
                            }
                            onDone()
                        }
                    ) { Text("Hapus") }
                }
            }
        }
    }
}
