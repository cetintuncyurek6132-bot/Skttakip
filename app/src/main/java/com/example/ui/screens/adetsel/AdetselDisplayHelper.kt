package com.example.ui.screens.adetsel

import com.example.data.AdetselKayit
import com.example.data.Product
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
        upper == "ÜRÜN" ||
        upper == "URUN" ||
        upper == "İSİMSİZ ÜRÜN" ||
        upper == "ISIMSIZ URUN" ||
        upper == "BİLİNMEYEN ÜRÜN" ||
        upper == "BILINMEYEN URUN"
    ) {
        return true
    }

    val cleanBarkod = barkod.trim()
    if (cleanBarkod.isNotBlank() &&
        !cleanBarkod.startsWith("NO_BARCODE_") &&
        trimmed.equals(cleanBarkod, ignoreCase = true)
    ) {
        return true
    }

    val cleanCode = urunKodu.trim()
    if (cleanCode.isNotBlank() && trimmed.equals(cleanCode, ignoreCase = true)) {
        return true
    }

    if (trimmed.all { it.isDigit() || it == '-' || it == '_' || it == ' ' || it == '.' }) {
        return true
    }

    return !trimmed.any { it.isLetter() }
}

private fun barcodeEqualsNormalized(a: String, b: String): Boolean {
    val cleanA = a.trim()
    val cleanB = b.trim()
    if (cleanA.isEmpty() || cleanB.isEmpty()) return false
    if (cleanA.equals(cleanB, ignoreCase = true)) return true

    val digitsA = cleanA.filter { it.isDigit() }
    val digitsB = cleanB.filter { it.isDigit() }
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
        else -> trimmed
    }
}

fun resolveAdetselDisplayName(
    kayit: AdetselKayit,
    allProducts: List<Product>
): String {
    if (!isPlaceholderOrCodeName(kayit.urunAdi, kayit.barkod, kayit.urunKodu)) {
        return kayit.urunAdi.trim().uppercase(TR_LOCALE)
    }

    val activePool = allProducts.filter { !it.isDeleted }.ifEmpty { allProducts }
    val validNamedPool = activePool.filter { p ->
        !isPlaceholderOrCodeName(p.urunAdi, p.barkod, p.urunKodu)
    }

    val matchedById = if (kayit.productId > 0) {
        validNamedPool.firstOrNull { it.id == kayit.productId }
    } else null

    val cleanBarkod = kayit.barkod.trim().takeIf { it.isNotBlank() && !it.startsWith("NO_BARCODE_") }
    val cleanCode = kayit.urunKodu.trim().takeIf { it.isNotBlank() }
    val embeddedCode = extractEmbeddedCodeFromName(kayit.urunAdi)
        .takeIf { it.isNotBlank() && !it.startsWith("NO_BARCODE_") }

    val matchedProduct = matchedById
        ?: cleanBarkod?.let { b ->
            validNamedPool.firstOrNull { p ->
                (!p.barkod.startsWith("NO_BARCODE_") && barcodeEqualsNormalized(p.barkod, b)) ||
                    barcodeEqualsNormalized(p.urunKodu, b)
            }
        }
        ?: cleanCode?.let { c ->
            validNamedPool.firstOrNull { p ->
                p.urunKodu.trim().equals(c, ignoreCase = true) ||
                    barcodeEqualsNormalized(p.urunKodu, c) ||
                    (!p.barkod.startsWith("NO_BARCODE_") && barcodeEqualsNormalized(p.barkod, c))
            }
        }
        ?: embeddedCode?.let { emb ->
            validNamedPool.firstOrNull { p ->
                (!p.barkod.startsWith("NO_BARCODE_") && barcodeEqualsNormalized(p.barkod, emb)) ||
                    p.urunKodu.trim().equals(emb, ignoreCase = true) ||
                    barcodeEqualsNormalized(p.urunKodu, emb)
            }
        }

    return matchedProduct?.urunAdi?.trim()?.uppercase(TR_LOCALE) ?: UNKNOWN_ADETSEL_PRODUCT_NAME
}
