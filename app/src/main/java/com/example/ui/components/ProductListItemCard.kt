package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.data.ExpiryStatus
import com.example.data.Product
import com.example.data.getDisplayName
import com.example.util.TurkishFormat
import com.example.ui.theme.CriticalOrange
import com.example.ui.theme.CriticalOrangeContainer
import com.example.ui.theme.CriticalOrangeDark
import com.example.ui.theme.ExpiredRed
import com.example.ui.theme.ExpiredRedContainer
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.NormalGreen
import com.example.ui.theme.NormalGreenContainer
import com.example.ui.theme.NormalGreenDark
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.ui.theme.SoonYellowContainer
import com.example.ui.theme.SoonYellowDark
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.WarningBlue
import com.example.ui.theme.WarningBlueContainer
import com.example.ui.theme.WarningBlueDark

private data class StatusVisualStyle(
    val accentColor: Color,
    val badgeBg: Color,
    val badgeText: Color
)

private data class BatchChipStyle(
    val chipBg: Color,
    val chipBorder: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val badgeLabel: String
)

private fun resolveStatusVisual(hasSkt: Boolean, daysLeft: Long): StatusVisualStyle {
    return if (!hasSkt) {
        StatusVisualStyle(
            accentColor = Slate400,
            badgeBg = Slate100,
            badgeText = Slate700
        )
    } else when {
        daysLeft < 0 -> StatusVisualStyle(
            accentColor = ExpiredRedDark,
            badgeBg = ExpiredRedContainer,
            badgeText = ExpiredRedDark
        )
        daysLeft == 0L -> StatusVisualStyle(
            accentColor = ExpiredRed,
            badgeBg = ExpiredRedContainer,
            badgeText = ExpiredRedDark
        )
        daysLeft in 1..7 -> StatusVisualStyle(
            accentColor = CriticalOrange,
            badgeBg = CriticalOrangeContainer,
            badgeText = CriticalOrangeDark
        )
        daysLeft in 8..15 -> StatusVisualStyle(
            accentColor = SoonYellowDark,
            badgeBg = SoonYellowContainer,
            badgeText = SoonYellowDark
        )
        daysLeft in 16..30 -> StatusVisualStyle(
            accentColor = WarningBlue,
            badgeBg = WarningBlueContainer,
            badgeText = WarningBlueDark
        )
        else -> StatusVisualStyle(
            accentColor = NormalGreen,
            badgeBg = NormalGreenContainer,
            badgeText = NormalGreenDark
        )
    }
}

