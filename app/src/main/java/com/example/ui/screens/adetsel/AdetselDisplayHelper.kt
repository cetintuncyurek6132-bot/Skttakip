package com.example.ui.screens.adetsel

import com.example.data.AdetselKayit
import com.example.data.Product
import com.example.data.ShelfQrData
import com.example.data.getDisplayBarcode
import com.example.data.getDisplayCode
import com.example.data.normalizeForSearch
import com.example.data.parseShelfQrPayload
import com.example.util.SafeDateFormatter
import java.util.Locale

private val TR_LOCALE: Locale = Locale.forLanguageTag("tr-TR")
const val UNKNOWN_ADETSEL_PRODUCT_NAME = "Bilinmeyen Ürün"

private val SCIENTIFIC_NUMBER_REGEX = Regex("^[+-]?\\d+(?:[.,]\\d+)?[eE][+-]?\\d+$")
private val TRAILING_DECIMAL_ZEROS_REGEX = Regex("^(\\d+)[.,]0+$")
private val WHITESPACE_REGEX = Regex("\\s+")
private val COMPOUND_DELIMITERS = charArrayOf('/', ',', ';', '|', '\n', '\r')

internal fun isPlaceholderOrCodeName(
    rawName: String,
    barkod: String = "",
    urunKodu: String = ""
): Boolean {
    val trimmed = rawName.trim()
    if (trimmed.isEmpty()) return true

    // Fast length-14 check avoids full Locale uppercase on normal product names most of the time,
    // while still checking uppercase for short/prefix placeholder candidates cleanly.
    val upper = trimmed.uppercase(TR_LOCALE)
    if (upper.startsWith("ÜRÜN ") ||
        upper.startsWith("URUN ") ||
        upper.startsWith("ÜRÜN:") ||
        upper.startsWith("URUN:") ||
        upper == "ÜRÜN" ||
        upper == "URUN" ||
        upper == "İSİMSİZ ÜRÜN" ||
        upper == "ISIMSIZ URUN" ||
        upper == "BİLİNMEYEN ÜRÜN" ||
        upper == "BILINMEYEN URUN" ||
        upper.startsWith("BİLİNMEYEN ÜRÜN") ||
        upper.startsWith("BILINMEYEN URUN")
    ) {
        return true
    }

    val cleanBarkod = barkod.trim()
    if (cleanBarkod.isNotBlank() &&
        !cleanBarkod.startsWith("NO_BARCODE_") &&
        barcodeEqualsNormalized(trimmed, cleanBarkod)
    ) {
        return true
    }

    val cleanCode = urunKodu.trim()
    if (cleanCode.isNotBlank() && barcodeEqualsNormalized(trimmed, cleanCode)) {
        return true
    }

    if (trimmed.all { it.isDigit() || it == '-' || it == '_' || it == ' ' || it == '.' }) {
        return true
    }

    return !trimmed.any { it.isLetter() }
}

internal fun normalizeBarcodeToken(raw: String): String {
    if (raw.isEmpty()) return ""

    var needsHeavyCleaning = false
    for (i in raw.indices) {
        val c = raw[i]
        if (c == '\uFEFF' || c == '\u0000' || c == '\u001D' || c.code < 32 ||
            c == '"' || c == '\'' || c == '.' || c == ','
        ) {
            needsHeavyCleaning = true
            break
        }
    }
    if (!needsHeavyCleaning) {
        return raw.trim()
    }

    var cleaned = raw.trim()
        .removePrefix("\uFEFF")
        .replace("\u0000", "")
        .replace("\u001D", " ")
        .filterNot { it.code in 0..8 || it.code in 14..31 }
        .trim()

    while (cleaned.length >= 2 &&
        ((cleaned.startsWith("\"") && cleaned.endsWith("\"")) ||
            (cleaned.startsWith("'") && cleaned.endsWith("'")))
    ) {
        cleaned = cleaned.substring(1, cleaned.length - 1).trim()
    }

    if (SCIENTIFIC_NUMBER_REGEX.matches(cleaned)) {
        try {
            val plain = java.math.BigDecimal(cleaned.replace(',', '.'))
                .toPlainString()
            cleaned = plain
        } catch (_: Exception) {
            // Keep original if conversion fails
        }
    }

    TRAILING_DECIMAL_ZEROS_REGEX.matchEntire(cleaned)?.let { match ->
        cleaned = match.groupValues[1]
    }

    return cleaned.trim()
}

private fun extractDigitsFast(value: String): String {
    if (value.isEmpty()) return ""
    var allDigits = true
    for (i in value.indices) {
        if (!value[i].isDigit()) {
            allDigits = false
            break
        }
    }
    if (allDigits) return value
    return value.filter { it.isDigit() }
}

