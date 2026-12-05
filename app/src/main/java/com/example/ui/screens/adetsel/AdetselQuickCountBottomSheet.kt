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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.filled.Warning
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.BottomSheetDefaults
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
import com.example.data.Product
import com.example.data.parseShelfQrPayload
import com.example.ui.screens.scanner.CameraXBarcodeView
import com.example.ui.screens.scanner.ScannerFilterMode
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.NormalGreenBorder
import com.example.ui.theme.NormalGreenContainer
import com.example.ui.theme.NormalGreenDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoisePrimary
import com.example.util.HapticFeedbackHelper
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Sayfa İçi Hızlı Sayım Penceresi (ModalBottomSheet).
 * Yalnızca stok ve adet sayımına odaklanır; SKT ve tarih içermez.
 * Kullanıcı isterse kameradan barkod okutur, isterse arama kutusuna isim/barkod yazar.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun AdetselQuickCountBottomSheet(
    allProducts: List<Product>,
    onDismiss: () -> Unit,
    onSaveCount: (product: Product, countedQty: Int) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)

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
    var isProductNotFound by remember { mutableStateOf(false) }
    var notFoundQuery by remember { mutableStateOf("") }
    var countQuantityText by remember { mutableStateOf("") }
    var savedCountInSession by remember { mutableIntStateOf(0) }
    var lastSavedFeedback by remember { mutableStateOf<String?>(null) }
    var justSavedCooldownCodes by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(justSavedCooldownCodes) {
        if (justSavedCooldownCodes.isNotEmpty()) {
            kotlinx.coroutines.delay(1400L)
            justSavedCooldownCodes = emptySet()
        }
    }

    LaunchedEffect(manualSearchQuery) {
        if (manualSearchQuery.isBlank()) {
            debouncedQuery = ""
        } else {
            kotlinx.coroutines.delay(120L)
            debouncedQuery = manualSearchQuery
        }
    }

    val playScanBeep: () -> Unit = {
        com.example.util.SoundToneManager.playScannerFeedback(context, isSuccess = true)
        HapticFeedbackHelper.triggerSuccessHaptic(context)
    }

    // Ürün seçildiğinde (kamera okuması veya arama kutusundan seçim) tetiklenen merkezi fonksiyon
    val selectProduct: (Product) -> Unit = { prod ->
        playScanBeep()
        pendingUnknownCode = ""
        scannedProduct = prod
        isProductNotFound = false
        notFoundQuery = ""
        manualSearchQuery = "" // Arama kutusunu temizleyerek öneri listesini kapat
        keyboardController?.hide()
        focusManager.clearFocus()

        // Raftaki sayım adedi (kullanıcı girer, eski stokla uğraşılmaz)
        countQuantityText = ""
    }

    // Kamera ilk karede eşleşmeyen bir kod okuduğunda hemen "Bilinmeyen Ürün" kilidine geçme;
    // aynı kare/sonraki karede gerçek ürün barkodu gelmezse 700ms sonra fallback ürün olarak seç.
    LaunchedEffect(pendingUnknownCode, pendingUnknownTimestamp, scannedProduct, manualSearchQuery) {
        val codeToFallback = pendingUnknownCode
        if (codeToFallback.isNotBlank() && scannedProduct == null && manualSearchQuery.isBlank()) {
            kotlinx.coroutines.delay(700L)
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

    // Dinamik Arama Sonuçları (SKT partileri tekilleştirilmiş veritabanı araması - Arka plan thread)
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

    androidx.compose.runtime.DisposableEffect(Unit) {
        com.example.ui.components.AppModalBlurState.onModalOpened()
        onDispose {
            com.example.ui.components.AppModalBlurState.onModalClosed()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = Color.White,
        scrimColor = Color.Black.copy(alpha = 0.35f),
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
                    .padding(horizontal = 16.dp, vertical = 6.dp),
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
                        tint = TurquoiseDark,
                        modifier = Modifier.size(24.dp)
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
                            color = NormalGreenContainer,
                            border = BorderStroke(1.dp, NormalGreenBorder),
                            modifier = Modifier.testTag("quick_count_session_badge")
                        ) {
                            Text(
                                text = "$savedCountInSession Eklendi",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = NormalGreenDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("quick_count_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Kapat",
                        tint = Slate500,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            HorizontalDivider(color = Slate200, modifier = Modifier.padding(horizontal = 16.dp))

            // FORM VE KAMERA İÇERİĞİ (Ezilmeyi önleyen kaydırılabilir gövde)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {

            // 1. ÜST KISIM (KAMERA - 200dp CameraX Vizörü)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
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
                                    // Birden fazla kod varsa sayısal ürün barkodunu (ör. EAN-13) rastgele URL/QR metnine tercih et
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

                    // Flaş Butonu
                    IconButton(
                        onClick = { isFlashOn = !isFlashOn },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(36.dp)
                            .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isFlashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = "Flaş",
                            tint = if (isFlashOn) Color(0xFFFFD54F) else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Tarama Kılavuz Çerçevesi
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth(0.72f)
                            .height(90.dp)
                            .border(2.dp, TurquoisePrimary.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                    )

                    if (pendingUnknownCode.isNotBlank() && scannedProduct == null) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.68f)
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
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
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
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("İzin Ver", fontSize = 12.sp, color = Color.White)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. DİNAMİK ARAMA KUTUSU (OutlinedTextField)
            // Kamera vizörünün altındaki bekleme metni yerine doğrudan burası gelir
            OutlinedTextField(
                value = manualSearchQuery,
                onValueChange = { newVal ->
                    manualSearchQuery = newVal
                    if (newVal.isNotBlank() && isProductNotFound) {
                        isProductNotFound = false
                    }
                },
                placeholder = {
                    Text(
                        text = "Ürün adı veya barkod ile ara...",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Ara",
                        tint = TurquoiseDark,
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
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Temizle",
                                tint = Slate500,
                                modifier = Modifier.size(17.dp)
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
                                clean.contains("?") && clean.contains("=") ||
                                clean.contains("(01)") ||
                                (qrParsed.isShelfQr && qrParsed.barcode.filter { it.isDigit() }.length >= 8)
                            val looksLikeCode = clean.all { it.isDigit() || it == '-' || it == '_' || it == '.' } || isStructuredQr

                            if (strictMatch != null) {
                                selectProduct(strictMatch)
                            } else if (!looksLikeCode && directMatches.isNotEmpty()) {
                                selectProduct(directMatches.first())
                            } else if (looksLikeCode && directMatches.size == 1 && !isStructuredQr) {
                                // Tekil kod/parçalı kod aramasında veritabanında tek ürün varsa seç
                                selectProduct(directMatches.first())
                            } else {
                                val resolvedBarcode = if (qrParsed.barcode.isNotBlank()) qrParsed.barcode.trim() else if (looksLikeCode) clean else ""
                                val resolvedCode = qrParsed.productCode?.trim()?.ifBlank { null } ?: if (looksLikeCode) clean else ""
                                val fallbackProduct = Product(
                                    barkod = resolvedBarcode,
                                    urunKodu = resolvedCode,
                                    urunAdi = if (looksLikeCode) "" else clean,
                                    kategori = "Genel",
                                    sktTarihi = 0L,
                                    stokAdedi = 0
                                )
                                selectProduct(fallbackProduct)
                            }
                        }
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_count_search_field"),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TurquoisePrimary,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color(0xFFF8FAFC),
                    unfocusedContainerColor = Color(0xFFF8FAFC)
                ),
                textStyle = TextStyle(
                    fontSize = 13.5.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )

            // Dinamik Anlık Arama Sonuçları Listesi
            if (manualSearchQuery.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF8FAFC)
                ) {
                    if (searchResults.isNotEmpty()) {
                        Column(modifier = Modifier.padding(6.dp)) {
                            searchResults.forEach { product ->
                                Surface(
                                    onClick = { selectProduct(product) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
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
                                                if (product.barkod.isNotBlank()) {
                                                    Text(
                                                        text = "Barkod: ${product.barkod}",
                                                        fontSize = 11.5.sp,
                                                        color = Slate700
                                                    )
                                                }
                                                if (product.urunKodu.isNotBlank()) {
                                                    Text(
                                                        text = "Kod: ${product.urunKodu}",
                                                        fontSize = 11.5.sp,
                                                        color = Slate700
                                                    )
                                                }
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = TurquoisePrimary.copy(alpha = 0.15f),
                                            modifier = Modifier.padding(start = 8.dp)
                                        ) {
                                            Text(
                                                text = "${product.stokAdedi} Adet",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TurquoiseDark,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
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
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Aramanızla eşleşen ürün bulunamadı",
                                fontSize = 12.5.sp,
                                color = Slate500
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
                    color = NormalGreenContainer,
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
                            tint = NormalGreenDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = lastSavedFeedback.orEmpty(),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = NormalGreenDark,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 3. ORTA KISIM (ÜRÜN BİLGİSİ VE STOK ADEDİ)
            if (scannedProduct != null) {
                val prod = scannedProduct!!
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF8FAFC)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        // 1. Ürün İsmi (Kalın ve okunaklı) + Tekrar Tara / Temizle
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
                                        color = Slate500,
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
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Seçimi Temizle",
                                    tint = Slate500,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 2. Barkod Numarası
                            Text(
                                text = "Barkod: ${prod.barkod.ifBlank { "-" }}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Slate700
                            )
                            // 3. Ürün Kodu (Stok kodu)
                            Text(
                                text = "Ürün Kodu: ${prod.urunKodu.ifBlank { "-" }}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Slate700
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Adet Kutusu ve + / - Butonları
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Raftaki Adet:",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(end = 12.dp)
                            )

                            // Eksi (-) Butonu
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFE2E8F0),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable {
                                        val current = countQuantityText.toIntOrNull() ?: 0
                                        if (current > 0) {
                                            countQuantityText = (current - 1).toString()
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Remove,
                                        contentDescription = "Azalt",
                                        tint = Slate900,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            // Adet Giriş Kutusu (Klavyeden yazılabilir, kullanıcının girdiği adet)
                            OutlinedTextField(
                                value = countQuantityText,
                                onValueChange = { newVal ->
                                    val filtered = newVal.filter { it.isDigit() }
                                    countQuantityText = filtered
                                },
                                placeholder = {
                                    Text("0", textAlign = TextAlign.Center, color = Slate500, modifier = Modifier.fillMaxWidth())
                                },
                                modifier = Modifier
                                    .width(90.dp)
                                    .height(52.dp)
                                    .testTag("quick_count_quantity_input"),
                                singleLine = true,
                                textStyle = TextStyle(
                                    textAlign = TextAlign.Center,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TurquoiseDark
                                ),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done
                                ),
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = TurquoisePrimary,
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
                                )
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            // Artı (+) Butonu
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFE2E8F0),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable {
                                        val current = countQuantityText.toIntOrNull() ?: 0
                                        countQuantityText = (current + 1).toString()
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Artır",
                                        tint = Slate900,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (isProductNotFound) {
                // HATA DURUMU: "Ürün sistemde kayıtlı değil"
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = ExpiredRedDark.copy(alpha = 0.08f),
                    border = BorderStroke(1.2.dp, ExpiredRedDark)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = ExpiredRedDark,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Ürün sistemde kayıtlı değil",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = ExpiredRedDark
                            )
                            val queryDisplay = notFoundQuery.ifBlank { lastScannedBarcode }
                            if (queryDisplay.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Aranan/Okunan: $queryDisplay",
                                    fontSize = 12.sp,
                                    color = Slate700
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. ALT KISIM (BUTONLAR)
        Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // "Kapat" butonu: Hızlı sayım penceresini kapatır
                Surface(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_count_cancel_button"),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF1F5F9)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Kapat",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Slate700
                        )
                    }
                }

                // "Sayıma Ekle" butonu: Kutuda yazan adedi sayım listesine ekler/günceller ve kamerayı açık tutarak sonraki taramaya geçer.
                val isSaveEnabled = scannedProduct != null
                Button(
                    onClick = {
                        val prod = scannedProduct ?: return@Button
                        val qty = countQuantityText.toIntOrNull() ?: 0
                        onSaveCount(prod, qty)
                        val resolvedTitle = resolveProductDisplayName(prod, allProducts)
                        savedCountInSession += 1
                        lastSavedFeedback = "$resolvedTitle (Adet: $qty) eklendi • Sonraki ürünü okutun"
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
                        manualSearchQuery = ""
                        debouncedQuery = ""
                        pendingUnknownCode = ""
                        lastScannedBarcode = ""
                        isProductNotFound = false
                        notFoundQuery = ""
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    },
                    enabled = isSaveEnabled,
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("quick_count_save_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TurquoiseDark,
                        disabledContainerColor = Slate200
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = if (isSaveEnabled) Color.White else Slate500,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Sayıma Ekle",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = if (isSaveEnabled) Color.White else Slate500
                    )
                }
            }
        }
    }
}
