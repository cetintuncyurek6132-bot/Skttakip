package com.example.ui.screens.adetsel

import android.Manifest
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdetselKayit
import com.example.data.Product
import com.example.data.parseShelfQrPayload
import com.example.ui.screens.scanner.CameraXBarcodeView
import com.example.ui.screens.scanner.ScannerFilterMode
import com.example.ui.theme.NormalGreenBorder
import com.example.ui.theme.NormalGreenContainer
import com.example.ui.theme.NormalGreenDark
import com.example.ui.theme.TurquoiseContainer
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.TurquoisePrimary
import com.example.util.HapticFeedbackHelper
import com.example.util.SoundToneManager
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private fun findMatchingExistingRecord(
    product: Product,
    records: List<AdetselKayit>
): AdetselKayit? {
    if (records.isEmpty()) return null
    if (product.id > 0) {
        records.firstOrNull { it.productId == product.id }?.let { return it }
    }
    val prodBarcode = product.barkod.trim()
    if (prodBarcode.isNotBlank() && !prodBarcode.startsWith("NO_BARCODE_")) {
        records.firstOrNull { barcodeEqualsNormalized(it.barkod, prodBarcode) }?.let { return it }
    }
    val prodCode = product.urunKodu.trim()
    if (prodCode.isNotBlank()) {
        records.firstOrNull { barcodeEqualsNormalized(it.urunKodu, prodCode) }?.let { return it }
    }
    return null
}