private fun compactBarcodeUpper(clean: String): String {
    val sb = StringBuilder(clean.length)
    for (i in clean.indices) {
        val c = clean[i]
        if (c != ' ' && c != '-') {
            sb.append(c)
        }
    }
    return sb.toString().uppercase(TR_LOCALE)
}

internal fun barcodeEqualsNormalized(a: String, b: String): Boolean {
    val cleanA = normalizeBarcodeToken(a)
    val cleanB = normalizeBarcodeToken(b)
    if (cleanA.isEmpty() || cleanB.isEmpty()) return false
    if (cleanA.equals(cleanB, ignoreCase = true)) return true

    val compactA = cleanA.replace(" ", "").replace("-", "")
    val compactB = cleanB.replace(" ", "").replace("-", "")
    if (compactA.isNotEmpty() && compactA.equals(compactB, ignoreCase = true)) return true

    val hasLettersA = compactA.any { it.isLetter() }
    val hasLettersB = compactB.any { it.isLetter() }
    if (hasLettersA || hasLettersB) return false

    val digitsA = extractDigitsFast(compactA)
    val digitsB = extractDigitsFast(compactB)
    if (digitsA.isEmpty() || digitsB.isEmpty()) return false
    if (digitsA == digitsB) return true

    val noZeroA = digitsA.trimStart('0')
    val noZeroB = digitsB.trimStart('0')
    if (noZeroA.isNotEmpty() && noZeroA == noZeroB) return true

    if (digitsA.length == 12 && digitsB == "0$digitsA") return true
    if (digitsB.length == 12 && digitsA == "0$digitsB") return true
    return false
}

private fun extractEmbeddedCodeFromName(rawName: String): String {
    val trimmed = normalizeBarcodeToken(rawName)
    if (trimmed.isEmpty()) return ""
    val upper = trimmed.uppercase(TR_LOCALE)
    return when {
        upper.startsWith("ÜRÜN ") -> trimmed.substring(5).trim()
        upper.startsWith("URUN ") -> trimmed.substring(5).trim()
        upper.startsWith("ÜRÜN:") -> trimmed.substring(5).trim()
        upper.startsWith("URUN:") -> trimmed.substring(5).trim()
        else -> trimmed
    }
}

private fun extractCandidateCodes(rawValue: String): List<String> {
    val trimmed = normalizeBarcodeToken(rawValue)
    if (trimmed.isEmpty() || trimmed.startsWith("NO_BARCODE_")) return emptyList()
    val parsed = parseShelfQrPayload(trimmed)
    return buildList(3) {
        val parsedBarcode = normalizeBarcodeToken(parsed.barcode)
        if (parsedBarcode.isNotEmpty() && !parsedBarcode.startsWith("NO_BARCODE_")) {
            add(parsedBarcode)
        }
        val parsedProductCode = parsed.productCode?.let { normalizeBarcodeToken(it) }.orEmpty()
        if (parsedProductCode.isNotEmpty() && parsedProductCode != parsedBarcode) {
            add(parsedProductCode)
        }
        if (trimmed !in this) {
            add(trimmed)
        }
    }
}

private fun expandProductFieldTokens(fieldValue: String): List<String> {
    val normalized = normalizeBarcodeToken(fieldValue)
    if (normalized.isEmpty() || normalized.startsWith("NO_BARCODE_")) return emptyList()
    var hasDelimiter = false
    for (i in normalized.indices) {
        val c = normalized[i]
        if (c == '/' || c == ',' || c == ';' || c == '|' || c == '\n' || c == '\r') {
            hasDelimiter = true
            break
        }
    }
    if (!hasDelimiter) {
        return listOf(normalized)
    }
    val splitParts = normalized.split(*COMPOUND_DELIMITERS)
    return buildList(splitParts.size + 1) {
        add(normalized)
        for (part in splitParts) {
            val cleanPart = normalizeBarcodeToken(part)
            if (cleanPart.isNotEmpty() && !cleanPart.startsWith("NO_BARCODE_") && cleanPart !in this) {
                add(cleanPart)
            }
        }
    }
}

private class IndexedProd(
    val product: Product,
    val priority: Int,
    val order: Int
)

private class SearchCatalogEntry(
    val product: Product,
    val searchBlob: String
)

private class ProductLookupBucket {
    val byId = HashMap<Int, IndexedProd>()
    val byCompactUpper = HashMap<String, IndexedProd>()
    val byNumericDigits = HashMap<String, IndexedProd>()
    val byNumericNoZero = HashMap<String, IndexedProd>()
    val byScalePrefix7 = HashMap<String, IndexedProd>()

