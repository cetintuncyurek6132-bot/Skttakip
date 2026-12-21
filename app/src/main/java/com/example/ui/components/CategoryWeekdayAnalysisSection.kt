package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ExpiredRed
import com.example.ui.theme.ExpiredRedContainer
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.NormalGreenContainer
import com.example.ui.theme.NormalGreenDark
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.util.TurkishFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToInt

enum class WeekdayInsightTone {
    POSITIVE,
    NEGATIVE,
    NEUTRAL
}

data class WeekdayInsight(
    val text: String,
    val tone: WeekdayInsightTone
)

data class WeekdayAverageStat(
    val dayOfWeek: DayOfWeek,
    val shortName: String,
    val fullName: String,
    val averageSales: Double,
    val totalSales: Double,
    val sampleCount: Int,
    val vsOverallPercent: Double,
    val weakStreakWeeks: Int,
    val strongStreakWeeks: Int
)

data class CategoryWeekdayAnalysis(
    val weekdayStats: List<WeekdayAverageStat>,
    val overallDailyAverage: Double,
    val bestWeekday: WeekdayAverageStat?,
    val worstWeekday: WeekdayAverageStat?,
    val insights: List<WeekdayInsight>,
    val topSellingDays: List<CategoryDailySaleRow>,
    val lowestSellingDays: List<CategoryDailySaleRow>,
    val usedExactDaysOnly: Boolean,
    val analyzedDayCount: Int
)

private val ORDERED_WEEKDAYS = listOf(
    DayOfWeek.MONDAY,
    DayOfWeek.TUESDAY,
    DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY,
    DayOfWeek.FRIDAY,
    DayOfWeek.SATURDAY,
    DayOfWeek.SUNDAY
)

private fun DayOfWeek.toTurkishShort(): String = when (this) {
    DayOfWeek.MONDAY -> "Pzt"
    DayOfWeek.TUESDAY -> "Sal"
    DayOfWeek.WEDNESDAY -> "Çar"
    DayOfWeek.THURSDAY -> "Per"
    DayOfWeek.FRIDAY -> "Cum"
    DayOfWeek.SATURDAY -> "Cmt"
    DayOfWeek.SUNDAY -> "Paz"
}

private fun DayOfWeek.toTurkishFull(): String = when (this) {
    DayOfWeek.MONDAY -> "Pazartesi"
    DayOfWeek.TUESDAY -> "Salı"
    DayOfWeek.WEDNESDAY -> "Çarşamba"
    DayOfWeek.THURSDAY -> "Perşembe"
    DayOfWeek.FRIDAY -> "Cuma"
    DayOfWeek.SATURDAY -> "Cumartesi"
    DayOfWeek.SUNDAY -> "Pazar"
}

private fun formatShortDayOfWeek(timestampMillis: Long, zoneId: ZoneId): String {
    return Instant.ofEpochMilli(timestampMillis).atZone(zoneId).dayOfWeek.toTurkishShort()
}

private fun formatAnalysisFullTl(amount: Double): String {
    val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
    return TurkishFormat.formatIntegerTl(safe)
}

private fun formatCompactTlForBar(amount: Double): String {
    val safe = if (amount.isNaN() || amount.isInfinite() || amount <= 0.0) 0.0 else amount
    return when {
        safe >= 1_000_000.0 -> String.format(TurkishFormat.LOCALE, "%.1fM", safe / 1_000_000.0)
        safe >= 100_000.0 -> "${(safe / 1_000.0).roundToInt()}B"
        safe >= 1_000.0 -> String.format(TurkishFormat.LOCALE, "%.1fB", safe / 1_000.0)
        safe > 0.0 -> "${safe.roundToInt()}"
        else -> "—"
    }
}

/**
 * Kategorinin tamamlanmış günlük satış kayıtlarından hafta günü ortalamalarını,
 * ardışık zayıf/güçlü hafta örüntülerini ve en çok / en az satan günleri hesaplar.
 */
