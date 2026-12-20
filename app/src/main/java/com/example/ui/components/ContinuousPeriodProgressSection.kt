package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.InventoryAuditEntity
import com.example.ui.theme.ExpiredRedBorder
import com.example.ui.theme.ExpiredRedContainer
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.NormalGreenBorder
import com.example.ui.theme.NormalGreenContainer
import com.example.ui.theme.NormalGreenDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.viewmodel.ContinuousChartPoint
import com.example.ui.viewmodel.buildContinuousChartPoints
import com.example.ui.viewmodel.computeContinuousPeriodTrendSummary
import com.example.ui.viewmodel.filterAuditsForContinuousPeriod
import com.example.ui.viewmodel.formatContinuousPeriodKeyLabel
import com.example.ui.viewmodel.normalizeContinuousPeriodKey
import com.example.ui.viewmodel.resolveContinuousRecordDateMillis
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun ContinuousPeriodProgressSection(
    activePeriod: String,
    sortedHistoryNewestFirst: List<InventoryAuditEntity>,
    effectiveTargetRatio: Double,
    moneyFormatter: DecimalFormat,
    ratioFormatter: DecimalFormat
) {
    val trLocale = remember { Locale.forLanguageTag("tr-TR") }
    val dayMonthFormatter = remember(trLocale) {
        SimpleDateFormat("d MMMM", trLocale)
    }
    val shortDayMonthFormatter = remember(trLocale) {
        SimpleDateFormat("d MMM", trLocale)
    }

    val availablePeriodKeys = remember(sortedHistoryNewestFirst) {
        sortedHistoryNewestFirst
            .map {
                normalizeContinuousPeriodKey(
                    rawPeriod = it.auditPeriod,
                    fallbackDateMillis = resolveContinuousRecordDateMillis(it)
                )
            }
            .distinct()
            .sortedDescending()
    }

    val defaultPeriodKey = remember(sortedHistoryNewestFirst, activePeriod, availablePeriodKeys) {
        val newestFallback = sortedHistoryNewestFirst.firstOrNull()?.let {
            resolveContinuousRecordDateMillis(it)
        } ?: System.currentTimeMillis()
        if (activePeriod.isNotBlank()) {
            normalizeContinuousPeriodKey(activePeriod, newestFallback)
        } else {
            availablePeriodKeys.firstOrNull()
                ?: normalizeContinuousPeriodKey("", newestFallback)
        }
    }

    var selectedPeriodKey by remember(defaultPeriodKey) {
        mutableStateOf(defaultPeriodKey)
    }
    val activePeriodKey = if (selectedPeriodKey in availablePeriodKeys) {
        selectedPeriodKey
    } else {
        defaultPeriodKey
    }
    val activePeriodDisplayLabel = remember(activePeriodKey, activePeriod) {
        formatContinuousPeriodKeyLabel(activePeriodKey).ifBlank { activePeriod }
    }

    // Aktif döneme ait kayıtları normalleştirilmiş dönem anahtarıyla kronolojik sırada hazırla
    val periodChronological = remember(sortedHistoryNewestFirst, activePeriodKey) {
        val fallbackMillis = sortedHistoryNewestFirst.firstOrNull()?.let {
            resolveContinuousRecordDateMillis(it)
        } ?: System.currentTimeMillis()
        filterAuditsForContinuousPeriod(
            audits = sortedHistoryNewestFirst,
            activePeriod = activePeriodKey,
            fallbackDateMillis = fallbackMillis
        )
    }

    var showAllHistoryModal by remember { mutableStateOf(false) }

    if (periodChronological.isEmpty()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("continuous_period_progress_empty"),
            shape = RoundedCornerShape(16.dp),
            color = Slate50,
            border = BorderStroke(1.dp, Slate200)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ShowChart,
                    contentDescription = null,
                    tint = TurquoiseDark,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = "Henüz geçmiş kaydı bulunmuyor",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate800,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Aşağıdaki butondan veri girdiğinizde dönem içi tarih bazlı gelişim burada listelenir.",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Slate700,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val allChartPoints = remember(periodChronological) {
        buildContinuousChartPoints(periodChronological)
    }
    val validChartPoints = remember(allChartPoints) {
        allChartPoints.filter { it.ratioPercent != null }
    }
    val zeroRevenueWithFireCount = allChartPoints.size - validChartPoints.size

    val trendSummary = remember(validChartPoints) {
        computeContinuousPeriodTrendSummary(validChartPoints)
    }
    val latestOverallPoint = allChartPoints.last()

    val hasValidComparison = trendSummary.hasValidComparison
    val previousRatio = trendSummary.previousRatio ?: 0.0
    val latestValidRatio = trendSummary.latestRatio ?: 0.0
    val ratioDiff = trendSummary.diffFromPrevious ?: 0.0

    val latestMissingRevenue = latestOverallPoint.isZeroRevenueWithFire
    val isImproved = !latestMissingRevenue && trendSummary.isImproved
    val isWorsened = latestMissingRevenue || trendSummary.isWorsened

    val trendBg = when {
        isImproved -> NormalGreenContainer
        isWorsened -> ExpiredRedContainer
        else -> TurquoisePrimary.copy(alpha = 0.12f)
    }
    val trendBorder = when {
        isImproved -> NormalGreenBorder
        isWorsened -> ExpiredRedBorder
        else -> TurquoisePrimary.copy(alpha = 0.35f)
    }
    val trendTextColor = when {
        isImproved -> NormalGreenDark
        isWorsened -> ExpiredRedDark
        else -> TurquoiseDark
    }
    val trendBadgeText = when {
        latestMissingRevenue -> "Son Kayıtta Ciro Girilmemiş"
        validChartPoints.isEmpty() -> "Ciro Verisi Bekleniyor"
        !hasValidComparison -> "İlk Kayıt (%${ratioFormatter.format(latestValidRatio)})"
        isImproved -> "İyileşme Var (↓ %${ratioFormatter.format(abs(ratioDiff))})"
        isWorsened -> "Kötüleşme Var (↑ %${ratioFormatter.format(abs(ratioDiff))})"
        else -> "Değişim Yok (%0)"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("continuous_period_progress_section"),
        shape = RoundedCornerShape(16.dp),
        color = Slate50,
        border = BorderStroke(1.dp, Slate200)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. TREND BAŞLIĞI, DÖNEM SEÇİCİ VE ROZET
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ShowChart,
                            contentDescription = null,
                            tint = TurquoiseDark,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = "Dönem İçi Gelişim",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Slate900,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (activePeriodDisplayLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White,
                            border = BorderStroke(0.9.dp, Slate200)
                        ) {
                            Text(
                                text = activePeriodDisplayLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate700,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                if (availablePeriodKeys.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availablePeriodKeys.forEach { periodKey ->
                            val isSelected = periodKey == activePeriodKey
                            Surface(
                                onClick = { selectedPeriodKey = periodKey },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) TurquoisePrimary.copy(alpha = 0.16f) else Color.White,
                                border = BorderStroke(
                                    width = if (isSelected) 1.2.dp else 0.9.dp,
                                    color = if (isSelected) TurquoisePrimary else Slate200
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = formatContinuousPeriodKeyLabel(periodKey),
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = if (isSelected) TurquoiseDark else Slate700
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("continuous_period_trend_badge"),
                    shape = RoundedCornerShape(12.dp),
                    color = trendBg,
                    border = BorderStroke(1.dp, trendBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = trendBadgeText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = trendTextColor,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (hasValidComparison && !latestMissingRevenue) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "%${ratioFormatter.format(previousRatio)} → %${ratioFormatter.format(latestValidRatio)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = trendTextColor
                            )
                        }
                    }
                }
            }

            // 2. ÇİZGİ GRAFİK (2 veya daha fazla geçerli kayıt varsa)
            if (validChartPoints.size >= 2) {
                ContinuousPeriodLineChartCard(
                    validPoints = validChartPoints,
                    trendSummary = trendSummary,
                    zeroRevenueSkippedCount = zeroRevenueWithFireCount,
                    effectiveTargetRatio = effectiveTargetRatio,
                    shortDayMonthFormatter = shortDayMonthFormatter,
                    dayMonthFormatter = dayMonthFormatter,
                    moneyFormatter = moneyFormatter,
                    ratioFormatter = ratioFormatter
                )
            } else {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("continuous_period_chart_placeholder"),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Slate200)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = TurquoiseDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (zeroRevenueWithFireCount > 0 && validChartPoints.size < 2) {
                                "Oran trend grafiği için aynı dönemde cirosu girilmiş en az 2 kayıt gerekir."
                            } else {
                                "Dönem içi oran grafiği, aynı dönemde en az 2 kayıt girildiğinde otomatik çizilir (Hedef: %${ratioFormatter.format(effectiveTargetRatio)})."
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Slate700,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // 3. DÖNEM KAYIT LİSTESİ (Sabit max 280.dp iç kaydırmalı kutu + Son 5 kayıt)
            val recentEntriesNewestFirst = remember(periodChronological) {
                periodChronological.asReversed().take(5)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("continuous_period_chronological_list"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Geçmiş Kayıtlar (Son ${recentEntriesNewestFirst.size} kayıt)",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Slate800
                    )
                    if (periodChronological.size > recentEntriesNewestFirst.size) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White,
                            border = BorderStroke(0.8.dp, Slate200)
                        ) {
                            Text(
                                text = "Toplam ${periodChronological.size}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate700,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(
                        items = recentEntriesNewestFirst,
                        key = { index, item -> "${item.id}_$index" }
                    ) { index, item ->
                        val chronologicalIndex = periodChronological.size - 1 - index
                        val prevItem = if (chronologicalIndex > 0) {
                            periodChronological[chronologicalIndex - 1]
                        } else null
                        ContinuousHistoryEntryRow(
                            item = item,
                            prevItem = prevItem,
                            effectiveTargetRatio = effectiveTargetRatio,
                            isFirstChronological = chronologicalIndex == 0 && periodChronological.size > 1,
                            isLatest = chronologicalIndex == periodChronological.lastIndex,
                            rowIndex = index,
                            dayMonthFormatter = dayMonthFormatter,
                            moneyFormatter = moneyFormatter,
                            ratioFormatter = ratioFormatter
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showAllHistoryModal = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("continuous_view_all_history_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White,
                        contentColor = TurquoiseDark
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Tüm Geçmişi Gör (${periodChronological.size})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }

    if (showAllHistoryModal) {
        val allNewestFirst = remember(periodChronological) { periodChronological.asReversed() }
        Dialog(
            onDismissRequest = { showAllHistoryModal = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                color = Color.White
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = TurquoisePrimary.copy(alpha = 0.14f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = null,
                                        tint = TurquoiseDark,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Tüm Geçmiş Kayıtlar",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Slate900,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (activePeriodDisplayLabel.isNotBlank()) {
                                        "$activePeriodDisplayLabel • ${periodChronological.size} kayıt"
                                    } else {
                                        "${periodChronological.size} kayıt"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Slate700,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = { showAllHistoryModal = false },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Kapat",
                                tint = Slate700
                            )
                        }
                    }

                    HorizontalDivider(color = Slate200, thickness = 1.dp)

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Slate50),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(
                            items = allNewestFirst,
                            key = { index, item -> "all_cont_${item.id}_$index" }
                        ) { index, item ->
                            val chronologicalIndex = periodChronological.size - 1 - index
                            val prevItem = if (chronologicalIndex > 0) {
                                periodChronological[chronologicalIndex - 1]
                            } else null
                            ContinuousHistoryEntryRow(
                                item = item,
                                prevItem = prevItem,
                                effectiveTargetRatio = effectiveTargetRatio,
                                isFirstChronological = chronologicalIndex == 0 && periodChronological.size > 1,
                                isLatest = chronologicalIndex == periodChronological.lastIndex,
                                rowIndex = index,
                                dayMonthFormatter = dayMonthFormatter,
                                moneyFormatter = moneyFormatter,
                                ratioFormatter = ratioFormatter
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinuousPeriodLineChartCard(
    validPoints: List<ContinuousChartPoint>,
    trendSummary: com.example.ui.viewmodel.ContinuousPeriodTrendSummary,
    zeroRevenueSkippedCount: Int,
    effectiveTargetRatio: Double,
    shortDayMonthFormatter: SimpleDateFormat,
    dayMonthFormatter: SimpleDateFormat,
    moneyFormatter: DecimalFormat,
    ratioFormatter: DecimalFormat
) {
    val chartRatios = remember(validPoints) {
        validPoints.map { it.ratioPercent ?: 0.0 }
    }
    val lineColor = when {
        trendSummary.isImproved -> NormalGreenDark
        trendSummary.isWorsened -> ExpiredRedDark
        else -> TurquoiseDark
    }
    val hasPositiveTarget = effectiveTargetRatio > 0.0
    val maxVal = remember(chartRatios, effectiveTargetRatio, hasPositiveTarget) {
        maxOf(
            chartRatios.maxOrNull() ?: 0.0,
            if (hasPositiveTarget) effectiveTargetRatio else 0.0,
            0.5
        ) * 1.18
    }
    val minVal = 0.0
    val range = (maxVal - minVal).coerceAtLeast(0.1)

    var selectedIndex by remember(validPoints) {
        mutableStateOf(validPoints.lastIndex)
    }
    val safeSelectedIndex = selectedIndex.coerceIn(0, validPoints.lastIndex)
    val selectedPoint = validPoints[safeSelectedIndex]
    val useEvenColumnLayout = validPoints.size <= 5

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("continuous_period_line_chart"),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Slate200)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Başlık + Hedef Referans Rozeti
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Dönem İçi Oran Trendi",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Slate800
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (hasPositiveTarget) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = TurquoisePrimary.copy(alpha = 0.12f),
                            border = BorderStroke(0.8.dp, TurquoisePrimary.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "Hedef: %${ratioFormatter.format(effectiveTargetRatio)}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TurquoiseDark,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "${validPoints.size} Kayıt",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate700
                    )
                }
            }

            val yAxisLabelWidth = 42.dp

            // Üst oran etiketleri (N <= 5 ise her noktanın tam üzerinde hizalı)
            if (useEvenColumnLayout) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = yAxisLabelWidth)
                ) {
                    chartRatios.forEachIndexed { idx, ratioVal ->
                        val isSelected = idx == safeSelectedIndex
                        val pointOverTarget = hasPositiveTarget && ratioVal > effectiveTargetRatio
                        Text(
                            text = "%${ratioFormatter.format(ratioVal)}",
                            fontSize = if (isSelected) 11.5.sp else 10.5.sp,
                            fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                            color = when {
                                isSelected -> if (pointOverTarget) ExpiredRedDark else NormalGreenDark
                                else -> Slate800
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = yAxisLabelWidth),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Baş: %${ratioFormatter.format(trendSummary.displayStartRatio)}",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate800
                    )
                    Text(
                        text = "Min: %${ratioFormatter.format(trendSummary.displayMinRatio)}",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = NormalGreenDark
                    )
                    Text(
                        text = "Son: %${ratioFormatter.format(trendSummary.displayLatestRatio)}",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        color = lineColor
                    )
                }
            }

            // Sol Y-Ekseni Etiketleri + Çizgi Grafik Canvas
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .width(yAxisLabelWidth)
                        .fillMaxHeight()
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "%${ratioFormatter.format(maxVal)}",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Slate700,
                        maxLines = 1,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text(
                        text = "%${ratioFormatter.format(maxVal / 2.0)}",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Slate700,
                        maxLines = 1,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text(
                        text = "%0",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Slate700,
                        maxLines = 1,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pointerInput(validPoints, useEvenColumnLayout) {
                            detectTapGestures { tapOffset ->
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val count = validPoints.size
                                val sidePad = if (useEvenColumnLayout) 0f else 10.dp.toPx()
                                var closestIdx = 0
                                var closestDist = Float.MAX_VALUE
                                for (i in 0 until count) {
                                    val ptX = if (useEvenColumnLayout) {
                                        ((i + 0.5f) / count.toFloat()) * w
                                    } else {
                                        sidePad + (i.toFloat() / (count - 1).toFloat()) * (w - 2f * sidePad)
                                    }
                                    val dist = abs(tapOffset.x - ptX)
                                    if (dist < closestDist) {
                                        closestDist = dist
                                        closestIdx = i
                                    }
                                }
                                selectedIndex = closestIdx
                            }
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    val topPad = 10.dp.toPx()
                    val bottomPad = 10.dp.toPx()
                    val drawH = (h - topPad - bottomPad).coerceAtLeast(1f)
                    val sidePad = if (useEvenColumnLayout) 0f else 10.dp.toPx()

                    // Yatay kılavuz çizgileri
                    val gridDash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    for (i in 0..2) {
                        val yPos = topPad + drawH * (i / 2f)
                        drawLine(
                            color = Color(0xFFE2E8F0),
                            start = Offset(0f, yPos),
                            end = Offset(w, yPos),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = gridDash
                        )
                    }

                    // Hedef Oran Referans Çizgisi
                    if (hasPositiveTarget) {
                        val normalizedTarget = ((effectiveTargetRatio - minVal) / range)
                            .toFloat()
                            .coerceIn(0f, 1f)
                        val targetY = topPad + drawH - (normalizedTarget * drawH)
                        drawLine(
                            color = TurquoiseDark.copy(alpha = 0.72f),
                            start = Offset(0f, targetY),
                            end = Offset(w, targetY),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                    }

                    val points = chartRatios.mapIndexed { index, r ->
                        val x = if (useEvenColumnLayout) {
                            ((index + 0.5f) / chartRatios.size.toFloat()) * w
                        } else {
                            sidePad + (index.toFloat() / (chartRatios.size - 1).toFloat()) * (w - 2f * sidePad)
                        }
                        val normalizedY = ((r - minVal) / range).toFloat().coerceIn(0f, 1f)
                        val y = topPad + drawH - (normalizedY * drawH)
                        Offset(x, y)
                    }

                    if (points.size >= 2) {
                        val fillBottomY = topPad + drawH
                        val fillPath = Path().apply {
                            moveTo(points.first().x, fillBottomY)
                            points.forEach { pt -> lineTo(pt.x, pt.y) }
                            lineTo(points.last().x, fillBottomY)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    lineColor.copy(alpha = 0.22f),
                                    lineColor.copy(alpha = 0.02f)
                                ),
                                startY = topPad,
                                endY = fillBottomY
                            )
                        )

                        val strokePath = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            for (i in 1 until points.size) {
                                lineTo(points[i].x, points[i].y)
                            }
                        }
                        drawPath(
                            path = strokePath,
                            color = lineColor,
                            style = Stroke(
                                width = 2.8.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    points.forEachIndexed { idx, pt ->
                        val isSelected = idx == safeSelectedIndex
                        val ratioVal = chartRatios[idx]
                        val dotColor = if (hasPositiveTarget && ratioVal > effectiveTargetRatio) {
                            ExpiredRedDark
                        } else {
                            NormalGreenDark
                        }
                        if (isSelected) {
                            drawCircle(
                                color = dotColor.copy(alpha = 0.18f),
                                radius = 10.dp.toPx(),
                                center = pt
                            )
                        }
                        drawCircle(
                            color = Color.White,
                            radius = if (isSelected) 6.dp.toPx() else 4.8.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = dotColor,
                            radius = if (isSelected) 4.2.dp.toPx() else 3.2.dp.toPx(),
                            center = pt
                        )
                    }
                }
            }

            // Alt tarih etiketleri (N <= 5 ise her noktanın tam altında hizalı)
            if (useEvenColumnLayout) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = yAxisLabelWidth)
                ) {
                    validPoints.forEachIndexed { idx, point ->
                        val label = shortDayMonthFormatter.format(Date(point.dateMillis))
                        val isSelected = idx == safeSelectedIndex
                        Text(
                            text = if (idx == validPoints.lastIndex) "$label (Son)" else label,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected || idx == validPoints.lastIndex) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (isSelected) Slate900 else Slate700,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                val midPoint = validPoints[validPoints.size / 2]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = yAxisLabelWidth),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = shortDayMonthFormatter.format(Date(validPoints.first().dateMillis)),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Slate700
                    )
                    Text(
                        text = shortDayMonthFormatter.format(Date(midPoint.dateMillis)),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Slate700
                    )
                    Text(
                        text = "${shortDayMonthFormatter.format(Date(validPoints.last().dateMillis))} (Son)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Slate900
                    )
                }
            }

            // Seçili nokta detay şeridi (dokunarak tüm noktalar incelenebilir)
            val selRatio = selectedPoint.ratioPercent ?: 0.0
            val selOverTarget = hasPositiveTarget && selRatio > effectiveTargetRatio
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Slate50,
                border = BorderStroke(0.8.dp, Slate200),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = dayMonthFormatter.format(Date(selectedPoint.dateMillis)),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Slate900
                        )
                        Text(
                            text = "Ciro: ${moneyFormatter.format(selectedPoint.audit.revenue)} ₺ • Fire: ${moneyFormatter.format(selectedPoint.audit.fireCost)} ₺",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate700,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = if (selOverTarget) ExpiredRedContainer else NormalGreenContainer
                    ) {
                        Text(
                            text = "%${ratioFormatter.format(selRatio)}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (selOverTarget) ExpiredRedDark else NormalGreenDark,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (trendSummary.zeroRatioSkippedCount > 0 && !useEvenColumnLayout) {
                Text(
                    text = "Not: Baş ve Min değerlerinde firesiz (%0) ${trendSummary.zeroRatioSkippedCount} kayıt hariç tutuldu.",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = Slate700
                )
            }

            if (zeroRevenueSkippedCount > 0) {
                Text(
                    text = "Not: Ciro tutarı girilmemiş ($zeroRevenueSkippedCount) kayıt oran eğrisine dahil edilmedi.",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = ExpiredRedDark
                )
            }
        }
    }
}