    private fun putIfBetter(map: MutableMap<String, IndexedProd>, key: String, candidate: IndexedProd) {
        if (key.isEmpty()) return
        val existing = map[key]
        if (existing == null ||
            candidate.priority < existing.priority ||
            (candidate.priority == existing.priority && candidate.order < existing.order)
        ) {
            map[key] = candidate
        }
    }

    private fun putIdIfBetter(id: Int, candidate: IndexedProd) {
        if (id <= 0) return
        val existing = byId[id]
        if (existing == null ||
            candidate.priority < existing.priority ||
            (candidate.priority == existing.priority && candidate.order < existing.order)
        ) {
            byId[id] = candidate
        }
    }

    fun add(entry: IndexedProd, tokens: List<String>) {
        putIdIfBetter(entry.product.id, entry)
        for (tok in tokens) {
            val compactUpper = compactBarcodeUpper(tok)
            if (compactUpper.isNotEmpty()) {
                putIfBetter(byCompactUpper, compactUpper, entry)
                val hasLetters = compactUpper.any { it.isLetter() }
                if (!hasLetters) {
                    val digits = extractDigitsFast(compactUpper)
                    if (digits.isNotEmpty()) {
                        putIfBetter(byNumericDigits, digits, entry)
                        val noZero = digits.trimStart('0')
                        if (noZero.isNotEmpty()) {
                            putIfBetter(byNumericNoZero, noZero, entry)
                        }
                        if (digits.length >= 7) {
                            putIfBetter(byScalePrefix7, digits.substring(0, 7), entry)
                        }
                    }
                } else {
                    val digits = extractDigitsFast(compactUpper)
                    if (digits.length >= 7) {
                        putIfBetter(byScalePrefix7, digits.substring(0, 7), entry)
                    }
                }
            }
        }
    }

    fun findByCodeToken(code: String): IndexedProd? {
        val clean = normalizeBarcodeToken(code)
        if (clean.isEmpty()) return null
        val compactUpper = compactBarcodeUpper(clean)
        if (compactUpper.isEmpty()) return null

        var best: IndexedProd? = byCompactUpper[compactUpper]
        if (!compactUpper.any { it.isLetter() }) {
            val digits = extractDigitsFast(compactUpper)
            if (digits.isNotEmpty()) {
                best = pickBetter(best, byNumericDigits[digits])
                val noZero = digits.trimStart('0')
                if (noZero.isNotEmpty()) {
                    best = pickBetter(best, byNumericNoZero[noZero])
                }
                if (digits.length == 12) {
                    best = pickBetter(best, byNumericDigits["0$digits"])
                } else if (digits.length == 13 && digits.startsWith("0")) {
                    best = pickBetter(best, byNumericDigits[digits.substring(1)])
                }
            }
        }
        return best
    }

    fun findByScaleDigits(scaleDigits: String): IndexedProd? {
        if (scaleDigits.length != 13 || !scaleDigits.all { it.isDigit() }) return null
        val base7 = scaleDigits.substring(0, 7)
        val base7NoZero = base7.trimStart('0')
        val base5 = scaleDigits.substring(2, 7)
        val base5NoZero = base5.trimStart('0')

        var best: IndexedProd? = null
        best = pickBetter(best, byNumericDigits[scaleDigits])
        best = pickBetter(best, byNumericDigits[base7])
        if (base7NoZero.isNotEmpty()) {
            best = pickBetter(best, byNumericNoZero[base7NoZero])
        }
        best = pickBetter(best, byNumericDigits[base5])
        if (base5NoZero.isNotEmpty()) {
            best = pickBetter(best, byNumericNoZero[base5NoZero])
        }
        best = pickBetter(best, byNumericDigits["${base7}000000"])
        best = pickBetter(best, byScalePrefix7[base7])
        return best
    }

    companion object {
        fun pickBetter(a: IndexedProd?, b: IndexedProd?): IndexedProd? {
            if (a == null) return b
            if (b == null) return a
            return when {
                b.priority < a.priority -> b
                b.priority > a.priority -> a
                b.order < a.order -> b
                else -> a
            }
        }
    }
}

private class AdetselProductIndex(allProducts: List<Product>) {
    val isEmpty: Boolean = allProducts.isEmpty()
    val allBucket = ProductLookupBucket()
    val realNamedBucket = ProductLookupBucket()
    val dedupedSearchEntries: List<SearchCatalogEntry>

