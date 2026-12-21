package com.example.ui.components

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.Product
import com.example.data.StockLog
import com.example.data.getDisplayName
import com.example.ui.components.detail.DeductStockDialog
import com.example.ui.components.detail.ProductDetailPriceInfoTabContent
import com.example.ui.components.detail.ProductDetailSktTabContent
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate50
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoisePrimary
import com.example.util.TurkishFormat
import kotlinx.coroutines.launch

enum class ProductDetailTab(val title: String, val icon: ImageVector) {
    SKT_BATCHES("Partiler", Icons.Outlined.CalendarToday),
    PRICE_INFO("Ürün Bilgileri", Icons.Outlined.Info)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailModal(
    product: Product?,
    matchingProducts: List<Product>,
    stockLogs: List<StockLog> = emptyList(),
    onDismiss: () -> Unit,
    onEditClick: (Product) -> Unit,
    onAddNewSktClick: (Product) -> Unit,
    onEditSktItem: (product: Product, sktTarihi: Long, stokAdedi: Int) -> Unit = { _, _, _ -> },
    onDeleteSkt: (Product) -> Unit,
    onUpdatePrice: (product: Product, price: Double) -> Unit = { _, _ -> },
    onAddToAdetsel: (Product, Int) -> Unit = { _, _ -> },
    onDeductStock: (product: Product, amount: Int, reason: String) -> Unit = { _, _, _ -> }
) {
    if (product == null) return

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    val currentProduct = remember(product, matchingProducts) {
        matchingProducts.firstOrNull { it.id == product.id } ?: matchingProducts.firstOrNull() ?: product
    }

    var selectedTab by remember { mutableStateOf(ProductDetailTab.SKT_BATCHES) }
    var editingSktItem by remember { mutableStateOf<Product?>(null) }
    var selectedBatchForDeduct by remember { mutableStateOf<Product?>(null) }
    var showDetailPriceQrScanner by remember { mutableStateOf(false) }
    var showAddToAdetselDialog by remember { mutableStateOf(false) }

    val totalStockCount = remember(matchingProducts) {
        matchingProducts.filter { it.sktTarihi > 0L }.sumOf { maxOf(0, it.stokAdedi) }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    fun dismissSheet() {
        coroutineScope.launch {
            try {
                sheetState.hide()
            } catch (_: Exception) {}
            onDismiss()
        }
    }

    BackHandler(enabled = sheetState.isVisible) {
        dismissSheet()
    }

    val swipeThresholdPx = remember(density) { with(density) { 45.dp.toPx() } }
    var totalDragX by remember { mutableFloatStateOf(0f) }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val sheetBg = if (isDark) MaterialTheme.colorScheme.background else Slate50
    val cardBg = MaterialTheme.colorScheme.surface

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = sheetBg,
        scrimColor = Color.Black.copy(alpha = 0.4f),
        dragHandle = {
            PremiumSheetDragHandle(
                modifier = Modifier.pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { totalDragX = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            totalDragX += dragAmount
                            if (kotlin.math.abs(totalDragX) > swipeThresholdPx) {
                                change.consume()
                                dismissSheet()
                            }
                        }
                    )
                }
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(TurquoiseDark)
            )

            // Spacious Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cardBg)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { totalDragX = 0f },
                            onHorizontalDrag = { change, dragAmount ->
                                totalDragX += dragAmount
                                if (kotlin.math.abs(totalDragX) > swipeThresholdPx) {
                                    change.consume()
                                    dismissSheet()
                                }
                            }
                        )
                    }
                    .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = TurquoisePrimary.copy(alpha = 0.14f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Inventory2,
                                contentDescription = null,
                                tint = TurquoiseDark,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ürün Detayı",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Parti takibi, stok ve fiyat bilgileri",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = { dismissSheet() },
                    modifier = Modifier.testTag("close_detail_modal_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Kapat",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )

            // Scrollable Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Product Summary Card + Quick Actions
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { totalDragX = 0f },
                                onHorizontalDrag = { change, dragAmount ->
                                    totalDragX += dragAmount
                                    if (kotlin.math.abs(totalDragX) > swipeThresholdPx) {
                                        change.consume()
                                        dismissSheet()
                                    }
                                }
                            )
                        }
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
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    modifier = Modifier.size(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    shadowElevation = 0.dp
                                ) {
                                    FallbackLetterBadge(currentProduct.getDisplayName())
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = currentProduct.getDisplayName().uppercase(TurkishFormat.LOCALE),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 19.sp
                                    )
                                    val productCodeDisplay = currentProduct.urunKodu.ifBlank { currentProduct.barkod }
                                    val metaText = if (productCodeDisplay.isNotBlank()) {
                                        "Kod: $productCodeDisplay • Toplam: $totalStockCount ad."
                                    } else {
                                        "Toplam Stok: $totalStockCount ad."
                                    }
                                    Text(
                                        text = metaText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (totalStockCount >= 10) Color(0xFF4338CA) else TurquoiseDark,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Clean side-by-side 48.dp quick action buttons (never crowd header)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { showAddToAdetselDialog = true },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = TurquoiseDark),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("detail_add_to_adetsel_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Calculate,
                                        contentDescription = "Sayıma Ekle",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Sayıma Ekle",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.5.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                OutlinedButton(
                                    onClick = { onEditClick(currentProduct) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.2.dp, TurquoiseDark),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("detail_edit_product_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Düzenle",
                                        tint = TurquoiseDark,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Düzenle",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.5.sp,
                                        color = TurquoiseDark,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Corporate Segmented Tab Track
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else Slate100,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ProductDetailTabButton(
                            modifier = Modifier.weight(1f),
                            tab = ProductDetailTab.SKT_BATCHES,
                            isSelected = selectedTab == ProductDetailTab.SKT_BATCHES,
                            isDark = isDark,
                            onClick = { selectedTab = ProductDetailTab.SKT_BATCHES }
                        )
                        ProductDetailTabButton(
                            modifier = Modifier.weight(1f),
                            tab = ProductDetailTab.PRICE_INFO,
                            isSelected = selectedTab == ProductDetailTab.PRICE_INFO,
                            isDark = isDark,
                            onClick = { selectedTab = ProductDetailTab.PRICE_INFO }
                        )
                    }
                }

                // 3. Tab Content
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "detail_tab_content_anim"
                ) { currentTab ->
                    when (currentTab) {
                        ProductDetailTab.SKT_BATCHES -> {
                            ProductDetailSktTabContent(
                                product = currentProduct,
                                matchingProducts = matchingProducts,
                                stockLogs = stockLogs,
                                onAddNewSktClick = { onAddNewSktClick(currentProduct) },
                                onEditSktItem = { editingSktItem = it },
                                onDeleteSkt = { prod ->
                                    onDeleteSkt(prod)
                                },
                                onBatchClick = { batch ->
                                    selectedBatchForDeduct = batch
                                }
                            )
                        }
                        ProductDetailTab.PRICE_INFO -> {
                            ProductDetailPriceInfoTabContent(
                                product = currentProduct,
                                matchingProducts = matchingProducts,
                                onQrPriceClick = { showDetailPriceQrScanner = true }
                            )
                        }
                    }
                }
            }
        }
    }

    if (selectedBatchForDeduct != null) {
        DeductStockDialog(
            batch = selectedBatchForDeduct!!,
            onDismiss = { selectedBatchForDeduct = null },
            onDeduct = { amount, reason ->
                val batchToDeduct = selectedBatchForDeduct!!
                val remaining = maxOf(0, batchToDeduct.stokAdedi - amount)
                onDeductStock(batchToDeduct, amount, reason)
                val toastMsg = if (remaining == 0) {
                    "$amount adet $reason olarak düşüldü (Parti tamamlandı)"
                } else {
                    "$amount adet $reason olarak kaydedildi (Kalan: $remaining)"
                }
                Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
                selectedBatchForDeduct = null
            }
        )
    }

    if (editingSktItem != null) {
        AddSktModal(
            product = editingSktItem!!,
            isEditMode = true,
            onDismiss = { editingSktItem = null },
            onSaveSkt = { prod, newSkt, newCount ->
                onEditSktItem(prod, newSkt, newCount)
                editingSktItem = null
            }
        )
    }

    if (showDetailPriceQrScanner) {
        PriceQrScannerDialog(
            expectedBarcode = currentProduct.barkod,
            expectedProductCode = currentProduct.urunKodu,
            expectedProductName = currentProduct.urunAdi,
            onDismiss = { showDetailPriceQrScanner = false },
            onPriceScanned = { scannedPrice, _ ->
                val updatedProduct = currentProduct.copy(fiyat = scannedPrice)
                onUpdatePrice(updatedProduct, scannedPrice)
            }
        )
    }

    if (showAddToAdetselDialog) {
        AddToAdetselQuantityDialog(
            product = currentProduct,
            onDismiss = { showAddToAdetselDialog = false },
            onConfirm = { countedQty ->
                onAddToAdetsel(currentProduct, countedQty)
                showAddToAdetselDialog = false
            }
        )
    }
}

