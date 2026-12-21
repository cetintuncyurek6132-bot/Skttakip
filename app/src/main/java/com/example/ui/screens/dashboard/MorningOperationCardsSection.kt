package com.example.ui.screens.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ProductFilter
import com.example.ui.theme.CriticalOrange
import com.example.ui.theme.CriticalOrangeContainer
import com.example.ui.theme.CriticalOrangeDark
import com.example.ui.theme.ExpiredRed
import com.example.ui.theme.ExpiredRedContainer
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.ui.theme.SoonYellowContainer
import com.example.ui.theme.SoonYellowDark
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoiseLight

@Composable
fun MorningOperationCardsSection(
    expiredVariety: Int,
    expiredTotalStock: Int,
    criticalVariety: Int,
    criticalTotalStock: Int,
    soonVariety: Int,
    soonTotalStock: Int,
    onFilterSelectAndNavigate: (ProductFilter) -> Unit,
    onAnalyticsClick: (() -> Unit)? = null,
    onInventoryTrackingClick: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(TurquoiseDark)
            )
            Text(
                text = "Sabah Operasyon Görevleri",
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Slate900,
                letterSpacing = (-0.2).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Hızlı Modül Geçiş Kartları (Analiz & İstatistikler / Envanter Takibi)
        if (onAnalyticsClick != null || onInventoryTrackingClick != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onAnalyticsClick != null) {
                    CorporateModuleNavCard(
                        title = "Satış & Fire Analiz",
                        subtitle = "Ciro, satış ve fire raporu",
                        accentColor = TurquoiseDark,
                        iconBgColor = TurquoiseLight,
                        icon = Icons.Outlined.Analytics,
                        testTag = "dashboard_analytics_button",
                        onClick = onAnalyticsClick,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (onInventoryTrackingClick != null) {
                    CorporateModuleNavCard(
                        title = "Envanter Takip",
                        subtitle = "Dönemlik ciro & oran",
                        accentColor = Color(0xFF1D4ED8),
                        iconBgColor = Color(0xFFDBEAFE),
                        icon = Icons.AutoMirrored.Outlined.FactCheck,
                        testTag = "dashboard_inventory_tracking_button",
                        onClick = onInventoryTrackingClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3'lü Kurumsal KPI Görev Kartları (Üstten Renkli Accent Çizgisi)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MorningOperationCard(
                modifier = Modifier.weight(1f),
                title = "Raftan Çek",
                varietyCount = expiredVariety,
                totalStockCount = expiredTotalStock,
                accentColor = ExpiredRed,
                pillBgColor = ExpiredRedContainer,
                textColor = ExpiredRedDark,
                icon = Icons.Outlined.WarningAmber,
                testTag = "op_card_expired",
                onClick = { onFilterSelectAndNavigate(ProductFilter.EXPIRED) }
            )

            MorningOperationCard(
                modifier = Modifier.weight(1f),
                title = "Sıcak Satış",
                varietyCount = criticalVariety,
                totalStockCount = criticalTotalStock,
                accentColor = CriticalOrange,
                pillBgColor = CriticalOrangeContainer,
                textColor = CriticalOrangeDark,
                icon = Icons.Outlined.NotificationsActive,
                testTag = "op_card_critical",
                onClick = { onFilterSelectAndNavigate(ProductFilter.CRITICAL) }
            )

            MorningOperationCard(
                modifier = Modifier.weight(1f),
                title = "Yakın Takip",
                varietyCount = soonVariety,
                totalStockCount = soonTotalStock,
                accentColor = SoonYellowDark,
                pillBgColor = SoonYellowContainer,
                textColor = SoonYellowDark,
                icon = Icons.Outlined.CalendarToday,
                testTag = "op_card_soon",
                onClick = { onFilterSelectAndNavigate(ProductFilter.SOON) }
            )
        }
    }
}

@Composable
private fun CorporateModuleNavCard(
    title: String,
    subtitle: String,
    accentColor: Color,
    iconBgColor: Color,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Slate200),
        shadowElevation = 1.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 96.dp)
            .testTag(testTag)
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
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(iconBgColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = title,
                        tint = Slate400,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Slate900,
                        lineHeight = 17.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Slate700.copy(alpha = 0.78f),
                        lineHeight = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun MorningOperationCard(
    title: String,
    varietyCount: Int,
    totalStockCount: Int,
    accentColor: Color,
    pillBgColor: Color,
    textColor: Color,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Slate200),
        shadowElevation = 1.dp,
        modifier = modifier.testTag(testTag)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Üst Renkli Kurumsal Vurgu Çizgisi
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(accentColor)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(pillBgColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    Text(
                        text = title,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate700,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "$varietyCount",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Slate900,
                        letterSpacing = (-0.5).sp,
                        lineHeight = 24.sp
                    )
                    Text(
                        text = "Çeşit",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Slate700.copy(alpha = 0.72f),
                        modifier = Modifier.padding(bottom = 2.dp),
                        maxLines = 1
                    )
                }

                HorizontalDivider(color = Slate100, thickness = 1.dp)

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = pillBgColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "$totalStockCount Adet",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}
