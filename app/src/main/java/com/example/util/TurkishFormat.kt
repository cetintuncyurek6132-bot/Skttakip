package com.example.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.ZoneId
import java.util.Locale

/**
 * Uygulama genelinde tekrarlanan Locale, Regex ve NumberFormat tahsislerini
 * önlemek için paylaşılan thread-safe yardımcı araçlar.
 */
object TurkishFormat {

    val LOCALE: Locale = Locale.forLanguageTag("tr-TR")
    val SYSTEM_ZONE: ZoneId = ZoneId.systemDefault()
    val WHITESPACE_REGEX: Regex = Regex("\\s+")

    private val integerFormatter: ThreadLocal<NumberFormat> = ThreadLocal.withInitial {
        NumberFormat.getIntegerInstance(LOCALE).apply {
            isGroupingUsed = true
        }
    }

    private val decimalTwoFormatter: ThreadLocal<NumberFormat> = ThreadLocal.withInitial {
        NumberFormat.getNumberInstance(LOCALE).apply {
            isGroupingUsed = true
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
    }

    /** "1.250" */
    fun formatInteger(value: Long): String {
        val formatter = integerFormatter.get() ?: NumberFormat.getIntegerInstance(LOCALE)
        return formatter.format(value)
    }

    /** "₺1.250" veya "-₺1.250" */
    fun formatIntegerTl(value: Double): String {
        val rounded = kotlin.math.round(value).toLong()
        return if (rounded < 0L) "-₺${formatInteger(-rounded)}" else "₺${formatInteger(rounded)}"
    }

    /** "+₺1.250" veya "-₺1.250" veya "₺0" */
    fun formatSignedIntegerTl(value: Double): String {
        val rounded = kotlin.math.round(value).toLong()
        return when {
            rounded > 0L -> "+₺${formatInteger(rounded)}"
            rounded < 0L -> "-₺${formatInteger(-rounded)}"
            else -> "₺0"
        }
    }

    /** "₺12,50" (ürün birim fiyatı için) */
    fun formatPriceTl(value: Double): String {
        val rounded = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP)
        val formatter = decimalTwoFormatter.get() ?: NumberFormat.getNumberInstance(LOCALE).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        return "₺${formatter.format(rounded)}"
    }

    /** "1.250,50" */
    fun formatDecimalTwo(value: Double): String {
        val formatter = decimalTwoFormatter.get() ?: NumberFormat.getNumberInstance(LOCALE).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        return formatter.format(value)
    }
}
