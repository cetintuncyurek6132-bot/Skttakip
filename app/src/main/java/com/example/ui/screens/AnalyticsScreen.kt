package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.testTag
import com.example.data.InventoryAuditEntity
import com.example.data.Product
import com.example.data.StockLog
import com.example.ui.components.AutoSizeMetricText
import com.example.ui.theme.*
import com.example.util.rememberTodayMidnight
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

internal data class SktBarItem(
    val title: String,
    val shortLabel: String,
    val count: Int,
    val color: Color
)

internal data class RankedProductStat(
    val barcode: String,
    val name: String,
    val quantity: Int
)

internal data class FireAnalyticsSummary(
    val totalSoldQty: Int,
    val totalFiredQty: Int,
    val prevSoldQty: Int,
    val prevFiredQty: Int,
    val soldTrendBadgeText: String,
    val fireTrendBadgeText: String,
    val totalBatchCount: Int,
    val savedRevenue: Double,
    val fireLossCost: Double,
    val topSoldProducts: List<RankedProductStat>,
    val topFiredProducts: List<RankedProductStat>
)

private fun normalizeAnalyticsBarcodeKey(rawCode: String): String {
    val trimmed = rawCode.trim()
    if (trimmed.isBlank() || trimmed.startsWith("NO_BARCODE_", ignoreCase = true)) return ""
    val digits = trimmed.filter { it.isDigit() }
    return if (digits.isNotEmpty() && digits.length == trimmed.length) {
        digits.trimStart('0').ifEmpty { "0" }
    } else {
        trimmed.lowercase(Locale.ROOT)
    }
}

internal fun resolveAnalyticsMatchingProduct(
    products: List<Product>,
    barcode: String,
    productName: String
): Product? {
    val cleanBarcode = barcode.trim()
    val normBarcodeKey = normalizeAnalyticsBarcodeKey(cleanBarcode)
    val cleanName = productName.trim()
    val activeProducts = products.filter { !it.isDeleted }
    val pool = activeProducts.ifEmpty { products }

    return pool.firstOrNull { p ->
        normBarcodeKey.isNotEmpty() && (
            p.barkod.trim().equals(cleanBarcode, ignoreCase = true) ||
                p.urunKodu.trim().equals(cleanBarcode, ignoreCase = true) ||
                normalizeAnalyticsBarcodeKey(p.barkod) == normBarcodeKey ||
                normalizeAnalyticsBarcodeKey(p.urunKodu) == normBarcodeKey
            )
    } ?: pool.firstOrNull { p ->
        cleanName.isNotBlank() && p.urunAdi.trim().equals(cleanName, ignoreCase = true)
    } ?: pool.firstOrNull { p ->
        cleanName.isNotBlank() && (
            p.urunAdi.contains(cleanName, ignoreCase = true) ||
                cleanName.contains(p.urunAdi.trim(), ignoreCase = true)
            )
    }
}

