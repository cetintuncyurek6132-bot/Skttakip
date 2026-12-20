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

        // Giriş günü (05 Ara) hariç tamamlanan günlere dağıtılmalı:
        // DOLAP: 01–04 Ara (4 gün x 10.000), GIDA: 04 Ara (1 gün x 15.000)
        assertEquals(4, dataset.dailySlots.size)
        assertEquals(listOf("01 Ara", "02 Ara", "03 Ara", "04 Ara"), dataset.dailySlots.map { it.shortLabel })
        assertEquals(15_000.0, dataset.dailySlots.last().gidaRevenue ?: 0.0, 0.01)
        assertEquals(10_000.0, dataset.dailySlots.last().dolapRevenue ?: 0.0, 0.01)
        assertEquals(null, dataset.dailySlots.first().gidaRevenue)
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
        // 01 Ara -> 05 Ara = 4 tamamlanmış satış günü: 01, 02, 03, 04 Ara (05 Ara hariç!)
        assertEquals(4, dataset.dailySlots.size)
        assertEquals(listOf("01 Ara", "02 Ara", "03 Ara", "04 Ara"), dataset.dailySlots.map { it.shortLabel })
        assertTrue(dataset.dailySlots.all { kotlin.math.abs((it.gidaRevenue ?: 0.0) - 10_000.0) < 0.01 })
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
        // 16 Kas -> 06 Ara arası 20 tamamlanmış satış günü (06 Ara hariç, son gün 05 Ara)
        assertEquals(20, dataset.dailySlots.size)
        assertEquals("05 Ara", dataset.dailySlots.last().shortLabel)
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

    @Test
    fun consecutiveUnchangedCumulativeSnapshot_andSameDayConsolidation_doNotDropDailySalesToZero() {
        val nov15 = millisFor(2026, 11, 15)
        val nov26 = millisFor(2026, 11, 26)
        val dec5 = millisFor(2026, 12, 5, hour = 14)
        val dec6Morning = millisFor(2026, 12, 6, hour = 10)
        val dec6Evening = millisFor(2026, 12, 6, hour = 17)

        val audits = listOf(
            // GIDA: 15 Kas -> 26 Kas -> 05 Ara (3.320.895) -> 06 Ara (tekrar 3.320.895)
            InventoryAuditEntity(id = 1, category = "GIDA", auditDateMillis = nov15, revenue = 2_484_895.0, createdAt = nov15, updatedAt = nov15),
            InventoryAuditEntity(id = 2, category = "GIDA", auditDateMillis = nov15, revenue = 2_924_895.0, createdAt = nov26, updatedAt = nov26),
            InventoryAuditEntity(id = 3, category = "GIDA", auditDateMillis = nov15, revenue = 3_320_895.0, createdAt = dec5, updatedAt = dec5),
            InventoryAuditEntity(id = 4, category = "GIDA", auditDateMillis = nov15, revenue = 3_320_895.0, createdAt = dec6Evening, updatedAt = dec6Evening),
            // DOLAP: aynı gün içinde iki kayıt (10:00 ve 17:00)
            InventoryAuditEntity(id = 5, category = "DOLAP", auditDateMillis = nov15, revenue = 250_000.0, createdAt = nov26, updatedAt = nov26),
            InventoryAuditEntity(id = 6, category = "DOLAP", auditDateMillis = nov15, revenue = 340_000.0, createdAt = dec5, updatedAt = dec5),
            InventoryAuditEntity(id = 7, category = "DOLAP", auditDateMillis = nov15, revenue = 350_000.0, createdAt = dec6Morning, updatedAt = dec6Morning),
            InventoryAuditEntity(id = 8, category = "DOLAP", auditDateMillis = nov15, revenue = 356_619.0, createdAt = dec6Evening, updatedAt = dec6Evening),
            // GIDA DIŞI: iki gün üst üste aynı kümülatif ciro (05 Ara ve 06 Ara)
            InventoryAuditEntity(id = 9, category = "GIDA DIŞI", auditDateMillis = nov15, revenue = 700_000.0, createdAt = nov26, updatedAt = nov26),
            InventoryAuditEntity(id = 10, category = "GIDA DIŞI", auditDateMillis = nov15, revenue = 929_747.0, createdAt = dec5, updatedAt = dec5),
            InventoryAuditEntity(id = 11, category = "GIDA DIŞI", auditDateMillis = nov15, revenue = 929_747.0, createdAt = dec6Evening, updatedAt = dec6Evening)
        )

        val dataset = buildRevenueChartDataset(audits, zoneId = testZone, locale = trLocale)

        // GIDA: 26 Kas -> 06 Ara = 10 gün, (3.320.895 - 2.924.895) / 10 = 39.600 TL/gün (0 değil!)
        assertEquals(3_320_895.0, dataset.gidaKpi.latestRevenue, 0.01)
        assertEquals(10L, dataset.gidaKpi.daysBetween)
        assertEquals(39_600.0, dataset.gidaKpi.dailyDiff ?: 0.0, 0.01)

        // DOLAP: 06 Ara tek günde konsolide olmalı -> 356.619 - 340.000 = 16.619 TL/gün
        assertEquals(356_619.0, dataset.dolapKpi.latestRevenue, 0.01)
        assertEquals(1L, dataset.dolapKpi.daysBetween)
        assertEquals(16_619.0, dataset.dolapKpi.dailyDiff ?: 0.0, 0.01)

        // GIDA DIŞI: 26 Kas -> 06 Ara = 10 gün, (929.747 - 700.000) / 10 = 22.974.7 TL/gün (0 değil!)
        assertEquals(929_747.0, dataset.gidaDisiKpi.latestRevenue, 0.01)
        assertEquals(10L, dataset.gidaDisiKpi.daysBetween)
        assertEquals(22_974.7, dataset.gidaDisiKpi.dailyDiff ?: 0.0, 0.01)

        // Grafik son nokta (05 Ara; 06 Ara cirosu ertesi gün çıkar) hiçbir kategoride 0'a çakılmamalı
        val lastDailySlot = dataset.dailySlots.last()
        assertEquals("05 Ara", lastDailySlot.shortLabel)
        assertEquals(39_600.0, lastDailySlot.gidaRevenue ?: 0.0, 0.01)
        assertEquals(16_619.0, lastDailySlot.dolapRevenue ?: 0.0, 0.01)
        assertEquals(22_974.7, lastDailySlot.gidaDisiRevenue ?: 0.0, 0.01)
    }

    @Test
    fun cycleResetWithLockedAuditDate_doesNotProduceNegativeDailySales() {
        val nov15 = millisFor(2026, 11, 15)
        val nov25 = millisFor(2026, 11, 25)
        val dec6 = millisFor(2026, 12, 6)

        val audits = listOf(
            InventoryAuditEntity(id = 1, category = "GIDA", auditDateMillis = nov15, revenue = 1_000_000.0, createdAt = nov15, updatedAt = nov15),
            InventoryAuditEntity(id = 2, category = "GIDA", auditDateMillis = nov15, revenue = 1_500_000.0, createdAt = nov25, updatedAt = nov25),
            InventoryAuditEntity(id = 3, category = "GIDA", auditDateMillis = dec6, revenue = 42_000.0, createdAt = dec6, updatedAt = dec6)
        )

        val dataset = buildRevenueChartDataset(audits, zoneId = testZone, locale = trLocale)
        assertEquals(42_000.0, dataset.gidaKpi.latestRevenue, 0.01)
        assertEquals(42_000.0, dataset.gidaKpi.dailyDiff ?: 0.0, 0.01)
        assertTrue(dataset.gidaKpi.isSingleRecordBaseline)
    }

    @Test
    fun turkishDecimalInputParsing_handlesThousandsDotsAndCommas() {
        assertEquals(3_320_895.0, com.example.ui.viewmodel.parseTurkishDecimalInput("3.320.895", true), 0.001)
        assertEquals(3_320_895.5, com.example.ui.viewmodel.parseTurkishDecimalInput("3.320.895,50", true), 0.001)
        assertEquals(500_000.0, com.example.ui.viewmodel.parseTurkishDecimalInput("500.000", true), 0.001)
        assertEquals(1.5, com.example.ui.viewmodel.parseTurkishDecimalInput("1,5", false), 0.001)
        assertEquals(1.25, com.example.ui.viewmodel.parseTurkishDecimalInput("1.25", false), 0.001)
        assertEquals(0.0, com.example.ui.viewmodel.parseTurkishDecimalInput("invalid", true), 0.001)
    }

    @Test
    fun trailingZeroRevenueFireOnlyRecord_doesNotZeroOutDailySales() {
        val dec1 = millisFor(2026, 12, 1)
        val dec5 = millisFor(2026, 12, 5)
        val dec6 = millisFor(2026, 12, 6)

        val audits = listOf(
            InventoryAuditEntity(id = 1, category = "GIDA", auditDateMillis = dec1, revenue = 100_000.0, fireCost = 100.0, createdAt = dec1, updatedAt = dec1),
            InventoryAuditEntity(id = 2, category = "GIDA", auditDateMillis = dec5, revenue = 140_000.0, fireCost = 150.0, createdAt = dec5, updatedAt = dec5),
            InventoryAuditEntity(id = 3, category = "GIDA", auditDateMillis = dec6, revenue = 0.0, fireCost = 200.0, createdAt = dec6, updatedAt = dec6)
        )

        val dataset = buildRevenueChartDataset(audits, zoneId = testZone, locale = trLocale)

        assertEquals(140_000.0, dataset.gidaKpi.latestRevenue, 0.01)
        assertEquals(10_000.0, dataset.gidaKpi.dailyDiff ?: 0.0, 0.01)
        // 01 Ara -> 05 Ara = 4 tamamlanmış gün: 01–04 Ara
        assertEquals(4, dataset.dailySlots.size)
        assertEquals("04 Ara", dataset.dailySlots.last().shortLabel)
        assertEquals(10_000.0, dataset.dailySlots.last().gidaRevenue ?: 0.0, 0.01)
    }

    @Test
    fun cycleResetScreenshot2Scenario_marksResetSegmentsAndComputesAccurateDailySales() {
        val nov15 = millisFor(2026, 11, 15)
        val dec4 = millisFor(2026, 12, 4)
        val dec6 = millisFor(2026, 12, 6)
        val dec19 = millisFor(2026, 12, 19)
        val dec20 = millisFor(2026, 12, 20)

        val audits = listOf(
            // GIDA: eski döngü 3.3M -> yeni döngü 100K -> 431.868 -> 469.791 (+37.923/gün)
            InventoryAuditEntity(id = 1, category = "GIDA", auditDateMillis = nov15, revenue = 2_500_000.0, createdAt = nov15, updatedAt = nov15),
            InventoryAuditEntity(id = 2, category = "GIDA", auditDateMillis = nov15, revenue = 3_320_000.0, createdAt = dec4, updatedAt = dec4),
            InventoryAuditEntity(id = 3, category = "GIDA", auditDateMillis = dec6, revenue = 100_000.0, createdAt = dec6, updatedAt = dec6),
            InventoryAuditEntity(id = 4, category = "GIDA", auditDateMillis = dec6, revenue = 431_868.0, createdAt = dec19, updatedAt = dec19),
            InventoryAuditEntity(id = 5, category = "GIDA", auditDateMillis = dec6, revenue = 469_791.0, createdAt = dec20, updatedAt = dec20),
            // DOLAP: eski döngü 360K -> yeni döngü 15K -> 154.412 -> 168.405 (+13.993/gün)
            InventoryAuditEntity(id = 6, category = "DOLAP", auditDateMillis = nov15, revenue = 360_000.0, createdAt = dec4, updatedAt = dec4),
            InventoryAuditEntity(id = 7, category = "DOLAP", auditDateMillis = dec6, revenue = 15_000.0, createdAt = dec6, updatedAt = dec6),
            InventoryAuditEntity(id = 8, category = "DOLAP", auditDateMillis = dec6, revenue = 154_412.0, createdAt = dec19, updatedAt = dec19),
            InventoryAuditEntity(id = 9, category = "DOLAP", auditDateMillis = dec6, revenue = 168_405.0, createdAt = dec20, updatedAt = dec20),
            // GIDA DIŞI: sıfırlama yok, kesintisiz yükseliş
            InventoryAuditEntity(id = 10, category = "GIDA DIŞI", auditDateMillis = nov15, revenue = 500_000.0, createdAt = nov15, updatedAt = nov15),
            InventoryAuditEntity(id = 11, category = "GIDA DIŞI", auditDateMillis = nov15, revenue = 930_000.0, createdAt = dec4, updatedAt = dec4),
            InventoryAuditEntity(id = 12, category = "GIDA DIŞI", auditDateMillis = nov15, revenue = 1_193_925.0, createdAt = dec19, updatedAt = dec19),
            InventoryAuditEntity(id = 13, category = "GIDA DIŞI", auditDateMillis = nov15, revenue = 1_215_262.0, createdAt = dec20, updatedAt = dec20)
        )

        val dataset = buildRevenueChartDataset(audits, zoneId = testZone, locale = trLocale)

        assertTrue(dataset.hasAnyCycleReset)
        assertNotNull(dataset.latestCycleResetTimestamp)

        // Grafik slotlarında 06 Ara sıfırlama olarak işaretlenmeli (Gıda ve Dolap için true, Gıda Dışı için false)
        val dec6Slot = dataset.totalSlots.first { it.shortLabel == "06 Ara" }
        assertTrue(dec6Slot.gidaIsReset)
        assertTrue(dec6Slot.dolapIsReset)
        assertTrue(!dec6Slot.gidaDisiIsReset)

        // Günlük satış rakamları KPI ve geçmişle birebir aynı olmalı
        assertEquals(37_923.0, dataset.gidaKpi.dailyDiff ?: 0.0, 0.01)
        assertEquals(13_993.0, dataset.dolapKpi.dailyDiff ?: 0.0, 0.01)
        assertEquals(21_337.0, dataset.gidaDisiKpi.dailyDiff ?: 0.0, 0.01)

        val latestGidaHistory = dataset.historyItems.first { it.audit.id == 5 }
        assertEquals(37_923.0, latestGidaHistory.dailySales ?: 0.0, 0.01)
    }

    @Test
    fun smallDownwardTypoCorrection_doesNotTriggerFalseCycleResetSpike() {
        val nov15 = millisFor(2026, 11, 15)
        val dec5 = millisFor(2026, 12, 5)
        val dec6 = millisFor(2026, 12, 6)

        val audits = listOf(
            InventoryAuditEntity(id = 1, category = "GIDA", auditDateMillis = nov15, revenue = 2_500_000.0, createdAt = nov15, updatedAt = nov15),
            InventoryAuditEntity(id = 2, category = "GIDA", auditDateMillis = nov15, revenue = 3_320_895.0, createdAt = dec5, updatedAt = dec5),
            // Küçük düzeltme: 10.000 TL geri alındı -> +3.310.895 gibi sahte sıçrama olmamalı!
            InventoryAuditEntity(id = 3, category = "GIDA", auditDateMillis = nov15, revenue = 3_310_895.0, createdAt = dec6, updatedAt = dec6)
        )

        val dataset = buildRevenueChartDataset(audits, zoneId = testZone, locale = trLocale)

        assertTrue(!dataset.hasAnyCycleReset)
        assertEquals(-10_000.0, dataset.gidaKpi.dailyDiff ?: 0.0, 0.01)
        assertEquals(-10_000.0, dataset.dailySlots.last().gidaRevenue ?: 0.0, 0.01)
    }

    @Test
    fun cycleResetWithStaleLockedOldAuditDate_doesNotDivideByOldCycleDays() {
        val nov15 = millisFor(2026, 11, 15)
        val dec4 = millisFor(2026, 12, 4)
        val dec6 = millisFor(2026, 12, 6)

        val audits = listOf(
            InventoryAuditEntity(id = 1, category = "GIDA", auditDateMillis = nov15, revenue = 3_300_000.0, createdAt = dec4, updatedAt = dec4),
            // Eski döngüden kilitli kalan nov15 tarihiyle başlayan yeni dönem kaydı (42.000 TL)
            InventoryAuditEntity(id = 2, category = "GIDA", auditDateMillis = nov15, revenue = 42_000.0, createdAt = dec6, updatedAt = dec6)
        )

        val dataset = buildRevenueChartDataset(audits, zoneId = testZone, locale = trLocale)

        assertTrue(dataset.hasAnyCycleReset)
        assertEquals(42_000.0, dataset.gidaKpi.dailyDiff ?: 0.0, 0.01)
        assertEquals(1L, dataset.gidaKpi.daysBetween)
    }

    @Test
    fun fireAnalyticsSummary_mergesNoBarcodeLogsByNameAndPrefersActiveProductPrice() {
        val todayMidnight = millisFor(2026, 12, 20, hour = 0)
        val inPeriodTs = todayMidnight - (2 * 86400000L)
        val products = listOf(
            Product(id = 1, barkod = "8691111111111", urunKodu = "5001", urunAdi = "Peynir", kategori = "Dolap", sktTarihi = todayMidnight + 86400000L, stokAdedi = 3, fiyat = 100.0, isDeleted = false),
            // Silinmiş eski kayıt aktif ürünün fiyatını ezmemeli
            Product(id = 2, barkod = "8691111111111", urunKodu = "5001", urunAdi = "Peynir", kategori = "Dolap", sktTarihi = todayMidnight + 86400000L, stokAdedi = 0, fiyat = 999.0, isDeleted = true)
        )
        val logs = listOf(
            StockLog(id = 1, barcode = "8691111111111", productName = "Peynir", actionType = "FIRE", quantity = 2, sktDate = null, daysRemaining = null, timestamp = inPeriodTs),
            StockLog(id = 2, barcode = "NO_BARCODE_abc", productName = "Poğaça", actionType = "FIRE", quantity = 3, sktDate = null, daysRemaining = null, timestamp = inPeriodTs),
            StockLog(id = 3, barcode = "NO_BARCODE_xyz", productName = "Poğaça", actionType = "FIRE", quantity = 4, sktDate = null, daysRemaining = null, timestamp = inPeriodTs)
        )

        val summary = computeFireAnalyticsSummary(
            products = products,
            stockLogs = logs,
            selectedDays = 30,
            todayMidnight = todayMidnight
        )

        // Aktif fiyat 100 TL * 2 = 200 TL (silinmiş 999 TL değil!)
        assertEquals(200.0, summary.fireLossCost, 0.01)
        // İki farklı NO_BARCODE_ kimliği tek "Poğaça" satırında birleşmeli (3 + 4 = 7)
        val pogacaStat = summary.topFiredProducts.first { it.name == "Poğaça" }
        assertEquals(7, pogacaStat.quantity)
    }

    @Test
    fun fireAnalyticsSummary_deduplicatesLeadingZeroBatches_handlesPrevZeroAsNew_andLargeCurrency() {
        val todayMidnight = millisFor(2026, 12, 20, hour = 0)
        val inPeriodTs = todayMidnight - (2 * 86400000L)
        val sharedSkt = todayMidnight + (5 * 86400000L)

        val products = listOf(
            Product(id = 1, barkod = "08690000123", urunKodu = "1001", urunAdi = "Süt 1L", kategori = "Dolap", sktTarihi = sharedSkt, stokAdedi = 5, fiyat = 40.0),
            Product(id = 2, barkod = "8690000123", urunKodu = "1001", urunAdi = "Süt 1L", kategori = "Dolap", sktTarihi = sharedSkt, stokAdedi = 3, fiyat = 40.0),
            Product(id = 3, barkod = "no_barcode_1", urunKodu = "", urunAdi = "Simit", kategori = "Ekmek", sktTarihi = sharedSkt, stokAdedi = 4, fiyat = 15.0),
            Product(id = 4, barkod = "NO_BARCODE_2", urunKodu = "", urunAdi = "simit", kategori = "Ekmek", sktTarihi = sharedSkt, stokAdedi = 2, fiyat = 15.0)
        )
        val logs = listOf(
            StockLog(id = 1, barcode = "8690000123", productName = "Süt 1L", actionType = "SATIS", quantity = 3, sktDate = null, daysRemaining = null, timestamp = inPeriodTs),
            StockLog(id = 2, barcode = "no_barcode_1", productName = "Simit", actionType = "FIRE", quantity = 1, sktDate = null, daysRemaining = null, timestamp = inPeriodTs)
        )

        val summary = computeFireAnalyticsSummary(
            products = products,
            stockLogs = logs,
            selectedDays = 30,
            todayMidnight = todayMidnight
        )

        // Baştaki sıfır farklılığı ve küçük/büyük harf NO_BARCODE_ tekrar sayılmamalı (toplam 2 parti)
        assertEquals(2, summary.totalBatchCount)
        // Önceki dönem verisi yokken sahte "↑ %75" yerine "Yeni" yazmalı
        assertEquals("Yeni", summary.soldTrendBadgeText)
        assertEquals("Yeni", summary.fireTrendBadgeText)

        // Int.MAX_VALUE üstü tutarlarda taşma olmamalı
        val formattedLarge = com.example.ui.screens.formatTurkishCurrency(3_500_000_000.0)
        assertEquals("₺3.500.000.000", formattedLarge)
    }

    @Test
    fun dailySales_consecutiveDays_100kTo123765_attributesSalesToPreviousDayOnly() {
        val dec18 = millisFor(2026, 12, 18)
        val dec19 = millisFor(2026, 12, 19)

        val audits = listOf(
            InventoryAuditEntity(id = 1, category = "DOLAP", auditDateMillis = dec18, revenue = 100_000.0, createdAt = dec18, updatedAt = dec18),
            InventoryAuditEntity(id = 2, category = "DOLAP", auditDateMillis = dec19, revenue = 123_765.0, createdAt = dec19, updatedAt = dec19)
        )

        val dataset = buildRevenueChartDataset(audits, zoneId = testZone, locale = trLocale)

        assertEquals(123_765.0, dataset.dolapKpi.latestRevenue, 0.01)
        assertEquals(23_765.0, dataset.dolapKpi.dailyDiff ?: 0.0, 0.01)
        assertEquals(1L, dataset.dolapKpi.daysBetween)
        assertEquals("18 Ara", dataset.dolapKpi.coveredPeriodLabel)

        // 19 Ara henüz kapanmadığı için yalnızca 18 Ara çizilmeli
        assertEquals(1, dataset.dailySlots.size)
        assertEquals("18 Ara", dataset.dailySlots.first().shortLabel)
        assertEquals(23_765.0, dataset.dailySlots.first().dolapRevenue ?: 0.0, 0.01)

        val latestHistory = dataset.historyItems.first { it.audit.id == 2 }
        assertEquals("18 Ara", latestHistory.coveredPeriodLabel)
    }

    @Test
    fun dailySales_twoDayGap_17DecTo19Dec_splitsAcross17And18AndExcludes19() {
        val dec17 = millisFor(2026, 12, 17)
        val dec19 = millisFor(2026, 12, 19)

        val audits = listOf(
            InventoryAuditEntity(id = 1, category = "DOLAP", auditDateMillis = dec17, revenue = 100_000.0, createdAt = dec17, updatedAt = dec17),
            InventoryAuditEntity(id = 2, category = "DOLAP", auditDateMillis = dec19, revenue = 141_256.0, createdAt = dec19, updatedAt = dec19)
        )

        val dataset = buildRevenueChartDataset(audits, zoneId = testZone, locale = trLocale)

        assertEquals(141_256.0, dataset.dolapKpi.latestRevenue, 0.01)
        assertEquals(20_628.0, dataset.dolapKpi.dailyDiff ?: 0.0, 0.01)
        assertEquals(2L, dataset.dolapKpi.daysBetween)
        assertEquals("17–18 Ara", dataset.dolapKpi.coveredPeriodLabel)

        // 18 Ara girilmediğinde fark (41.256) 17 Ara ve 18 Ara'ya bölünür; 19 Ara hesaba katılmaz
        assertEquals(listOf("17 Ara", "18 Ara"), dataset.dailySlots.map { it.shortLabel })
        assertEquals(20_628.0, dataset.dailySlots[0].dolapRevenue ?: 0.0, 0.01)
        assertEquals(20_628.0, dataset.dailySlots[1].dolapRevenue ?: 0.0, 0.01)

        val latestHistory = dataset.historyItems.first { it.audit.id == 2 }
        assertEquals("17–18 Ara (2g)", latestHistory.coveredPeriodLabel)
    }
}

