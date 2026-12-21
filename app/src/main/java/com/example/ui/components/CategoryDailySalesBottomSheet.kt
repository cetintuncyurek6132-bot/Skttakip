package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.util.TurkishFormat
import java.util.Locale
import kotlin.math.roundToLong

data class CategoryDailySaleRow(
    val timestampMillis: Long,
    val formattedDate: String,
    val dayOfWeek: String,
    val shortDate: String,
    val dailySales: Double,
    val intervalDays: Long,
    val coveredPeriodLabel: String = "",
    val isCycleReset: Boolean = false,
    val isBaselineFallback: Boolean = false
)

private enum class DailySheetRange(val label: String, val days: Int?) {
    LAST_7("Son 7 Gün", 7),
    LAST_30("Son 30 Gün", 30),
    ALL("Tümü", null)
}

private fun formatSheetFullTl(amount: Double): String {
    val safe = if (amount.isNaN() || amount.isInfinite() || amount < 0.0) 0.0 else amount
    return TurkishFormat.formatIntegerTl(safe)
}

private fun formatSheetSignedTl(amount: Double): String {
    val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
    return TurkishFormat.formatSignedIntegerTl(safe)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDailySalesBottomSheet(
    categoryKey: String,
    categoryTitle: String,
    categoryIcon: ImageVector,
    accentColor: Color,
    iconBgColor: Color,
    titleColor: Color,
    dailyRows: List<CategoryDailySaleRow>,
    onDismiss: () -> Unit
) {
    var selectedRange by rememberSaveable(categoryKey) { mutableStateOf(DailySheetRange.ALL) }

    val filteredRows = remember(dailyRows, selectedRange) {
        val limit = selectedRange.days
        if (limit == null) dailyRows else dailyRows.take(limit)
    }

    val summary = remember(filteredRows) {
        if (filteredRows.isEmpty()) {
            Triple(0.0, 0.0, null as CategoryDailySaleRow?)
        } else {
            val total = filteredRows.sumOf { it.dailySales }
            val avg = total / filteredRows.size.toDouble()
            val peak = filteredRows.maxByOrNull { it.dailySales }
            Triple(total, avg, peak)
        }
    }
    val (totalSales, avgDailySales, peakRow) = summary
    val maxPositiveAmount = remember(filteredRows) {
        filteredRows.maxOfOrNull { it.dailySales.coerceAtLeast(0.0) }?.coerceAtLeast(1.0) ?: 1.0
    }
    val weekdayAnalysis = remember(categoryTitle, filteredRows) {
        computeCategoryWeekdayAnalysis(
            categoryTitle = categoryTitle,
            dailyRows = filteredRows
        )
    }

    AppBottomSheetWrapper(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Slate50
    ) { dismissSheet ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .statusBarsPadding()
                .testTag("category_daily_sales_sheet")
        ) {
            // Üst Renkli Başlık Şeridi
            Surface(
                color = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 12.dp, top = 4.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(iconBgColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = categoryIcon,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$categoryTitle Günlük Satışları",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Slate900,
                                    letterSpacing = (-0.2).sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${filteredRows.size} tamamlanan satış günü • Giriş günü hariç",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Slate700.copy(alpha = 0.76f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = dismissSheet,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("category_daily_sales_close_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Slate50)
                                    .border(1.dp, Slate200, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Kapat",
                                    tint = Slate600,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    // Aralık Seçici (Son 7 Gün / Son 30 Gün / Tümü)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Slate100,
                        border = BorderStroke(1.dp, Slate200),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            DailySheetRange.entries.forEach { range ->
                                val isSelected = selectedRange == range
                                Surface(
                                    onClick = { selectedRange = range },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (isSelected) Color.White else Color.Transparent,
                                    shadowElevation = if (isSelected) 1.dp else 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 40.dp)
                                        .testTag("daily_sheet_range_${range.name.lowercase(Locale.ROOT)}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = range.label,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            color = if (isSelected) Slate900 else Slate700.copy(alpha = 0.78f),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3'lü Kurumsal Özet KPI Şeridi
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DailySheetSummaryTile(
                            label = "Toplam Satış",
                            value = formatSheetFullTl(totalSales),
                            valueColor = Slate900,
                            accentColor = accentColor,
                            modifier = Modifier.weight(1f)
                        )
                        DailySheetSummaryTile(
                            label = "Günlük Ort.",
                            value = formatSheetFullTl(avgDailySales),
                            valueColor = titleColor,
                            accentColor = accentColor,
                            modifier = Modifier.weight(1f)
                        )
                        DailySheetSummaryTile(
                            label = peakRow?.let { "Zirve (${it.shortDate})" } ?: "Zirve Gün",
                            value = peakRow?.let { formatSheetFullTl(it.dailySales.coerceAtLeast(0.0)) } ?: "—",
                            valueColor = Color(0xFF15803D),
                            accentColor = Color(0xFF16A34A),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = Slate200, thickness = 1.dp)
                }
            }

            // Günlük Satış Satırları Listesi
            if (filteredRows.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(iconBgColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = "Günlük satış verisi bulunamadı",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate900
                        )
                        Text(
                            text = "Günlük tutar hesaplanabilmesi için en az bir ciro kaydı girilmelidir.",
                            fontSize = 12.sp,
                            color = Slate700.copy(alpha = 0.75f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("category_daily_sales_list"),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "${categoryKey}_weekday_analysis") {
                        CategoryWeekdayAnalysisSection(
                            analysis = weekdayAnalysis,
                            accentColor = accentColor,
                            iconBgColor = iconBgColor,
                            titleColor = titleColor
                        )
                    }

                    item(key = "${categoryKey}_daily_list_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(accentColor)
                                )
                                Text(
                                    text = "Günlük Satış Dökümü",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Slate900
                                )
                            }
                            Text(
                                text = "${filteredRows.size} gün",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Slate700.copy(alpha = 0.72f)
                            )
                        }
                    }

                    itemsIndexed(
                        items = filteredRows,
                        key = { _, row -> "${categoryKey}_${row.timestampMillis}" }
                    ) { index, row ->
                        val isLatestDay = index == 0
                        val rounded = row.dailySales.roundToLong()
                        val amountColor = when {
                            rounded > 0L -> Color(0xFF15803D)
                            rounded < 0L -> Color(0xFFDC2626)
                            else -> Slate700
                        }
                        val barFraction = if (row.dailySales > 0.0) {
                            (row.dailySales / maxPositiveAmount).toFloat().coerceIn(0.04f, 1f)
                        } else {
                            0f
                        }

                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = Color.White,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isLatestDay) accentColor.copy(alpha = 0.45f) else Slate200
                            ),
                            shadowElevation = if (isLatestDay) 1.5.dp else 0.5.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("daily_sale_row_${row.timestampMillis}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.5.dp)
                                        .fillMaxHeight()
                                        .background(if (isLatestDay) accentColor else accentColor.copy(alpha = 0.28f))
                                )

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = row.formattedDate,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Slate900,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (isLatestDay) {
                                                    Surface(
                                                        shape = RoundedCornerShape(5.dp),
                                                        color = iconBgColor
                                                    ) {
                                                        Text(
                                                            text = "Son Gün",
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = titleColor,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = row.dayOfWeek,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = Slate700.copy(alpha = 0.72f),
                                                    maxLines = 1
                                                )
                                                if (row.intervalDays > 1L) {
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = Slate100
                                                    ) {
                                                        Text(
                                                            text = if (row.coveredPeriodLabel.isNotBlank()) {
                                                                "${row.coveredPeriodLabel} (${row.intervalDays}g ort.)"
                                                            } else {
                                                                "${row.intervalDays}g ort."
                                                            },
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = Slate700,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                            maxLines = 1
                                                        )
                                                    }
                                                } else if (row.isCycleReset) {
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = Slate100
                                                    ) {
                                                        Text(
                                                            text = "Yeni Dönem",
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = Slate700,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = when {
                                                rounded > 0L -> Color(0xFF16A34A).copy(alpha = 0.1f)
                                                rounded < 0L -> Color(0xFFDC2626).copy(alpha = 0.1f)
                                                else -> Slate100
                                            }
                                        ) {
                                            AutoSizeMetricText(
                                                text = formatSheetSignedTl(row.dailySales),
                                                maxFontSize = 13.5.sp,
                                                minFontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = amountColor,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                            )
                                        }
                                    }

                                    // İnce Karşılaştırma Çubuğu
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(Slate100)
                                    ) {
                                        if (barFraction > 0f) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(barFraction)
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(accentColor.copy(alpha = if (isLatestDay) 0.9f else 0.65f))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailySheetSummaryTile(
    label: String,
    value: String,
    valueColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = Slate50,
        border = BorderStroke(1.dp, Slate200),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(accentColor.copy(alpha = 0.75f))
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Slate700.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                AutoSizeMetricText(
                    text = value,
                    maxFontSize = 12.5.sp,
                    minFontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = valueColor,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
