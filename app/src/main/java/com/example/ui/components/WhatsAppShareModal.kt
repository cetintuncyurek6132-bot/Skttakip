package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Deselect
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Product
import com.example.data.matchesSearchQuery
import com.example.ui.theme.AppFontFamily
import com.example.ui.theme.NormalGreenDark
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoisePrimary
import com.example.util.ProductImageGenerator
import com.example.util.rememberTodayMidnight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ShareCategory {
    TODAY_FINAL,
    WEEK_2_TO_7,
    DAYS_8_TO_15,
    ALL_PRODUCTS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsAppShareModal(
    allProducts: List<Product>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val todayMidnight by rememberTodayMidnight()
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val coroutineScope = rememberCoroutineScope()

    val sortByUrgency: (Product) -> Long = remember {
        { prod -> if (prod.sktTarihi > 0L) prod.sktTarihi else Long.MAX_VALUE }
    }

    // 1. Bugün Son (bugün dolan + süresi geçmiş aktif stoklu ürünler)
    val todayFinalProducts = remember(allProducts, todayMidnight) {
        allProducts.filter { prod ->
            !prod.isDeleted && prod.sktTarihi > 0L && prod.stokAdedi > 0 && prod.getRemainingDays(todayMidnight) <= 0L
        }.sortedBy(sortByUrgency)
    }

    // 2. Son 1 Hafta (1–7 gün kaldı — yarınki ürünlerin kaybolmaması için 1..7)
    val weekProducts = remember(allProducts, todayMidnight) {
        allProducts.filter { prod ->
            !prod.isDeleted && prod.sktTarihi > 0L && prod.stokAdedi > 0 && prod.getRemainingDays(todayMidnight) in 1L..7L
        }.sortedBy(sortByUrgency)
    }

    // 3. 8–15 Gün
    val days8To15Products = remember(allProducts, todayMidnight) {
        allProducts.filter { prod ->
            !prod.isDeleted && prod.sktTarihi > 0L && prod.stokAdedi > 0 && prod.getRemainingDays(todayMidnight) in 8L..15L
        }.sortedBy(sortByUrgency)
    }

    // 4. Tüm Ürünler (sadece SKT girilmiş ve aktif stoklu ürünler, en yakından uzağa)
    val allActiveProducts = remember(allProducts) {
        allProducts.filter { !it.isDeleted && it.sktTarihi > 0L && it.stokAdedi > 0 }.sortedBy(sortByUrgency)
    }

    // Kullanıcı boş ekrana düşmesin diye ilk dolu kategoriyle başla
    var selectedCategory by remember {
        mutableStateOf(
            when {
                todayFinalProducts.isNotEmpty() -> ShareCategory.TODAY_FINAL
                weekProducts.isNotEmpty() -> ShareCategory.WEEK_2_TO_7
                days8To15Products.isNotEmpty() -> ShareCategory.DAYS_8_TO_15
                else -> ShareCategory.ALL_PRODUCTS
            }
        )
    }

    var searchQuery by remember { mutableStateOf("") }
    var isPreviewMode by remember { mutableStateOf(false) }
    var isGeneratingBitmaps by remember { mutableStateOf(false) }
    var generatedBitmaps by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var selectedProductIds by remember { mutableStateOf<Set<Int>>(emptySet()) }

    val currentCategoryProducts = when (selectedCategory) {
        ShareCategory.TODAY_FINAL -> todayFinalProducts
        ShareCategory.WEEK_2_TO_7 -> weekProducts
        ShareCategory.DAYS_8_TO_15 -> days8To15Products
        ShareCategory.ALL_PRODUCTS -> allActiveProducts
    }

    val filteredProducts = remember(currentCategoryProducts, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            currentCategoryProducts
        } else {
            currentCategoryProducts.filter { it.matchesSearchQuery(q) }
        }
    }

    LaunchedEffect(selectedCategory, allProducts) {
        val validIds = currentCategoryProducts.map { it.id }.toSet()
        selectedProductIds = if (selectedProductIds.isEmpty()) {
            validIds
        } else {
            selectedProductIds.intersect(validIds).ifEmpty { validIds }
        }
    }

    val switchCategory: (ShareCategory) -> Unit = { target ->
        if (target != selectedCategory) {
            selectedCategory = target
            searchQuery = ""
            val targetList = when (target) {
                ShareCategory.TODAY_FINAL -> todayFinalProducts
                ShareCategory.WEEK_2_TO_7 -> weekProducts
                ShareCategory.DAYS_8_TO_15 -> days8To15Products
                ShareCategory.ALL_PRODUCTS -> allActiveProducts
            }
            selectedProductIds = targetList.map { it.id }.toSet()
        }
    }

    val categories = buildShareCategories(
        todayCount = todayFinalProducts.size,
        weekCount = weekProducts.size,
        days8To15Count = days8To15Products.size,
        allCount = allActiveProducts.size
    )

    val selectedCount = remember(currentCategoryProducts, selectedProductIds) {
        currentCategoryProducts.count { selectedProductIds.contains(it.id) }
    }
    val selectedTotalStock = remember(currentCategoryProducts, selectedProductIds) {
        currentCategoryProducts.filter { selectedProductIds.contains(it.id) }.sumOf { maxOf(0, it.stokAdedi) }
    }
    val estimatedPages = if (selectedCount <= 0) 0 else ((selectedCount - 1) / 20) + 1

    AppBottomSheetWrapper(
        onDismissRequest = onDismiss,
        containerColor = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFF8FAFC)
    ) { dismissSheet ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // HEADER
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF25D366).copy(alpha = if (isDark) 0.22f else 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            tint = if (isDark) Color(0xFF4ADE80) else NormalGreenDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "WhatsApp Paylaşım",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isPreviewMode) {
                                if (generatedBitmaps.size > 1) {
                                    "${generatedBitmaps.size} sayfa görsel • Toplam $selectedTotalStock adet"
                                } else {
                                    "1 sayfa görsel hazır • Toplam $selectedTotalStock adet"
                                }
                            } else {
                                "Kategori seçip ürünleri işaretleyin"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = dismissSheet,
                    modifier = Modifier.testTag("close_share_modal_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Kapat",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // 2-STEP PROGRESS INDICATOR
            ShareStepIndicator(isPreviewMode = isPreviewMode)

            AnimatedContent(
                targetState = isPreviewMode,
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                },
                label = "share_step_transition"
            ) { previewActive ->
                if (!previewActive) {
                    // =====================================================
                    // ADIM 1: KATEGORİ & ÜRÜN SEÇİMİ
                    // =====================================================
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 2x2 Category Grid (sıfır kaydırma, sıfır gizli kategori)
                        ShareCategoryGrid(
                            categories = categories,
                            selectedCategory = selectedCategory,
                            onSelectCategory = switchCategory,
                            isDark = isDark
                        )

                        // Compact Search Bar (özellikle Tüm Ürünler'de anında bulmak için)
                        if (currentCategoryProducts.size > 3 || searchQuery.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = "Ürün adı, kod veya barkod ara...",
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        BasicTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            singleLine = true,
                                            cursorBrush = SolidColor(TurquoisePrimary),
                                            textStyle = TextStyle(
                                                fontFamily = AppFontFamily,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("share_search_input")
                                        )
                                    }
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Aramayı Temizle",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Compact Selection Status & Quick Buttons (48dp touch targets, kesilme yok)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "$selectedCount / ${currentCategoryProducts.size} seçili",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (selectedCount > 0) {
                                    Text(
                                        text = "• $selectedTotalStock ad.",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    onClick = {
                                        val visibleIds = filteredProducts.map { it.id }.toSet()
                                        selectedProductIds = selectedProductIds + visibleIds
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = TurquoisePrimary.copy(alpha = if (isDark) 0.18f else 0.11f),
                                    border = BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("share_select_all_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Checklist,
                                            contentDescription = null,
                                            tint = if (isDark) Color(0xFF5EEAD4) else TurquoiseDark,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Tümü",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) Color(0xFF5EEAD4) else TurquoiseDark,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                Surface(
                                    onClick = {
                                        selectedProductIds = if (searchQuery.isNotBlank()) {
                                            selectedProductIds - filteredProducts.map { it.id }.toSet()
                                        } else {
                                            emptySet()
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("share_clear_selection_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Deselect,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Temizle",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        // PRODUCT LIST
                        if (filteredProducts.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(TurquoisePrimary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Inventory2,
                                            contentDescription = null,
                                            tint = TurquoiseDark,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Text(
                                        text = if (searchQuery.isNotBlank()) {
                                            "Aramaya uygun ürün bulunamadı"
                                        } else {
                                            "Bu kategoride ürün yok"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = when {
                                            searchQuery.isNotBlank() -> "Farklı bir ürün adı, kodu veya barkod deneyin."
                                            selectedCategory == ShareCategory.TODAY_FINAL -> "Bugün son günü olan veya süresi geçmiş aktif ürün bulunmuyor."
                                            selectedCategory == ShareCategory.WEEK_2_TO_7 -> "1–7 gün içinde süresi dolacak aktif ürün bulunmuyor."
                                            selectedCategory == ShareCategory.DAYS_8_TO_15 -> "8–15 gün arasında süresi dolacak ürün bulunmuyor."
                                            else -> "SKT tarihi girilmiş ve stoğu olan ürün bulunmuyor."
                                        },
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    if (searchQuery.isBlank() && selectedCategory != ShareCategory.ALL_PRODUCTS && allActiveProducts.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        OutlinedButton(
                                            onClick = { switchCategory(ShareCategory.ALL_PRODUCTS) },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, TurquoisePrimary),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text(
                                                text = "Tüm Ürünleri Gör (${allActiveProducts.size})",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDark) Color(0xFF5EEAD4) else TurquoiseDark
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 100.dp, max = 290.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp),
                                contentPadding = PaddingValues(vertical = 2.dp)
                            ) {
                                items(filteredProducts, key = { it.id }) { product ->
                                    val isSelected = selectedProductIds.contains(product.id)
                                    ShareProductRow(
                                        product = product,
                                        todayMidnight = todayMidnight,
                                        isSelected = isSelected,
                                        isDark = isDark,
                                        onToggle = {
                                            selectedProductIds = if (isSelected) {
                                                selectedProductIds - product.id
                                            } else {
                                                selectedProductIds + product.id
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        // PRIMARY CTA
                        Button(
                            onClick = {
                                val chosenProducts = currentCategoryProducts
                                    .filter { selectedProductIds.contains(it.id) }
                                    .sortedBy(sortByUrgency)
                                if (chosenProducts.isNotEmpty() && !isGeneratingBitmaps) {
                                    isGeneratingBitmaps = true
                                    coroutineScope.launch {
                                        val bitmaps = withContext(Dispatchers.Default) {
                                            ProductImageGenerator.createCleanWhatsAppShareBitmaps(
                                                productList = chosenProducts,
                                                todayMidnight = todayMidnight
                                            )
                                        }
                                        generatedBitmaps = bitmaps
                                        isGeneratingBitmaps = false
                                        isPreviewMode = true
                                    }
                                }
                            },
                            enabled = selectedCount > 0 && !isGeneratingBitmaps,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("preview_share_images_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TurquoisePrimary,
                                disabledContainerColor = TurquoisePrimary.copy(alpha = 0.35f)
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (isGeneratingBitmaps) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Görsel Hazırlanıyor...",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.5.sp,
                                    color = Color.White
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Visibility,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                val ctaLabel = if (estimatedPages > 1) {
                                    "Önizle ($selectedCount Ürün • $estimatedPages Sayfa)"
                                } else {
                                    "Önizle ($selectedCount Ürün)"
                                }
                                Text(
                                    text = ctaLabel,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    // =====================================================
                    // ADIM 2: GÖRSEL ÖNİZLEME & WHATSAPP PAYLAŞIMI
                    // =====================================================
                    val pagerState = rememberPagerState(pageCount = { maxOf(1, generatedBitmaps.size) })

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (generatedBitmaps.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Görsel oluşturulamadı.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            // Summary & Page Indicator Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Text(
                                        text = "$selectedCount ürün • $selectedTotalStock adet",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }

                                if (generatedBitmaps.size > 1) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = TurquoisePrimary.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "Sayfa ${pagerState.currentPage + 1} / ${generatedBitmaps.size}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isDark) Color(0xFF5EEAD4) else TurquoiseDark,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            // Crisp Image Preview Card
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                if (generatedBitmaps.size > 1) {
                                    HorizontalPager(
                                        state = pagerState,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .wrapContentHeight()
                                    ) { page ->
                                        val bmp = generatedBitmaps[page]
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 460.dp)
                                                .verticalScroll(rememberScrollState()),
                                            contentAlignment = Alignment.TopCenter
                                        ) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "Paylaşım Görseli Sayfa ${page + 1}",
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .wrapContentHeight(),
                                                contentScale = ContentScale.FillWidth
                                            )
                                        }
                                    }
                                } else {
                                    val bmp = generatedBitmaps.first()
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 460.dp)
                                            .verticalScroll(rememberScrollState()),
                                        contentAlignment = Alignment.TopCenter
                                    ) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "Paylaşım Görseli",
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .wrapContentHeight(),
                                            contentScale = ContentScale.FillWidth
                                        )
                                    }
                                }
                            }

                            if (generatedBitmaps.size > 1) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    repeat(generatedBitmaps.size.coerceAtMost(8)) { index ->
                                        val active = pagerState.currentPage == index
                                        Box(
                                            modifier = Modifier
                                                .height(6.dp)
                                                .width(if (active) 20.dp else 6.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (active) TurquoisePrimary else MaterialTheme.colorScheme.outlineVariant
                                                )
                                        )
                                    }
                                }
                            }
                        }

                        // ACTIONS: [ Geri ] [ Kaydet ] [ WhatsApp'ta Paylaş ]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    generatedBitmaps = emptyList()
                                    isPreviewMode = false
                                },
                                modifier = Modifier
                                    .weight(0.95f)
                                    .height(52.dp)
                                    .testTag("share_back_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Geri",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            Surface(
                                onClick = {
                                    val targetBmp = generatedBitmaps.getOrNull(pagerState.currentPage)
                                    if (targetBmp != null) {
                                        ProductImageGenerator.saveBitmapToGallery(
                                            context = context,
                                            bitmap = targetBmp,
                                            fileNamePrefix = "skt_whatsapp"
                                        )
                                    }
                                },
                                enabled = generatedBitmaps.isNotEmpty(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.2.dp, TurquoisePrimary.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .size(52.dp)
                                    .testTag("share_save_gallery_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Download,
                                        contentDescription = "Galeriye Kaydet",
                                        tint = if (isDark) Color(0xFF5EEAD4) else TurquoiseDark,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    ProductImageGenerator.shareBitmapsToWhatsApp(
                                        context = context,
                                        bitmaps = generatedBitmaps
                                    )
                                    onDismiss()
                                },
                                enabled = generatedBitmaps.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1.65f)
                                    .height(52.dp)
                                    .testTag("share_to_whatsapp_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_whatsapp),
                                    contentDescription = "WhatsApp",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Paylaş",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    fontSize = 14.5.sp,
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

    DisposableEffect(Unit) {
        onDispose {
            generatedBitmaps = emptyList()
        }
    }
}
