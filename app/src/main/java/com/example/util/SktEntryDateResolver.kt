package com.example.util

import com.example.data.Product
import com.example.data.StockLog
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

class SktEntryDateIndex internal constructor(
    private val byBarcodeAndSktDay: Map<String, Long>,
    private val byNameAndSktDay: Map<String, Long>
) {
    fun lookup(product: Product): Long {
        if (product.sktTarihi <= 0L) return 0L
        if (byBarcodeAndSktDay.isEmpty() && byNameAndSktDay.isEmpty()) return 0L

        val dayKey = epochDay(product.sktTarihi)
        val bc = product.barkod.trim().lowercase(TR_LOCALE)
        if (bc.isNotEmpty() && !bc.startsWith("no_barcode_")) {
            val hit = byBarcodeAndSktDay["$bc|$dayKey"]
            if (hit != null && hit > 0L) return hit
        }

        val name = product.urunAdi.trim().lowercase(TR_LOCALE)
        if (name.isNotEmpty()) {
            val hit = byNameAndSktDay["$name|$dayKey"]
            if (hit != null && hit > 0L) return hit
        }
        return 0L
    }

    companion object {
        private val TR_LOCALE = Locale.forLanguageTag("tr-TR")
        val EMPTY = SktEntryDateIndex(emptyMap(), emptyMap())

        internal fun epochDay(millis: Long): Long =
            Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
    }
}

object SktEntryDateResolver {
    private val TR_LOCALE = Locale.forLanguageTag("tr-TR")

    fun buildIndex(stockLogs: List<StockLog>): SktEntryDateIndex {
        if (stockLogs.isEmpty()) return SktEntryDateIndex.EMPTY
        val byBarcodeAndSktDay = HashMap<String, Long>()
        val byNameAndSktDay = HashMap<String, Long>()

        for (log in stockLogs) {
            if (log.actionType != "SKT_GIRIS" || log.timestamp <= 0L) continue
            val sktMs = log.sktDate ?: continue
            if (sktMs <= 0L) continue

            val dayKey = SktEntryDateIndex.epochDay(sktMs)
            val bc = log.barcode.trim().lowercase(TR_LOCALE)
            if (bc.isNotEmpty() && !bc.startsWith("no_barcode_")) {
                val key = "$bc|$dayKey"
                val prev = byBarcodeAndSktDay[key] ?: 0L
                if (log.timestamp > prev) byBarcodeAndSktDay[key] = log.timestamp
            }

            val name = log.productName.trim().lowercase(TR_LOCALE)
            if (name.isNotEmpty()) {
                val key = "$name|$dayKey"
                val prev = byNameAndSktDay[key] ?: 0L
                if (log.timestamp > prev) byNameAndSktDay[key] = log.timestamp
            }
        }
        return SktEntryDateIndex(byBarcodeAndSktDay, byNameAndSktDay)
    }

    /**
     * Resolves when a product's SKT & quantity were actually added (never the catalog DB creation date).
     * Priority: matching SKT_GIRIS StockLog timestamp -> product.sonKontrolTarihi -> 0L (hide).
     */
    fun resolveEntryTimestamp(product: Product, index: SktEntryDateIndex): Long {
        if (product.sktTarihi <= 0L) return 0L
        val logTs = index.lookup(product)
        if (logTs > 0L) return logTs
        return if (product.sonKontrolTarihi > 0L) product.sonKontrolTarihi else 0L
    }
}
