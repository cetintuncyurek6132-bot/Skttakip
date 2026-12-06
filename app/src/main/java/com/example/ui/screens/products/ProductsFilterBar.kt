package com.example.ui.screens.products

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ProductFilter
import com.example.ui.ProductGroupFilter
import com.example.ui.theme.CriticalOrange
import com.example.ui.theme.ExpiredRed
import com.example.ui.theme.SoonYellowDark
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoisePrimary
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun FilterChipBadge(
    selected: Boolean,
    onClick: () -> Unit,
    selectedColor: Color,
    selectedContentColor: Color = Color.White,
    unselectedBorderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
    unselectedContainerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    icon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) selectedColor else unselectedContainerColor,
        border = if (selected) null else BorderStroke(1.dp, unselectedBorderColor),
        modifier = modifier
            .defaultMinSize(minHeight = 38.dp)
            .height(38.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 11.dp)
                .fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                icon()
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) selectedContentColor else MaterialTheme.colorScheme.onSurface
            )
            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(4.dp))
                trailingIcon()
            }
        }
    }
}

@Composable
fun ProductsFilterBar(
    hasDateFilter: Boolean,
    startDateFilter: Long?,
    endDateFilter: Long?,
    selectedFilter: ProductFilter,
    selectedGroupFilter: ProductGroupFilter,
    dateFormat: SimpleDateFormat,
    totalProductCount: Int = 0,
    onOpenDateRange: () -> Unit,
    onClearDateRange: () -> Unit,
    onOpenQrFixMode: () -> Unit = {},
    onFilterSelect: (ProductFilter) -> Unit,
    onGroupFilterSelect: (ProductGroupFilter) -> Unit = {}
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. "Tarih Aralığı"
            item {
                val dateLabel = if (hasDateFilter) {
                    val startStr = startDateFilter?.let { dateFormat.format(Date(it)) } ?: "..."
                    val endStr = endDateFilter?.let { dateFormat.format(Date(it)) } ?: "..."
                    "$startStr - $endStr"
                } else {
                    "Tarih Aralığı"
                }

                FilterChipBadge(
                    selected = hasDateFilter,
                    onClick = onOpenDateRange,
                    selectedColor = TurquoisePrimary,
                    selectedContentColor = Color.White,
                    icon = {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = "Tarih Aralığı",
                            tint = if (hasDateFilter) Color.White else TurquoisePrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    trailingIcon = if (hasDateFilter) {
                        {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Tarih Filtresini Temizle",
                                tint = Color.White,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { onClearDateRange() }
                                    .padding(2.dp)
                            )
                        }
                    } else null,
                    label = dateLabel,
                    modifier = Modifier.testTag("date_range_filter_button")
                )
            }

            // 2. "Tümü (X)"
            item {
                val isAllSelected = selectedFilter == ProductFilter.ALL &&
                    selectedGroupFilter == ProductGroupFilter.ALL &&
                    !hasDateFilter
                val allLabel = if (totalProductCount > 0) "Tümü ($totalProductCount)" else "Tümü"

                FilterChipBadge(
                    selected = isAllSelected,
                    onClick = {
                        onFilterSelect(ProductFilter.ALL)
                        if (selectedGroupFilter != ProductGroupFilter.ALL) {
                            onGroupFilterSelect(ProductGroupFilter.ALL)
                        }
                        if (hasDateFilter) onClearDateRange()
                    },
                    selectedColor = TurquoisePrimary,
                    selectedContentColor = Color.White,
                    label = allLabel,
                    modifier = Modifier.testTag("filter_chip_all")
                )
            }

            // Dashboard / Bildirim yönlendirmesi ile aktif olan özel durum filtresi rozeti
            if (selectedFilter == ProductFilter.EXPIRED ||
                selectedFilter == ProductFilter.CRITICAL ||
                selectedFilter == ProductFilter.SOON ||
                selectedFilter == ProductFilter.HIGH_STOCK
            ) {
                item {
                    val (activeLabel, activeColor) = when (selectedFilter) {
                        ProductFilter.EXPIRED -> "Süresi Geçen" to ExpiredRed
                        ProductFilter.CRITICAL -> "Kritik (1-7 Gün)" to CriticalOrange
                        ProductFilter.SOON -> "Yakın (8-15 Gün)" to SoonYellowDark
                        ProductFilter.HIGH_STOCK -> "Yüksek Stok" to Color(0xFF4338CA)
                        else -> "" to TurquoisePrimary
                    }
                    FilterChipBadge(
                        selected = true,
                        onClick = { onFilterSelect(ProductFilter.ALL) },
                        selectedColor = activeColor,
                        selectedContentColor = Color.White,
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Durum Filtresini Kaldır",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = activeLabel,
                        modifier = Modifier.testTag("filter_chip_active_status")
                    )
                }
            }

            // 3. "Önemli"
            item {
                val isImportantSelected = selectedFilter == ProductFilter.IMPORTANT

                FilterChipBadge(
                    selected = isImportantSelected,
                    onClick = {
                        onFilterSelect(
                            if (isImportantSelected) ProductFilter.ALL else ProductFilter.IMPORTANT
                        )
                    },
                    selectedColor = Color(0xFFD97706),
                    selectedContentColor = Color.White,
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Önemli",
                            tint = if (isImportantSelected) Color.White else Color(0xFFD97706),
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = "Önemli",
                    modifier = Modifier.testTag("filter_chip_important")
                )
            }

            // 4. "Acil (Son 7 Gün)"
            item {
                val isUrgentSelected = selectedFilter == ProductFilter.URGENT_0_TO_7

                FilterChipBadge(
                    selected = isUrgentSelected,
                    onClick = {
                        onFilterSelect(
                            if (isUrgentSelected) ProductFilter.ALL else ProductFilter.URGENT_0_TO_7
                        )
                    },
                    selectedColor = Color(0xFFDC2626),
                    selectedContentColor = Color.White,
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = "Acil (Son 7 Gün)",
                            tint = if (isUrgentSelected) Color.White else Color(0xFFDC2626),
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = "Acil (Son 7 Gün)",
                    modifier = Modifier.testTag("filter_chip_urgent")
                )
            }

            // 5. Reyon / Grup Filtreleri (Dolap / Gıda)
            item {
                val isDolap = selectedGroupFilter == ProductGroupFilter.DOLAP
                FilterChipBadge(
                    selected = isDolap,
                    onClick = { onGroupFilterSelect(ProductGroupFilter.DOLAP) },
                    selectedColor = Color(0xFF0284C7),
                    selectedContentColor = Color.White,
                    label = "Dolap",
                    modifier = Modifier.testTag("filter_chip_group_dolap")
                )
            }

            item {
                val isGida = selectedGroupFilter == ProductGroupFilter.GIDA
                FilterChipBadge(
                    selected = isGida,
                    onClick = { onGroupFilterSelect(ProductGroupFilter.GIDA) },
                    selectedColor = Color(0xFF15803D),
                    selectedContentColor = Color.White,
                    label = "Gıda",
                    modifier = Modifier.testTag("filter_chip_group_gida")
                )
            }

            // 6. Hızlı Etiket / QR Düzeltme
            item {
                FilterChipBadge(
                    selected = false,
                    onClick = onOpenQrFixMode,
                    selectedColor = TurquoiseDark,
                    unselectedContainerColor = TurquoisePrimary.copy(alpha = 0.12f),
                    unselectedBorderColor = TurquoisePrimary.copy(alpha = 0.45f),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = "Etiket / QR",
                            tint = TurquoiseDark,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = "Etiket / QR",
                    modifier = Modifier.testTag("filter_chip_qr_fix")
                )
            }
        }
    }
}
