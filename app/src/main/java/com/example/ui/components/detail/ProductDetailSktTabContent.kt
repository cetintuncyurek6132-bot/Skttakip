package com.example.ui.components.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.data.Product
import com.example.data.StockLog
import com.example.ui.theme.CriticalOrange
import com.example.ui.theme.CriticalOrangeContainer
import com.example.ui.theme.CriticalOrangeDark
import com.example.ui.theme.ExpiredRed
import com.example.ui.theme.ExpiredRedContainer
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.NormalGreen
import com.example.ui.theme.NormalGreenContainer
import com.example.ui.theme.NormalGreenDark
import com.example.ui.theme.SoonYellowContainer
import com.example.ui.theme.SoonYellowDark
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.theme.WarningBlueContainer
import com.example.ui.theme.WarningBlueDark
import com.example.util.SafeDateFormatter

enum class SktRiskFilter {
    ALL,
    EXPIRED_NEAR,
    CRITICAL,
    SAFE
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductDetailSktTabContent(
    product: Product,
    matchingProducts: List<Product>,
    stockLogs: List<StockLog> = emptyList(),
    onAddNewSktClick: () -> Unit,
    onEditSktItem: (Product) -> Unit,
    onDeleteSkt: (Product) -> Unit,
    onBatchClick: (Product) -> Unit = {}
) {
    val sktEntryDateIndex = remember(stockLogs) {
        com.example.util.SktEntryDateResolver.buildIndex(stockLogs)
    }
    val allValidSktProducts = remember(matchingProducts) {
        matchingProducts.filter { !it.isDeleted && it.sktTarihi > 0L && it.stokAdedi > 0 }.sortedBy { it.sktTarihi }
    }

    val prodLogs = remember(product.barkod, stockLogs) {
        val cleanBarcode = product.barkod.trim()
        if (cleanBarcode.isNotBlank()) {
            stockLogs.filter { it.barcode.equals(cleanBarcode, ignoreCase = true) }
        } else emptyList()
    }
    val pastSold = remember(prodLogs) { prodLogs.filter { it.actionType == "SATIS" }.sumOf { it.quantity } }
    val pastFire = remember(prodLogs) { prodLogs.filter { it.actionType == "FIRE" }.sumOf { it.quantity } }
    val totalHistorical = pastSold + pastFire
    val hasPastData = totalHistorical > 0 && pastFire > 0
    val firePercent = if (hasPastData) Math.round((pastFire.toDouble() / totalHistorical.toDouble()) * 100).toInt() else 0
    val totalActiveStock = remember(allValidSktProducts) { allValidSktProducts.sumOf { it.stokAdedi } }
    val estimatedFire = if (hasPastData) Math.round(totalActiveStock * (pastFire.toDouble() / totalHistorical.toDouble())).toInt() else 0

    var selectedRiskFilter by remember { mutableStateOf(SktRiskFilter.ALL) }
    val todayMidnight by com.example.util.rememberTodayMidnight()

    val expiredOrNearCount = remember(allValidSktProducts, todayMidnight) {
        allValidSktProducts.filter { it.getRemainingDays(todayMidnight) <= 0 }.sumOf { maxOf(0, it.stokAdedi) }
    }
    val criticalCount = remember(allValidSktProducts, todayMidnight) {
        allValidSktProducts.filter { it.getRemainingDays(todayMidnight) in 1..7 }.sumOf { maxOf(0, it.stokAdedi) }
    }
    val safeCount = remember(allValidSktProducts, todayMidnight) {
        allValidSktProducts.filter { it.getRemainingDays(todayMidnight) >= 8 }.sumOf { maxOf(0, it.stokAdedi) }
    }

    val displayedSktProducts = remember(allValidSktProducts, selectedRiskFilter, todayMidnight) {
        when (selectedRiskFilter) {
            SktRiskFilter.ALL -> allValidSktProducts
            SktRiskFilter.EXPIRED_NEAR -> allValidSktProducts.filter { it.getRemainingDays(todayMidnight) <= 0 }
            SktRiskFilter.CRITICAL -> allValidSktProducts.filter { it.getRemainingDays(todayMidnight) in 1..7 }
            SktRiskFilter.SAFE -> allValidSktProducts.filter { it.getRemainingDays(todayMidnight) >= 8 }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Corporate Risk Filter KPI Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ClickableRiskCard(
                modifier = Modifier.weight(1f),
                title = "Süresi Geçen",
                count = expiredOrNearCount,
                accentColor = ExpiredRed,
                containerColor = ExpiredRedContainer,
                isSelected = selectedRiskFilter == SktRiskFilter.EXPIRED_NEAR,
                onClick = {
                    selectedRiskFilter = if (selectedRiskFilter == SktRiskFilter.EXPIRED_NEAR) SktRiskFilter.ALL else SktRiskFilter.EXPIRED_NEAR
                }
            )
            ClickableRiskCard(
                modifier = Modifier.weight(1f),
                title = "1-7 Gün",
                count = criticalCount,
                accentColor = CriticalOrange,
                containerColor = CriticalOrangeContainer,
                isSelected = selectedRiskFilter == SktRiskFilter.CRITICAL,
                onClick = {
                    selectedRiskFilter = if (selectedRiskFilter == SktRiskFilter.CRITICAL) SktRiskFilter.ALL else SktRiskFilter.CRITICAL
                }
            )
            ClickableRiskCard(
                modifier = Modifier.weight(1f),
                title = "8+ Gün",
                count = safeCount,
                accentColor = NormalGreen,
                containerColor = NormalGreenContainer,
                isSelected = selectedRiskFilter == SktRiskFilter.SAFE,
                onClick = {
                    selectedRiskFilter = if (selectedRiskFilter == SktRiskFilter.SAFE) SktRiskFilter.ALL else SktRiskFilter.SAFE
                }
            )
        }

        // 2. Historical Waste Prediction Tip Card
        if (hasPastData) {
            val accent = if (firePercent >= 40) ExpiredRedDark else Color(0xFFD97706)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_detail_fire_prediction_tip"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .fillMaxHeight()
                            .background(accent)
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = accent.copy(alpha = 0.14f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Lightbulb,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Geçmiş Veri & Fire Öngörüsü",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = accent
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Önceki partilerde %$firePercent fire verildi. Mevcut ${if (totalActiveStock > 0) "$totalActiveStock adedin" else "ürünlerin"} yaklaşık ${if (estimatedFire > 0) "$estimatedFire adedi" else "bir kısmı"} fire riski taşıyor.",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }

        // 3. Add New SKT Button
        Button(
            onClick = onAddNewSktClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("detail_add_new_skt_button"),
            colors = ButtonDefaults.buttonColors(containerColor = TurquoiseDark),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "SKT Ekle",
                tint = Color.White,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Yeni SKT Ekle",
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                fontSize = 14.sp
            )
        }

        // 4. List Header & Active Filter Chip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Partiler",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (selectedRiskFilter != SktRiskFilter.ALL) {
                    Surface(
                        onClick = { selectedRiskFilter = SktRiskFilter.ALL },
                        shape = RoundedCornerShape(7.dp),
                        color = TurquoisePrimary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, TurquoiseDark.copy(alpha = 0.35f)),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = when (selectedRiskFilter) {
                                    SktRiskFilter.EXPIRED_NEAR -> "Süresi Geçen"
                                    SktRiskFilter.CRITICAL -> "1-7 Gün"
                                    SktRiskFilter.SAFE -> "8+ Gün"
                                    else -> ""
                                },
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TurquoiseDark
                            )
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Filtreyi Temizle",
                                tint = TurquoiseDark,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = "${displayedSktProducts.size} / ${allValidSktProducts.size} Parti",
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TurquoiseDark
            )
        }