fun computeCategoryWeekdayAnalysis(
    categoryTitle: String,
    dailyRows: List<CategoryDailySaleRow>,
    zoneId: ZoneId = TurkishFormat.SYSTEM_ZONE
): CategoryWeekdayAnalysis {
    if (dailyRows.isEmpty()) {
        return CategoryWeekdayAnalysis(
            weekdayStats = emptyList(),
            overallDailyAverage = 0.0,
            bestWeekday = null,
            worstWeekday = null,
            insights = emptyList(),
            topSellingDays = emptyList(),
            lowestSellingDays = emptyList(),
            usedExactDaysOnly = false,
            analyzedDayCount = 0
        )
    }

    // Yeterli tekil gün kaydı varsa çok günlü ortalamaların hafta günü dağılımını bulandırmaması için
    // hafta günü istatistiklerinde yalnızca kesin günlük (intervalDays == 1) kayıtları önceliklendir.
    val exactRows = dailyRows.filter { it.intervalDays == 1L }
    val exactDistinctWeekdays = exactRows
        .map { Instant.ofEpochMilli(it.timestampMillis).atZone(zoneId).dayOfWeek }
        .toSet()
        .size
    val useExactOnly = exactRows.size >= 5 && exactDistinctWeekdays >= 3
    val analysisPool = (if (useExactOnly) exactRows else dailyRows)
        .sortedByDescending { it.timestampMillis }

    val overallAvg = analysisPool.map { it.dailySales }.average().takeIf { !it.isNaN() } ?: 0.0
    val weakThreshold = overallAvg * 0.90
    val strongThreshold = overallAvg * 1.10

    val rowsByWeekday = analysisPool.groupBy {
        Instant.ofEpochMilli(it.timestampMillis).atZone(zoneId).dayOfWeek
    }

    val weekdayStats = ORDERED_WEEKDAYS.map { dow ->
        val dayRows = rowsByWeekday[dow].orEmpty().sortedByDescending { it.timestampMillis }
        val total = dayRows.sumOf { it.dailySales }
        val avg = if (dayRows.isNotEmpty()) total / dayRows.size.toDouble() else 0.0
        val vsPct = if (dayRows.isNotEmpty() && overallAvg > 0.0) {
            ((avg - overallAvg) / overallAvg) * 100.0
        } else {
            0.0
        }

        // En son kayıttan geriye doğru ardışık zayıf/güçlü hafta sayısı
        val weakStreak = if (overallAvg > 0.0) {
            dayRows.takeWhile { it.dailySales < weakThreshold }.size
        } else {
            0
        }
        val strongStreak = if (overallAvg > 0.0) {
            dayRows.takeWhile { it.dailySales > strongThreshold }.size
        } else {
            0
        }

        WeekdayAverageStat(
            dayOfWeek = dow,
            shortName = dow.toTurkishShort(),
            fullName = dow.toTurkishFull(),
            averageSales = avg,
            totalSales = total,
            sampleCount = dayRows.size,
            vsOverallPercent = vsPct,
            weakStreakWeeks = weakStreak,
            strongStreakWeeks = strongStreak
        )
    }

    val populatedWeekdays = weekdayStats.filter { it.sampleCount > 0 }
    val bestWeekday = populatedWeekdays.maxByOrNull { it.averageSales }
    val worstWeekday = if (populatedWeekdays.size >= 2) {
        populatedWeekdays.minByOrNull { it.averageSales }
    } else {
        null
    }

    val insights = buildList {
        // 1. Önce güçlü hafta günü / ardışık yükseliş tespiti
        val strongStreakDay = populatedWeekdays
            .filter { it.strongStreakWeeks >= 2 }
            .maxWithOrNull(compareBy<WeekdayAverageStat> { it.strongStreakWeeks }.thenBy { it.vsOverallPercent })

        if (strongStreakDay != null) {
            val pct = strongStreakDay.vsOverallPercent.roundToInt()
            val pctText = if (pct > 0) " (ortalamadan %$pct fazla)" else ""
            add(
                WeekdayInsight(
                    text = "$categoryTitle ${strongStreakDay.strongStreakWeeks} haftadır ${strongStreakDay.fullName} günleri fazla satıyor$pctText.",
                    tone = WeekdayInsightTone.POSITIVE
                )
            )
        } else if (bestWeekday != null && populatedWeekdays.size >= 2 && bestWeekday.vsOverallPercent >= 8.0) {
            val pct = bestWeekday.vsOverallPercent.roundToInt()
            add(
                WeekdayInsight(
                    text = "$categoryTitle en çok ${bestWeekday.fullName} günleri satıyor (ort. ${formatAnalysisFullTl(bestWeekday.averageSales)}, +%$pct).",
                    tone = WeekdayInsightTone.POSITIVE
                )
            )
        }

        // 2. Zayıf hafta günü / ardışık düşüş tespiti
        val weakStreakDay = populatedWeekdays
            .filter { it.weakStreakWeeks >= 2 }
            .maxWithOrNull(compareBy<WeekdayAverageStat> { it.weakStreakWeeks }.thenBy { -it.vsOverallPercent })

        if (weakStreakDay != null) {
            val pct = abs(weakStreakDay.vsOverallPercent).roundToInt()
            val pctText = if (pct > 0) " (ortalamadan %$pct düşük)" else ""
            add(
                WeekdayInsight(
                    text = "$categoryTitle ${weakStreakDay.weakStreakWeeks} haftadır ${weakStreakDay.fullName} günleri zayıf satıyor$pctText.",
                    tone = WeekdayInsightTone.NEGATIVE
                )
            )
        } else if (
            worstWeekday != null &&
            worstWeekday.dayOfWeek != bestWeekday?.dayOfWeek &&
            worstWeekday.vsOverallPercent <= -8.0
        ) {
            val pct = abs(worstWeekday.vsOverallPercent).roundToInt()
            add(
                WeekdayInsight(
                    text = "$categoryTitle en az ${worstWeekday.fullName} günleri satıyor (ort. ${formatAnalysisFullTl(worstWeekday.averageSales)}, -%$pct).",
                    tone = WeekdayInsightTone.NEGATIVE
                )
            )
        }

        // 3. Hiç belirgin sapma yoksa dengeli dağılım notu
        if (isEmpty()) {
            val text = if (populatedWeekdays.size < 2) {
                "Hafta günü karşılaştırması için daha fazla gün verisi gerekiyor."
            } else {
                "$categoryTitle haftanın günlerinde dengeli bir satış dağılımı gösteriyor."
            }
            add(WeekdayInsight(text = text, tone = WeekdayInsightTone.NEUTRAL))
        }
    }

    // En çok ve en az satan takvim günleri (çakışma olmadan en fazla 3'er gün)
    val rankedPool = dailyRows.sortedByDescending { it.dailySales }
    val topCount = minOf(3, (rankedPool.size + 1) / 2).coerceAtLeast(if (rankedPool.isNotEmpty()) 1 else 0)
    val topDays = rankedPool.take(topCount)
    val topIds = topDays.map { it.timestampMillis }.toSet()
    val lowestDays = rankedPool
        .filter { it.timestampMillis !in topIds }
        .sortedBy { it.dailySales }
        .take(3)

    return CategoryWeekdayAnalysis(
        weekdayStats = weekdayStats,
        overallDailyAverage = overallAvg,
        bestWeekday = bestWeekday,
        worstWeekday = worstWeekday,
        insights = insights,
        topSellingDays = topDays,
        lowestSellingDays = lowestDays,
        usedExactDaysOnly = useExactOnly,
        analyzedDayCount = analysisPool.size
    )
}

