package com.ali.keuangan.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.ali.keuangan.data.Category
import com.ali.keuangan.data.Transaction
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Export daftar transaksi jadi file CSV di penyimpanan internal aplikasi
 * (files/backup/), lalu bisa dibagikan lewat Intent share (WhatsApp, Drive,
 * email, Files, dsb) sebagai cara backup.
 */
object CsvExporter {

    fun export(context: Context, transactions: List<Transaction>, categories: List<Category>): File {
        val categoryNameById = categories.associateBy { it.id }
        val backupDir = File(context.filesDir, "backup").apply { mkdirs() }
        val fileNameFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
        val file = File(backupDir, "keuangan_${fileNameFormat.format(System.currentTimeMillis())}.csv")

        file.bufferedWriter().use { writer ->
            writer.write("Tanggal,Tipe,Kategori,Jumlah,Catatan")
            writer.newLine()
            val rowDateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            transactions.forEach { t ->
                val tanggal = rowDateFormat.format(t.date)
                val tipe = t.type.name
                val kategori = categoryNameById[t.categoryId]?.name ?: "-"
                val jumlah = t.amount
                val catatan = t.note.replace("\"", "'").replace("\n", " ")
                writer.write("$tanggal,$tipe,\"$kategori\",$jumlah,\"$catatan\"")
                writer.newLine()
            }
        }
        return file
    }

    fun shareIntent(context: Context, file: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Backup Keuangan Pribadi")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
