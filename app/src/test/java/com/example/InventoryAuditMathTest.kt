package com.example

import com.example.data.InventoryAuditEntity
import com.example.ui.viewmodel.calculateCalendarDaysBetween
import com.example.ui.viewmodel.calculateDailyAverageSales
import com.example.ui.viewmodel.calculateMonthEndProjection
import com.example.ui.viewmodel.shouldUseAuditDateDirectly
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class InventoryAuditMathTest {

    private val testZone = ZoneId.of("Europe/Istanbul")

    private fun millisFor(year: Int, month: Int, day: Int, hour: Int = 10): Long {
        return LocalDate.of(year, month, day)
            .atTime(hour, 0)
            .atZone(testZone)
            .toInstant()
            .toEpochMilli()
    }

    @Test
    fun dailyAverageSales_dividesRevenueDiffByActualCalendarDaysGap() {
        val prev = InventoryAuditEntity(
            id = 1,
            category = "GIDA",
            auditDateMillis = millisFor(2026, 11, 21),
            revenue = 10_000.0,
            fireCost = 100.0,
            createdAt = millisFor(2026, 11, 21),
            updatedAt = millisFor(2026, 11, 21)
        )
        val curr = InventoryAuditEntity(
            id = 2,
            category = "GIDA",
            auditDateMillis = millisFor(2026, 11, 24),
            revenue = 13_000.0,
            fireCost = 130.0,
            createdAt = millisFor(2026, 11, 24),
            updatedAt = millisFor(2026, 11, 24)
        )

        val (dailyAvg, days) = calculateDailyAverageSales(
            previousRecord = prev,
            currentRecord = curr,
            useAuditDateDirectly = true,
            zoneId = testZone
        )

        assertEquals(3L, days)
        assertEquals(1_000.0, dailyAvg, 0.001)
    }

    @Test
    fun sameDayOrReversedDates_clampElapsedDaysToAtLeastOne() {
        val day24Morning = millisFor(2026, 11, 24, hour = 9)
        val day24Evening = millisFor(2026, 11, 24, hour = 21)
        val day21 = millisFor(2026, 11, 21)

        assertEquals(1L, calculateCalendarDaysBetween(day24Morning, day24Evening, testZone))
        assertEquals(1L, calculateCalendarDaysBetween(day24Morning, day21, testZone))
    }

    @Test
    fun monthEndProjection_usesTotalCalendarDaysFromFirstToLatestRecord() {
        val first = InventoryAuditEntity(
            id = 1,
            category = "GIDA",
            auditDateMillis = millisFor(2026, 11, 16),
            revenue = 8_000.0,
            fireCost = 80.0,
            createdAt = millisFor(2026, 11, 16),
            updatedAt = millisFor(2026, 11, 16)
        )
        val middle = InventoryAuditEntity(
            id = 2,
            category = "GIDA",
            auditDateMillis = millisFor(2026, 11, 21),
            revenue = 13_000.0,
            fireCost = 130.0,
            createdAt = millisFor(2026, 11, 21),
            updatedAt = millisFor(2026, 11, 21)
        )
        val latest = InventoryAuditEntity(
            id = 3,
            category = "GIDA",
            auditDateMillis = millisFor(2026, 11, 24),
            revenue = 16_000.0,
            fireCost = 160.0,
            createdAt = millisFor(2026, 11, 24),
            updatedAt = millisFor(2026, 11, 24)
        )

        val projection = calculateMonthEndProjection(
            records = listOf(latest, first, middle),
            latestAudit = latest,
            zoneId = testZone
        )

        assertEquals(8L, projection.elapsedCalendarDays)
        assertEquals(30, projection.daysInMonth)
        assertEquals(6, projection.remainingDaysInMonth)
        assertTrue(projection.isDeltaBased)
        // (16.000 - 8.000) / 8 gün = 1.000/gün -> 16.000 + (1.000 * 6) = 22.000
        assertEquals(1_000.0, projection.dailyAverageRevenue, 0.001)
        assertEquals(22_000.0, projection.projectedMonthEndRevenue, 0.001)
        assertEquals(220.0, projection.projectedMonthEndFireCost, 0.001)
    }

    @Test
    fun lockedWeeklyAuditDateMillis_fallsBackToUpdatedAtForCalendarGapAndProjection() {
        val lockedStart = millisFor(2026, 11, 16)
        val r1 = InventoryAuditEntity(
            id = 1,
            category = "DOLAP",
            auditDateMillis = lockedStart,
            revenue = 5_000.0,
            fireCost = 50.0,
            createdAt = millisFor(2026, 11, 16),
            updatedAt = millisFor(2026, 11, 16)
        )
        val r2 = InventoryAuditEntity(
            id = 2,
            category = "DOLAP",
            auditDateMillis = lockedStart,
            revenue = 10_000.0,
            fireCost = 100.0,
            createdAt = millisFor(2026, 11, 21),
            updatedAt = millisFor(2026, 11, 21)
        )
        val r3 = InventoryAuditEntity(
            id = 3,
            category = "DOLAP",
            auditDateMillis = lockedStart,
            revenue = 16_000.0,
            fireCost = 160.0,
            createdAt = millisFor(2026, 11, 24),
            updatedAt = millisFor(2026, 11, 24)
        )

        val records = listOf(r1, r2, r3)
        val useAuditDate = shouldUseAuditDateDirectly(records, testZone)
        assertFalse(useAuditDate)

        val (dailyAvg, days) = calculateDailyAverageSales(
            previousRecord = r2,
            currentRecord = r3,
            useAuditDateDirectly = useAuditDate,
            zoneId = testZone
        )
        assertEquals(3L, days)
        assertEquals(2_000.0, dailyAvg, 0.001)

        val projection = calculateMonthEndProjection(records, r3, testZone)
        assertEquals(8L, projection.elapsedCalendarDays)
        // (16.000 - 5.000) / 8 gün = 1.375/gün -> 16.000 + (1.375 * 6) = 24.250
        assertEquals(1_375.0, projection.dailyAverageRevenue, 0.001)
        assertEquals(24_250.0, projection.projectedMonthEndRevenue, 0.001)
        assertTrue(shouldUseAuditDateDirectly(listOf(r1.copy(auditDateMillis = millisFor(2026, 11, 16)), r3.copy(auditDateMillis = millisFor(2026, 11, 24))), testZone))
    }

    @Test
    fun combinedInventorySummary_sumsLatestPeriodicAndContinuous_andChecksGeneralTargetOnly() {
        val audits = listOf(
            // GIDA: eski kayıt ve en yeni kayıt
            InventoryAuditEntity(
                id = 1,
                category = "GIDA",
                auditDateMillis = millisFor(2026, 11, 10),
                revenue = 5_000.0,
                fireCost = 500.0,
                targetRatio = 1.0,
                updatedAt = millisFor(2026, 11, 10)
            ),
            InventoryAuditEntity(
                id = 2,
                category = "GIDA",
                auditDateMillis = millisFor(2026, 11, 24),
                revenue = 40_000.0,
                fireCost = 400.0,
                targetRatio = 1.0,
                updatedAt = millisFor(2026, 11, 24)
            ),
            InventoryAuditEntity(
                id = 3,
                category = "DOLAP",
                auditDateMillis = millisFor(2026, 11, 24),
                revenue = 30_000.0,
                fireCost = 300.0,
                targetRatio = 1.0,
                updatedAt = millisFor(2026, 11, 24)
            ),
            InventoryAuditEntity(
                id = 4,
                category = "GIDA DIŞI",
                auditDateMillis = millisFor(2026, 11, 24),
                revenue = 10_000.0,
                fireCost = 100.0,
                targetRatio = 1.0,
                updatedAt = millisFor(2026, 11, 24)
            ),
            // Sürekli kategorilerden biri kendi hedefini aşsa bile (örn. EKMEK %5)
            InventoryAuditEntity(
                id = 5,
                category = "ET-TAVUK",
                auditDateMillis = millisFor(2026, 11, 24),
                revenue = 10_000.0,
                fireCost = 200.0,
                targetRatio = 3.0,
                updatedAt = millisFor(2026, 11, 24)
            ),
            InventoryAuditEntity(
                id = 6,
                category = "EKMEK",
                auditDateMillis = millisFor(2026, 11, 24),
                revenue = 5_000.0,
                fireCost = 250.0,
                targetRatio = 1.0,
                updatedAt = millisFor(2026, 11, 24)
            ),
            InventoryAuditEntity(
                id = 7,
                category = "MEYVE-SEBZE",
                auditDateMillis = millisFor(2026, 11, 24),
                revenue = 3_000.0,
                fireCost = 150.0,
                targetRatio = 6.0,
                updatedAt = millisFor(2026, 11, 24)
            ),
            InventoryAuditEntity(
                id = 8,
                category = "DONUK MEYVE-SEBZE",
                auditDateMillis = millisFor(2026, 11, 24),
                revenue = 2_000.0,
                fireCost = 100.0,
                targetRatio = 2.0,
                updatedAt = millisFor(2026, 11, 24)
            )
        )
        // Toplam Ciro = 40k + 30k + 10k + 10k + 5k + 3k + 2k = 100_000
        // Toplam Fire = 400 + 300 + 100 + 200 + 250 + 150 + 100 = 1_500 -> Oran = %1.50
        val underTarget = com.example.ui.viewmodel.computeCombinedInventorySummary(
            auditsList = audits,
            combinedTargetRatio = 2.0
        )
        assertEquals(100_000.0, underTarget.totalRevenue, 0.001)
        assertEquals(1_500.0, underTarget.totalFireCost, 0.001)
        assertEquals(1.5, underTarget.combinedRatio ?: -1.0, 0.001)
        assertFalse(underTarget.isOverTarget)

        val equalTarget = com.example.ui.viewmodel.computeCombinedInventorySummary(
            auditsList = audits,
            combinedTargetRatio = 1.5
        )
        assertFalse(equalTarget.isOverTarget)

        val overTarget = com.example.ui.viewmodel.computeCombinedInventorySummary(
            auditsList = audits,
            combinedTargetRatio = 1.4
        )
        assertTrue(overTarget.isOverTarget)
    }

    @Test
    fun mixedCustomAndLockedWeeklyDates_fallsBackToUpdatedAtKeepingNewestLast() {
        val startNov16 = millisFor(2026, 11, 16)
        val midNov30 = millisFor(2026, 11, 30)
        val dec6 = millisFor(2026, 12, 6)

        val r1 = InventoryAuditEntity(
            id = 1,
            category = "GIDA",
            auditDateMillis = startNov16,
            revenue = 100_000.0,
            fireCost = 800.0,
            createdAt = startNov16,
            updatedAt = startNov16
        )
        val r2 = InventoryAuditEntity(
            id = 2,
            category = "GIDA",
            auditDateMillis = midNov30,
            revenue = 150_000.0,
            fireCost = 1_200.0,
            createdAt = midNov30,
            updatedAt = midNov30
        )
        // Weekly entry locks auditDateMillis back to Nov 16 while updating on Dec 6
        val r3 = InventoryAuditEntity(
            id = 3,
            category = "GIDA",
            auditDateMillis = startNov16,
            revenue = 210_000.0,
            fireCost = 1_500.0,
            createdAt = dec6,
            updatedAt = dec6
        )

        val records = listOf(r1, r2, r3)
        val useAuditDate = shouldUseAuditDateDirectly(records, testZone)
        assertFalse(useAuditDate)

        val sorted = records.sortedWith(com.example.ui.viewmodel.chronologicalAuditComparator(useAuditDate))
        assertEquals(3, sorted.last().id)

        val (dailyAvg, days) = calculateDailyAverageSales(
            previousRecord = sorted[1],
            currentRecord = sorted[2],
            useAuditDateDirectly = useAuditDate,
            zoneId = testZone
        )
        assertEquals(6L, days)
        assertEquals(10_000.0, dailyAvg, 0.001)
    }

    @Test
    fun continuousCategoryProgression_advancesSequentiallyAndCompletesAfterLastCategory() {
        val continuousCategories = listOf(
            "ET_TAVUK" to "ET-TAVUK",
            "EKMEK" to "EKMEK",
            "MEYVE_SEBZE" to "MEYVE-SEBZE",
            "DONUK_MEYVE_SEBZE" to "DONUK MEYVE-SEBZE"
        )

        val step1 = com.example.ui.components.resolveNextAuditCategoryAfterSave(
            savedCategoryKey = "ET_TAVUK",
            categoryKeysAndLabels = continuousCategories,
            previousSavedKeys = emptySet()
        )
        assertFalse(step1.allCategoriesCompleted)
        assertEquals("EKMEK", step1.nextCategoryKey)

        val step2 = com.example.ui.components.resolveNextAuditCategoryAfterSave(
            savedCategoryKey = "EKMEK",
            categoryKeysAndLabels = continuousCategories,
            previousSavedKeys = step1.updatedSavedKeys
        )
        assertFalse(step2.allCategoriesCompleted)
        assertEquals("MEYVE_SEBZE", step2.nextCategoryKey)

        val step3 = com.example.ui.components.resolveNextAuditCategoryAfterSave(
            savedCategoryKey = "MEYVE_SEBZE",
            categoryKeysAndLabels = continuousCategories,
            previousSavedKeys = step2.updatedSavedKeys
        )
        assertFalse(step3.allCategoriesCompleted)
        assertEquals("DONUK_MEYVE_SEBZE", step3.nextCategoryKey)

        val step4 = com.example.ui.components.resolveNextAuditCategoryAfterSave(
            savedCategoryKey = "DONUK_MEYVE_SEBZE",
            categoryKeysAndLabels = continuousCategories,
            previousSavedKeys = step3.updatedSavedKeys
        )
        assertTrue(step4.allCategoriesCompleted)
        assertEquals(null, step4.nextCategoryKey)
        assertEquals(4, step4.updatedSavedKeys.size)
    }

    @Test
    fun periodicCategoryProgression_wrapsAroundAndCompletesAfterAllEntered() {
        val periodicCategories = listOf(
            "GIDA" to "GIDA",
            "DOLAP" to "DOLAP",
            "GIDA DIŞI" to "GIDA DIŞI"
        )

        val step1 = com.example.ui.components.resolveNextAuditCategoryAfterSave(
            savedCategoryKey = "GIDA DIŞI",
            categoryKeysAndLabels = periodicCategories,
            previousSavedKeys = emptySet()
        )
        assertFalse(step1.allCategoriesCompleted)
        assertEquals("GIDA", step1.nextCategoryKey)

        val step2 = com.example.ui.components.resolveNextAuditCategoryAfterSave(
            savedCategoryKey = "GIDA",
            categoryKeysAndLabels = periodicCategories,
            previousSavedKeys = step1.updatedSavedKeys
        )
        assertFalse(step2.allCategoriesCompleted)
        assertEquals("DOLAP", step2.nextCategoryKey)

        val step3 = com.example.ui.components.resolveNextAuditCategoryAfterSave(
            savedCategoryKey = "DOLAP",
            categoryKeysAndLabels = periodicCategories,
            previousSavedKeys = step2.updatedSavedKeys
        )
        assertTrue(step3.allCategoriesCompleted)
        assertEquals(null, step3.nextCategoryKey)
    }

    @Test
    fun continuousPeriodNormalizationAndFiltering_groupsEquivalentPeriodFormatsAndExcludesOtherMonths() {
        val dec1 = millisFor(2026, 12, 1)
        val dec8 = millisFor(2026, 12, 8)
        val dec15 = millisFor(2026, 12, 15)
        val nov25 = millisFor(2026, 11, 25)

        val decWord = InventoryAuditEntity(
            id = 1,
            category = "ET_TAVUK",
            auditDateMillis = dec1,
            revenue = 10_000.0,
            fireCost = 200.0,
            auditPeriod = "Aralık 2026"
        )
        val decNumeric = InventoryAuditEntity(
            id = 2,
            category = "ET_TAVUK",
            auditDateMillis = dec8,
            revenue = 15_000.0,
            fireCost = 240.0,
            auditPeriod = "12/2026"
        )
        val decIsoWeekFallback = InventoryAuditEntity(
            id = 3,
            category = "ET_TAVUK",
            auditDateMillis = dec15,
            revenue = 20_000.0,
            fireCost = 260.0,
            auditPeriod = "2026-W51"
        )
        val novOther = InventoryAuditEntity(
            id = 4,
            category = "ET_TAVUK",
            auditDateMillis = nov25,
            revenue = 18_000.0,
            fireCost = 300.0,
            auditPeriod = "Kasım 2026"
        )

        val filtered = com.example.ui.viewmodel.filterAuditsForContinuousPeriod(
            audits = listOf(decIsoWeekFallback, novOther, decNumeric, decWord),
            activePeriod = "Aralık 2026",
            fallbackDateMillis = dec15,
            zoneId = testZone
        )

        assertEquals(listOf(1, 2, 3), filtered.map { it.id })
        assertEquals(
            "2026-11",
            com.example.ui.viewmodel.normalizeContinuousPeriodKey("kasim", dec15, testZone)
        )
        assertEquals(
            "2026-11",
            com.example.ui.viewmodel.normalizeContinuousPeriodKey("Kasım 2026 • Son", dec15, testZone)
        )
        assertEquals("Aralık 2026", com.example.ui.viewmodel.formatContinuousPeriodKeyLabel("2026-12"))
    }

    @Test
    fun continuousChartPoints_flagsZeroRevenueWithFireInsteadOfPlottingZeroPercent() {
        val dec1 = millisFor(2026, 12, 1)
        val dec5 = millisFor(2026, 12, 5)
        val dec10 = millisFor(2026, 12, 10)

        val valid1 = InventoryAuditEntity(
            id = 1,
            category = "EKMEK",
            auditDateMillis = dec1,
            revenue = 10_000.0,
            fireCost = 200.0,
            auditPeriod = "Aralık 2026"
        )
        val zeroRevWithFire = InventoryAuditEntity(
            id = 2,
            category = "EKMEK",
            auditDateMillis = dec5,
            revenue = 0.0,
            fireCost = 350.0,
            auditPeriod = "Aralık 2026"
        )
        val validZeroFire = InventoryAuditEntity(
            id = 3,
            category = "EKMEK",
            auditDateMillis = dec10,
            revenue = 12_000.0,
            fireCost = 0.0,
            auditPeriod = "Aralık 2026"
        )

        val points = com.example.ui.viewmodel.buildContinuousChartPoints(
            listOf(valid1, zeroRevWithFire, validZeroFire)
        )

        assertEquals(2.0, points[0].ratioPercent ?: -1.0, 0.001)
        assertFalse(points[0].isZeroRevenueWithFire)

        assertEquals(null, points[1].ratioPercent)
        assertTrue(points[1].isZeroRevenueWithFire)

        assertEquals(0.0, points[2].ratioPercent ?: -1.0, 0.001)
        assertFalse(points[2].isZeroRevenueWithFire)
    }

    @Test
    fun continuousPeriodTrendSummary_screenshot1Data_comparesLatestVsPreviousAndSkipsLeadingZeros() {
        val audits = listOf(
            InventoryAuditEntity(id = 1, category = "ET_TAVUK", auditDateMillis = millisFor(2026, 12, 3), revenue = 5_000.0, fireCost = 0.0, auditPeriod = "Aralık 2026"),
            InventoryAuditEntity(id = 2, category = "ET_TAVUK", auditDateMillis = millisFor(2026, 12, 4), revenue = 8_000.0, fireCost = 0.0, auditPeriod = "Aralık 2026"),
            InventoryAuditEntity(id = 3, category = "ET_TAVUK", auditDateMillis = millisFor(2026, 12, 5), revenue = 10_000.0, fireCost = 250.0, auditPeriod = "Aralık 2026"), // %2.50
            InventoryAuditEntity(id = 4, category = "ET_TAVUK", auditDateMillis = millisFor(2026, 12, 8), revenue = 18_000.0, fireCost = 360.0, auditPeriod = "Aralık 2026"), // %2.00 (min non-zero)
            InventoryAuditEntity(id = 5, category = "ET_TAVUK", auditDateMillis = millisFor(2026, 12, 12), revenue = 30_000.0, fireCost = 1_500.0, auditPeriod = "Aralık 2026"), // %5.00
            InventoryAuditEntity(id = 6, category = "ET_TAVUK", auditDateMillis = millisFor(2026, 12, 19), revenue = 50_879.07, fireCost = 4_842.75, auditPeriod = "Aralık 2026"), // %9.518...
            InventoryAuditEntity(id = 7, category = "ET_TAVUK", auditDateMillis = millisFor(2026, 12, 20), revenue = 53_141.02, fireCost = 4_842.75, auditPeriod = "Aralık 2026")  // %9.113...
        )

        val validPoints = com.example.ui.viewmodel.buildContinuousChartPoints(audits)
            .filter { it.ratioPercent != null }
        val summary = com.example.ui.viewmodel.computeContinuousPeriodTrendSummary(validPoints)

        // Üst rozet %0 -> %9,11 yerine bir önceki kayıt olan %9,52 -> %9,11 ile iyileşme göstermeli
        assertTrue(summary.hasValidComparison)
        assertTrue(summary.isImproved)
        assertFalse(summary.isWorsened)
        assertEquals(9.518, summary.previousRatio ?: 0.0, 0.01)
        assertEquals(9.113, summary.latestRatio ?: 0.0, 0.01)
        assertEquals(-0.405, summary.diffFromPrevious ?: 0.0, 0.01)

        // Baş ve Min, baştaki firesiz %0 günleri yerine sıfırdan büyük ilk/en düşük oranları göstermeli
        assertEquals(2.5, summary.displayStartRatio, 0.01)
        assertEquals(2.0, summary.displayMinRatio, 0.01)
        assertEquals(9.113, summary.displayLatestRatio, 0.01)
        assertEquals(2, summary.zeroRatioSkippedCount)
    }

    @Test
    fun continuousPeriodTrendSummary_allZeros_preservesZeroCleanly() {
        val audits = listOf(
            InventoryAuditEntity(id = 1, category = "EKMEK", auditDateMillis = millisFor(2026, 12, 1), revenue = 4_000.0, fireCost = 0.0, auditPeriod = "Aralık 2026"),
            InventoryAuditEntity(id = 2, category = "EKMEK", auditDateMillis = millisFor(2026, 12, 2), revenue = 8_000.0, fireCost = 0.0, auditPeriod = "Aralık 2026")
        )
        val validPoints = com.example.ui.viewmodel.buildContinuousChartPoints(audits)
        val summary = com.example.ui.viewmodel.computeContinuousPeriodTrendSummary(validPoints)

        assertEquals(0.0, summary.displayStartRatio, 0.001)
        assertEquals(0.0, summary.displayMinRatio, 0.001)
        assertEquals(0.0, summary.displayLatestRatio, 0.001)
        assertEquals(0, summary.zeroRatioSkippedCount)
        assertFalse(summary.isImproved)
        assertFalse(summary.isWorsened)
    }

    @Test
    fun filterAuditsForLatestPeriodicCycle_excludesPreviousCycleFromMonthEndProjection() {
        val nov15 = millisFor(2026, 11, 15)
        val dec4 = millisFor(2026, 12, 4)
        val dec5 = millisFor(2026, 12, 5)
        val dec20 = millisFor(2026, 12, 20)

        val cycle1Start = InventoryAuditEntity(
            id = 1,
            category = "GIDA",
            auditDateMillis = nov15,
            revenue = 2_500_000.0,
            fireCost = 20_000.0,
            createdAt = nov15,
            updatedAt = nov15
        )
        val cycle1End = InventoryAuditEntity(
            id = 2,
            category = "GIDA",
            auditDateMillis = nov15,
            revenue = 3_320_000.0,
            fireCost = 25_000.0,
            createdAt = dec4,
            updatedAt = dec4
        )
        val cycle2Start = InventoryAuditEntity(
            id = 3,
            category = "GIDA",
            auditDateMillis = dec5,
            revenue = 50_000.0,
            fireCost = 400.0,
            createdAt = dec5,
            updatedAt = dec5
        )
        val cycle2Latest = InventoryAuditEntity(
            id = 4,
            category = "GIDA",
            auditDateMillis = dec5,
            revenue = 470_000.0,
            fireCost = 4_700.0,
            createdAt = dec20,
            updatedAt = dec20
        )

        val activeCycle = com.example.ui.viewmodel.filterAuditsForLatestPeriodicCycle(
            audits = listOf(cycle2Latest, cycle1Start, cycle2Start, cycle1End),
            zoneId = testZone
        )
        assertEquals(listOf(3, 4), activeCycle.map { it.id })

        val projection = calculateMonthEndProjection(
            records = activeCycle,
            latestAudit = cycle2Latest,
            zoneId = testZone
        )
        // 5 Ara -> 20 Ara = 15 gün (15 Kas -> 20 Ara = 35 gün DEĞİL!)
        assertEquals(15L, projection.elapsedCalendarDays)
        assertEquals(31, projection.daysInMonth)
    }

    @Test
    fun combinedInventorySummary_zeroRevenueWithFire_flagsOverTarget() {
        val audits = listOf(
            InventoryAuditEntity(
                id = 1,
                category = "ET_TAVUK",
                auditDateMillis = millisFor(2026, 12, 20),
                revenue = 0.0,
                fireCost = 500.0,
                targetRatio = 2.0,
                updatedAt = millisFor(2026, 12, 20)
            )
        )
        val summary = com.example.ui.viewmodel.computeCombinedInventorySummary(
            auditsList = audits,
            combinedTargetRatio = 2.0
        )
        assertTrue(summary.hasData)
        assertTrue(summary.continuousHasZeroRevWithFire)
        assertTrue(summary.totalHasZeroRevWithFire)
        assertTrue(summary.isOverTarget)
    }

    @Test
    fun monthEndProjection_dolapScreenshotScenario_doesNotInflateFromNonZeroStart() {
        val first = InventoryAuditEntity(
            id = 1,
            category = "DOLAP",
            auditDateMillis = millisFor(2026, 11, 7),
            revenue = 70_000.0,
            fireCost = 2_500.0,
            createdAt = millisFor(2026, 12, 10),
            updatedAt = millisFor(2026, 12, 10)
        )
        val latest = InventoryAuditEntity(
            id = 2,
            category = "DOLAP",
            auditDateMillis = millisFor(2026, 11, 7),
            revenue = 177_565.8,
            fireCost = 6_920.5,
            createdAt = millisFor(2026, 12, 20),
            updatedAt = millisFor(2026, 12, 20)
        )

        val projection = calculateMonthEndProjection(
            records = listOf(first, latest),
            latestAudit = latest,
            zoneId = testZone
        )

        // Eski hatalı formül: 177.565,8 / 10 * 31 = 550.453,98
        // Yeni doğru formül: günlük hız = (177.565,8 - 70.000) / 10 = 10.756,58
        // Kalan gün = 31 - 20 = 11 -> 177.565,8 + 10.756,58 * 11 = 295.888,18
        assertEquals(10L, projection.elapsedCalendarDays)
        assertEquals(11, projection.remainingDaysInMonth)
        assertTrue(projection.isDeltaBased)
        assertEquals(10_756.58, projection.dailyAverageRevenue, 0.01)
        assertEquals(295_888.18, projection.projectedMonthEndRevenue, 0.01)
        assertEquals(442.05, projection.dailyAverageFireCost, 0.01)
        assertEquals(11_783.05, projection.projectedMonthEndFireCost, 0.01)
    }

    @Test
    fun monthEndProjection_lastDayOfMonth_returnsCurrentTotalsWithoutOvershoot() {
        val first = InventoryAuditEntity(
            id = 1,
            category = "EKMEK",
            auditDateMillis = millisFor(2026, 12, 1),
            revenue = 1_000.0,
            fireCost = 50.0
        )
        val latest = InventoryAuditEntity(
            id = 2,
            category = "EKMEK",
            auditDateMillis = millisFor(2026, 12, 31),
            revenue = 31_000.0,
            fireCost = 1_550.0
        )
        val projection = calculateMonthEndProjection(listOf(first, latest), latest, testZone)
        assertEquals(0, projection.remainingDaysInMonth)
        assertEquals(31_000.0, projection.projectedMonthEndRevenue, 0.001)
        assertEquals(1_550.0, projection.projectedMonthEndFireCost, 0.001)
    }

    @Test
    fun monthEndProjection_negativeFireDelta_clampsProjectedFireToCurrentFire() {
        val first = InventoryAuditEntity(
            id = 1,
            category = "GIDA",
            auditDateMillis = millisFor(2026, 12, 10),
            revenue = 50_000.0,
            fireCost = 3_000.0
        )
        val latest = InventoryAuditEntity(
            id = 2,
            category = "GIDA",
            auditDateMillis = millisFor(2026, 12, 20),
            revenue = 150_000.0,
            fireCost = 2_400.0
        )
        val projection = calculateMonthEndProjection(listOf(first, latest), latest, testZone)
        assertEquals(0.0, projection.dailyAverageFireCost, 0.001)
        assertEquals(2_400.0, projection.projectedMonthEndFireCost, 0.001)
    }
}
