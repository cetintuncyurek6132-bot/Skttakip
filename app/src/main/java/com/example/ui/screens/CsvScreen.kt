package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.auth.UserManager
import com.example.data.BackupMetadata
import com.example.data.BackupRestoreResult
import com.example.data.Product
import com.example.ui.screens.csv.BackupSettingsTabContent
import com.example.ui.screens.csv.CsvScreenBackupStatusMessageDialog
import com.example.ui.screens.csv.CsvScreenProfileEditDialog
import com.example.ui.screens.csv.CsvScreenRepairResultDialog
import com.example.ui.screens.csv.CsvScreenResetDatabaseDialog
import com.example.ui.screens.csv.CsvScreenRestoreConfirmationDialog
import com.example.ui.screens.csv.GeneralSettingsTabContent
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoisePrimary
import com.example.util.BackupExportHelper
import com.example.util.CsvParseResult
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CsvScreen(
    isDarkMode: Boolean = false,
    isBatterySaverMode: Boolean = false,
    soundEffectsEnabled: Boolean = true,
    vibrationEnabled: Boolean = true,
    barcodeSoundId: Int = 1,
    onUpdateBarcodeSound: (Int) -> Unit = {},
    labelFixSoundId: Int = 2,
    onUpdateLabelFixSound: (Int) -> Unit = {},
    products: List<Product> = emptyList(),
    onToggleDarkMode: () -> Unit = {},
    onToggleBatterySaverMode: () -> Unit = {},
    onToggleSoundEffects: () -> Unit = {},
    onToggleVibration: () -> Unit = {},
    onFixAndRepairDatabase: (onResult: (Int, String) -> Unit) -> Unit = {},
    onImportLines: (List<String>) -> CsvParseResult = { CsvParseResult(emptyList(), 0, 0) },
    onImportLinesAsync: ((List<String>, (CsvParseResult) -> Unit) -> Unit)? = null,
    onResetDatabase: () -> Unit = {},
    onRestoreSeedData: () -> Unit = {},
    onOpenQrFixMode: () -> Unit = {},
    onExportJsonBackup: ((String) -> Unit) -> Unit = {},
    onExportCountAndIadeJson: ((String) -> Unit) -> Unit = {},
    onSaveLocalBackup: (String, (File?) -> Unit) -> Unit = { _, _ -> },
    onGetLocalBackups: () -> List<BackupMetadata> = { emptyList() },
    onRestoreFromJson: (String, Boolean, (BackupRestoreResult) -> Unit) -> Unit = { _, _, _ -> },
    onBackClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val currentUser by UserManager.currentUser.collectAsState()

    BackHandler {
        onBackClick()
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var localBackups by remember { mutableStateOf<List<BackupMetadata>>(emptyList()) }
    var isTakingBackup by remember { mutableStateOf(false) }
    var isRestoringBackup by remember { mutableStateOf(false) }

    fun reloadLocalBackups() {
        coroutineScope.launch(Dispatchers.IO) {
            val list = onGetLocalBackups()
            withContext(Dispatchers.Main) {
                localBackups = list
            }
        }
    }

    // Dialog States
    var showResetDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf("") }
    var editRole by remember { mutableStateOf("") }
    var editDepartment by remember { mutableStateOf("") }
    var repairResultText by remember { mutableStateOf<String?>(null) }
    var backupStatusMessage by remember { mutableStateOf<String?>(null) }
    var selectedBackupToRestore by remember { mutableStateOf<BackupMetadata?>(null) }
    var restorePendingJson by remember { mutableStateOf<String?>(null) }
    var pendingExportJson by remember { mutableStateOf<String?>(null) }

    // Veri Ayarları (Yedekleme) sekmesi seçildiğinde arka planda asenkron yükle
    LaunchedEffect(selectedTab) {
        if (selectedTab == 1) {
            reloadLocalBackups()
        }
    }

    // Storage Access Framework: JSON Export Launcher
    val jsonCreateDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val jsonPayload = pendingExportJson
        if (uri != null && !jsonPayload.isNullOrBlank()) {
            coroutineScope.launch(Dispatchers.IO) {
                val res = BackupExportHelper.writeJsonToUri(context, uri, jsonPayload)
                withContext(Dispatchers.Main) {
                    if (res.isSuccess) {
                        Toast.makeText(context, "✅ Yedek başarıyla kaydedildi! (Envanter verileri de yedeklendi)", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(context, "Kayıt hatası: ${res.exceptionOrNull()?.localizedMessage}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    // Storage Access Framework: JSON Import Launcher
    val jsonImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { fileUri ->
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val json = context.contentResolver.openInputStream(fileUri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    withContext(Dispatchers.Main) {
                        if (!json.isNullOrBlank()) {
                            restorePendingJson = json
                        } else {
                            Toast.makeText(context, "Seçilen dosya boş veya geçersiz!", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Yedek okunamadı: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    // Storage Access Framework: Excel (.xlsx) / CSV Import Launcher
    val csvImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { fileUri ->
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val rawBytes = context.contentResolver.openInputStream(fileUri)?.use { it.readBytes() }
                    val isZipXlsx = rawBytes != null && rawBytes.size >= 4 &&
                        rawBytes[0] == 0x50.toByte() && rawBytes[1] == 0x4B.toByte() &&
                        rawBytes[2] == 0x03.toByte() && rawBytes[3] == 0x04.toByte()
                    val lines = when {
                        rawBytes == null || rawBytes.isEmpty() -> emptyList()
                        isZipXlsx -> com.example.util.XlsxParser.parseXlsxToCsvLines(rawBytes)
                        else -> rawBytes.toString(Charsets.UTF_8).lines()
                    }
                    withContext(Dispatchers.Main) {
                        if (lines.isNotEmpty()) {
                            if (onImportLinesAsync != null) {
                                onImportLinesAsync.invoke(lines) { result ->
                                    val msg = if (result.productsToInsert.isNotEmpty()) {
                                        "✅ İçe Aktarıldı: ${result.productsToInsert.size} yeni ürün eklendi."
                                    } else {
                                        "ℹ️ Yeni ürün bulunamadı (${result.duplicateCount} zaten kayıtlı, ${result.skippedLineCount} atlandı)."
                                    }
                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                }
                            } else {
                                val result = onImportLines(lines)
                                Toast.makeText(context, "✅ CSV İçe Aktarıldı: ${result.productsToInsert.size} ürün işlendi.", Toast.LENGTH_LONG).show()
                            }
                        } else {
                            Toast.makeText(context, "Seçilen dosya boş veya okunamadı!", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Dosya aktarım hatası: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = if (isDarkMode) Color(0xFF0F172A) else Slate50,
        topBar = {
            Surface(
                color = if (isDarkMode) Color(0xFF1E293B) else Color.White,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(TurquoiseDark)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = onBackClick,
                                modifier = Modifier.testTag("csv_back_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(if (isDarkMode) Color(0xFF0F172A) else Slate50)
                                        .border(
                                            1.dp,
                                            if (isDarkMode) Color(0xFF334155) else Slate200,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Geri",
                                        tint = if (isDarkMode) Color(0xFFF8FAFC) else Slate900,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ayarlar ve Veri Yönetimi",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.2).sp,
                                    color = if (isDarkMode) Color(0xFFF8FAFC) else Slate900
                                )
                                Text(
                                    text = "Görünüm, ses, güncelleme ve yedekleme",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDarkMode) Color(0xFF94A3B8) else Slate700.copy(alpha = 0.78f)
                                )
                            }
                        }

                        // Modern Segmented Tab Track
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDarkMode) Color(0xFF0F172A) else Slate100,
                            border = BorderStroke(1.dp, if (isDarkMode) Color(0xFF334155) else Slate200),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                SegmentedTabButton(
                                    label = "Genel Ayarlar",
                                    icon = Icons.Outlined.Settings,
                                    isSelected = selectedTab == 0,
                                    isDarkMode = isDarkMode,
                                    onClick = { selectedTab = 0 },
                                    modifier = Modifier.weight(1f)
                                )
                                SegmentedTabButton(
                                    label = "Veri Ayarları",
                                    icon = Icons.Outlined.Storage,
                                    isSelected = selectedTab == 1,
                                    isDarkMode = isDarkMode,
                                    onClick = { selectedTab = 1 },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    Surface(
                        color = if (isDarkMode) Color(0xFF334155) else Slate200,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                    ) {}
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (selectedTab == 0) {
                GeneralSettingsTabContent(
                    currentUser = currentUser,
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = onToggleDarkMode,
                    isBatterySaverMode = isBatterySaverMode,
                    onToggleBatterySaverMode = onToggleBatterySaverMode,
                    soundEffectsEnabled = soundEffectsEnabled,
                    onToggleSoundEffects = onToggleSoundEffects,
                    vibrationEnabled = vibrationEnabled,
                    onToggleVibration = onToggleVibration,
                    onEditProfileClick = {
                        editName = currentUser?.fullName.orEmpty()
                        editRole = currentUser?.roleTitle.orEmpty()
                        editDepartment = currentUser?.department.orEmpty()
                        showProfileDialog = true
                    },
                    onOpenQrFixMode = onOpenQrFixMode,
                    onFixAndRepairDatabase = onFixAndRepairDatabase,
                    onRepairResult = { msg -> repairResultText = msg },
                    barcodeSoundId = barcodeSoundId,
                    onUpdateBarcodeSound = onUpdateBarcodeSound,
                    labelFixSoundId = labelFixSoundId,
                    onUpdateLabelFixSound = onUpdateLabelFixSound
                )
            } else {
                BackupSettingsTabContent(
                    localBackups = localBackups,
                    onTriggerLocalBackup = {
                        isTakingBackup = true
                        onSaveLocalBackup("MANUEL") { file ->
                            isTakingBackup = false
                            reloadLocalBackups()
                            if (file != null) {
                                Toast.makeText(context, "✅ Güvenli yedek alındı (Envanter verileri de yedeklendi): ${file.name}", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    onRefreshLocalBackups = {
                        reloadLocalBackups()
                    },
                    isTakingBackup = isTakingBackup,
                    onTriggerJsonExport = {
                        onExportJsonBackup { json ->
                            coroutineScope.launch(Dispatchers.IO) {
                                val fileName = BackupExportHelper.generateBackupFileName("SKT_Tam_Yedek", "json")
                                val res = BackupExportHelper.saveJsonToDownloads(context, json, fileName)
                                withContext(Dispatchers.Main) {
                                    if (res.isSuccess) {
                                        Toast.makeText(context, "✅ Yedek İndirilenler klasörüne kaydedildi (Envanter verileri de yedeklendi):\n$fileName", Toast.LENGTH_LONG).show()
                                    } else {
                                        Toast.makeText(context, "Kayıt hatası: ${res.exceptionOrNull()?.localizedMessage}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                    },
                    onTriggerJsonImport = {
                        jsonImportLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                    },
                    onTriggerJsonShare = {
                        onExportJsonBackup { json ->
                            coroutineScope.launch(Dispatchers.IO) {
                                val fileName = BackupExportHelper.generateBackupFileName("SKT_Tam_Yedek", "json")
                                val res = BackupExportHelper.shareJsonBackup(context, json, fileName)
                                if (res.isFailure) {
                                    withContext(Dispatchers.Main) {
                                        Toast.makeText(context, "Paylaşım hatası: ${res.exceptionOrNull()?.localizedMessage}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                    },
                    onTriggerProductsExport = {
                        if (products.isEmpty()) {
                            Toast.makeText(context, "Dışa aktarılacak ürün bulunamadı.", Toast.LENGTH_SHORT).show()
                        } else {
                            val productsSnapshot = products.toList()
                            coroutineScope.launch(Dispatchers.IO) {
                                val jsonContent = BackupExportHelper.exportProductsToJson(productsSnapshot)
                                val fileName = BackupExportHelper.generateBackupFileName("SKT_Urunler", "json")
                                val res = BackupExportHelper.saveJsonToDownloads(context, jsonContent, fileName)
                                withContext(Dispatchers.Main) {
                                    if (res.isSuccess) {
                                        Toast.makeText(context, "✅ Ürün yedeği İndirilenler klasörüne kaydedildi:\n$fileName", Toast.LENGTH_LONG).show()
                                    } else {
                                        Toast.makeText(context, "Kayıt hatası: ${res.exceptionOrNull()?.localizedMessage}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                    },
                    onTriggerCountAndIadeExport = {
                        onExportCountAndIadeJson { jsonContent ->
                            coroutineScope.launch(Dispatchers.IO) {
                                val fileName = BackupExportHelper.generateBackupFileName("SKT_Sayim_Iade_Yedek", "json")
                                val res = BackupExportHelper.saveJsonToDownloads(context, jsonContent, fileName)
                                withContext(Dispatchers.Main) {
                                    if (res.isSuccess) {
                                        Toast.makeText(context, "✅ Sayım & İade yedeği İndirilenler klasörüne kaydedildi:\n$fileName", Toast.LENGTH_LONG).show()
                                    } else {
                                        Toast.makeText(context, "Kayıt hatası: ${res.exceptionOrNull()?.localizedMessage}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                    },
                    onTriggerCsvExport = {
                        if (products.isEmpty()) {
                            Toast.makeText(context, "Dışa aktarılacak ürün bulunamadı.", Toast.LENGTH_SHORT).show()
                        } else {
                            val productsSnapshot = products.toList()
                            coroutineScope.launch(Dispatchers.IO) {
                                val csvContent = BackupExportHelper.exportProductsToCsv(productsSnapshot)
                                val fileName = BackupExportHelper.generateBackupFileName("SKT_Urun_Stok_Raporu", "csv")
                                val res = BackupExportHelper.saveFileToDownloads(context, csvContent, fileName, "text/csv")
                                withContext(Dispatchers.Main) {
                                    if (res.isSuccess) {
                                        Toast.makeText(context, "✅ CSV Raporu İndirilenler klasörüne kaydedildi:\n$fileName", Toast.LENGTH_LONG).show()
                                    } else {
                                        Toast.makeText(context, "Kayıt hatası: ${res.exceptionOrNull()?.localizedMessage}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                    },
                    onTriggerCsvImport = {
                        csvImportLauncher.launch(
                            arrayOf(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                "text/comma-separated-values",
                                "text/csv",
                                "text/plain",
                                "*/*"
                            )
                        )
                    },
                    isRestoringBackup = isRestoringBackup,
                    onSelectBackupToRestore = { backup ->
                        selectedBackupToRestore = backup
                    },
                    onFixAndRepairDatabase = onFixAndRepairDatabase,
                    onRepairResult = { msg -> repairResultText = msg }
                )
            }
        }
    }

    // Delegated Dialogs
    CsvScreenResetDatabaseDialog(
        show = showResetDialog,
        onDismiss = { showResetDialog = false },
        onConfirm = onResetDatabase,
        context = context
    )

    CsvScreenProfileEditDialog(
        show = showProfileDialog,
        name = editName,
        role = editRole,
        department = editDepartment,
        onNameChange = { editName = it },
        onRoleChange = { editRole = it },
        onDepartmentChange = { editDepartment = it },
        currentUser = currentUser,
        onDismiss = { showProfileDialog = false },
        context = context
    )

    CsvScreenRepairResultDialog(
        repairResultText = repairResultText,
        onDismiss = { repairResultText = null }
    )

    CsvScreenBackupStatusMessageDialog(
        message = backupStatusMessage,
        onDismiss = { backupStatusMessage = null }
    )

    CsvScreenRestoreConfirmationDialog(
        backupMetadata = selectedBackupToRestore,
        onDismiss = { selectedBackupToRestore = null },
        onConfirmRestoreFile = { b ->
            val file = b.file
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    if (!file.exists()) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Yedek dosyası bulunamadı.", Toast.LENGTH_SHORT).show()
                        }
                        return@launch
                    }
                    val jsonStr = file.readText(Charsets.UTF_8)
                    withContext(Dispatchers.Main) {
                        onRestoreFromJson(jsonStr, true) { res ->
                            if (res.success) {
                                val restoreToast = if (res.inventoryAuditsRestored > 0) {
                                    "✅ Yedek ve Envanter kayıtları geri yüklendi!"
                                } else {
                                    "✅ Yedek başarıyla geri yüklendi!"
                                }
                                Toast.makeText(context, restoreToast, Toast.LENGTH_LONG).show()
                            }
                            backupStatusMessage = res.message
                            reloadLocalBackups()
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Hata: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    )

    // Manual JSON Import Confirmation Dialog
    if (restorePendingJson != null) {
        AlertDialog(
            onDismissRequest = { restorePendingJson = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Restore, contentDescription = null, tint = TurquoisePrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Yedekten Geri Yükle", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Text("Seçtiğiniz JSON yedek dosyası mevcut verilerinizle birleştirilerek güvenle geri yüklenecektir. Devam edilsin mi?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val json = restorePendingJson ?: return@Button
                        restorePendingJson = null
                        isRestoringBackup = true
                        onRestoreFromJson(json, true) { res ->
                            isRestoringBackup = false
                            backupStatusMessage = res.message
                            if (res.success) {
                                val restoreToast = if (res.inventoryAuditsRestored > 0) {
                                    "✅ Yedek ve Envanter kayıtları geri yüklendi!"
                                } else {
                                    "✅ Yedek başarıyla geri yüklendi!"
                                }
                                Toast.makeText(context, restoreToast, Toast.LENGTH_LONG).show()
                            }
                            reloadLocalBackups()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary)
                ) {
                    Text("GERİ YÜKLE", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { restorePendingJson = null }) {
                    Text("Vazgeç")
                }
            }
        )
    }
}

@Composable
private fun SegmentedTabButton(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    isDarkMode: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (isSelected) {
        if (isDarkMode) TurquoiseDark else Slate900
    } else {
        Color.Transparent
    }
    val contentColor = if (isSelected) {
        Color.White
    } else {
        if (isDarkMode) Color(0xFF94A3B8) else Slate700
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = containerColor,
        shadowElevation = if (isSelected) 1.dp else 0.dp,
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                color = contentColor
            )
        }
    }
}