internal fun computeFireAnalyticsSummary(
    products: List<Product>,
    stockLogs: List<StockLog>,
    selectedDays: Int,
    todayMidnight: Long
): FireAnalyticsSummary {
    val cutoffTime = todayMidnight - (selectedDays * 86400000L)
    val previousCutoffTime = cutoffTime - (selectedDays * 86400000L)

    val periodLogs = stockLogs.filter { it.timestamp >= cutoffTime }
    val previousPeriodLogs = stockLogs.filter { it.timestamp in previousCutoffTime until cutoffTime }

    val totalSoldQty = periodLogs.filter { it.actionType == "SATIS" }.sumOf { maxOf(0, it.quantity) }
    val totalFiredQty = periodLogs.filter { it.actionType == "FIRE" }.sumOf { maxOf(0, it.quantity) }
    val prevSoldQty = previousPeriodLogs.filter { it.actionType == "SATIS" }.sumOf { maxOf(0, it.quantity) }
    val prevFiredQty = previousPeriodLogs.filter { it.actionType == "FIRE" }.sumOf { maxOf(0, it.quantity) }

    val soldTrendBadgeText = when {
        prevSoldQty > 0 -> {
            val pct = (((totalSoldQty - prevSoldQty).toDouble() / prevSoldQty.toDouble()) * 100.0).roundToInt()
            when {
                pct > 0 -> "↑ %$pct"
                pct < 0 -> "↓ %${abs(pct)}"
                else -> "%0"
            }
        }
        totalSoldQty > 0 -> "Yeni"
        else -> "%0"
    }

    val fireTrendBadgeText = when {
        prevFiredQty > 0 -> {
            val pct = (((totalFiredQty - prevFiredQty).toDouble() / prevFiredQty.toDouble()) * 100.0).roundToInt()
            when {
                pct > 0 -> "↑ %$pct"
                pct < 0 -> "↓ %${abs(pct)}"
                else -> "%0"
            }
        }
        totalFiredQty > 0 -> "Yeni"
        else -> "%0"
    }

    val trLocale = Locale.forLanguageTag("tr-TR")
    val totalBatchCount = products
        .filter { !it.isDeleted && it.stokAdedi > 0 && it.sktTarihi > 0L }
        .distinctBy {
            val normCode = normalizeAnalyticsBarcodeKey(it.barkod)
            val key = if (normCode.isNotEmpty()) {
                "B:$normCode"
            } else {
                "N:${it.urunAdi.trim().lowercase(trLocale)}"
            }
            "${key}_${it.sktTarihi}"
        }.size
    val priceByBarcode = HashMap<String, Double>()
    val priceByNormalizedCode = HashMap<String, Double>()
    val priceByName = HashMap<String, Double>()

    // Silinmiş kayıtlar aktif ürün fiyatını ezmesin diye önce silinmiş, sonra aktif ürünler işlenir
    products.sortedBy { if (it.isDeleted) 0 else 1 }.forEach { prod ->
        val price = prod.fiyat?.takeIf { it > 0.0 } ?: 0.0
        if (price > 0.0) {
            if (prod.barkod.isNotBlank() && !prod.barkod.startsWith("NO_BARCODE_", ignoreCase = true)) {
                priceByBarcode[prod.barkod.trim().lowercase(Locale.ROOT)] = price
                val normKey = normalizeAnalyticsBarcodeKey(prod.barkod)
                if (normKey.isNotEmpty()) priceByNormalizedCode[normKey] = price
            }
            if (prod.urunKodu.isNotBlank()) {
                priceByBarcode[prod.urunKodu.trim().lowercase(Locale.ROOT)] = price
                val normKey = normalizeAnalyticsBarcodeKey(prod.urunKodu)
                if (normKey.isNotEmpty()) priceByNormalizedCode[normKey] = price
            }
            if (prod.urunAdi.isNotBlank()) {
                priceByName[prod.urunAdi.trim().lowercase(trLocale)] = price
            }
        }
    }

    fun resolveUnitPrice(log: StockLog): Double {
        val bKey = log.barcode.trim().lowercase(Locale.ROOT)
        if (bKey.isNotBlank() && !bKey.startsWith("no_barcode_")) {
            priceByBarcode[bKey]?.let { return it }
            val normKey = normalizeAnalyticsBarcodeKey(log.barcode)
            if (normKey.isNotEmpty()) {
                priceByNormalizedCode[normKey]?.let { return it }
            }
        }
        val nKey = log.productName.trim().lowercase(trLocale)
        if (nKey.isNotBlank()) {
            priceByName[nKey]?.let { return it }
        }
        return 0.0
    }

    var totalSaved = 0.0
    var totalFireCost = 0.0
    periodLogs.forEach { log ->
        val qty = maxOf(0, log.quantity)
        if (qty > 0) {
            val unitPrice = resolveUnitPrice(log)
            when (log.actionType) {
                "SATIS" -> totalSaved += qty * unitPrice
                "FIRE" -> totalFireCost += qty * unitPrice
            }
        }
    }

    fun groupAndRankLogs(actionType: String): List<RankedProductStat> {
        return periodLogs.filter { it.actionType == actionType && it.quantity > 0 }
            .groupBy { log ->
                val rawBarcode = log.barcode.trim()
                val normBarcode = if (rawBarcode.startsWith("NO_BARCODE_", ignoreCase = true)) {
                    ""
                } else {
                    normalizeAnalyticsBarcodeKey(rawBarcode)
                }
                if (normBarcode.isNotEmpty()) {
                    "B:$normBarcode"
                } else {
                    "N:${log.productName.trim().lowercase(trLocale)}"
                }
            }
            .map { (_, logs) ->
                val bestBarcode = logs.firstOrNull {
                    it.barcode.isNotBlank() && !it.barcode.startsWith("NO_BARCODE_", ignoreCase = true)
                }?.barcode?.trim().orEmpty()
                val bestName = logs.firstOrNull { it.productName.isNotBlank() }
                    ?.productName?.trim().orEmpty().ifBlank { "Bilinmeyen" }
                RankedProductStat(
                    barcode = bestBarcode,
                    name = bestName,
                    quantity = logs.sumOf { maxOf(0, it.quantity) }
                )
            }
            .sortedByDescending { it.quantity }
            .take(5)
    }

    return FireAnalyticsSummary(
        totalSoldQty = totalSoldQty,
        totalFiredQty = totalFiredQty,
        prevSoldQty = prevSoldQty,
        prevFiredQty = prevFiredQty,
        soldTrendBadgeText = soldTrendBadgeText,
        fireTrendBadgeText = fireTrendBadgeText,
        totalBatchCount = totalBatchCount,
        savedRevenue = totalSaved,
        fireLossCost = totalFireCost,
        topSoldProducts = groupAndRankLogs("SATIS"),
        topFiredProducts = groupAndRankLogs("FIRE")
    )
}

