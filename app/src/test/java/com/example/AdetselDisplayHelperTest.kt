package com.example

import com.example.data.AdetselKayit
import com.example.data.Product
import com.example.ui.screens.adetsel.UNKNOWN_ADETSEL_PRODUCT_NAME
import com.example.ui.screens.adetsel.findDatabaseProductsForAdetselSearch
import com.example.ui.screens.adetsel.findStrictProductMatchByBarcodeOrCode
import com.example.ui.screens.adetsel.formatAdetselTimestamp
import com.example.ui.screens.adetsel.resolveAdetselDisplayName
import com.example.ui.screens.adetsel.resolveProductForAdetselSave
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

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
    fun strictBarcodeMatchRejectsPartialSubstringAndMatchesNormalizedExact() {
        val products = listOf(
            Product(
                id = 10,
                barkod = "08690504000123",
                urunKodu = "1001",
                urunAdi = "Ülker Çikolatalı Gofret",
                kategori = "Gıda",
                sktTarihi = 0L,
                stokAdedi = 5
            )
        )

        // Substring barcode must NOT match another product accidentally
        assertNull(findStrictProductMatchByBarcodeOrCode("869050", products))

        // Leading-zero normalized exact barcode MUST match
        val matched = findStrictProductMatchByBarcodeOrCode(" 8690504000123 ", products)
        assertNotNull(matched)
        assertEquals("Ülker Çikolatalı Gofret", matched?.urunAdi)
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

    @Test
    fun formatAdetselTimestampUsesNumericDateTimePattern() {
        val addedMillis = LocalDateTime.of(2026, 12, 4, 19, 39)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val kayit = AdetselKayit(
            id = 9,
            eklenmeTarihi = addedMillis,
            islemTarihi = 0L
        )
        assertEquals("04.12.2026 19:39", formatAdetselTimestamp(kayit))

        val updatedMillis = LocalDateTime.of(2026, 12, 4, 21, 5)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        assertEquals(
            "04.12.2026 21:05",
            formatAdetselTimestamp(kayit.copy(islemTarihi = updatedMillis))
        )
    }

    @Test
    fun matchesHyphenatedAndDelimitedProductCodesEvenWhenParsedAsShelfQr() {
        val products = listOf(
            Product(
                id = 61,
                barkod = "NO_BARCODE_61",
                urunKodu = "PRD-1024",
                urunAdi = "Sek Günlük Süt 1L",
                kategori = "Dolap",
                sktTarihi = 0L,
                stokAdedi = 8
            ),
            Product(
                id = 62,
                barkod = "12-3456",
                urunKodu = "12-3456",
                urunAdi = "İçim Yoğurt 500g",
                kategori = "Dolap",
                sktTarihi = 0L,
                stokAdedi = 3
            )
        )

        val matchedHyphen = findStrictProductMatchByBarcodeOrCode("PRD-1024", products)
        assertNotNull(matchedHyphen)
        assertEquals("Sek Günlük Süt 1L", matchedHyphen?.urunAdi)

        val matchedNumericHyphen = findStrictProductMatchByBarcodeOrCode("12-3456", products)
        assertNotNull(matchedNumericHyphen)
        assertEquals("İçim Yoğurt 500g", matchedNumericHyphen?.urunAdi)
    }

    @Test
    fun matchesExcelFloatScientificQuotedAndCompoundBarcodes() {
        val products = listOf(
            Product(
                id = 71,
                barkod = "\"8690504000123.0\"",
                urunKodu = "1001",
                urunAdi = "Ülker Çikolatalı Gofret",
                kategori = "Gıda",
                sktTarihi = 0L,
                stokAdedi = 10
            ),
            Product(
                id = 72,
                barkod = "8.690111222333E12",
                urunKodu = "1002",
                urunAdi = "Eti Cin",
                kategori = "Gıda",
                sktTarihi = 0L,
                stokAdedi = 4
            ),
            Product(
                id = 73,
                barkod = "8690444555666 / 8690777000111",
                urunKodu = "1003",
                urunAdi = "Torku Pötibör",
                kategori = "Gıda",
                sktTarihi = 0L,
                stokAdedi = 6
            )
        )

        assertEquals(
            "Ülker Çikolatalı Gofret",
            findStrictProductMatchByBarcodeOrCode("8690504000123", products)?.urunAdi
        )
        assertEquals(
            "Eti Cin",
            findStrictProductMatchByBarcodeOrCode("8690111222333", products)?.urunAdi
        )
        assertEquals(
            "Torku Pötibör",
            findStrictProductMatchByBarcodeOrCode("8690777000111", products)?.urunAdi
        )
    }

    @Test
    fun matchesScaleBarcodeAgainstBase5WithoutLeadingZeros() {
        val products = listOf(
            Product(
                id = 81,
                barkod = "NO_BARCODE_81",
                urunKodu = "456",
                urunAdi = "Dana Kıyma kg",
                kategori = "Et",
                sktTarihi = 0L,
                stokAdedi = 2
            )
        )

        val matched = findStrictProductMatchByBarcodeOrCode("2800456012503", products)
        assertNotNull(matched)
        assertEquals("Dana Kıyma kg", matched?.urunAdi)
    }

    @Test
    fun databaseSearchFoldsTurkishCharsAndDeduplicatesSktBatches() {
        val products = listOf(
            Product(id = 1, barkod = "8690100000001", urunKodu = "101", urunAdi = "Sütaş Tam Yağlı Süt 1L", kategori = "Dolap", sktTarihi = 100L, stokAdedi = 3),
            Product(id = 2, barkod = "8690100000001", urunKodu = "101", urunAdi = "Sütaş Tam Yağlı Süt 1L", kategori = "Dolap", sktTarihi = 200L, stokAdedi = 5),
            Product(id = 3, barkod = "8690100000001", urunKodu = "101", urunAdi = "Sütaş Tam Yağlı Süt 1L", kategori = "Dolap", sktTarihi = 300L, stokAdedi = 2),
            Product(id = 4, barkod = "8690100000002", urunKodu = "102", urunAdi = "İçim Yarım Yağlı Süt 1L", kategori = "Dolap", sktTarihi = 150L, stokAdedi = 4)
        )

        val results = findDatabaseProductsForAdetselSearch("sut", products)
        assertEquals(2, results.size)
        assertTrue(results.any { it.urunAdi == "Sütaş Tam Yağlı Süt 1L" })
        assertTrue(results.any { it.urunAdi == "İçim Yarım Yağlı Süt 1L" })

        val codeResults = findDatabaseProductsForAdetselSearch("08690100000002", products)
        assertEquals(1, codeResults.size)
        assertEquals("İçim Yarım Yağlı Süt 1L", codeResults.first().urunAdi)
    }

    @Test
    fun cachedIndexHandlesListChangesWithoutStaleResults() {
        val initial = listOf(
            Product(id = 101, barkod = "8690123456789", urunKodu = "901", urunAdi = "İlk Ürün", kategori = "Gıda", sktTarihi = 0L, stokAdedi = 2)
        )
        assertEquals("İlk Ürün", findStrictProductMatchByBarcodeOrCode("8690123456789", initial)?.urunAdi)

        val updated = listOf(
            Product(id = 101, barkod = "8690123456789", urunKodu = "901", urunAdi = "Güncel Ürün Adı", kategori = "Gıda", sktTarihi = 0L, stokAdedi = 5),
            Product(id = 102, barkod = "8690987654321", urunKodu = "902", urunAdi = "Yeni Eklenen Ürün", kategori = "Gıda", sktTarihi = 0L, stokAdedi = 3)
        )
        assertEquals("Güncel Ürün Adı", findStrictProductMatchByBarcodeOrCode("8690123456789", updated)?.urunAdi)
        assertEquals("Yeni Eklenen Ürün", findStrictProductMatchByBarcodeOrCode("8690987654321", updated)?.urunAdi)

        val kayit = AdetselKayit(id = 1, productId = 0, barkod = "8690123456789", urunKodu = "901", urunAdi = "")
        assertEquals("Güncel Ürün Adı", resolveAdetselDisplayName(kayit, updated))
    }

    @Test
    fun largeCatalogLookupAndSearchCompletesRapidlyViaIndex() {
        val catalog = (1..3000).map { i ->
            val barcodeSuffix = i.toString().padStart(6, '0')
            Product(
                id = i,
                barkod = "8690500$barcodeSuffix",
                urunKodu = "K$i",
                urunAdi = "Test Ürün $i Yoğurt",
                kategori = "Dolap",
                sktTarihi = i.toLong() * 1000L,
                stokAdedi = 10
            )
        }
        val records = (1..500).map { i ->
            val barcodeSuffix = (i * 5).toString().padStart(6, '0')
            AdetselKayit(
                id = i,
                productId = 0,
                barkod = "8690500$barcodeSuffix",
                urunKodu = "K${i * 5}",
                urunAdi = "ÜRÜN 8690500$barcodeSuffix",
                sayilanAdet = i
            )
        }

        val startNs = System.nanoTime()
        for (rec in records) {
            val expectedIndex = rec.id * 5
            assertEquals("Test Ürün $expectedIndex Yoğurt", resolveAdetselDisplayName(rec, catalog))
        }
        val match = findStrictProductMatchByBarcodeOrCode("08690500002999", catalog)
        assertEquals("Test Ürün 2999 Yoğurt", match?.urunAdi)

        val searchHits = findDatabaseProductsForAdetselSearch("yogurt 2999", catalog)
        assertEquals(1, searchHits.size)
        assertEquals(2999, searchHits.first().id)

        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
        assertTrue("Expected fast indexed lookups (< 2000ms), took ${elapsedMs}ms", elapsedMs < 2000L)
    }

    @Test
    fun computeAdetselSummaryCountsStatusesAndUnitsAccurately() {
        val pending = listOf(
            AdetselKayit(id = 1, urunAdi = "Ürün A", sayilanAdet = 4, yapildiMi = false),
            AdetselKayit(id = 2, urunAdi = "Ürün B", sayilanAdet = 0, yapildiMi = false)
        )
        val completed = listOf(
            AdetselKayit(id = 3, urunAdi = "Ürün C", sayilanAdet = 10, yapildiMi = true, sayimSonucu = "TAM", farkAdet = 0),
            AdetselKayit(id = 4, urunAdi = "Ürün D", sayilanAdet = 7, yapildiMi = true, sayimSonucu = "EKSIK", farkAdet = -2),
            AdetselKayit(id = 5, urunAdi = "Ürün E", sayilanAdet = 12, yapildiMi = true, sayimSonucu = "FAZLA", farkAdet = 3)
        )

        val stats = com.example.ui.screens.adetsel.computeAdetselSummary(pending, completed)
        assertEquals(2, stats.pendingCount)
        assertEquals(3, stats.completedCount)
        assertEquals(5, stats.totalCount)
        assertEquals(33, stats.totalCountedUnits)
        assertEquals(1, stats.tamCount)
        assertEquals(1, stats.eksikCount)
        assertEquals(1, stats.fazlaCount)
        assertEquals(0.6f, stats.completionFraction, 0.001f)
    }

    @Test
    fun resolveRecordsDisplayNamesAndCategoryFallbackWorkForExports() {
        val products = listOf(
            Product(id = 10, barkod = "8690111000222", urunKodu = "K10", urunAdi = "Pınar Süt 1L", kategori = "Dolap", sktTarihi = 0L, stokAdedi = 5)
        )
        val records = listOf(
            AdetselKayit(id = 1, productId = 0, barkod = "8690111000222", urunKodu = "", urunAdi = "ÜRÜN 8690111000222", kategori = "Genel", sayilanAdet = 6)
        )

        val resolved = com.example.ui.screens.adetsel.resolveRecordsDisplayNames(records, products)
        assertEquals("Pınar Süt 1L", resolved.first().urunAdi)
        assertEquals("Dolap", com.example.ui.screens.adetsel.resolveAdetselCategory(records.first(), products))

        val shareText = com.example.ui.screens.adetsel.buildAdetselShareText(records, products)
        assertTrue(shareText.contains("Pınar Süt 1L"))
        assertTrue(shareText.contains("Dolap"))
    }

    @Test
    fun filterAndSortAdetselRecordsOrdersByCategoryNameQtyAndDiscrepancy() {
        val products = listOf(
            Product(id = 1, barkod = "111", urunKodu = "111", urunAdi = "Zeytin", kategori = "Gıda", sktTarihi = 0L, stokAdedi = 2),
            Product(id = 2, barkod = "222", urunKodu = "222", urunAdi = "Ayran", kategori = "Dolap", sktTarihi = 0L, stokAdedi = 2),
            Product(id = 3, barkod = "333", urunKodu = "333", urunAdi = "Bisküvi", kategori = "Gıda", sktTarihi = 0L, stokAdedi = 2)
        )
        val r1 = AdetselKayit(id = 1, productId = 1, urunAdi = "Zeytin", kategori = "Gıda", yapildiMi = true, sayimSonucu = "TAM", farkAdet = 0, sayilanAdet = 5, islemTarihi = 100L)
        val r2 = AdetselKayit(id = 2, productId = 2, urunAdi = "Ayran", kategori = "Dolap", yapildiMi = true, sayimSonucu = "EKSIK", farkAdet = -4, sayilanAdet = 2, islemTarihi = 200L)
        val r3 = AdetselKayit(id = 3, productId = 3, urunAdi = "Bisküvi", kategori = "Gıda", yapildiMi = true, sayimSonucu = "FAZLA", farkAdet = 2, sayilanAdet = 15, islemTarihi = 300L)
        val all = listOf(r1, r2, r3)

        val gidaOnly = com.example.ui.screens.adetsel.filterAndSortAdetselRecords(
            records = all,
            selectedCategory = "Gıda",
            sortOption = com.example.ui.screens.adetsel.AdetselSortOption.NAME_ASC,
            allProducts = products
        )
        assertEquals(listOf("Bisküvi", "Zeytin"), gidaOnly.map { it.urunAdi })

        val byQty = com.example.ui.screens.adetsel.filterAndSortAdetselRecords(
            records = all,
            selectedCategory = "ALL",
            sortOption = com.example.ui.screens.adetsel.AdetselSortOption.QTY_DESC,
            allProducts = products
        )
        assertEquals(listOf(15, 5, 2), byQty.map { it.sayilanAdet })

        val discrepancyFirst = com.example.ui.screens.adetsel.filterAndSortAdetselRecords(
            records = all,
            selectedCategory = "ALL",
            sortOption = com.example.ui.screens.adetsel.AdetselSortOption.DISCREPANCY_FIRST,
            allProducts = products
        )
        assertEquals(listOf("Ayran", "Bisküvi", "Zeytin"), discrepancyFirst.map { it.urunAdi })
    }
}

