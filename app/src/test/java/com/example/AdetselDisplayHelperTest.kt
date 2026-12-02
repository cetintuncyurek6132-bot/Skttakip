package com.example

import com.example.data.AdetselKayit
import com.example.data.Product
import com.example.ui.screens.adetsel.UNKNOWN_ADETSEL_PRODUCT_NAME
import com.example.ui.screens.adetsel.resolveAdetselDisplayName
import com.example.ui.screens.adetsel.resolveProductForAdetselSave
import org.junit.Assert.assertEquals
import org.junit.Test

class AdetselDisplayHelperTest {

    @Test
    fun resolvesRealNameWhenUrunAdiIsUrunBarcodePlaceholder() {
        val products = listOf(
            Product(
                id = 10,
                barkod = "8690504000123",
                urunKodu = "1001",
                urunAdi = "Ülker Çikolatalı Gofret",
                kategori = "Gıda",
                sktTarihi = 0L,
                stokAdedi = 5
            )
        )
        val kayit = AdetselKayit(
            id = 1,
            productId = 0,
            barkod = "8690504000123",
            urunKodu = "1001",
            urunAdi = "ÜRÜN 8690504000123",
            sayilanAdet = 16
        )

        assertEquals("Ülker Çikolatalı Gofret", resolveAdetselDisplayName(kayit, products))
    }

    @Test
    fun resolvesRealNameWhenLeadingZeroOrWhitespaceDiffers() {
        val products = listOf(
            Product(
                id = 15,
                barkod = "08690504000999",
                urunKodu = "1099",
                urunAdi = "Torku Banada 400g",
                kategori = "Gıda",
                sktTarihi = 0L,
                stokAdedi = 4
            )
        )
        val kayit = AdetselKayit(
            id = 5,
            productId = 0,
            barkod = " 8690504000999 ",
            urunKodu = "",
            urunAdi = UNKNOWN_ADETSEL_PRODUCT_NAME,
            sayilanAdet = 7
        )

        assertEquals("Torku Banada 400g", resolveAdetselDisplayName(kayit, products))
    }

    @Test
    fun resolvesRealNameWhenUrunAdiIsBlankAndMatchesByUrunKodu() {
        val products = listOf(
            Product(
                id = 20,
                barkod = "NO_BARCODE_20",
                urunKodu = "445566",
                urunAdi = "Eti Burçak Bisküvi",
                kategori = "Gıda",
                sktTarihi = 0L,
                stokAdedi = 3
            )
        )
        val kayit = AdetselKayit(
            id = 2,
            productId = 0,
            barkod = "",
            urunKodu = "445566",
            urunAdi = "   ",
            sayilanAdet = 8
        )

        assertEquals("Eti Burçak Bisküvi", resolveAdetselDisplayName(kayit, products))
    }

    @Test
    fun doesNotFalselyMatchDifferentAlphanumericCodesWithSameDigits() {
        val products = listOf(
            Product(
                id = 30,
                barkod = "",
                urunKodu = "A12",
                urunAdi = "Yanlış Eşleşmemeli",
                kategori = "Genel",
                sktTarihi = 0L,
                stokAdedi = 1
            )
        )
        val kayit = AdetselKayit(
            id = 6,
            productId = 0,
            barkod = "",
            urunKodu = "B12",
            urunAdi = "",
            sayilanAdet = 1
        )

        assertEquals(UNKNOWN_ADETSEL_PRODUCT_NAME, resolveAdetselDisplayName(kayit, products))
    }

    @Test
    fun returnsBilinmeyenUrunWhenNoProductMatchesAndNameIsPlaceholder() {
        val products = listOf(
            Product(
                id = 10,
                barkod = "8690504000123",
                urunKodu = "1001",
                urunAdi = "ÜRÜN 8690504000123",
                kategori = "Gıda",
                sktTarihi = 0L,
                stokAdedi = 5
            )
        )
        val kayit = AdetselKayit(
            id = 3,
            productId = 0,
            barkod = "8690999999999",
            urunKodu = "8690999999999",
            urunAdi = "ÜRÜN 8690999999999",
            sayilanAdet = 2
        )

        assertEquals(UNKNOWN_ADETSEL_PRODUCT_NAME, resolveAdetselDisplayName(kayit, products))
    }

    @Test
    fun keepsValidRealProductNameOnRecord() {
        val kayit = AdetselKayit(
            id = 4,
            productId = 0,
            barkod = "8690111222333",
            urunKodu = "2002",
            urunAdi = "Sütaş Tam Yağlı Süt 1L",
            sayilanAdet = 12
        )

        assertEquals("Sütaş Tam Yağlı Süt 1L", resolveAdetselDisplayName(kayit, emptyList()))
    }

    @Test
    fun resolveProductForAdetselSaveResolvesNameAndPreservesCodesWhenUnknown() {
        val products = listOf(
            Product(
                id = 50,
                barkod = "8690777888999",
                urunKodu = "5050",
                urunAdi = "Pınar Labne 180g",
                kategori = "Dolap",
                sktTarihi = 0L,
                stokAdedi = 6
            )
        )

        val matchedInput = Product(
            barkod = "08690777888999",
            urunKodu = "",
            urunAdi = "Ürün 8690777888999",
            kategori = "",
            sktTarihi = 0L,
            stokAdedi = 0
        )
        val resolvedKnown = resolveProductForAdetselSave(matchedInput, products)
        assertEquals("Pınar Labne 180g", resolvedKnown.urunAdi)
        assertEquals("08690777888999", resolvedKnown.barkod)

        val unknownInput = Product(
            barkod = "8690000111222",
            urunKodu = "8690000111222",
            urunAdi = "ÜRÜN 8690000111222",
            kategori = "Genel",
            sktTarihi = 0L,
            stokAdedi = 0
        )
        val resolvedUnknown = resolveProductForAdetselSave(unknownInput, products)
        assertEquals("", resolvedUnknown.urunAdi)
        assertEquals("8690000111222", resolvedUnknown.barkod)
        assertEquals("8690000111222", resolvedUnknown.urunKodu)
    }
}
