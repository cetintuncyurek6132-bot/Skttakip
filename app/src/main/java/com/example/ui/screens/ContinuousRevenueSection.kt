package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.BakeryDining
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.SetMeal
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.ui.components.AutoSizeMetricText
import com.example.ui.components.CategoryDailySaleRow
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
import com.example.ui.viewmodel.CONTINUOUS_AUDIT_CATEGORIES
import com.example.ui.viewmodel.formatContinuousPeriodKeyLabel
import com.example.ui.viewmodel.millisToLocalDate
import com.example.ui.viewmodel.normalizeContinuousPeriodKey
import com.example.ui.viewmodel.normalizeInventoryCategoryKey
import com.example.ui.viewmodel.resolveContinuousRecordDateMillis
import com.example.util.TurkishFormat
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

internal data class ContinuousCategoryMeta(
    val key: String,
    val shortLabel: String,
    val fullLabel: String,
    val icon: ImageVector,
    val accentColor: Color,
    val titleColor: Color,
    val iconBgColor: Color
)

internal val CONTINUOUS_CATEGORY_METAS = listOf(
    ContinuousCategoryMeta(
        key = "ET_TAVUK",
        shortLabel = "Et-Tavuk",
        fullLabel = "Et-Tavuk",
        icon = Icons.Outlined.SetMeal,
        accentColor = Color(0xFFE11D48),
        titleColor = Color(0xFF9F1239),
        iconBgColor = Color(0xFFFFE4E6)
    ),
    ContinuousCategoryMeta(
        key = "EKMEK",
        shortLabel = "Ekmek",
        fullLabel = "Ekmek",
        icon = Icons.Outlined.BakeryDining,
        accentColor = Color(0xFFD97706),
        titleColor = Color(0xFF92400E),
        iconBgColor = Color(0xFFFEF3C7)
    ),
    ContinuousCategoryMeta(
        key = "MEYVE_SEBZE",
        shortLabel = "Meyve-Sebze",
        fullLabel = "Meyve-Sebze",
        icon = Icons.Outlined.Eco,
        accentColor = Color(0xFF059669),
        titleColor = Color(0xFF065F46),
        iconBgColor = Color(0xFFD1FAE5)
    ),
    ContinuousCategoryMeta(
        key = "DONUK_MEYVE_SEBZE",
        shortLabel = "Donuk M-S",
        fullLabel = "Donuk Meyve-Sebze",
        icon = Icons.Outlined.AcUnit,
        accentColor = Color(0xFF0891B2),
        titleColor = Color(0xFF155E75),
        iconBgColor = Color(0xFFCFFAFE)
    )
)

internal data class ContinuousTimelineSlot(
    val timestampMillis: Long,
    val shortLabel: String,
    val fullDateLabel: String,
    val valuesByCategory: Map<String, Pair<Double, Boolean>>
)

internal data class ContinuousRevenueDataset(
    val availablePeriodKeys: List<String>,
    val activePeriodKey: String?,
    val kpiByCategory: Map<String, CategoryRevenueKpi>,
    val dailyRowsByCategory: Map<String, List<CategoryDailySaleRow>>,
    val totalSlots: List<ContinuousTimelineSlot>,
    val dailySlots: List<ContinuousTimelineSlot>,
    val historyItems: List<RevenueHistoryItem>,
    val totalMaxAxisValue: Double,
    val dailyMaxAxisValue: Double
)

private const val MAX_CONTINUOUS_EXPANSION_DAYS = 90L
private val ContinuousPositiveColor = Color(0xFF15803D)
private val ContinuousNegativeColor = Color(0xFFDC2626)