@Composable
fun CategoryWeekdayAnalysisSection(
    analysis: CategoryWeekdayAnalysis,
    accentColor: Color,
    iconBgColor: Color,
    titleColor: Color,
    zoneId: ZoneId = TurkishFormat.SYSTEM_ZONE,
    modifier: Modifier = Modifier
) {
    if (analysis.analyzedDayCount == 0) return

    val maxWeekdayAvg = analysis.weekdayStats
        .maxOfOrNull { it.averageSales.coerceAtLeast(0.0) }
        ?.coerceAtLeast(1.0) ?: 1.0

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Slate200),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("category_weekday_analysis_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(accentColor)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Kart Başlığı
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(iconBgColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Insights,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hafta Günü Analizi",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Slate900,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (analysis.usedExactDaysOnly) {
                                    "${analysis.analyzedDayCount} tekil satış günü baz alındı"
                                } else {
                                    "${analysis.analyzedDayCount} gün (çok günlü ort. dahil)"
                                },
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Slate700.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Slate100
                    ) {
                        Text(
                            text = "Ort. ${formatCompactTlForBar(analysis.overallDailyAverage)}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate900,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Akıllı Tespit Satırları (Örn. "Dolap 3 haftadır Salı günleri zayıf satıyor")
                if (analysis.insights.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        analysis.insights.forEach { insight ->
                            val (bg, border, iconTint, textTint, icon) = when (insight.tone) {
                                WeekdayInsightTone.POSITIVE -> InsightPalette(
                                    bg = NormalGreenContainer.copy(alpha = 0.55f),
                                    border = EmeraldSuccess.copy(alpha = 0.35f),
                                    iconTint = NormalGreenDark,
                                    textTint = NormalGreenDark,
                                    icon = Icons.AutoMirrored.Outlined.TrendingUp
                                )
                                WeekdayInsightTone.NEGATIVE -> InsightPalette(
                                    bg = ExpiredRedContainer.copy(alpha = 0.55f),
                                    border = ExpiredRed.copy(alpha = 0.35f),
                                    iconTint = ExpiredRedDark,
                                    textTint = ExpiredRedDark,
                                    icon = Icons.AutoMirrored.Outlined.TrendingDown
                                )
                                WeekdayInsightTone.NEUTRAL -> InsightPalette(
                                    bg = Slate50,
                                    border = Slate200,
                                    iconTint = titleColor,
                                    textTint = Slate700,
                                    icon = Icons.Outlined.Insights
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = bg,
                                border = BorderStroke(1.dp, border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = iconTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = insight.text,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textTint,
                                        lineHeight = 15.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // 7 Günlük Ortalama Sütun Grafiği (Pzt - Paz)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Haftanın Günleri Ortalaması",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate700
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MiniLegendDot(color = EmeraldSuccess, label = "En Yüksek")
                            MiniLegendDot(color = ExpiredRed, label = "En Düşük")
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Slate50,
                        border = BorderStroke(1.dp, Slate200),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            analysis.weekdayStats.forEach { stat ->
                                val isBest = analysis.bestWeekday?.dayOfWeek == stat.dayOfWeek && stat.sampleCount > 0
                                val isWorst = analysis.worstWeekday?.dayOfWeek == stat.dayOfWeek && stat.sampleCount > 0
                                val barColor = when {
                                    stat.sampleCount == 0 -> Slate200
                                    isBest -> EmeraldSuccess
                                    isWorst -> ExpiredRed
                                    else -> accentColor.copy(alpha = 0.65f)
                                }
                                val barFraction = if (stat.sampleCount > 0 && stat.averageSales > 0.0) {
                                    (stat.averageSales / maxWeekdayAvg).toFloat().coerceIn(0.08f, 1f)
                                } else {
                                    0.04f
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (stat.sampleCount > 0) formatCompactTlForBar(stat.averageSales) else "—",
                                        fontSize = 8.5.sp,
                                        fontWeight = if (isBest || isWorst) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = when {
                                            isBest -> NormalGreenDark
                                            isWorst -> ExpiredRedDark
                                            stat.sampleCount == 0 -> Slate400
                                            else -> Slate700
                                        },
                                        maxLines = 1,
                                        textAlign = TextAlign.Center
                                    )

                                    Box(
                                        modifier = Modifier
                                            .height(54.dp)
                                            .width(18.dp),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .fillMaxHeight(barFraction)
                                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                                .background(barColor)
                                        )
                                    }

                                    Text(
                                        text = stat.shortName,
                                        fontSize = 10.sp,
                                        fontWeight = if (isBest || isWorst) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = if (isBest || isWorst) Slate900 else Slate700,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // En Çok Satan Günler ve En Az Satan Günler (Tarih + Gün + Satış Tutarı)
                if (analysis.topSellingDays.isNotEmpty() || analysis.lowestSellingDays.isNotEmpty()) {
                    HorizontalDivider(color = Slate100, thickness = 1.dp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RankedSalesDaysBox(
                            title = "En Çok Satan",
                            rows = analysis.topSellingDays,
                            accentColor = EmeraldSuccess,
                            badgeBg = NormalGreenContainer,
                            amountColor = NormalGreenDark,
                            zoneId = zoneId,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )

                        if (analysis.lowestSellingDays.isNotEmpty()) {
                            RankedSalesDaysBox(
                                title = "En Az Satan",
                                rows = analysis.lowestSellingDays,
                                accentColor = ExpiredRed,
                                badgeBg = ExpiredRedContainer,
                                amountColor = ExpiredRedDark,
                                zoneId = zoneId,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class InsightPalette(
    val bg: Color,
    val border: Color,
    val iconTint: Color,
    val textTint: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

@Composable
private fun MiniLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium,
            color = Slate700.copy(alpha = 0.78f),
            maxLines = 1
        )
    }
}

@Composable
private fun RankedSalesDaysBox(
    title: String,
    rows: List<CategoryDailySaleRow>,
    accentColor: Color,
    badgeBg: Color,
    amountColor: Color,
    zoneId: ZoneId,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Slate50,
        border = BorderStroke(1.dp, Slate200),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(accentColor)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = amountColor,
                    maxLines = 1
                )

                rows.forEachIndexed { idx, row ->
                    val shortDay = formatShortDayOfWeek(row.timestampMillis, zoneId)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(badgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${idx + 1}",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = amountColor
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "${row.shortDate} · $shortDay",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Slate700,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            AutoSizeMetricText(
                                text = formatAnalysisFullTl(row.dailySales),
                                maxFontSize = 11.5.sp,
                                minFontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = amountColor,
                                textAlign = TextAlign.Start,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
