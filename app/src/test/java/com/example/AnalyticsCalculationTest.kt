package com.example

import com.example.data.InventoryAuditEntity
import com.example.data.Product
import com.example.data.StockLog
import com.example.ui.screens.buildRevenueChartDataset
import com.example.ui.screens.computeFireAnalyticsSummary
import com.example.ui.screens.formatRevenueFullTl
import com.example.ui.screens.formatSignedDiffTl
import com.example.ui.screens.resolveAnalyticsMatchingProduct
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

class AnalyticsCalculationTest {

    private val testZone: ZoneId = ZoneId.of("Europe/Istanbul")
    private val trLocale: Locale = Locale.forLanguageTag("tr-TR")

    private fun millisFor(year: Int, month: Int, day: Int, hour: Int = 10): Long {
        return LocalDate.of(year, month, day)
            .atTime(hour, 0)
            .atZone(testZone)
            .toInstant()
            .toEpochMilli()
    }

    @Test
    fun singleRecordPerCategory_producesNonZeroDailySalesInKpiAndChart() {
        val dec1 = millisFor(2026, 12, 1)
        val dec5 = millisFor(2026, 12, 5)

        val audits = listOf(
            InventoryAuditEntity(
                id = 1,
                category = "GİDA",
                auditDateMillis = dec5,
                revenue = 15_000.0,
                fireCost = 150.0,
                createdAt = dec5,
                updatedAt = dec5
            ),
            InventoryAuditEntity(
                id = 2,
                category = "DOLAP",
                auditDateMillis = dec1,
                revenue = 40_000.0,
                fireCost = 400.0,
                createdAt = dec5,
                updatedAt = dec5
            )
        )

        val dataset = buildRevenueChartDataset(audits, zoneId = testZone, locale = trLocale)

        assertEquals(15_000.0, dataset.gidaKpi.dailyDiff ?: 0.0, 0.01)
        assertTrue(dataset.gidaKpi.isSingleRecordBaseline)
        assertEquals(10_000.0, dataset.dolapKpi.dailyDiff ?: 0.0, 0.01)
        assertEquals(4L, dataset.dolapKpi.daysBetween)

        assertEquals(1, dataset.dailySlots.size)
        assertEquals(15_000.0, dataset.dailySlots.first().gidaRevenue ?: 0.0, 0.01)
        assertEquals(10_000.0, dataset.dailySlots.first().dolapRevenue ?: 0.0, 0.01)
        assertTrue(dataset.dailyMaxAxisValue >= 15_000.0)
        assertEquals(2, dataset.historyItems.size)
        assertTrue(dataset.historyItems.all { (it.dailySales ?: 0.0) > 0.0 })
    }

    @Test
    fun multiRecordProgression_omitsZeroBaselineDotAndComputesIntervalDailySales() {
        val dec1 = millisFor(2026, 12, 1)
        val dec5 = millisFor(2026, 12, 5)

        val audits = listOf(
            InventoryAuditEntity(
                id = 1,
                category = "GIDA",
                auditDateMillis = dec1,
                revenue = 100_000.0,
                createdAt = dec1,
                updatedAt = dec1
            ),
            InventoryAuditEntity(
                id = 2,
                category = "GIDA",
                auditDateMillis = dec5,
                revenue = 140_000.0,
                createdAt = dec5,
                updatedAt = dec5
            )
        )

        val dataset = buildRevenueChartDataset(audits, zoneId = testZone, locale = trLocale)

        assertEquals(140_000.0, dataset.gidaKpi.latestRevenue, 0.01)
        assertEquals(10_000.0, dataset.gidaKpi.dailyDiff ?: 0.0, 0.01)
        assertEquals(4L, dataset.gidaKpi.daysBetween)

        assertEquals(2, dataset.totalSlots.size)
        // Baseline slot (dec1) must NOT plot a bogus 0.0 point on the daily sales chart
        assertEquals(1, dataset.dailySlots.size)
        assertEquals(10_000.0, dataset.dailySlots.first().gidaRevenue ?: 0.0, 0.01)
    }

    @Test
    fun mixedCustomAndLockedWeeklyEntry_preservesLatestWeeklyRevenueAndDailySales() {
        val nov16 = millisFor(2026, 11, 16)
        val nov30 = millisFor(2026, 11, 30)
        val dec6 = millisFor(2026, 12, 6)

        val audits = listOf(
            InventoryAuditEntity(
                id = 1,
                category = "GIDA",
                auditDateMillis = nov16,
                revenue = 100_000.0,
                createdAt = nov16,
                updatedAt = nov16
            ),
            InventoryAuditEntity(
                id = 2,
                category = "GIDA",
                auditDateMillis = nov30,
                revenue = 150_000.0,
                createdAt = nov30,
                updatedAt = nov30
            ),
            InventoryAuditEntity(
                id = 3,
                category = "GIDA",
                auditDateMillis = nov16,
                revenue = 210_000.0,
                createdAt = dec6,
                updatedAt = dec6
            )
        )

        val dataset = buildRevenueChartDataset(audits, zoneId = testZone, locale = trLocale)

        assertEquals(210_000.0, dataset.gidaKpi.latestRevenue, 0.01)
        assertEquals(10_000.0, dataset.gidaKpi.dailyDiff ?: 0.0, 0.01)
        assertEquals(2, dataset.dailySlots.size)
        assertEquals(10_000.0, dataset.dailySlots.last().gidaRevenue ?: 0.0, 0.01)
    }