    init {
        if (allProducts.isNotEmpty()) {
            val catalogCandidates = ArrayList<Triple<Product, Boolean, Int>>(allProducts.size)
            for (i in allProducts.indices) {
                val p = allProducts[i]
                val isPlaceholder = isPlaceholderOrCodeName(p.urunAdi, p.barkod, p.urunKodu)
                val priority = (if (p.isDeleted) 2 else 0) + (if (isPlaceholder) 1 else 0)
                val entry = IndexedProd(p, priority, i)

                val tokens = buildProductTokens(p)
                allBucket.add(entry, tokens)
                if (!isPlaceholder) {
                    realNamedBucket.add(entry, tokens)
                }
                catalogCandidates.add(Triple(p, isPlaceholder, i))
            }

            catalogCandidates.sortWith(
                compareBy<Triple<Product, Boolean, Int>>(
                    { it.first.isDeleted },
                    { it.second },
                    { it.first.sktTarihi },
                    { it.third }
                )
            )

            val seenKeys = HashSet<String>(catalogCandidates.size)
            val entries = ArrayList<SearchCatalogEntry>(catalogCandidates.size)
            for ((prod, _, _) in catalogCandidates) {
                val dispBar = normalizeBarcodeToken(prod.getDisplayBarcode())
                    .takeIf { it.isNotEmpty() && !it.startsWith("NO_BARCODE_") }
                val dispCode = normalizeBarcodeToken(prod.getDisplayCode())
                val key = when {
                    dispBar != null -> "B:${extractDigitsFast(dispBar).trimStart('0').ifEmpty { dispBar.lowercase(TR_LOCALE) }}"
                    dispCode.isNotEmpty() -> "C:${dispCode.lowercase(TR_LOCALE)}"
                    prod.urunAdi.isNotBlank() -> "N:${prod.urunAdi.trim().lowercase(TR_LOCALE)}"
                    else -> "I:${prod.id}"
                }
                if (seenKeys.add(key)) {
                    val barcodePart = if (!prod.barkod.startsWith("NO_BARCODE_")) prod.barkod else ""
                    val blob = "${prod.urunAdi} $barcodePart ${prod.urunKodu} ${prod.kategori}".normalizeForSearch()
                    entries.add(SearchCatalogEntry(prod, blob))
                }
            }
            dedupedSearchEntries = entries
        } else {
            dedupedSearchEntries = emptyList()
        }
    }

    private fun buildProductTokens(p: Product): List<String> {
        val list = ArrayList<String>(6)
        fun appendField(rawField: String) {
            for (tok in expandProductFieldTokens(rawField)) {
                if (tok !in list) list.add(tok)
            }
        }
        appendField(p.barkod)
        val dispBar = p.getDisplayBarcode()
        if (dispBar != p.barkod) appendField(dispBar)
        appendField(p.urunKodu)
        val dispCode = p.getDisplayCode()
        if (dispCode != p.urunKodu) appendField(dispCode)
        return list
    }

    fun findStrictMatch(clean: String, qrData: ShelfQrData): Product? {
        if (isEmpty) return null

        val candidates = extractCandidateCodes(clean)
        val queryDigits = extractDigitsFast(normalizeBarcodeToken(qrData.barcode))
            .ifEmpty { extractDigitsFast(clean) }

        var bestPriority = Int.MAX_VALUE
        var bestStep = Int.MAX_VALUE
        var bestOrder = Int.MAX_VALUE
        var bestProduct: Product? = null

        fun consider(step: Int, found: IndexedProd?) {
            if (found == null) return
            if (found.priority < bestPriority ||
                (found.priority == bestPriority && (step < bestStep || (step == bestStep && found.order < bestOrder)))
            ) {
                bestPriority = found.priority
                bestStep = step
                bestOrder = found.order
                bestProduct = found.product
            }
        }

        if (qrData.isScaleBarcode) {
            consider(0, allBucket.findByScaleDigits(queryDigits))
        }

        val qrProductCode = qrData.productCode?.let { normalizeBarcodeToken(it) }.orEmpty()
        if (qrProductCode.isNotEmpty()) {
            consider(1, allBucket.findByCodeToken(qrProductCode))
        }

        val qrBarcode = normalizeBarcodeToken(qrData.barcode)
        if (qrBarcode.isNotEmpty() && !qrBarcode.startsWith("NO_BARCODE_")) {
            consider(2, allBucket.findByCodeToken(qrBarcode))
        }

        for (code in candidates) {
            consider(3, allBucket.findByCodeToken(code))
        }

        return bestProduct
    }

