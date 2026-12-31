package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.InventoryAuditEntity
import com.example.ui.components.AllRevenueHistoryModal
import com.example.ui.components.AutoSizeMetricText
import com.example.ui.components.CategoryDailySaleRow
import com.example.ui.components.CategoryDailySalesBottomSheet
import com.example.ui.components.RevenueHistoryItem
import com.example.ui.theme.ExpiredRed
import com.example.ui.theme.ExpiredRedContainer
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.viewmodel.PERIODIC_AUDIT_CATEGORIES
import com.example.ui.viewmodel.calculateCalendarDaysBetween
import com.example.ui.viewmodel.calculateDailyAverageSales
import com.example.ui.viewmodel.chronologicalAuditComparator
import com.example.ui.viewmodel.millisToLocalDate
import com.example.ui.viewmodel.normalizeInventoryCategoryKey
import com.example.ui.viewmodel.resolveAuditRecordTimestamp
import com.example.ui.viewmodel.shouldUseAuditDateDirectly
import com.example.util.TurkishFormat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private val GidaLineColor = Color(0xFF16A34A)       // Yeşil
private val DolapLineColor = Color(0xFF2563EB)      // Mavi
private val GidaDisiLineColor = Color(0xFFF97316)   // Turuncu
private val PositiveDiffColor = Color(0xFF15803D)   // Yeşil (Pozitif Gelişim)
private val NegativeDiffColor = Color(0xFFDC2626)   // Kırmızı (0 veya Negatif)

internal enum class RevenueChartMode {
    TOTAL_REVENUE,
    DAILY_SALES
}

internal data class CategoryRevenueKpi(
    val latestRevenue: Double,
    val dailyDiff: Double?, // (Son Ciro - Önceki Ciro) / gecenGun (giriş günü hariç önceki günlere bölünür)
    val daysBetween: Long,
    val recordCount: Int,
    val isSingleRecordBaseline: Boolean = false,
    val coveredPeriodLabel: String = ""
)

internal data class RevenueTimelineSlot(
    val timestampMillis: Long,
    val shortLabel: String,
    val fullDateLabel: String,
    val gidaRevenue: Double?,
    val dolapRevenue: Double?,
    val gidaDisiRevenue: Double?,
    val gidaIsReset: Boolean = false,
    val dolapIsReset: Boolean = false,
    val gidaDisiIsReset: Boolean = false
)

internal data class RevenueChartDataset(
    val totalSlots: List<RevenueTimelineSlot>,
    val dailySlots: List<RevenueTimelineSlot>,
    val historyItems: List<RevenueHistoryItem>,
    val gidaKpi: CategoryRevenueKpi,
    val dolapKpi: CategoryRevenueKpi,
    val gidaDisiKpi: CategoryRevenueKpi,
    val gidaDailyRows: List<CategoryDailySaleRow> = emptyList(),
    val dolapDailyRows: List<CategoryDailySaleRow> = emptyList(),
    val gidaDisiDailyRows: List<CategoryDailySaleRow> = emptyList(),
    val totalMaxAxisValue: Double,
    val dailyMaxAxisValue: Double,
    val hasAnyCycleReset: Boolean = false,
    val latestCycleResetTimestamp: Long? = null,
    val latestDailyCycleResetTimestamp: Long? = null
)

private fun normalizeToDayStartMillis(millis: Long, zoneId: ZoneId): Long {
    return millisToLocalDate(millis, zoneId)
        .atStartOfDay(zoneId)
        .toInstant()
        .toEpochMilli()
}

private fun resolveSingleOrResetElapsedDays(
    audit: InventoryAuditEntity,
    zoneId: ZoneId,
    fallbackBaselineAudit: InventoryAuditEntity? = null,
    useAuditDateDirectly: Boolean = true,
    previousCycleAudit: InventoryAuditEntity? = null
): Long {
    val updateTs = when {
        audit.updatedAt > 0L -> audit.updatedAt
        audit.createdAt > 0L -> audit.createdAt
        else -> audit.auditDateMillis
    }
    // Yeni sayım döngüsü başlarken auditDateMillis eski döngünün tarihine kilitli kaldıysa
    // (ör. 15 Kas), yeni dönemin ilk gününü 20+ güne bölmek yerine 1 gün esas al.
    val auditDateIsStaleLockedFromPrevCycle = previousCycleAudit != null &&
        audit.auditDateMillis > 0L &&
        previousCycleAudit.auditDateMillis > 0L &&
        millisToLocalDate(audit.auditDateMillis, zoneId) ==
            millisToLocalDate(previousCycleAudit.auditDateMillis, zoneId)

    if (!auditDateIsStaleLockedFromPrevCycle &&
        audit.auditDateMillis > 0L && updateTs > 0L &&
        millisToLocalDate(audit.auditDateMillis, zoneId).isBefore(millisToLocalDate(updateTs, zoneId))
    ) {
        return calculateCalendarDaysBetween(audit.auditDateMillis, updateTs, zoneId)
    }
    if (fallbackBaselineAudit != null) {
        val baseTs = resolveAuditRecordTimestamp(fallbackBaselineAudit, useAuditDateDirectly)
        val currTs = resolveAuditRecordTimestamp(audit, useAuditDateDirectly)
        if (baseTs > 0L && currTs > 0L &&
            millisToLocalDate(baseTs, zoneId).isBefore(millisToLocalDate(currTs, zoneId))
        ) {
            return calculateCalendarDaysBetween(baseTs, currTs, zoneId)
        }
    }
    return 1L
}

private fun isNewPeriodCycleReset(
    previousRecord: InventoryAuditEntity,
    currentRecord: InventoryAuditEntity,
    useAuditDateDirectly: Boolean,
    zoneId: ZoneId
): Boolean {
    val prevRev = previousRecord.revenue.coerceAtLeast(0.0)
    val currRev = currentRecord.revenue.coerceAtLeast(0.0)
    if (currRev <= 0.0 || prevRev <= 0.0 || currRev >= prevRev) return false
    val prevMillis = resolveAuditRecordTimestamp(previousRecord, useAuditDateDirectly)
    val currMillis = resolveAuditRecordTimestamp(currentRecord, useAuditDateDirectly)
    if (prevMillis <= 0L || currMillis <= 0L) return false
    if (!millisToLocalDate(currMillis, zoneId).isAfter(millisToLocalDate(prevMillis, zoneId))) {
        return false
    }
    // Küçük yazım düzeltmeleri (ör. 3.320.895 -> 3.310.895) yeni dönem sıfırlaması sayılmamalı
    val isMajorDropReset = currRev < (prevRev * 0.5)
    val auditDateMovedForward = previousRecord.auditDateMillis > 0L &&
        currentRecord.auditDateMillis > 0L &&
        millisToLocalDate(currentRecord.auditDateMillis, zoneId)
            .isAfter(millisToLocalDate(previousRecord.auditDateMillis, zoneId))
    return isMajorDropReset || auditDateMovedForward
}

private fun consolidateAuditsByCalendarDay(
    chronologicalAudits: List<InventoryAuditEntity>,
    useAuditDateDirectly: Boolean,
    zoneId: ZoneId
): List<InventoryAuditEntity> {
    if (chronologicalAudits.size <= 1) return chronologicalAudits
    val byDay = linkedMapOf<java.time.LocalDate, InventoryAuditEntity>()
    chronologicalAudits.forEach { audit ->
        val ts = resolveAuditRecordTimestamp(audit, useAuditDateDirectly)
        val day = millisToLocalDate(ts, zoneId)
        // Kronolojik sıralı listede aynı günün en son (en güncel) kaydı o günün kümülatif cirosu olur
        byDay[day] = audit
    }
    return byDay.values.toList()
}

private const val MAX_DAILY_EXPANSION_DAYS = 180L

private fun formatCoveredSalesPeriod(
    startDate: LocalDate,
    endDate: LocalDate,
    zoneId: ZoneId,
    shortDateFormat: SimpleDateFormat,
    monthShortFormat: SimpleDateFormat
): String {
    val startMillis = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
    val endMillis = endDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
    return when {
        startDate == endDate -> shortDateFormat.format(Date(startMillis))
        startDate.year == endDate.year && startDate.month == endDate.month -> {
            val monthShort = monthShortFormat.format(Date(endMillis))
            val startDay = String.format(Locale.US, "%02d", startDate.dayOfMonth)
            val endDay = String.format(Locale.US, "%02d", endDate.dayOfMonth)
            "$startDay–$endDay $monthShort"
        }
        else -> "${shortDateFormat.format(Date(startMillis))}–${shortDateFormat.format(Date(endMillis))}"
    }
}

