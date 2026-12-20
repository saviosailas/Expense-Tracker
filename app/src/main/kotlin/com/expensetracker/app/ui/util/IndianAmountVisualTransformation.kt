package com.expensetracker.app.ui.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.expensetracker.app.domain.model.Money

/**
 * Formats a raw numeric string (digits + optional decimal point) using Indian
 * digit grouping for display (e.g. 1000000 -> 10,00,000). The underlying value
 * remains unformatted so cursor/selection mapping stays stable.
 */
class IndianAmountVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text
        if (original.isEmpty()) return TransformedText(text, OffsetMapping.Identity)

        val dotIndex = original.indexOf('.')
        val intPart = if (dotIndex >= 0) original.substring(0, dotIndex) else original
        val decPart = if (dotIndex >= 0) original.substring(dotIndex) else "" // includes '.'

        val groupedInt = if (intPart.isEmpty()) "" else Money.groupIndian(intPart)
        val transformed = groupedInt + decPart

        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (offset <= 0) return 0
                if (dotIndex >= 0 && offset > dotIndex) {
                    // inside decimal part: offset shift is number of commas added to int part
                    val commas = groupedInt.length - intPart.length
                    return (offset + commas).coerceIn(0, transformed.length)
                }
                val intOffset = if (dotIndex >= 0) minOf(offset, dotIndex) else offset
                val commasBefore = commasBeforeIndex(intPart.length, intOffset)
                val mapped = intOffset + commasBefore
                return mapped.coerceIn(0, transformed.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                if (offset <= 0) return 0
                val intTransformedLen = groupedInt.length
                if (dotIndex >= 0 && offset > intTransformedLen) {
                    // decimal part (including '.')
                    val commas = groupedInt.length - intPart.length
                    return (offset - commas).coerceIn(0, original.length)
                }
                // within grouped int part: count non-comma chars
                var originalIndex = 0
                var i = 0
                while (i < offset && i < groupedInt.length) {
                    if (groupedInt[i] != ',') originalIndex++
                    i++
                }
                return originalIndex.coerceIn(0, if (dotIndex >= 0) dotIndex else original.length)
            }
        }

        return TransformedText(AnnotatedString(transformed), mapping)
    }

    /**
     * Number of commas inserted before [index] in the original integer string
     * when formatted with Indian grouping.
     */
    private fun commasBeforeIndex(totalDigits: Int, index: Int): Int {
        if (totalDigits <= 3 || index <= 0) return 0
        // Commas appear after positions (from left) in the original int string:
        // first comma after (totalDigits - 3) digits, then every 2 digits before that.
        var commas = 0
        val firstCommaPos = totalDigits - 3 // index in original where comma appears before
        if (index > firstCommaPos) commas++
        // remaining digits before firstCommaPos grouped in 2s from right
        var pos = firstCommaPos - 2
        while (pos > 0) {
            if (index > pos) commas++
            pos -= 2
        }
        return commas
    }
}