    fun findMatchingRealNamed(
        productId: Int,
        barkod: String,
        urunKodu: String,
        urunAdi: String
    ): Product? {
        if (isEmpty || realNamedBucket.byId.isEmpty() && realNamedBucket.byCompactUpper.isEmpty()) {
            return null
        }

        var bestPriority = Int.MAX_VALUE
        var bestStep = Int.MAX_VALUE
        var bestOrder = Int.MAX_VALUE
        var bestProduct: Product? = null

        fun consider(step: Int, found: IndexedProd?) {
            if (found == null) return
            if (found.priority < bestPriority ||
                (found.priority == bestPriority && (step < bestStep || (step == bestStep && found.order < bestOrder)))
            ) {
                bestPriority = found.priority
                bestStep = step
                bestOrder = found.order
                bestProduct = found.product
            }
        }

        if (productId > 0) {
            consider(0, realNamedBucket.byId[productId])
        }

        val barcodeCandidates = extractCandidateCodes(barkod)
        for (code in barcodeCandidates) {
            consider(1, realNamedBucket.findByCodeToken(code))
        }

        val codeCandidates = extractCandidateCodes(urunKodu)
        for (code in codeCandidates) {
            consider(2, realNamedBucket.findByCodeToken(code))
        }

        val embeddedCandidates = extractCandidateCodes(extractEmbeddedCodeFromName(urunAdi))
        for (code in embeddedCandidates) {
            consider(3, realNamedBucket.findByCodeToken(code))
        }

        if (bestProduct != null && bestPriority == 0) {
            return bestProduct
        }

        val allRaw = (barcodeCandidates + codeCandidates + embeddedCandidates).distinct()
        for (rawQuery in allRaw) {
            val qr = parseShelfQrPayload(rawQuery)
            if (qr.isScaleBarcode) {
                val digits = extractDigitsFast(qr.barcode)
                consider(4, realNamedBucket.findByScaleDigits(digits))
            }
        }

        return bestProduct
    }

    fun searchDatabaseProducts(clean: String): List<Product> {
        if (isEmpty || clean.isEmpty()) return emptyList()

        val qrData = parseShelfQrPayload(clean)
        val strictMatch = findStrictMatch(clean, qrData)

        // Check scale/QR/exact code match via O(1) index first (preserves priority over substring search)
        val queryBarcode = qrData.barcode.trim()
        val queryDigits = extractDigitsFast(queryBarcode)
        val rawDigits = extractDigitsFast(clean)
        val looksLikeScale = qrData.isScaleBarcode ||
            (queryDigits.length == 13 && (queryDigits.startsWith("20") || queryDigits.startsWith("21") ||
                queryDigits.startsWith("22") || queryDigits.startsWith("23") || queryDigits.startsWith("24") ||
                queryDigits.startsWith("27") || queryDigits.startsWith("28") || queryDigits.startsWith("29")))

        if (looksLikeScale) {
            val scaleDigits = if (queryDigits.length == 13) queryDigits else rawDigits
            val scaleHit = allBucket.findByScaleDigits(scaleDigits)?.product
            if (scaleHit != null) {
                return if (strictMatch != null && strictMatch.id != scaleHit.id) {
                    listOf(strictMatch, scaleHit)
                } else {
                    listOf(strictMatch ?: scaleHit)
                }
            }
        }

        if (strictMatch != null) {
            if (qrData.isShelfQr || (!clean.any { it.isLetter() } && clean.length >= 8)) {
                return listOf(strictMatch)
            }
        }

        if (qrData.isShelfQr && strictMatch == null) {
            return emptyList()
        }

        val qNorm = clean.normalizeForSearch()
        val qBarcodeNorm = queryBarcode.takeIf { it.isNotBlank() && it != clean }?.normalizeForSearch().orEmpty()
        val qCodeNorm = qrData.productCode?.trim()?.takeIf { it.isNotBlank() && it != clean }?.normalizeForSearch().orEmpty()
        val qTokens = if (qNorm.indexOf(' ') >= 0) {
            qNorm.split(WHITESPACE_REGEX).filter { it.isNotBlank() }
        } else {
            emptyList()
        }

        val results = ArrayList<Product>(32)
        val addedKeys = HashSet<Int>(32)
        if (strictMatch != null) {
            results.add(strictMatch)
            addedKeys.add(System.identityHashCode(strictMatch))
        }

        for (entry in dedupedSearchEntries) {
            val blob = entry.searchBlob
            val matched = (qNorm.isNotEmpty() && (blob.contains(qNorm) ||
                (qTokens.isNotEmpty() && qTokens.all { blob.contains(it) }))) ||
                (qBarcodeNorm.isNotEmpty() && blob.contains(qBarcodeNorm)) ||
                (qCodeNorm.isNotEmpty() && blob.contains(qCodeNorm))

            if (matched && addedKeys.add(System.identityHashCode(entry.product))) {
                results.add(entry.product)
            }
        }

        return results
    }
}

