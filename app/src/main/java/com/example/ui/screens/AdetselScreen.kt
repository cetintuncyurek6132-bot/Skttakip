package com.example.ui.screens
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdetselKayit
import com.example.data.Product
import com.example.data.getDisplayBarcode
import com.example.data.getDisplayCode
import com.example.data.getDisplayName
import com.example.data.normalizeForSearch
import com.example.ui.screens.BarcodeScannerSheet
import com.example.ui.screens.adetsel.AdetselQuickCountBottomSheet
import com.example.ui.viewmodel.AdetselViewModel
import com.example.util.HapticFeedbackHelper
import com.example.ui.screens.adetsel.AdetselFilterChip
import com.example.ui.screens.adetsel.AdetselSayimDialog
import com.example.ui.screens.adetsel.AdetselSayimDetailModal
import com.example.ui.screens.adetsel.AdetselSharePreviewModal
import com.example.ui.screens.adetsel.CompactYapilacakCard
import com.example.ui.screens.adetsel.CompactYapildiCard
import com.example.ui.screens.adetsel.barcodeEqualsNormalized
import com.example.ui.screens.adetsel.findDatabaseProductsForAdetselSearch
import com.example.ui.screens.adetsel.findStrictProductMatchByBarcodeOrCode
import com.example.ui.screens.adetsel.normalizeBarcodeToken
import com.example.ui.screens.adetsel.resolveAdetselDisplayName
import com.example.ui.screens.adetsel.resolveProductDisplayName
import com.example.ui.theme.ExpiredRed
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.NormalGreen
import com.example.ui.theme.NormalGreenDark
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.theme.WarningBlueDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import com.example.ui.screens.scanner.ScannerOpenMode

private val ADETSEL_TR_LOCALE: java.util.Locale = java.util.Locale.forLanguageTag("tr-TR")

private class ExistingYapilacakKeys(records: List<AdetselKayit>) {
    val productIds = HashSet<Int>(records.size)
    val barcodesUpper = HashSet<String>(records.size)
    val barcodeDigitsNoZero = HashSet<String>(records.size)
    val codesUpper = HashSet<String>(records.size)
    val codeDigitsNoZero = HashSet<String>(records.size)

    init {
        for (rec in records) {
            if (rec.productId > 0) productIds.add(rec.productId)
            val cleanBar = normalizeBarcodeToken(rec.barkod)
            if (cleanBar.isNotEmpty() && !cleanBar.startsWith("NO_BARCODE_")) {
                val compact = cleanBar.replace(" ", "").replace("-", "").uppercase(ADETSEL_TR_LOCALE)
                barcodesUpper.add(compact)
                if (!compact.any { it.isLetter() }) {
                    val noZero = compact.filter { it.isDigit() }.trimStart('0')
                    if (noZero.isNotEmpty()) barcodeDigitsNoZero.add(noZero)
                }
            }
            val cleanCode = normalizeBarcodeToken(rec.urunKodu)
            if (cleanCode.isNotEmpty()) {
                val compact = cleanCode.replace(" ", "").replace("-", "").uppercase(ADETSEL_TR_LOCALE)
                codesUpper.add(compact)
                if (!compact.any { it.isLetter() }) {
                    val noZero = compact.filter { it.isDigit() }.trimStart('0')
                    if (noZero.isNotEmpty()) codeDigitsNoZero.add(noZero)
                }
            }
        }
    }

    fun containsProduct(prod: Product): Boolean {
        if (prod.id > 0 && productIds.contains(prod.id)) return true
        val cleanBar = normalizeBarcodeToken(prod.barkod)
        if (cleanBar.isNotEmpty() && !cleanBar.startsWith("NO_BARCODE_")) {
            val compact = cleanBar.replace(" ", "").replace("-", "").uppercase(ADETSEL_TR_LOCALE)
            if (barcodesUpper.contains(compact)) return true
            if (!compact.any { it.isLetter() }) {
                val noZero = compact.filter { it.isDigit() }.trimStart('0')
                if (noZero.isNotEmpty() && barcodeDigitsNoZero.contains(noZero)) return true
            }
        }
        val cleanCode = normalizeBarcodeToken(prod.urunKodu)
        if (cleanCode.isNotEmpty()) {
            val compact = cleanCode.replace(" ", "").replace("-", "").uppercase(ADETSEL_TR_LOCALE)
            if (codesUpper.contains(compact)) return true
            if (!compact.any { it.isLetter() }) {
                val noZero = compact.filter { it.isDigit() }.trimStart('0')
                if (noZero.isNotEmpty() && codeDigitsNoZero.contains(noZero)) return true
            }
        }
        return false
    }
}