private data class IntervalDailyComputation(
    val dailySales: Double?,
    val daysBetween: Long,
    val isBaselineFallback: Boolean = false,
    val isCycleReset: Boolean = false,
    val coveredStartDate: LocalDate? = null,
    val coveredEndDate: LocalDate? = null
)

/**
 * Bir kaydın (currDate) temsil ettiği gerçek tamamlanmış satış günlerini [start, currDate - 1] olarak döndürür.
 * Giriş günü (currDate) ciro/firesi ertesi gün çıktığı için hesaba katılmaz.
 * Örn: 17.12 -> 19.12 arası 2 gündür: 17.12 ve 18.12.
 */
private fun resolveCoveredSalesRange(
    endExclusiveDate: LocalDate,
    daysBetween: Long
): Pair<LocalDate, LocalDate> {
    val safeDays = daysBetween.coerceAtLeast(1L)
    val coveredEnd = endExclusiveDate.minusDays(1L)
    val coveredStart = endExclusiveDate.minusDays(safeDays)
    return coveredStart to coveredEnd
}

private fun computeIntervalDailyComputation(
    items: List<InventoryAuditEntity>,
    idx: Int,
    useAuditDateDirectly: Boolean,
    zoneId: ZoneId
): IntervalDailyComputation {
    val audit = items[idx]
    val currentRev = audit.revenue.coerceAtLeast(0.0)
    val currTs = resolveAuditRecordTimestamp(audit, useAuditDateDirectly)
    val currDate = millisToLocalDate(currTs, zoneId)
    if (idx == 0) {
        return if (items.size == 1 && currentRev > 0.0) {
            val days = resolveSingleOrResetElapsedDays(
                audit = audit,
                zoneId = zoneId,
                useAuditDateDirectly = useAuditDateDirectly
            )
            val (start, end) = resolveCoveredSalesRange(currDate, days)
            IntervalDailyComputation(
                dailySales = currentRev / days.toDouble(),
                daysBetween = days,
                isBaselineFallback = true,
                coveredStartDate = start,
                coveredEndDate = end
            )
        } else {
            IntervalDailyComputation(dailySales = null, daysBetween = 1L)
        }
    }

    val immediatePrev = items[idx - 1]
    val immediatePrevRev = immediatePrev.revenue.coerceAtLeast(0.0)

    // Eğer aynı kümülatif ciro üst üste (ör. ertesi gün fire/not güncellemesi veya tekrar kayıtla)
    // girildiyse, günlük satışı 0'a düşürmek yerine cironun gerçekten değiştiği bir önceki güne göre oranla.
    val effectivePrev = if (currentRev > 0.0 && abs(currentRev - immediatePrevRev) < 0.01) {
        var foundAnchor: InventoryAuditEntity? = null
        for (j in (idx - 1) downTo 0) {
            val candidateRev = items[j].revenue.coerceAtLeast(0.0)
            if (abs(currentRev - candidateRev) >= 0.01) {
                foundAnchor = items[j]
                break
            }
        }
        if (foundAnchor == null) {
            val days = resolveSingleOrResetElapsedDays(
                audit = audit,
                zoneId = zoneId,
                fallbackBaselineAudit = items.firstOrNull(),
                useAuditDateDirectly = useAuditDateDirectly
            )
            val (start, end) = resolveCoveredSalesRange(currDate, days)
            return IntervalDailyComputation(
                dailySales = currentRev / days.toDouble(),
                daysBetween = days,
                isBaselineFallback = true,
                coveredStartDate = start,
                coveredEndDate = end
            )
        }
        foundAnchor
    } else {
        immediatePrev
    }

    if (isNewPeriodCycleReset(effectivePrev, audit, useAuditDateDirectly, zoneId)) {
        val days = resolveSingleOrResetElapsedDays(
            audit = audit,
            zoneId = zoneId,
            useAuditDateDirectly = useAuditDateDirectly,
            previousCycleAudit = effectivePrev
        )
        val (start, end) = resolveCoveredSalesRange(currDate, days)
        return IntervalDailyComputation(
            dailySales = currentRev / days.toDouble(),
            daysBetween = days,
            isBaselineFallback = true,
            isCycleReset = true,
            coveredStartDate = start,
            coveredEndDate = end
        )
    }

    val (dailyAvg, days) = calculateDailyAverageSales(
        previousRecord = effectivePrev,
        currentRecord = audit,
        useAuditDateDirectly = useAuditDateDirectly,
        zoneId = zoneId
    )
    val (start, end) = resolveCoveredSalesRange(currDate, days)
    return IntervalDailyComputation(
        dailySales = dailyAvg,
        daysBetween = days,
        isBaselineFallback = false,
        coveredStartDate = start,
        coveredEndDate = end
    )
}

internal fun computeCategoryKpi(
    chronologicalAudits: List<InventoryAuditEntity>,
    useAuditDateDirectly: Boolean,
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.forLanguageTag("tr-TR")
): CategoryRevenueKpi {
    if (chronologicalAudits.isEmpty()) {
        return CategoryRevenueKpi(
            latestRevenue = 0.0,
            dailyDiff = null,
            daysBetween = 1L,
            recordCount = 0,
            isSingleRecordBaseline = false,
            coveredPeriodLabel = ""
        )
    }
    val dailySeries = consolidateAuditsByCalendarDay(
        chronologicalAudits = chronologicalAudits,
        useAuditDateDirectly = useAuditDateDirectly,
        zoneId = zoneId
    )
    val latest = dailySeries.last()
    val latestRev = latest.revenue.coerceAtLeast(0.0)
    val computation = computeIntervalDailyComputation(
        items = dailySeries,
        idx = dailySeries.lastIndex,
        useAuditDateDirectly = useAuditDateDirectly,
        zoneId = zoneId
    )
    val dateFormatTz = java.util.TimeZone.getTimeZone(zoneId)
    val shortDateFormat = SimpleDateFormat("dd MMM", locale).apply {
        timeZone = dateFormatTz
    }
    val monthShortFormat = SimpleDateFormat("MMM", locale).apply {
        timeZone = dateFormatTz
    }
    val periodLabel = if (computation.coveredStartDate != null && computation.coveredEndDate != null) {
        formatCoveredSalesPeriod(
            startDate = computation.coveredStartDate,
            endDate = computation.coveredEndDate,
            zoneId = zoneId,
            shortDateFormat = shortDateFormat,
            monthShortFormat = monthShortFormat
        )
    } else {
        ""
    }
    return CategoryRevenueKpi(
        latestRevenue = latestRev,
        dailyDiff = computation.dailySales,
        daysBetween = computation.daysBetween,
        recordCount = chronologicalAudits.size,
        isSingleRecordBaseline = computation.isBaselineFallback,
        coveredPeriodLabel = periodLabel
    )
}

