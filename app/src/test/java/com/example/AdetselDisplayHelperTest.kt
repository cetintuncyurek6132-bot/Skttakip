package com.example

import com.example.data.AdetselKayit
import com.example.data.Product
import com.example.ui.screens.adetsel.UNKNOWN_ADETSEL_PRODUCT_NAME
import com.example.ui.screens.adetsel.resolveAdetselDisplayName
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

        assertEquals("ÜLKER ÇİKOLATALI GOFRET", resolveAdetselDisplayName(kayit, products))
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

        assertEquals("ETİ BURÇAK BİSKÜVİ", resolveAdetselDisplayName(kayit, products))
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

        assertEquals("SÜTAŞ TAM YAĞLI SÜT 1L", resolveAdetselDisplayName(kayit, emptyList()))
    }
}
