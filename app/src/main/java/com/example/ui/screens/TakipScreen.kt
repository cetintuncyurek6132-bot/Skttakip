package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.screens.takip.AddEditTakipModal
import com.example.ui.screens.takip.IadeSharePreviewModal
import com.example.ui.screens.takip.TakipDetailSheet
import com.example.ui.screens.takip.TakipKaydiCard
import com.example.ui.screens.takip.TakipStatCard
import com.example.ui.theme.*
import com.example.util.TurkishFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TakipScreen(
    products: List<Product> = emptyList(),
    onBackClick: () -> Unit = {},
    onOpenScanner: () -> Unit = {},
    addTakipTrigger: Int = 0,
    exportTakipTrigger: Int = 0
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val recordsVersion by DepoIadeManager.recordsVersion.collectAsStateWithLifecycle()
    var records by remember { mutableStateOf(DepoIadeManager.loadRecords(context)) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedDurumFilter by remember { mutableStateOf<IadeDurumu?>(null) }
    var selectedOncelikFilter by remember { mutableStateOf<IadeOncelik?>(null) }
    var isArchiveView by remember { mutableStateOf(false) }

    // Dialog & Modal State
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingRecord by remember { mutableStateOf<DepoIadeKaydi?>(null) }
    var selectedTakipDetail by remember { mutableStateOf<DepoIadeKaydi?>(null) }
    var previewImagePath by remember { mutableStateOf<String?>(null) }
    var recordToDelete by remember { mutableStateOf<DepoIadeKaydi?>(null) }
    var sharePreviewRecords by remember { mutableStateOf<List<DepoIadeKaydi>?>(null) }
    var sharePreviewTextMessage by remember { mutableStateOf("") }
    var showExportModal by remember { mutableStateOf(false) }

    LaunchedEffect(recordsVersion) {
        records = DepoIadeManager.loadRecords(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                records = DepoIadeManager.loadRecords(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(addTakipTrigger) {
        if (addTakipTrigger > 0) {
            editingRecord = null
            showAddEditDialog = true
        }
    }

    LaunchedEffect(exportTakipTrigger) {
        if (exportTakipTrigger > 0) {
            showExportModal = true
        }
    }

    fun saveAndRefresh(newRecords: List<DepoIadeKaydi>) {
        DepoIadeManager.saveRecords(context, newRecords)
        records = newRecords
    }

    val activeRecords = remember(records) { records.filter { !it.isArchived } }
    val archivedRecords = remember(records) { records.filter { it.isArchived } }
    val stats = remember(activeRecords) {
        DepoIadeManager.calculateStats(activeRecords)
    }
    val viewScopeRecords = if (isArchiveView) archivedRecords else activeRecords
    val viewScopeStats = remember(viewScopeRecords) {
        DepoIadeManager.calculateStats(viewScopeRecords)
    }

    fun normalizeSearch(text: String): String {
        return text.lowercase(TurkishFormat.LOCALE)
            .replace("ı", "i")
            .replace("ü", "u")
            .replace("ö", "o")
            .replace("ş", "s")
            .replace("ğ", "g")
            .replace("ç", "c")
            .trim()
    }

    val filteredRecords = remember(records, searchQuery, selectedDurumFilter, selectedOncelikFilter, isArchiveView) {
        val normQuery = normalizeSearch(searchQuery)
        records.filter { record ->
            val matchesArchive = if (isArchiveView) record.isArchived else !record.isArchived
            val matchesQuery = normQuery.isBlank() ||
                    normalizeSearch(record.urunAdi).contains(normQuery) ||
                    normalizeSearch(record.aciklama).contains(normQuery) ||
                    normalizeSearch(record.redNedeni).contains(normQuery)

            val matchesDurum = selectedDurumFilter == null || record.durum == selectedDurumFilter
            val matchesOncelik = selectedOncelikFilter == null || record.oncelik == selectedOncelikFilter

            matchesArchive && matchesQuery && matchesDurum && matchesOncelik
        }.sortedWith(
            compareBy<DepoIadeKaydi> { record ->
                when (record.durum) {
                    IadeDurumu.DEVAM_EDIYOR -> 0
                    IadeDurumu.REDDEDILDI -> 1
                    IadeDurumu.ONAYLANDI -> 2
                }
            }.thenByDescending { maxOf(it.guncellemeTarihiMillis, it.approvedAt ?: 0L, it.olusturmaTarihiMillis) }
        )
    }

    fun openSharePreview(record: DepoIadeKaydi) {
        val message = buildString {
            append("📦 *DEPO / İADE RED TAKİP BİLDİRİMİ*\n\n")
            append("• *Ürün:* ${record.urunAdi}\n")
            append("• *Durum:* ${record.durum.displayName}\n")
            append("• *Öncelik:* ${record.oncelik.displayName}\n")
            append("• *İade Tarihi:* ${record.iadeTarihi}\n")
            append("• *Red/İade Nedeni:* ${record.redNedeni}\n")
            if (record.aciklama.isNotBlank()) {
                append("• *Açıklama / Not:* ${record.aciklama}\n")
            }
            if (record.hatirlatmaTarihi.isNotBlank()) {
                append("• *Takip Tarihi:* ${record.hatirlatmaTarihi}\n")
            }
            if (record.hasGorsel) {
                append("• *İrsaliye Görseli:* Mevcut\n")
            }
        }
        sharePreviewRecords = listOf(record)
        sharePreviewTextMessage = message
    }

    fun openShareAllPreview() {
        val targetList = filteredRecords
        if (targetList.isEmpty()) {
            Toast.makeText(context, "Paylaşılacak takip kaydı bulunamadı.", Toast.LENGTH_SHORT).show()
            return
        }
        val listStats = DepoIadeManager.calculateStats(targetList)
        val message = buildString {
            append("📋 *İADE VE DEPO RED TAKİP LİSTESİ*\n")
            append("Tarih: ${com.example.util.SafeDateFormatter.numericDateTime(System.currentTimeMillis())}\n")
            append("Toplam: ${targetList.size} Kayıt | Devam Eden: ${listStats.devamEdenSayisi} | Onaylanan: ${listStats.onaylananSayisi} | Red: ${listStats.reddedilenSayisi}\n\n")

            targetList.forEachIndexed { index, r ->
                val emoji = when (r.durum) {
                    IadeDurumu.DEVAM_EDIYOR -> "⏳"
                    IadeDurumu.ONAYLANDI -> "✅"
                    IadeDurumu.REDDEDILDI -> "❌"
                }
                val prio = if (r.isKritik) " [🚨 KRİTİK]" else ""
                append("${index + 1}. $emoji *${r.urunAdi}*$prio\n")
                append("   • Durum: ${r.durum.displayName} (${r.redNedeni})\n")
                append("   • İade Tarihi: ${r.iadeTarihi}")
                if (r.aciklama.isNotBlank()) {
                    append(" | Not: ${r.aciklama}")
                }
                append("\n\n")
            }
        }
        sharePreviewRecords = targetList
        sharePreviewTextMessage = message
    }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDark) MaterialTheme.colorScheme.background else Slate50)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. İSTATİSTİK KARTLARI
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TakipStatCard(
                        title = "Toplam",
                        count = stats.toplamKayit,
                        color = Slate700,
                        bgColor = Slate100,
                        modifier = Modifier.weight(1f)
                    )
                    TakipStatCard(
                        title = "Devam Eden",
                        count = stats.devamEdenSayisi,
                        color = Color(0xFFD97706),
                        bgColor = Color(0xFFFEF3C7),
                        modifier = Modifier.weight(1f)
                    )
                    TakipStatCard(
                        title = "Onaylanan",
                        count = stats.onaylananSayisi,
                        color = Color(0xFF16A34A),
                        bgColor = Color(0xFFDCFCE7),
                        modifier = Modifier.weight(1f)
                    )
                    TakipStatCard(
                        title = "Reddedilen",
                        count = stats.reddedilenSayisi,
                        color = ExpiredRed,
                        bgColor = ExpiredRedContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // İŞLEM BUTONLARI VE AKTİF KAYIT SAYISI
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.5.dp)
                                .height(16.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(TurquoiseDark)
                        )
                        Text(
                            text = "${stats.devamEdenSayisi} aktif takip kaydı",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = if (isDark) MaterialTheme.colorScheme.onSurface else Slate900,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = { showExportModal = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(TurquoisePrimary.copy(alpha = if (isDark) 0.22f else 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FileDownload,
                                    contentDescription = "İadeleri Dışa Aktar (CSV / JSON)",
                                    tint = if (isDark) TurquoiseLight else TurquoiseDark,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = { openShareAllPreview() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isDark) Color(0xFF2E7D32).copy(alpha = 0.22f) else Color(0xFFE8F5E9)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "WhatsApp ile Paylaş",
                                    tint = if (isDark) Color(0xFF86EFAC) else Color(0xFF2E7D32),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(2.dp))

                        FilledTonalButton(
                            onClick = {
                                editingRecord = null
                                showAddEditDialog = true
                            },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = TurquoiseDark,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Yeni Kayıt",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 2. ARAMA VE FİLTRELEME
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 0.5.dp),
                    border = BorderStroke(1.dp, if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.5f) else Slate200),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Arama Girişi
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it.uppercase(TurkishFormat.LOCALE) },
                            placeholder = { Text("Ürün adı veya açıklama ile ara...", fontSize = 13.5.sp, color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Slate500) },
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters
                            ),
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null, tint = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Slate500, modifier = Modifier.size(20.dp))
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Temizle", tint = Slate500, modifier = Modifier.size(18.dp))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(11.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TurquoiseDark,
                                unfocusedBorderColor = if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.5f) else Slate200,
                                focusedContainerColor = if (isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f) else Slate50,
                                unfocusedContainerColor = if (isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f) else Slate50
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        )

                        // Durum Filtresi Çipleri
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedDurumFilter == null,
                                    onClick = { selectedDurumFilter = null },
                                    label = { Text("Tümü (${viewScopeRecords.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = if (isDark) TurquoiseDark else Slate900,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                            item {
                                FilterChip(
                                    selected = selectedDurumFilter == IadeDurumu.DEVAM_EDIYOR,
                                    onClick = {
                                        selectedDurumFilter = if (selectedDurumFilter == IadeDurumu.DEVAM_EDIYOR) null else IadeDurumu.DEVAM_EDIYOR
                                    },
                                    label = { Text("Devam Eden (${viewScopeStats.devamEdenSayisi})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFFD97706),
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                            item {
                                FilterChip(
                                    selected = selectedDurumFilter == IadeDurumu.ONAYLANDI,
                                    onClick = {
                                        selectedDurumFilter = if (selectedDurumFilter == IadeDurumu.ONAYLANDI) null else IadeDurumu.ONAYLANDI
                                    },
                                    label = { Text("Onaylanan (${viewScopeStats.onaylananSayisi})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFF16A34A),
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                            item {
                                FilterChip(
                                    selected = selectedDurumFilter == IadeDurumu.REDDEDILDI,
                                    onClick = {
                                        selectedDurumFilter = if (selectedDurumFilter == IadeDurumu.REDDEDILDI) null else IadeDurumu.REDDEDILDI
                                    },
                                    label = { Text("Reddedilen (${viewScopeStats.reddedilenSayisi})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ExpiredRed,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                            item {
                                FilterChip(
                                    selected = isArchiveView,
                                    onClick = { isArchiveView = !isArchiveView },
                                    label = { Text("Arşiv (${archivedRecords.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                    shape = RoundedCornerShape(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3. KAYITLAR LİSTESİ
            if (filteredRecords.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 0.5.dp),
                        border = BorderStroke(1.dp, if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.5f) else Slate200),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .background(TurquoiseDark)
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(TurquoisePrimary.copy(alpha = if (isDark) 0.2f else 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.FactCheck,
                                        contentDescription = null,
                                        tint = if (isDark) TurquoiseLight else TurquoiseDark,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = if (searchQuery.isNotEmpty() || selectedDurumFilter != null)
                                        "Filtrelere uygun takip kaydı bulunamadı."
                                    else
                                        "Henüz kayıtlı bir iade / depo red kaydı yok.",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) MaterialTheme.colorScheme.onSurface else Slate900,
                                        fontSize = 15.sp
                                    ),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Depodan dönen veya iade edilen ürünleri ekleyerek takip sürecini başlatabilirsiniz.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Slate500
                                    ),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = {
                                        editingRecord = null
                                        showAddEditDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = TurquoiseDark),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Yeni Takip Kaydı Ekle", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            } else {
                items(filteredRecords, key = { it.id }) { record ->
                    TakipKaydiCard(
                        record = record,
                        isArchived = record.isArchived,
                        onArchiveToggle = {
                            val updated = records.map {
                                if (it.id == record.id) it.copy(isArchived = !it.isArchived) else it
                            }
                            saveAndRefresh(updated)
                        },
                        onClick = {
                            selectedTakipDetail = record
                        },
                        onStatusChange = { newStatus ->
                            val now = System.currentTimeMillis()
                            val updated = records.map {
                                if (it.id == record.id) it.copy(
                                    durum = newStatus,
                                    guncellemeTarihiMillis = now,
                                    approvedAt = if (newStatus == IadeDurumu.ONAYLANDI) now else if (newStatus == IadeDurumu.DEVAM_EDIYOR) null else it.approvedAt
                                ) else it
                            }
                            saveAndRefresh(updated)
                            Toast.makeText(context, "Durum '${newStatus.displayName}' olarak güncellendi.", Toast.LENGTH_SHORT).show()
                        },
                        onEditClick = {
                            editingRecord = record
                            showAddEditDialog = true
                        },
                        onDeleteClick = {
                            recordToDelete = record
                        },
                        onShareClick = {
                            openSharePreview(record)
                        },
                        onImageClick = { imgPath ->
                            previewImagePath = imgPath
                        }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // YENİ EKLE / DÜZENLE MODAL
    if (showAddEditDialog) {
        AddEditTakipModal(
            existingRecord = editingRecord,
            availableProducts = products,
            onDismiss = {
                showAddEditDialog = false
                editingRecord = null
            },
            onSave = { updatedOrNewRecord ->
                val updatedList = if (editingRecord != null) {
                    records.map { if (it.id == updatedOrNewRecord.id) updatedOrNewRecord else it }
                } else {
                    listOf(updatedOrNewRecord) + records
                }
                saveAndRefresh(updatedList)
                showAddEditDialog = false
                editingRecord = null
                Toast.makeText(context, "Takip kaydı kaydedildi.", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // DETAY GÖRÜNTÜLEME BOTTOM SHEET
    if (selectedTakipDetail != null) {
        val currentDetail = records.find { it.id == selectedTakipDetail?.id } ?: selectedTakipDetail!!
        TakipDetailSheet(
            record = currentDetail,
            onDismiss = { selectedTakipDetail = null },
            onEditClick = {
                val toEdit = currentDetail
                selectedTakipDetail = null
                editingRecord = toEdit
                showAddEditDialog = true
            },
            onShareClick = {
                val toShare = currentDetail
                selectedTakipDetail = null
                openSharePreview(toShare)
            },
            onImageClick = { imgPath ->
                previewImagePath = imgPath
            }
        )
    }

    // SİLME ONAY DİYALOĞU
    if (recordToDelete != null) {
        AlertDialog(
            onDismissRequest = { recordToDelete = null },
            title = { Text("Takip Kaydını Sil", fontWeight = FontWeight.Bold) },
            text = {
                Text("'${recordToDelete?.urunAdi}' için oluşturulan takip kaydı silinecektir. Bu işlem geri alınamaz.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        DepoIadeManager.deleteImageFile(recordToDelete!!.irsaliyeGorselPath)
                        val updated = records.filter { it.id != recordToDelete!!.id }
                        saveAndRefresh(updated)
                        recordToDelete = null
                        Toast.makeText(context, "Kayıt silindi.", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpiredRed)
                ) {
                    Text("Sil", color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { recordToDelete = null }) {
                    Text("İptal")
                }
            }
        )
    }

    // GÖRSEL TAM EKRAN ÖNİZLEME DİYALOĞU
    if (previewImagePath != null) {
        Dialog(
            onDismissRequest = { previewImagePath = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            var scale by remember { mutableFloatStateOf(1f) }
            var offsetX by remember { mutableFloatStateOf(0f) }
            var offsetY by remember { mutableFloatStateOf(0f) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1f) {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                } else {
                                    scale = 2.5f
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                val bitmap by produceState<Bitmap?>(initialValue = null, previewImagePath) {
                    value = withContext(Dispatchers.IO) {
                        val path = previewImagePath ?: return@withContext null
                        val file = File(path)
                        if (!file.exists()) return@withContext null
                        try {
                            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                            BitmapFactory.decodeFile(file.absolutePath, opts)
                        } catch (_: Exception) {
                            null
                        }
                    }
                }
                if (bitmap != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    scale = (scale * zoom).coerceIn(1f, 5f)
                                    if (scale > 1f) {
                                        offsetX += pan.x
                                        offsetY += pan.y
                                    } else {
                                        offsetX = 0f
                                        offsetY = 0f
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = bitmap!!.asImageBitmap(),
                            contentDescription = "İrsaliye Belgesi",
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offsetX,
                                    translationY = offsetY
                                )
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Fit
                        )
                    }
                }

                // Üst Bar: Kapat ve Sıfırla Butonları
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 28.dp, end = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (scale > 1f) {
                        IconButton(
                            onClick = {
                                scale = 1f
                                offsetX = 0f
                                offsetY = 0f
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.6f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Sıfırla", tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = { previewImagePath = null },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.6f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Close, contentDescription = "Kapat", tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (sharePreviewRecords != null) {
        val currentShareRecords = sharePreviewRecords!!
        IadeSharePreviewModal(
            records = currentShareRecords,
            stats = remember(currentShareRecords) { DepoIadeManager.calculateStats(currentShareRecords) },
            formattedTextMessage = sharePreviewTextMessage,
            onDismiss = {
                sharePreviewRecords = null
                sharePreviewTextMessage = ""
            }
        )
    }

    if (showExportModal) {
        val targetList = filteredRecords
        com.example.ui.components.ModuleExportDialog(
            title = "İadeleri Dışa Aktar",
            subtitle = "İade ve depo takip kayıtlarınızı cihazınıza aktarın veya paylaşın.",
            recordCountText = "${targetList.size} Takip Kaydı",
            onExportCsvDownload = {
                if (targetList.isEmpty()) {
                    Toast.makeText(context, "Dışa aktarılacak iade kaydı bulunamadı.", Toast.LENGTH_SHORT).show()
                } else {
                    val csv = com.example.util.BackupExportHelper.exportIadeTakipToCsv(targetList)
                    val fileName = com.example.util.BackupExportHelper.generateBackupFileName("iade_takip_listesi", "csv")
                    val res = com.example.util.BackupExportHelper.saveFileToDownloads(context, csv, fileName, "text/csv")
                    if (res.isSuccess) {
                        Toast.makeText(context, "CSV dosyası İndirilenler klasörüne kaydedildi:\n$fileName", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(context, "Kayıt hatası: ${res.exceptionOrNull()?.localizedMessage}", Toast.LENGTH_SHORT).show()
                    }
                    showExportModal = false
                }
            },
            onExportCsvShare = {
                if (targetList.isEmpty()) {
                    Toast.makeText(context, "Dışa aktarılacak iade kaydı bulunamadı.", Toast.LENGTH_SHORT).show()
                } else {
                    val csv = com.example.util.BackupExportHelper.exportIadeTakipToCsv(targetList)
                    val fileName = com.example.util.BackupExportHelper.generateBackupFileName("iade_takip_listesi", "csv")
                    com.example.util.BackupExportHelper.shareFile(
                        context = context,
                        content = csv,
                        fileName = fileName,
                        mimeType = "text/csv",
                        subject = "İade ve Depo Takip Listesi (CSV)",
                        bodyText = "Ekli CSV dosyasında ${targetList.size} adet iade ve depo takip kaydı bulunmaktadır."
                    )
                    showExportModal = false
                }
            },
            onExportJsonDownload = {
                if (targetList.isEmpty()) {
                    Toast.makeText(context, "Dışa aktarılacak iade kaydı bulunamadı.", Toast.LENGTH_SHORT).show()
                } else {
                    val json = com.example.util.BackupExportHelper.exportIadeTakipToJson(targetList)
                    val fileName = com.example.util.BackupExportHelper.generateBackupFileName("iade_takip_listesi", "json")
                    val res = com.example.util.BackupExportHelper.saveFileToDownloads(context, json, fileName, "application/json")
                    if (res.isSuccess) {
                        Toast.makeText(context, "JSON yedeği İndirilenler klasörüne kaydedildi:\n$fileName", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(context, "Kayıt hatası: ${res.exceptionOrNull()?.localizedMessage}", Toast.LENGTH_SHORT).show()
                    }
                    showExportModal = false
                }
            },
            onExportJsonShare = {
                if (targetList.isEmpty()) {
                    Toast.makeText(context, "Dışa aktarılacak iade kaydı bulunamadı.", Toast.LENGTH_SHORT).show()
                } else {
                    val json = com.example.util.BackupExportHelper.exportIadeTakipToJson(targetList)
                    val fileName = com.example.util.BackupExportHelper.generateBackupFileName("iade_takip_listesi", "json")
                    com.example.util.BackupExportHelper.shareFile(
                        context = context,
                        content = json,
                        fileName = fileName,
                        mimeType = "application/json",
                        subject = "İade ve Depo Takip Listesi JSON Yedeği",
                        bodyText = "Ekli JSON dosyasında ${targetList.size} adet iade takip kaydı bulunmaktadır."
                    )
                    showExportModal = false
                }
            },
            onDismiss = { showExportModal = false }
        )
    }
}

