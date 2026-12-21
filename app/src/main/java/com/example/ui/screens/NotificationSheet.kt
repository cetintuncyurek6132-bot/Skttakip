package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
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
import com.example.data.Product
import com.example.data.getDisplayName
import com.example.ui.DashboardState
import com.example.ui.ProductFilter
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
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.ui.theme.SoonYellowContainer
import com.example.ui.theme.SoonYellowDark
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.TurquoisePrimary

private data class NotificationCenterItem(
    val title: String,
    val description: String,
    val badgeText: String,
    val accentColor: Color,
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

    val summary = remember(allProducts, todayMidnight, criticalAlertEnabled, highStockAlertEnabled) {
        val expired = ArrayList<Product>()
        val critical = ArrayList<Product>()
        var soonCount = 0
        val highStockKeys = HashSet<String>()

        for (p in allProducts) {
            if (p.isDeleted || p.sktTarihi <= 0L || p.stokAdedi <= 0) continue
            val days = p.getRemainingDays(todayMidnight)
            when {
                days <= 0L -> expired.add(p)
                days <= 7L -> critical.add(p)
                days <= 15L -> soonCount++
            }
            if (highStockAlertEnabled && p.stokAdedi >= 10 && days in 0L..30L) {
                highStockKeys.add(p.barkod.ifBlank { p.urunKodu }.ifBlank { p.urunAdi })
            }
        }
        expired.sortBy { it.sktTarihi }
        critical.sortBy { it.sktTarihi }
        Quad(expired, critical, soonCount, highStockKeys.size)
    }

    val expiredProducts = summary.first
    val criticalProducts = summary.second
    val soonCount = summary.third
    val highStockCount = summary.fourth

    val expiredCount = expiredProducts.size
    val criticalCount = if (criticalAlertEnabled) criticalProducts.size else 0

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
                            accentColor = ExpiredRed,
                            icon = Icons.Outlined.EventBusy,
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
                            description = "$criticalCount adet ürün için son 7 gün.",
                            badgeText = "$criticalCount Adet",
                            accentColor = CriticalOrange,
                            icon = Icons.Outlined.WarningAmber,
                            iconBgColor = CriticalOrangeContainer,
                            iconTintColor = CriticalOrangeDark,
                            badgeBgColor = CriticalOrangeContainer,
                            badgeTextColor = CriticalOrangeDark,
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
                            accentColor = SoonYellowDark,
                            icon = Icons.Outlined.Schedule,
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
                            description = "$highStockCount kalem üründe 0-30 gün içinde yüksek stoklu parti var.",
                            badgeText = "$highStockCount Kalem",
                            accentColor = Color(0xFF1D4ED8),
                            icon = Icons.Outlined.Inventory2,
                            iconBgColor = Color(0xFFDBEAFE),
                            iconTintColor = Color(0xFF1D4ED8),
                            badgeBgColor = Color(0xFFDBEAFE),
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
                .fillMaxWidth(0.94f)
                .widthIn(max = 460.dp)
                .wrapContentHeight()
                .heightIn(max = 650.dp)
                .testTag("notification_center_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = Slate50,
            border = BorderStroke(1.dp, Slate200),
            shadowElevation = 10.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Üst Renkli Şerit
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(TurquoiseDark)
                )

                // 1. KURUMSAL BAŞLIK ALANI
                Surface(
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(TurquoiseLight),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsActive,
                                    contentDescription = null,
                                    tint = TurquoiseDark,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = "Bildirim Merkezi",
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Slate900,
                                    letterSpacing = (-0.2).sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (dashboardState.unreadNotificationCount == 0 && !isClearedLocally && activeStatusCount > 0) {
                                        "$activeStatusCount aktif durum • Okundu"
                                    } else {
                                        "$activeStatusCount aktif uyarı"
                                    },
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Slate700.copy(alpha = 0.78f),
                                    maxLines = 1
                                )
                            }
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
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("notification_center_clear_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DoneAll,
                                        contentDescription = "Tümünü Okundu İşaretle",
                                        tint = TurquoiseDark,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Temizle",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TurquoiseDark
                                    )
                                }
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("notification_sheet_close_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Slate50)
                                        .border(1.dp, Slate200, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Kapat",
                                        tint = Slate600,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = Slate200)

                // 2. İÇERİK ALANI
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (items.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Slate200),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("notification_center_empty_state")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(NormalGreenContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = NormalGreenDark,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Text(
                                    text = "Her şey yolunda",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Slate900,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Şu anda dikkat gerektiren aktif bir bildirim bulunmuyor.",
                                    fontSize = 12.sp,
                                    color = Slate700.copy(alpha = 0.78f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items.forEach { item ->
                                NotificationCenterCard(item = item)
                            }
                        }

                        if (!isClearedLocally && urgentQuickActionItems.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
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
                                                .background(ExpiredRed)
                                        )
                                        Text(
                                            text = "Hızlı Müdahale",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Slate900
                                        )
                                    }

                                    if (expiredProducts.isNotEmpty()) {
                                        Surface(
                                            onClick = { onRemoveMultipleFromShelf(expiredProducts) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = ExpiredRedContainer,
                                            border = BorderStroke(1.dp, ExpiredRed.copy(alpha = 0.3f)),
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteSweep,
                                                    contentDescription = "Günü Geçenleri Kaldır",
                                                    tint = ExpiredRedDark,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "Tümünü Kaldır (${expiredProducts.size})",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = ExpiredRedDark
                                                )
                                            }
                                        }
                                    }
                                }

                                urgentQuickActionItems.forEach { prod ->
                                    val remDays = prod.getRemainingDays(todayMidnight)
                                    val isExp = remDays <= 0L
                                    val stripeColor = if (isExp) ExpiredRed else CriticalOrange
                                    Surface(
                                        onClick = {
                                            onDismiss()
                                            onOpenProductDetail(prod)
                                        },
                                        shape = RoundedCornerShape(13.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, Slate200),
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
                                                    .background(stripeColor)
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(start = 11.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                                                        text = if (isExp) {
                                                            "Süresi geçti • ${prod.stokAdedi} adet"
                                                        } else {
                                                            "$remDays gün kaldı • ${prod.stokAdedi} adet"
                                                        },
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (isExp) ExpiredRedDark else CriticalOrangeDark
                                                    )
                                                }
                                                IconButton(onClick = { onAddToAdetsel(prod) }) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(32.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(TurquoiseLight),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.AddShoppingCart,
                                                            contentDescription = "Sayıma Ekle",
                                                            tint = TurquoiseDark,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                IconButton(onClick = { onRemoveFromShelf(prod) }) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(32.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(ExpiredRedContainer),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.DeleteSweep,
                                                            contentDescription = "Raftan Kaldır",
                                                            tint = ExpiredRedDark,
                                                            modifier = Modifier.size(16.dp)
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

                    // 3. BİLDİRİM TERCİHLERİ KARTI
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Slate200),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showPreferences = !showPreferences }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("notification_preferences_toggle"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(TurquoiseLight),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.NotificationsActive,
                                            contentDescription = null,
                                            tint = TurquoiseDark,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Text(
                                        text = "Bildirim Ayarları",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Slate900
                                    )
                                }
                                Icon(
                                    imageVector = if (showPreferences) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = if (showPreferences) "Gizle" else "Göster",
                                    tint = Slate600,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            AnimatedVisibility(visible = showPreferences) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    HorizontalDivider(color = Slate100, thickness = 1.dp)
                                    Spacer(modifier = Modifier.height(1.dp))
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
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

@Composable
private fun NotificationPreferenceRow(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Slate50,
        border = BorderStroke(1.dp, Slate200),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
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
private fun NotificationCenterCard(
    item: NotificationCenterItem
) {
    val cardShape = RoundedCornerShape(14.dp)
    Surface(
        shape = cardShape,
        color = Color.White,
        border = BorderStroke(1.dp, Slate200),
        shadowElevation = 0.5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = item.onClick
            )
            .testTag(item.testTag)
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
                    .background(item.accentColor)
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(item.iconBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = item.iconTintColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.title,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Slate900,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.description,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = Slate700.copy(alpha = 0.8f),
                        lineHeight = 15.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = item.badgeBgColor
                    ) {
                        Text(
                            text = item.badgeText,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = item.badgeTextColor,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.5.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = "Filtreye Git",
                        tint = Slate400,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