internal fun formatTurkishCurrency(amount: Double): String {
    val safeAmount = if (amount.isNaN() || amount.isInfinite() || amount < 0.0) 0.0 else amount
    return com.example.util.TurkishFormat.formatIntegerTl(safeAmount)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    products: List<Product>,
    stockLogs: List<StockLog> = emptyList(),
    revenueAudits: List<InventoryAuditEntity> = emptyList(),
    continuousAudits: List<InventoryAuditEntity> = emptyList(),
    onProductClick: (Product) -> Unit = {},
    onApplyYellowTag: (Product) -> Unit = {},
    onDeleteRevenueAudit: (InventoryAuditEntity) -> Unit = {},
    onNavigateToInventory: () -> Unit = {},
    onBackClick: () -> Unit
) {
    BackHandler { onBackClick() }
    val context = LocalContext.current
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) } // 0 = Ciro (varsayılan), 1 = Fire

    // Zaman filtresi (7, 30, 60 gün)
    var selectedDays by rememberSaveable { mutableIntStateOf(30) }
    val todayMidnight by rememberTodayMidnight()

    val fireSummary = remember(products, stockLogs, selectedDays, todayMidnight) {
        computeFireAnalyticsSummary(
            products = products,
            stockLogs = stockLogs,
            selectedDays = selectedDays,
            todayMidnight = todayMidnight
        )
    }
    val totalSoldQty = fireSummary.totalSoldQty
    val totalFiredQty = fireSummary.totalFiredQty
    val soldTrendBadgeText = fireSummary.soldTrendBadgeText
    val fireTrendBadgeText = fireSummary.fireTrendBadgeText
    val totalBatchCount = fireSummary.totalBatchCount
    val savedRevenue = fireSummary.savedRevenue
    val fireLossCost = fireSummary.fireLossCost
    val topSoldProducts = fireSummary.topSoldProducts
    val topFiredProducts = fireSummary.topFiredProducts

    val findMatchingProduct: (String, String) -> Product? = remember(products) {
        { barcode, productName ->
            resolveAnalyticsMatchingProduct(products, barcode, productName)
        }
    }

    // Yaklaşan SKT Dağılımı (Zaman filtrelerinden bağımsız, anlık durum)
    val sktDistribution = remember(products, todayMidnight) {
        val activeWithSkt = products.filter { !it.isDeleted && it.stokAdedi > 0 && it.sktTarihi > 0L }

        val trLocale = Locale.forLanguageTag("tr-TR")
        fun countVarieties(list: List<Product>): Int {
            return list.distinctBy {
                val normCode = normalizeAnalyticsBarcodeKey(it.barkod)
                if (normCode.isNotEmpty()) {
                    "B:$normCode"
                } else {
                    "N:${it.urunAdi.trim().lowercase(trLocale)}"
                }
            }.size
        }

        val expired = countVarieties(activeWithSkt.filter { it.getRemainingDays(todayMidnight) < 0L })
        val days0to3 = countVarieties(activeWithSkt.filter { it.getRemainingDays(todayMidnight) in 0L..3L })
        val days4to7 = countVarieties(activeWithSkt.filter { it.getRemainingDays(todayMidnight) in 4L..7L })
        val days8to15 = countVarieties(activeWithSkt.filter { it.getRemainingDays(todayMidnight) in 8L..15L })
        val days16to30 = countVarieties(activeWithSkt.filter { it.getRemainingDays(todayMidnight) in 16L..30L })
        val days30plus = countVarieties(activeWithSkt.filter {
            val d = it.getRemainingDays(todayMidnight)
            d in 31L..9998L
        })

        listOf(
            SktBarItem("Süresi Geçen", "Geçen", expired, Color(0xFFEF4444)),
            SktBarItem("0-3 Gün", "0-3 G", days0to3, Color(0xFFF97316)),
            SktBarItem("4-7 Gün", "4-7 G", days4to7, Color(0xFFF59E0B)),
            SktBarItem("8-15 Gün", "8-15 G", days8to15, Color(0xFFEAB308)),
            SktBarItem("16-30 Gün", "16-30 G", days16to30, Color(0xFF06B6D4)),
            SktBarItem("30+ Gün", "30+ G", days30plus, Color(0xFF10B981))
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(Slate50)) {
        // ÜST BAR VE SEKME YAPISI (Ciro / Fire)
        Surface(color = Color.White, shadowElevation = 0.dp) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onBackClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Slate50,
                            border = BorderStroke(1.dp, Slate200),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Geri",
                                    tint = Slate900,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Satış ve Fire Analizi",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.2).sp,
                            color = Slate900,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Günlük satış hızı ve fire performansı",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Slate700.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onNavigateToInventory,
                        modifier = Modifier.testTag("analytics_to_inventory_button")
                    ) {
                        Surface(
                            modifier = Modifier.size(38.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = Slate50,
                            border = BorderStroke(1.dp, Slate200)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Inventory2,
                                    contentDescription = "Envanter Takibine Git",
                                    tint = Slate900,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                TabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = Color.White,
                    contentColor = TurquoiseDark,
                    indicator = { tabPositions ->
                        if (selectedTabIndex < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier
                                    .tabIndicatorOffset(tabPositions[selectedTabIndex])
                                    .padding(horizontal = 24.dp),
                                height = 3.dp,
                                color = TurquoiseDark
                            )
                        }
                    },
                    divider = {
                        HorizontalDivider(color = Slate200)
                    }
                ) {
                    Tab(
                        selected = selectedTabIndex == 0,
                        onClick = { selectedTabIndex = 0 },
                        modifier = Modifier.testTag("analytics_tab_ciro"),
                        selectedContentColor = Slate900,
                        unselectedContentColor = Slate700.copy(alpha = 0.65f),
                        text = {
                            Text(
                                text = "Ciro",
                                fontSize = 13.5.sp,
                                fontWeight = if (selectedTabIndex == 0) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                        }
                    )
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = { selectedTabIndex = 1 },
                        modifier = Modifier.testTag("analytics_tab_fire"),
                        selectedContentColor = Slate900,
                        unselectedContentColor = Slate700.copy(alpha = 0.65f),
                        text = {
                            Text(
                                text = "Fire",
                                fontSize = 13.5.sp,
                                fontWeight = if (selectedTabIndex == 1) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                        }
                    )
                }
            }
        }

        if (selectedTabIndex == 0) {
            RevenueAnalyticsTabContent(
                revenueAudits = revenueAudits,
                continuousAudits = continuousAudits,
                onDeleteRevenueAudit = onDeleteRevenueAudit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // TARİH FİLTRELERİ (Kurumsal Segmented Container)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = Slate100,
                    border = BorderStroke(1.dp, Slate200)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(7, 30, 60).forEach { days ->
                            val isSelected = selectedDays == days
                            Surface(
                                onClick = { selectedDays = days },
                                shape = RoundedCornerShape(9.dp),
                                color = if (isSelected) Color.White else Color.Transparent,
                                shadowElevation = if (isSelected) 1.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("fire_filter_${days}_days")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        "Son $days Gün",
                                        color = if (isSelected) Slate900 else Slate700.copy(alpha = 0.78f),
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 1. ÖZET KARTLARI (3 KURUMSAL BEYAZ KART: Satılan, Fire Edilen, Toplam Parti)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Kutu 1: Satılan
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Slate200),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .background(Color(0xFF16A34A))
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 9.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Satılan",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF166534),
                                        maxLines = 1
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFFDCFCE7),
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.ShoppingCart,
                                                contentDescription = null,
                                                tint = Color(0xFF16A34A),
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(7.dp))
                                Text(
                                    "$totalSoldQty",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Slate900,
                                    maxLines = 1,
                                    modifier = Modifier.testTag("fire_kpi_sold_qty")
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Adet",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Slate700.copy(alpha = 0.72f)
                                    )
                                    val soldBadgeBg = when {
                                        soldTrendBadgeText.startsWith("↑") -> Color(0xFF16A34A).copy(alpha = 0.13f)
                                        soldTrendBadgeText.startsWith("↓") -> Color(0xFFDC2626).copy(alpha = 0.13f)
                                        soldTrendBadgeText == "Yeni" -> TurquoisePrimary.copy(alpha = 0.15f)
                                        else -> Slate100
                                    }
                                    val soldBadgeTextColor = when {
                                        soldTrendBadgeText.startsWith("↑") -> Color(0xFF15803D)
                                        soldTrendBadgeText.startsWith("↓") -> Color(0xFFB91C1C)
                                        soldTrendBadgeText == "Yeni" -> TurquoiseDark
                                        else -> Slate700
                                    }
                                    Surface(
                                        color = soldBadgeBg,
                                        shape = RoundedCornerShape(5.dp)
                                    ) {
                                        Text(
                                            text = soldTrendBadgeText,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = soldBadgeTextColor,
                                            modifier = Modifier
                                                .padding(horizontal = 5.dp, vertical = 1.5.dp)
                                                .testTag("fire_sold_trend_badge")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Kutu 2: Fire Edilen
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Slate200),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .background(Color(0xFFDC2626))
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 9.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Fire",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF991B1B),
                                        maxLines = 1
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFFFEE2E2),
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = Color(0xFFDC2626),
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(7.dp))
                                Text(
                                    "$totalFiredQty",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Slate900,
                                    maxLines = 1,
                                    modifier = Modifier.testTag("fire_kpi_fired_qty")
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Adet",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Slate700.copy(alpha = 0.72f)
                                    )
                                    val fireBadgeBg = when {
                                        fireTrendBadgeText.startsWith("↓") -> Color(0xFF16A34A).copy(alpha = 0.13f)
                                        fireTrendBadgeText.startsWith("↑") -> Color(0xFFDC2626).copy(alpha = 0.13f)
                                        fireTrendBadgeText == "Yeni" -> TurquoisePrimary.copy(alpha = 0.15f)
                                        else -> Slate100
                                    }
                                    val fireBadgeTextColor = when {
                                        fireTrendBadgeText.startsWith("↓") -> Color(0xFF15803D)
                                        fireTrendBadgeText.startsWith("↑") -> Color(0xFFB91C1C)
                                        fireTrendBadgeText == "Yeni" -> TurquoiseDark
                                        else -> Slate700
                                    }
                                    Surface(
                                        color = fireBadgeBg,
                                        shape = RoundedCornerShape(5.dp)
                                    ) {
                                        Text(
                                            text = fireTrendBadgeText,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = fireBadgeTextColor,
                                            modifier = Modifier
                                                .padding(horizontal = 5.dp, vertical = 1.5.dp)
                                                .testTag("fire_loss_trend_badge")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Kutu 3: Toplam Parti
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Slate200),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .background(Color(0xFF2563EB))
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 9.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Parti",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1E40AF),
                                        maxLines = 1
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFFDBEAFE),
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Inventory2,
                                                contentDescription = null,
                                                tint = Color(0xFF2563EB),
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(7.dp))
                                Text(
                                    "$totalBatchCount",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Slate900,
                                    maxLines = 1
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Çeşit",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Slate700.copy(alpha = 0.72f)
                                    )
                                    Surface(
                                        color = Color(0xFF2563EB).copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(5.dp)
                                    ) {
                                        Text(
                                            text = "Aktif",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1D4ED8),
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. FİNANSAL CİRO & FİRE ŞERİDİ (Taşmasız dikey yerleşim)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Slate200),
                    shadowElevation = 1.5.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Sol: Kurtarılan Ciro
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xFFDCFCE7)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = "Kurtarılan Ciro",
                                    tint = Color(0xFF16A34A),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Kurtarılan Ciro",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Slate700.copy(alpha = 0.78f),
                                    maxLines = 1
                                )
                                AutoSizeMetricText(
                                    text = formatTurkishCurrency(savedRevenue),
                                    maxFontSize = 15.sp,
                                    minFontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF15803D),
                                    modifier = Modifier.testTag("fire_saved_revenue_text")
                                )
                            }
                        }

                        // Orta Ayırıcı Çizgi
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 10.dp)
                                .width(1.dp)
                                .fillMaxHeight()
                                .padding(vertical = 2.dp)
                                .background(Slate200)
                        )

                        // Sağ: Fire Zararı
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xFFFEE2E2)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteSweep,
                                    contentDescription = "Fire Zararı",
                                    tint = Color(0xFFDC2626),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Fire Zararı",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Slate700.copy(alpha = 0.78f),
                                    maxLines = 1
                                )
                                AutoSizeMetricText(
                                    text = formatTurkishCurrency(fireLossCost),
                                    maxFontSize = 15.sp,
                                    minFontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFFB91C1C),
                                    modifier = Modifier.testTag("fire_loss_cost_text")
                                )
                            }
                        }
                    }
                }
            }

            // 3. YAKLAŞAN SKT DAĞILIMI ÇUBUK GRAFİĞİ (ANLIK DURUM)
            item {
                val totalSktVarieties = remember(sktDistribution) {
                    sktDistribution.sumOf { it.count }
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Slate200),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Yaklaşan SKT Dağılımı",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = Slate900
                                )
                                Text(
                                    "Kalan gün vadelerine göre anlık çeşit dağılımı",
                                    fontSize = 11.sp,
                                    color = Slate700.copy(alpha = 0.72f)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Slate100,
                                border = BorderStroke(0.8.dp, Slate200)
                            ) {
                                Text(
                                    text = "$totalSktVarieties Çeşit",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Slate700,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        val maxCount = remember(sktDistribution) {
                            maxOf(1, sktDistribution.maxOfOrNull { it.count } ?: 1)
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(136.dp)
                        ) {
                            // İnce yatay kılavuz çizgileri
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(86.dp)
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 22.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                repeat(3) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(Slate100)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                sktDistribution.forEach { item ->
                                    val heightFraction = if (item.count > 0) {
                                        maxOf(0.10f, item.count.toFloat() / maxCount.toFloat())
                                    } else {
                                        0f
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Bottom
                                    ) {
                                        Text(
                                            text = "${item.count}",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (item.count > 0) item.color else Slate400
                                        )
                                        Spacer(modifier = Modifier.height(5.dp))
                                        Box(
                                            modifier = Modifier
                                                .width(26.dp)
                                                .height(84.dp)
                                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                                .background(Slate100.copy(alpha = 0.7f)),
                                            contentAlignment = Alignment.BottomCenter
                                        ) {
                                            if (heightFraction > 0f) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .fillMaxHeight(heightFraction)
                                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                                        .background(item.color)
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(3.dp)
                                                        .background(Slate200)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = item.shortLabel,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Slate700,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. EN ÇOK SATAN ÜRÜNLER
            item {
                val maxSoldQty = remember(topSoldProducts) {
                    maxOf(1, topSoldProducts.maxOfOrNull { it.quantity } ?: 1)
                }
                val topSoldName = topSoldProducts.firstOrNull()?.name ?: "Veri yok"

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Slate200),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "En Çok Satan Ürünler",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = Slate900
                            )
                            Surface(
                                color = Color(0xFFDCFCE7),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "Satış Liderleri",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF15803D),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))

                        if (topSoldProducts.isNotEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFF0FDFA),
                                border = BorderStroke(0.8.dp, TurquoisePrimary.copy(alpha = 0.28f))
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = TurquoiseDark)) {
                                            append("Öne Çıkan: ")
                                        }
                                        append("Seçili dönemde en hızlı satan ürün ")
                                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Slate900)) {
                                            append(topSoldName)
                                        }
                                        append(" oldu.")
                                    },
                                    fontSize = 11.5.sp,
                                    color = Slate700,
                                    lineHeight = 16.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                        }

                        if (topSoldProducts.isEmpty()) {
                            Text("Henüz satış kaydı yok.", fontSize = 12.sp, color = Slate400)
                        } else {
                            topSoldProducts.forEachIndexed { index, item ->
                                if (index > 0) {
                                    HorizontalDivider(color = Slate100, thickness = 0.8.dp)
                                }
                                val initialLetter = item.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "Ü"
                                val barFraction = (item.quantity.toFloat() / maxSoldQty.toFloat()).coerceIn(0.06f, 1f)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            val matchedProduct = findMatchingProduct(item.barcode, item.name)
                                            if (matchedProduct != null) {
                                                onProductClick(matchedProduct)
                                            } else {
                                                Toast.makeText(context, "Ürün detayı bulunamadı", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(Color(0xFFCCFBF1)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = initialLetter,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp,
                                            color = Color(0xFF0F766E)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "${index + 1}.",
                                                fontWeight = FontWeight.Bold,
                                                color = TurquoiseDark,
                                                fontSize = 12.5.sp,
                                                modifier = Modifier.width(20.dp)
                                            )
                                            Text(
                                                item.name,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Slate900,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(Slate100)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(barFraction)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(99.dp))
                                                    .background(Color(0xFF16A34A))
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))
                                    Surface(color = Color(0xFFF0FDF4), shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            "${item.quantity} Adet",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF15803D),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. EN ÇOK FİRE VERİLENLER
            item {
                val maxFiredQty = remember(topFiredProducts) {
                    maxOf(1, topFiredProducts.maxOfOrNull { it.quantity } ?: 1)
                }
                val topFiredName = topFiredProducts.firstOrNull()?.name ?: "Veri yok"

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Slate200),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "En Çok Fire Verilenler",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = Slate900
                            )
                            Surface(
                                color = Color(0xFFFEE2E2),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "Öncelikli Kontrol",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ExpiredRedDark,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = if (topFiredProducts.isNotEmpty()) Color(0xFFFEF2F2) else Color(0xFFF0FDF4),
                            border = BorderStroke(
                                0.8.dp,
                                if (topFiredProducts.isNotEmpty()) Color(0xFFFECACA) else Color(0xFFBBF7D0)
                            )
                        ) {
                            Text(
                                text = buildAnnotatedString {
                                    if (topFiredProducts.isNotEmpty()) {
                                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = ExpiredRedDark)) {
                                            append("Aksiyon Önerisi: ")
                                        }
                                        append("En yüksek fire ")
                                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Slate900)) {
                                            append(topFiredName)
                                        }
                                        append(" ürününde; sipariş adedini gözden geçirin.")
                                    } else {
                                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = NormalGreenDark)) {
                                            append("Durum İyi: ")
                                        }
                                        append("Bu dönemde fire kaydı bulunmuyor, raf rotasyonu sağlıklı.")
                                    }
                                },
                                fontSize = 11.5.sp,
                                color = Slate700,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        if (topFiredProducts.isEmpty()) {
                            Text("Henüz fire kaydı yok.", fontSize = 12.sp, color = Slate400)
                        } else {
                            topFiredProducts.forEachIndexed { index, item ->
                                if (index > 0) {
                                    HorizontalDivider(color = Slate100, thickness = 0.8.dp)
                                }
                                val initialLetter = item.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "F"
                                val barFraction = (item.quantity.toFloat() / maxFiredQty.toFloat()).coerceIn(0.06f, 1f)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            val matchedProduct = findMatchingProduct(item.barcode, item.name)
                                            if (matchedProduct != null) {
                                                onProductClick(matchedProduct)
                                            } else {
                                                Toast.makeText(context, "Ürün detayı bulunamadı", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(Color(0xFFFFE4E6)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = initialLetter,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp,
                                            color = Color(0xFFBE123C)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "${index + 1}.",
                                                fontWeight = FontWeight.Bold,
                                                color = ExpiredRedDark,
                                                fontSize = 12.5.sp,
                                                modifier = Modifier.width(20.dp)
                                            )
                                            Text(
                                                item.name,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Slate900,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(Slate100)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(barFraction)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(99.dp))
                                                    .background(ExpiredRed)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))
                                    Surface(color = Color(0xFFFEF2F2), shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            "${item.quantity} Adet",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ExpiredRedDark,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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
}