private class CachedProductIndexEntry(
    val source: List<Product>,
    val size: Int,
    val sig: Int,
    val index: AdetselProductIndex
)

private val EMPTY_PRODUCT_INDEX = AdetselProductIndex(emptyList())

@Volatile
private var cachedIndexEntry: CachedProductIndexEntry? = null

private fun computeQuickListSig(list: List<Product>): Int {
    if (list.isEmpty()) return 0
    return System.identityHashCode(list.first()) * 31 + System.identityHashCode(list.last())
}

private fun getProductIndex(allProducts: List<Product>): AdetselProductIndex {
    if (allProducts.isEmpty()) return EMPTY_PRODUCT_INDEX
    val size = allProducts.size
    val sig = computeQuickListSig(allProducts)
    val current = cachedIndexEntry
    if (current != null &&
        current.source === allProducts &&
        current.size == size &&
        current.sig == sig
    ) {
        return current.index
    }
    val built = AdetselProductIndex(allProducts)
    cachedIndexEntry = CachedProductIndexEntry(
        source = allProducts,
        size = size,
        sig = sig,
        index = built
    )
    return built
}

/**
 * Strictly matches a scanned barcode or shelf QR payload against [allProducts]
 * using exact, trimmed, leading-zero normalized, compound-split, or scale-barcode equality.
 * Never performs loose substring (`contains`) matching so scanning an unknown barcode
 * can never return a different product by mistake.
 */
fun findStrictProductMatchByBarcodeOrCode(
    rawInput: String,
    allProducts: List<Product>
): Product? {
    if (allProducts.isEmpty()) return null
    val clean = normalizeBarcodeToken(rawInput)
    if (clean.isEmpty()) return null
    val qrData = parseShelfQrPayload(clean)
    return getProductIndex(allProducts).findStrictMatch(clean, qrData)
}

/**
 * Searches [allProducts] for Sayım screen & Quick Count search bars:
 * 1. Exact/normalized barcode or code match via [findStrictProductMatchByBarcodeOrCode]
 * 2. Turkish-normalized text & token matching across pre-normalized catalog entries
 * Deduplicates multiple SKT batches of the same product while preferring active, real-named items.
 */
fun findDatabaseProductsForAdetselSearch(
    rawQuery: String,
    allProducts: List<Product>
): List<Product> {
    val clean = normalizeBarcodeToken(rawQuery)
    if (clean.isEmpty() || allProducts.isEmpty()) return emptyList()
    return getProductIndex(allProducts).searchDatabaseProducts(clean)
}

fun findMatchingRealNamedProduct(
    productId: Int,
    barkod: String,
    urunKodu: String,
    urunAdi: String,
    allProducts: List<Product>
): Product? {
    if (allProducts.isEmpty()) return null
    return getProductIndex(allProducts).findMatchingRealNamed(
        productId = productId,
        barkod = barkod,
        urunKodu = urunKodu,
        urunAdi = urunAdi
    )
}

fun resolveAdetselDisplayName(
    kayit: AdetselKayit,
    allProducts: List<Product>
): String {
    if (!isPlaceholderOrCodeName(kayit.urunAdi, kayit.barkod, kayit.urunKodu)) {
        return kayit.urunAdi.trim()
    }

    val matchedProduct = findMatchingRealNamedProduct(
        productId = kayit.productId,
        barkod = kayit.barkod,
        urunKodu = kayit.urunKodu,
        urunAdi = kayit.urunAdi,
        allProducts = allProducts
    )

    return matchedProduct?.urunAdi?.trim()?.takeIf { it.isNotEmpty() } ?: UNKNOWN_ADETSEL_PRODUCT_NAME
}

fun resolveProductDisplayName(
    product: Product,
    allProducts: List<Product>
): String {
    if (!isPlaceholderOrCodeName(product.urunAdi, product.barkod, product.urunKodu)) {
        return product.urunAdi.trim()
    }

    val matchedProduct = findMatchingRealNamedProduct(
        productId = product.id,
        barkod = product.barkod,
        urunKodu = product.urunKodu,
        urunAdi = product.urunAdi,
        allProducts = allProducts
    )

    return matchedProduct?.urunAdi?.trim()?.takeIf { it.isNotEmpty() } ?: UNKNOWN_ADETSEL_PRODUCT_NAME
}