@Composable
private fun AddToAdetselQuantityDialog(
    product: Product,
    onDismiss: () -> Unit,
    onConfirm: (countedQty: Int) -> Unit
) {
    var quantityText by remember { mutableStateOf("1") }
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    DisposableEffect(Unit) {
        AppModalBlurState.onModalOpened()
        onDispose {
            AppModalBlurState.onModalClosed()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 10.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .background(TurquoiseDark)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = TurquoisePrimary.copy(alpha = 0.14f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Calculate,
                                        contentDescription = null,
                                        tint = TurquoiseDark,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sayıma Ekle",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Raftaki mevcut adedi girin",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Kapat",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Product Box
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f) else Slate50,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = product.getDisplayName().uppercase(TurkishFormat.LOCALE),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (product.urunKodu.isNotBlank()) {
                                    "Barkod: ${product.barkod.ifBlank { "-" }} • Kod: ${product.urunKodu}"
                                } else {
                                    "Barkod: ${product.barkod.ifBlank { "-" }}"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Quantity Stepper
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Raftaki Adet",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = {
                                    val current = quantityText.toIntOrNull() ?: 0
                                    if (current > 0) quantityText = (current - 1).toString()
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isDark) MaterialTheme.colorScheme.surfaceVariant else Slate100,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Remove,
                                        contentDescription = "Azalt",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = quantityText,
                                onValueChange = { newVal ->
                                    quantityText = newVal.filter { it.isDigit() }.take(5)
                                },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TurquoiseDark,
                                    textAlign = TextAlign.Center
                                ),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done
                                ),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = TurquoiseDark,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier
                                    .width(104.dp)
                                    .testTag("detail_adetsel_qty_input")
                            )

                            Surface(
                                onClick = {
                                    val current = quantityText.toIntOrNull() ?: 0
                                    quantityText = (current + 1).toString()
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = TurquoisePrimary.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, TurquoiseDark.copy(alpha = 0.35f)),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Artır",
                                        tint = TurquoiseDark,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(
                                text = "Vazgeç",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Button(
                            onClick = {
                                val qty = quantityText.toIntOrNull() ?: 0
                                onConfirm(qty)
                            },
                            shape = RoundedCornerShape(12.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TurquoiseDark),
                            modifier = Modifier
                                .weight(1.25f)
                                .height(48.dp)
                                .testTag("detail_adetsel_confirm_button")
                        ) {
                            Text(
                                text = "Sayıma Ekle",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductDetailTabButton(
    modifier: Modifier = Modifier,
    tab: ProductDetailTab,
    isSelected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val containerColor = if (isSelected) {
        if (isDark) TurquoiseDark else Color(0xFF0F172A)
    } else {
        Color.Transparent
    }
    val contentColor = if (isSelected) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = containerColor,
        shadowElevation = if (isSelected) 1.dp else 0.dp,
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = tab.icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = tab.title,
                fontSize = 12.5.sp,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FallbackLetterBadge(displayName: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(TurquoiseDark, Color(0xFF0F766E))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = displayName.take(1).uppercase(TurkishFormat.LOCALE),
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
            color = Color.White
        )
    }
}