internal fun buildRevenueChartDataset(
    revenueAudits: List<InventoryAuditEntity>,
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.forLanguageTag("tr-TR")
): RevenueChartDataset {
    val dateFormatTz = java.util.TimeZone.getTimeZone(zoneId)
    val shortDateFormat = SimpleDateFormat("dd MMM", locale).apply { timeZone = dateFormatTz }
    val monthShortFormat = SimpleDateFormat("MMM", locale).apply { timeZone = dateFormatTz }
    val fullDateFormat = SimpleDateFormat("dd MMM yyyy", locale).apply { timeZone = dateFormatTz }
    val dayOfWeekFormat = SimpleDateFormat("EEEE", locale).apply { timeZone = dateFormatTz }

    // SADECE GIDA, DOLAP ve GIDA DIŞI kayıtları (Sürekli Envanter kategorileri kesinlikle hariç)
    val strictPeriodic = revenueAudits.filter {
        normalizeInventoryCategoryKey(it.category) in PERIODIC_AUDIT_CATEGORIES
    }

    fun filterPositiveRevenuePool(list: List<InventoryAuditEntity>): List<InventoryAuditEntity> {
        val positive = list.filter { it.revenue > 0.0 }
        return positive.ifEmpty { list }
    }

    val rawGida = filterPositiveRevenuePool(
        strictPeriodic.filter { normalizeInventoryCategoryKey(it.category) == "GIDA" }
    )
    val rawDolap = filterPositiveRevenuePool(
        strictPeriodic.filter { normalizeInventoryCategoryKey(it.category) == "DOLAP" }
    )
    val rawGidaDisi = filterPositiveRevenuePool(
        strictPeriodic.filter { normalizeInventoryCategoryKey(it.category) == "GIDA DIŞI" }
    )

    val useAuditDateGida = shouldUseAuditDateDirectly(rawGida, zoneId)
    val useAuditDateDolap = shouldUseAuditDateDirectly(rawDolap, zoneId)
    val useAuditDateGidaDisi = shouldUseAuditDateDirectly(rawGidaDisi, zoneId)

    val gidaAudits = rawGida.sortedWith(chronologicalAuditComparator(useAuditDateGida))
    val dolapAudits = rawDolap.sortedWith(chronologicalAuditComparator(useAuditDateDolap))
    val gidaDisiAudits = rawGidaDisi.sortedWith(chronologicalAuditComparator(useAuditDateGidaDisi))

    val gidaDailySeries = consolidateAuditsByCalendarDay(gidaAudits, useAuditDateGida, zoneId)
    val dolapDailySeries = consolidateAuditsByCalendarDay(dolapAudits, useAuditDateDolap, zoneId)
    val gidaDisiDailySeries = consolidateAuditsByCalendarDay(gidaDisiAudits, useAuditDateGidaDisi, zoneId)

    val gidaKpi = computeCategoryKpi(gidaAudits, useAuditDateGida, zoneId, locale)
    val dolapKpi = computeCategoryKpi(dolapAudits, useAuditDateDolap, zoneId, locale)
    val gidaDisiKpi = computeCategoryKpi(gidaDisiAudits, useAuditDateGidaDisi, zoneId, locale)

    data class SlotKey(val dayMillis: Long, val seqIndex: Int)

    val totalSlotMap = linkedMapOf<SlotKey, Triple<Long, MutableMap<String, Pair<Double, Boolean>>, Long>>()
    val dailySlotMap = linkedMapOf<SlotKey, Triple<Long, MutableMap<String, Pair<Double, Boolean>>, Long>>()
    val categoryDailyRowMaps = mapOf(
        "GIDA" to linkedMapOf<Long, CategoryDailySaleRow>(),
        "DOLAP" to linkedMapOf<Long, CategoryDailySaleRow>(),
        "GIDA DIŞI" to linkedMapOf<Long, CategoryDailySaleRow>()
    )
    var hasAnyCycleReset = false
    var latestCycleResetTs: Long? = null
    var latestDailyCycleResetTs: Long? = null

    fun addSeriesToSlots(
        categoryKey: String,
        items: List<InventoryAuditEntity>,
        useAuditDateDirectly: Boolean
    ) {
        val perDayCounter = mutableMapOf<Long, Int>()
        items.forEachIndexed { idx, audit ->
            val ts = resolveAuditRecordTimestamp(audit, useAuditDateDirectly)
            val dayStart = normalizeToDayStartMillis(ts, zoneId)
            val seq = perDayCounter[dayStart] ?: 0
            perDayCounter[dayStart] = seq + 1

            val key = SlotKey(dayStart, seq)
            val currentRev = audit.revenue.coerceAtLeast(0.0)
            val computation = computeIntervalDailyComputation(
                items = items,
                idx = idx,
                useAuditDateDirectly = useAuditDateDirectly,
                zoneId = zoneId
            )
            val dailyDelta = computation.dailySales
            if (computation.isCycleReset) {
                hasAnyCycleReset = true
                if (latestCycleResetTs == null || dayStart > (latestCycleResetTs ?: Long.MIN_VALUE)) {
                    latestCycleResetTs = dayStart
                }
                val dailyResetDayStart = computation.coveredStartDate
                    ?.atStartOfDay(zoneId)?.toInstant()?.toEpochMilli() ?: dayStart
                if (latestDailyCycleResetTs == null || dailyResetDayStart > (latestDailyCycleResetTs ?: Long.MIN_VALUE)) {
                    latestDailyCycleResetTs = dailyResetDayStart
                }
            }

            val totalEntry = totalSlotMap.getOrPut(key) {
                Triple(dayStart, mutableMapOf(), ts)
            }
            totalEntry.second[categoryKey] = currentRev to computation.isCycleReset

            // Giriş günü (currDate) ciro/firesi ertesi gün çıktığı için, günlük satış farkını
            // [coveredStartDate, coveredEndDate] aralığındaki tamamlanmış her güne eşit dağıt.
            val coveredStart = computation.coveredStartDate
            val coveredEnd = computation.coveredEndDate
            if (dailyDelta != null && coveredStart != null && coveredEnd != null && !coveredStart.isAfter(coveredEnd)) {
                val effectiveStart = if (java.time.temporal.ChronoUnit.DAYS.between(coveredStart, coveredEnd) >= MAX_DAILY_EXPANSION_DAYS) {
                    coveredEnd.minusDays(MAX_DAILY_EXPANSION_DAYS - 1L)
                } else {
                    coveredStart
                }
                val coveredPeriodText = if (computation.daysBetween > 1L) {
                    formatCoveredSalesPeriod(
                        startDate = coveredStart,
                        endDate = coveredEnd,
                        zoneId = zoneId,
                        shortDateFormat = shortDateFormat,
                        monthShortFormat = monthShortFormat
                    )
                } else {
                    ""
                }
                val catRowMap = categoryDailyRowMaps[categoryKey]
                var day = effectiveStart
                while (!day.isAfter(coveredEnd)) {
                    val salesDayMillis = day.atStartOfDay(zoneId).toInstant().toEpochMilli()
                    val salesKey = SlotKey(salesDayMillis, 0)
                    val isStartReset = computation.isCycleReset && day == effectiveStart
                    val dailyEntry = dailySlotMap.getOrPut(salesKey) {
                        Triple(salesDayMillis, mutableMapOf(), salesDayMillis)
                    }
                    dailyEntry.second[categoryKey] = dailyDelta to isStartReset
                    val dateObj = Date(salesDayMillis)
                    catRowMap?.set(
                        salesDayMillis,
                        CategoryDailySaleRow(
                            timestampMillis = salesDayMillis,
                            formattedDate = fullDateFormat.format(dateObj),
                            dayOfWeek = dayOfWeekFormat.format(dateObj),
                            shortDate = shortDateFormat.format(dateObj),
                            dailySales = dailyDelta,
                            intervalDays = computation.daysBetween,
                            coveredPeriodLabel = coveredPeriodText,
                            isCycleReset = isStartReset,
                            isBaselineFallback = computation.isBaselineFallback
                        )
                    )
                    day = day.plusDays(1L)
                }
            }
        }
    }

    addSeriesToSlots("GIDA", gidaDailySeries, useAuditDateGida)
    addSeriesToSlots("DOLAP", dolapDailySeries, useAuditDateDolap)
    addSeriesToSlots("GIDA DIŞI", gidaDisiDailySeries, useAuditDateGidaDisi)

    val orderedTotalKeys = totalSlotMap.keys.sortedWith(
        compareBy<SlotKey> { it.dayMillis }.thenBy { it.seqIndex }
    )
    val orderedDailyKeys = dailySlotMap.keys.sortedWith(
        compareBy<SlotKey> { it.dayMillis }.thenBy { it.seqIndex }
    )

    var maxTotalRevenue = 0.0
    var maxDailySales = 0.0

    val totalSlots = orderedTotalKeys.map { key ->
        val (_, catValues, ts) = totalSlotMap.getValue(key)
        val gPair = catValues["GIDA"]
        val dPair = catValues["DOLAP"]
        val gdPair = catValues["GIDA DIŞI"]
        listOfNotNull(gPair?.first, dPair?.first, gdPair?.first).forEach { v ->
            if (v > maxTotalRevenue) maxTotalRevenue = v
        }
        val dateObj = Date(ts)
        val baseShort = shortDateFormat.format(dateObj)
        val baseFull = fullDateFormat.format(dateObj)
        val hasMultiOnSameDay = orderedTotalKeys.count { it.dayMillis == key.dayMillis } > 1
        RevenueTimelineSlot(
            timestampMillis = ts,
            shortLabel = if (hasMultiOnSameDay) "$baseShort #${key.seqIndex + 1}" else baseShort,
            fullDateLabel = if (hasMultiOnSameDay) "$baseFull (${key.seqIndex + 1}. kayıt)" else baseFull,
            gidaRevenue = gPair?.first,
            dolapRevenue = dPair?.first,
            gidaDisiRevenue = gdPair?.first,
            gidaIsReset = gPair?.second == true,
            dolapIsReset = dPair?.second == true,
            gidaDisiIsReset = gdPair?.second == true
        )
    }

    val dailySlots = orderedDailyKeys.map { key ->
        val (_, catValues, ts) = dailySlotMap.getValue(key)
        val gPair = catValues["GIDA"]
        val dPair = catValues["DOLAP"]
        val gdPair = catValues["GIDA DIŞI"]
        listOfNotNull(gPair?.first, dPair?.first, gdPair?.first).forEach { v ->
            if (v > maxDailySales) maxDailySales = v
        }
        val dateObj = Date(ts)
        val baseShort = shortDateFormat.format(dateObj)
        val baseFull = fullDateFormat.format(dateObj)
        val hasMultiOnSameDay = orderedDailyKeys.count { it.dayMillis == key.dayMillis } > 1
        RevenueTimelineSlot(
            timestampMillis = ts,
            shortLabel = if (hasMultiOnSameDay) "$baseShort #${key.seqIndex + 1}" else baseShort,
            fullDateLabel = if (hasMultiOnSameDay) "$baseFull (${key.seqIndex + 1}. kayıt)" else baseFull,
            gidaRevenue = gPair?.first,
            dolapRevenue = dPair?.first,
            gidaDisiRevenue = gdPair?.first,
            gidaIsReset = gPair?.second == true,
            dolapIsReset = dPair?.second == true,
            gidaDisiIsReset = gdPair?.second == true
        )
    }

    val historyItems = buildList {
        fun appendCategoryHistory(
            categoryKey: String,
            categoryLabel: String,
            categoryColor: Color,
            categoryBgColor: Color,
            allItems: List<InventoryAuditEntity>,
            dailySeries: List<InventoryAuditEntity>,
            useAuditDateDirectly: Boolean
        ) {
            val consolidatedCompById = mutableMapOf<Int, IntervalDailyComputation>()
            dailySeries.forEachIndexed { idx, consolidatedAudit ->
                consolidatedCompById[consolidatedAudit.id] = computeIntervalDailyComputation(
                    items = dailySeries,
                    idx = idx,
                    useAuditDateDirectly = useAuditDateDirectly,
                    zoneId = zoneId
                )
            }
            allItems.forEachIndexed { idx, audit ->
                val ts = resolveAuditRecordTimestamp(audit, useAuditDateDirectly)
                val currentRev = audit.revenue.coerceAtLeast(0.0)
                // Aynı günün konsolide kaydında KPI ve grafikle birebir aynı günlük satışı ve dönem etiketini göster
                val comp = consolidatedCompById[audit.id] ?: computeIntervalDailyComputation(
                    items = allItems,
                    idx = idx,
                    useAuditDateDirectly = useAuditDateDirectly,
                    zoneId = zoneId
                )
                val coveredLabel = if (comp.dailySales != null && comp.coveredStartDate != null && comp.coveredEndDate != null) {
                    val base = formatCoveredSalesPeriod(
                        startDate = comp.coveredStartDate,
                        endDate = comp.coveredEndDate,
                        zoneId = zoneId,
                        shortDateFormat = shortDateFormat,
                        monthShortFormat = monthShortFormat
                    )
                    if (comp.daysBetween > 1L) "$base (${comp.daysBetween}g)" else base
                } else {
                    ""
                }
                add(
                    RevenueHistoryItem(
                        audit = audit,
                        categoryKey = categoryKey,
                        categoryLabel = categoryLabel,
                        categoryColor = categoryColor,
                        categoryBgColor = categoryBgColor,
                        timestampMillis = ts,
                        formattedDate = fullDateFormat.format(Date(ts)),
                        totalRevenue = currentRev,
                        dailySales = comp.dailySales,
                        coveredPeriodLabel = coveredLabel
                    )
                )
            }
        }

        appendCategoryHistory(
            categoryKey = "GIDA",
            categoryLabel = "Gıda",
            categoryColor = GidaLineColor,
            categoryBgColor = Color(0xFFDCFCE7),
            allItems = gidaAudits,
            dailySeries = gidaDailySeries,
            useAuditDateDirectly = useAuditDateGida
        )
        appendCategoryHistory(
            categoryKey = "DOLAP",
            categoryLabel = "Dolap",
            categoryColor = DolapLineColor,
            categoryBgColor = Color(0xFFDBEAFE),
            allItems = dolapAudits,
            dailySeries = dolapDailySeries,
            useAuditDateDirectly = useAuditDateDolap
        )
        appendCategoryHistory(
            categoryKey = "GIDA DIŞI",
            categoryLabel = "Gıda Dışı",
            categoryColor = GidaDisiLineColor,
            categoryBgColor = Color(0xFFFFEDD5),
            allItems = gidaDisiAudits,
            dailySeries = gidaDisiDailySeries,
            useAuditDateDirectly = useAuditDateGidaDisi
        )
    }.sortedWith(
        compareByDescending<RevenueHistoryItem> { it.timestampMillis }
            .thenByDescending { it.audit.updatedAt }
            .thenByDescending { it.audit.createdAt }
            .thenByDescending { it.audit.id }
    )

    return RevenueChartDataset(
        totalSlots = totalSlots,
        dailySlots = dailySlots,
        historyItems = historyItems,
        gidaKpi = gidaKpi,
        dolapKpi = dolapKpi,
        gidaDisiKpi = gidaDisiKpi,
        gidaDailyRows = categoryDailyRowMaps["GIDA"]?.values?.sortedByDescending { it.timestampMillis }.orEmpty(),
        dolapDailyRows = categoryDailyRowMaps["DOLAP"]?.values?.sortedByDescending { it.timestampMillis }.orEmpty(),
        gidaDisiDailyRows = categoryDailyRowMaps["GIDA DIŞI"]?.values?.sortedByDescending { it.timestampMillis }.orEmpty(),
        totalMaxAxisValue = calculateNiceMaxAxis(maxTotalRevenue),
        dailyMaxAxisValue = calculateNiceMaxAxis(maxDailySales),
        hasAnyCycleReset = hasAnyCycleReset,
        latestCycleResetTimestamp = latestCycleResetTs,
        latestDailyCycleResetTimestamp = latestDailyCycleResetTs
    )
}