@Composable
private fun ContinuousHistoryEntryRow(
    item: InventoryAuditEntity,
    prevItem: InventoryAuditEntity?,
    effectiveTargetRatio: Double,
    isFirstChronological: Boolean,
    isLatest: Boolean,
    rowIndex: Int,
    dayMonthFormatter: SimpleDateFormat,
    moneyFormatter: DecimalFormat,
    ratioFormatter: DecimalFormat
) {
    val itemRatio = if (item.revenue > 0.0) (item.fireCost / item.revenue) * 100.0 else 0.0
    val prevRatio = if (prevItem != null && prevItem.revenue > 0.0) {
        (prevItem.fireCost / prevItem.revenue) * 100.0
    } else null
    val diffFromPrev = if (prevRatio != null) itemRatio - prevRatio else null
    val entryDateLabel = dayMonthFormatter.format(Date(resolveContinuousRecordDateMillis(item)))

    val resolvedTarget = if (item.targetRatio > 0.0) item.targetRatio else effectiveTargetRatio
    val isZeroRevWithFire = item.revenue <= 0.0 && item.fireCost > 0.0
    val isItemOverTarget = isZeroRevWithFire || (resolvedTarget > 0.0 && itemRatio > resolvedTarget)
    val pillBg = if (isItemOverTarget) ExpiredRedContainer else NormalGreenContainer
    val pillColor = if (isItemOverTarget) ExpiredRedDark else NormalGreenDark

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("continuous_period_row_$rowIndex"),
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(
            width = if (isLatest) 1.2.dp else 0.9.dp,
            color = if (isLatest) TurquoisePrimary.copy(alpha = 0.55f) else Slate200
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entryDateLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Slate900
                    )
                    if (isFirstChronological) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Slate50,
                            border = BorderStroke(0.7.dp, Slate200)
                        ) {
                            Text(
                                text = "İlk",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate700,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                            )
                        }
                    } else if (isLatest) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = TurquoisePrimary.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "Güncel",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TurquoiseDark,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "Ciro: ${moneyFormatter.format(item.revenue)} ₺ • Fire: ${moneyFormatter.format(item.fireCost)} ₺",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Slate700,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = pillBg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isZeroRevWithFire) "Ciro Yok" else "%${ratioFormatter.format(itemRatio)}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = pillColor
                    )
                    if (!isZeroRevWithFire && prevItem != null && !(prevItem.revenue <= 0.0 && prevItem.fireCost > 0.0) && diffFromPrev != null && abs(diffFromPrev) > 0.0001) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (diffFromPrev < 0.0) "↓" else "↑",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = if (diffFromPrev < 0.0) NormalGreenDark else ExpiredRedDark
                        )
                    }
                }
            }
        }
    }
}
