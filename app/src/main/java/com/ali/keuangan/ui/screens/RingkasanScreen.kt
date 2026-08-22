package com.ali.keuangan.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ali.keuangan.data.CategoryTotal
import com.ali.keuangan.ui.theme.AmberWarning
import com.ali.keuangan.ui.theme.ChartPalette
import com.ali.keuangan.ui.theme.GradientEnd
import com.ali.keuangan.ui.theme.GradientStart
import com.ali.keuangan.ui.theme.GreenIncome
import com.ali.keuangan.ui.theme.GreenIncomeContainer
import com.ali.keuangan.ui.theme.RedExpense
import com.ali.keuangan.ui.theme.RedExpenseContainer
import com.ali.keuangan.util.BackupManager
import com.ali.keuangan.util.CsvExporter
import com.ali.keuangan.util.Formatters
import com.ali.keuangan.viewmodel.KesehatanKeuanganUiState
import com.ali.keuangan.viewmodel.KeuanganViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RingkasanScreen(viewModel: KeuanganViewModel) {
    val state by viewModel.ringkasan.collectAsState()
    val kesehatan by viewModel.kesehatanKeuangan.collectAsState()
    val investments by viewModel.investments.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val nilaiInvestasi = investments.sumOf { (it.lastPriceIdr ?: 0.0) * it.quantity }

    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var restoreResultMessage by remember { mutableStateOf<String?>(null) }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) pendingRestoreUri = uri
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Ringkasan") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.prevMonth() }) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = "Bulan sebelumnya")
                }
                Text(state.monthLabel, style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = { viewModel.nextMonth() }) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = "Bulan berikutnya")
                }
            }

            SaldoHeroCard(balance = state.balance)

            if (nilaiInvestasi > 0) {
                TotalKekayaanCard(saldoKas = state.balance, nilaiInvestasi = nilaiInvestasi)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.ArrowUpward,
                    label = "Pemasukan",
                    amount = state.totalIncome,
                    color = GreenIncome,
                    containerColor = GreenIncomeContainer
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.ArrowDownward,
                    label = "Pengeluaran",
                    amount = state.totalExpense,
                    color = RedExpense,
                    containerColor = RedExpenseContainer
                )
            }

            KesehatanKeuanganCard(kesehatan = kesehatan, expenseBulanIni = state.totalExpense)

            Text("Rincian Pengeluaran per Kategori", style = MaterialTheme.typography.titleMedium)

            if (state.expenseBreakdown.isEmpty() || state.totalExpense == 0L) {
                Text(
                    "Belum ada pengeluaran bulan ini.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f).padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    DonutChart(
                        data = state.expenseBreakdown,
                        total = state.totalExpense,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "Total",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            Formatters.rupiah(state.totalExpense),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.expenseBreakdown.forEachIndexed { index, item ->
                        LegendRow(
                            color = ChartPalette[index % ChartPalette.size],
                            label = item.categoryName ?: "Tanpa kategori",
                            amount = item.total,
                            percent = if (state.totalExpense > 0) (item.total * 100f / state.totalExpense) else 0f
                        )
                    }
                }
            }

            Button(
                onClick = {
                    scope.launch {
                        val file = viewModel.exportCsv()
                        val intent = CsvExporter.shareIntent(context, file)
                        context.startActivity(
                            android.content.Intent.createChooser(intent, "Bagikan backup CSV")
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Share, contentDescription = null)
                Text("  Export & Bagikan Backup (CSV)")
            }

            HorizontalDivider()

            Text("Backup & Pemulihan Data Lengkap", style = MaterialTheme.typography.titleMedium)
            Text(
                "Mencakup semua data (kategori, transaksi, tagihan wajib, investasi) — pakai ini saat pindah HP supaya tidak ada yang hilang.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = {
                    scope.launch {
                        val file = viewModel.exportFullBackup()
                        val intent = BackupManager.shareIntent(context, file)
                        context.startActivity(Intent.createChooser(intent, "Bagikan backup lengkap"))
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Backup, contentDescription = null)
                Text("  Backup Lengkap (JSON)")
            }

            OutlinedButton(
                onClick = { restoreLauncher.launch("application/json") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Restore, contentDescription = null)
                Text("  Pulihkan dari Backup")
            }
        }
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text("Pulihkan data?") },
            text = {
                Text(
                    "Ini akan MENGGANTI semua data yang ada saat ini (transaksi, kategori, tagihan wajib, investasi) dengan isi file backup yang dipilih. Tindakan ini tidak bisa dibatalkan. Lanjutkan?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val selectedUri = uri
                    pendingRestoreUri = null
                    scope.launch {
                        val result = viewModel.restoreFullBackup(selectedUri)
                        restoreResultMessage = if (result.isSuccess) {
                            "Data berhasil dipulihkan dari backup."
                        } else {
                            "Gagal memulihkan data: ${result.exceptionOrNull()?.message ?: "file tidak valid"}"
                        }
                    }
                }) { Text("Ya, Ganti Semua Data") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) { Text("Batal") }
            }
        )
    }

    restoreResultMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { restoreResultMessage = null },
            title = { Text("Pemulihan Data") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { restoreResultMessage = null }) { Text("OK") }
            }
        )
    }
}