    @Test
    fun newPeriodCycleReset_andContinuousExclusionWorkCorrectly() {
        val nov1 = millisFor(2026, 11, 1)
        val dec1 = millisFor(2026, 12, 1)
        val dec5 = millisFor(2026, 12, 5)

        val audits = listOf(
            InventoryAuditEntity(
                id = 1,
                category = "Gıda Dışı",
                auditDateMillis = nov1,
                revenue = 300_000.0,
                createdAt = nov1,
                updatedAt = nov1
            ),
            InventoryAuditEntity(
                id = 2,
                category = "Gıda Dışı",
                auditDateMillis = dec1,
                revenue = 40_000.0,
                createdAt = dec5,
                updatedAt = dec5
            ),
            InventoryAuditEntity(
                id = 3,
                category = "ET_TAVUK",
                auditDateMillis = dec5,
                revenue = 999_999.0,
                createdAt = dec5,
                updatedAt = dec5
            )
        )

        val dataset = buildRevenueChartDataset(audits, zoneId = testZone, locale = trLocale)

        assertEquals(40_000.0, dataset.gidaDisiKpi.latestRevenue, 0.01)
        assertEquals(10_000.0, dataset.gidaDisiKpi.dailyDiff ?: 0.0, 0.01)
        assertEquals(2, dataset.historyItems.size)
        assertEquals(0.0, dataset.gidaKpi.latestRevenue, 0.01)
    }

    @Test
    fun signedFormatting_neverOutputsPlusZero() {
        assertEquals("₺0", formatSignedDiffTl(0.0))
        assertEquals("₺0", formatRevenueFullTl(-100.0))
        assertEquals("+₺1.250", formatSignedDiffTl(1250.0))
        assertEquals("-₺750", formatSignedDiffTl(-750.0))
    }

    @Test
    fun fireAnalyticsSummary_fixesTrendArrowsZeroPctAndLeadingZeroBarcodes() {
        val todayMidnight = millisFor(2026, 12, 5, hour = 0)
        val products = listOf(
            Product(
                id = 1,
                barkod = "08690000123",
                urunKodu = "1001",
                urunAdi = "Süt 1L",
                kategori = "Dolap",
                sktTarihi = todayMidnight + (2 * 86400000L),
                stokAdedi = 5,
                fiyat = 40.0
            ),
            Product(
                id = 2,
                barkod = "86900009999",
                urunKodu = "1002",
                urunAdi = "Bisküvi",
                kategori = "Gıda",
                sktTarihi = todayMidnight - 86400000L,
                stokAdedi = 2,
                fiyat = 25.0
            )
        )

        val inPeriodTs = todayMidnight - (2 * 86400000L)
        val prevPeriodTs = todayMidnight - (40 * 86400000L)

        // Satış düştü (10 -> 5 = ↓ %50), Fire arttı (2 -> 4 = ↑ %100)
        val logs = listOf(
            StockLog(id = 1, barcode = "8690000123", productName = "Süt 1L", actionType = "SATIS", quantity = 5, sktDate = null, daysRemaining = null, timestamp = inPeriodTs),
            StockLog(id = 2, barcode = "86900009999", productName = "Bisküvi", actionType = "FIRE", quantity = 4, sktDate = null, daysRemaining = null, timestamp = inPeriodTs),
            StockLog(id = 3, barcode = "8690000123", productName = "Süt 1L", actionType = "SATIS", quantity = 10, sktDate = null, daysRemaining = null, timestamp = prevPeriodTs),
            StockLog(id = 4, barcode = "86900009999", productName = "Bisküvi", actionType = "FIRE", quantity = 2, sktDate = null, daysRemaining = null, timestamp = prevPeriodTs)
        )

        val summary = computeFireAnalyticsSummary(
            products = products,
            stockLogs = logs,
            selectedDays = 30,
            todayMidnight = todayMidnight
        )

        assertEquals(5, summary.totalSoldQty)
        assertEquals(4, summary.totalFiredQty)
        assertEquals("↓ %50", summary.soldTrendBadgeText)
        assertEquals("↑ %100", summary.fireTrendBadgeText)
        assertEquals(200.0, summary.savedRevenue, 0.01)
        assertEquals(100.0, summary.fireLossCost, 0.01)
        assertNotNull(resolveAnalyticsMatchingProduct(products, "8690000123", ""))

        // Eşit periyotta %0 dönmeli (%1 değil)
        val equalSummary = computeFireAnalyticsSummary(
            products = products,
            stockLogs = listOf(
                StockLog(id = 1, barcode = "8690000123", productName = "Süt 1L", actionType = "SATIS", quantity = 4, sktDate = null, daysRemaining = null, timestamp = inPeriodTs),
                StockLog(id = 2, barcode = "8690000123", productName = "Süt 1L", actionType = "SATIS", quantity = 4, sktDate = null, daysRemaining = null, timestamp = prevPeriodTs),
                StockLog(id = 3, barcode = "86900009999", productName = "Bisküvi", actionType = "FIRE", quantity = 3, sktDate = null, daysRemaining = null, timestamp = inPeriodTs),
                StockLog(id = 4, barcode = "86900009999", productName = "Bisküvi", actionType = "FIRE", quantity = 3, sktDate = null, daysRemaining = null, timestamp = prevPeriodTs)
            ),
            selectedDays = 30,
            todayMidnight = todayMidnight
        )
        assertEquals("%0", equalSummary.soldTrendBadgeText)
        assertEquals("%0", equalSummary.fireTrendBadgeText)
        assertNull(resolveAnalyticsMatchingProduct(products, "NO_BARCODE_999", "Yok"))
    }
}
