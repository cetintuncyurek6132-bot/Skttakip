package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Product
import com.example.ui.ProductFilter
import com.example.ui.ProductGroupFilter
import com.example.ui.components.WhatsAppShareModal
import com.example.ui.screens.products.DateRangePickerModal
import com.example.ui.screens.products.ProductsEmptyState
import com.example.ui.screens.products.ProductsFilterBar
import com.example.ui.screens.products.ProductsGroupedList
import com.example.ui.theme.CriticalOrangeContainer
import com.example.ui.theme.CriticalOrangeDark
import com.example.ui.theme.ExpiredRedContainer
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoiseLight
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProductsScreen(
    products: List<Product>,
    allProducts: List<Product> = products,
    stockLogs: List<com.example.data.StockLog> = emptyList(),
    totalRegisteredCount: Int = remember(allProducts) { allProducts.count { !it.isDeleted && it.sktTarihi > 0L && it.stokAdedi > 0 } },
    searchQuery: String,
    selectedFilter: ProductFilter,
    selectedGroupFilter: ProductGroupFilter = ProductGroupFilter.ALL,
    startDateFilter: Long?,
    endDateFilter: Long?,
    onSearchQueryChange: (String) -> Unit,
    onFilterSelect: (ProductFilter) -> Unit,
    onGroupFilterSelect: (ProductGroupFilter) -> Unit = {},
    onDateRangeSelect: (start: Long?, end: Long?) -> Unit = { _, _ -> },
    onClearDateRange: () -> Unit = {},
    onProductClick: (Product) -> Unit,
    onDeleteProduct: (Product) -> Unit,
    onAddProductClick: () -> Unit,
    onQuickAddSkt: (Product) -> Unit = {},
    onOpenQrFixMode: () -> Unit = {}
) {
    val todayMidnight by com.example.util.rememberTodayMidnight()
    val listState = rememberLazyListState()
    var isDateRangeModalOpen by remember { mutableStateOf(false) }
    var isWhatsAppShareModalOpen by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("tr-TR")) }

    val hasDateFilter = startDateFilter != null || endDateFilter != null

    val listSummary = remember(products, todayMidnight) {
        var totalStock = 0
        var expiredCount = 0
        var criticalCount = 0
        for (p in products) {
            if (p.stokAdedi > 0) {
                totalStock += p.stokAdedi
                if (p.sktTarihi > 0L) {
                    val days = p.getRemainingDays(todayMidnight)
                    if (days <= 0L) {
                        expiredCount++
                    } else if (days <= 7L) {
                        criticalCount++
                    }
                }
            }
        }
        Triple(totalStock, expiredCount, criticalCount)
    }

    LaunchedEffect(selectedFilter, selectedGroupFilter, searchQuery, startDateFilter, endDateFilter) {
        if (listState.firstVisibleItemIndex > 0) {
            listState.scrollToItem(0)
        }
    }

    if (isDateRangeModalOpen) {
        DateRangePickerModal(
            initialStart = startDateFilter,
            initialEnd = endDateFilter,
            onDismiss = { isDateRangeModalOpen = false },
            onApply = { start, end ->
                onDateRangeSelect(start, end)
                isDateRangeModalOpen = false
            },
            onClear = {
                onClearDateRange()
                isDateRangeModalOpen = false
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
    ) {
        // Top Filters bar
        ProductsFilterBar(
            hasDateFilter = hasDateFilter,
            startDateFilter = startDateFilter,
            endDateFilter = endDateFilter,
            selectedFilter = selectedFilter,
            selectedGroupFilter = selectedGroupFilter,
            dateFormat = dateFormat,
            totalProductCount = totalRegisteredCount,
            onOpenDateRange = { isDateRangeModalOpen = true },
            onClearDateRange = onClearDateRange,
            onOpenQrFixMode = onOpenQrFixMode,
            onFilterSelect = onFilterSelect,
            onGroupFilterSelect = onGroupFilterSelect
        )

        // Active Date Range corporate banner if set
        if (hasDateFilter) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Slate200),
                shadowElevation = 1.dp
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
                            .background(TurquoiseDark)
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(TurquoiseLight),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DateRange,
                                    contentDescription = null,
                                    tint = TurquoiseDark,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                val sStr = startDateFilter?.let { dateFormat.format(Date(it)) } ?: "Başlangıç"
                                val eStr = endDateFilter?.let { dateFormat.format(Date(it)) } ?: "Bitiş"
                                Text(
                                    text = "SKT Tarih Aralığı Aktif",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Slate900,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$sStr – $eStr • ${products.size} kayıt",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Slate700,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true, color = ExpiredRedDark)
                                ) { onClearDateRange() }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Temizle",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = ExpiredRedDark
                            )
                        }
                    }
                }
            }
        }

        // Compact corporate list summary strip
        if (products.isNotEmpty()) {
            val (totalStock, expiredCount, criticalCount) = listSummary
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${products.size} Kayıt",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Slate900
                    )
                    Text(
                        text = "•",
                        fontSize = 11.sp,
                        color = Slate700.copy(alpha = 0.5f)
                    )
                    Text(
                        text = "$totalStock Adet",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Slate700
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (expiredCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ExpiredRedContainer
                        ) {
                            Text(
                                text = "$expiredCount Geçen",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = ExpiredRedDark,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (criticalCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = CriticalOrangeContainer
                        ) {
                            Text(
                                text = "$criticalCount Kritik",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = CriticalOrangeDark,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // Products list or empty state
        if (products.isEmpty()) {
            ProductsEmptyState(
                hasDateFilter = hasDateFilter,
                onClearDateRange = onClearDateRange,
                onAddProductClick = onAddProductClick
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                ProductsGroupedList(
                    products = products,
                    selectedFilter = selectedFilter,
                    stockLogs = stockLogs,
                    onProductClick = onProductClick,
                    onDeleteProduct = onDeleteProduct,
                    onQuickAddSkt = onQuickAddSkt,
                    todayMidnight = todayMidnight,
                    listState = listState
                )

                FloatingActionButton(
                    onClick = { isWhatsAppShareModalOpen = true },
                    containerColor = Color(0xFF15803D),
                    contentColor = Color.White,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp, pressedElevation = 6.dp),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 16.dp, end = 16.dp)
                        .defaultMinSize(minWidth = 54.dp, minHeight = 54.dp)
                        .size(54.dp)
                        .testTag("whatsapp_share_list_image_button")
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_whatsapp),
                        contentDescription = "WhatsApp Görsel Paylaş",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        if (isWhatsAppShareModalOpen) {
            WhatsAppShareModal(
                allProducts = if (allProducts.isNotEmpty()) allProducts else products,
                onDismiss = { isWhatsAppShareModalOpen = false }
            )
        }
    }
}
