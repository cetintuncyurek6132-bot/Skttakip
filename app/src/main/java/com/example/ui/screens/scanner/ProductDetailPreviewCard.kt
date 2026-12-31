package com.example.ui.screens.scanner

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Product
import com.example.ui.components.CustomBoxedCalendarDialog
import com.example.ui.screens.DateOcrScannerDialog
import com.example.ui.theme.CriticalOrange
import com.example.ui.theme.CriticalOrangeContainer
import com.example.ui.theme.ExpiredRed
import com.example.ui.theme.ExpiredRedContainer
import com.example.ui.theme.NormalGreen
import com.example.ui.theme.NormalGreenContainer
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoisePrimary
import com.example.util.TurkishFormat
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun ProductDetailPreviewCard(
    product: Product,
    matchingProducts: List<Product> = listOf(product),
    initialSktMillis: Long? = null,
    todayMidnight: Long = com.example.util.getTodayMidnight(),
    onAddSkt: (Product, Long, Int) -> Unit = { _, _, _ -> },
    onDeductStock: (Product, Int, String) -> Unit = { _, _, _ -> },
    onSelectProduct: () -> Unit,
    onEditProduct: ((Product) -> Unit)? = null,
    onStartEditing: () -> Unit = {},
    onClearDetail: () -> Unit = {}
) {
    val context = LocalContext.current
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy", TurkishFormat.LOCALE) }

    val validSktProducts = remember(matchingProducts) {
        matchingProducts.filter { !it.isDeleted && it.sktTarihi > 0L && it.stokAdedi > 0 }.sortedBy { it.sktTarihi }
    }

    val effectiveProduct = remember(product, validSktProducts) {
        validSktProducts.firstOrNull() ?: product
    }

    val totalStock = remember(matchingProducts) {
        matchingProducts.filter { !it.isDeleted }.sumOf { it.stokAdedi.coerceAtLeast(0) }
    }

    var selectedSktMillis by remember(product.barkod, initialSktMillis) {
        mutableStateOf(initialSktMillis ?: (if (product.sktTarihi > 0L) product.sktTarihi else System.currentTimeMillis()))
    }
    var sktAdediStr by remember(product.barkod) { mutableStateOf("1") }
    var isOcrScannerOpen by remember { mutableStateOf(false) }
    var isDatePickerOpen by remember { mutableStateOf(false) }
    var selectedRiskFilter by remember(product.barkod) { mutableStateOf<String?>(null) }

    if (isDatePickerOpen) {
        CustomBoxedCalendarDialog(
            initialDateMillis = selectedSktMillis,
            onDismissRequest = { isDatePickerOpen = false },
            onDateSelected = { selectedMillis ->
                onStartEditing()
                selectedSktMillis = selectedMillis
            }
        )
    }

    val expiredOrNearCount = remember(validSktProducts, todayMidnight) {
        validSktProducts.filter { it.getRemainingDays(todayMidnight) <= 0 }.sumOf { it.stokAdedi }
    }
    val criticalCount = remember(validSktProducts, todayMidnight) {
        validSktProducts.filter { it.getRemainingDays(todayMidnight) in 1..7 }.sumOf { it.stokAdedi }
    }
    val safeCount = remember(validSktProducts, todayMidnight) {
        validSktProducts.filter { it.getRemainingDays(todayMidnight) >= 8 }.sumOf { it.stokAdedi }
    }
    val hasAnyStockBreakdown = (expiredOrNearCount + criticalCount + safeCount) > 0

    val topAccentColor = when {
        expiredOrNearCount > 0 -> ExpiredRed
        criticalCount > 0 -> CriticalOrange
        safeCount > 0 -> NormalGreen
        else -> TurquoiseDark
    }

    val filteredValidSktProducts = remember(validSktProducts, selectedRiskFilter, todayMidnight) {
        val filtered = when (selectedRiskFilter) {
            "EXPIRED" -> validSktProducts.filter { it.getRemainingDays(todayMidnight) <= 0 }
            "CRITICAL" -> validSktProducts.filter { it.getRemainingDays(todayMidnight) in 1..7 }
            "SAFE" -> validSktProducts.filter { it.getRemainingDays(todayMidnight) >= 8 }
            else -> validSktProducts
        }
        filtered.sortedBy { it.sktTarihi }
    }

    if (isOcrScannerOpen) {
        DateOcrScannerDialog(
            onDismiss = { isOcrScannerOpen = false },
            onDateDetected = { dateMillis, _ ->
                selectedSktMillis = dateMillis
                isOcrScannerOpen = false
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(topAccentColor)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header: Product Name + Stock/Price + Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = product.urunAdi,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 20.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val codePart = if (product.urunKodu.isNotBlank()) "Kod: ${product.urunKodu}" else "Barkod: ${product.barkod}"
                            Text(
                                text = "$codePart • Stok: $totalStock ad.",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            product.getFormattedPrice()?.let { formattedPrice ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = TurquoisePrimary.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, TurquoiseDark.copy(alpha = 0.28f))
                                ) {
                                    Text(
                                        text = formattedPrice,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = TurquoiseDark,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onEditProduct != null) {
                            IconButton(onClick = { onEditProduct(effectiveProduct) }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Ürünü Düzenle",
                                    tint = TurquoiseDark,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onClearDetail,
                            modifier = Modifier.testTag("close_preview_detail_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Kapat",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Stock Risk Breakdown Chips (Zero emojis, Material icons, 48.dp touch target)
                if (hasAnyStockBreakdown) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RiskFilterBadge(
                            count = expiredOrNearCount,
                            icon = Icons.Outlined.ErrorOutline,
                            isSelected = selectedRiskFilter == "EXPIRED",
                            accentColor = ExpiredRed,
                            containerColor = ExpiredRedContainer,
                            onClick = {
                                selectedRiskFilter = if (selectedRiskFilter == "EXPIRED") null else "EXPIRED"
                            },
                            modifier = Modifier.weight(1f)
                        )
                        RiskFilterBadge(
                            count = criticalCount,
                            icon = Icons.Outlined.WarningAmber,
                            isSelected = selectedRiskFilter == "CRITICAL",
                            accentColor = CriticalOrange,
                            containerColor = CriticalOrangeContainer,
                            onClick = {
                                selectedRiskFilter = if (selectedRiskFilter == "CRITICAL") null else "CRITICAL"
                            },
                            modifier = Modifier.weight(1f)
                        )
                        RiskFilterBadge(
                            count = safeCount,
                            icon = Icons.Outlined.CheckCircle,
                            isSelected = selectedRiskFilter == "SAFE",
                            accentColor = NormalGreen,
                            containerColor = NormalGreenContainer,
                            onClick = {
                                selectedRiskFilter = if (selectedRiskFilter == "SAFE") null else "SAFE"
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Registered SKT Batches Horizontal Row
                if (filteredValidSktProducts.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (selectedRiskFilter != null) "Filtreli (${filteredValidSktProducts.size}):" else "Partiler (${validSktProducts.size}):",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TurquoiseDark
                        )
                        filteredValidSktProducts.forEach { item ->
                            val dateStr = dateFormat.format(Date(item.sktTarihi))
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = "$dateStr (${item.stokAdedi} ad.)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (selectedRiskFilter != null) {
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = TurquoisePrimary.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, TurquoiseDark.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { selectedRiskFilter = null }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "Tümü",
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
                }

                // Quick Deduct Bar
                if (validSktProducts.isNotEmpty()) {
                    val targetBatch = effectiveProduct
                    val canDeduct = targetBatch.stokAdedi > 0
                    val batchDateStr = if (targetBatch.sktTarihi > 0L) dateFormat.format(Date(targetBatch.sktTarihi)) else "SKT Girilmedi"

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            ) {
                                Text(
                                    text = "Hızlı İşlem • $batchDateStr",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Mevcut: ${targetBatch.stokAdedi} adet",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (canDeduct) TurquoiseDark else ExpiredRed
                                )
                                val batchAddedTs = if (targetBatch.eklenmeTarihi > 0L) targetBatch.eklenmeTarihi else targetBatch.sonKontrolTarihi
                                if (batchAddedTs > 0L && targetBatch.sktTarihi > 0L) {
                                    Text(
                                        text = "Eklendi: ${dateFormat.format(Date(batchAddedTs))}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = {
                                        if (canDeduct) {
                                            onDeductStock(targetBatch, 1, "SATILDI")
                                            Toast.makeText(context, "1 adet satıldı olarak düşüldü ($batchDateStr)", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    enabled = canDeduct,
                                    shape = RoundedCornerShape(9.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF059669),
                                        disabledContainerColor = MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ShoppingCart,
                                        contentDescription = "Satıldı Düş",
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "-1 Satıldı",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                Button(
                                    onClick = {
                                        if (canDeduct) {
                                            onDeductStock(targetBatch, 1, "FİRE")
                                            Toast.makeText(context, "1 adet fire olarak düşüldü ($batchDateStr)", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    enabled = canDeduct,
                                    shape = RoundedCornerShape(9.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFDC2626),
                                        disabledContainerColor = MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Fire Düş",
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "-1 Fire",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                ProductDetailSktInputSection(
                    product = product,
                    selectedSktMillis = selectedSktMillis,
                    sktAdediStr = sktAdediStr,
                    dateFormat = dateFormat,
                    onDateClick = {
                        onStartEditing()
                        isDatePickerOpen = true
                    },
                    onSktAdediChange = {
                        onStartEditing()
                        sktAdediStr = it
                    },
                    onStartEditing = onStartEditing,
                    onAddSkt = onAddSkt,
                    onResetForm = {
                        selectedSktMillis = System.currentTimeMillis()
                        sktAdediStr = "1"
                    }
                )
            }
        }
    }
}

@Composable
private fun RiskFilterBadge(
    count: Int,
    icon: ImageVector,
    isSelected: Boolean,
    accentColor: Color,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (isSelected) containerColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) accentColor else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isSelected) Icons.Default.Check else icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "$count ad.",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
