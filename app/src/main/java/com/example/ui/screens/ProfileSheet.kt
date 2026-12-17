package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.DashboardState
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSheet(
    userName: String,
    userBranch: String,
    userRole: String,
    userDepartment: String,
    userDutyStatus: String,
    soundEffectsEnabled: Boolean,
    vibrationEnabled: Boolean,
    isBatterySaverMode: Boolean = false,
    dashboardState: DashboardState,
    onDismiss: () -> Unit,
    onUpdateProfile: (name: String, branch: String, role: String, department: String) -> Unit,
    onUpdateDutyStatus: (status: String) -> Unit,
    onToggleSoundEffects: () -> Unit,
    onToggleVibration: () -> Unit,
    onToggleBatterySaverMode: () -> Unit = {},
    onNavigateToCsv: () -> Unit
) {
    val context = LocalContext.current
    val currentUser by com.example.auth.UserManager.currentUser.collectAsState()
    var isEditing by remember { mutableStateOf(false) }

    var tempName by remember(userName) { mutableStateOf(userName) }
    var tempBranch by remember(userBranch) { mutableStateOf(userBranch) }
    var tempRole by remember(userRole) { mutableStateOf(userRole) }
    var tempDepartment by remember(userDepartment) { mutableStateOf(userDepartment) }

    val departmentsList = remember {
        listOf("Süt & Şarküteri Reyonu", "Et & Tavuk Reyonu", "Unlu Mamuller", "Temizlik & Hijyen", "Meyve & Sebze", "Tüm Reyonlar")
    }

    val dutyStatusList = remember {
        listOf("Vardiyada (Aktif)", "Molada", "Saha Sayımında", "Vardiya Bitti")
    }

    var showResetDataDialog by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .wrapContentHeight()
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(32.dp),
            color = Color.White,
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                // HEADER
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(TurquoisePrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Badge,
                                contentDescription = "Profil",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Kullanıcı Profili",
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Kapat",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // STAFF CARD & DUTY STATUS
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                if (!isEditing) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Person,
                                                    contentDescription = null,
                                                    tint = TurquoiseDark,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = userName.ifBlank { "Kullanıcı" },
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            if (userBranch.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = userBranch,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        IconButton(onClick = { isEditing = true }) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Düzenle",
                                                tint = TurquoisePrimary
                                            )
                                        }
                                    }


                                } else {
                                    // EDIT MODE FORM
                                    Text(
                                        text = "PROFİL BİLGİLERİNİ DÜZENLE",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = TurquoiseDark
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))

                                    OutlinedTextField(
                                        value = tempName,
                                        onValueChange = { tempName = it },
                                        label = { Text("Kullanıcı Adı") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = TurquoisePrimary,
                                            unfocusedBorderColor = Color.Transparent,
                                            focusedContainerColor = Color.White,
                                            unfocusedContainerColor = Color.White
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))

                                    OutlinedTextField(
                                        value = tempBranch,
                                        onValueChange = { tempBranch = it },
                                        label = { Text("Açıklama / Not") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = TurquoisePrimary,
                                            unfocusedBorderColor = Color.Transparent,
                                            focusedContainerColor = Color.White,
                                            unfocusedContainerColor = Color.White
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(onClick = { isEditing = false }) {
                                            Text("Vazgeç", color = Slate500)
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(
                                            onClick = {
                                                isEditing = false
                                                onUpdateProfile(tempName, tempBranch, tempRole, tempDepartment)
                                                Toast.makeText(context, "Profil güncellendi.", Toast.LENGTH_SHORT).show()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("Kaydet", color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    // GAMIFICATION & PERFORMANCE STATS
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFEFFCFB)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            val totalTracked = dashboardState.totalCount
                            val healthyCount = (totalTracked - dashboardState.expiredCount).coerceAtLeast(0)
                            val healthRatio = if (totalTracked > 0) {
                                (healthyCount.toFloat() / totalTracked.toFloat()).coerceIn(0f, 1f)
                            } else {
                                1f
                            }
                            val healthPercent = (healthRatio * 100f).toInt()
                            val statusLabel = when {
                                totalTracked == 0 -> "Henüz Kayıt Yok"
                                dashboardState.expiredCount == 0 -> "%100 Temiz Reyon"
                                else -> "%$healthPercent Sağlıklı"
                            }
                            val statusColor = when {
                                totalTracked == 0 -> Slate500
                                dashboardState.expiredCount == 0 -> NormalGreen
                                healthPercent >= 90 -> TurquoiseDark
                                else -> CriticalOrange
                            }

                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "🏆 SKT BAŞARI SKORU",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                        color = TurquoiseDark
                                    )
                                    Text(
                                        text = statusLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = statusColor
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))

                                LinearProgressIndicator(
                                    progress = { healthRatio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = if (dashboardState.expiredCount == 0) NormalGreen else TurquoisePrimary,
                                    trackColor = Color.White
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(horizontalAlignment = Alignment.Start) {
                                        Text("📦 Takip Edilen Adet", fontSize = 10.sp, color = Slate500, fontWeight = FontWeight.Bold)
                                        Text("${dashboardState.totalCount} Kalem", fontSize = 13.sp, color = Slate900, fontWeight = FontWeight.Black)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("🚨 Geçen SKT", fontSize = 10.sp, color = Slate500, fontWeight = FontWeight.Bold)
                                        Text("${dashboardState.expiredCount} Adet", fontSize = 13.sp, color = ExpiredRed, fontWeight = FontWeight.Black)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("⚠️ Kritik SKT", fontSize = 10.sp, color = Slate500, fontWeight = FontWeight.Bold)
                                        Text("${dashboardState.criticalCount} Adet", fontSize = 13.sp, color = CriticalOrange, fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                        }
                    }

                    // BATTERY & ENERGY OPTIMIZATION CARD
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.BatteryChargingFull,
                                            contentDescription = null,
                                            tint = if (isBatterySaverMode) NormalGreen else TurquoisePrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "🔋 PİL VE ENERJİ OPTİMİZASYONU",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    Switch(
                                        checked = isBatterySaverMode,
                                        onCheckedChange = { onToggleBatterySaverMode() },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = NormalGreen
                                        )
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = if (isBatterySaverMode)
                                        "⚡ Eko Pil Tasarrufu AKTİF: Kamera ML Kit işlemci yükü %70 düşürüldü, OLED karanlık mod optimizasyonu devrede."
                                    else
                                        "Kamera analiz kare hızını optimize ederek ve ekran güç tüketimini azaltarak batarya ömrünü uzatın.",
                                    fontSize = 11.sp,
                                    color = if (isBatterySaverMode) NormalGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }

                    // QUICK SYSTEM ACTIONS (CSV Export / Settings & Update Check)
                    item {
                        var isProfileCheckingUpdate by remember { mutableStateOf(false) }
                        val coroutineScope = rememberCoroutineScope()
                        var profileUpdateInfoDialog by remember { mutableStateOf<com.example.util.AppUpdateInfo?>(null) }
                        var wasDownloadingInProfile by remember { mutableStateOf(false) }
                        val profileDownloadState by com.example.util.AppUpdateChecker.downloadProgressState.collectAsState()

                        LaunchedEffect(Unit) {
                            com.example.util.AppUpdateChecker.checkCurrentDownloadStatus(context)
                        }

                        LaunchedEffect(
                            profileDownloadState.isDownloading,
                            profileDownloadState.isCompleted,
                            profileUpdateInfoDialog
                        ) {
                            if (profileUpdateInfoDialog != null && profileDownloadState.isDownloading) {
                                wasDownloadingInProfile = true
                            } else if (wasDownloadingInProfile && profileDownloadState.isCompleted) {
                                wasDownloadingInProfile = false
                                if (com.example.util.AppUpdateChecker.canInstallPackages(context)) {
                                    profileUpdateInfoDialog = null
                                }
                            }
                        }

                        if (profileUpdateInfoDialog != null) {
                            val currentProfileInfo = profileUpdateInfoDialog!!
                            val cleanProfileVer = com.example.util.AppUpdateChecker.sanitizeVersionName(
                                currentProfileInfo.latestVersionName
                            )
                            val isMatchingVersionDownload = profileDownloadState.versionName.isBlank() ||
                                profileDownloadState.versionName.equals(cleanProfileVer, ignoreCase = true)
                            val downloadedApkFile = profileDownloadState.downloadedFile
                                ?.takeIf { it.exists() && it.length() > 0L }
                            val isReadyToInstall = isMatchingVersionDownload &&
                                profileDownloadState.isCompleted &&
                                downloadedApkFile != null

                            com.example.ui.components.AppUpdateDialog(
                                updateInfo = currentProfileInfo,
                                isDownloading = profileDownloadState.isDownloading,
                                downloadProgress = profileDownloadState.progress,
                                downloadedBytes = profileDownloadState.downloadedBytes,
                                totalBytes = profileDownloadState.totalBytes,
                                isDownloadCompleted = isReadyToInstall,
                                downloadErrorMessage = profileDownloadState.errorMessage?.takeIf { isMatchingVersionDownload },
                                onConfirmUpdate = {
                                    val downloadUrl = currentProfileInfo.downloadUrl
                                    if (downloadUrl.isNotBlank()) {
                                        com.example.util.AppUpdateChecker.startDownloadWithManager(
                                            context = context,
                                            downloadUrl = downloadUrl,
                                            versionName = currentProfileInfo.latestVersionName
                                        )
                                    }
                                },
                                onInstallDownloaded = if (isReadyToInstall && downloadedApkFile != null) {
                                    {
                                        com.example.util.AppUpdateChecker.installApk(context, downloadedApkFile)
                                    }
                                } else null,
                                onDismiss = {
                                    profileUpdateInfoDialog = null
                                }
                            )
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "🛠️ SİSTEM VE GÜNCELLEME",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                if (currentUser?.canAccessSettings == true) {
                                    Button(
                                        onClick = {
                                            onDismiss()
                                            onNavigateToCsv()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(imageVector = Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        val settingsBtnText = if (currentUser?.role == "MS") "AYARLAR & CSV VERİ YÖNETİMİ" else "GENEL AYARLAR"
                                        Text(settingsBtnText, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }

                                OutlinedButton(
                                    onClick = {
                                        isProfileCheckingUpdate = true
                                        coroutineScope.launch {
                                            val result = com.example.util.AppUpdateChecker.checkForUpdates()
                                            isProfileCheckingUpdate = false
                                            result.onSuccess { info ->
                                                if (info.hasUpdate) {
                                                    profileUpdateInfoDialog = info
                                                } else {
                                                    Toast.makeText(context, "✅ Uygulamanız güncel (v${com.example.BuildConfig.VERSION_NAME})", Toast.LENGTH_SHORT).show()
                                                }
                                            }.onFailure { err ->
                                                Toast.makeText(context, "Güncelleme kontrolü başarısız: ${err.localizedMessage}", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TurquoiseDark)
                                ) {
                                    if (isProfileCheckingUpdate) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = TurquoisePrimary,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("KONTROL EDİLİYOR...", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    } else {
                                        Icon(imageVector = Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("GÜNCELLEMELERİ DENETLE", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("TAMAM / BİTİR", fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color.White)
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sürüm ${com.example.BuildConfig.VERSION_NAME}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