internal fun calculateNiceMaxAxis(rawMax: Double): Double {
    if (rawMax <= 0.0 || rawMax.isNaN() || rawMax.isInfinite()) return 1000.0
    val padded = rawMax * 1.15
    val magnitude = 10.0.pow(floor(log10(padded)))
    val normalized = padded / magnitude
    val niceStep = when {
        normalized <= 1.0 -> 1.0
        normalized <= 1.5 -> 1.5
        normalized <= 2.0 -> 2.0
        normalized <= 2.5 -> 2.5
        normalized <= 3.0 -> 3.0
        normalized <= 4.0 -> 4.0
        normalized <= 5.0 -> 5.0
        normalized <= 6.0 -> 6.0
        normalized <= 8.0 -> 8.0
        else -> 10.0
    }
    return ceil(niceStep * magnitude)
}

internal fun formatRevenueFullTl(amount: Double): String {
    val safe = if (amount.isNaN() || amount.isInfinite() || amount < 0.0) 0.0 else amount
    return TurkishFormat.formatIntegerTl(safe)
}

internal fun formatSignedDiffTl(diff: Double): String {
    val safe = if (diff.isNaN() || diff.isInfinite()) 0.0 else diff
    return TurkishFormat.formatSignedIntegerTl(safe)
}

private fun formatRevenueAxisTl(amount: Double): String {
    val safe = if (amount.isNaN() || amount.isInfinite() || amount < 0.0) 0.0 else amount
    val trLocale = TurkishFormat.LOCALE
    return when {
        safe >= 1_000_000.0 -> {
            val millions = safe / 1_000_000.0
            if (abs(millions - millions.roundToInt()) < 0.05) {
                "₺${millions.roundToInt()}M"
            } else {
                String.format(trLocale, "₺%.1fM", millions)
            }
        }
        safe >= 1_000.0 -> {
            val thousands = safe / 1_000.0
            if (abs(thousands - thousands.roundToInt()) < 0.05) {
                "₺${thousands.roundToInt()}B"
            } else {
                String.format(trLocale, "₺%.1fB", thousands)
            }
        }
        else -> "₺${safe.roundToInt()}"
    }
}

