package com.example.ui.components.detail

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Product
import com.example.data.StockLog
import com.example.ui.theme.CriticalOrange
import com.example.ui.theme.CriticalOrangeBorder
import com.example.ui.theme.CriticalOrangeContainer
import com.example.ui.theme.CriticalOrangeDark
import com.example.ui.theme.ExpiredRed
import com.example.ui.theme.ExpiredRedBorder
import com.example.ui.theme.ExpiredRedContainer
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.NormalGreen
import com.example.ui.theme.NormalGreenBorder
import com.example.ui.theme.NormalGreenContainer
import com.example.ui.theme.NormalGreenDark
import com.example.ui.theme.Slate500
import com.example.ui.theme.SoonYellowBorder
import com.example.ui.theme.SoonYellowContainer
import com.example.ui.theme.SoonYellowDark
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.theme.WarningBlueBorder
import com.example.ui.theme.WarningBlueContainer
import com.example.ui.theme.WarningBlueDark


enum class SktRiskFilter {
    ALL,
    EXPIRED_NEAR,
    CRITICAL,
    SAFE
}

/**
 * TAB 1: SKT BATCHES & STOCK LIST WITH INTERACTIVE RISK MATRIX
 */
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

    val allValidSktProducts = remember(matchingProducts) {
        matchingProducts.filter { !it.isDeleted && it.sktTarihi > 0L && it.stokAdedi > 0 }.sortedBy { it.sktTarihi }
    }

    // Geçmiş StockLog'lara dayalı Akıllı Fire / Satış Öngörüsü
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
        // 1. TIKLANABİLİR SKT RİSK ÖZETİ MATRİSİ (3 Kart)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // RED: EXPIRED / TODAY (<= 0 GÜN)
            ClickableRiskCard(
                modifier = Modifier.weight(1f),
                title = "Süresi Geçen",
                count = expiredOrNearCount,
                accentColor = ExpiredRed,
                containerColor = ExpiredRedContainer,
                borderColor = ExpiredRedBorder,
                isSelected = selectedRiskFilter == SktRiskFilter.EXPIRED_NEAR,
                onClick = {
                    selectedRiskFilter = if (selectedRiskFilter == SktRiskFilter.EXPIRED_NEAR) SktRiskFilter.ALL else SktRiskFilter.EXPIRED_NEAR
                }
            )

            // ORANGE: CRITICAL (1-7 GÜN)
            ClickableRiskCard(
                modifier = Modifier.weight(1f),
                title = "1-7 Gün",
                count = criticalCount,
                accentColor = CriticalOrange,
                containerColor = CriticalOrangeContainer,
                borderColor = CriticalOrangeBorder,
                isSelected = selectedRiskFilter == SktRiskFilter.CRITICAL,
                onClick = {
                    selectedRiskFilter = if (selectedRiskFilter == SktRiskFilter.CRITICAL) SktRiskFilter.ALL else SktRiskFilter.CRITICAL
                }
            )

            // GREEN: SAFE (8+ GÜN)
            ClickableRiskCard(
                modifier = Modifier.weight(1f),
                title = "8+ Gün",
                count = safeCount,
                accentColor = NormalGreen,
                containerColor = NormalGreenContainer,
                borderColor = NormalGreenBorder,
                isSelected = selectedRiskFilter == SktRiskFilter.SAFE,
                onClick = {
                    selectedRiskFilter = if (selectedRiskFilter == SktRiskFilter.SAFE) SktRiskFilter.ALL else SktRiskFilter.SAFE
                }
            )
        }

        // 1.5. GEÇMİŞ VERİYE DAYALI AKILLI FİRE TAHMİNİ (TIP CARD)
        if (hasPastData) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_detail_fire_prediction_tip"),
                shape = RoundedCornerShape(12.dp),
                color = if (firePercent >= 40) Color(0xFFFEF2F2) else Color(0xFFFFFBEB),
                border = BorderStroke(1.dp, if (firePercent >= 40) Color(0xFFFECACA) else Color(0xFFFDE68A))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = "💡", fontSize = 20.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Geçmiş Veri & Fire Öngörüsü",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (firePercent >= 40) ExpiredRedDark else Color(0xFFB45309)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Bu ürünün önceki partilerinde %$firePercent fire verildi. Yeni girilen ${if (totalActiveStock > 0) "$totalActiveStock adedin" else "ürünlerin"} yaklaşık ${if (estimatedFire > 0) "$estimatedFire adedi" else "bir kısmı"} fire riski taşıyor.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (firePercent >= 40) Color(0xFF991B1B) else Color(0xFF92400E),
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        // 2. YENİ SKT EKLE BUTONU
        Button(
            onClick = onAddNewSktClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("detail_add_new_skt_button"),
            colors = ButtonDefaults.buttonColors(containerColor = TurquoiseDark),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "SKT Ekle",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "SKT Ekle",
                fontWeight = FontWeight.Bold,
                color = Color.White,
                fontSize = 14.5.sp
            )
        }

        // 3. LİSTE BAŞLIĞI & AKTİF FİLTRE ROZETİ
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Partiler",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (selectedRiskFilter != SktRiskFilter.ALL) {
                    Spacer(modifier = Modifier.width(6.dp))
                    val clearFilterShape = RoundedCornerShape(6.dp)
                    Box(
                        modifier = Modifier
                            .clip(clearFilterShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)), clearFilterShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true)
                            ) { selectedRiskFilter = SktRiskFilter.ALL }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (selectedRiskFilter) {
                                    SktRiskFilter.EXPIRED_NEAR -> "Süresi Geçen Filtreli"
                                    SktRiskFilter.CRITICAL -> "1-7 Gün Filtreli"
                                    SktRiskFilter.SAFE -> "8+ Gün Filtreli"
                                    else -> ""
                                },
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Filtreyi Temizle",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = "${displayedSktProducts.size} / ${allValidSktProducts.size} Parti",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TurquoiseDark
            )
        }

        if (displayedSktProducts.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("📅", fontSize = 28.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (selectedRiskFilter != SktRiskFilter.ALL) {
                            "Bu filtreye uygun SKT partisi bulunmuyor."
                        } else {
                            "Henüz SKT girilmemiş."
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (selectedRiskFilter != SktRiskFilter.ALL) {
                            "Tüm partileri listelemek için filtreyi kaldırın."
                        } else {
                            "Yeni SKT eklemek için butona dokunun."
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Slate500,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                displayedSktProducts.forEach { item ->
                    val daysRemaining = item.getRemainingDays(todayMidnight)
                    val dateStr = com.example.util.SafeDateFormatter.shortDate(item.sktTarihi)

                    val (badgeText, badgeBg, badgeTextColor) = when {
                        daysRemaining < 0 -> Triple("${kotlin.math.abs(daysRemaining)} gün geçti", ExpiredRedContainer, ExpiredRedDark)
                        daysRemaining == 0L -> Triple("Son gün", ExpiredRedContainer, ExpiredRedDark)
                        daysRemaining == 1L -> Triple("Yarın", CriticalOrangeContainer, CriticalOrangeDark)
                        daysRemaining in 2..7 -> Triple("$daysRemaining gün kaldı", CriticalOrangeContainer, CriticalOrangeDark)
                        daysRemaining in 8..15 -> Triple("$daysRemaining gün kaldı", SoonYellowContainer, SoonYellowDark)
                        daysRemaining in 16..30 -> Triple("$daysRemaining gün kaldı", WarningBlueContainer, WarningBlueDark)
                        else -> Triple("$daysRemaining gün kaldı", NormalGreenContainer, NormalGreenDark)
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF8FAFC),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true, color = TurquoiseDark)
                            ) { onBatchClick(item) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = TurquoisePrimary.copy(alpha = 0.12f),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarToday,
                                            contentDescription = null,
                                            tint = TurquoiseDark,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = dateStr,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = badgeBg
                                        ) {
                                            Text(
                                                text = badgeText,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = badgeTextColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Miktar: ${item.stokAdedi} adet",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TurquoiseDark
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onEditSktItem(item) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "SKT Düzenle",
                                        tint = Slate500,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteSkt(item) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "SKT Sil",
                                        tint = Slate500,
                                        modifier = Modifier.size(18.dp)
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

@Composable
private fun ClickableRiskCard(
    modifier: Modifier = Modifier,
    title: String,
    count: Int,
    accentColor: Color,
    containerColor: Color,
    borderColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val cardShape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .clip(cardShape)
            .background(if (isSelected) containerColor else containerColor.copy(alpha = 0.55f))
            .then(
                if (isSelected) Modifier.border(BorderStroke(1.5.dp, accentColor), cardShape)
                else Modifier
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = accentColor)
            ) { onClick() }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                fontSize = 9.5.sp,
                fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                color = accentColor,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$count Adet",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Black,
                color = accentColor,
                textAlign = TextAlign.Center
            )
        }
    }
}
