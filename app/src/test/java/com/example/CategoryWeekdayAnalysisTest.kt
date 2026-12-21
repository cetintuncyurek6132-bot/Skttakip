package com.example

import com.example.ui.components.CategoryDailySaleRow
import com.example.ui.components.WeekdayInsightTone
import com.example.ui.components.computeCategoryWeekdayAnalysis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

class CategoryWeekdayAnalysisTest {

    private val zone = ZoneId.of("Europe/Istanbul")

    private fun makeRow(date: LocalDate, amount: Double, intervalDays: Long = 1L): CategoryDailySaleRow {
        val millis = date.atStartOfDay(zone).toInstant().toEpochMilli()
        return CategoryDailySaleRow(
            timestampMillis = millis,
            formattedDate = date.toString(),
            dayOfWeek = date.dayOfWeek.name.lowercase(Locale.ROOT),
            shortDate = "${date.dayOfMonth}",
            dailySales = amount,
            intervalDays = intervalDays
        )
    }

    @Test
    fun detectsThreeWeekWeakTuesdayAndStrongSaturday() {
        // 3 consecutive weeks (2026-11-30 Mon .. 2026-12-20 Sun)
        val rows = mutableListOf<CategoryDailySaleRow>()
        val start = LocalDate.of(2026, 11, 30)
        for (offset in 0..20) {
            val date = start.plusDays(offset.toLong())
            val sales = when (date.dayOfWeek) {
                DayOfWeek.TUESDAY -> 5_000.0
                DayOfWeek.SATURDAY -> 22_000.0
                DayOfWeek.SUNDAY -> 16_000.0
                else -> 12_000.0
            }
            rows.add(makeRow(date, sales))
        }

        val analysis = computeCategoryWeekdayAnalysis("Dolap", rows, zone)

        val tuesday = analysis.weekdayStats.first { it.dayOfWeek == DayOfWeek.TUESDAY }
        val saturday = analysis.weekdayStats.first { it.dayOfWeek == DayOfWeek.SATURDAY }

        assertEquals(3, tuesday.weakStreakWeeks)
        assertEquals(3, saturday.strongStreakWeeks)
        assertEquals(DayOfWeek.SATURDAY, analysis.bestWeekday?.dayOfWeek)
        assertEquals(DayOfWeek.TUESDAY, analysis.worstWeekday?.dayOfWeek)

        assertTrue(
            analysis.insights.any {
                it.tone == WeekdayInsightTone.NEGATIVE &&
                    it.text.contains("3 haftadır") &&
                    it.text.contains("Salı")
            }
        )
        assertTrue(
            analysis.insights.any {
                it.tone == WeekdayInsightTone.POSITIVE &&
                    it.text.contains("3 haftadır") &&
                    it.text.contains("Cumartesi")
            }
        )

        assertEquals(3, analysis.topSellingDays.size)
        assertTrue(analysis.topSellingDays.all { it.dailySales == 22_000.0 })
        assertEquals(3, analysis.lowestSellingDays.size)
        assertTrue(analysis.lowestSellingDays.all { it.dailySales == 5_000.0 })
    }

    @Test
    fun prefersExactSingleDayRowsOverAveragedMultiDayRows() {
        val start = LocalDate.of(2026, 12, 7)
        val rows = listOf(
            makeRow(start.plusDays(0), 10_000.0, intervalDays = 1L), // Mon
            makeRow(start.plusDays(1), 4_000.0, intervalDays = 1L),  // Tue
            makeRow(start.plusDays(2), 11_000.0, intervalDays = 1L), // Wed
            makeRow(start.plusDays(3), 12_000.0, intervalDays = 1L), // Thu
            makeRow(start.plusDays(4), 19_000.0, intervalDays = 1L), // Fri
            makeRow(start.plusDays(5), 35_000.0, intervalDays = 2L)  // Sat (averaged)
        )

        val analysis = computeCategoryWeekdayAnalysis("Gıda", rows, zone)

        assertTrue(analysis.usedExactDaysOnly)
        assertEquals(5, analysis.analyzedDayCount)
        assertEquals(DayOfWeek.FRIDAY, analysis.bestWeekday?.dayOfWeek)
        assertEquals(DayOfWeek.TUESDAY, analysis.worstWeekday?.dayOfWeek)
    }

    @Test
    fun fallsBackToAllRowsWhenFewExactDaysExist() {
        val start = LocalDate.of(2026, 12, 14)
        val rows = listOf(
            makeRow(start.plusDays(0), 10_000.0, intervalDays = 2L),
            makeRow(start.plusDays(1), 10_000.0, intervalDays = 2L),
            makeRow(start.plusDays(2), 18_000.0, intervalDays = 1L)
        )

        val analysis = computeCategoryWeekdayAnalysis("Gıda Dışı", rows, zone)

        assertFalse(analysis.usedExactDaysOnly)
        assertEquals(3, analysis.analyzedDayCount)
        assertTrue(analysis.topSellingDays.isNotEmpty())
        assertTrue(analysis.lowestSellingDays.isNotEmpty())
    }
}
