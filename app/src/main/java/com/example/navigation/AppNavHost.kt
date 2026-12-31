package com.example.navigation

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.data.AdetselKayit
import com.example.data.Product
import com.example.ui.DashboardState
import com.example.ui.MainViewModel
import com.example.ui.ProductFilter
import com.example.ui.ProductGroupFilter
import com.example.ui.components.LocalTriggerGlobalLoading
import com.example.ui.screens.AdetselScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.CsvScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.InventoryTrackingScreen
import com.example.ui.screens.ProductsScreen
import com.example.ui.screens.TakipScreen
import com.example.ui.screens.scanner.ScannerOpenMode
import com.example.ui.viewmodel.AdetselViewModel
import com.example.ui.viewmodel.InventoryViewModel
import com.example.ui.viewmodel.SettingsViewModel

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition

@Composable
fun AppNavHost(
    navController: NavHostController,
    innerPadding: PaddingValues,
    pagerState: PagerState,
    context: Context,
    dashboardState: DashboardState,
    allProducts: List<Product>,
    filteredProducts: List<Product>,
    yapilacakAdetsel: List<AdetselKayit>,
    yapildiAdetsel: List<AdetselKayit>,
    stockLogs: List<com.example.data.StockLog> = emptyList(),
    searchQuery: String,
    selectedFilter: ProductFilter,
    selectedGroupFilter: ProductGroupFilter,
    startDateFilter: Long?,
    endDateFilter: Long?,
    isDarkMode: Boolean,
    isBatterySaverMode: Boolean,
    soundEffectsEnabled: Boolean,
    vibrationEnabled: Boolean,
    inventoryViewModel: InventoryViewModel,
    settingsViewModel: SettingsViewModel,
    mainViewModel: MainViewModel,
    adetselViewModel: AdetselViewModel,
    navigateToTab: (String) -> Unit,
    onOpenScanner: (mode: ScannerOpenMode) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenNotifications: () -> Unit,
    addTakipTrigger: Int = 0,
    exportTakipTrigger: Int = 0,
    exportAdetselTrigger: Int = 0
) {
    NavHost(
        navController = navController,
        startDestination = "main",
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None }
    ) {
        // 4 ANA SEKME (HORIZONTAL PAGER İLE DÜZENLİ GEÇİŞ)
        composable(
            route = "main",
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            val triggerGlobalLoading = LocalTriggerGlobalLoading.current
            val sktProductCount = remember(allProducts) {
                allProducts.count { it.sktTarihi > 0L && it.stokAdedi > 0 }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = false,
                beyondViewportPageCount = 0,
                key = { page ->
                    when (page) {
                        0 -> "panel"
                        1 -> "products"
                        2 -> "takip"
                        3 -> "adetsel"
                        else -> page.toString()
                    }
                }
            ) { page ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val offsetFraction = pagerState.currentPageOffsetFraction
                            if (pagerState.currentPage == page && offsetFraction == 0f) {
                                alpha = 1f
                                scaleX = 1f
                                scaleY = 1f
                            } else {
                                val pageOffset = kotlin.math.abs(
                                    (pagerState.currentPage - page) + offsetFraction
                                ).coerceIn(0f, 1f)
                                alpha = 1f - (0.5f * pageOffset)
                                val scale = 1f - (0.05f * pageOffset)
                                scaleX = scale
                                scaleY = scale
                            }
                        }
                ) {
                    when (page) {
                        0 -> {
                            // 1. ANA SAYFA (PANEL / GÖSTERGE PANELİ)
                            val dedupedPendingAdetselCount = remember(yapilacakAdetsel) {
                                com.example.ui.screens.adetsel.deduplicateYapilacakRecords(yapilacakAdetsel).size
                            }
                            DashboardScreen(
                                state = dashboardState,
                                products = allProducts,
                                pendingAdetselCount = dedupedPendingAdetselCount,
                                onQuickActionClick = { action ->
                                    when (action) {
                                        "add_product" -> {
                                            triggerGlobalLoading()
                                            inventoryViewModel.openAddProductModal()
                                        }
                                        "scan" -> onOpenScanner(ScannerOpenMode.BARCODE_SEARCH)
                                        "analytics" -> navigateToTab("analytics")
                                        "envanter" -> navigateToTab("envanter")
                                        "csv" -> navigateToTab("csv")
                                        "adetsel" -> navigateToTab("adetsel")
                                        "reports", "takip" -> navigateToTab("takip")
                                        else -> navigateToTab("products")
                                    }
                                },
                                onFilterSelectAndNavigate = { filter ->
                                    inventoryViewModel.onFilterSelected(filter)
                                    navigateToTab("products")
                                },
                                onProductClick = { prod ->
                                    triggerGlobalLoading()
                                    inventoryViewModel.openProductDetailModal(prod)
                                },
                                onViewAllProductsClick = {
                                    inventoryViewModel.onFilterSelected(ProductFilter.ALL)
                                    navigateToTab("products")
                                },
                                onAvatarClick = onOpenProfile,
                                onNotificationClick = onOpenNotifications
                            )
                        }
                        1 -> {
                            // 2. ÜRÜNLER (PRODUCTS)
                            ProductsScreen(
                                products = filteredProducts,
                                allProducts = allProducts,
                                stockLogs = stockLogs,
                                totalRegisteredCount = sktProductCount,
                                searchQuery = searchQuery,
                                selectedFilter = selectedFilter,
                                selectedGroupFilter = selectedGroupFilter,
                                startDateFilter = startDateFilter,
                                endDateFilter = endDateFilter,
                                onSearchQueryChange = { q -> inventoryViewModel.onSearchQueryChanged(q) },
                                onFilterSelect = { f -> inventoryViewModel.onFilterSelected(f) },
                                onGroupFilterSelect = { group -> inventoryViewModel.onGroupFilterSelected(group) },
                                onDateRangeSelect = { start, end -> inventoryViewModel.setDateRangeFilter(start, end) },
                                onClearDateRange = { inventoryViewModel.clearDateRangeFilter() },
                                onProductClick = { prod ->
                                    triggerGlobalLoading()
                                    inventoryViewModel.openProductDetailModal(prod)
                                },
                                onDeleteProduct = { prod -> inventoryViewModel.deleteProduct(prod) },
                                onAddProductClick = {
                                    triggerGlobalLoading()
                                    inventoryViewModel.openAddProductModal()
                                },
                                onQuickAddSkt = { prod ->
                                    triggerGlobalLoading()
                                    inventoryViewModel.openAddSktModal(prod)
                                },
                                onOpenQrFixMode = { onOpenScanner(ScannerOpenMode.LABEL_FIX) }
                            )
                        }
                        2 -> {
                            // 3. İADE & DEPO RED TAKİBİ
                            TakipScreen(
                                products = allProducts,
                                onBackClick = { navigateToTab("panel") },
                                onOpenScanner = { onOpenScanner(ScannerOpenMode.BARCODE_SEARCH) },
                                addTakipTrigger = addTakipTrigger,
                                exportTakipTrigger = exportTakipTrigger
                            )
                        }
                        3 -> {
                            // 4. ADETSEL SAYIM
                            AdetselScreen(
                                yapilacakList = yapilacakAdetsel,
                                yapildiList = yapildiAdetsel,
                                allProducts = allProducts,
                                adetselViewModel = adetselViewModel,
                                exportAdetselTrigger = exportAdetselTrigger,
                                onAddToAdetsel = { prod, onComplete ->
                                    adetselViewModel.addToAdetsel(prod, onComplete)
                                },
                                onSaveSayim = { kayit, sonuc, fark, sayilanAdet, notlar ->
                                    adetselViewModel.saveAdetselSayim(
                                        kayit = kayit,
                                        sonuc = sonuc,
                                        fark = fark,
                                        sayilanAdet = sayilanAdet,
                                        notlar = notlar
                                    ) {
                                        val displayName = com.example.ui.screens.adetsel.resolveAdetselDisplayName(kayit, allProducts)
                                        val msg = when (sonuc) {
                                            "EKSIK" -> "$displayName ($fark Adet Eksik) kaydedildi"
                                            "FAZLA" -> "$displayName (+$fark Fazla) kaydedildi"
                                            else -> if (kayit.yapildiMi) "$displayName ($sayilanAdet Adet) güncellendi" else "$displayName sayıldı olarak kaydedildi"
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onUpdateSayilanAdet = { kayit, newSayilanAdet, notlar ->
                                    adetselViewModel.updateAdetselSayilanAdet(
                                        kayit = kayit,
                                        newSayilanAdet = newSayilanAdet,
                                        notlar = notlar
                                    ) {
                                        val displayName = com.example.ui.screens.adetsel.resolveAdetselDisplayName(kayit, allProducts)
                                        Toast.makeText(context, "$displayName raf adedi güncellendi: $newSayilanAdet", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onUndoSayim = { kayit ->
                                    adetselViewModel.undoAdetselKayit(kayit)
                                    val displayName = com.example.ui.screens.adetsel.resolveAdetselDisplayName(kayit, allProducts)
                                    Toast.makeText(context, "$displayName sayım listesine geri alındı.", Toast.LENGTH_SHORT).show()
                                },
                                onDeleteKayit = { id ->
                                    adetselViewModel.deleteAdetselKayit(id)
                                },
                                onClearCompleted = {
                                    adetselViewModel.clearCompletedAdetselKayitlar()
                                    Toast.makeText(context, "Tamamlanan sayımlar temizlendi", Toast.LENGTH_SHORT).show()
                                },
                                onOpenScanner = onOpenScanner,
                                onNavigateToProducts = { navigateToTab("products") },
                                onBackClick = { navigateToTab("panel") }
                            )
                        }
                    }
                }
            }
        }

        // 5. CSV VERİ AKTARIMI & AYARLAR (TAM EKRAN ALT SAYFA)
        composable(
            route = "csv",
            enterTransition = { fadeIn(animationSpec = tween(140)) },
            exitTransition = { fadeOut(animationSpec = tween(140)) },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { fadeOut(animationSpec = tween(140)) }
        ) {
            val barcodeSoundId by settingsViewModel.barcodeSoundId.collectAsState()
            val labelFixSoundId by settingsViewModel.labelFixSoundId.collectAsState()
            CsvScreen(
                isDarkMode = isDarkMode,
                isBatterySaverMode = isBatterySaverMode,
                soundEffectsEnabled = soundEffectsEnabled,
                vibrationEnabled = vibrationEnabled,
                barcodeSoundId = barcodeSoundId,
                onUpdateBarcodeSound = { toneId -> settingsViewModel.updateBarcodeSound(toneId) },
                labelFixSoundId = labelFixSoundId,
                onUpdateLabelFixSound = { toneId -> settingsViewModel.updateLabelFixSound(toneId) },
                products = allProducts,
                onToggleDarkMode = { settingsViewModel.toggleDarkMode() },
                onToggleBatterySaverMode = { settingsViewModel.toggleBatterySaverMode() },
                onToggleSoundEffects = { settingsViewModel.toggleSoundEffects() },
                onToggleVibration = { settingsViewModel.toggleVibration() },
                onFixAndRepairDatabase = { callback -> settingsViewModel.fixAndRepairDatabase(callback) },
                onImportLines = { lines ->
                    inventoryViewModel.importCsvLines(lines) { isLoading: Boolean, msg: String ->
                        if (isLoading) mainViewModel.showLoading(msg) else mainViewModel.hideLoading()
                    }
                },
                onImportLinesAsync = { lines, onComplete ->
                    inventoryViewModel.importCsvLinesAsync(
                        lines = lines,
                        onLoadingChange = { isLoading: Boolean, msg: String ->
                            if (isLoading) mainViewModel.showLoading(msg) else mainViewModel.hideLoading()
                        },
                        onComplete = onComplete
                    )
                },
                onResetDatabase = {
                    settingsViewModel.resetAllData { isLoading: Boolean, msg: String ->
                        if (isLoading) mainViewModel.showLoading(msg) else mainViewModel.hideLoading()
                    }
                    com.example.data.DepoIadeManager.clearAllRecords(context)
                    context.getSharedPreferences("depo_iade_takip_prefs", Context.MODE_PRIVATE).edit().clear().apply()
                    // Clear all temporary calendar and search caches from SharedPreferences
                    listOf(
                        "morning_routine_prefs",
                        "skt_calendar_prefs",
                        "search_cache_prefs",
                        "skt_search_prefs"
                    ).forEach { prefName ->
                        context.getSharedPreferences(prefName, Context.MODE_PRIVATE).edit().clear().apply()
                    }
                },
                onRestoreSeedData = {
                    settingsViewModel.restoreDefaultSeedData { isLoading: Boolean, msg: String ->
                        if (isLoading) mainViewModel.showLoading(msg) else mainViewModel.hideLoading()
                    }
                },
                onOpenQrFixMode = { onOpenScanner(ScannerOpenMode.LABEL_FIX) },
                onExportJsonBackup = { cb -> settingsViewModel.createUnifiedBackupJson(context, cb) },
                onExportCountAndIadeJson = { cb -> settingsViewModel.createCountAndIadeBackupJson(context, cb) },
                onSaveLocalBackup = { tag, cb -> settingsViewModel.saveLocalBackup(context, tag, cb) },
                onGetLocalBackups = { settingsViewModel.getLocalBackups(context) },
                onRestoreFromJson = { json, merge, cb -> settingsViewModel.restoreFromJson(context, json, merge, cb) },
                onBackClick = {
                    if (!navController.popBackStack()) {
                        navigateToTab("panel")
                    }
                }
            )
        }

        // 6. ANALİZ VE İSTATİSTİKLER (ANALYTICS & CHARTS)
        composable(
            route = "analytics",
            enterTransition = { fadeIn(animationSpec = tween(140)) },
            exitTransition = { fadeOut(animationSpec = tween(140)) },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { fadeOut(animationSpec = tween(140)) }
        ) {
            val triggerGlobalLoading = LocalTriggerGlobalLoading.current
            val revenueAudits by inventoryViewModel.partialRevenueAudits.collectAsState()
            val allInventoryAudits by inventoryViewModel.allInventoryAudits.collectAsState()
            AnalyticsScreen(
                products = allProducts,
                stockLogs = stockLogs,
                revenueAudits = revenueAudits,
                continuousAudits = allInventoryAudits,
                onProductClick = { prod ->
                    triggerGlobalLoading()
                    inventoryViewModel.openProductDetailModal(prod)
                },
                onApplyYellowTag = { prod ->
                    if (!prod.isImportant) {
                        inventoryViewModel.toggleProductImportant(prod)
                    }
                    Toast.makeText(context, "${prod.urunAdi} reyon indirim listesine alındı (Sarı Etiket)", Toast.LENGTH_SHORT).show()
                },
                onDeleteRevenueAudit = { audit ->
                    inventoryViewModel.deleteInventoryAudit(audit)
                },
                onNavigateToInventory = {
                    triggerGlobalLoading()
                    navController.navigate("envanter") {
                        popUpTo("analytics") { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onBackClick = {
                    if (!navController.popBackStack()) {
                        navigateToTab("panel")
                    }
                }
            )
        }

        // 7. MAĞAZA ENVANTER TAKİBİ (GIDA, DOLAP, GIDA DIŞI)
        composable(
            route = "envanter",
            enterTransition = { fadeIn(animationSpec = tween(140)) },
            exitTransition = { fadeOut(animationSpec = tween(140)) },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { fadeOut(animationSpec = tween(140)) }
        ) {
            val triggerGlobalLoading = LocalTriggerGlobalLoading.current
            val inventoryAudits by inventoryViewModel.allInventoryAudits.collectAsState()
            val combinedSummary by inventoryViewModel.combinedInventorySummary.collectAsState()
            InventoryTrackingScreen(
                audits = inventoryAudits,
                combinedSummary = combinedSummary,
                onRecordAudit = { category, auditDateMillis, revenue, fireCost, targetRatio, notes, auditPeriod ->
                    inventoryViewModel.recordInventoryAudit(
                        category = category,
                        notes = notes,
                        auditDateMillis = auditDateMillis,
                        revenue = revenue,
                        fireCost = fireCost,
                        targetRatio = targetRatio,
                        auditPeriod = auditPeriod
                    )
                },
                onRecordBulkContinuousAudits = { auditPeriod, notes, entries ->
                    inventoryViewModel.recordBulkContinuousAudits(
                        auditPeriod = auditPeriod,
                        notes = notes,
                        entries = entries
                    )
                },
                onUpdateAudit = { updatedAudit ->
                    inventoryViewModel.updateInventoryAudit(updatedAudit)
                },
                onDeleteAudit = { id ->
                    inventoryViewModel.deleteInventoryAudit(id)
                },
                onCombinedTargetRatioChanged = { newTarget ->
                    inventoryViewModel.updateStoreCombinedTargetRatio(newTarget)
                },
                onNavigateToAnalytics = {
                    triggerGlobalLoading()
                    navController.navigate("analytics") {
                        popUpTo("envanter") { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onBackClick = {
                    if (!navController.popBackStack()) {
                        navigateToTab("panel")
                    }
                }
            )
        }
    }
}