@Composable
private fun SaldoHeroCard(balance: Long) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(GradientStart, GradientEnd)))
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = Color.White)
                Text(
                    "  Saldo bulan ini",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
            Text(
                Formatters.rupiah(balance),
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/**
 * Total kekayaan = saldo kas + nilai investasi, ditampilkan berdampingan dengan jelas —
 * sengaja TIDAK digabung ke kartu Saldo supaya kesehatan arus kas (yang berbasis uang cair)
 * tidak terdistorsi oleh naik-turunnya harga investasi.
 */
@Composable
private fun TotalKekayaanCard(saldoKas: Long, nilaiInvestasi: Double) {
    val total = saldoKas + nilaiInvestasi
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Total Kekayaan (estimasi)", style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Saldo kas", style = MaterialTheme.typography.bodyMedium)
                Text(Formatters.rupiah(saldoKas), style = MaterialTheme.typography.bodyMedium)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Nilai investasi", style = MaterialTheme.typography.bodyMedium)
                Text(Formatters.rupiah(nilaiInvestasi), style = MaterialTheme.typography.bodyMedium)
            }
            HorizontalDivider()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total", style = MaterialTheme.typography.titleMedium)
                Text(Formatters.rupiah(total), style = MaterialTheme.typography.titleMedium)
            }
            Text(
                "Nilai investasi belum tentu cair & bisa berubah ikut harga pasar — angka total ini cuma estimasi kekayaan, bukan uang yang siap dipakai.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    amount: Long,
    color: Color,
    containerColor: Color
) {
    Card(modifier = modifier, shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier.size(32.dp).clip(CircleShape).background(containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            }
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(Formatters.rupiah(amount), style = MaterialTheme.typography.titleMedium, color = color)
        }
    }
}

/**
 * Kartu kesehatan keuangan — dirancang untuk pemasukan yang tidak tentu (misal freelance):
 * patokan memakai rata-rata pemasukan beberapa bulan terakhir (bukan cuma bulan berjalan),
 * dan tagihan wajib bulanan (listrik, WiFi, dst) dihitung sebagai pengeluaran pasti yang
 * akan datang, bukan cuma yang sudah tercatat sebagai transaksi.
 */
