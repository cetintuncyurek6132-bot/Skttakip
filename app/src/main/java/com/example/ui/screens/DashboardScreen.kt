package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AssignmentLate
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.auth.UserManager
import com.example.data.DepoIadeManager
import com.example.data.IadeDurumu
import com.example.data.Product
import com.example.ui.DashboardState
import com.example.ui.ProductFilter
import com.example.ui.theme.CriticalOrange
import com.example.ui.theme.CriticalOrangeContainer
import com.example.ui.theme.CriticalOrangeDark
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ExpiredRed
import com.example.ui.theme.ExpiredRedContainer
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.NormalGreenContainer
import com.example.ui.theme.NormalGreenDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate900
import com.example.ui.theme.TurquoisePrimary
import com.example.util.SafeDateFormatter

private data class DashboardProductBuckets(
    val urgentProducts: List<Product>,
    val expiredProducts: List<Product>,
    val expiredTotalStock: Int,
    val criticalProducts: List<Product>,
    val criticalTotalStock: Int,
    val soonProducts: List<Product>,
    val soonTotalStock: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: DashboardState,
    products: List<Product> = emptyList(),
    pendingAdetselCount: Int = 0,
    onQuickActionClick: (String) -> Unit,
    onFilterSelectAndNavigate: (ProductFilter) -> Unit,
    onProductClick: (Product) -> Unit = {},
    onViewAllProductsClick: () -> Unit = {},
    onAvatarClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val currentUser by UserManager.currentUser.collectAsState()

    val todayMidnight by com.example.util.rememberTodayMidnight()
    val lifecycleOwner = LocalLifecycleOwner.current
    val depoRecordsVersion by DepoIadeManager.recordsVersion.collectAsState()
    var resumeRefreshTick by remember { mutableLongStateOf(0L) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeRefreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 1 & 2. Tek geçişte Acil, Raftan Çekilecekler, Kritik ve Yakın Takip ürün gruplamaları
    val buckets = remember(products, todayMidnight) {
        val urgentWithDays = ArrayList<Pair<Product, Long>>()
        val expired = ArrayList<Product>()
        val critical = ArrayList<Product>()
        val soon = ArrayList<Product>()
        var expiredStock = 0
        var criticalStock = 0
        var soonStock = 0

        for (p in products) {
            if (p.isDeleted || p.sktTarihi <= 0L || p.stokAdedi <= 0) continue
            val days = p.getRemainingDays(todayMidnight)
            if (days in 0L..7L) {
                urgentWithDays.add(p to days)
            }
            when {
                days <= 0L -> {
                    expired.add(p)
                    expiredStock += p.stokAdedi
                }
                days <= 7L -> {
                    critical.add(p)
                    criticalStock += p.stokAdedi
                }
                days <= 15L -> {
                    soon.add(p)
                    soonStock += p.stokAdedi
                }
            }
        }

        urgentWithDays.sortWith(
            compareBy<Pair<Product, Long>> { it.second }
                .thenBy { it.first.sktTarihi }
                .thenBy { it.first.urunAdi }
        )

        DashboardProductBuckets(
            urgentProducts = urgentWithDays.map { it.first },
            expiredProducts = expired,
            expiredTotalStock = expiredStock,
            criticalProducts = critical,
            criticalTotalStock = criticalStock,
            soonProducts = soon,
            soonTotalStock = soonStock
        )
    }

    val urgentProducts = buckets.urgentProducts
    val expiredProducts = buckets.expiredProducts
    val expiredVariety = expiredProducts.size
    val expiredTotalStock = buckets.expiredTotalStock

    val criticalProducts = buckets.criticalProducts
    val criticalVariety = criticalProducts.size
    val criticalTotalStock = buckets.criticalTotalStock

    val soonProducts = buckets.soonProducts
    val soonVariety = soonProducts.size
    val soonTotalStock = buckets.soonTotalStock

    val hasExpired = expiredVariety > 0

    // 4. Depo İade & Eksik İrsaliye Durumu (canlı yenilenir, arşivli kayıtlar hariç)
    val depoRecords = remember(context, depoRecordsVersion, resumeRefreshTick) {
        DepoIadeManager.loadRecords(context).filter { !it.isArchived }
    }
    val rejectedDepoRecords = remember(depoRecords) {
        depoRecords.filter { it.durum == IadeDurumu.REDDEDILDI }
    }
    val missingDocDepoRecords = remember(depoRecords) {
        depoRecords.filter {
            it.durum == IadeDurumu.DEVAM_EDIYOR && !it.hasGorsel &&
                (it.redNedeni.contains("eksik", ignoreCase = true) ||
                    it.redNedeni.contains("belge", ignoreCase = true) ||
                    it.redNedeni.contains("irsaliye", ignoreCase = true) ||
                    it.aciklama.contains("eksik", ignoreCase = true))
        }
    }
    val ongoingDepoRecords = remember(depoRecords) {
        depoRecords.filter { it.durum == IadeDurumu.DEVAM_EDIYOR }
    }

    val pendingTaskTotal = pendingAdetselCount + rejectedDepoRecords.size + missingDocDepoRecords.size
    val formattedToday = remember(todayMidnight, resumeRefreshTick) {
        SafeDateFormatter.fullDateWithWeekday(System.currentTimeMillis())
    }

    // 5. Sabah Açılış Rutini (SharedPreferences tabanlı günlük 4 maddelik checklist)
    val routineItems = remember {
        listOf(
            "Dolap ve şarküteri reyonu sıcaklık/tarih kontrolü yapıldı",
            "Günü geçen ve kritik ürünler raftan toplandı",
            "Son 1-2 günü kalan ürünlere indirim/sarı etiket uygulandı",
            "Reyon önü teşhir ve kasa önü sepetleri düzenlendi"
        )
    }

    val routinePrefs = remember(context) {
        context.getSharedPreferences("morning_routine_prefs", Context.MODE_PRIVATE)
    }

    val todayKey = remember(todayMidnight, resumeRefreshTick) {
        SafeDateFormatter.nowFilenameDate()
    }

    var checkedStates by remember(todayKey) {
        val savedDate = routinePrefs.getString("last_routine_date", null)
        if (savedDate != todayKey) {
            routinePrefs.edit()
                .putString("last_routine_date", todayKey)
                .putBoolean("item_0", false)
                .putBoolean("item_1", false)
                .putBoolean("item_2", false)
                .putBoolean("item_3", false)
                .apply()
            mutableStateOf(listOf(false, false, false, false))
        } else {
            mutableStateOf(
                listOf(
                    routinePrefs.getBoolean("item_0", false),
                    routinePrefs.getBoolean("item_1", false),
                    routinePrefs.getBoolean("item_2", false),
                    routinePrefs.getBoolean("item_3", false)
                )
            )
        }
    }

    LaunchedEffect(resumeRefreshTick, todayKey) {
        val savedDate = routinePrefs.getString("last_routine_date", null)
        if (savedDate != todayKey) {
            routinePrefs.edit()
                .putString("last_routine_date", todayKey)
                .putBoolean("item_0", false)
                .putBoolean("item_1", false)
                .putBoolean("item_2", false)
                .putBoolean("item_3", false)
                .apply()
            checkedStates = listOf(false, false, false, false)
        } else {
            checkedStates = listOf(
                routinePrefs.getBoolean("item_0", false),
                routinePrefs.getBoolean("item_1", false),
                routinePrefs.getBoolean("item_2", false),
                routinePrefs.getBoolean("item_3", false)
            )
        }
    }

    fun toggleRoutineItem(index: Int) {
        try {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        } catch (_: Exception) {}
        val updated = checkedStates.toMutableList()
        updated[index] = !updated[index]
        checkedStates = updated
        routinePrefs.edit().putBoolean("item_$index", updated[index]).apply()
    }

    // WhatsApp Sabah Raporu Paylaşımı
    fun shareMorningCockpitOnWhatsApp() {
        val sb = StringBuilder()
        sb.append("📋 *GÜNLÜK SABAH MAĞAZA AÇILIŞ VE KONTROL RAPORU*\n")
        sb.append("🗓 *Tarih:* ").append(SafeDateFormatter.numericDateTime(System.currentTimeMillis())).append("\n")
        sb.append("👤 *Sorumlu:* ").append(currentUser?.fullName ?: "Mağaza Sorumlusu").append(" (").append(currentUser?.roleTitle ?: "MS").append(")\n\n")

        sb.append("🚨 *OPERASYONEL DURUM:*\n")
        if (hasExpired) {
            sb.append("🔴 *Raftan Çekilecekler (Tarihi Geçen / Bugün):* $expiredVariety Çeşit • $expiredTotalStock Adet (Acil Müdahale!)\n")
        } else {
            sb.append("✅ *Raftan Çekilecek Ürün Yok* (Tarihi geçen ürün bulunmuyor)\n")
        }
        sb.append("🟠 *Sıcak Satış (Kritik 1-7 Gün):* $criticalVariety Çeşit • $criticalTotalStock Adet\n")
        sb.append("🟡 *Yakın Takip (8-15 Gün Kalanlar):* $soonVariety Çeşit • $soonTotalStock Adet\n\n")

        sb.append("📦 *DEVREDEN & BEKLEYEN İŞLER:*\n")
        if (pendingAdetselCount > 0) {
            sb.append("⚠️ *Adetsel Sayım:* $pendingAdetselCount kalem sayım tamamlanmayı bekliyor.\n")
        } else {
            sb.append("✅ *Adetsel Sayım:* Bekleyen sayım görevi yok, liste güncel.\n")
        }

        when {
            rejectedDepoRecords.isNotEmpty() -> {
                sb.append("🚨 *Depo İade Alarmı:* ${rejectedDepoRecords.size} kayıt onaylanmadı (Depo Reddi).\n")
            }
            missingDocDepoRecords.isNotEmpty() -> {
                sb.append("⚠️ *Depo İade Alarmı:* ${missingDocDepoRecords.size} kayıtta eksik irsaliye belgesi var.\n")
            }
            ongoingDepoRecords.isNotEmpty() -> {
                sb.append("📦 *Depo İade Takibi:* ${ongoingDepoRecords.size} kayıt süreçte (${ongoingDepoRecords.first().redNedeni}).\n")
            }
            else -> {
                sb.append("✅ *Depo İade:* Açık iade evrakı bulunmuyor.\n")
            }
        }

        val completedRoutine = checkedStates.count { it }
        sb.append("\n📝 *AÇILIŞ RUTİNİ TAMAMLANMA:* $completedRoutine/4\n")
        routineItems.forEachIndexed { i, item ->
            val mark = if (checkedStates[i]) "✅" else "⬜"
            sb.append("$mark $item\n")
        }

        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, sb.toString())
                setPackage("com.whatsapp")
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, sb.toString())
                }
                context.startActivity(Intent.createChooser(shareIntent, "Sabah Raporunu Paylaş"))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, "Paylaşım için uygun uygulama bulunamadı.", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(context, "Rapor paylaşılamadı.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
            .testTag("dashboard_screen_root"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // =====================================================================
        // 0. KURUMSAL YÖNETİCİ ÖZET BANDI (SLATE900 HERO STRIP)
        // =====================================================================
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Slate900,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "GÜNLÜK OPERASYON ÖZETİ",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = TurquoisePrimary,
                                letterSpacing = 0.8.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = currentUser?.fullName?.takeIf { it.isNotBlank() } ?: "Mağaza Kontrol Paneli",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                letterSpacing = (-0.2).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = formattedToday,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.92f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeroSummaryStat(
                            label = "Raftan Çek",
                            value = expiredVariety.toString(),
                            dotColor = if (expiredVariety > 0) ExpiredRed else EmeraldSuccess,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onFilterSelectAndNavigate(ProductFilter.EXPIRED) }
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(28.dp)
                                .background(Color.White.copy(alpha = 0.12f))
                        )
                        HeroSummaryStat(
                            label = "Kritik (1-7g)",
                            value = criticalVariety.toString(),
                            dotColor = if (criticalVariety > 0) CriticalOrange else EmeraldSuccess,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onFilterSelectAndNavigate(ProductFilter.CRITICAL) }
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(28.dp)
                                .background(Color.White.copy(alpha = 0.12f))
                        )
                        HeroSummaryStat(
                            label = "Bekleyen İş",
                            value = pendingTaskTotal.toString(),
                            dotColor = if (pendingTaskTotal > 0) CriticalOrange else EmeraldSuccess,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    if (pendingAdetselCount > 0) onQuickActionClick("adetsel")
                                    else onQuickActionClick("takip")
                                }
                        )
                    }
                }
            }
        }

        // =====================================================================
        // 1. DİNAMİK VE OTOMATİK SOLA AKAN ACİL ÜRÜN VİTRİNİ (HORIZONTAL PAGER)
        // =====================================================================
        item {
            com.example.ui.screens.dashboard.UrgentProductsCarousel(
                urgentProducts = urgentProducts,
                todayMidnight = todayMidnight,
                onProductClick = onProductClick,
                onViewAllClick = { onFilterSelectAndNavigate(ProductFilter.URGENT_0_TO_7) },
                onAddProductClick = { onQuickActionClick("add_product") }
            )
        }

        // =====================================================================
        // 2. SABAH OPERASYON GÖREVLERİ + ANALİZ & ENVANTER HIZLI ERİŞİM
        // =====================================================================
        item {
            com.example.ui.screens.dashboard.MorningOperationCardsSection(
                expiredVariety = expiredVariety,
                expiredTotalStock = expiredTotalStock,
                criticalVariety = criticalVariety,
                criticalTotalStock = criticalTotalStock,
                soonVariety = soonVariety,
                soonTotalStock = soonTotalStock,
                onFilterSelectAndNavigate = onFilterSelectAndNavigate,
                onAnalyticsClick = { onQuickActionClick("analytics") },
                onInventoryTrackingClick = { onQuickActionClick("envanter") }
            )
        }

        // =====================================================================
        // 3. OPERASYONEL DURUM (Adetsel Sayım & Depo İade Takibi)
        // =====================================================================
        item {
            val isDepoRedAlert = rejectedDepoRecords.isNotEmpty() || missingDocDepoRecords.isNotEmpty()
            val hasOngoingDepo = ongoingDepoRecords.isNotEmpty()
            val hasAnyDepoAction = isDepoRedAlert || hasOngoingDepo

            val depoStatusText = when {
                rejectedDepoRecords.isNotEmpty() -> "${rejectedDepoRecords.size} Reddedildi"
                missingDocDepoRecords.isNotEmpty() -> "${missingDocDepoRecords.size} Eksik Belge"
                ongoingDepoRecords.isNotEmpty() -> "${ongoingDepoRecords.size} Süreçte"
                else -> "Açık Evrak Yok"
            }

            val depoAccentColor = when {
                isDepoRedAlert -> ExpiredRed
                hasOngoingDepo -> CriticalOrange
                else -> EmeraldSuccess
            }
            val depoPillBg = when {
                isDepoRedAlert -> ExpiredRedContainer
                hasOngoingDepo -> CriticalOrangeContainer
                else -> NormalGreenContainer
            }
            val depoTextColor = when {
                isDepoRedAlert -> ExpiredRedDark
                hasOngoingDepo -> CriticalOrangeDark
                else -> NormalGreenDark
            }

            val adetselHasPending = pendingAdetselCount > 0
            val adetselAccentColor = if (adetselHasPending) CriticalOrange else EmeraldSuccess
            val adetselPillBg = if (adetselHasPending) CriticalOrangeContainer else NormalGreenContainer
            val adetselTextColor = if (adetselHasPending) CriticalOrangeDark else NormalGreenDark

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
                            .background(Slate900)
                    )
                    Text(
                        text = "Operasyonel Durum",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Slate900,
                        letterSpacing = (-0.2).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CorporateStatusCard(
                        title = "Adetsel Sayım",
                        statusText = if (adetselHasPending) "$pendingAdetselCount Bekleyen" else "Güncel",
                        accentColor = adetselAccentColor,
                        pillBgColor = adetselPillBg,
                        pillTextColor = adetselTextColor,
                        icon = if (adetselHasPending) Icons.Outlined.AssignmentLate else Icons.Outlined.CheckCircle,
                        onClick = { onQuickActionClick("adetsel") },
                        modifier = Modifier.weight(1f)
                    )

                    CorporateStatusCard(
                        title = "Depo İade",
                        statusText = depoStatusText,
                        accentColor = depoAccentColor,
                        pillBgColor = depoPillBg,
                        pillTextColor = depoTextColor,
                        icon = if (hasAnyDepoAction) Icons.Outlined.LocalShipping else Icons.Outlined.CheckCircle,
                        onClick = { onQuickActionClick("takip") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // =====================================================================
        // 4. SABAH AÇILIŞ RUTİNİ (GÜNLÜK HIZLI CHECKLIST)
        // =====================================================================
        item {
            com.example.ui.screens.dashboard.MorningOpeningRoutineCard(
                routineItems = routineItems,
                checkedStates = checkedStates,
                onToggleRoutineItem = { toggleRoutineItem(it) }
            )
        }

        // =====================================================================
        // 5. KURUMSAL WHATSAPP VARDİYA RAPORU PAYLAŞ BUTONU
        // =====================================================================
        item {
            Surface(
                onClick = { shareMorningCockpitOnWhatsApp() },
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF15803D),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Vardiya Raporu Paylaş",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 0.1.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroSummaryStat(
    label: String,
    value: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = value,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            letterSpacing = (-0.3).sp,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CorporateStatusCard(
    title: String,
    statusText: String,
    accentColor: Color,
    pillBgColor: Color,
    pillTextColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Slate200),
        shadowElevation = 1.dp,
        modifier = modifier.defaultMinSize(minHeight = 68.dp)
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
                    .background(accentColor)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(pillBgColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Slate400,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Slate900,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 16.sp
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = pillBgColor
                    ) {
                        Text(
                            text = statusText,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = pillTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}