/**
 * Sayfa İçi Hızlı Sayım Penceresi (ModalBottomSheet).
 * Kamera ile barkod okutma veya hızlı arama, mevcut kayıtla karşılaştırmalı
 * "Üzerine Ekle (+)" / "Yeni Değer Yaz" modu, +1/+5/+10/+24 hızlı artırma ve isteğe bağlı not içerir.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun AdetselQuickCountBottomSheet(
    allProducts: List<Product>,
    existingRecords: List<AdetselKayit> = emptyList(),
    onDismiss: () -> Unit,
    onSaveCount: (product: Product, countedQty: Int, notes: String) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val accentTint = if (isDark) TurquoiseLight else TurquoiseDark
    val cardVariantBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val subtleText = MaterialTheme.colorScheme.onSurfaceVariant

    LaunchedEffect(Unit) {
        if (!cameraPermissionState.status.isGranted) {
            cameraPermissionState.launchPermissionRequest()
        }
    }

    var isFlashOn by remember { mutableStateOf(false) }
    var lastScannedBarcode by remember { mutableStateOf("") }
    var pendingUnknownCode by remember { mutableStateOf("") }
    var pendingUnknownTimestamp by remember { mutableStateOf(0L) }
    var manualSearchQuery by remember { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }
    var scannedProduct by remember { mutableStateOf<Product?>(null) }
    var countQuantityText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var isAddOnMode by remember { mutableStateOf(true) }
    var savedCountInSession by remember { mutableIntStateOf(0) }
    var lastSavedFeedback by remember { mutableStateOf<String?>(null) }
    var justSavedCooldownCodes by remember { mutableStateOf<Set<String>>(emptySet()) }

    val matchedExisting = remember(scannedProduct, existingRecords) {
        scannedProduct?.let { findMatchingExistingRecord(it, existingRecords) }
    }

    LaunchedEffect(justSavedCooldownCodes) {
        if (justSavedCooldownCodes.isNotEmpty()) {
            delay(1400L)
            justSavedCooldownCodes = emptySet()
        }
    }

    LaunchedEffect(manualSearchQuery) {
        if (manualSearchQuery.isBlank()) {
            debouncedQuery = ""
        } else {
            delay(120L)
            debouncedQuery = manualSearchQuery
        }
    }

    val playScanBeep: () -> Unit = {
        SoundToneManager.playScannerFeedback(context, isSuccess = true)
        HapticFeedbackHelper.triggerSuccessHaptic(context)
    }

    val selectProduct: (Product) -> Unit = { prod ->
        playScanBeep()
        pendingUnknownCode = ""
        scannedProduct = prod
        manualSearchQuery = ""
        keyboardController?.hide()
        focusManager.clearFocus()
        val existing = findMatchingExistingRecord(prod, existingRecords)
        isAddOnMode = existing != null && existing.sayilanAdet > 0
        countQuantityText = ""
        noteText = existing?.notlar.orEmpty()
    }

    LaunchedEffect(pendingUnknownCode, pendingUnknownTimestamp, scannedProduct, manualSearchQuery) {
        val codeToFallback = pendingUnknownCode
        if (codeToFallback.isNotBlank() && scannedProduct == null && manualSearchQuery.isBlank()) {
            delay(700L)
            if (pendingUnknownCode == codeToFallback && scannedProduct == null && manualSearchQuery.isBlank()) {
                val lateMatch = withContext(Dispatchers.Default) {
                    findStrictProductMatchByBarcodeOrCode(codeToFallback, allProducts)
                }
                if (lateMatch != null) {
                    lastScannedBarcode = codeToFallback
                    selectProduct(lateMatch)
                } else {
                    lastScannedBarcode = codeToFallback
                    val qrParsed = parseShelfQrPayload(codeToFallback)
                    val resolvedBarcode = qrParsed.barcode.trim().ifBlank { codeToFallback }
                    val resolvedCode = qrParsed.productCode?.trim()?.ifBlank { null } ?: resolvedBarcode
                    val fallbackProduct = Product(
                        barkod = resolvedBarcode,
                        urunKodu = resolvedCode,
                        urunAdi = "",
                        kategori = "Genel",
                        sktTarihi = 0L,
                        stokAdedi = 0
                    )
                    selectProduct(fallbackProduct)
                }
            }
        }
    }

    val searchResults by produceState(initialValue = emptyList<Product>(), debouncedQuery, allProducts) {
        val q = debouncedQuery.trim()
        value = if (q.isBlank()) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                findDatabaseProductsForAdetselSearch(q, allProducts).take(12)
            }
        }
    }

    DisposableEffect(Unit) {
        com.example.ui.components.AppModalBlurState.onModalOpened()
        onDispose {
            com.example.ui.components.AppModalBlurState.onModalClosed()
        }
    }

    val enteredQty = countQuantityText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val existingQty = matchedExisting?.sayilanAdet?.coerceAtLeast(0) ?: 0
    val finalQty = if (matchedExisting != null && isAddOnMode && existingQty > 0) {
        existingQty + enteredQty
    } else {
        enteredQty
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = Color.Black.copy(alpha = 0.4f),
        dragHandle = { com.example.ui.components.PremiumSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Başlık Çubuğu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = null,
                        tint = accentTint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Hızlı Sayım",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (savedCountInSession > 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isDark) NormalGreenDark.copy(alpha = 0.28f) else NormalGreenContainer,
                            border = BorderStroke(1.dp, NormalGreenBorder),
                            modifier = Modifier.testTag("quick_count_session_badge")
                        ) {
                            Text(
                                text = "$savedCountInSession Eklendi",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isDark) NormalGreenBorder else NormalGreenDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("quick_count_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Kapat",
                        tint = subtleText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            // GÖVDE
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                // 1. KAMERA VİZÖRÜ
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black)
                        .border(1.2.dp, TurquoisePrimary.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                ) {
                    if (cameraPermissionState.status.isGranted) {
                        CameraXBarcodeView(
                            isFlashOn = isFlashOn,
                            zoomRatio = 1.0f,
                            filterMode = ScannerFilterMode.ALL,
                            isPaused = manualSearchQuery.isNotBlank() || scannedProduct != null,
                            requireCloseDistance = false,
                            onBarcodeScanned = { },
                            onBarcodesScanned = { rawCodes ->
                                val cleanedCodes = rawCodes
                                    .map { it.trim() }
                                    .filter { code ->
                                        if (code.isBlank()) return@filter false
                                        val codeNormZero = code.trimStart('0')
                                        justSavedCooldownCodes.none { saved ->
                                            saved == code || (codeNormZero.isNotEmpty() && saved.trimStart('0') == codeNormZero)
                                        }
                                    }
                                    .distinct()
                                if (cleanedCodes.isNotEmpty()) {
                                    val matched = cleanedCodes.firstNotNullOfOrNull { code ->
                                        findStrictProductMatchByBarcodeOrCode(
                                            rawInput = code,
                                            allProducts = allProducts
                                        )?.let { prod -> code to prod }
                                    }
                                    if (matched != null) {
                                        lastScannedBarcode = matched.first
                                        pendingUnknownCode = ""
                                        selectProduct(matched.second)
                                    } else {
                                        val preferredCode = cleanedCodes.firstOrNull { code ->
                                            val digits = code.filter { it.isDigit() }
                                            digits.length in 8..14 && !code.startsWith("http", ignoreCase = true)
                                        } ?: cleanedCodes.first()

                                        if (preferredCode != lastScannedBarcode && preferredCode != pendingUnknownCode) {
                                            pendingUnknownCode = preferredCode
                                            pendingUnknownTimestamp = System.currentTimeMillis()
                                        }
                                    }
                                }
                            }
                        )

                        // Flaş Butonu (48dp touch target, 36dp görsel)
                        IconButton(
                            onClick = { isFlashOn = !isFlashOn },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isFlashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                    contentDescription = "Flaş",
                                    tint = if (isFlashOn) Color(0xFFFFD54F) else Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Tarama Kılavuz Çerçevesi
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .fillMaxWidth(0.72f)
                                .height(84.dp)
                                .border(2.dp, TurquoisePrimary.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                        )

                        if (pendingUnknownCode.isNotBlank() && scannedProduct == null) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 8.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = Color.Black.copy(alpha = 0.72f)
                            ) {
                                Text(
                                    text = "Okunan kod kontrol ediliyor: $pendingUnknownCode",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Kamera erişim izni gerekiyor",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { cameraPermissionState.launchPermissionRequest() },
                                colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("İzin Ver", fontSize = 12.5.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 2. ARAMA KUTUSU
                OutlinedTextField(
                    value = manualSearchQuery,
                    onValueChange = { manualSearchQuery = it },
                    placeholder = {
                        Text(
                            text = "Ürün adı veya barkod ile ara...",
                            fontSize = 13.sp,
                            color = subtleText
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Ara",
                            tint = accentTint,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (manualSearchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    manualSearchQuery = ""
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Temizle",
                                    tint = subtleText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Search,
                        keyboardType = KeyboardType.Text
                    ),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            val clean = manualSearchQuery.trim()
                            if (clean.isNotBlank()) {
                                val strictMatch = findStrictProductMatchByBarcodeOrCode(clean, allProducts)
                                val directMatches = findDatabaseProductsForAdetselSearch(clean, allProducts)
                                val qrParsed = parseShelfQrPayload(clean)
                                val isStructuredQr = clean.startsWith("{") ||
                                    (clean.contains("?") && clean.contains("=")) ||
                                    clean.contains("(01)") ||
                                    (qrParsed.isShelfQr && qrParsed.barcode.filter { it.isDigit() }.length >= 8)
                                val looksLikeCode = clean.all { it.isDigit() || it == '-' || it == '_' || it == '.' } || isStructuredQr

                                if (strictMatch != null) {
                                    selectProduct(strictMatch)
                                } else if (!looksLikeCode && directMatches.isNotEmpty()) {
                                    selectProduct(directMatches.first())
                                } else if (looksLikeCode && directMatches.size == 1 && !isStructuredQr) {
                                    selectProduct(directMatches.first())
                                } else {
                                    val resolvedBarcode = if (qrParsed.barcode.isNotBlank()) qrParsed.barcode.trim() else if (looksLikeCode) clean else ""
                                    val resolvedCode = qrParsed.productCode?.trim()?.ifBlank { null } ?: if (looksLikeCode) clean else ""
                                    selectProduct(
                                        Product(
                                            barkod = resolvedBarcode,
                                            urunKodu = resolvedCode,
                                            urunAdi = if (looksLikeCode) "" else clean,
                                            kategori = "Genel",
                                            sktTarihi = 0L,
                                            stokAdedi = 0
                                        )
                                    )
                                }
                            }
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_count_search_field"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TurquoisePrimary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        focusedContainerColor = cardVariantBg,
                        unfocusedContainerColor = cardVariantBg
                    ),
                    textStyle = TextStyle(
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )

                // ARAMA SONUÇLARI
                if (manualSearchQuery.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = cardVariantBg
                    ) {
                        if (searchResults.isNotEmpty()) {
                            Column(modifier = Modifier.padding(6.dp)) {
                                searchResults.forEach { product ->
                                    Surface(
                                        onClick = { selectProduct(product) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = product.urunAdi,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    if (product.barkod.isNotBlank() && !product.barkod.startsWith("NO_BARCODE_")) {
                                                        Text(
                                                            text = "Barkod: ${product.barkod}",
                                                            fontSize = 11.5.sp,
                                                            color = subtleText
                                                        )
                                                    }
                                                    if (product.urunKodu.isNotBlank()) {
                                                        Text(
                                                            text = "Kod: ${product.urunKodu}",
                                                            fontSize = 11.5.sp,
                                                            color = subtleText
                                                        )
                                                    }
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = TurquoisePrimary.copy(alpha = 0.16f),
                                                modifier = Modifier.padding(start = 8.dp)
                                            ) {
                                                Text(
                                                    text = product.kategori.ifBlank { "Genel" },
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accentTint,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Aramanızla eşleşen ürün bulunamadı",
                                    fontSize = 12.5.sp,
                                    color = subtleText
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (!lastSavedFeedback.isNullOrBlank() && scannedProduct == null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .testTag("quick_count_saved_feedback_banner"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDark) NormalGreenDark.copy(alpha = 0.25f) else NormalGreenContainer,
                        border = BorderStroke(1.dp, NormalGreenBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (isDark) NormalGreenBorder else NormalGreenDark,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = lastSavedFeedback.orEmpty(),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) NormalGreenBorder else NormalGreenDark,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 3. SEÇİLİ ÜRÜN VE SAYIM GİRİŞİ
                if (scannedProduct != null) {
                    val prod = scannedProduct!!
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = cardVariantBg,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            val resolvedDisplayTitle = remember(prod, allProducts) {
                                resolveProductDisplayName(prod, allProducts)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = resolvedDisplayTitle,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (resolvedDisplayTitle == UNKNOWN_ADETSEL_PRODUCT_NAME) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Kayıtlı ürün bulunamadı — barkod/kod korunarak eklenecek",
                                            fontSize = 11.sp,
                                            color = subtleText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        scannedProduct = null
                                        lastScannedBarcode = ""
                                        pendingUnknownCode = ""
                                        countQuantityText = ""
                                        noteText = ""
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Seçimi Temizle",
                                        tint = subtleText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Barkod: ${prod.barkod.ifBlank { "-" }}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = subtleText
                                )
                                Text(
                                    text = "Kod: ${prod.urunKodu.ifBlank { "-" }}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = subtleText
                                )
                            }

                            // Mevcut kayıt varsa "Üzerine Ekle" vs "Yeni Değer Yaz" modu
                            if (matchedExisting != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isDark) TurquoiseContainer.copy(alpha = 0.4f) else TurquoiseLight.copy(alpha = 0.25f),
                                    border = BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Listede Mevcut Raf: ${matchedExisting.sayilanAdet} Adet",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = accentTint
                                            )
                                            if (matchedExisting.yapildiMi) {
                                                Text(
                                                    text = "Yapıldı",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isDark) NormalGreenBorder else NormalGreenDark
                                                )
                                            }
                                        }

                                        if (existingQty > 0) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (isAddOnMode) TurquoiseDark else MaterialTheme.colorScheme.surface,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable { isAddOnMode = true }
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 6.dp)
                                                    ) {
                                                        Text(
                                                            text = "Üzerine Ekle (+)",
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isAddOnMode) Color.White else subtleText
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (!isAddOnMode) TurquoiseDark else MaterialTheme.colorScheme.surface,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable { isAddOnMode = false }
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 6.dp)
                                                    ) {
                                                        Text(
                                                            text = "Yeni Değer Yaz",
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (!isAddOnMode) Color.White else subtleText
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Adet Girişi ve - / + Stepper
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (matchedExisting != null && isAddOnMode && existingQty > 0) "Eklenecek:" else "Raftaki Adet:",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(end = 10.dp)
                                )

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            if (enteredQty > 0) {
                                                countQuantityText = (enteredQty - 1).toString()
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Remove,
                                            contentDescription = "Azalt",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                OutlinedTextField(
                                    value = countQuantityText,
                                    onValueChange = { newVal ->
                                        countQuantityText = newVal.filter { it.isDigit() }
                                    },
                                    placeholder = {
                                        Text(
                                            text = "0",
                                            textAlign = TextAlign.Center,
                                            color = subtleText,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    },
                                    modifier = Modifier
                                        .width(88.dp)
                                        .height(52.dp)
                                        .testTag("quick_count_quantity_input"),
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        textAlign = TextAlign.Center,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = accentTint
                                    ),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = TurquoisePrimary,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                    )
                                )

                                Spacer(modifier = Modifier.width(10.dp))

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = TurquoiseDark,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            countQuantityText = (enteredQty + 1).toString()
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Artır",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Hızlı Artırma Butonları (+1, +5, +10, +24)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(1, 5, 10, 24).forEach { step ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .height(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                countQuantityText = (enteredQty + step).toString()
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "+$step",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = accentTint
                                            )
                                        }
                                    }
                                }
                            }

                            if (matchedExisting != null && isAddOnMode && existingQty > 0) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Yeni Toplam: $existingQty + $enteredQty = $finalQty Adet",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accentTint,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedTextField(
                                value = noteText,
                                onValueChange = { noteText = it },
                                placeholder = {
                                    Text("Not ekle (isteğe bağlı)...", fontSize = 12.sp, color = subtleText)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                textStyle = TextStyle(
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = TurquoisePrimary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // 4. ALT AKSİYON BUTONLARI (48dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_count_cancel_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Kapat",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val isSaveEnabled = scannedProduct != null
                Button(
                    onClick = {
                        val prod = scannedProduct ?: return@Button
                        val qtyToSave = finalQty
                        val notesToSave = noteText.trim()
                        onSaveCount(prod, qtyToSave, notesToSave)
                        val resolvedTitle = resolveProductDisplayName(prod, allProducts)
                        savedCountInSession += 1
                        lastSavedFeedback = "$resolvedTitle (Adet: $qtyToSave) kaydedildi • Sonraki ürünü okutun"
                        justSavedCooldownCodes = buildSet {
                            val b = prod.barkod.trim()
                            val c = prod.urunKodu.trim()
                            val l = lastScannedBarcode.trim()
                            if (b.isNotBlank()) add(b)
                            if (c.isNotBlank()) add(c)
                            if (l.isNotBlank()) add(l)
                        }
                        scannedProduct = null
                        countQuantityText = ""
                        noteText = ""
                        manualSearchQuery = ""
                        debouncedQuery = ""
                        pendingUnknownCode = ""
                        lastScannedBarcode = ""
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    },
                    enabled = isSaveEnabled,
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("quick_count_save_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TurquoiseDark,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = if (isSaveEnabled) Color.White else subtleText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Sayıma Ekle",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = if (isSaveEnabled) Color.White else subtleText
                    )
                }
            }
        }
    }
}
