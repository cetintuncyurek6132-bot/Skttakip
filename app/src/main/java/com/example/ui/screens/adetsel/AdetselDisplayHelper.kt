package com.example.ui.screens.adetsel

import com.example.data.AdetselKayit
import com.example.data.Product
import com.example.data.findMatchingProducts
import com.example.data.getDisplayBarcode
import com.example.data.getDisplayCode
import com.example.data.parseShelfQrPayload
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

internal fun barcodeEqualsNormalized(a: String, b: String): Boolean {
    val cleanA = a.trim()
    val cleanB = b.trim()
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
    val trimmed = rawName.trim()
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
    val trimmed = rawValue.trim()
    if (trimmed.isEmpty() || trimmed.startsWith("NO_BARCODE_")) return emptyList()
    val parsed = parseShelfQrPayload(trimmed)
    return buildList {
        add(trimmed)
        val parsedBarcode = parsed.barcode.trim()
        if (parsedBarcode.isNotEmpty() && !parsedBarcode.startsWith("NO_BARCODE_")) {
            add(parsedBarcode)
        }
        val parsedProductCode = parsed.productCode?.trim().orEmpty()
        if (parsedProductCode.isNotEmpty()) {
            add(parsedProductCode)
        }
    }.distinct()
}

private fun productMatchesCode(product: Product, code: String): Boolean {
    val productCandidates = listOf(
        product.barkod,
        product.getDisplayBarcode(),
        product.urunKodu,
        product.getDisplayCode()
    ).map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("NO_BARCODE_") }
        .distinct()

    return productCandidates.any { candidate -> barcodeEqualsNormalized(candidate, code) }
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
            val isShelfQr = parseShelfQrPayload(rawQuery).isShelfQr
            val isNumeric13 = !rawQuery.any { it.isLetter() } && rawQuery.count { it.isDigit() } == 13
            if (isShelfQr || isNumeric13) {
                val scaleOrQrMatch = pool.findMatchingProducts(rawQuery).firstOrNull()
                if (scaleOrQrMatch != null) return scaleOrQrMatch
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
    val matched = findMatchingRealNamedProduct(
        productId = product.id,
        barkod = product.barkod,
        urunKodu = product.urunKodu,
        urunAdi = product.urunAdi,
        allProducts = allProducts
    )

    val resolvedName = when {
        matched != null -> matched.urunAdi.trim()
        !isPlaceholderOrCodeName(product.urunAdi, product.barkod, product.urunKodu) -> product.urunAdi.trim()
        else -> ""
    }

    val resolvedBarcode = product.barkod.trim().ifBlank { matched?.barkod?.trim().orEmpty() }
    val resolvedCode = product.urunKodu.trim()
        .ifBlank { matched?.urunKodu?.trim().orEmpty() }
        .ifBlank { resolvedBarcode }

    return product.copy(
        id = if (product.id > 0) product.id else (matched?.id ?: 0),
        urunAdi = resolvedName,
        barkod = resolvedBarcode,
        urunKodu = resolvedCode,
        kategori = product.kategori.trim().ifBlank { matched?.kategori?.trim().orEmpty() }
    )
}
