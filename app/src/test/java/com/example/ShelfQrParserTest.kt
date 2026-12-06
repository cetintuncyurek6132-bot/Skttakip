package com.example

import com.example.data.ShelfQrParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShelfQrParserTest {

    @Test
    fun parse_gs1WithExpiry_extractsGtinAndExpiryDate() {
        val data = ShelfQrParser.parse("(01)08690504005100(17)261231")
        assertTrue(data.isShelfQr)
        assertEquals("8690504005100", data.barcode)
        assertEquals("31/12/2026", data.expiryDateFormatted)
        assertNotNull(data.expiryDateMillis)
    }

    @Test
    fun parse_urlQueryFormat_extractsBarcodeCodeNameAndPrice() {
        val data = ShelfQrParser.parse("https://etiket.example.com/item?b=8690158124264&c=12003631&n=BEYAZ%20PEYNIR&p=129,90")
        assertTrue(data.isShelfQr)
        assertEquals("8690158124264", data.barcode)
        assertEquals("12003631", data.productCode)
        assertEquals("BEYAZ PEYNIR", data.productName)
        assertEquals(129.9, data.price ?: 0.0, 0.001)
    }

    @Test
    fun parse_pipeAndTurkishRetailHyphenFormats_extractFieldsCorrectly() {
        val pipeData = ShelfQrParser.parse("8690158124264|12003631|49,90 TL|SUT 1L")
        assertTrue(pipeData.isShelfQr)
        assertEquals("8690158124264", pipeData.barcode)
        assertEquals("12003631", pipeData.productCode)
        assertEquals(49.9, pipeData.price ?: 0.0, 0.001)

        val hyphenData = ShelfQrParser.parse("D724-8690504005100-16000491-28,50")
        assertTrue(hyphenData.isShelfQr)
        assertEquals("D724", hyphenData.storeCode)
        assertEquals("8690504005100", hyphenData.barcode)
        assertEquals("16000491", hyphenData.productCode)
        assertEquals(28.5, hyphenData.price ?: 0.0, 0.001)
    }

    @Test
    fun parse_scaleBarcodeAndPlainBarcode_distinguishedProperly() {
        val scaleData = ShelfQrParser.parse("2800456012503")
        assertTrue(scaleData.isScaleBarcode)
        assertFalse(scaleData.isShelfQr)
        assertEquals("2800456012503", scaleData.barcode)
        assertEquals("2800456", scaleData.productCode)

        val plainData = ShelfQrParser.parse("8690158124264")
        assertFalse(plainData.isScaleBarcode)
        assertFalse(plainData.isShelfQr)
        assertEquals("8690158124264", plainData.barcode)
    }
}