private enum class RevenueInventoryScope {
    PERIODIC,
    CONTINUOUS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RevenueAnalyticsTabContent(
    revenueAudits: List<InventoryAuditEntity>,
    continuousAudits: List<InventoryAuditEntity> = emptyList(),
    onDeleteRevenueAudit: (InventoryAuditEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedScope by rememberSaveable { mutableStateOf(RevenueInventoryScope.PERIODIC) }
    var showAllHistoryModal by rememberSaveable { mutableStateOf(false) }
    var selectedDailyCategoryKey by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDeleteItem by remember { mutableStateOf<RevenueHistoryItem?>(null) }

    var selectedContinuousPeriodKey by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedContinuousCategoryKey by rememberSaveable { mutableStateOf<String?>(null) }
    var showAllContinuousHistory by rememberSaveable { mutableStateOf(false) }
    var showAllContinuousHistoryDaily by rememberSaveable { mutableStateOf(true) }

    val dataset = remember(revenueAudits) {
        buildRevenueChartDataset(revenueAudits = revenueAudits)
    }
    val continuousDataset = remember(continuousAudits, selectedContinuousPeriodKey) {
        buildContinuousRevenueDataset(
            allAudits = continuousAudits,
            selectedPeriodKey = selectedContinuousPeriodKey
        )
    }

    var chartMode by rememberSaveable { mutableStateOf(RevenueChartMode.TOTAL_REVENUE) }
    var showCurrentCycleOnly by rememberSaveable { mutableStateOf(false) }

    val baseActiveSlots = if (chartMode == RevenueChartMode.TOTAL_REVENUE) {
        dataset.totalSlots
    } else {
        dataset.dailySlots
    }
    val activeResetTs = if (chartMode == RevenueChartMode.TOTAL_REVENUE) {
        dataset.latestCycleResetTimestamp
    } else {
        dataset.latestDailyCycleResetTimestamp ?: dataset.latestCycleResetTimestamp
    }
    val activeSlots = remember(baseActiveSlots, showCurrentCycleOnly, activeResetTs) {
        if (showCurrentCycleOnly && activeResetTs != null) {
            val filtered = baseActiveSlots.filter { it.timestampMillis >= activeResetTs }
            filtered.ifEmpty { baseActiveSlots }
        } else {
            baseActiveSlots
        }
    }
    val activeMaxAxisValue = remember(activeSlots, chartMode, dataset.totalMaxAxisValue, dataset.dailyMaxAxisValue, showCurrentCycleOnly) {
        if (!showCurrentCycleOnly) {
            if (chartMode == RevenueChartMode.TOTAL_REVENUE) {
                dataset.totalMaxAxisValue
            } else {
                dataset.dailyMaxAxisValue
            }
        } else {
            val maxVal = activeSlots.flatMap { slot ->
                listOfNotNull(slot.gidaRevenue, slot.dolapRevenue, slot.gidaDisiRevenue)
            }.maxOrNull() ?: 0.0
            calculateNiceMaxAxis(maxVal)
        }
    }

    var selectedSlotIndex by remember(activeSlots.size, chartMode, showCurrentCycleOnly) {
        mutableStateOf<Int?>(null)
    }

    // 3 ayrı kategorinin en güncel toplam cirolarının mağaza toplamı
    val latestCombinedStoreRevenue = dataset.gidaKpi.latestRevenue +
        dataset.dolapKpi.latestRevenue +
        dataset.gidaDisiKpi.latestRevenue

    val latestCombinedDailySales = (dataset.gidaKpi.dailyDiff?.coerceAtLeast(0.0) ?: 0.0) +
        (dataset.dolapKpi.dailyDiff?.coerceAtLeast(0.0) ?: 0.0) +
        (dataset.gidaDisiKpi.dailyDiff?.coerceAtLeast(0.0) ?: 0.0)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("analytics_revenue_tab_list"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Üst Kapsam Seçici: Parçalı Envanter (3) | Sürekli Envanter (4)
        item(key = "revenue_scope_switcher") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("revenue_scope_switcher"),
                shape = RoundedCornerShape(14.dp),
                color = Slate100,
                border = BorderStroke(1.dp, Slate200)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val scopeOptions = listOf(
                        Triple(RevenueInventoryScope.PERIODIC, "Parçalı Envanter", "3"),
                        Triple(RevenueInventoryScope.CONTINUOUS, "Sürekli Envanter", "4")
                    )
                    scopeOptions.forEach { (scope, label, countText) ->
                        val isSelected = selectedScope == scope
                        val tag = if (scope == RevenueInventoryScope.PERIODIC) {
                            "revenue_scope_periodic"
                        } else {
                            "revenue_scope_continuous"
                        }
                        Surface(
                            onClick = { selectedScope = scope },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) Color.White else Color.Transparent,
                            shadowElevation = if (isSelected) 1.5.dp else 0.dp,
                            border = if (isSelected) BorderStroke(1.dp, Slate200.copy(alpha = 0.7f)) else null,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag(tag)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (isSelected) Slate900 else Slate700.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isSelected) TurquoiseLight.copy(alpha = 0.7f) else Slate200.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        text = countText,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) TurquoiseDark else Slate700,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (selectedScope == RevenueInventoryScope.PERIODIC) {
        // 0. KURUMSAL MAĞAZA TOPLAM ÖZETİ KARTI
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("revenue_store_executive_summary"),
                shape = RoundedCornerShape(16.dp),
                color = Slate900,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1.15f)) {
                        Text(
                            text = "TOPLAM MAĞAZA CİROSU",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            color = Color.White.copy(alpha = 0.65f),
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        AutoSizeMetricText(
                            text = formatRevenueFullTl(latestCombinedStoreRevenue),
                            maxFontSize = 23.sp,
                            minFontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Gıda + Dolap + Gıda Dışı güncel toplamı",
                            fontSize = 10.5.sp,
                            color = Color.White.copy(alpha = 0.62f),
                            maxLines = 2,
                            lineHeight = 13.5.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TurquoisePrimary.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "Günlük Hız",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TurquoiseLight,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            AutoSizeMetricText(
                                text = if (latestCombinedDailySales > 0.0) {
                                    "+${formatRevenueFullTl(latestCombinedDailySales)}"
                                } else {
                                    "—"
                                },
                                maxFontSize = 15.sp,
                                minFontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TurquoisePrimary
                            )
                        }
                    }
                }
            }
        }

        // 1. ÜST KISIM: 3 KURUMSAL BEYAZ KPI KARTI (ÜST VURGU ÇİZGİLİ)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RevenueCategoryKpiCard(
                    title = "Gıda",
                    kpi = dataset.gidaKpi,
                    icon = Icons.Default.Storefront,
                    accentColor = GidaLineColor,
                    titleColor = Color(0xFF166534),
                    valueColor = Slate900,
                    iconBgColor = Color(0xFFDCFCE7),
                    borderColor = Slate200,
                    onClick = { selectedDailyCategoryKey = "GIDA" },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("kpi_card_gida")
                )
                RevenueCategoryKpiCard(
                    title = "Dolap",
                    kpi = dataset.dolapKpi,
                    icon = Icons.Default.Kitchen,
                    accentColor = DolapLineColor,
                    titleColor = Color(0xFF1E40AF),
                    valueColor = Slate900,
                    iconBgColor = Color(0xFFDBEAFE),
                    borderColor = Slate200,
                    onClick = { selectedDailyCategoryKey = "DOLAP" },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("kpi_card_dolap")
                )
                RevenueCategoryKpiCard(
                    title = "Gıda Dışı",
                    kpi = dataset.gidaDisiKpi,
                    icon = Icons.Default.Inventory2,
                    accentColor = GidaDisiLineColor,
                    titleColor = Color(0xFF9A3412),
                    valueColor = Slate900,
                    iconBgColor = Color(0xFFFFEDD5),
                    borderColor = Slate200,
                    onClick = { selectedDailyCategoryKey = "GIDA DIŞI" },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("kpi_card_gida_disi")
                )
            }
        }

        // 2. TAM GENİŞLİKTE, YUVARLAK KÖŞELİ (16.dp), BEYAZ ARKA PLANLI ÇOKLU ÇİZGİ GRAFİK KARTI
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("revenue_line_chart_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Slate200),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    // Dinamik Grafik Başlığı + Güncel Özet Rozeti
                    val chartTitle = if (chartMode == RevenueChartMode.TOTAL_REVENUE) {
                        "Kategori Bazlı Toplam Ciro"
                    } else {
                        "Kategori Bazlı Günlük Satış"
                    }
                    val chartSubtitle = if (chartMode == RevenueChartMode.TOTAL_REVENUE) {
                        "Parçalı envanter kümülatif ciro seyri (₺)"
                    } else {
                        "Giriş günü hariç tamamlanan günlere göre satış (₺/gün)"
                    }
                    val badgeAmount = if (chartMode == RevenueChartMode.TOTAL_REVENUE) {
                        latestCombinedStoreRevenue
                    } else {
                        latestCombinedDailySales
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = chartTitle,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate900
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = chartSubtitle,
                                fontSize = 11.5.sp,
                                color = Slate500
                            )
                        }

                        if (badgeAmount > 0.0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFF0FDFA),
                                border = BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = if (chartMode == RevenueChartMode.DAILY_SALES) {
                                        "+${formatRevenueFullTl(badgeAmount)}/gün"
                                    } else {
                                        formatRevenueFullTl(badgeAmount)
                                    },
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TurquoiseDark,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .testTag("revenue_summary_badge"),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Grafik Modu Seçici: Toplam Ciro / Günlük Satış (Kurumsal Slate100 track)
                    val modeOptions = listOf(
                        RevenueChartMode.TOTAL_REVENUE to "Toplam Ciro",
                        RevenueChartMode.DAILY_SALES to "Günlük Satış"
                    )
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("revenue_chart_mode_segmented_row")
                    ) {
                        modeOptions.forEachIndexed { index, (mode, label) ->
                            val isSelected = chartMode == mode
                            SegmentedButton(
                                selected = isSelected,
                                onClick = { chartMode = mode },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = modeOptions.size,
                                    baseShape = RoundedCornerShape(10.dp)
                                ),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = Slate900,
                                    activeContentColor = Color.White,
                                    activeBorderColor = Slate900,
                                    inactiveContainerColor = Slate50,
                                    inactiveContentColor = Slate700,
                                    inactiveBorderColor = Slate200
                                ),
                                icon = {},
                                modifier = Modifier.testTag(
                                    if (mode == RevenueChartMode.TOTAL_REVENUE) {
                                        "chart_mode_total_revenue"
                                    } else {
                                        "chart_mode_daily_sales"
                                    }
                                )
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Renk Lejantı
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Slate50)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RevenueLegendItem(color = GidaLineColor, label = "Gıda")
                        RevenueLegendItem(color = DolapLineColor, label = "Dolap")
                        RevenueLegendItem(color = GidaDisiLineColor, label = "Gıda Dışı")
                    }

                    // Sayım dönemi sıfırlaması varsa grafik ölçeğini net görmek için dönem filtresi
                    if (dataset.hasAnyCycleReset) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(false to "Tüm Dönemler", true to "Güncel Dönem").forEach { (currentOnly, label) ->
                                val isSelected = showCurrentCycleOnly == currentOnly
                                Surface(
                                    onClick = { showCurrentCycleOnly = currentOnly },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) TurquoisePrimary.copy(alpha = 0.14f) else Color(0xFFF8FAFC),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) TurquoisePrimary else Slate200
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag(if (currentOnly) "revenue_cycle_current_only" else "revenue_cycle_all")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            color = if (isSelected) TurquoiseDark else Slate700,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (activeSlots.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp, horizontal = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFF0FDFA)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ShowChart,
                                    contentDescription = "Ciro verisi yok",
                                    tint = TurquoisePrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (chartMode == RevenueChartMode.DAILY_SALES && dataset.totalSlots.isNotEmpty()) {
                                    "Günlük satış hesaplanacak veri yok"
                                } else {
                                    "Henüz ciro kaydı bulunmuyor"
                                },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate800,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (chartMode == RevenueChartMode.DAILY_SALES && dataset.totalSlots.isNotEmpty()) {
                                    "Envanter Takip ekranından yeni haftalık ciro verisi girdikçe kayıtlar arası günlük satış hızı burada çizilir."
                                } else {
                                    "Envanter Takip ekranından Gıda, Dolap veya Gıda Dışı ciro verisi girdiğinizde grafik otomatik olarak güncellenir."
                                },
                                fontSize = 11.5.sp,
                                color = Slate500,
                                textAlign = TextAlign.Center,
                                lineHeight = 16.sp
                            )
                        }
                    } else {
                        // Çoklu Çizgi + Area Grafik (Saf Compose Canvas - Dönem sıfırlamasında çizgi kırılır)
                        MultiLineRevenueCanvasChart(
                            slots = activeSlots,
                            maxAxisValue = activeMaxAxisValue,
                            isDailyMode = chartMode == RevenueChartMode.DAILY_SALES,
                            selectedIndex = selectedSlotIndex,
                            onSelectIndex = { idx ->
                                selectedSlotIndex = if (selectedSlotIndex == idx) null else idx
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(244.dp)
                                .testTag("revenue_multi_line_canvas")
                        )

                        // Seçili tarih detayı (Grafik üzerine dokunulursa)
                        val activeSlot = selectedSlotIndex?.let { activeSlots.getOrNull(it) }
                        if (activeSlot != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, Slate200)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = if (chartMode == RevenueChartMode.DAILY_SALES) {
                                            "${activeSlot.fullDateLabel} • Günlük Satış"
                                        } else {
                                            activeSlot.fullDateLabel
                                        },
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Slate800
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        SelectedDateValuePill(
                                            label = "Gıda",
                                            value = activeSlot.gidaRevenue,
                                            color = GidaLineColor,
                                            isSignedDaily = chartMode == RevenueChartMode.DAILY_SALES
                                        )
                                        SelectedDateValuePill(
                                            label = "Dolap",
                                            value = activeSlot.dolapRevenue,
                                            color = DolapLineColor,
                                            isSignedDaily = chartMode == RevenueChartMode.DAILY_SALES
                                        )
                                        SelectedDateValuePill(
                                            label = "Gıda Dışı",
                                            value = activeSlot.gidaDisiRevenue,
                                            color = GidaDisiLineColor,
                                            isSignedDaily = chartMode == RevenueChartMode.DAILY_SALES
                                        )
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tarih detaylarını görmek için grafikteki noktalara dokunabilirsiniz",
                                fontSize = 10.5.sp,
                                color = Slate400,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // 3. SATIŞ GEÇMİŞİ (Ana sayfada en fazla son 5 kayıt + "Tüm Geçmişi Gör" butonu)
        if (dataset.historyItems.isNotEmpty()) {
            item {
                val recentHistory = remember(dataset.historyItems) {
                    dataset.historyItems.take(5)
                }
                val totalRecordCount = dataset.historyItems.size
                val showDailyMode = chartMode == RevenueChartMode.DAILY_SALES

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("revenue_sales_history_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Slate200)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Satış Geçmişi",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Slate900,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (totalRecordCount > 5) {
                                        "Son 5 kayıt gösteriliyor (Toplam $totalRecordCount)"
                                    } else {
                                        "Son $totalRecordCount ciro kaydı"
                                    },
                                    fontSize = 11.5.sp,
                                    color = Slate500,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Surface(
                                color = TurquoiseLight.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (showDailyMode) "Günlük Satış" else "Toplam Ciro",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TurquoiseDark,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = Slate100, thickness = 1.dp)

                        recentHistory.forEachIndexed { idx, historyItem ->
                            if (idx > 0) {
                                HorizontalDivider(
                                    color = Slate100,
                                    thickness = 1.dp
                                )
                            }

                            val displayAmount = if (showDailyMode && historyItem.dailySales != null) {
                                historyItem.dailySales
                            } else {
                                historyItem.totalRevenue
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp)
                                    .testTag("revenue_history_row_${historyItem.audit.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            color = historyItem.categoryBgColor,
                                            shape = RoundedCornerShape(7.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(historyItem.categoryColor)
                                                )
                                                Text(
                                                    text = historyItem.categoryLabel,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = historyItem.categoryColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Text(
                                            text = historyItem.formattedDate,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Slate700,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    if (historyItem.audit.notes.isNotBlank()) {
                                        Text(
                                            text = historyItem.audit.notes.trim(),
                                            fontSize = 11.sp,
                                            color = Slate500,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        val isDailyAmount = showDailyMode && historyItem.dailySales != null
                                        val amountText = if (isDailyAmount) {
                                            formatSignedDiffTl(displayAmount)
                                        } else {
                                            formatRevenueFullTl(displayAmount)
                                        }
                                        val amountColor = when {
                                            !isDailyAmount -> TurquoiseDark
                                            displayAmount > 0.0 -> PositiveDiffColor
                                            displayAmount < 0.0 -> NegativeDiffColor
                                            else -> Slate700
                                        }
                                        AutoSizeMetricText(
                                            text = amountText,
                                            maxFontSize = 14.sp,
                                            minFontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = amountColor
                                        )
                                        if (isDailyAmount) {
                                            val detailText = if (historyItem.coveredPeriodLabel.isNotBlank()) {
                                                "${historyItem.coveredPeriodLabel} • Top: ${formatRevenueFullTl(historyItem.totalRevenue)}"
                                            } else {
                                                "Top: ${formatRevenueFullTl(historyItem.totalRevenue)}"
                                            }
                                            Text(
                                                text = detailText,
                                                fontSize = 9.5.sp,
                                                color = Slate500,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = { pendingDeleteItem = historyItem },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("delete_revenue_audit_${historyItem.audit.id}")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(ExpiredRedContainer.copy(alpha = 0.55f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Kaydı Sil",
                                                tint = ExpiredRed,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (totalRecordCount > 5) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                onClick = { showAllHistoryModal = true },
                                shape = RoundedCornerShape(12.dp),
                                color = TurquoiseLight.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("view_all_revenue_history_button")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = null,
                                        tint = TurquoiseDark,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Tüm Geçmişi Gör ($totalRecordCount Kayıt)",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = TurquoiseDark,
                                        maxLines = 2,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = TurquoiseDark,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        } else {
            item(key = "continuous_revenue_section") {
                ContinuousRevenueSectionContent(
                    dataset = continuousDataset,
                    onSelectPeriodKey = { selectedContinuousPeriodKey = it },
                    onCategoryClick = { meta -> selectedContinuousCategoryKey = meta.key },
                    onOpenAllHistory = { isDaily ->
                        showAllContinuousHistoryDaily = isDaily
                        showAllContinuousHistory = true
                    },
                    onDeleteAuditRequest = { item -> pendingDeleteItem = item }
                )
            }
        }
    }

    if (showAllHistoryModal) {
        AllRevenueHistoryModal(
            items = dataset.historyItems,
            showDailySales = chartMode == RevenueChartMode.DAILY_SALES,
            onDeleteRequest = { item -> pendingDeleteItem = item },
            onDismiss = { showAllHistoryModal = false }
        )
    }

    if (showAllContinuousHistory) {
        AllRevenueHistoryModal(
            items = continuousDataset.historyItems,
            showDailySales = showAllContinuousHistoryDaily,
            onDeleteRequest = { item -> pendingDeleteItem = item },
            onDismiss = { showAllContinuousHistory = false }
        )
    }

    selectedDailyCategoryKey?.let { catKey ->
        when (catKey) {
            "GIDA" -> CategoryDailySalesBottomSheet(
                categoryKey = "GIDA",
                categoryTitle = "Gıda",
                categoryIcon = Icons.Default.Storefront,
                accentColor = GidaLineColor,
                iconBgColor = Color(0xFFDCFCE7),
                titleColor = Color(0xFF166534),
                dailyRows = dataset.gidaDailyRows,
                onDismiss = { selectedDailyCategoryKey = null }
            )
            "DOLAP" -> CategoryDailySalesBottomSheet(
                categoryKey = "DOLAP",
                categoryTitle = "Dolap",
                categoryIcon = Icons.Default.Kitchen,
                accentColor = DolapLineColor,
                iconBgColor = Color(0xFFDBEAFE),
                titleColor = Color(0xFF1E40AF),
                dailyRows = dataset.dolapDailyRows,
                onDismiss = { selectedDailyCategoryKey = null }
            )
            "GIDA DIŞI" -> CategoryDailySalesBottomSheet(
                categoryKey = "GIDA DIŞI",
                categoryTitle = "Gıda Dışı",
                categoryIcon = Icons.Default.Inventory2,
                accentColor = GidaDisiLineColor,
                iconBgColor = Color(0xFFFFEDD5),
                titleColor = Color(0xFF9A3412),
                dailyRows = dataset.gidaDisiDailyRows,
                onDismiss = { selectedDailyCategoryKey = null }
            )
        }
    }

    selectedContinuousCategoryKey?.let { catKey ->
        val meta = CONTINUOUS_CATEGORY_METAS.find { it.key == catKey }
        if (meta != null) {
            CategoryDailySalesBottomSheet(
                categoryKey = meta.key,
                categoryTitle = meta.fullLabel,
                categoryIcon = meta.icon,
                accentColor = meta.accentColor,
                iconBgColor = meta.iconBgColor,
                titleColor = meta.titleColor,
                dailyRows = continuousDataset.dailyRowsByCategory[meta.key].orEmpty(),
                onDismiss = { selectedContinuousCategoryKey = null }
            )
        }
    }

    pendingDeleteItem?.let { itemToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteItem = null },
            containerColor = Color.White,
            title = {
                Text(
                    text = "Ciro Kaydını Sil",
                    fontWeight = FontWeight.Bold,
                    color = Slate900
                )
            },
            text = {
                Text(
                    text = "${itemToDelete.categoryLabel} • ${itemToDelete.formattedDate} tarihli ${formatRevenueFullTl(itemToDelete.totalRevenue)} tutarındaki ciro kaydını silmek istediğinize emin misiniz?",
                    color = Slate700,
                    fontSize = 13.5.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRevenueAudit(itemToDelete.audit)
                        pendingDeleteItem = null
                        Toast.makeText(context, "Ciro kaydı silindi", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpiredRed),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("confirm_delete_revenue_audit")
                ) {
                    Text("Sil", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteItem = null },
                    modifier = Modifier.testTag("cancel_delete_revenue_audit")
                ) {
                    Text("Vazgeç", color = Slate700, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun RevenueCategoryKpiCard(
    title: String,
    kpi: CategoryRevenueKpi,
    icon: ImageVector,
    accentColor: Color,
    titleColor: Color,
    valueColor: Color,
    iconBgColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formattedValue = formatRevenueFullTl(kpi.latestRevenue)
    val valueFontSize = when {
        formattedValue.length <= 8 -> 14.5.sp
        formattedValue.length <= 11 -> 12.5.sp
        else -> 11.sp
    }

    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Kategori renk üst vurgu şeridi
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(accentColor)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = iconBgColor,
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(7.dp))
                AutoSizeMetricText(
                    text = formattedValue,
                    maxFontSize = valueFontSize,
                    minFontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    color = valueColor,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(thickness = 0.7.dp, color = Slate100)
                Spacer(modifier = Modifier.height(5.dp))

                // Günlük Satış / Tamamlanan Gün Bilgisi
                val dailyDiff = kpi.dailyDiff
                if (dailyDiff != null) {
                    val roundedDiff = dailyDiff.roundToLong()
                    val diffTextColor = when {
                        roundedDiff > 0L -> PositiveDiffColor
                        roundedDiff < 0L -> NegativeDiffColor
                        else -> Slate700
                    }
                    val diffBadgeBg = when {
                        roundedDiff > 0L -> Color(0xFF16A34A).copy(alpha = 0.11f)
                        roundedDiff < 0L -> Color(0xFFDC2626).copy(alpha = 0.11f)
                        else -> Slate100
                    }
                    val formattedDiff = formatSignedDiffTl(dailyDiff)

                    val periodSuffix = kpi.coveredPeriodLabel
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                kpi.isSingleRecordBaseline && periodSuffix.isNotBlank() && kpi.daysBetween > 1L ->
                                    "İlk ($periodSuffix)"
                                kpi.isSingleRecordBaseline && periodSuffix.isNotBlank() ->
                                    "$periodSuffix (İlk)"
                                kpi.isSingleRecordBaseline ->
                                    "İlk Kayıt Ort."
                                periodSuffix.isNotBlank() && kpi.daysBetween > 1L ->
                                    "$periodSuffix (${kpi.daysBetween}g)"
                                periodSuffix.isNotBlank() ->
                                    "$periodSuffix satışı"
                                kpi.daysBetween > 1L ->
                                    "Ort. (${kpi.daysBetween}g)"
                                else ->
                                    "Günlük Satış"
                            },
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium,
                            color = Slate700.copy(alpha = 0.72f),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Slate400,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = diffBadgeBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AutoSizeMetricText(
                            text = formattedDiff,
                            maxFontSize = if (formattedDiff.length <= 9) 10.sp else 9.sp,
                            minFontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = diffTextColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.5.dp)
                        )
                    }
                } else {
                    Text(
                        text = if (kpi.recordCount > 0) "İlk kayıt" else "Kayıt yok",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = Slate700.copy(alpha = 0.65f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun RevenueLegendItem(
    color: Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = Slate700
        )
    }
}

@Composable
private fun SelectedDateValuePill(
    label: String,
    value: Double?,
    color: Color,
    isSignedDaily: Boolean = false
) {
    Column(horizontalAlignment = Alignment.Start) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                color = Slate500,
                fontWeight = FontWeight.Medium
            )
        }
        val textValue = when {
            value == null -> "—"
            isSignedDaily -> formatSignedDiffTl(value)
            else -> formatRevenueFullTl(value)
        }
        val valueColor = when {
            value == null -> Slate400
            isSignedDaily && value < 0.0 -> NegativeDiffColor
            else -> Slate900
        }
        Text(
            text = textValue,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
private fun MultiLineRevenueCanvasChart(
    slots: List<RevenueTimelineSlot>,
    maxAxisValue: Double,
    isDailyMode: Boolean,
    selectedIndex: Int?,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val fontFamily = MaterialTheme.typography.bodySmall.fontFamily
    val yAxisTextStyle = remember(fontFamily) {
        TextStyle(
            color = Slate500,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = fontFamily
        )
    }
    val xAxisTextStyle = remember(fontFamily) {
        TextStyle(
            color = Slate500,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = fontFamily
        )
    }
    val selectedXAxisTextStyle = remember(fontFamily) {
        TextStyle(
            color = Slate900,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = fontFamily
        )
    }

    val yStepCount = 4

    Canvas(
        modifier = modifier.pointerInput(slots) {
            detectTapGestures { tapOffset ->
                if (slots.isEmpty()) return@detectTapGestures
                val leftPaddingPx = 56.dp.toPx()
                val rightPaddingPx = 14.dp.toPx()
                val plotWidth = (size.width - leftPaddingPx - rightPaddingPx).coerceAtLeast(1f)
                if (slots.size == 1) {
                    onSelectIndex(0)
                } else {
                    val clampedX = (tapOffset.x - leftPaddingPx).coerceIn(0f, plotWidth)
                    val fraction = clampedX / plotWidth
                    val nearestIndex = (fraction * (slots.size - 1)).roundToInt()
                        .coerceIn(0, slots.lastIndex)
                    onSelectIndex(nearestIndex)
                }
            }
        }
    ) {
        val leftPadding = 56.dp.toPx()
        val rightPadding = 14.dp.toPx()
        val topPadding = 14.dp.toPx()
        val bottomPadding = 28.dp.toPx()

        val plotWidth = (size.width - leftPadding - rightPadding).coerceAtLeast(1f)
        val plotHeight = (size.height - topPadding - bottomPadding).coerceAtLeast(1f)
        val plotBottom = topPadding + plotHeight
        val safeMaxAxis = maxAxisValue.coerceAtLeast(1.0)

        val dashedGridEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)

        // 1. Yatay Izgara Çizgileri ve Dinamik Y Ekseni (₺) Ölçeklemesi
        for (step in 0..yStepCount) {
            val fraction = step.toFloat() / yStepCount.toFloat()
            val y = plotBottom - (fraction * plotHeight)
            val axisValue = safeMaxAxis * fraction

            drawLine(
                color = if (step == 0) Slate200 else Slate200.copy(alpha = 0.75f),
                start = Offset(leftPadding, y),
                end = Offset(leftPadding + plotWidth, y),
                strokeWidth = if (step == 0) 1.2.dp.toPx() else 1.dp.toPx(),
                pathEffect = if (step == 0) null else dashedGridEffect
            )

            val label = formatRevenueAxisTl(axisValue)
            val measured = textMeasurer.measure(text = label, style = yAxisTextStyle)
            val labelX = (leftPadding - measured.size.width - 8.dp.toPx()).coerceAtLeast(0f)
            val labelY = (y - measured.size.height / 2f).coerceIn(0f, size.height - measured.size.height)
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(labelX, labelY)
            )
        }

        // Koordinat hesaplayıcılar (çizgilerin ekran dışına taşmasını engelleyen güvenli sınırlar)
        fun xForIndex(index: Int): Float {
            return if (slots.size <= 1) {
                leftPadding + plotWidth / 2f
            } else {
                leftPadding + (index.toFloat() / (slots.size - 1).toFloat()) * plotWidth
            }
        }

        fun yForRevenue(revenue: Double): Float {
            val normalized = (revenue / safeMaxAxis).coerceIn(0.0, 1.0).toFloat()
            return (plotBottom - (normalized * plotHeight)).coerceIn(topPadding, plotBottom)
        }

        // Seçili tarih dikey kılavuz çizgisi
        if (selectedIndex != null && selectedIndex in slots.indices) {
            val selX = xForIndex(selectedIndex)
            drawLine(
                color = TurquoisePrimary.copy(alpha = 0.45f),
                start = Offset(selX, topPadding),
                end = Offset(selX, plotBottom),
                strokeWidth = 1.4.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            )
        }

        // 2. X Ekseni Tarih Etiketleri: Çakışmayı önlemek için yalnızca ilk, orta ve son tarih
        val labelIndices = buildSet {
            when {
                slots.size <= 3 -> {
                    for (i in slots.indices) add(i)
                }
                else -> {
                    add(0)
                    add(slots.size / 2)
                    add(slots.lastIndex)
                }
            }
        }

        labelIndices.forEach { idx ->
            val x = xForIndex(idx)
            val isSelected = idx == selectedIndex
            val measured = textMeasurer.measure(
                text = slots[idx].shortLabel,
                style = if (isSelected) selectedXAxisTextStyle else xAxisTextStyle
            )
            val textX = (x - measured.size.width / 2f)
                .coerceIn(leftPadding - 6.dp.toPx(), size.width - measured.size.width)
            val textY = plotBottom + 8.dp.toPx()
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(textX, textY)
            )
        }

        // 2b. Dönem sıfırlama noktalarına ince dikey ayırıcı çizgi (Toplam Ciro görünümünde)
        if (!isDailyMode) {
            val resetMarkerStyle = TextStyle(
                color = Slate500,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily
            )
            val resetIndices = slots.indices.filter { idx ->
                idx > 0 && (slots[idx].gidaIsReset || slots[idx].dolapIsReset || slots[idx].gidaDisiIsReset)
            }
            resetIndices.forEach { idx ->
                val rx = xForIndex(idx)
                drawLine(
                    color = Slate400.copy(alpha = 0.55f),
                    start = Offset(rx, topPadding),
                    end = Offset(rx, plotBottom),
                    strokeWidth = 1.1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                )
                if (resetIndices.size == 1) {
                    val measured = textMeasurer.measure(text = "Yeni Dönem", style = resetMarkerStyle)
                    val tx = (rx - measured.size.width / 2f)
                        .coerceIn(leftPadding, size.width - rightPadding - measured.size.width)
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(tx, (topPadding - measured.size.height - 1.dp.toPx()).coerceAtLeast(0f))
                    )
                }
            }
        }

        // 3. Her kategori için dönem bazlı kırılmış segmentler oluştur (eski dönemden yeni döneme dikey uçurum çizme!)
        fun buildSegments(
            valueSelector: (RevenueTimelineSlot) -> Double?,
            resetSelector: (RevenueTimelineSlot) -> Boolean
        ): List<List<Pair<Int, Offset>>> {
            val segments = mutableListOf<MutableList<Pair<Int, Offset>>>()
            var currentSegment = mutableListOf<Pair<Int, Offset>>()
            slots.forEachIndexed { idx, slot ->
                val rev = valueSelector(slot)
                if (rev != null) {
                    if (!isDailyMode && resetSelector(slot) && currentSegment.isNotEmpty()) {
                        segments.add(currentSegment)
                        currentSegment = mutableListOf()
                    }
                    val safePlotVal = if (isDailyMode) rev.coerceAtLeast(0.0) else rev
                    currentSegment.add(idx to Offset(xForIndex(idx), yForRevenue(safePlotVal)))
                }
            }
            if (currentSegment.isNotEmpty()) {
                segments.add(currentSegment)
            }
            return segments
        }

        val seriesConfigs = listOf(
            GidaLineColor to buildSegments({ it.gidaRevenue }, { it.gidaIsReset }),
            DolapLineColor to buildSegments({ it.dolapRevenue }, { it.dolapIsReset }),
            GidaDisiLineColor to buildSegments({ it.gidaDisiRevenue }, { it.gidaDisiIsReset })
        )

        // 3a. Area Chart Dolgusu (her dönem segmenti için ayrı)
        seriesConfigs.forEach { (color, segments) ->
            segments.forEach { points ->
                if (points.size >= 2) {
                    val areaPath = Path().apply {
                        moveTo(points.first().second.x, plotBottom)
                        points.forEach { (_, pt) ->
                            lineTo(pt.x, pt.y)
                        }
                        lineTo(points.last().second.x, plotBottom)
                        close()
                    }
                    drawPath(
                        path = areaPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                color.copy(alpha = 0.12f),
                                color.copy(alpha = 0.01f)
                            ),
                            startY = topPadding,
                            endY = plotBottom
                        )
                    )
                }
            }
        }

        // 3b. Noktaları Birleştiren Çizgiler (her dönem segmenti için ayrı)
        val lineStrokeWidth = 3.dp.toPx()
        seriesConfigs.forEach { (color, segments) ->
            segments.forEach { points ->
                if (points.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(points.first().second.x, points.first().second.y)
                        for (i in 1 until points.size) {
                            lineTo(points[i].second.x, points[i].second.y)
                        }
                    }
                    drawPath(
                        path = linePath,
                        color = color,
                        style = Stroke(
                            width = lineStrokeWidth,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
        }

        // 3c. Birleşim Noktalarına Yuvarlak Noktalar (Dot)
        val outerDotRadius = 5.dp.toPx()
        val innerDotRadius = 3.4.dp.toPx()
        seriesConfigs.forEach { (color, segments) ->
            segments.forEach { points ->
                points.forEach { (idx, center) ->
                    val isSelected = idx == selectedIndex
                    val haloRadius = if (isSelected) 6.8.dp.toPx() else outerDotRadius
                    val coreRadius = if (isSelected) 4.6.dp.toPx() else innerDotRadius
                    drawCircle(
                        color = Color.White,
                        radius = haloRadius,
                        center = center
                    )
                    drawCircle(
                        color = color,
                        radius = coreRadius,
                        center = center
                    )
                }
            }
        }
    }
}