fun resolveProductForAdetselSave(
    product: Product,
    allProducts: List<Product>
): Product {
    val strictMatch = findMatchingRealNamedProduct(
        productId = product.id,
        barkod = product.barkod,
        urunKodu = product.urunKodu,
        urunAdi = product.urunAdi,
        allProducts = allProducts
    ) ?: listOf(product.barkod, product.urunKodu)
        .firstNotNullOfOrNull { code ->
            if (code.isBlank() || code.startsWith("NO_BARCODE_")) null
            else findStrictProductMatchByBarcodeOrCode(code, allProducts)
        }

    val resolvedName = when {
        strictMatch != null && !isPlaceholderOrCodeName(strictMatch.urunAdi, strictMatch.barkod, strictMatch.urunKodu) ->
            strictMatch.urunAdi.trim()
        !isPlaceholderOrCodeName(product.urunAdi, product.barkod, product.urunKodu) ->
            product.urunAdi.trim()
        else -> ""
    }

    val resolvedBarcode = product.barkod.trim().ifBlank { strictMatch?.barkod?.trim().orEmpty() }
    val resolvedCode = product.urunKodu.trim()
        .ifBlank { strictMatch?.urunKodu?.trim().orEmpty() }
        .ifBlank { resolvedBarcode }

    return product.copy(
        id = if (product.id > 0) product.id else (strictMatch?.id ?: 0),
        urunAdi = resolvedName,
        barkod = resolvedBarcode,
        urunKodu = resolvedCode,
        kategori = product.kategori.trim().ifBlank { strictMatch?.kategori?.trim().orEmpty() }
    )
}

fun formatAdetselTimestamp(kayit: AdetselKayit): String {
    val ts = when {
        kayit.islemTarihi > 0L -> kayit.islemTarihi
        kayit.eklenmeTarihi > 0L -> kayit.eklenmeTarihi
        else -> 0L
    }
    return if (ts > 0L) SafeDateFormatter.numericDateTime(ts) else "-"
}

fun deduplicateYapilacakRecords(records: List<AdetselKayit>): List<AdetselKayit> {
    if (records.size <= 1) return records
    return records.distinctBy { item ->
        val cleanBar = normalizeBarcodeToken(item.barkod)
        val cleanCode = normalizeBarcodeToken(item.urunKodu)
        when {
            cleanBar.isNotEmpty() && !cleanBar.startsWith("NO_BARCODE_") -> {
                val noZero = extractDigitsFast(cleanBar).trimStart('0')
                if (noZero.isNotEmpty()) "B:$noZero" else "B:${cleanBar.uppercase(TR_LOCALE)}"
            }
            cleanCode.isNotEmpty() -> {
                val noZero = extractDigitsFast(cleanCode).trimStart('0')
                if (noZero.isNotEmpty()) "K:$noZero" else "K:${cleanCode.uppercase(TR_LOCALE)}"
            }
            item.productId > 0 -> "P:${item.productId}"
            else -> "N:${item.urunAdi.trim().lowercase(TR_LOCALE)}"
        }
    }
}

enum class AdetselSortOption(val label: String) {
    RECENT("En Yeni"),
    NAME_ASC("A-Z"),
    QTY_DESC("Adet ↓"),
    DISCREPANCY_FIRST("Farklılar Önce")
}

data class AdetselSummaryStats(
    val pendingCount: Int,
    val completedCount: Int,
    val totalCount: Int,
    val totalCountedUnits: Int,
    val tamCount: Int,
    val eksikCount: Int,
    val fazlaCount: Int,
    val completionFraction: Float
)

fun resolveRecordsDisplayNames(
    records: List<AdetselKayit>,
    allProducts: List<Product>
): List<AdetselKayit> {
    if (records.isEmpty()) return records
    return records.map { rec ->
        val resolved = resolveAdetselDisplayName(rec, allProducts)
        if (resolved != UNKNOWN_ADETSEL_PRODUCT_NAME && resolved != rec.urunAdi) {
            rec.copy(urunAdi = resolved)
        } else {
            rec
        }
    }
}