internal fun buildContinuousRevenueDataset(
    allAudits: List<InventoryAuditEntity>,
    selectedPeriodKey: String? = null,
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = TurkishFormat.LOCALE
): ContinuousRevenueDataset {
    val dateFormatTz = java.util.TimeZone.getTimeZone(zoneId)
    val shortDateFormat = SimpleDateFormat("dd MMM", locale).apply { timeZone = dateFormatTz }
    val monthShortFormat = SimpleDateFormat("MMM", locale).apply { timeZone = dateFormatTz }
    val fullDateFormat = SimpleDateFormat("dd MMM yyyy", locale).apply { timeZone = dateFormatTz }
    val dayOfWeekFormat = SimpleDateFormat("EEEE", locale).apply { timeZone = dateFormatTz }

    val continuousOnly = allAudits.filter {
        normalizeInventoryCategoryKey(it.category) in CONTINUOUS_AUDIT_CATEGORIES
    }
    if (continuousOnly.isEmpty()) {
        return ContinuousRevenueDataset(
            availablePeriodKeys = emptyList(),
            activePeriodKey = null,
            kpiByCategory = CONTINUOUS_CATEGORY_METAS.associate {
                it.key to CategoryRevenueKpi(0.0, null, 1L, 0)
            },
            dailyRowsByCategory = CONTINUOUS_CATEGORY_METAS.associate { it.key to emptyList() },
            totalSlots = emptyList(),
            dailySlots = emptyList(),
            historyItems = emptyList(),
            totalMaxAxisValue = 1000.0,
            dailyMaxAxisValue = 1000.0
        )
    }

    val periodKeyById = continuousOnly.associate { audit ->
        audit.id to normalizeContinuousPeriodKey(
            rawPeriod = audit.auditPeriod,
            fallbackDateMillis = resolveContinuousRecordDateMillis(audit),
            zoneId = zoneId
        )
    }

    val availablePeriodKeys = periodKeyById.values.distinct().sortedDescending()
    val activePeriodKey = when {
        selectedPeriodKey != null && selectedPeriodKey in availablePeriodKeys -> selectedPeriodKey
        else -> availablePeriodKeys.firstOrNull()
    }

    val scopedAudits = if (activePeriodKey != null) {
        continuousOnly.filter { periodKeyById[it.id] == activePeriodKey }
    } else {
        continuousOnly
    }

    val kpiMap = mutableMapOf<String, CategoryRevenueKpi>()
    val dailyRowMaps = CONTINUOUS_CATEGORY_METAS.associate {
        it.key to linkedMapOf<Long, CategoryDailySaleRow>()
    }
    val totalSlotMap = sortedMapOf<Long, MutableMap<String, Pair<Double, Boolean>>>()
    val dailySlotMap = sortedMapOf<Long, MutableMap<String, Pair<Double, Boolean>>>()
    val historyItems = mutableListOf<RevenueHistoryItem>()

    fun formatRange(startDate: LocalDate, endDate: LocalDate): String {
        val startMs = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = endDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        return if (startDate == endDate) {
            shortDateFormat.format(Date(startMs))
        } else if (startDate.year == endDate.year && startDate.month == endDate.month) {
            val monthShort = monthShortFormat.format(Date(endMs))
            "${String.format(Locale.US, "%02d", startDate.dayOfMonth)}–${String.format(Locale.US, "%02d", endDate.dayOfMonth)} $monthShort"
        } else {
            "${shortDateFormat.format(Date(startMs))}–${shortDateFormat.format(Date(endMs))}"
        }
    }

    CONTINUOUS_CATEGORY_METAS.forEach { meta ->
        val rawCat = scopedAudits.filter { normalizeInventoryCategoryKey(it.category) == meta.key }
        val pool = rawCat.filter { it.revenue > 0.0 }.ifEmpty { rawCat }
            .sortedWith(
                compareBy<InventoryAuditEntity> { resolveContinuousRecordDateMillis(it) }
                    .thenBy { it.updatedAt }
                    .thenBy { it.createdAt }
                    .thenBy { it.id }
            )

        if (pool.isEmpty()) {
            kpiMap[meta.key] = CategoryRevenueKpi(0.0, null, 1L, 0)
            return@forEach
        }

        // Aynı günün birden fazla kaydını konsolide et (en güncel kayıt geçerli)
        val byDay = linkedMapOf<LocalDate, InventoryAuditEntity>()
        pool.forEach { audit ->
            val day = millisToLocalDate(resolveContinuousRecordDateMillis(audit), zoneId)
            byDay[day] = audit
        }
        val dailySeries = byDay.values.toList()
        val dailyDates = byDay.keys.toList()

        data class DayComp(
            val dailySales: Double?,
            val daysBetween: Long,
            val isBaseline: Boolean,
            val coveredStart: LocalDate?,
            val coveredEnd: LocalDate?
        )

        val comps = dailySeries.mapIndexed { idx, audit ->
            val currRev = audit.revenue.coerceAtLeast(0.0)
            val currDate = dailyDates[idx]
            if (idx == 0) {
                if (currRev > 0.0) {
                    val elapsedDays = currDate.dayOfMonth.toLong().coerceAtLeast(1L)
                    val endDate = if (elapsedDays > 1L) currDate.minusDays(1L) else currDate
                    val startDate = currDate.withDayOfMonth(1)
                    DayComp(
                        dailySales = currRev / elapsedDays.toDouble(),
                        daysBetween = elapsedDays,
                        isBaseline = true,
                        coveredStart = startDate,
                        coveredEnd = endDate
                    )
                } else {
                    DayComp(null, 1L, false, null, null)
                }
            } else {
                val prevRev = dailySeries[idx - 1].revenue.coerceAtLeast(0.0)
                val prevDate = dailyDates[idx - 1]
                val gapDays = ChronoUnit.DAYS.between(prevDate, currDate).coerceAtLeast(1L)
                val effectiveStart = currDate.minusDays(gapDays)
                val effectiveEnd = currDate.minusDays(1L)
                if (abs(currRev - prevRev) < 0.01 && idx >= 2) {
                    var anchorIdx = -1
                    for (j in idx - 1 downTo 0) {
                        if (abs(currRev - dailySeries[j].revenue.coerceAtLeast(0.0)) >= 0.01) {
                            anchorIdx = j
                            break
                        }
                    }
                    if (anchorIdx >= 0) {
                        val anchorGap = ChronoUnit.DAYS.between(dailyDates[anchorIdx], currDate).coerceAtLeast(1L)
                        val delta = (currRev - dailySeries[anchorIdx].revenue.coerceAtLeast(0.0)) / anchorGap.toDouble()
                        DayComp(delta, anchorGap, false, currDate.minusDays(anchorGap), effectiveEnd)
                    } else {
                        val elapsed = currDate.dayOfMonth.toLong().coerceAtLeast(1L)
                        DayComp(currRev / elapsed.toDouble(), elapsed, true, currDate.withDayOfMonth(1), effectiveEnd)
                    }
                } else {
                    val delta = (currRev - prevRev) / gapDays.toDouble()
                    DayComp(delta, gapDays, false, effectiveStart, effectiveEnd)
                }
            }
        }

        val lastAudit = dailySeries.last()
        val lastComp = comps.last()
        val lastPeriodLabel = if (lastComp.coveredStart != null && lastComp.coveredEnd != null) {
            formatRange(lastComp.coveredStart, lastComp.coveredEnd)
        } else {
            ""
        }
        kpiMap[meta.key] = CategoryRevenueKpi(
            latestRevenue = lastAudit.revenue.coerceAtLeast(0.0),
            dailyDiff = lastComp.dailySales,
            daysBetween = lastComp.daysBetween,
            recordCount = pool.size,
            isSingleRecordBaseline = lastComp.isBaseline,
            coveredPeriodLabel = lastPeriodLabel
        )

        val compByAuditId = dailySeries.mapIndexed { i, a -> a.id to comps[i] }.toMap()

        dailySeries.forEachIndexed { idx, audit ->
            val dayStart = dailyDates[idx].atStartOfDay(zoneId).toInstant().toEpochMilli()
            val entry = totalSlotMap.getOrPut(dayStart) { mutableMapOf() }
            entry[meta.key] = audit.revenue.coerceAtLeast(0.0) to false

            val comp = comps[idx]
            val delta = comp.dailySales
            val cStart = comp.coveredStart
            val cEnd = comp.coveredEnd
            if (delta != null && cStart != null && cEnd != null && !cStart.isAfter(cEnd)) {
                val safeStart = if (ChronoUnit.DAYS.between(cStart, cEnd) >= MAX_CONTINUOUS_EXPANSION_DAYS) {
                    cEnd.minusDays(MAX_CONTINUOUS_EXPANSION_DAYS - 1L)
                } else {
                    cStart
                }
                val periodText = if (comp.daysBetween > 1L) formatRange(cStart, cEnd) else ""
                var day = safeStart
                while (!day.isAfter(cEnd)) {
                    val ms = day.atStartOfDay(zoneId).toInstant().toEpochMilli()
                    dailySlotMap.getOrPut(ms) { mutableMapOf() }[meta.key] = delta to false
                    val dateObj = Date(ms)
                    dailyRowMaps[meta.key]?.set(
                        ms,
                        CategoryDailySaleRow(
                            timestampMillis = ms,
                            formattedDate = fullDateFormat.format(dateObj),
                            dayOfWeek = dayOfWeekFormat.format(dateObj),
                            shortDate = shortDateFormat.format(dateObj),
                            dailySales = delta,
                            intervalDays = comp.daysBetween,
                            coveredPeriodLabel = periodText,
                            isCycleReset = false,
                            isBaselineFallback = comp.isBaseline
                        )
                    )
                    day = day.plusDays(1L)
                }
            }
        }

        pool.forEach { audit ->
            val ts = resolveContinuousRecordDateMillis(audit)
            val comp = compByAuditId[audit.id]
            val coveredText = if (comp?.coveredStart != null && comp.coveredEnd != null) {
                val base = formatRange(comp.coveredStart, comp.coveredEnd)
                if (comp.daysBetween > 1L) "$base (${comp.daysBetween}g)" else base
            } else {
                ""
            }
            historyItems.add(
                RevenueHistoryItem(
                    audit = audit,
                    categoryKey = meta.key,
                    categoryLabel = meta.shortLabel,
                    categoryColor = meta.accentColor,
                    categoryBgColor = meta.iconBgColor,
                    timestampMillis = ts,
                    formattedDate = fullDateFormat.format(Date(ts)),
                    totalRevenue = audit.revenue.coerceAtLeast(0.0),
                    dailySales = comp?.dailySales,
                    coveredPeriodLabel = coveredText
                )
            )
        }
    }

    var maxTotal = 0.0
    val totalSlots = totalSlotMap.map { (ts, values) ->
        values.values.forEach { (v, _) -> if (v > maxTotal) maxTotal = v }
        val dateObj = Date(ts)
        ContinuousTimelineSlot(
            timestampMillis = ts,
            shortLabel = shortDateFormat.format(dateObj),
            fullDateLabel = fullDateFormat.format(dateObj),
            valuesByCategory = values.toMap()
        )
    }

    var maxDaily = 0.0
    val dailySlots = dailySlotMap.map { (ts, values) ->
        values.values.forEach { (v, _) -> if (v > maxDaily) maxDaily = v }
        val dateObj = Date(ts)
        ContinuousTimelineSlot(
            timestampMillis = ts,
            shortLabel = shortDateFormat.format(dateObj),
            fullDateLabel = fullDateFormat.format(dateObj),
            valuesByCategory = values.toMap()
        )
    }

    val sortedHistory = historyItems.sortedWith(
        compareByDescending<RevenueHistoryItem> { it.timestampMillis }
            .thenByDescending { it.audit.updatedAt }
            .thenByDescending { it.audit.id }
    )

    return ContinuousRevenueDataset(
        availablePeriodKeys = availablePeriodKeys,
        activePeriodKey = activePeriodKey,
        kpiByCategory = kpiMap,
        dailyRowsByCategory = dailyRowMaps.mapValues { (_, m) ->
            m.values.sortedByDescending { it.timestampMillis }
        },
        totalSlots = totalSlots,
        dailySlots = dailySlots,
        historyItems = sortedHistory,
        totalMaxAxisValue = calculateNiceMaxAxis(maxTotal),
        dailyMaxAxisValue = calculateNiceMaxAxis(maxDaily)
    )
}