        // 5. Empty State or Batch Cards
        if (displayedSktProducts.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(TurquoiseDark.copy(alpha = 0.6f))
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = TurquoisePrimary.copy(alpha = 0.14f),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = null,
                                    tint = TurquoiseDark,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (selectedRiskFilter != SktRiskFilter.ALL) {
                                "Bu filtreye uygun SKT partisi bulunmuyor."
                            } else {
                                "Henüz SKT girilmemiş."
                            },
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (selectedRiskFilter != SktRiskFilter.ALL) {
                                "Tüm partileri listelemek için filtreyi kaldırın."
                            } else {
                                "Yeni SKT eklemek için yukarıdaki butona dokunun."
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                displayedSktProducts.forEach { item ->
                    val daysRemaining = item.getRemainingDays(todayMidnight)
                    val dateStr = SafeDateFormatter.shortDate(item.sktTarihi)

                    val (badgeText, badgeBg, badgeTextColor) = when {
                        daysRemaining < 0 -> Triple("${kotlin.math.abs(daysRemaining)} gün geçti", ExpiredRedContainer, ExpiredRedDark)
                        daysRemaining == 0L -> Triple("Son gün", ExpiredRedContainer, ExpiredRedDark)
                        daysRemaining == 1L -> Triple("Yarın", CriticalOrangeContainer, CriticalOrangeDark)
                        daysRemaining in 2..7 -> Triple("$daysRemaining gün kaldı", CriticalOrangeContainer, CriticalOrangeDark)
                        daysRemaining in 8..15 -> Triple("$daysRemaining gün kaldı", SoonYellowContainer, SoonYellowDark)
                        daysRemaining in 16..30 -> Triple("$daysRemaining gün kaldı", WarningBlueContainer, WarningBlueDark)
                        else -> Triple("$daysRemaining gün kaldı", NormalGreenContainer, NormalGreenDark)
                    }

                    val accentBarColor = when {
                        daysRemaining <= 0L -> ExpiredRed
                        daysRemaining in 1..7 -> CriticalOrange
                        daysRemaining in 8..15 -> SoonYellowDark
                        daysRemaining in 16..30 -> WarningBlueDark
                        else -> NormalGreen
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true, color = TurquoiseDark)
                            ) { onBatchClick(item) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.5.dp)
                                    .fillMaxHeight()
                                    .background(accentBarColor)
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = badgeBg,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.CalendarToday,
                                                contentDescription = null,
                                                tint = badgeTextColor,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = dateStr,
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = badgeBg
                                            ) {
                                                Text(
                                                    text = badgeText,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = badgeTextColor,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Miktar: ${item.stokAdedi} adet",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TurquoiseDark
                                        )
                                        val resolvedEntryTs = remember(item.id, item.barkod, item.urunAdi, item.sktTarihi, item.sonKontrolTarihi, sktEntryDateIndex) {
                                            com.example.util.SktEntryDateResolver.resolveEntryTimestamp(item, sktEntryDateIndex)
                                        }
                                        val entryDateLabel = if (resolvedEntryTs > 0L) {
                                            SafeDateFormatter.shortDate(resolvedEntryTs)
                                        } else null
                                        val updatedDateLabel = if (item.sonKontrolTarihi > 0L) {
                                            SafeDateFormatter.shortDate(item.sonKontrolTarihi)
                                        } else null
                                        val metaDateText = when {
                                            entryDateLabel != null && updatedDateLabel != null && updatedDateLabel != entryDateLabel ->
                                                "Eklendi: $entryDateLabel • Güncellendi: $updatedDateLabel"
                                            entryDateLabel != null ->
                                                "Eklendi: $entryDateLabel"
                                            updatedDateLabel != null ->
                                                "Güncellendi: $updatedDateLabel"
                                            else -> null
                                        }
                                        if (metaDateText != null) {
                                            Text(
                                                text = metaDateText,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.testTag("skt_batch_entry_date_${item.id}")
                                            )
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onEditSktItem(item) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "SKT Düzenle",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    IconButton(onClick = { onDeleteSkt(item) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "SKT Sil",
                                            tint = ExpiredRed,
                                            modifier = Modifier.size(19.dp)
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

@Composable
private fun ClickableRiskCard(
    modifier: Modifier = Modifier,
    title: String,
    count: Int,
    accentColor: Color,
    containerColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(62.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) containerColor else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) accentColor else MaterialTheme.colorScheme.outlineVariant
        )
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
                    .weight(1f)
                    .padding(horizontal = 6.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "$count Ad.",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