@Composable
private fun KesehatanKeuanganCard(kesehatan: KesehatanKeuanganUiState, expenseBulanIni: Long) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                Text("  Kesehatan Keuangan", style = MaterialTheme.typography.titleMedium)
            }

            if (!kesehatan.hasIncomeData) {
                Text(
                    "Belum ada data pemasukan. Catat pemasukan Anda dulu supaya saya bisa hitung saran alokasi yang sesuai — cocok juga kalau pemasukan Anda tidak tentu tiap bulan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Column
            }

            val periodeLabel = if (kesehatan.monthsUsedForAverage <= 1) {
                "bulan berjalan"
            } else {
                "${kesehatan.monthsUsedForAverage} bulan terakhir"
            }
            Text(
                "Dihitung dari rata-rata pemasukan $periodeLabel, supaya tetap akurat walau pemasukan Anda naik-turun.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AlokasiRow("Rata-rata pemasukan/bulan", kesehatan.averageIncome)

            if (kesehatan.totalTagihanWajib > 0) {
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.EventRepeat,
                        contentDescription = null,
                        tint = RedExpense,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        "  Tagihan wajib per bulan",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(Formatters.rupiah(kesehatan.totalTagihanWajib), style = MaterialTheme.typography.bodyMedium)
                }
                if (kesehatan.tagihanBelumLunasBulanIni > 0) {
                    Text(
                        "⏳ ${Formatters.rupiah(kesehatan.tagihanBelumLunasBulanIni)} di antaranya masih akan datang (belum dibayar bulan ini)",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberWarning
                    )
                }
            }

            HorizontalDivider()

            AlokasiRow("Kebutuhan (50%)", kesehatan.kebutuhanSehat)
            if (kesehatan.totalTagihanWajib > 0) {
                Text(
                    "termasuk ${Formatters.rupiah(kesehatan.totalTagihanWajib)} tagihan wajib → sisa ${Formatters.rupiah(kesehatan.sisaKebutuhanSetelahTagihan)} untuk kebutuhan lain",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (kesehatan.sisaKebutuhanSetelahTagihan < 0) RedExpense else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AlokasiRow("Keinginan (30%)", kesehatan.keinginanSehat)
            AlokasiRow("Tabungan / Investasi (20%)", kesehatan.tabunganSehat)

            HorizontalDivider()

            val progress = if (kesehatan.averageIncome > 0) {
                (expenseBulanIni.toFloat() / kesehatan.averageIncome.toFloat()).coerceIn(0f, 1f)
            } else 0f
            val progressColor = if (kesehatan.tagihanMelebihiKebutuhan) RedExpense else GreenIncome
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)),
                color = progressColor,
                trackColor = progressColor.copy(alpha = 0.15f)
            )
            Text(
                "Pengeluaran bulan ini sudah ${(progress * 100).toInt()}% dari rata-rata pemasukan",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (kesehatan.tagihanMelebihiKebutuhan) {
                Text(
                    "⚠️ Tagihan wajib bulanan (${Formatters.rupiah(kesehatan.totalTagihanWajib)}) sudah melebihi 50% dari rata-rata pemasukan Anda. Ruang untuk kebutuhan lain jadi sangat terbatas — pertimbangkan menambah pemasukan atau kurangi tagihan wajib.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RedExpense
                )
                Text(
                    "Kondisi kas sedang tidak stabil. Pertimbangkan kurangi atau tunda dulu kontribusi investasi baru sampai arus kas membaik — hindari menjual investasi yang sudah dimiliki hanya karena tekanan kas bulan ini, karena itu keputusan yang sebaiknya dipikirkan matang, bukan reaksi mendadak.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    "✅ Tagihan wajib masih dalam batas aman. Setelah tagihan, disarankan tabung ${Formatters.rupiah(kesehatan.tabunganSehat)} tiap bulan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GreenIncome
                )
                if (kesehatan.tabunganSehat > 0) {
                    Text(
                        "Kondisi keuangan sehat dengan dana lebih ${Formatters.rupiah(kesehatan.tabunganSehat)} — ini waktu yang baik untuk mulai membeli atau menambah investasi sesuai rencana Anda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AlokasiRow(label: String, amount: Long) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(Formatters.rupiah(amount), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun LegendRow(color: Color, label: String, amount: Long, percent: Float) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(color))
        Text(label, modifier = Modifier.weight(1f).padding(start = 8.dp))
        Text(
            "${percent.toInt()}%",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(Formatters.rupiah(amount))
    }
}

@Composable
private fun DonutChart(data: List<CategoryTotal>, total: Long, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        var startAngle = -90f
        val strokeWidth = size.minDimension * 0.18f
        data.forEachIndexed { index, item ->
            val sweep = if (total > 0) (item.total.toFloat() / total.toFloat()) * 360f else 0f
            drawArc(
                color = ChartPalette[index % ChartPalette.size],
                startAngle = startAngle,
                sweepAngle = sweep * 0.94f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(strokeWidth / 2, strokeWidth / 2),
                size = Size(size.width - strokeWidth, size.height - strokeWidth),
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = strokeWidth,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            )
            startAngle += sweep
        }
    }
}
