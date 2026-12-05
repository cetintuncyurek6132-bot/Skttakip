package com.example.ui.screens.adetsel

import com.example.data.AdetselKayit
import com.example.data.Product
import com.example.data.findMatchingProducts
import com.example.data.getDisplayBarcode
import com.example.data.getDisplayCode
import com.example.data.parseShelfQrPayload
import com.example.util.SafeDateFormatter
import java.util.Locale

private val TR_LOCALE: Locale = Locale.forLanguageTag("tr-TR")
const val UNKNOWN_ADETSEL_PRODUCT_NAME = "Bilinmeyen Ürün"

internal fun isPlaceholderOrCodeName(
    rawName: String,
    barkod: String = "",
    urunKodu: String = ""
): Boolean {
    val trimmed = rawName.trim()
    if (trimmed.isEmpty()) return true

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

private val SCIENTIFIC_NUMBER_REGEX = Regex("^[+-]?\\d+(?:[.,]\\d+)?[eE][+-]?\\d+$")
private val TRAILING_DECIMAL_ZEROS_REGEX = Regex("^(\\d+)[.,]0+$")
private val COMPOUND_DELIMITERS = charArrayOf('/', ',', ';', '|', '\n', '\r')

internal fun normalizeBarcodeToken(raw: String): String {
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

    val digitsA = compactA.filter { it.isDigit() }
    val digitsB = compactB.filter { it.isDigit() }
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
    return buildList {
        val parsedBarcode = normalizeBarcodeToken(parsed.barcode)
        if (parsedBarcode.isNotEmpty() && !parsedBarcode.startsWith("NO_BARCODE_")) {
            add(parsedBarcode)
        }
        val parsedProductCode = parsed.productCode?.let { normalizeBarcodeToken(it) }.orEmpty()
        if (parsedProductCode.isNotEmpty()) {
            add(parsedProductCode)
        }
        // Always retain the normalized raw value too so hyphenated/delimited DB codes (e.g. PRD-1024) are never lost.
        add(trimmed)
    }.distinct()
}

private fun expandProductFieldTokens(fieldValue: String): List<String> {
    val normalized = normalizeBarcodeToken(fieldValue)
    if (normalized.isEmpty() || normalized.startsWith("NO_BARCODE_")) return emptyList()
    val splitParts = normalized.split(*COMPOUND_DELIMITERS)
        .map { normalizeBarcodeToken(it) }
        .filter { it.isNotEmpty() && !it.startsWith("NO_BARCODE_") }
    return (listOf(normalized) + splitParts).distinct()
}

private fun productMatchesCode(product: Product, code: String): Boolean {
    val productCandidates = listOf(
        product.barkod,
        product.getDisplayBarcode(),
        product.urunKodu,
        product.getDisplayCode()
    ).flatMap { expandProductFieldTokens(it) }
        .distinct()

    return productCandidates.any { candidate -> barcodeEqualsNormalized(candidate, code) }
}

private fun findScaleBarcodeMatch(pool: List<Product>, scaleDigits: String): Product? {
    if (scaleDigits.length != 13 || !scaleDigits.all { it.isDigit() }) return null
    val base7 = scaleDigits.substring(0, 7)
    val base7NoZero = base7.trimStart('0')
    val base5 = scaleDigits.substring(2, 7)
    val base5NoZero = base5.trimStart('0')
    return pool.firstOrNull { p ->
        val tokens = (expandProductFieldTokens(p.barkod) +
            expandProductFieldTokens(p.getDisplayBarcode()) +
            expandProductFieldTokens(p.urunKodu) +
            expandProductFieldTokens(p.getDisplayCode()))
            .distinct()

        tokens.any { tok ->
            val digits = tok.filter { it.isDigit() }
            if (digits.isEmpty()) return@any false
            val noZero = digits.trimStart('0')
            digits == scaleDigits ||
                digits == base7 ||
                (base7NoZero.isNotEmpty() && noZero == base7NoZero) ||
                digits == base5 ||
                (base5NoZero.isNotEmpty() && noZero == base5NoZero) ||
                digits == "${base7}000000" ||
                digits.startsWith(base7)
        }
    }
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
    val candidates = extractCandidateCodes(clean)
    val queryDigits = normalizeBarcodeToken(qrData.barcode).filter { it.isDigit() }
        .ifEmpty { clean.filter { it.isDigit() } }

    val activeRealNamed = allProducts.filter { !it.isDeleted && !isPlaceholderOrCodeName(it.urunAdi, it.barkod, it.urunKodu) }
    val activeAll = allProducts.filter { !it.isDeleted }
    val allRealNamed = allProducts.filter { !isPlaceholderOrCodeName(it.urunAdi, it.barkod, it.urunKodu) }
    val searchPools = listOf(activeRealNamed, activeAll, allRealNamed, allProducts)
        .filter { it.isNotEmpty() }
        .distinct()

    for (pool in searchPools) {
        if (qrData.isScaleBarcode) {
            findScaleBarcodeMatch(pool, queryDigits)?.let { return it }
        }

        val qrProductCode = qrData.productCode?.let { normalizeBarcodeToken(it) }.orEmpty()
        if (qrProductCode.isNotEmpty()) {
            pool.firstOrNull { p -> productMatchesCode(p, qrProductCode) }?.let { return it }
        }

        val qrBarcode = normalizeBarcodeToken(qrData.barcode)
        if (qrBarcode.isNotEmpty() && !qrBarcode.startsWith("NO_BARCODE_")) {
            pool.firstOrNull { p -> productMatchesCode(p, qrBarcode) }?.let { return it }
        }

        for (code in candidates) {
            pool.firstOrNull { p -> productMatchesCode(p, code) }?.let { return it }
        }
    }

    return null
}

/**
 * Searches [allProducts] for Sayım screen & Quick Count search bars:
 * 1. Exact/normalized barcode or code match via [findStrictProductMatchByBarcodeOrCode]
 * 2. Turkish-normalized text & token matching via [com.example.data.findMatchingProducts]
 * Deduplicates multiple SKT batches of the same product while preferring active, real-named items.
 */
fun findDatabaseProductsForAdetselSearch(
    rawQuery: String,
    allProducts: List<Product>
): List<Product> {
    val clean = normalizeBarcodeToken(rawQuery)
    if (clean.isEmpty() || allProducts.isEmpty()) return emptyList()

    val strictMatch = findStrictProductMatchByBarcodeOrCode(clean, allProducts)
    val textMatches = allProducts.findMatchingProducts(clean)

    val combined = buildList {
        if (strictMatch != null) add(strictMatch)
        addAll(textMatches)
    }
    if (combined.isEmpty()) return emptyList()

    val prioritized = combined.sortedWith(
        compareBy<Product>(
            { it.isDeleted },
            { isPlaceholderOrCodeName(it.urunAdi, it.barkod, it.urunKodu) },
            { it.sktTarihi }
        )
    )

    val seenKeys = mutableSetOf<String>()
    return buildList {
        for (prod in prioritized) {
            val dispBar = normalizeBarcodeToken(prod.getDisplayBarcode())
                .takeIf { it.isNotEmpty() && !it.startsWith("NO_BARCODE_") }
            val dispCode = normalizeBarcodeToken(prod.getDisplayCode())
            val key = when {
                dispBar != null -> "B:${dispBar.filter { it.isDigit() }.trimStart('0').ifEmpty { dispBar.lowercase(TR_LOCALE) }}"
                dispCode.isNotEmpty() -> "C:${dispCode.lowercase(TR_LOCALE)}"
                prod.urunAdi.isNotBlank() -> "N:${prod.urunAdi.trim().lowercase(TR_LOCALE)}"
                else -> "I:${prod.id}"
            }
            if (seenKeys.add(key)) {
                add(prod)
            }
        }
    }
}

fun findMatchingRealNamedProduct(
    productId: Int,
    barkod: String,
    urunKodu: String,
    urunAdi: String,
    allProducts: List<Product>
): Product? {
    if (allProducts.isEmpty()) return null

    val allRealNamed = allProducts.filter { p ->
        !isPlaceholderOrCodeName(p.urunAdi, p.barkod, p.urunKodu)
    }
    if (allRealNamed.isEmpty()) return null

    val activeRealNamed = allRealNamed.filter { !it.isDeleted }
    val searchPools = if (activeRealNamed.isNotEmpty() && activeRealNamed.size < allRealNamed.size) {
        listOf(activeRealNamed, allRealNamed)
    } else {
        listOf(allRealNamed)
    }

    val barcodeCandidates = extractCandidateCodes(barkod)
    val codeCandidates = extractCandidateCodes(urunKodu)
    val embeddedCandidates = extractCandidateCodes(extractEmbeddedCodeFromName(urunAdi))

    for (pool in searchPools) {
        if (productId > 0) {
            pool.firstOrNull { it.id == productId }?.let { return it }
        }

        for (code in barcodeCandidates) {
            pool.firstOrNull { p -> productMatchesCode(p, code) }?.let { return it }
        }

        for (code in codeCandidates) {
            pool.firstOrNull { p -> productMatchesCode(p, code) }?.let { return it }
        }

        for (code in embeddedCandidates) {
            pool.firstOrNull { p -> productMatchesCode(p, code) }?.let { return it }
        }

        for (rawQuery in (barcodeCandidates + codeCandidates + embeddedCandidates).distinct()) {
            val qr = parseShelfQrPayload(rawQuery)
            if (qr.isScaleBarcode) {
                val digits = qr.barcode.filter { it.isDigit() }
                findScaleBarcodeMatch(pool, digits)?.let { return it }
            }
        }
    }

    return null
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