private fun matchesAdetselRecordFast(
    item: AdetselKayit,
    qTrim: String,
    qNorm: String,
    allProducts: List<Product>,
    matchedProd: Product?
): Boolean {
    if (qTrim.isEmpty()) return true
    if (item.urunAdi.normalizeForSearch().contains(qNorm) ||
        item.urunKodu.normalizeForSearch().contains(qNorm) ||
        item.barkod.normalizeForSearch().contains(qNorm)
    ) {
        return true
    }
    val resolvedName = resolveAdetselDisplayName(item, allProducts)
    if (resolvedName != item.urunAdi && resolvedName.normalizeForSearch().contains(qNorm)) {
        return true
    }
    if (barcodeEqualsNormalized(item.barkod, qTrim) ||
        barcodeEqualsNormalized(item.urunKodu, qTrim)
    ) {
        return true
    }
    if (matchedProd != null) {
        if (matchedProd.id > 0 && item.productId == matchedProd.id) return true
        if (barcodeEqualsNormalized(item.barkod, matchedProd.barkod) ||
            barcodeEqualsNormalized(item.urunKodu, matchedProd.urunKodu)
        ) {
            return true
        }
    }
    return false
}

enum class AdetselTab {
    YAPILACAK,
    YAPILDI
}

@Composable
fun AdetselScreen(
    yapilacakList: List<AdetselKayit>,
    yapildiList: List<AdetselKayit>,
    allProducts: List<Product> = emptyList(),
    adetselViewModel: AdetselViewModel? = null,
    exportAdetselTrigger: Int = 0,
    onAddToAdetsel: ((Product, ((Boolean) -> Unit)?) -> Unit)? = null,
    onSaveSayim: (kayit: AdetselKayit, sonuc: String, fark: Int, sayilanAdet: Int, notlar: String) -> Unit,
    onUpdateSayilanAdet: ((kayit: AdetselKayit, newSayilanAdet: Int, notlar: String) -> Unit)? = null,
    onUndoSayim: (AdetselKayit) -> Unit,
    onDeleteKayit: (Int) -> Unit,
    onClearCompleted: () -> Unit,
    onOpenScanner: ((ScannerOpenMode) -> Unit)? = null,
    onNavigateToProducts: () -> Unit,
    onBackClick: () -> Unit = onNavigateToProducts
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var selectedTab by remember { mutableStateOf(AdetselTab.YAPILACAK) }
    var searchQuery by remember { mutableStateOf("") }
    var debouncedDbSearchQuery by remember { mutableStateOf("") }
    var selectedResultFilter by remember { mutableStateOf("ALL") } // ALL, EKSIK, FAZLA, TAM
    var showBarcodeScanner by remember { mutableStateOf(false) }

    val searchFocusRequester = remember { FocusRequester() }
    var notFoundWarning by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            debouncedDbSearchQuery = ""
        } else {
            kotlinx.coroutines.delay(90L)
            debouncedDbSearchQuery = searchQuery
        }
    }

    LaunchedEffect(notFoundWarning) {
        if (notFoundWarning != null) {
            kotlinx.coroutines.delay(3500L)
            notFoundWarning = null
        }
    }

    val playScanBeep: () -> Unit = {
        com.example.util.SoundToneManager.playScannerFeedback(context, isSuccess = true)
        HapticFeedbackHelper.triggerSuccessHaptic(context)
    }

    var candidateProductToAdd by remember { mutableStateOf<Product?>(null) }
    var countingKayit by remember { mutableStateOf<AdetselKayit?>(null) }
    var countingEditCountOnly by remember { mutableStateOf(false) }
    var initialModeForDialog by remember { mutableStateOf("TAM") } // "TAM", "EKSIK", "FAZLA"
    var itemToDelete by remember { mutableStateOf<AdetselKayit?>(null) }
    var showClearCompletedConfirm by remember { mutableStateOf(false) }
    var showExportModal by remember { mutableStateOf(false) }
    var sharePreviewRecords by remember { mutableStateOf<List<AdetselKayit>?>(null) }
    var sharePreviewTextMessage by remember { mutableStateOf("") }
    var selectedSayimDetail by remember { mutableStateOf<AdetselKayit?>(null) }

    LaunchedEffect(exportAdetselTrigger) {
        if (exportAdetselTrigger > 0) {
            showExportModal = true
        }
    }

    val distinctYapilacakList = remember(yapilacakList) {
        yapilacakList.distinctBy { item ->
            when {
                item.barkod.isNotBlank() -> "B:${item.barkod.trim()}_${item.productId}"
                item.urunKodu.isNotBlank() -> "K:${item.urunKodu.trim()}_${item.productId}"
                item.productId > 0 -> "P:${item.productId}"
                else -> "N:${item.urunAdi.trim().lowercase(ADETSEL_TR_LOCALE)}_${item.id}"
            }
        }
    }

    val existingYapilacakKeys = remember(distinctYapilacakList) {
        ExistingYapilacakKeys(distinctYapilacakList)
    }

    fun openShareSayimPreview(targetList: List<AdetselKayit>) {
        if (targetList.isEmpty()) {
            Toast.makeText(context, "Paylaşılacak sayım kaydı bulunamadı.", Toast.LENGTH_SHORT).show()
            return
        }
        val sdf = java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", ADETSEL_TR_LOCALE)
        val dateStr = sdf.format(java.util.Date())
        val message = buildString {
            append("📋 *MAĞAZA ADETSEL SAYIM RAPORU*\n")
            append("📅 Tarih: $dateStr\n")
            val tamCount = targetList.count { it.yapildiMi && it.farkAdet == 0 }
            val fazlaCount = targetList.count { it.yapildiMi && it.farkAdet > 0 }
            val eksikCount = targetList.count { it.yapildiMi && it.farkAdet < 0 }
            append("📊 Toplam: ${targetList.size} Ürün | Tam: $tamCount | Fazla: $fazlaCount | Eksik: $eksikCount\n\n")

            targetList.forEachIndexed { index, r ->
                val emoji = when {
                    !r.yapildiMi -> "⏳"
                    r.farkAdet == 0 -> "✅"
                    r.farkAdet > 0 -> "➕"
                    else -> "🔻"
                }
                val statusText = when {
                    !r.yapildiMi -> "Bekliyor"
                    r.farkAdet == 0 -> "Tam (0 Fark)"
                    r.farkAdet > 0 -> "+${r.farkAdet} Fazla"
                    else -> "${r.farkAdet} Eksik"
                }
                val shareName = resolveAdetselDisplayName(r, allProducts)
                append("${index + 1}. $emoji *$shareName*\n")
                append("   • Kod: ${r.getDisplayCode()} | Durum: $statusText\n")
                val sayilanText = if (r.yapildiMi) "${r.sayilanAdet} Adet" else "Sayılmadı"
                append("   • Sistem: ${r.beklenenAdet} Adet | Sayılan: $sayilanText")
                if (r.notlar.isNotBlank()) {
                    append(" | Not: ${r.notlar}")
                }
                append("\n\n")
            }
        }
        sharePreviewRecords = targetList
        sharePreviewTextMessage = message
    }

    val asyncFilteredYapilacak by produceState(
        initialValue = distinctYapilacakList,
        searchQuery,
        distinctYapilacakList,
        allProducts
    ) {
        val qTrim = searchQuery.trim()
        value = if (qTrim.isEmpty()) {
            distinctYapilacakList
        } else {
            withContext(Dispatchers.Default) {
                val qNorm = qTrim.normalizeForSearch()
                val strictProd = findStrictProductMatchByBarcodeOrCode(qTrim, allProducts)
                distinctYapilacakList.filter { item ->
                    matchesAdetselRecordFast(item, qTrim, qNorm, allProducts, strictProd)
                }
            }
        }
    }
    val filteredYapilacak = if (searchQuery.isBlank()) distinctYapilacakList else asyncFilteredYapilacak

    val yapildiStatusOnlyList = remember(yapildiList, selectedResultFilter) {
        if (selectedResultFilter == "ALL") {
            yapildiList
        } else {
            yapildiList.filter { it.sayimSonucu == selectedResultFilter }
        }
    }

    val asyncFilteredYapildi by produceState(
        initialValue = yapildiStatusOnlyList,
        searchQuery,
        yapildiStatusOnlyList,
        allProducts
    ) {
        val qTrim = searchQuery.trim()
        value = if (qTrim.isEmpty()) {
            yapildiStatusOnlyList
        } else {
            withContext(Dispatchers.Default) {
                val qNorm = qTrim.normalizeForSearch()
                val strictProd = findStrictProductMatchByBarcodeOrCode(qTrim, allProducts)
                yapildiStatusOnlyList.filter { item ->
                    matchesAdetselRecordFast(item, qTrim, qNorm, allProducts, strictProd)
                }
            }
        }
    }
    val filteredYapildi = if (searchQuery.isBlank()) yapildiStatusOnlyList else asyncFilteredYapildi

    val asyncMatchingDatabaseProducts by produceState(
        initialValue = emptyList<Product>(),
        debouncedDbSearchQuery,
        allProducts,
        existingYapilacakKeys
    ) {
        val qTrim = debouncedDbSearchQuery.trim()
        value = if (qTrim.isEmpty()) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                findDatabaseProductsForAdetselSearch(qTrim, allProducts)
                    .filterNot { prod -> existingYapilacakKeys.containsProduct(prod) }
                    .take(15)
            }
        }
    }
    val matchingDatabaseProducts = if (searchQuery.isBlank()) emptyList() else asyncMatchingDatabaseProducts

    // HIZLI SAYIM MODAL BOTTOM SHEET (SAYFA İÇİ)
    if (showBarcodeScanner) {
        AdetselQuickCountBottomSheet(
            allProducts = allProducts,
            onDismiss = { showBarcodeScanner = false },
            onSaveCount = { product, countedQty ->
                if (adetselViewModel != null) {
                    adetselViewModel.saveDirectCount(product, countedQty) {
                        val displayTitle = resolveProductDisplayName(product, allProducts)
                        Toast.makeText(context, "$displayTitle sayıma eklendi (Adet: $countedQty)", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    val existing = distinctYapilacakList.find { it.productId == product.id || (it.barkod.isNotBlank() && it.barkod == product.barkod) }
                        ?: yapildiList.find { it.productId == product.id || (it.barkod.isNotBlank() && it.barkod == product.barkod) }
                    if (existing != null) {
                        onSaveSayim(existing, "", 0, countedQty, "")
                    } else {
                        onAddToAdetsel?.invoke(product) { _ -> }
                    }
                }
            }
        )
    }

    // SAYIMA ÜRÜN EKLE ONAY DİYALOĞU
    candidateProductToAdd?.let { product ->
        val systemStock = remember(product, allProducts) {
            val matchingStock = allProducts.filter {
                (it.barkod.isNotBlank() && it.barkod == product.barkod) ||
                (it.urunKodu.isNotBlank() && it.urunKodu == product.urunKodu)
            }.sumOf { it.stokAdedi }
            if (matchingStock > 0) matchingStock else product.stokAdedi
        }

        AlertDialog(
            onDismissRequest = { candidateProductToAdd = null },
            shape = RoundedCornerShape(16.dp),
            icon = {
                Surface(
                    shape = CircleShape,
                    color = TurquoisePrimary.copy(alpha = 0.15f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = null,
                            tint = TurquoiseDark,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            },
            title = {
                Text(
                    text = "Sayıma Ürün Ekle",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Ürün Detay Kartı
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Ürün Baş Harf Rozeti
                            Surface(
                                modifier = Modifier.size(44.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = TurquoisePrimary.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.3f))
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = product.getDisplayName().take(1).uppercase(java.util.Locale.forLanguageTag("tr-TR")),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 18.sp,
                                        color = TurquoiseDark
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = product.getDisplayName(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                if (product.urunKodu.isNotBlank()) {
                                    Text(
                                        text = "Kod: ${product.urunKodu}",
                                        fontSize = 11.5.sp,
                                        color = Slate500,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                if (product.barkod.isNotBlank() && !product.barkod.startsWith("NO_BARCODE_")) {
                                    Text(
                                        text = "Barkod: ${product.barkod}",
                                        fontSize = 11.sp,
                                        color = Slate500
                                    )
                                }
                            }
                        }
                    }

                    // Sistem Stoğu Bilgi Alanı
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = TurquoisePrimary.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Mevcut Sistem Stoğu:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Slate700
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = TurquoiseDark
                            ) {
                                Text(
                                    text = "$systemStock Adet",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = candidateProductToAdd ?: return@Button
                        if (onAddToAdetsel != null) {
                            onAddToAdetsel(p) { isSuccess ->
                                if (isSuccess) {
                                    Toast.makeText(context, "${p.urunAdi} sayım listesine eklendi", Toast.LENGTH_SHORT).show()
                                    selectedTab = AdetselTab.YAPILACAK
                                    searchQuery = ""
                                } else {
                                    Toast.makeText(context, "Bu ürün zaten sayım listesinde ekli!", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else {
                            Toast.makeText(context, "${p.urunAdi} sayıma eklenemedi.", Toast.LENGTH_SHORT).show()
                        }
                        candidateProductToAdd = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TurquoiseDark),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("adetsel_confirm_add_product_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sayıma Ekle", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { candidateProductToAdd = null },
                    modifier = Modifier.testTag("adetsel_cancel_add_product_button")
                ) {
                    Text("Vazgeç", color = Slate700, fontSize = 13.sp)
                }
            }
        )
    }

    // SAYIM DIALOGU (Adet Düzenleme & Tamamlama)
    countingKayit?.let { kayit ->
        AdetselSayimDialog(
            kayit = kayit,
            allProducts = allProducts,
            initialMode = initialModeForDialog,
            isEditCountOnly = countingEditCountOnly,
            onDismiss = {
                countingKayit = null
                countingEditCountOnly = false
            },
            onSaveQuantityOnly = { newQty, notlar ->
                if (onUpdateSayilanAdet != null) {
                    onUpdateSayilanAdet(kayit, newQty, notlar)
                } else if (adetselViewModel != null) {
                    adetselViewModel.updateAdetselSayilanAdet(kayit, newQty, notlar) {
                        Toast.makeText(context, "Raf adedi güncellendi: $newQty", Toast.LENGTH_SHORT).show()
                    }
                }
                countingKayit = null
                countingEditCountOnly = false
            },
            onSave = { sonuc, fark, newSayilanAdet, notlar ->
                onSaveSayim(kayit, sonuc, fark, newSayilanAdet, notlar)
                countingKayit = null
                countingEditCountOnly = false
            }
        )
    }

    // SİLME ONAY DIALOGU
    itemToDelete?.let { kayit ->
        val deleteDisplayName = remember(kayit, allProducts) {
            resolveAdetselDisplayName(kayit, allProducts)
        }
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            icon = {
                Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = ExpiredRed)
            },
            title = {
                Text(text = "Adetsel Kaydını Sil", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            },
            text = {
                Text(
                    text = "\"$deleteDisplayName\" kaydını listeden silmek istediğinize emin misiniz?",
                    fontSize = 13.sp,
                    color = Slate700
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteKayit(kayit.id)
                        itemToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpiredRed)
                ) {
                    Text("Sil", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("Vazgeç", color = Slate700)
                }
            }
        )
    }

    // TAMAMLANANLARI TEMİZLE ONAY DIALOGU
    if (showClearCompletedConfirm) {
        AlertDialog(
            onDismissRequest = { showClearCompletedConfirm = false },
            icon = {
                Icon(imageVector = Icons.Default.ClearAll, contentDescription = null, tint = ExpiredRed)
            },
            title = {
                Text(text = "Yapılan Sayımları Temizle", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            },
            text = {
                Text(
                    text = "Tamamlanmış tüm adetsel sayım geçmişi silinecektir.",
                    fontSize = 13.sp,
                    color = Slate700
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearCompleted()
                        showClearCompletedConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpiredRed)
                ) {
                    Text("Temizle", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCompletedConfirm = false }) {
                    Text("Vazgeç", color = Slate700)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // TAB ROW & İŞLEMLER
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                    // TAB 1: ADETSEL YAPILACAK
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedTab = AdetselTab.YAPILACAK },
                        color = if (selectedTab == AdetselTab.YAPILACAK) TurquoiseDark else Slate100,
                        shape = RoundedCornerShape(8.dp),
                        border = if (selectedTab == AdetselTab.YAPILACAK) null else BorderStroke(1.dp, Slate200)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "YAPILACAK",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selectedTab == AdetselTab.YAPILACAK) Color.White else Slate700
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (selectedTab == AdetselTab.YAPILACAK) Color.White.copy(alpha = 0.25f) else TurquoisePrimary.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "${distinctYapilacakList.size}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (selectedTab == AdetselTab.YAPILACAK) Color.White else TurquoiseDark,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    // TAB 2: ADETSEL YAPILDI
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedTab = AdetselTab.YAPILDI },
                        color = if (selectedTab == AdetselTab.YAPILDI) TurquoiseDark else Slate100,
                        shape = RoundedCornerShape(8.dp),
                        border = if (selectedTab == AdetselTab.YAPILDI) null else BorderStroke(1.dp, Slate200)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "YAPILDI",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selectedTab == AdetselTab.YAPILDI) Color.White else Slate700
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (selectedTab == AdetselTab.YAPILDI) Color.White.copy(alpha = 0.25f) else NormalGreen.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "${yapildiList.size}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (selectedTab == AdetselTab.YAPILDI) Color.White else NormalGreenDark,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    // Export, Share & Temizle Butonları
                    IconButton(
                        onClick = { showExportModal = true },
                        modifier = Modifier
                            .size(32.dp)
                            .background(TurquoisePrimary.copy(alpha = 0.12f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileDownload,
                            contentDescription = "Sayım Sonucunu Dışa Aktar (Excel/CSV)",
                            tint = TurquoiseDark,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            val listToShare = if (selectedTab == AdetselTab.YAPILDI) {
                                if (yapildiList.isNotEmpty()) yapildiList else distinctYapilacakList + yapildiList
                            } else {
                                if (distinctYapilacakList.isNotEmpty()) distinctYapilacakList else distinctYapilacakList + yapildiList
                            }
                            openShareSayimPreview(listToShare)
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .background(Color(0xFFE8F5E9), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "WhatsApp ile Paylaş",
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    if (selectedTab == AdetselTab.YAPILDI && yapildiList.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showClearCompletedConfirm = true },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, ExpiredRed.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpiredRed),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Icon(imageVector = Icons.Default.ClearAll, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Temizle", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

        // SEARCH & FILTER BAR
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            // SAYIM İÇİ ARAMA VE LİSTE FİLTRELEME ALANI (OutlinedTextField)
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { input ->
                    searchQuery = input.replace("\n", "").replace("\r", "")
                },
                placeholder = {
                    Text(
                        text = "Ürün adı, kodu veya barkod ara...",
                        fontSize = 12.5.sp,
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    searchQuery = ""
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
                        IconButton(
                            onClick = {
                                // Kullanıcıyı harici sayfaya yönlendirme, sayfa içi kamera aç
                                showBarcodeScanner = true
                            },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("adetsel_barcode_scanner_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = "Kamera ile Barkod Oku",
                                tint = TurquoiseDark,
                                modifier = Modifier.size(21.dp)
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
                    },
                    onDone = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    }
                ),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TurquoiseDark,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(searchFocusRequester)
                    .testTag("adetsel_search_input")
            )

            // 3. ÜRÜN BULUNAMAZSA KIRMIZI UYARI ROZETİ
            AnimatedVisibility(
                visible = notFoundWarning != null,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it }
            ) {
                notFoundWarning?.let { warningText ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = ExpiredRedDark,
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = warningText,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = { notFoundWarning = null },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Kapat",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            // YAPILDI TAB FILTER PILLS (TÜMÜ, EKSİK, FAZLA, TAM)
            if (selectedTab == AdetselTab.YAPILDI && yapildiList.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val eksikCount = remember(yapildiList) { yapildiList.count { it.sayimSonucu == "EKSIK" } }
                    val fazlaCount = remember(yapildiList) { yapildiList.count { it.sayimSonucu == "FAZLA" } }
                    val tamCount = remember(yapildiList) { yapildiList.count { it.sayimSonucu == "TAM" } }

                    AdetselFilterChip(
                        label = "Tümü (${yapildiList.size})",
                        isSelected = selectedResultFilter == "ALL",
                        onClick = { selectedResultFilter = "ALL" },
                        color = TurquoiseDark
                    )
                    AdetselFilterChip(
                        label = "Eksik ($eksikCount)",
                        isSelected = selectedResultFilter == "EKSIK",
                        onClick = { selectedResultFilter = "EKSIK" },
                        color = ExpiredRedDark
                    )
                    AdetselFilterChip(
                        label = "Fazla ($fazlaCount)",
                        isSelected = selectedResultFilter == "FAZLA",
                        onClick = { selectedResultFilter = "FAZLA" },
                        color = WarningBlueDark
                    )
                    AdetselFilterChip(
                        label = "Tam ($tamCount)",
                        isSelected = selectedResultFilter == "TAM",
                        onClick = { selectedResultFilter = "TAM" },
                        color = NormalGreenDark
                    )
                }
            }
        }

        // CONTENT BODY
        when (selectedTab) {
            AdetselTab.YAPILACAK -> {
                if (filteredYapilacak.isEmpty() && matchingDatabaseProducts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(TurquoisePrimary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.FactCheck,
                                    contentDescription = null,
                                    tint = TurquoiseDark,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (searchQuery.isNotEmpty()) "Ürün bulunamadı" else "Sayım Listesi Boş",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (searchQuery.isNotEmpty()) "Arama terimini kontrol edin veya kamera ile barkod okutun." else "Ürün detayından 'Sayıma Ekle' butonuna dokunarak veya yukarıdan ürün arayarak listeye aktarabilirsiniz.",
                                fontSize = 12.sp,
                                color = Slate500,
                                textAlign = TextAlign.Center,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                            if (searchQuery.isEmpty()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = onNavigateToProducts,
                                    colors = ButtonDefaults.buttonColors(containerColor = TurquoiseDark),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Ürünler Sayfasına Git", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp, top = 8.dp)
                    ) {
                        items(filteredYapilacak, key = { it.id }) { kayit ->
                            CompactYapilacakCard(
                                kayit = kayit,
                                allProducts = allProducts,
                                onEditCount = {
                                    initialModeForDialog = "TAM"
                                    countingEditCountOnly = true
                                    countingKayit = kayit
                                },
                                onCompleteClick = {
                                    initialModeForDialog = "TAM"
                                    countingEditCountOnly = false
                                    countingKayit = kayit
                                },
                                onDelete = { itemToDelete = kayit }
                            )
                        }

                        if (searchQuery.isNotBlank() && matchingDatabaseProducts.isNotEmpty()) {
                            item(key = "db_search_header") {
                                Text(
                                    text = "Veritabanından Bulunan Ürünler (${matchingDatabaseProducts.size})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TurquoiseDark,
                                    modifier = Modifier.padding(top = if (filteredYapilacak.isNotEmpty()) 6.dp else 0.dp, bottom = 2.dp)
                                )
                            }

                            items(matchingDatabaseProducts, key = { "db_${it.id}_${it.barkod}_${it.urunKodu}" }) { prod ->
                                val dispName = resolveProductDisplayName(prod, allProducts)
                                val dispCode = prod.getDisplayCode()
                                val dispBarcode = prod.getDisplayBarcode().takeIf { !it.startsWith("NO_BARCODE_") }.orEmpty()
                                Surface(
                                    onClick = { candidateProductToAdd = prod },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("adetsel_db_product_card_${prod.id}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.35f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(TurquoisePrimary.copy(alpha = 0.12f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Inventory2,
                                                contentDescription = null,
                                                tint = TurquoiseDark,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 10.dp)
                                        ) {
                                            Text(
                                                text = dispName,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val badgeCode = dispCode.ifBlank { dispBarcode }.ifBlank { "-" }
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = Slate100
                                                ) {
                                                    Text(
                                                        text = "KOD: $badgeCode",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Slate700,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                                    )
                                                }
                                                if (dispBarcode.isNotBlank() && dispBarcode != badgeCode) {
                                                    Text(
                                                        text = dispBarcode,
                                                        fontSize = 11.sp,
                                                        color = Slate500,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }

                                        Button(
                                            onClick = { candidateProductToAdd = prod },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = TurquoiseDark),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .height(36.dp)
                                                .testTag("adetsel_db_add_button_${prod.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Sayıma Ekle",
                                                fontSize = 11.5.sp,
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
                    }
                }
            }

            AdetselTab.YAPILDI -> {
                if (filteredYapildi.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(NormalGreen.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = NormalGreenDark,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (searchQuery.isNotEmpty() || selectedResultFilter != "ALL") "Filtreye uygun kayıt yok" else "Henüz Sayılan Ürün Yok",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (searchQuery.isNotBlank() && (filteredYapilacak.isNotEmpty() || matchingDatabaseProducts.isNotEmpty())) {
                                    "Aranan ürün 'YAPILACAK' sekmesinde veya veritabanında mevcut."
                                } else {
                                    "Tamamlanan adetsel sayımlar burada listelenir."
                                },
                                fontSize = 12.sp,
                                color = Slate500,
                                textAlign = TextAlign.Center
                            )
                            if (searchQuery.isNotBlank() && (filteredYapilacak.isNotEmpty() || matchingDatabaseProducts.isNotEmpty())) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = { selectedTab = AdetselTab.YAPILACAK },
                                    colors = ButtonDefaults.buttonColors(containerColor = TurquoiseDark),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text("YAPILACAK Sekmesinde Göster", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp, top = 8.dp)
                    ) {
                        items(filteredYapildi, key = { it.id }) { kayit ->
                            CompactYapildiCard(
                                kayit = kayit,
                                allProducts = allProducts,
                                onUndo = { onUndoSayim(kayit) },
                                onDelete = { itemToDelete = kayit },
                                onEditCount = {
                                    initialModeForDialog = kayit.sayimSonucu.ifBlank { "TAM" }
                                    countingEditCountOnly = false
                                    countingKayit = kayit
                                },
                                onViewDetail = { selectedSayimDetail = kayit }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showExportModal) {
        val allSayimRecords = distinctYapilacakList + yapildiList
        com.example.ui.components.ModuleExportDialog(
            title = "Sayım Sonucunu Dışa Aktar",
            subtitle = "Mağaza sayım sonuçlarını (Barkod, Ürün Adı, Sistem Stoğu, Sayılan, Fark) dışa aktarın.",
            recordCountText = "${allSayimRecords.size} Sayım Kaydı (${distinctYapilacakList.size} Yapılacak, ${yapildiList.size} Yapıldı)",
            onExportCsvDownload = {
                if (allSayimRecords.isEmpty()) {
                    Toast.makeText(context, "Dışa aktarılacak sayım kaydı bulunamadı.", Toast.LENGTH_SHORT).show()
                } else {
                    val csv = com.example.util.BackupExportHelper.exportAdetselSayimToCsv(allSayimRecords)
                    val fileName = com.example.util.BackupExportHelper.generateBackupFileName("adetsel_sayim_listesi", "csv")
                    val res = com.example.util.BackupExportHelper.saveFileToDownloads(context, csv, fileName, "text/csv")
                    if (res.isSuccess) {
                        Toast.makeText(context, "✅ CSV dosyası İndirilenler klasörüne kaydedildi:\n$fileName", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(context, "Kayıt hatası: ${res.exceptionOrNull()?.localizedMessage}", Toast.LENGTH_SHORT).show()
                    }
                    showExportModal = false
                }
            },
            onExportCsvShare = {
                if (allSayimRecords.isEmpty()) {
                    Toast.makeText(context, "Dışa aktarılacak sayım kaydı bulunamadı.", Toast.LENGTH_SHORT).show()
                } else {
                    val csv = com.example.util.BackupExportHelper.exportAdetselSayimToCsv(allSayimRecords)
                    val fileName = com.example.util.BackupExportHelper.generateBackupFileName("adetsel_sayim_listesi", "csv")
                    com.example.util.BackupExportHelper.shareFile(
                        context = context,
                        content = csv,
                        fileName = fileName,
                        mimeType = "text/csv",
                        subject = "Adetsel Sayım Listesi (CSV)",
                        bodyText = "Ekli CSV dosyasında ${allSayimRecords.size} adet sayım kaydı bulunmaktadır."
                    )
                    showExportModal = false
                }
            },
            onExportTxtDownload = {
                if (allSayimRecords.isEmpty()) {
                    Toast.makeText(context, "Dışa aktarılacak sayım kaydı bulunamadı.", Toast.LENGTH_SHORT).show()
                } else {
                    val txt = com.example.util.BackupExportHelper.exportAdetselSayimToTxt(allSayimRecords)
                    val fileName = com.example.util.BackupExportHelper.generateBackupFileName("adetsel_sayim_raporu", "txt")
                    val res = com.example.util.BackupExportHelper.saveFileToDownloads(context, txt, fileName, "text/plain")
                    if (res.isSuccess) {
                        Toast.makeText(context, "✅ Metin raporu İndirilenler klasörüne kaydedildi:\n$fileName", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(context, "Kayıt hatası: ${res.exceptionOrNull()?.localizedMessage}", Toast.LENGTH_SHORT).show()
                    }
                    showExportModal = false
                }
            },
            onExportTxtShare = {
                if (allSayimRecords.isEmpty()) {
                    Toast.makeText(context, "Dışa aktarılacak sayım kaydı bulunamadı.", Toast.LENGTH_SHORT).show()
                } else {
                    val txt = com.example.util.BackupExportHelper.exportAdetselSayimToTxt(allSayimRecords)
                    val fileName = com.example.util.BackupExportHelper.generateBackupFileName("adetsel_sayim_raporu", "txt")
                    com.example.util.BackupExportHelper.shareFile(
                        context = context,
                        content = txt,
                        fileName = fileName,
                        mimeType = "text/plain",
                        subject = "Adetsel Sayım Raporu (.txt)",
                        bodyText = "Ekli metin raporunda mağaza sayım sonuçları (Barkod, Ürün Adı, Sistem Stoğu, Sayılan, Fark) yer almaktadır."
                    )
                    showExportModal = false
                }
            },
            onExportJsonDownload = {
                if (allSayimRecords.isEmpty()) {
                    Toast.makeText(context, "Dışa aktarılacak sayım kaydı bulunamadı.", Toast.LENGTH_SHORT).show()
                } else {
                    val json = com.example.util.BackupExportHelper.exportAdetselSayimToJson(allSayimRecords)
                    val fileName = com.example.util.BackupExportHelper.generateBackupFileName("adetsel_sayim_listesi", "json")
                    val res = com.example.util.BackupExportHelper.saveFileToDownloads(context, json, fileName, "application/json")
                    if (res.isSuccess) {
                        Toast.makeText(context, "✅ JSON yedeği İndirilenler klasörüne kaydedildi:\n$fileName", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(context, "Kayıt hatası: ${res.exceptionOrNull()?.localizedMessage}", Toast.LENGTH_SHORT).show()
                    }
                    showExportModal = false
                }
            },
            onExportJsonShare = {
                if (allSayimRecords.isEmpty()) {
                    Toast.makeText(context, "Dışa aktarılacak sayım kaydı bulunamadı.", Toast.LENGTH_SHORT).show()
                } else {
                    val json = com.example.util.BackupExportHelper.exportAdetselSayimToJson(allSayimRecords)
                    val fileName = com.example.util.BackupExportHelper.generateBackupFileName("adetsel_sayim_listesi", "json")
                    com.example.util.BackupExportHelper.shareFile(
                        context = context,
                        content = json,
                        fileName = fileName,
                        mimeType = "application/json",
                        subject = "Adetsel Sayım Listesi JSON Yedeği",
                        bodyText = "Ekli JSON dosyasında ${allSayimRecords.size} adet sayım kaydı bulunmaktadır."
                    )
                    showExportModal = false
                }
            },
            onDismiss = { showExportModal = false }
        )
    }

    val activePreviewList = sharePreviewRecords
    if (activePreviewList != null) {
        AdetselSharePreviewModal(
            records = activePreviewList,
            formattedTextMessage = sharePreviewTextMessage,
            onDismiss = { sharePreviewRecords = null }
        )
    }

    selectedSayimDetail?.let { detailKayit ->
        AdetselSayimDetailModal(
            kayit = detailKayit,
            allProducts = allProducts,
            onEditCount = {
                initialModeForDialog = detailKayit.sayimSonucu.ifBlank { "TAM" }
                countingEditCountOnly = false
                countingKayit = detailKayit
            },
            onDismiss = { selectedSayimDetail = null }
        )
    }
}
