package com.example.ui.screens.products

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Product
import com.example.ui.ProductFilter
import com.example.ui.components.GroupedProductListItemCard
import com.example.ui.components.ProductListItemCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ExpiredRed
import com.example.ui.theme.ExpiredRedContainer
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.ui.theme.SoonYellowContainer
import com.example.ui.theme.SoonYellowDark

@Composable
fun ProductsGroupedList(
    products: List<Product>,
    selectedFilter: ProductFilter,
    onProductClick: (Product) -> Unit,
    onDeleteProduct: (Product) -> Unit,
    onQuickAddSkt: (Product) -> Unit = {},
    stockLogs: List<com.example.data.StockLog> = emptyList(),
    todayMidnight: Long = com.example.util.getTodayMidnight(),
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState()
) {
    val sktEntryDateIndex = remember(stockLogs) {
        com.example.util.SktEntryDateResolver.buildIndex(stockLogs)
    }
    val groupedProducts = remember(products) {
        val trLocale = java.util.Locale.forLanguageTag("tr-TR")
        products.groupBy {
            if (it.barkod.isNotBlank()) it.barkod.trim().lowercase(trLocale) else it.urunAdi.trim().lowercase(trLocale)
        }.values.toList()
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (selectedFilter == ProductFilter.IMPORTANT) {
            item {
                CorporateFilterBanner(
                    title = "ÖNEMLİ ÜRÜNLER",
                    subtitle = "Yıldızla işaretlenmiş, öncelikli takip edilen ürünler listeleniyor.",
                    accentColor = AmberWarning,
                    iconBgColor = SoonYellowContainer,
                    iconTint = SoonYellowDark,
                    icon = Icons.Outlined.Star
                )
            }
        } else if (selectedFilter == ProductFilter.URGENT_0_TO_7) {
            item {
                CorporateFilterBanner(
                    title = "ACİL MÜDAHALE (SON 7 GÜN)",
                    subtitle = "SKT'sine 0 ile 7 gün kalan acil müdahale, indirim ve sarı etiket gerektiren ürünler.",
                    accentColor = ExpiredRed,
                    iconBgColor = ExpiredRedContainer,
                    iconTint = ExpiredRedDark,
                    icon = Icons.Outlined.Schedule
                )
            }
        }

        items(
            items = groupedProducts,
            key = { group ->
                val first = group.firstOrNull()
                if (first != null && first.barkod.isNotBlank()) "group_${first.barkod}"
                else "group_${first?.id ?: System.identityHashCode(group)}"
            }
        ) { group: List<Product> ->
            if (group.size == 1) {
                val product = group.first()
                ProductListItemCard(
                    product = product,
                    todayMidnight = todayMidnight,
                    sktEntryDateIndex = sktEntryDateIndex,
                    onClick = { onProductClick(product) },
                    onQuickAddSkt = { onQuickAddSkt(product) },
                    onDelete = { onDeleteProduct(product) }
                )
            } else {
                GroupedProductListItemCard(
                    productList = group,
                    todayMidnight = todayMidnight,
                    sktEntryDateIndex = sktEntryDateIndex,
                    onClick = { product -> onProductClick(product) },
                    onQuickAddSkt = { product -> onQuickAddSkt(product) },
                    onDeleteProduct = { product -> onDeleteProduct(product) }
                )
            }
        }
    }
}

@Composable
private fun CorporateFilterBanner(
    title: String,
    subtitle: String,
    accentColor: Color,
    iconBgColor: Color,
    iconTint: Color,
    icon: ImageVector
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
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
                    .background(accentColor)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(iconBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.5.sp,
                        letterSpacing = 0.4.sp,
                        color = Slate900
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.5.sp,
                        color = Slate700,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}
