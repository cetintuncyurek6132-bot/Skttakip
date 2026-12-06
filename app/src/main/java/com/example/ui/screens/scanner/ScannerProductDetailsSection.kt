package com.example.ui.screens.scanner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Product
import com.example.data.findMatchingProducts
import com.example.data.parseShelfQrPayload
import com.example.ui.theme.TurquoisePrimary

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
            .padding(bottom = 2.dp)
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

        // Group matching products by unique barcode/product name to detect if query matched multiple distinct items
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

        // If search query matched multiple different products (e.g. searching "kola" or "sut"), show product selector chips
        if (distinctProducts.size > 1) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "🔎 ARAMA SONUCU BULUNAN ÜRÜNLER (${distinctProducts.size} Çeşit):",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = TurquoisePrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        distinctProducts.forEach { item ->
                            val isSelected = (foundProduct?.barkod == item.barkod)
                            Surface(
                                onClick = { onSelectOverride(item) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) TurquoisePrimary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (isSelected) TurquoisePrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.urunAdi,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        when {
            // 1) A matching product is found in the database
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

            // 2) Searching in progress
            activeBarcode.isNotBlank() && isSearching -> {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "🔍 Ürün aranıyor...",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TurquoisePrimary
                        )
                    }
                }
            }

            // 3) A search term is entered/scanned, but product not found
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

            // 3) No barcode selected/scanned yet
            else -> {
                EmptyScannerGuidanceCard()
            }
        }
    }
}