@Composable
internal fun ContinuousRevenueSectionContent(
    dataset: ContinuousRevenueDataset,
    onSelectPeriodKey: (String) -> Unit,
    onCategoryClick: (ContinuousCategoryMeta) -> Unit,
    onOpenAllHistory: (Boolean) -> Unit,
    onDeleteAuditRequest: (RevenueHistoryItem) -> Unit
) {
    var chartMode by rememberSaveable { mutableStateOf(RevenueChartMode.DAILY_SALES) }
    var focusedCategoryKey by rememberSaveable { mutableStateOf<String?>(null) }

    val activeSlots = if (chartMode == RevenueChartMode.TOTAL_REVENUE) {
        dataset.totalSlots
    } else {
        dataset.dailySlots
    }
    val visibleMetas = remember(focusedCategoryKey) {
        if (focusedCategoryKey == null) CONTINUOUS_CATEGORY_METAS
        else CONTINUOUS_CATEGORY_METAS.filter { it.key == focusedCategoryKey }
    }
    val activeMaxAxis = remember(activeSlots, visibleMetas, chartMode, dataset.totalMaxAxisValue, dataset.dailyMaxAxisValue) {
        if (focusedCategoryKey == null) {
            if (chartMode == RevenueChartMode.TOTAL_REVENUE) dataset.totalMaxAxisValue else dataset.dailyMaxAxisValue
        } else {
            val peak = activeSlots.mapNotNull { it.valuesByCategory[focusedCategoryKey]?.first }.maxOrNull() ?: 0.0
            calculateNiceMaxAxis(peak)
        }
    }

    var selectedSlotIndex by remember(activeSlots.size, chartMode, focusedCategoryKey) {
        mutableStateOf<Int?>(null)
    }

    val totalContinuousRevenue = CONTINUOUS_CATEGORY_METAS.sumOf {
        dataset.kpiByCategory[it.key]?.latestRevenue ?: 0.0
    }
    val totalContinuousDailySpeed = CONTINUOUS_CATEGORY_METAS.sumOf {
        dataset.kpiByCategory[it.key]?.dailyDiff?.coerceAtLeast(0.0) ?: 0.0
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Dönem Seçici (Birden fazla ay varsa)
        if (dataset.availablePeriodKeys.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                dataset.availablePeriodKeys.forEach { periodKey ->
                    val isSelected = periodKey == dataset.activePeriodKey
                    Surface(
                        onClick = { onSelectPeriodKey(periodKey) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) Slate900 else Color.White,
                        border = BorderStroke(1.dp, if (isSelected) Slate900 else Slate200),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .testTag("continuous_period_chip_$periodKey")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = formatContinuousPeriodKeyLabel(periodKey),
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSelected) Color.White else Slate700
                            )
                        }
                    }
                }
            }
        }

        // 2. Kurumsal Sürekli Envanter Özet Kartı
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("continuous_revenue_executive_summary"),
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
                        text = "SÜREKLİ ENVANTER CİROSU",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    AutoSizeMetricText(
                        text = formatRevenueFullTl(totalContinuousRevenue),
                        maxFontSize = 23.sp,
                        minFontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = dataset.activePeriodKey?.let {
                            "${formatContinuousPeriodKeyLabel(it)} • 4 kategori toplamı"
                        } ?: "Et-Tavuk • Ekmek • Meyve-Sebze • Donuk",
                        fontSize = 10.5.sp,
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
                            text = if (totalContinuousDailySpeed > 0.0) {
                                "+${formatRevenueFullTl(totalContinuousDailySpeed)}"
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

        // 3. 2x2 Ferah KPI Kart Grid (4 Sürekli Envanter Kategorisi)
        CONTINUOUS_CATEGORY_METAS.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { meta ->
                    val kpi = dataset.kpiByCategory[meta.key] ?: CategoryRevenueKpi(0.0, null, 1L, 0)
                    ContinuousRevenueCategoryCard(
                        meta = meta,
                        kpi = kpi,
                        onClick = { onCategoryClick(meta) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_card_${meta.key.lowercase(Locale.ROOT)}")
                    )
                }
            }
        }

        // 4. Çoklu Çizgi Grafik Kartı (Kategori filtreli)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("continuous_revenue_chart_card"),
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
                val chartTitle = if (chartMode == RevenueChartMode.TOTAL_REVENUE) {
                    "Sürekli Envanter Toplam Ciro"
                } else {
                    "Sürekli Envanter Günlük Satış"
                }
                val chartSubtitle = if (chartMode == RevenueChartMode.TOTAL_REVENUE) {
                    "Aylık dönem içi birikimli ciro seyri (₺)"
                } else {
                    "Kategoriye dokunarak tek çizgiye odaklanabilirsiniz"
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
                }

                Spacer(modifier = Modifier.height(12.dp))

                val modeOptions = listOf(
                    RevenueChartMode.TOTAL_REVENUE to "Toplam Ciro",
                    RevenueChartMode.DAILY_SALES to "Günlük Satış"
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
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
                            icon = {}
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // İnteraktif kategori filtre çipleri (grafiğin karışmasını önler)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val isAllSelected = focusedCategoryKey == null
                    Surface(
                        onClick = { focusedCategoryKey = null },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isAllSelected) Slate900 else Slate50,
                        border = BorderStroke(1.dp, if (isAllSelected) Slate900 else Slate200),
                        modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "Tümü",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isAllSelected) Color.White else Slate700
                            )
                        }
                    }

                    CONTINUOUS_CATEGORY_METAS.forEach { meta ->
                        val isSelected = focusedCategoryKey == meta.key
                        Surface(
                            onClick = {
                                focusedCategoryKey = if (isSelected) null else meta.key
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) meta.iconBgColor else Slate50,
                            border = BorderStroke(1.dp, if (isSelected) meta.accentColor else Slate200),
                            modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(meta.accentColor)
                                )
                                Text(
                                    text = meta.shortLabel,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (isSelected) meta.titleColor else Slate700
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (activeSlots.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp, horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFF0FDFA)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ShowChart,
                                contentDescription = null,
                                tint = TurquoisePrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Sürekli envanter ciro verisi bulunamadı",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate800,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Envanter Takip ekranından Et-Tavuk, Ekmek, Meyve-Sebze veya Donuk verisi girdikçe grafik oluşur.",
                            fontSize = 11.5.sp,
                            color = Slate500,
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp
                        )
                    }
                } else {
                    ContinuousMultiLineChart(
                        slots = activeSlots,
                        visibleMetas = visibleMetas,
                        maxAxisValue = activeMaxAxis,
                        isDailyMode = chartMode == RevenueChartMode.DAILY_SALES,
                        selectedIndex = selectedSlotIndex,
                        onSelectIndex = { idx ->
                            selectedSlotIndex = if (selectedSlotIndex == idx) null else idx
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(232.dp)
                    )

                    val activeSlot = selectedSlotIndex?.let { activeSlots.getOrNull(it) }
                    if (activeSlot != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = Slate50,
                            border = BorderStroke(1.dp, Slate200)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    visibleMetas.forEach { meta ->
                                        val v = activeSlot.valuesByCategory[meta.key]?.first
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(RoundedCornerShape(2.dp))
                                                        .background(meta.accentColor)
                                                )
                                                Text(
                                                    text = meta.shortLabel,
                                                    fontSize = 9.5.sp,
                                                    color = Slate500,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            val textVal = when {
                                                v == null -> "—"
                                                chartMode == RevenueChartMode.DAILY_SALES -> formatSignedDiffTl(v)
                                                else -> formatRevenueFullTl(v)
                                            }
                                            Text(
                                                text = textVal,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = when {
                                                    v == null -> Slate400
                                                    chartMode == RevenueChartMode.DAILY_SALES && v < 0.0 -> ContinuousNegativeColor
                                                    else -> Slate900
                                                },
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tarih detaylarını görmek için grafik noktalarına dokunabilirsiniz",
                            fontSize = 10.5.sp,
                            color = Slate400,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // 5. Son 5 Kayıt Satış Geçmişi
        if (dataset.historyItems.isNotEmpty()) {
            val recent = remember(dataset.historyItems) { dataset.historyItems.take(5) }
            val totalCount = dataset.historyItems.size
            val showDailyMode = chartMode == RevenueChartMode.DAILY_SALES

            Card(
                modifier = Modifier.fillMaxWidth(),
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
                                text = "Sürekli Envanter Geçmişi",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate900
                            )
                            Text(
                                text = if (totalCount > 5) {
                                    "Son 5 kayıt gösteriliyor (Toplam $totalCount)"
                                } else {
                                    "Son $totalCount ciro kaydı"
                                },
                                fontSize = 11.5.sp,
                                color = Slate500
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
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = Slate100, thickness = 1.dp)

                    recent.forEachIndexed { idx, historyItem ->
                        if (idx > 0) HorizontalDivider(color = Slate100, thickness = 1.dp)
                        val isDailyAmount = showDailyMode && historyItem.dailySales != null
                        val amountValue = if (isDailyAmount) historyItem.dailySales ?: 0.0 else historyItem.totalRevenue

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = historyItem.categoryBgColor,
                                        shape = RoundedCornerShape(7.dp)
                                    ) {
                                        Text(
                                            text = historyItem.categoryLabel,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = historyItem.categoryColor,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                                        )
                                    }
                                    Text(
                                        text = historyItem.formattedDate,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Slate700
                                    )
                                }
                                if (historyItem.coveredPeriodLabel.isNotBlank() && isDailyAmount) {
                                    Text(
                                        text = historyItem.coveredPeriodLabel,
                                        fontSize = 10.sp,
                                        color = Slate500
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AutoSizeMetricText(
                                    text = if (isDailyAmount) formatSignedDiffTl(amountValue) else formatRevenueFullTl(amountValue),
                                    maxFontSize = 13.5.sp,
                                    minFontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = when {
                                        !isDailyAmount -> TurquoiseDark
                                        amountValue > 0.0 -> ContinuousPositiveColor
                                        amountValue < 0.0 -> ContinuousNegativeColor
                                        else -> Slate700
                                    }
                                )
                                IconButton(
                                    onClick = { onDeleteAuditRequest(historyItem) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(ExpiredRedContainer.copy(alpha = 0.55f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Kaydı Sil",
                                            tint = ExpiredRed,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (totalCount > 5) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            onClick = { onOpenAllHistory(showDailyMode) },
                            shape = RoundedCornerShape(12.dp),
                            color = TurquoiseLight.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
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
                                    text = "Tüm Geçmişi Gör ($totalCount Kayıt)",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TurquoiseDark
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
}

@Composable
private fun ContinuousRevenueCategoryCard(
    meta: ContinuousCategoryMeta,
    kpi: CategoryRevenueKpi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formattedValue = formatRevenueFullTl(kpi.latestRevenue)
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Slate200),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(meta.accentColor)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 11.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = meta.shortLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = meta.titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = meta.iconBgColor,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = meta.icon,
                                contentDescription = null,
                                tint = meta.accentColor,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                AutoSizeMetricText(
                    text = formattedValue,
                    maxFontSize = 16.sp,
                    minFontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = Slate900,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(thickness = 0.7.dp, color = Slate100)

                val dailyDiff = kpi.dailyDiff
                if (dailyDiff != null) {
                    val roundedDiff = dailyDiff.roundToLong()
                    val diffColor = when {
                        roundedDiff > 0L -> ContinuousPositiveColor
                        roundedDiff < 0L -> ContinuousNegativeColor
                        else -> Slate700
                    }
                    val diffBg = when {
                        roundedDiff > 0L -> Color(0xFF16A34A).copy(alpha = 0.11f)
                        roundedDiff < 0L -> Color(0xFFDC2626).copy(alpha = 0.11f)
                        else -> Slate100
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                kpi.isSingleRecordBaseline -> "Dönem Günlük Ort."
                                kpi.coveredPeriodLabel.isNotBlank() && kpi.daysBetween > 1L ->
                                    "${kpi.coveredPeriodLabel} (${kpi.daysBetween}g)"
                                kpi.coveredPeriodLabel.isNotBlank() ->
                                    "${kpi.coveredPeriodLabel} satışı"
                                else -> "Günlük Satış"
                            },
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Slate700.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Slate400,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = diffBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AutoSizeMetricText(
                            text = formatSignedDiffTl(dailyDiff),
                            maxFontSize = 11.5.sp,
                            minFontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = diffColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                } else {
                    Text(
                        text = if (kpi.recordCount > 0) "İlk kayıt" else "Kayıt yok",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Slate700.copy(alpha = 0.65f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinuousMultiLineChart(
    slots: List<ContinuousTimelineSlot>,
    visibleMetas: List<ContinuousCategoryMeta>,
    maxAxisValue: Double,
    isDailyMode: Boolean,
    selectedIndex: Int?,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val fontFamily = MaterialTheme.typography.bodySmall.fontFamily
    val axisStyle = remember(fontFamily) {
        TextStyle(color = Slate500, fontSize = 10.sp, fontWeight = FontWeight.Medium, fontFamily = fontFamily)
    }
    val selectedStyle = remember(fontFamily) {
        TextStyle(color = Slate900, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = fontFamily)
    }
    val yStepCount = 4

    Canvas(
        modifier = modifier.pointerInput(slots) {
            detectTapGestures { tapOffset ->
                if (slots.isEmpty()) return@detectTapGestures
                val leftPx = 56.dp.toPx()
                val rightPx = 14.dp.toPx()
                val plotW = (size.width - leftPx - rightPx).coerceAtLeast(1f)
                val idx = if (slots.size == 1) 0
                else (((tapOffset.x - leftPx).coerceIn(0f, plotW) / plotW) * (slots.size - 1))
                    .roundToInt().coerceIn(0, slots.lastIndex)
                onSelectIndex(idx)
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
        val safeMax = maxAxisValue.coerceAtLeast(1.0)
        val dashed = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)

        for (step in 0..yStepCount) {
            val fraction = step.toFloat() / yStepCount.toFloat()
            val y = plotBottom - fraction * plotHeight
            drawLine(
                color = if (step == 0) Slate200 else Slate200.copy(alpha = 0.75f),
                start = Offset(leftPadding, y),
                end = Offset(leftPadding + plotWidth, y),
                strokeWidth = if (step == 0) 1.2.dp.toPx() else 1.dp.toPx(),
                pathEffect = if (step == 0) null else dashed
            )
            val valAmount = safeMax * fraction
            val label = when {
                valAmount >= 1_000_000.0 -> String.format(TurkishFormat.LOCALE, "₺%.1fM", valAmount / 1_000_000.0)
                valAmount >= 1_000.0 -> String.format(TurkishFormat.LOCALE, "₺%.0fB", valAmount / 1_000.0)
                else -> "₺${valAmount.roundToInt()}"
            }
            val measured = textMeasurer.measure(label, axisStyle)
            drawText(
                measured,
                topLeft = Offset(
                    (leftPadding - measured.size.width - 8.dp.toPx()).coerceAtLeast(0f),
                    (y - measured.size.height / 2f).coerceIn(0f, size.height - measured.size.height)
                )
            )
        }

        fun xFor(i: Int): Float = if (slots.size <= 1) leftPadding + plotWidth / 2f
        else leftPadding + (i.toFloat() / (slots.size - 1).toFloat()) * plotWidth

        fun yFor(v: Double): Float {
            val norm = (v / safeMax).coerceIn(0.0, 1.0).toFloat()
            return (plotBottom - norm * plotHeight).coerceIn(topPadding, plotBottom)
        }

        if (selectedIndex != null && selectedIndex in slots.indices) {
            val sx = xFor(selectedIndex)
            drawLine(
                color = TurquoisePrimary.copy(alpha = 0.45f),
                start = Offset(sx, topPadding),
                end = Offset(sx, plotBottom),
                strokeWidth = 1.4.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            )
        }

        val labelIndices = buildSet {
            if (slots.size <= 3) slots.indices.forEach { add(it) }
            else {
                add(0); add(slots.size / 2); add(slots.lastIndex)
            }
        }
        labelIndices.forEach { idx ->
            val measured = textMeasurer.measure(slots[idx].shortLabel, if (idx == selectedIndex) selectedStyle else axisStyle)
            drawText(
                measured,
                topLeft = Offset(
                    (xFor(idx) - measured.size.width / 2f).coerceIn(leftPadding - 6.dp.toPx(), size.width - measured.size.width),
                    plotBottom + 8.dp.toPx()
                )
            )
        }

        visibleMetas.forEach { meta ->
            val pts = slots.mapIndexedNotNull { idx, slot ->
                val raw = slot.valuesByCategory[meta.key]?.first ?: return@mapIndexedNotNull null
                val plotted = if (isDailyMode) raw.coerceAtLeast(0.0) else raw
                idx to Offset(xFor(idx), yFor(plotted))
            }
            if (pts.size >= 2) {
                val area = Path().apply {
                    moveTo(pts.first().second.x, plotBottom)
                    pts.forEach { (_, p) -> lineTo(p.x, p.y) }
                    lineTo(pts.last().second.x, plotBottom)
                    close()
                }
                drawPath(
                    area,
                    brush = Brush.verticalGradient(
                        listOf(meta.accentColor.copy(alpha = 0.10f), meta.accentColor.copy(alpha = 0.01f)),
                        startY = topPadding,
                        endY = plotBottom
                    )
                )
                val line = Path().apply {
                    moveTo(pts.first().second.x, pts.first().second.y)
                    for (i in 1 until pts.size) lineTo(pts[i].second.x, pts[i].second.y)
                }
                drawPath(
                    line,
                    color = meta.accentColor,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
            pts.forEach { (idx, c) ->
                val sel = idx == selectedIndex
                drawCircle(Color.White, radius = if (sel) 6.2.dp.toPx() else 4.4.dp.toPx(), center = c)
                drawCircle(meta.accentColor, radius = if (sel) 4.2.dp.toPx() else 3.dp.toPx(), center = c)
            }
        }
    }
}
