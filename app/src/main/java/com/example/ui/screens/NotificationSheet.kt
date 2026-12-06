package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ExpiryStatus
import com.example.data.Product
import com.example.data.getDisplayName
import com.example.ui.DashboardState
import com.example.ui.ProductFilter
import com.example.ui.theme.CriticalOrange
import com.example.ui.theme.CriticalOrangeContainer
import com.example.ui.theme.ExpiredRed
import com.example.ui.theme.ExpiredRedContainer
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.NormalGreen
import com.example.ui.theme.NormalGreenContainer
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.SoonYellowContainer
import com.example.ui.theme.SoonYellowDark
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoisePrimary

private data class NotificationCenterItem(
    val title: String,
    val description: String,
    val badgeText: String,
    val icon: ImageVector,
    val iconBgColor: Color,
    val iconTintColor: Color,
    val badgeBgColor: Color,
    val badgeTextColor: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun NotificationSheet(
    dashboardState: DashboardState,
    allProducts: List<Product>,
    morningReminderEnabled: Boolean = true,
    criticalAlertEnabled: Boolean = true,
    highStockAlertEnabled: Boolean = true,
    onDismiss: () -> Unit,
    onFilterSelected: (ProductFilter) -> Unit,
    onNavigate: (String) -> Unit = {},
    onMarkAllAsRead: () -> Unit = {},
    onToggleMorningReminder: () -> Unit = {},
    onToggleCriticalAlert: () -> Unit = {},
    onToggleHighStockAlert: () -> Unit = {},
    onRemoveFromShelf: (Product) -> Unit = {},
    onRemoveMultipleFromShelf: (List<Product>) -> Unit = {},
    onAddToAdetsel: (Product) -> Unit = {},
    onOpenProductDetail: (Product) -> Unit = {}
) {
    val todayMidnight by com.example.util.rememberTodayMidnight()
    var isClearedLocally by remember { mutableStateOf(false) }
    var showPreferences by remember { mutableStateOf(false) }

    val activeProducts = remember(allProducts) {
        allProducts.filter { !it.isDeleted && it.sktTarihi > 0L && it.stokAdedi > 0 }
    }

    val expiredProducts = remember(activeProducts, todayMidnight) {
        activeProducts.filter { it.getExpiryStatus(todayMidnight) == ExpiryStatus.EXPIRED }
            .sortedBy { it.sktTarihi }
    }

    val criticalProducts = remember(activeProducts, todayMidnight) {
        activeProducts.filter { it.getExpiryStatus(todayMidnight) == ExpiryStatus.CRITICAL }
            .sortedBy { it.sktTarihi }
    }

    val expiredCount = expiredProducts.size
    val criticalCount = if (criticalAlertEnabled) criticalProducts.size else 0

    val soonCount = remember(activeProducts, todayMidnight) {
        activeProducts.count { it.getExpiryStatus(todayMidnight) == ExpiryStatus.SOON }
    }

    val highStockCount = remember(activeProducts, todayMidnight, highStockAlertEnabled) {
        if (!highStockAlertEnabled) {
            0
        } else {
            activeProducts.filter {
                it.stokAdedi >= 10 && it.getRemainingDays(todayMidnight) in 0..30
            }.distinctBy {
                it.barkod.ifBlank { it.urunKodu }.ifBlank { it.urunAdi }
            }.size
        }
    }

    val urgentQuickActionItems = remember(expiredProducts, criticalProducts, criticalAlertEnabled) {
        if (criticalAlertEnabled) {
            (expiredProducts + criticalProducts).take(4)
        } else {
            expiredProducts.take(4)
        }
    }

    val items = remember(
        expiredCount,
        criticalCount,
        soonCount,
        highStockCount,
        isClearedLocally
    ) {
        if (isClearedLocally) {
            emptyList()
        } else {
            buildList {
                if (expiredCount > 0) {
                    add(
                        NotificationCenterItem(
                            title = "Günü Geçenler",
                            description = "$expiredCount adet ürünün son kullanma tarihi doldu.",
                            badgeText = "$expiredCount Adet",
                            icon = Icons.Default.EventBusy,
                            iconBgColor = ExpiredRedContainer,
                            iconTintColor = ExpiredRedDark,
                            badgeBgColor = ExpiredRedContainer,
                            badgeTextColor = ExpiredRedDark,
                            testTag = "notification_summary_expired",
                            onClick = {
                                onNavigate("products")
                                onFilterSelected(ProductFilter.EXPIRED)
                                onDismiss()
                            }
                        )
                    )
                }
                if (criticalCount > 0) {
                    add(
                        NotificationCenterItem(
                            title = "Kritik Yaklaşanlar",
                            description = "$criticalCount adet ürün için son 7 gün!",
                            badgeText = "$criticalCount Adet",
                            icon = Icons.Default.WarningAmber,
                            iconBgColor = CriticalOrangeContainer,
                            iconTintColor = CriticalOrange,
                            badgeBgColor = CriticalOrangeContainer,
                            badgeTextColor = CriticalOrange,
                            testTag = "notification_summary_critical",
                            onClick = {
                                onNavigate("products")
                                onFilterSelected(ProductFilter.CRITICAL)
                                onDismiss()
                            }
                        )
                    )
                }
                if (soonCount > 0) {
                    add(
                        NotificationCenterItem(
                            title = "Yaklaşanlar",
                            description = "$soonCount adet ürünün SKT tarihi yaklaşıyor (8-15 gün).",
                            badgeText = "$soonCount Adet",
                            icon = Icons.Default.Schedule,
                            iconBgColor = SoonYellowContainer,
                            iconTintColor = SoonYellowDark,
                            badgeBgColor = SoonYellowContainer,
                            badgeTextColor = SoonYellowDark,
                            testTag = "notification_summary_soon",
                            onClick = {
                                onNavigate("products")
                                onFilterSelected(ProductFilter.SOON)
                                onDismiss()
                            }
                        )
                    )
                }
                if (highStockCount > 0) {
                    add(
                        NotificationCenterItem(
                            title = "Yüksek Stok Riski",
                            description = "$highStockCount kalem üründe 0-30 gün içinde yüksek stoklu parti bulunuyor.",
                            badgeText = "$highStockCount Kalem",
                            icon = Icons.Default.Inventory2,
                            iconBgColor = Color(0xFFEFF6FF),
                            iconTintColor = Color(0xFF1D4ED8),
                            badgeBgColor = Color(0xFFEFF6FF),
                            badgeTextColor = Color(0xFF1D4ED8),
                            testTag = "notification_summary_high_stock",
                            onClick = {
                                onNavigate("products")
                                onFilterSelected(ProductFilter.HIGH_STOCK)
                                onDismiss()
                            }
                        )
                    )
                }
            }
        }
    }

    val activeStatusCount = if (isClearedLocally) {
        0
    } else {
        expiredCount + criticalCount + soonCount + highStockCount
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp)
                .wrapContentHeight()
                .heightIn(max = 620.dp)
                .testTag("notification_center_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Slate200),
            shadowElevation = 10.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // 1. BAŞLIK ALANI
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Bildirim Merkezi",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Slate900,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (dashboardState.unreadNotificationCount == 0 && !isClearedLocally && activeStatusCount > 0) {
                                "$activeStatusCount aktif durum (Okundu)"
                            } else {
                                "$activeStatusCount aktif durum"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Slate500,
                            maxLines = 1
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (items.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    isClearedLocally = true
                                    onMarkAllAsRead()
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("notification_center_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DoneAll,
                                    contentDescription = "Tümünü Okundu İşaretle",
                                    tint = TurquoiseDark,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Temizle",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TurquoiseDark
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("notification_sheet_close_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Slate50),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Kapat",
                                    tint = Slate500,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(
                    thickness = 1.dp,
                    color = Slate200.copy(alpha = 0.8f)
                )

                // 2. İÇERİK ALANI
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 4.dp)
                ) {
                    if (items.isEmpty()) {
                        // BOŞ DURUM TASARIMI
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 28.dp)
                                .testTag("notification_center_empty_state"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = NormalGreenContainer,
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = NormalGreen,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Her şey yolunda, aktif bildirim yok.",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Slate800,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        items.forEachIndexed { index, item ->
                            NotificationCenterRow(item = item)
                            if (index < items.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.8.dp,
                                    color = Slate200.copy(alpha = 0.75f),
                                    modifier = Modifier.padding(horizontal = 20.dp)
                                )
                            }
                        }

                        if (!isClearedLocally && urgentQuickActionItems.isNotEmpty()) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = Slate100,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "HIZLI MÜDAHALE",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Slate500
                                    )
                                    if (expiredProducts.isNotEmpty()) {
                                        Surface(
                                            onClick = { onRemoveMultipleFromShelf(expiredProducts) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = ExpiredRedContainer,
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteSweep,
                                                    contentDescription = "Günü Geçenleri Kaldır",
                                                    tint = ExpiredRedDark,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "Geçenleri Kaldır (${expiredProducts.size})",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = ExpiredRedDark
                                                )
                                            }
                                        }
                                    }
                                }

                                urgentQuickActionItems.forEach { prod ->
                                    val remDays = prod.getRemainingDays(todayMidnight)
                                    val isExp = remDays <= 0L
                                    Surface(
                                        onClick = {
                                            onDismiss()
                                            onOpenProductDetail(prod)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = Slate50,
                                        border = BorderStroke(1.dp, Slate200),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = prod.getDisplayName(),
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Slate900,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (isExp) "Süresi geçti • ${prod.stokAdedi} adet" else "$remDays gün kaldı • ${prod.stokAdedi} adet",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isExp) ExpiredRed else CriticalOrange
                                                )
                                            }
                                            IconButton(
                                                onClick = { onAddToAdetsel(prod) },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.AddShoppingCart,
                                                    contentDescription = "Sayıma Ekle",
                                                    tint = TurquoiseDark,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onRemoveFromShelf(prod) },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteSweep,
                                                    contentDescription = "Raftan Kaldır",
                                                    tint = ExpiredRedDark,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = Slate100,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    // 3. BİLDİRİM TERCİHLERİ BÖLÜMÜ
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showPreferences = !showPreferences }
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .testTag("notification_preferences_toggle"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = TurquoiseDark,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Bildirim Ayarları",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate800
                            )
                        }
                        Icon(
                            imageVector = if (showPreferences) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (showPreferences) "Gizle" else "Göster",
                            tint = Slate500,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    AnimatedVisibility(visible = showPreferences) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NotificationPreferenceRow(
                                label = "Sabah Kontrol Hatırlatıcısı (09:10)",
                                checked = morningReminderEnabled,
                                onToggle = onToggleMorningReminder
                            )
                            NotificationPreferenceRow(
                                label = "Kritik SKT Uyarıları (Son 7 Gün)",
                                checked = criticalAlertEnabled,
                                onToggle = onToggleCriticalAlert
                            )
                            NotificationPreferenceRow(
                                label = "Yüksek Stok Riski Uyarıları",
                                checked = highStockAlertEnabled,
                                onToggle = onToggleHighStockAlert
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationPreferenceRow(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Slate50,
        border = BorderStroke(1.dp, Slate200),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Slate700,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = checked,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = TurquoisePrimary
                )
            )
        }
    }
}

@Composable
private fun NotificationCenterRow(
    item: NotificationCenterItem
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = item.onClick
            )
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag(item.testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = item.iconBgColor,
            modifier = Modifier.size(42.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = item.iconTintColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = item.title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = Slate900,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.description,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = Slate500,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = item.badgeBgColor
            ) {
                Text(
                    text = item.badgeText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = item.badgeTextColor,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Filtreye Git",
                tint = Slate500,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
