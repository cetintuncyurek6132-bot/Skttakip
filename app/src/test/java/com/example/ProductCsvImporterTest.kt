package com.example

import com.example.util.ProductCsvImporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductCsvImporterTest {

    @Test
    fun parsePriceInput_acceptsTurkishAndDecimalFormats_rejectsNonNumeric() {
        assertEquals(1250.5, ProductCsvImporter.parsePriceInput("1.250,50 TL") ?: -1.0, 0.001)
        assertEquals(49.9, ProductCsvImporter.parsePriceInput("₺49,90") ?: -1.0, 0.001)
        assertEquals(12.5, ProductCsvImporter.parsePriceInput("12.50") ?: -1.0, 0.001)
        assertEquals(0.0, ProductCsvImporter.parsePriceInput("0") ?: -1.0, 0.001)
        assertNull(ProductCsvImporter.parsePriceInput(""))
        assertNull(ProductCsvImporter.parsePriceInput("Gıda"))
        assertNull(ProductCsvImporter.parsePriceInput("BEYAZ PEYNİR"))
        assertNull(ProductCsvImporter.parsePriceInput("-15.00"))
    }

    @Test
    fun splitDelimitedLine_preservesQuotedDelimitersAndEscapedQuotes() {
        val line = "8690000000001;12003631;\"SÜT; TAM YAĞLI \"\"1L\"\"\";49,90;Dolap"
        val parts = ProductCsvImporter.splitDelimitedLine(line, ';')
        assertEquals(5, parts.size)
        assertEquals("8690000000001", parts[0])
        assertEquals("12003631", parts[1])
        assertEquals("SÜT; TAM YAĞLI \"1L\"", parts[2])
        assertEquals("49,90", parts[3])
        assertEquals("Dolap", parts[4])
    }

    @Test
    fun parseLinesWithStats_preservesExplicitCategoryAndHandlesTsvAndDuplicates() {
        val lines = listOf(
            "Barkod\tÜrün Kodu\tÜrün Adı\tFiyat\tKategori",
            "8690158124264\t12003631\tTAZE KAŞAR 400G\t149,90\tDolap",
            "8690158124264\t12003631\tTAZE KAŞAR 400G\t149,90\tDolap",
            "8690504005100;16000491;KURU FASULYE 1KG;89,50;Gıda",
            "badline"
        )

        val result = ProductCsvImporter.parseLinesWithStats(lines, existingKeys = emptySet())
        assertEquals(2, result.productsToInsert.size)
        assertEquals(1, result.duplicateCount)
        assertEquals(1, result.skippedLineCount)

        val first = result.productsToInsert[0]
        assertEquals("8690158124264", first.barkod)
        assertEquals("12003631", first.urunKodu)
        assertEquals("Dolap", first.kategori)
        assertEquals(149.9, first.fiyat ?: 0.0, 0.001)

        val second = result.productsToInsert[1]
        assertEquals("Gıda", second.kategori)
        assertEquals(89.5, second.fiyat ?: 0.0, 0.001)
    }

    @Test
    fun parseLinesWithStats_handlesShiftedReyonColumnsViaDataHealer() {
        val lines = listOf(
            "Sıra;Barkod;Ürün Kodu;Ürün Adı",
            "53;8690158124264;12003631;BEYAZ PEYNİR 900 G TEKSÜT"
        )

        val result = ProductCsvImporter.parseLinesWithStats(lines, existingKeys = emptySet())
        assertEquals(1, result.productsToInsert.size)
        val product = result.productsToInsert.first()
        assertEquals("8690158124264", product.barkod)
        assertEquals("12003631", product.urunKodu)
        assertTrue(product.urunAdi.contains("BEYAZ PEYNİR"))
        assertEquals("Dolap", product.kategori)
    }
}
