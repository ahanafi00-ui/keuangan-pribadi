package com.ali.keuangan.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 * Menampilkan input angka dengan pemisah ribuan (titik) ala format Rupiah,
 * misal "3000000" tampil sebagai "3.000.000" — nilai mentah yang tersimpan
 * di state tetap digit murni, cuma tampilannya yang diformat.
 */
class ThousandsVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        if (digits.isEmpty()) return TransformedText(text, OffsetMapping.Identity)

        val formatted = buildString {
            for (i in digits.indices) {
                if (isDotBefore(i, digits.length)) append('.')
                append(digits[i])
            }
        }

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, digits.length)
                var dots = 0
                for (i in 0 until clamped) {
                    if (isDotBefore(i, digits.length)) dots++
                }
                return clamped + dots
            }

            override fun transformedToOriginal(offset: Int): Int {
                var transformedPos = 0
                for (i in digits.indices) {
                    if (isDotBefore(i, digits.length)) {
                        if (transformedPos >= offset) return i
                        transformedPos++
                    }
                    if (transformedPos >= offset) return i
                    transformedPos++
                }
                return digits.length
            }
        }

        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }

    private fun isDotBefore(digitIndex: Int, totalDigits: Int): Boolean =
        digitIndex != 0 && (totalDigits - digitIndex) % 3 == 0
}