@Composable
private fun CountdownBadge(
    hasSkt: Boolean,
    daysLeft: Long,
    partyCount: Int = 0,
    style: StatusVisualStyle
) {
    Box(
        modifier = Modifier
            .size(width = 56.dp, height = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(style.badgeBg),
        contentAlignment = Alignment.Center
    ) {
        if (partyCount >= 2) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = partyCount.toString(),
                    color = style.badgeText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "PARTİ",
                    color = style.badgeText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 9.sp,
                    letterSpacing = 0.4.sp,
                    maxLines = 1
                )
            }
        } else if (!hasSkt) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "SKT",
                    color = style.badgeText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    lineHeight = 12.sp
                )
                Text(
                    text = "YOK",
                    color = style.badgeText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    lineHeight = 11.sp
                )
            }
        } else when {
            daysLeft < 0 -> {
                val absDays = kotlin.math.abs(daysLeft)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (absDays > 99) "99+" else absDays.toString(),
                        color = style.badgeText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        lineHeight = 18.sp
                    )
                    Text(
                        text = "GEÇTİ",
                        color = style.badgeText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 8.5.sp,
                        letterSpacing = 0.3.sp,
                        maxLines = 1
                    )
                }
            }
            daysLeft == 0L -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "BUGÜN",
                        color = style.badgeText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.5.sp,
                        lineHeight = 12.sp
                    )
                    Text(
                        text = "SON",
                        color = style.badgeText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.4.sp
                    )
                }
            }
            daysLeft == 1L -> {
                Text(
                    text = "YARIN",
                    color = style.badgeText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.5.sp,
                    textAlign = TextAlign.Center
                )
            }
            else -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (daysLeft > 999) "999+" else daysLeft.toString(),
                        color = style.badgeText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (daysLeft > 99) 15.sp else 18.sp,
                        lineHeight = 18.sp
                    )
                    Text(
                        text = "GÜN",
                        color = style.badgeText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.sp,
                        letterSpacing = 0.4.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun ProductListItemCard(
    product: Product,
    onClick: () -> Unit,
    onQuickAddSkt: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    todayMidnight: Long = com.example.util.getTodayMidnight(),
    sktEntryDateIndex: com.example.util.SktEntryDateIndex = com.example.util.SktEntryDateIndex.EMPTY
) {
    val hasSkt = product.sktTarihi > 0L && product.stokAdedi > 0
    val daysLeft = remember(product.sktTarihi, product.stokAdedi, todayMidnight) {
        if (hasSkt) product.getRemainingDays(todayMidnight) else 9999L
    }
    val visual = remember(hasSkt, daysLeft) { resolveStatusVisual(hasSkt, daysLeft) }

    val sktSummaryText = remember(product.sktTarihi, hasSkt) {
        if (hasSkt) {
            "SKT: ${com.example.util.SafeDateFormatter.shortDate(product.sktTarihi)}"
        } else "SKT: Girilmedi"
    }

    val cardShape = RoundedCornerShape(14.dp)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true)
            ) { onClick() }
            .testTag("product_item_card"),
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, Slate200)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Sol Kurumsal Durum Şeridi
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .fillMaxHeight()
                    .background(visual.accentColor)
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                CountdownBadge(
                    hasSkt = hasSkt,
                    daysLeft = daysLeft,
                    style = visual
                )

                // Orta: Ürün Adı, Kod ve SKT
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val displayNameUpper = remember(product.urunAdi, product.urunKodu, product.kategori, product.barkod) {
                        product.getDisplayName().uppercase(TurkishFormat.LOCALE)
                    }
                    Text(
                        text = displayNameUpper,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp,
                        maxLines = 2,
                        lineHeight = 17.sp,
                        overflow = TextOverflow.Ellipsis,
                        color = Slate900
                    )

                    val displayCode = if (product.urunKodu.isNotBlank()) product.urunKodu else product.barkod
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (displayCode.isNotBlank()) {
                            Text(
                                text = displayCode,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Slate700,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "•",
                                fontSize = 10.sp,
                                color = Slate400
                            )
                        }
                        Text(
                            text = sktSummaryText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = visual.badgeText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (hasSkt) {
                        val addedTs = remember(product.id, product.barkod, product.urunAdi, product.sktTarihi, product.sonKontrolTarihi, sktEntryDateIndex) {
                            com.example.util.SktEntryDateResolver.resolveEntryTimestamp(product, sktEntryDateIndex)
                        }
                        if (addedTs > 0L) {
                            Text(
                                text = "Eklendi: ${com.example.util.SafeDateFormatter.shortDate(addedTs)}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Slate700.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Sağ: Fiyat ve Adet Rozeti
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val formattedPrice = remember(product.fiyat) { product.getFormattedPrice() }
                    formattedPrice?.let { price ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = WarningBlueContainer
                        ) {
                            Text(
                                text = price,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = WarningBlueDark,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Slate100,
                        border = BorderStroke(1.dp, Slate200)
                    ) {
                        Text(
                            text = "${product.stokAdedi} Ad.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Slate900,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GroupedProductListItemCard(
    productList: List<Product>,
    onClick: (Product) -> Unit,
    onQuickAddSkt: ((Product) -> Unit)? = null,
    onDeleteProduct: ((Product) -> Unit)? = null,
    todayMidnight: Long = com.example.util.getTodayMidnight(),
    sktEntryDateIndex: com.example.util.SktEntryDateIndex = com.example.util.SktEntryDateIndex.EMPTY
) {
    if (productList.isEmpty()) return
    val activeProducts = remember(productList) {
        productList.filter { !it.isDeleted }
    }
    if (activeProducts.isEmpty()) return
    val mainProduct = activeProducts.first()
    val validBatches = remember(activeProducts) {
        activeProducts.filter { it.sktTarihi > 0L && it.stokAdedi > 0 }
    }
    val sortedList = remember(activeProducts, validBatches) {
        if (validBatches.isNotEmpty()) {
            validBatches.sortedBy { it.sktTarihi }
        } else {
            activeProducts.sortedBy { if (it.sktTarihi > 0L) it.sktTarihi else Long.MAX_VALUE }
        }
    }
    val nearestWithSkt = sortedList.firstOrNull { it.sktTarihi > 0L && it.stokAdedi > 0 }
        ?: sortedList.firstOrNull { it.sktTarihi > 0L }
        ?: sortedList.first()
    val hasSkt = nearestWithSkt.sktTarihi > 0L && nearestWithSkt.stokAdedi > 0 && validBatches.isNotEmpty()
    val daysLeft = remember(nearestWithSkt.sktTarihi, nearestWithSkt.stokAdedi, todayMidnight) {
        if (hasSkt) nearestWithSkt.getRemainingDays(todayMidnight) else 9999L
    }
    val activeBatches = remember(activeProducts) { activeProducts.filter { it.stokAdedi > 0 } }
    val totalStock = remember(activeBatches) { activeBatches.sumOf { it.stokAdedi } }
    val partyCount = remember(validBatches, activeBatches, activeProducts) {
        if (validBatches.isNotEmpty()) validBatches.size else if (activeBatches.isNotEmpty()) activeBatches.size else activeProducts.size
    }

    val visual = remember(hasSkt, daysLeft) { resolveStatusVisual(hasSkt, daysLeft) }

    val cardShape = RoundedCornerShape(14.dp)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true)
            ) { onClick(nearestWithSkt) }
            .testTag("grouped_product_item_card"),
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, Slate200)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Sol Kurumsal Durum Şeridi
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .fillMaxHeight()
                    .background(visual.accentColor)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 11.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Üst Satır: Parti Rozeti + İsim/Kod + Fiyat/Toplam Adet
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    CountdownBadge(
                        hasSkt = hasSkt,
                        daysLeft = daysLeft,
                        partyCount = partyCount,
                        style = visual
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val mainDisplayNameUpper = remember(mainProduct.urunAdi, mainProduct.urunKodu, mainProduct.kategori, mainProduct.barkod) {
                            mainProduct.getDisplayName().uppercase(TurkishFormat.LOCALE)
                        }
                        Text(
                            text = mainDisplayNameUpper,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp,
                            maxLines = 2,
                            lineHeight = 17.sp,
                            overflow = TextOverflow.Ellipsis,
                            color = Slate900
                        )

                        val groupCode = if (mainProduct.urunKodu.isNotBlank()) mainProduct.urunKodu else mainProduct.barkod
                        val latestAddedTs = remember(validBatches, activeProducts, sktEntryDateIndex) {
                            val source = if (validBatches.isNotEmpty()) validBatches else activeProducts
                            source.maxOfOrNull {
                                com.example.util.SktEntryDateResolver.resolveEntryTimestamp(it, sktEntryDateIndex)
                            } ?: 0L
                        }
                        if (groupCode.isNotBlank() || (hasSkt && latestAddedTs > 0L)) {
                            val subText = buildString {
                                if (groupCode.isNotBlank()) append("Kod: $groupCode")
                                if (hasSkt && latestAddedTs > 0L) {
                                    if (isNotEmpty()) append(" • ")
                                    append("Eklendi: ${com.example.util.SafeDateFormatter.shortDate(latestAddedTs)}")
                                }
                            }
                            Text(
                                text = subText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Slate700,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val mainFormattedPrice = remember(mainProduct.fiyat) { mainProduct.getFormattedPrice() }
                        mainFormattedPrice?.let { price ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = WarningBlueContainer
                            ) {
                                Text(
                                    text = price,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WarningBlueDark,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = TurquoiseLight
                        ) {
                            Text(
                                text = "Σ $totalStock Ad.",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TurquoiseDark,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Alt Satır: Kaydırmalı Kurumsal Parti Çipleri
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    sortedList.forEach { item ->
                        val itemHasSkt = item.sktTarihi > 0L
                        val itemDaysLeft = if (itemHasSkt) item.getRemainingDays(todayMidnight) else 9999L
                        val itemStatus = when {
                            !itemHasSkt -> ExpiryStatus.NORMAL
                            itemDaysLeft <= 0L -> ExpiryStatus.EXPIRED
                            itemDaysLeft <= 7L -> ExpiryStatus.CRITICAL
                            itemDaysLeft <= 15L -> ExpiryStatus.SOON
                            itemDaysLeft <= 30L -> ExpiryStatus.WARNING
                            else -> ExpiryStatus.NORMAL
                        }

                        val style = when {
                            !itemHasSkt -> BatchChipStyle(
                                chipBg = Slate50,
                                chipBorder = Slate200,
                                badgeBg = Slate400,
                                badgeText = Color.White,
                                badgeLabel = "SKT YOK"
                            )
                            itemStatus == ExpiryStatus.EXPIRED -> BatchChipStyle(
                                chipBg = Slate50,
                                chipBorder = ExpiredRed.copy(alpha = 0.35f),
                                badgeBg = ExpiredRedDark,
                                badgeText = Color.White,
                                badgeLabel = if (itemDaysLeft < 0) "${kotlin.math.abs(itemDaysLeft)}g GEÇTİ" else "SON GÜN"
                            )
                            itemStatus == ExpiryStatus.CRITICAL -> BatchChipStyle(
                                chipBg = Slate50,
                                chipBorder = CriticalOrange.copy(alpha = 0.35f),
                                badgeBg = CriticalOrangeDark,
                                badgeText = Color.White,
                                badgeLabel = when {
                                    itemDaysLeft == 0L -> "SON GÜN"
                                    itemDaysLeft == 1L -> "YARIN"
                                    else -> "${itemDaysLeft}g"
                                }
                            )
                            itemStatus == ExpiryStatus.SOON -> BatchChipStyle(
                                chipBg = Slate50,
                                chipBorder = SoonYellowDark.copy(alpha = 0.3f),
                                badgeBg = SoonYellowDark,
                                badgeText = Color.White,
                                badgeLabel = "${itemDaysLeft}g"
                            )
                            itemStatus == ExpiryStatus.WARNING -> BatchChipStyle(
                                chipBg = Slate50,
                                chipBorder = WarningBlue.copy(alpha = 0.3f),
                                badgeBg = WarningBlueDark,
                                badgeText = Color.White,
                                badgeLabel = "${itemDaysLeft}g"
                            )
                            else -> BatchChipStyle(
                                chipBg = Slate50,
                                chipBorder = NormalGreen.copy(alpha = 0.35f),
                                badgeBg = NormalGreenDark,
                                badgeText = Color.White,
                                badgeLabel = "${itemDaysLeft}g"
                            )
                        }

                        val chipShape = RoundedCornerShape(8.dp)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(34.dp)
                                .clip(chipShape)
                                .background(style.chipBg)
                                .border(BorderStroke(1.dp, style.chipBorder), chipShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true)
                                ) { onClick(item) }
                                .padding(horizontal = 7.dp)
                                .testTag("skt_chip_${item.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(style.badgeBg)
                                        .padding(horizontal = 5.dp, vertical = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = style.badgeLabel,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = style.badgeText,
                                        maxLines = 1
                                    )
                                }

                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = null,
                                    tint = Slate700,
                                    modifier = Modifier.size(11.dp)
                                )

                                val sktStr = if (itemHasSkt) {
                                    com.example.util.SafeDateFormatter.shortDate(item.sktTarihi)
                                } else "Girilmedi"
                                Text(
                                    text = sktStr,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Slate700,
                                    maxLines = 1
                                )

                                Text(
                                    text = "${item.stokAdedi} Ad.",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Slate900,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
