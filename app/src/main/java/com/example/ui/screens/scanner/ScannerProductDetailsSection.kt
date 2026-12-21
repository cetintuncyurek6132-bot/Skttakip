package com.example.ui.screens.scanner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Product
import com.example.data.findMatchingProducts
import com.example.data.parseShelfQrPayload
import com.example.ui.theme.TurquoiseDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ScannerProductDetailsSection(
    activeBarcode: String,
    products: List<Product>,
    selectedProductOverride: Product?,
    todayMidnight: Long = com.example.util.getTodayMidnight(),
    onSelectOverride: (Product) -> Unit,
    onAddSkt: (Product, Long, Int) -> Unit,
    onDeductStock: (Product, Int, String) -> Unit = { _, _, _ -> },
    onBarcodeDetected: (String) -> Unit,
    onStartEditing: () -> Unit = {},
    onClearDetail: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp)
    ) {
        val qrData = remember(activeBarcode) { parseShelfQrPayload(activeBarcode) }
        val searchBarcode = qrData.barcode.ifBlank { activeBarcode.trim() }

        var matchingProducts by remember { mutableStateOf<List<Product>>(emptyList()) }
        var isSearching by remember { mutableStateOf(false) }

        LaunchedEffect(activeBarcode, products) {
            val query = searchBarcode.trim()
            if (query.isBlank()) {
                matchingProducts = emptyList()
                isSearching = false
                return@LaunchedEffect
            }
            isSearching = true
            val results = withContext(Dispatchers.Default) {
                val activeList = products.filter { !it.isDeleted }
                val byClean = activeList.findMatchingProducts(query)
                if (byClean.isNotEmpty()) {
                    byClean
                } else if (activeBarcode.isNotBlank() && activeBarcode.trim() != query) {
                    activeList.findMatchingProducts(activeBarcode.trim())
                } else {
                    emptyList()
                }
            }
            matchingProducts = results
            isSearching = false
        }

        val distinctProducts = remember(matchingProducts) {
            matchingProducts.distinctBy { if (it.barkod.isNotBlank()) it.barkod else it.urunKodu.ifBlank { it.urunAdi } }
        }

        val baseFoundProduct = selectedProductOverride
            ?: matchingProducts.firstOrNull { it.stokAdedi > 0 && it.urunAdi.isNotBlank() && !it.urunAdi.equals("İSİMSİZ ÜRÜN", ignoreCase = true) }
            ?: matchingProducts.firstOrNull { it.urunAdi.isNotBlank() && !it.urunAdi.equals("İSİMSİZ ÜRÜN", ignoreCase = true) }
            ?: matchingProducts.firstOrNull()

        val foundProduct = remember(baseFoundProduct, qrData) {
            if (baseFoundProduct != null && baseFoundProduct.urunAdi.isNotBlank() && !baseFoundProduct.urunAdi.equals("İSİMSİZ ÜRÜN", ignoreCase = true)) {
                if (qrData.price != null && qrData.price > 0.0) {
                    baseFoundProduct.copy(fiyat = qrData.price)
                } else {
                    baseFoundProduct
                }
            } else {
                null
            }
        }

        if (distinctProducts.size > 1) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                shape = RoundedCornerShape(14.dp),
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
                            .background(TurquoiseDark)
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = TurquoiseDark,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Eşleşen Ürünler (${distinctProducts.size} Çeşit)",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TurquoiseDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            distinctProducts.forEach { item ->
                                val isSelected = (foundProduct?.barkod == item.barkod)
                                Surface(
                                    onClick = { onSelectOverride(item) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) TurquoiseDark else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) TurquoiseDark else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = item.urunAdi,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        when {
            foundProduct != null -> {
                val sameProductSktList = remember(foundProduct, matchingProducts) {
                    val fBar = foundProduct.barkod.trim()
                    val fBarDigits = fBar.filter { it.isDigit() }.trimStart('0')
                    val fCode = foundProduct.urunKodu.trim()
                    val isRealFBar = fBar.isNotBlank() && !fBar.startsWith("NO_BARCODE_")
                    matchingProducts.filter { item ->
                        if (item.isDeleted) return@filter false
                        val iBar = item.barkod.trim()
                        val iBarDigits = iBar.filter { it.isDigit() }.trimStart('0')
                        val iCode = item.urunKodu.trim()
                        val isRealIBar = iBar.isNotBlank() && !iBar.startsWith("NO_BARCODE_")
                        val barMatch = isRealFBar && isRealIBar && (
                            iBar.equals(fBar, ignoreCase = true) ||
                                (fBarDigits.isNotEmpty() && iBarDigits == fBarDigits)
                            )
                        val codeMatch = fCode.isNotBlank() && iCode.isNotBlank() && iCode.equals(fCode, ignoreCase = true)
                        val scaleMatch = fBarDigits.length == 13 && iBarDigits.length == 13 &&
                            fBarDigits.take(2) in setOf("20", "21", "22", "23", "24", "27", "28", "29") &&
                            fBarDigits.take(7) == iBarDigits.take(7)
                        barMatch || codeMatch || scaleMatch || item.id == foundProduct.id
                    }
                }
                val parsedActiveQr = remember(activeBarcode) { parseShelfQrPayload(activeBarcode) }
                ProductDetailPreviewCard(
                    product = foundProduct,
                    matchingProducts = if (sameProductSktList.isNotEmpty()) sameProductSktList else listOf(foundProduct),
                    initialSktMillis = parsedActiveQr.expiryDateMillis,
                    todayMidnight = todayMidnight,
                    onAddSkt = { prod, millis, count ->
                        onAddSkt(prod, millis, count)
                    },
                    onDeductStock = { prod, amount, reason ->
                        onDeductStock(prod, amount, reason)
                    },
                    onSelectProduct = {
                        onBarcodeDetected(foundProduct.barkod)
                    },
                    onStartEditing = onStartEditing,
                    onClearDetail = onClearDetail
                )
            }

            activeBarcode.isNotBlank() && isSearching -> {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = TurquoiseDark
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Ürün aranıyor...",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            activeBarcode.isNotBlank() && !isSearching -> {
                val parsedActiveQr = remember(activeBarcode) { parseShelfQrPayload(activeBarcode) }
                ProductNotFoundPreviewCard(
                    barcode = activeBarcode,
                    onAddProduct = {
                        val cleanBarcode = parsedActiveQr.barcode.ifBlank { activeBarcode }.trim()
                        onBarcodeDetected(cleanBarcode)
                    },
                    onClearDetail = onClearDetail
                )
            }

            else -> {
                EmptyScannerGuidanceCard()
            }
        }
    }
}
