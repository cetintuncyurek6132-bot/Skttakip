package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.data.getDisplayBarcode
import com.example.data.getDisplayCode
import com.example.data.normalizeForSearch
import com.example.ui.screens.adetsel.AdetselAddProductConfirmDialog
import com.example.ui.screens.adetsel.AdetselBatchCompleteConfirmDialog
import com.example.ui.screens.adetsel.AdetselClearCompletedDialog
import com.example.ui.screens.adetsel.AdetselDeleteConfirmDialog
import com.example.ui.screens.adetsel.AdetselExportHostDialog
import com.example.ui.screens.adetsel.AdetselFilterChip
import com.example.ui.screens.adetsel.AdetselManualAddDialog
import com.example.ui.screens.adetsel.AdetselQuickCountBottomSheet
import com.example.ui.screens.adetsel.AdetselSayimDetailModal
import com.example.ui.screens.adetsel.AdetselSayimDialog
import com.example.ui.screens.adetsel.AdetselSharePreviewModal
import com.example.ui.screens.adetsel.AdetselSortOption
import com.example.ui.screens.adetsel.AdetselSummaryHeader
import com.example.ui.screens.adetsel.CompactYapilacakCard
import com.example.ui.screens.adetsel.CompactYapildiCard
import com.example.ui.screens.adetsel.barcodeEqualsNormalized
import com.example.ui.screens.adetsel.buildAdetselShareText
import com.example.ui.screens.adetsel.computeAdetselSummary
import com.example.ui.screens.adetsel.deduplicateYapilacakRecords
import com.example.ui.screens.adetsel.filterAndSortAdetselRecords
import com.example.ui.screens.adetsel.findDatabaseProductsForAdetselSearch
import com.example.ui.screens.adetsel.findStrictProductMatchByBarcodeOrCode
import com.example.ui.screens.adetsel.normalizeBarcodeToken
import com.example.ui.screens.adetsel.resolveAdetselCategory
import com.example.ui.screens.adetsel.resolveAdetselDisplayName
import com.example.ui.screens.adetsel.resolveProductDisplayName
import com.example.ui.screens.adetsel.resolveRecordsDisplayNames
import com.example.ui.screens.scanner.ScannerOpenMode
import com.example.ui.theme.ExpiredRed
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.NormalGreen
import com.example.ui.theme.NormalGreenBorder
import com.example.ui.theme.NormalGreenDark
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.ui.theme.TurquoiseContainer
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.theme.WarningBlueDark
import com.example.ui.viewmodel.AdetselViewModel
import com.example.util.HapticFeedbackHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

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
    @Suppress("UNUSED_PARAMETER") onOpenScanner: ((ScannerOpenMode) -> Unit)? = null,
    onNavigateToProducts: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onBackClick: () -> Unit = onNavigateToProducts
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val accentTint = if (isDark) TurquoiseLight else TurquoiseDark

    var selectedTab by remember { mutableStateOf(AdetselTab.YAPILACAK) }
    var searchQuery by remember { mutableStateOf("") }
    var debouncedDbSearchQuery by remember { mutableStateOf("") }
    var selectedResultFilter by remember { mutableStateOf("ALL") } // ALL, EKSIK, FAZLA, TAM
    var selectedCategory by remember { mutableStateOf("ALL") }
    var sortOption by remember { mutableStateOf(AdetselSortOption.RECENT) }

    var showBarcodeScanner by remember { mutableStateOf(false) }
    var showManualAddDialog by remember { mutableStateOf(false) }
    var showBatchCompleteConfirm by remember { mutableStateOf(false) }
    var showClearCompletedConfirm by remember { mutableStateOf(false) }
    var showExportModal by remember { mutableStateOf(false) }

    var candidateProductToAdd by remember { mutableStateOf<Product?>(null) }
    var countingKayit by remember { mutableStateOf<AdetselKayit?>(null) }
    var countingEditCountOnly by remember { mutableStateOf(false) }
    var initialModeForDialog by remember { mutableStateOf("TAM") }
    var itemToDelete by remember { mutableStateOf<AdetselKayit?>(null) }
    var sharePreviewRecords by remember { mutableStateOf<List<AdetselKayit>?>(null) }
    var sharePreviewTextMessage by remember { mutableStateOf("") }
    var selectedSayimDetail by remember { mutableStateOf<AdetselKayit?>(null) }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            debouncedDbSearchQuery = ""
        } else {
            delay(90L)
            debouncedDbSearchQuery = searchQuery
        }
    }

    LaunchedEffect(exportAdetselTrigger) {
        if (exportAdetselTrigger > 0) {
            showExportModal = true
        }
    }

    val distinctYapilacakList = remember(yapilacakList) {
        deduplicateYapilacakRecords(yapilacakList)
    }

    val existingYapilacakKeys = remember(distinctYapilacakList) {
        ExistingYapilacakKeys(distinctYapilacakList)
    }

    val summaryStats = remember(distinctYapilacakList, yapildiList) {
        computeAdetselSummary(distinctYapilacakList, yapildiList)
    }

    val availableCategories = remember(distinctYapilacakList, yapildiList, allProducts) {
        (distinctYapilacakList + yapildiList)
            .map { resolveAdetselCategory(it, allProducts) }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }

    LaunchedEffect(availableCategories) {
        if (selectedCategory != "ALL" && availableCategories.none { it.equals(selectedCategory, ignoreCase = true) }) {
            selectedCategory = "ALL"
        }
    }

    fun openShareSayimPreview(targetList: List<AdetselKayit>) {
        if (targetList.isEmpty()) {
            Toast.makeText(context, "Paylaşılacak sayım kaydı bulunamadı.", Toast.LENGTH_SHORT).show()
            return
        }
        val resolvedList = resolveRecordsDisplayNames(targetList, allProducts)
        sharePreviewRecords = resolvedList
        sharePreviewTextMessage = buildAdetselShareText(resolvedList, allProducts)
    }

    val filteredYapilacak by produceState(
        initialValue = distinctYapilacakList,
        searchQuery,
        distinctYapilacakList,
        selectedCategory,
        sortOption,
        allProducts
    ) {
        val qTrim = searchQuery.trim()
        value = withContext(Dispatchers.Default) {
            val searched = if (qTrim.isEmpty()) {
                distinctYapilacakList
            } else {
                val qNorm = qTrim.normalizeForSearch()
                val strictProd = findStrictProductMatchByBarcodeOrCode(qTrim, allProducts)
                distinctYapilacakList.filter { item ->
                    matchesAdetselRecordFast(item, qTrim, qNorm, allProducts, strictProd)
                }
            }
            val effectiveSort = if (sortOption == AdetselSortOption.DISCREPANCY_FIRST) AdetselSortOption.RECENT else sortOption
            filterAndSortAdetselRecords(searched, selectedCategory, effectiveSort, allProducts)
        }
    }

    val yapildiStatusOnlyList = remember(yapildiList, selectedResultFilter) {
        if (selectedResultFilter == "ALL") {
            yapildiList
        } else {
            yapildiList.filter { it.sayimSonucu == selectedResultFilter }
        }
    }

    val filteredYapildi by produceState(
        initialValue = yapildiStatusOnlyList,
        searchQuery,
        yapildiStatusOnlyList,
        selectedCategory,
        sortOption,
        allProducts
    ) {
        val qTrim = searchQuery.trim()
        value = withContext(Dispatchers.Default) {
            val searched = if (qTrim.isEmpty()) {
                yapildiStatusOnlyList
            } else {
                val qNorm = qTrim.normalizeForSearch()
                val strictProd = findStrictProductMatchByBarcodeOrCode(qTrim, allProducts)
                yapildiStatusOnlyList.filter { item ->
                    matchesAdetselRecordFast(item, qTrim, qNorm, allProducts, strictProd)
                }
            }
            filterAndSortAdetselRecords(searched, selectedCategory, sortOption, allProducts)
        }
    }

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

    // MODALLAR VE DİALOGLAR
    if (showBarcodeScanner) {
        AdetselQuickCountBottomSheet(
            allProducts = allProducts,
            existingRecords = distinctYapilacakList + yapildiList,
            onDismiss = { showBarcodeScanner = false },
            onSaveCount = { product, countedQty, notes ->
                if (adetselViewModel != null) {
                    adetselViewModel.saveDirectCount(product, countedQty, notes) {
                        val displayTitle = resolveProductDisplayName(product, allProducts)
                        Toast.makeText(context, "$displayTitle sayıma eklendi (Adet: $countedQty)", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    val existing = distinctYapilacakList.find { it.productId == product.id || (it.barkod.isNotBlank() && it.barkod == product.barkod) }
                        ?: yapildiList.find { it.productId == product.id || (it.barkod.isNotBlank() && it.barkod == product.barkod) }
                    if (existing != null) {
                        onSaveSayim(existing, "", 0, countedQty, notes)
                    } else {
                        onAddToAdetsel?.invoke(product) { _ -> }
                    }
                }
            }
        )
    }

    if (showManualAddDialog) {
        AdetselManualAddDialog(
            initialQuery = searchQuery,
            onDismiss = { showManualAddDialog = false },
            onAddProduct = { prod, initialQty, notes ->
                if (adetselViewModel != null) {
                    adetselViewModel.addToAdetsel(prod, initialQty, notes) { added ->
                        val msg = if (added) "${prod.urunAdi} sayım listesine eklendi" else "${prod.urunAdi} kaydı güncellendi"
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        selectedTab = AdetselTab.YAPILACAK
                        searchQuery = ""
                    }
                } else if (onAddToAdetsel != null) {
                    onAddToAdetsel(prod) { _ ->
                        selectedTab = AdetselTab.YAPILACAK
                        searchQuery = ""
                    }
                }
            }
        )
    }

    candidateProductToAdd?.let { product ->
        AdetselAddProductConfirmDialog(
            product = product,
            allProducts = allProducts,
            onConfirm = { p ->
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
            onDismiss = { candidateProductToAdd = null }
        )
    }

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

    itemToDelete?.let { kayit ->
        AdetselDeleteConfirmDialog(
            kayit = kayit,
            allProducts = allProducts,
            onConfirmDelete = {
                onDeleteKayit(kayit.id)
                itemToDelete = null
            },
            onDismiss = { itemToDelete = null }
        )
    }

    if (showClearCompletedConfirm) {
        AdetselClearCompletedDialog(
            onConfirmClear = {
                onClearCompleted()
                showClearCompletedConfirm = false
            },
            onDismiss = { showClearCompletedConfirm = false }
        )
    }

    if (showBatchCompleteConfirm) {
        AdetselBatchCompleteConfirmDialog(
            pendingCount = filteredYapilacak.size,
            onConfirm = {
                val targetBatch = filteredYapilacak
                if (adetselViewModel != null) {
                    adetselViewModel.completePendingBatchAsTam(targetBatch) { completedCount ->
                        Toast.makeText(context, "$completedCount ürün Tam olarak tamamlandı", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    targetBatch.forEach { rec ->
                        onSaveSayim(rec, "TAM", 0, maxOf(0, rec.sayilanAdet), rec.notlar)
                    }
                }
                showBatchCompleteConfirm = false
            },
            onDismiss = { showBatchCompleteConfirm = false }
        )
    }

    if (showExportModal) {
        AdetselExportHostDialog(
            context = context,
            pendingRecords = distinctYapilacakList,
            completedRecords = yapildiList,
            allProducts = allProducts,
            onDismiss = { showExportModal = false }
        )
    }

    val activePreviewList = sharePreviewRecords
    if (activePreviewList != null) {
        AdetselSharePreviewModal(
            records = activePreviewList,
            allProducts = allProducts,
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

    // ANA SAYFA DÜZENİ: Tek akıcı LazyColumn (üst özet kartı kaydırınca açılır, maksimum liste alanı)
    val sortCycle = remember(selectedTab) {
        if (selectedTab == AdetselTab.YAPILDI) {
            AdetselSortOption.entries
        } else {
            listOf(AdetselSortOption.RECENT, AdetselSortOption.NAME_ASC, AdetselSortOption.QTY_DESC)
        }
    }
    val hasExtraFilters = (selectedTab == AdetselTab.YAPILDI && yapildiList.isNotEmpty()) || availableCategories.size > 1

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("adetsel_main_list"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. KOMPAKT KURUMSAL ÖZET & HIZLI AKSİYON KARTI
        item(key = "adetsel_hero") {
            AdetselSummaryHeader(
                stats = summaryStats,
                onOpenQuickCount = { showBarcodeScanner = true },
                onOpenManualAdd = { showManualAddDialog = true },
                onShareClick = {
                    val listToShare = if (selectedTab == AdetselTab.YAPILDI) {
                        if (filteredYapildi.isNotEmpty()) filteredYapildi else yapildiList + distinctYapilacakList
                    } else {
                        if (filteredYapilacak.isNotEmpty()) filteredYapilacak else distinctYapilacakList + yapildiList
                    }
                    openShareSayimPreview(listToShare)
                },
                onExportClick = { showExportModal = true },
                onDiscrepancyFilterClick = { resultFilter ->
                    selectedTab = AdetselTab.YAPILDI
                    selectedResultFilter = resultFilter
                }
            )
        }

        // 2. SEKMELER (Kurumsal Segmented Switcher — Yapılacak / Yapıldı)
        item(key = "adetsel_tabs") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (isDark) MaterialTheme.colorScheme.surfaceVariant else Slate100,
                border = BorderStroke(
                    1.dp,
                    if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.4f) else Slate200
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AdetselTabButton(
                        title = "Yapılacak",
                        count = distinctYapilacakList.size,
                        isSelected = selectedTab == AdetselTab.YAPILACAK,
                        badgeActiveBg = TurquoiseLight.copy(alpha = 0.75f),
                        badgeActiveText = TurquoiseDark,
                        badgeInactiveBg = TurquoisePrimary.copy(alpha = 0.14f),
                        badgeInactiveText = accentTint,
                        onClick = { selectedTab = AdetselTab.YAPILACAK },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("adetsel_tab_yapilacak")
                    )
                    AdetselTabButton(
                        title = "Yapıldı",
                        count = yapildiList.size,
                        isSelected = selectedTab == AdetselTab.YAPILDI,
                        badgeActiveBg = NormalGreen.copy(alpha = 0.18f),
                        badgeActiveText = if (isDark) NormalGreenBorder else NormalGreenDark,
                        badgeInactiveBg = NormalGreen.copy(alpha = 0.14f),
                        badgeInactiveText = if (isDark) NormalGreenBorder else NormalGreenDark,
                        onClick = { selectedTab = AdetselTab.YAPILDI },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("adetsel_tab_yapildi")
                    )
                }
            }
        }

        // 3. TEK SATIR ARAMA + SIRALAMA ÇUBUĞU
        item(key = "adetsel_search_and_sort") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { input ->
                        searchQuery = input.replace("\n", "").replace("\r", "")
                    },
                    placeholder = {
                        Text(
                            text = "Ürün, kod veya barkod ara...",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Ara",
                            tint = accentTint,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    trailingIcon = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 2.dp)
                        ) {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        searchQuery = ""
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Aramayı Temizle",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showBarcodeScanner = true },
                                modifier = Modifier.testTag("adetsel_barcode_scanner_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QrCodeScanner,
                                    contentDescription = "Kamera ile Barkod Oku",
                                    tint = accentTint,
                                    modifier = Modifier.size(20.dp)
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
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentTint,
                        unfocusedBorderColor = if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.55f) else Slate200,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("adetsel_search_input")
                )

                // Sıralama Butonu (tek satırda yer tasarrufu)
                Surface(
                    onClick = {
                        val idx = sortCycle.indexOf(sortOption)
                        sortOption = sortCycle[(idx + 1) % sortCycle.size]
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.55f) else Slate200
                    ),
                    modifier = Modifier
                        .height(56.dp)
                        .testTag("adetsel_sort_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = "Sırala",
                            tint = accentTint,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = sortOption.label,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // 4. OPSİYONEL FİLTRE ÇİPLERİ (yalnızca Yapıldı sekmesinde veya birden fazla reyon varsa)
        if (hasExtraFilters) {
            item(key = "adetsel_filter_chips") {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectedTab == AdetselTab.YAPILDI && yapildiList.isNotEmpty()) {
                        item(key = "status_all") {
                            AdetselFilterChip(
                                label = "Tümü (${yapildiList.size})",
                                isSelected = selectedResultFilter == "ALL",
                                onClick = { selectedResultFilter = "ALL" },
                                color = TurquoiseDark
                            )
                        }
                        item(key = "status_eksik") {
                            AdetselFilterChip(
                                label = "Eksik (${summaryStats.eksikCount})",
                                isSelected = selectedResultFilter == "EKSIK",
                                onClick = { selectedResultFilter = "EKSIK" },
                                color = ExpiredRedDark
                            )
                        }
                        item(key = "status_fazla") {
                            AdetselFilterChip(
                                label = "Fazla (${summaryStats.fazlaCount})",
                                isSelected = selectedResultFilter == "FAZLA",
                                onClick = { selectedResultFilter = "FAZLA" },
                                color = WarningBlueDark
                            )
                        }
                        item(key = "status_tam") {
                            AdetselFilterChip(
                                label = "Tam (${summaryStats.tamCount})",
                                isSelected = selectedResultFilter == "TAM",
                                onClick = { selectedResultFilter = "TAM" },
                                color = NormalGreenDark
                            )
                        }
                    }

                    if (availableCategories.size > 1) {
                        item(key = "cat_all") {
                            AdetselFilterChip(
                                label = "Tüm Reyonlar",
                                isSelected = selectedCategory == "ALL",
                                onClick = { selectedCategory = "ALL" },
                                color = TurquoiseDark
                            )
                        }
                        items(availableCategories, key = { "cat_$it" }) { cat ->
                            AdetselFilterChip(
                                label = cat,
                                isSelected = selectedCategory.equals(cat, ignoreCase = true),
                                onClick = {
                                    selectedCategory = if (selectedCategory.equals(cat, ignoreCase = true)) "ALL" else cat
                                },
                                color = TurquoiseDark
                            )
                        }
                    }
                }
            }
        }

        // 5. LİSTE BAŞLIĞI VE TOPLU AKSİYON
        if (selectedTab == AdetselTab.YAPILACAK && filteredYapilacak.isNotEmpty()) {
            item(key = "yapilacak_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${filteredYapilacak.size} bekleyen ürün",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { showBatchCompleteConfirm = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("adetsel_batch_complete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DoneAll,
                            contentDescription = null,
                            tint = accentTint,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Tümünü Tam Say",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentTint
                        )
                    }
                }
            }
        } else if (selectedTab == AdetselTab.YAPILDI && yapildiList.isNotEmpty()) {
            item(key = "yapildi_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${filteredYapildi.size} tamamlanan kayıt",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { showClearCompletedConfirm = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("adetsel_clear_completed_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ClearAll,
                            contentDescription = null,
                            tint = ExpiredRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Geçmişi Temizle",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = ExpiredRed
                        )
                    }
                }
            }
        }

        // 6. LİSTE GÖVDESİ
        when (selectedTab) {
            AdetselTab.YAPILACAK -> {
                if (filteredYapilacak.isEmpty() && matchingDatabaseProducts.isEmpty()) {
                    item(key = "yapilacak_empty") {
                        val isSearching = searchQuery.isNotBlank()
                        val isCatFiltered = selectedCategory != "ALL"
                        AdetselEmptyState(
                            icon = Icons.AutoMirrored.Filled.FactCheck,
                            iconTint = accentTint,
                            iconBg = TurquoisePrimary.copy(alpha = 0.14f),
                            title = when {
                                isSearching -> "Eşleşen Ürün Bulunamadı"
                                isCatFiltered -> "$selectedCategory Reyonunda Bekleyen Yok"
                                else -> "Sayım Listesi Boş"
                            },
                            subtitle = when {
                                isSearching -> "Arama terimini değiştirebilir veya bu ürünü manuel olarak ekleyebilirsiniz."
                                isCatFiltered -> "Seçili reyon filtresini kaldırarak tüm ürünleri görebilirsiniz."
                                else -> "Kamera ile hızlı sayım başlatın, manuel ürün ekleyin veya Ürünler sayfasından aktarın."
                            },
                            primaryLabel = when {
                                isSearching -> "\"${searchQuery.trim()}\" Manuel Ekle"
                                isCatFiltered -> "Tüm Reyonları Göster"
                                else -> "Hızlı Sayım Başlat"
                            },
                            onPrimaryClick = {
                                when {
                                    isSearching -> showManualAddDialog = true
                                    isCatFiltered -> selectedCategory = "ALL"
                                    else -> showBarcodeScanner = true
                                }
                            },
                            secondaryLabel = if (isSearching) "Aramayı Temizle" else "Ürünler Sayfasına Git",
                            onSecondaryClick = {
                                if (isSearching) searchQuery = "" else onNavigateToProducts()
                            }
                        )
                    }
                } else {
                    items(filteredYapilacak, key = { it.id }) { kayit ->
                        CompactYapilacakCard(
                            kayit = kayit,
                            allProducts = allProducts,
                            onEditCount = {
                                initialModeForDialog = "TAM"
                                countingEditCountOnly = true
                                countingKayit = kayit
                            },
                            onQuickDelta = { delta ->
                                val nextQty = maxOf(0, kayit.sayilanAdet + delta)
                                HapticFeedbackHelper.triggerSuccessHaptic(context)
                                if (adetselViewModel != null) {
                                    adetselViewModel.updateAdetselSayilanAdet(kayit, nextQty, kayit.notlar)
                                } else {
                                    onUpdateSayilanAdet?.invoke(kayit, nextQty, kayit.notlar)
                                }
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
                                text = "Katalogdan Bulunan Ürünler (${matchingDatabaseProducts.size})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentTint,
                                modifier = Modifier.padding(top = if (filteredYapilacak.isNotEmpty()) 6.dp else 0.dp)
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
                                border = BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.4f))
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
                                            .background(TurquoisePrimary.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Inventory2,
                                            contentDescription = null,
                                            tint = accentTint,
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
                                        val badgeCode = dispCode.ifBlank { dispBarcode }.ifBlank { "-" }
                                        Text(
                                            text = "KOD: $badgeCode" + if (dispBarcode.isNotBlank() && dispBarcode != badgeCode) " • $dispBarcode" else "",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Button(
                                        onClick = { candidateProductToAdd = prod },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = TurquoiseDark),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("adetsel_db_add_button_${prod.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Ekle",
                                            fontSize = 12.sp,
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

                    if (searchQuery.isNotBlank()) {
                        item(key = "manual_add_search_cta") {
                            OutlinedButton(
                                onClick = { showManualAddDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.5f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = accentTint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "\"${searchQuery.trim()}\" Ürününü Manuel Ekle",
                                    fontWeight = FontWeight.Bold,
                                    color = accentTint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            AdetselTab.YAPILDI -> {
                if (filteredYapildi.isEmpty()) {
                    item(key = "yapildi_empty") {
                        val hasPendingMatches = searchQuery.isNotBlank() &&
                            (filteredYapilacak.isNotEmpty() || matchingDatabaseProducts.isNotEmpty())
                        val hasFilterActive = searchQuery.isNotBlank() || selectedResultFilter != "ALL" || selectedCategory != "ALL"
                        AdetselEmptyState(
                            icon = Icons.Default.CheckCircle,
                            iconTint = if (isDark) NormalGreenBorder else NormalGreenDark,
                            iconBg = NormalGreen.copy(alpha = 0.14f),
                            title = if (hasFilterActive) "Filtreye Uygun Kayıt Yok" else "Henüz Sayılan Ürün Yok",
                            subtitle = if (hasPendingMatches) {
                                "Aranan ürün 'Yapılacak' sekmesinde veya katalogda mevcut."
                            } else {
                                "Tamamlanan adetsel sayımlar burada listelenir."
                            },
                            primaryLabel = if (hasPendingMatches) "Yapılacak Sekmesinde Göster" else if (hasFilterActive) "Filtreleri Temizle" else null,
                            onPrimaryClick = {
                                if (hasPendingMatches) {
                                    selectedTab = AdetselTab.YAPILACAK
                                } else {
                                    searchQuery = ""
                                    selectedResultFilter = "ALL"
                                    selectedCategory = "ALL"
                                }
                            }
                        )
                    }
                } else {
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

@Composable
private fun AdetselTabButton(
    title: String,
    count: Int,
    isSelected: Boolean,
    badgeActiveBg: Color,
    badgeActiveText: Color,
    badgeInactiveBg: Color,
    badgeInactiveText: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        color = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        shadowElevation = if (isSelected && !isDark) 1.5.dp else 0.dp,
        border = if (isSelected) {
            BorderStroke(1.dp, if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.5f) else Slate200)
        } else {
            null
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (isSelected) {
                    if (isDark) Color.White else Slate900
                } else {
                    if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Slate700.copy(alpha = 0.72f)
                },
                maxLines = 1
            )
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (isSelected) badgeActiveBg else badgeInactiveBg
            ) {
                Text(
                    text = "$count",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isSelected) badgeActiveText else badgeInactiveText,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                )
            }
        }
    }
}

@Composable
private fun AdetselEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    primaryLabel: String? = null,
    onPrimaryClick: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 17.sp,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            if (primaryLabel != null && onPrimaryClick != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onPrimaryClick,
                    colors = ButtonDefaults.buttonColors(containerColor = TurquoiseDark),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = primaryLabel,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (secondaryLabel != null && onSecondaryClick != null) {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onSecondaryClick,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = secondaryLabel,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = iconTint
                    )
                }
            }
        }
    }
}
