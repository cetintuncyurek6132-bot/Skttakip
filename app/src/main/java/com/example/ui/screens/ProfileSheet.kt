package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.DashboardState
import com.example.ui.theme.CriticalOrange
import com.example.ui.theme.CriticalOrangeDark
import com.example.ui.theme.ExpiredRed
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.NormalGreen
import com.example.ui.theme.NormalGreenContainer
import com.example.ui.theme.NormalGreenDark
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.TurquoisePrimary
import kotlinx.coroutines.launch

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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 460.dp)
                .wrapContentHeight()
                .heightIn(max = 680.dp)
                .testTag("profile_sheet_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = Slate50,
            border = BorderStroke(1.dp, Slate200),
            shadowElevation = 10.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Üst Kurumsal Şerit
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(TurquoiseDark)
                )

                // HEADER
                Surface(
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(TurquoiseLight),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Badge,
                                    contentDescription = "Profil",
                                    tint = TurquoiseDark,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Kullanıcı Profili",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.5.sp,
                                    letterSpacing = (-0.2).sp,
                                    color = Slate900,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = userRole.ifBlank { currentUser?.roleTitle ?: "Mağaza Personeli" },
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Slate700.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("profile_sheet_close_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Slate50)
                                    .border(1.dp, Slate200, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Kapat",
                                    tint = Slate600,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = Slate200, thickness = 1.dp)

                LazyColumn(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. KULLANICI BİLGİ KARTI
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Slate200)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                if (!isEditing) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Slate100),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Person,
                                                    contentDescription = null,
                                                    tint = Slate900,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = userName.ifBlank { "Kullanıcı" },
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Slate900,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val subtitleText = listOf(userBranch, userDepartment)
                                                    .filter { it.isNotBlank() }
                                                    .joinToString(" • ")
                                                if (subtitleText.isNotBlank()) {
                                                    Text(
                                                        text = subtitleText,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = Slate700.copy(alpha = 0.78f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }

                                        IconButton(onClick = { isEditing = true }) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(TurquoiseLight),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Edit,
                                                    contentDescription = "Düzenle",
                                                    tint = TurquoiseDark,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "Profil Bilgilerini Düzenle",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = TurquoiseDark
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))

                                    OutlinedTextField(
                                        value = tempName,
                                        onValueChange = { tempName = it },
                                        label = { Text("Kullanıcı Adı") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = TurquoiseDark,
                                            unfocusedBorderColor = Slate200,
                                            focusedContainerColor = Slate50,
                                            unfocusedContainerColor = Slate50
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))

                                    OutlinedTextField(
                                        value = tempBranch,
                                        onValueChange = { tempBranch = it },
                                        label = { Text("Şube / Not") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = TurquoiseDark,
                                            unfocusedBorderColor = Slate200,
                                            focusedContainerColor = Slate50,
                                            unfocusedContainerColor = Slate50
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(onClick = { isEditing = false }) {
                                            Text("Vazgeç", color = Slate700, fontWeight = FontWeight.SemiBold)
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Button(
                                            onClick = {
                                                isEditing = false
                                                onUpdateProfile(tempName, tempBranch, userRole, userDepartment)
                                                Toast.makeText(context, "Profil güncellendi.", Toast.LENGTH_SHORT).show()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = TurquoiseDark),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Kaydet", color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. SKT BAŞARI SKORU (Kurumsal KPI Kartı)
                    item {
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
                            dashboardState.expiredCount == 0 -> "%100 Temiz"
                            else -> "%$healthPercent Sağlıklı"
                        }
                        val statusColor = when {
                            totalTracked == 0 -> Slate700
                            dashboardState.expiredCount == 0 -> NormalGreenDark
                            healthPercent >= 90 -> TurquoiseDark
                            else -> CriticalOrangeDark
                        }
                        val statusBg = when {
                            totalTracked == 0 -> Slate100
                            dashboardState.expiredCount == 0 -> NormalGreenContainer
                            healthPercent >= 90 -> TurquoiseLight
                            else -> Color(0xFFFFEDD5)
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Slate200)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .background(if (dashboardState.expiredCount == 0) NormalGreen else TurquoiseDark)
                                )
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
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
                                                    .size(30.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(TurquoiseLight),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.EmojiEvents,
                                                    contentDescription = null,
                                                    tint = TurquoiseDark,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Text(
                                                text = "SKT Başarı Skoru",
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Slate900
                                            )
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(7.dp),
                                            color = statusBg
                                        ) {
                                            Text(
                                                text = statusLabel,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = statusColor,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp)
                                            )
                                        }
                                    }

                                    LinearProgressIndicator(
                                        progress = { healthRatio },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = if (dashboardState.expiredCount == 0) NormalGreen else TurquoisePrimary,
                                        trackColor = Slate100
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ProfileMetricTile(
                                            label = "Takip Edilen",
                                            value = "${dashboardState.totalCount}",
                                            valueColor = Slate900,
                                            modifier = Modifier.weight(1f)
                                        )
                                        ProfileMetricTile(
                                            label = "Geçen SKT",
                                            value = "${dashboardState.expiredCount}",
                                            valueColor = ExpiredRedDark,
                                            modifier = Modifier.weight(1f)
                                        )
                                        ProfileMetricTile(
                                            label = "Kritik (1-7g)",
                                            value = "${dashboardState.criticalCount}",
                                            valueColor = CriticalOrangeDark,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. PİL VE ENERJİ OPTİMİZASYONU
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Slate200)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isBatterySaverMode) NormalGreenContainer else Slate100),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.BatteryChargingFull,
                                                contentDescription = null,
                                                tint = if (isBatterySaverMode) NormalGreenDark else Slate700,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                        Text(
                                            text = "Pil ve Enerji Optimizasyonu",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Slate900,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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

                                Text(
                                    text = if (isBatterySaverMode) {
                                        "Eko pil tasarrufu aktif: kamera işlemci yükü azaltıldı."
                                    } else {
                                        "Kamera analiz hızını optimize ederek batarya ömrünü uzatın."
                                    },
                                    fontSize = 11.5.sp,
                                    color = if (isBatterySaverMode) NormalGreenDark else Slate700.copy(alpha = 0.78f),
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }

                    // 4. SİSTEM VE GÜNCELLEME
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
                                onInstallDownloaded = downloadedApkFile?.takeIf { isReadyToInstall }?.let { apkFile ->
                                    {
                                        com.example.util.AppUpdateChecker.installApk(context, apkFile)
                                    }
                                },
                                onDismiss = {
                                    profileUpdateInfoDialog = null
                                }
                            )
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Slate200)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Slate100),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Tune,
                                            contentDescription = null,
                                            tint = Slate900,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = "Sistem ve Güncelleme",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Slate900
                                    )
                                }

                                if (currentUser?.canAccessSettings == true) {
                                    Button(
                                        onClick = {
                                            onDismiss()
                                            onNavigateToCsv()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Slate900),
                                        shape = RoundedCornerShape(11.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Settings,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        val settingsBtnText = if (currentUser?.role == "MS") {
                                            "Ayarlar & Veri Yönetimi"
                                        } else {
                                            "Genel Ayarlar"
                                        }
                                        Text(settingsBtnText, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    }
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
                                                    Toast.makeText(
                                                        context,
                                                        "Uygulamanız güncel (v${com.example.BuildConfig.VERSION_NAME})",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }.onFailure { err ->
                                                Toast.makeText(
                                                    context,
                                                    "Güncelleme kontrolü başarısız: ${err.localizedMessage}",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(11.dp),
                                    border = BorderStroke(1.dp, Slate200),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TurquoiseDark)
                                ) {
                                    if (isProfileCheckingUpdate) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = TurquoiseDark,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Kontrol ediliyor...", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.SystemUpdate,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Güncellemeleri Denetle", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = Slate200, thickness = 1.dp)

                // ALT KAPATMA ÇUBUĞU
                Surface(
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Sürüm ${com.example.BuildConfig.VERSION_NAME}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate700.copy(alpha = 0.72f)
                        )
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = TurquoiseDark),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
                            modifier = Modifier.height(42.dp)
                        ) {
                            Text(
                                text = "Tamam",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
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
private fun ProfileMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Slate50,
        border = BorderStroke(1.dp, Slate200),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = label,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Slate700.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                maxLines = 1
            )
        }
    }
}
