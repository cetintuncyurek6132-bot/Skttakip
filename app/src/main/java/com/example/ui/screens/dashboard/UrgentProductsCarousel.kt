package com.example.ui.screens.dashboard

import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForwardIos
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Product
import com.example.data.getDisplayName
import com.example.ui.theme.CriticalOrange
import com.example.ui.theme.CriticalOrangeContainer
import com.example.ui.theme.CriticalOrangeDark
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ExpiredRed
import com.example.ui.theme.ExpiredRedContainer
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.NormalGreenContainer
import com.example.ui.theme.NormalGreenDark
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.ui.theme.SoonYellowContainer
import com.example.ui.theme.SoonYellowDark
import com.example.ui.theme.TurquoiseDark
import kotlinx.coroutines.delay

private data class UrgentBadgeInfo(
    val accentColor: Color,
    val bgColor: Color,
    val textColor: Color,
    val numberText: String,
    val labelText: String
)

@Composable
fun UrgentProductsCarousel(
    urgentProducts: List<Product>,
    todayMidnight: Long,
    onProductClick: (Product) -> Unit,
    onViewAllClick: (() -> Unit)? = null,
    onAddProductClick: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Kurumsal Vitrin Başlık Çubuğu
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
                        .width(3.5.dp)
                        .height(16.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (urgentProducts.isNotEmpty()) CriticalOrange else EmeraldSuccess)
                )
                Text(
                    text = "Acil Müdahale Vitrini",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Slate900,
                    letterSpacing = (-0.2).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (urgentProducts.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = CriticalOrangeContainer,
                        modifier = if (onViewAllClick != null) {
                            Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onViewAllClick() }
                        } else {
                            Modifier
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "${urgentProducts.size}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = CriticalOrangeDark,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (onViewAllClick != null) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowForwardIos,
                                    contentDescription = "Tümünü Gör",
                                    tint = CriticalOrangeDark,
                                    modifier = Modifier.size(9.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (onAddProductClick != null) {
                Surface(
                    onClick = onAddProductClick,
                    shape = RoundedCornerShape(10.dp),
                    color = TurquoiseDark,
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .defaultMinSize(minHeight = 36.dp)
                        .testTag("dashboard_header_add_product_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Ürün / SKT Ekle",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Ekle",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (urgentProducts.isNotEmpty()) {
            val pagerState = rememberPagerState(pageCount = { urgentProducts.size })

            LaunchedEffect(urgentProducts.size) {
                if (urgentProducts.size > 1) {
                    while (true) {
                        delay(3500L)
                        if (!pagerState.isScrollInProgress) {
                            val nextPage = (pagerState.currentPage + 1) % urgentProducts.size
                            try {
                                pagerState.animateScrollToPage(
                                    page = nextPage,
                                    animationSpec = tween(durationMillis = 650)
                                )
                            } catch (_: Exception) {}
                        }
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth(),
                pageSpacing = 10.dp
            ) { page ->
                val product = urgentProducts[page]
                val daysLeft = product.getRemainingDays(todayMidnight)

                val badgeInfo = when {
                    daysLeft < 0 -> {
                        val absDays = kotlin.math.abs(daysLeft)
                        UrgentBadgeInfo(
                            accentColor = ExpiredRed,
                            bgColor = ExpiredRedContainer,
                            textColor = ExpiredRedDark,
                            numberText = if (absDays > 99) "99+" else absDays.toString(),
                            labelText = "GEÇTİ"
                        )
                    }
                    daysLeft == 0L -> {
                        UrgentBadgeInfo(
                            accentColor = ExpiredRed,
                            bgColor = ExpiredRedContainer,
                            textColor = ExpiredRedDark,
                            numberText = "0",
                            labelText = "BUGÜN"
                        )
                    }
                    daysLeft in 1L..2L -> {
                        UrgentBadgeInfo(
                            accentColor = CriticalOrange,
                            bgColor = CriticalOrangeContainer,
                            textColor = CriticalOrangeDark,
                            numberText = daysLeft.toString(),
                            labelText = "GÜN"
                        )
                    }
                    else -> {
                        UrgentBadgeInfo(
                            accentColor = SoonYellowDark,
                            bgColor = SoonYellowContainer,
                            textColor = SoonYellowDark,
                            numberText = daysLeft.toString(),
                            labelText = "GÜN"
                        )
                    }
                }

                Surface(
                    onClick = { onProductClick(product) },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Slate200),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("urgent_product_carousel_card")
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
                                .background(badgeInfo.accentColor)
                        )

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 52.dp, height = 50.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(badgeInfo.bgColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = badgeInfo.numberText,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = badgeInfo.textColor,
                                        lineHeight = 18.sp
                                    )
                                    Text(
                                        text = badgeInfo.labelText,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = badgeInfo.textColor,
                                        letterSpacing = 0.4.sp,
                                        maxLines = 1
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = product.getDisplayName(),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Slate900,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (product.sktTarihi > 0L) "SKT: ${product.getFormattedSkt()}" else product.getFormattedSkt(),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeInfo.textColor,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    if (product.urunKodu.isNotBlank()) {
                                        Text(
                                            text = "•",
                                            fontSize = 11.sp,
                                            color = Slate400
                                        )
                                        Text(
                                            text = product.urunKodu,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Slate700,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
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
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (urgentProducts.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(urgentProducts.size.coerceAtMost(10)) { index ->
                        val isSelected = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(
                                    width = if (isSelected) 18.dp else 6.dp,
                                    height = 5.dp
                                )
                                .clip(CircleShape)
                                .background(if (isSelected) TurquoiseDark else Slate200)
                        )
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Slate200),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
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
                            .background(EmeraldSuccess)
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(NormalGreenContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = NormalGreenDark,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Tüm Reyonlar Güvende",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate900
                            )
                            Text(
                                text = "Acil müdahale gerektiren (0-7 gün) ürün bulunmuyor.",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Slate700
                            )
                        }
                    }
                }
            }
        }
    }
}