fun computeAdetselSummary(
    yapilacak: List<AdetselKayit>,
    yapildi: List<AdetselKayit>
): AdetselSummaryStats {
    val pendingCount = yapilacak.size
    val completedCount = yapildi.size
    val totalCount = pendingCount + completedCount
    val totalUnits = yapilacak.sumOf { it.sayilanAdet.coerceAtLeast(0) } +
        yapildi.sumOf { it.sayilanAdet.coerceAtLeast(0) }
    val tamCount = yapildi.count { it.sayimSonucu == "TAM" || (it.sayimSonucu.isBlank() && it.farkAdet == 0) }
    val eksikCount = yapildi.count { it.sayimSonucu == "EKSIK" }
    val fazlaCount = yapildi.count { it.sayimSonucu == "FAZLA" }
    val fraction = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f
    return AdetselSummaryStats(
        pendingCount = pendingCount,
        completedCount = completedCount,
        totalCount = totalCount,
        totalCountedUnits = totalUnits,
        tamCount = tamCount,
        eksikCount = eksikCount,
        fazlaCount = fazlaCount,
        completionFraction = fraction
    )
}

fun resolveAdetselCategory(kayit: AdetselKayit, allProducts: List<Product>): String {
    val direct = kayit.kategori.trim()
    if (direct.isNotBlank() && !direct.equals("Genel", ignoreCase = true)) {
        return direct
    }
    val matched = findMatchingRealNamedProduct(
        productId = kayit.productId,
        barkod = kayit.barkod,
        urunKodu = kayit.urunKodu,
        urunAdi = kayit.urunAdi,
        allProducts = allProducts
    )
    return matched?.kategori?.trim()?.takeIf { it.isNotBlank() } ?: direct.ifBlank { "Genel" }
}

fun filterAndSortAdetselRecords(
    records: List<AdetselKayit>,
    selectedCategory: String,
    sortOption: AdetselSortOption,
    allProducts: List<Product>
): List<AdetselKayit> {
    val categoryFiltered = if (selectedCategory == "ALL") {
        records
    } else {
        records.filter { resolveAdetselCategory(it, allProducts).equals(selectedCategory, ignoreCase = true) }
    }

    return when (sortOption) {
        AdetselSortOption.RECENT -> categoryFiltered.sortedByDescending {
            maxOf(it.islemTarihi, it.eklenmeTarihi)
        }
        AdetselSortOption.NAME_ASC -> categoryFiltered.sortedBy {
            resolveAdetselDisplayName(it, allProducts).lowercase(TR_LOCALE)
        }
        AdetselSortOption.QTY_DESC -> categoryFiltered.sortedByDescending {
            it.sayilanAdet
        }
        AdetselSortOption.DISCREPANCY_FIRST -> categoryFiltered.sortedWith(
            compareByDescending<AdetselKayit> { it.sayimSonucu == "EKSIK" || it.sayimSonucu == "FAZLA" }
                .thenByDescending { kotlin.math.abs(it.farkAdet) }
                .thenByDescending { maxOf(it.islemTarihi, it.eklenmeTarihi) }
        )
    }
}

fun buildAdetselShareText(
    records: List<AdetselKayit>,
    allProducts: List<Product>
): String {
    val sdf = java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", TR_LOCALE)
    val dateStr = sdf.format(java.util.Date())
    return buildString {
        append("📋 *MAĞAZA ADETSEL SAYIM RAPORU*\n")
        append("📅 Tarih: $dateStr\n")
        val tamCount = records.count { it.yapildiMi && it.farkAdet == 0 }
        val fazlaCount = records.count { it.yapildiMi && it.farkAdet > 0 }
        val eksikCount = records.count { it.yapildiMi && it.farkAdet < 0 }
        append("📊 Toplam: ${records.size} Ürün | Tam: $tamCount | Fazla: $fazlaCount | Eksik: $eksikCount\n\n")

        records.forEachIndexed { index, r ->
            val emoji = when {
                !r.yapildiMi -> "⏳"
                r.farkAdet == 0 -> "✅"
                r.farkAdet > 0 -> "➕"
                else -> "🔻"
            }
            val statusText = when {
                !r.yapildiMi -> "Bekliyor"
                r.farkAdet == 0 -> "Tam (0 Fark)"
                r.farkAdet > 0 -> "+${r.farkAdet} Fazla"
                else -> "${r.farkAdet} Eksik"
            }
            val shareName = resolveAdetselDisplayName(r, allProducts)
            val category = resolveAdetselCategory(r, allProducts)
            append("${index + 1}. $emoji *$shareName*\n")
            append("   • Kod: ${r.getDisplayCode()} | Reyon: $category | Durum: $statusText\n")
            val sayilanText = if (r.yapildiMi || r.sayilanAdet > 0) "${r.sayilanAdet} Adet" else "Sayılmadı"
            append("   • Sistem: ${r.beklenenAdet} Adet | Sayılan: $sayilanText")
            if (r.notlar.isNotBlank()) {
                append(" | Not: ${r.notlar}")
            }
            append("\n\n")
        }
    }
}


