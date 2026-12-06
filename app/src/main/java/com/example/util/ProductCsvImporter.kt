package com.example.util

import com.example.data.Product
import java.util.Calendar

data class CsvParseResult(
    val productsToInsert: List<Product>,
    val skippedLineCount: Int,
    val duplicateCount: Int = 0
)

object ProductCsvImporter {

    fun isGarbageText(text: String): Boolean {
        if (text.isEmpty()) return false
        if (text.contains("\uFFFD")) return true
        if (text.contains("_rels") || text.contains("[Content_Types]") || text.contains("<xml") ||
            text.contains("PK\u0003") || text.contains("xl/workbooks") || text.contains("Root Entry")
        ) return true
        if (text.any { it.code in 0..8 || it.code in 14..31 || it.code == 127 }) return true
        return false
    }

    fun cleanField(field: String): String {
        return field.removePrefix("\uFEFF")
            .trim()
            .removeSurrounding("\"")
            .removeSurrounding("'")
            .trim()
            .filterNot { it.code in 0..8 || it.code in 14..31 || it.code == 127 || it == '\uFFFD' }
    }

    fun parseDateOrOffset(input: String): Long {
        if (input.isBlank()) return 0L
        // Can be either "+N" days offset or day timestamp or "yyyy-MM-dd" / "dd.MM.yyyy" / "dd/MM/yyyy"
        input.toIntOrNull()?.let { daysOffset ->
            return System.currentTimeMillis() + daysOffset * 24L * 60 * 60 * 1000
        }
        return try {
            if (input.contains(".")) {
                val p = input.split(".")
                if (p.size >= 3) {
                    val cal = Calendar.getInstance()
                    val rawYear = p[2].toInt()
                    val year = if (rawYear < 100) 2000 + rawYear else rawYear
                    cal.set(year, p[1].toInt() - 1, p[0].toInt(), 0, 0, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    cal.timeInMillis
                } else 0L
            } else if (input.contains("-")) {
                val p = input.split("-")
                if (p.size >= 3) {
                    val cal = Calendar.getInstance()
                    val rawYear = p[0].toInt()
                    val year = if (rawYear < 100) 2000 + rawYear else rawYear
                    cal.set(year, p[1].toInt() - 1, p[2].toInt(), 0, 0, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    cal.timeInMillis
                } else 0L
            } else if (input.contains("/")) {
                val p = input.split("/")
                if (p.size >= 3) {
                    val cal = Calendar.getInstance()
                    val rawYear = p[2].toInt()
                    val year = if (rawYear < 100) 2000 + rawYear else rawYear
                    cal.set(year, p[1].toInt() - 1, p[0].toInt(), 0, 0, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    cal.timeInMillis
                } else 0L
            } else {
                0L
            }
        } catch (e: Exception) {
            0L
        }
    }

    internal fun splitDelimitedLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    result.add(cleanField(current.toString()))
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(cleanField(current.toString()))
        return result
    }

    internal fun parsePriceInput(raw: String): Double? {
        val cleaned = raw
            .replace("₺", "")
            .replace("TL", "", ignoreCase = true)
            .trim()
        if (cleaned.isEmpty() || !Regex("^\\d+(?:[.,]\\d+)*$").matches(cleaned)) return null
        val parsed = com.example.ui.viewmodel.parseTurkishDecimalInput(cleaned)
        return parsed.takeIf { it >= 0.0 && it.isFinite() }
    }

    private fun isHeaderRow(parts: List<String>): Boolean {
        val trLocale = java.util.Locale.forLanguageTag("tr-TR")
        val headerTokens = setOf(
            "sıra", "sira", "no", "barkod", "barcode", "ürün kodu", "urun kodu", "malzeme",
            "ürün adı", "urun adi", "kategori", "reyon", "fiyat", "skt", "skt tarihi", "stok", "stok adet"
        )
        val matchCount = parts.count { it.trim().lowercase(trLocale) in headerTokens }
        if (matchCount >= 2) return true
        val first = parts.firstOrNull()?.trim()?.lowercase(trLocale).orEmpty()
        return first == "barkod" || first == "barcode" || first == "sıra"
    }

    fun parseLinesWithStats(lines: List<String>, existingKeys: Set<String>): CsvParseResult {
        val batchKeys = mutableSetOf<String>()
        val productsToInsert = mutableListOf<Product>()
        var skippedCount = 0
        var duplicateCount = 0

        for (rawLine in lines) {
            val line = rawLine.removePrefix("\uFEFF").trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            if (isGarbageText(line)) {
                skippedCount++
                continue
            }

            val delimiter = when {
                line.contains(';') -> ';'
                line.contains('\t') -> '\t'
                else -> ','
            }
            val parts = splitDelimitedLine(line, delimiter)
            if (isHeaderRow(parts)) {
                continue
            }
            if (parts.size < 2) {
                skippedCount++
                continue
            }

            // Standard 5-Column Format: Barkod;ÜrünKodu;ÜrünAdı;Fiyat;Kategori (skip if shifted/reyon-prefixed)
            val looksLikeStandard5Col = parts.size >= 5 &&
                !ProductDataHealer.isReyonOrRowNumber(parts[0]) &&
                !ProductDataHealer.is13DigitEan(parts[1]) &&
                ProductDataHealer.isProductName(parts[2])

            val resolvedProduct = if (looksLikeStandard5Col) {
                val rawBarkod = parts[0]
                val urunKodu = parts[1]
                val urunAdi = parts[2]
                val parsedPrice = parsePriceInput(parts[3])
                val explicitCategory = parts.getOrNull(4)?.trim().orEmpty()
                val finalCategory = if (explicitCategory.equals("Dolap", ignoreCase = true) ||
                    explicitCategory.equals("Gıda", ignoreCase = true)
                ) {
                    explicitCategory
                } else {
                    CategoryClassifier.classifyCategory(urunAdi)
                }

                val rawProd = Product(
                    barkod = rawBarkod.ifEmpty { urunKodu },
                    urunKodu = urunKodu.ifEmpty { "0000" },
                    urunAdi = urunAdi.uppercase(java.util.Locale.forLanguageTag("tr-TR")),
                    kategori = finalCategory,
                    sktTarihi = 0L,
                    stokAdedi = 0,
                    fiyat = parsedPrice
                )
                ProductDataHealer.autoHealProduct(rawProd)
            } else {
                // Try smart parsing (immune to shifted columns, Sıra No prefixes, and extra reyon IDs)
                val smartProduct = ProductDataHealer.smartParseProductRow(parts)
                if (smartProduct != null) {
                    smartProduct
                } else if (parts.size >= 3) {
                    val rawBarkod = parts[0]
                    val urunKodu = parts[1]
                    val urunAdi = parts[2]
                    val parsedPrice = if (parts.size >= 4) parsePriceInput(parts[3]) else null
                    val finalCategory = CategoryClassifier.classifyCategory(urunAdi)

                    val rawProd = Product(
                        barkod = rawBarkod.ifEmpty { urunKodu },
                        urunKodu = urunKodu.ifEmpty { "0000" },
                        urunAdi = urunAdi.uppercase(java.util.Locale.forLanguageTag("tr-TR")),
                        kategori = finalCategory,
                        sktTarihi = 0L,
                        stokAdedi = 0,
                        fiyat = parsedPrice
                    )
                    ProductDataHealer.autoHealProduct(rawProd)
                } else null
            }

            if (resolvedProduct != null &&
                resolvedProduct.barkod.isNotEmpty() &&
                resolvedProduct.urunAdi.isNotEmpty() &&
                !isGarbageText(resolvedProduct.barkod) &&
                !isGarbageText(resolvedProduct.urunAdi)
            ) {
                val trLocale = java.util.Locale.forLanguageTag("tr-TR")
                val itemKey = "${resolvedProduct.barkod.trim().lowercase(trLocale)}_${resolvedProduct.urunKodu.trim().lowercase(trLocale)}_${resolvedProduct.urunAdi.trim().lowercase(trLocale)}"
                if (!existingKeys.contains(itemKey) && !batchKeys.contains(itemKey)) {
                    batchKeys.add(itemKey)
                    productsToInsert.add(resolvedProduct)
                } else {
                    duplicateCount++
                }
            } else {
                skippedCount++
            }
        }
        return CsvParseResult(
            productsToInsert = productsToInsert,
            skippedLineCount = skippedCount,
            duplicateCount = duplicateCount
        )
    }

    fun parseLinesToProducts(lines: List<String>, existingKeys: Set<String>): List<Product> {
        return parseLinesWithStats(lines, existingKeys).productsToInsert
    }
}
