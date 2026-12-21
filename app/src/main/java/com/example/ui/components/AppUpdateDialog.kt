package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.ui.theme.ExpiredRedBorder
import com.example.ui.theme.ExpiredRedContainer
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.NormalGreen
import com.example.ui.theme.NormalGreenBorder
import com.example.ui.theme.NormalGreenContainer
import com.example.ui.theme.NormalGreenDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate700
import com.example.ui.theme.TurquoiseContainer
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.theme.WarningBlueBorder
import com.example.ui.theme.WarningBlueContainer
import com.example.ui.theme.WarningBlueDark
import com.example.util.AppUpdateChecker
import com.example.util.AppUpdateInfo
import com.example.util.ReleaseNotesTranslator
import com.example.util.ReleaseNotesTranslator.CategorizedReleaseNote
import com.example.util.ReleaseNotesTranslator.ReleaseNoteCategory

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppUpdateDialog(
    updateInfo: AppUpdateInfo,
    isDownloading: Boolean,
    downloadProgress: Int,
    downloadedBytes: Long = 0L,
    totalBytes: Long = 0L,
    isDownloadCompleted: Boolean = false,
    downloadErrorMessage: String? = null,
    onConfirmUpdate: () -> Unit,
    onInstallDownloaded: (() -> Unit)? = null,
    onSkipVersion: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val cleanVer = remember(updateInfo.latestVersionName) {
        AppUpdateChecker.sanitizeVersionName(updateInfo.latestVersionName)
    }
    val currentCleanVer = remember {
        AppUpdateChecker.sanitizeVersionName(BuildConfig.VERSION_NAME)
    }

    var canInstallPackages by remember {
        mutableStateOf(AppUpdateChecker.canInstallPackages(context))
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canInstallPackages = AppUpdateChecker.canInstallPackages(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val isReadyToInstall = isDownloadCompleted && onInstallDownloaded != null
    val hasDownloadError = !isDownloading && !isReadyToInstall && !downloadErrorMessage.isNullOrBlank()

    var categorizedNotes by remember { mutableStateOf<List<CategorizedReleaseNote>>(emptyList()) }
    var isLoadingNotes by remember { mutableStateOf(true) }
    val sourceNotes = updateInfo.rawReleaseNotes.ifBlank { updateInfo.releaseNotes }

    LaunchedEffect(sourceNotes, cleanVer) {
        isLoadingNotes = true
        try {
            val translated = ReleaseNotesTranslator.translateSmart(
                rawNotes = sourceNotes,
                versionName = cleanVer
            ).filterNot { ReleaseNotesTranslator.isVersionHeaderNote(it) }
            val resolved = if (translated.isNotEmpty()) {
                translated
            } else {
                ReleaseNotesTranslator.getCorporateFallback(cleanVer)
            }
            categorizedNotes = ReleaseNotesTranslator.categorizeNotes(resolved)
        } catch (_: Exception) {
            categorizedNotes = ReleaseNotesTranslator.categorizeNotes(
                ReleaseNotesTranslator.getCorporateFallback(cleanVer)
            )
        } finally {
            isLoadingNotes = false
        }
    }

    val accentColor = when {
        isReadyToInstall -> NormalGreenDark
        hasDownloadError -> ExpiredRedDark
        else -> TurquoiseDark
    }
    val accentTintBg = when {
        isReadyToInstall -> if (isDark) NormalGreenDark.copy(alpha = 0.30f) else NormalGreenContainer
        hasDownloadError -> if (isDark) ExpiredRedDark.copy(alpha = 0.28f) else ExpiredRedContainer
        else -> if (isDark) TurquoiseContainer.copy(alpha = 0.55f) else TurquoiseLight
    }
    val accentIconTint = when {
        isReadyToInstall -> if (isDark) NormalGreenBorder else NormalGreenDark
        hasDownloadError -> if (isDark) ExpiredRedBorder else ExpiredRedDark
        else -> if (isDark) TurquoiseLight else TurquoiseDark
    }
    val headerIcon = when {
        isReadyToInstall -> Icons.Rounded.Verified
        hasDownloadError -> Icons.Rounded.ErrorOutline
        isDownloading -> Icons.Rounded.CloudDownload
        else -> Icons.Rounded.SystemUpdate
    }
    val headerTitle = when {
        isReadyToInstall -> "Kuruluma Hazır"
        hasDownloadError -> "İndirme Başarısız"
        isDownloading -> "Güncelleme İndiriliyor"
        else -> "Yeni Sürüm Hazır"
    }
    val headerSubtitle = when {
        isReadyToInstall -> "Paket doğrulandı, tek dokunuşla kurulumu başlatın."
        hasDownloadError -> "Bağlantınızı kontrol ederek yeniden deneyin."
        isDownloading -> "Pencereyi kapatıp çalışmaya devam edebilirsiniz."
        else -> "Güncel özellikler ve kararlılık iyileştirmeleri içerir."
    }

    val cardBorderColor = if (isDark) {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    } else {
        Slate200
    }
    val insetBg = if (isDark) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    } else {
        Slate50
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp)
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, cardBorderColor)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Üst kurumsal vurgu şeridi
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .background(accentColor)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 14.dp)
                ) {
                    // 1. Kompakt Kurumsal Başlık Satırı
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accentTintBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = headerIcon,
                                contentDescription = null,
                                tint = accentIconTint,
                                modifier = Modifier.size(23.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = headerTitle,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                letterSpacing = (-0.2).sp
                            )
                            Text(
                                text = headerSubtitle,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("app_update_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Kapat",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 2. Sürüm & Paket Bilgisi Şeridi
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val versionBadgeText = if (
                            currentCleanVer.isNotBlank() &&
                            !currentCleanVer.equals(cleanVer, ignoreCase = true)
                        ) {
                            "v$currentCleanVer  →  v$cleanVer"
                        } else {
                            "Sürüm v$cleanVer"
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isDark) TurquoiseContainer.copy(alpha = 0.55f) else TurquoiseLight.copy(alpha = 0.75f),
                            border = BorderStroke(1.dp, TurquoiseDark.copy(alpha = if (isDark) 0.45f else 0.25f))
                        ) {
                            Text(
                                text = versionBadgeText,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) TurquoiseLight else TurquoiseDark,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }

                        if (updateInfo.apkSizeFormatted.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = insetBg,
                                border = BorderStroke(1.dp, cardBorderColor)
                            ) {
                                Text(
                                    text = "Paket: ${updateInfo.apkSizeFormatted}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        if (!isDownloading && !isReadyToInstall && !hasDownloadError) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isDark) NormalGreenDark.copy(alpha = 0.25f) else NormalGreenContainer.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, NormalGreenBorder.copy(alpha = if (isDark) 0.4f else 0.85f))
                            ) {
                                Text(
                                    text = "Güncel Paket",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) NormalGreenBorder else NormalGreenDark,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 3. Kaydırılabilir Orta Bölüm (tek scroll konteyneri)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // İndirme İlerleme Kartı
                        if (isDownloading || isReadyToInstall) {
                            UpdateDownloadProgressSection(
                                downloadProgress = if (isReadyToInstall) 100 else downloadProgress,
                                downloadedBytes = downloadedBytes,
                                totalBytes = totalBytes,
                                fallbackSizeFormatted = updateInfo.apkSizeFormatted,
                                fallbackSizeBytes = updateInfo.apkSizeBytes,
                                isDark = isDark
                            )
                        }

                        // İzin Uyarısı
                        if (isReadyToInstall && !canInstallPackages) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isDark) TurquoiseContainer.copy(alpha = 0.3f) else WarningBlueContainer.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, WarningBlueBorder.copy(alpha = if (isDark) 0.45f else 0.9f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("app_update_permission_hint")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = if (isDark) WarningBlueBorder else WarningBlueDark,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .padding(top = 1.dp)
                                    )
                                    Text(
                                        text = "Kuruluma devam etmek için açılacak ekranda 'Bu kaynaktan izin ver' seçeneğini aktif edin.",
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp,
                                        color = if (isDark) WarningBlueBorder else WarningBlueDark,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        // Hata Kartı
                        if (hasDownloadError) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isDark) ExpiredRedDark.copy(alpha = 0.25f) else ExpiredRedContainer.copy(alpha = 0.8f),
                                border = BorderStroke(1.dp, ExpiredRedBorder.copy(alpha = if (isDark) 0.45f else 0.9f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("app_update_error_card")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = if (isDark) ExpiredRedBorder else ExpiredRedDark,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .padding(top = 1.dp)
                                    )
                                    Text(
                                        text = downloadErrorMessage.orEmpty(),
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        color = if (isDark) ExpiredRedBorder else ExpiredRedDark,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        // Kategorize Edilmiş Sürüm Notları Kartı
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = insetBg,
                            border = BorderStroke(1.dp, cardBorderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(
                                                    if (isDark) TurquoiseContainer.copy(alpha = 0.6f)
                                                    else TurquoiseLight.copy(alpha = 0.85f)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.NewReleases,
                                                contentDescription = null,
                                                tint = if (isDark) TurquoiseLight else TurquoiseDark,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Text(
                                            text = "Sürüm Notları",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    if (!isLoadingNotes && categorizedNotes.isNotEmpty()) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, cardBorderColor)
                                        ) {
                                            Text(
                                                text = "${categorizedNotes.size} Madde",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                if (isLoadingNotes) {
                                    ReleaseNotesSkeletonRows()
                                } else {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(0.dp)
                                    ) {
                                        categorizedNotes.forEachIndexed { index, item ->
                                            CategorizedReleaseNoteRow(
                                                item = item,
                                                isDark = isDark
                                            )
                                            if (index < categorizedNotes.lastIndex) {
                                                HorizontalDivider(
                                                    modifier = Modifier.padding(vertical = 8.dp),
                                                    thickness = 0.75.dp,
                                                    color = cardBorderColor.copy(alpha = 0.85f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 4. Alt Aksiyon Butonları
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("app_update_dismiss_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = BorderStroke(1.dp, cardBorderColor)
                        ) {
                            Text(
                                text = if (isDownloading) "Arka Planda" else "Daha Sonra",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val primaryContainerColor = when {
                            isReadyToInstall -> NormalGreenDark
                            else -> TurquoiseDark
                        }

                        Button(
                            onClick = {
                                if (isReadyToInstall) {
                                    onInstallDownloaded?.invoke()
                                } else {
                                    onConfirmUpdate()
                                }
                            },
                            enabled = !isDownloading,
                            modifier = Modifier
                                .weight(1.35f)
                                .height(48.dp)
                                .testTag("app_update_confirm_button"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            shape = RoundedCornerShape(12.dp),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 0.dp,
                                pressedElevation = 0.dp
                            ),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryContainerColor,
                                contentColor = Color.White,
                                disabledContainerColor = TurquoiseDark.copy(alpha = 0.65f),
                                disabledContentColor = Color.White.copy(alpha = 0.92f)
                            )
                        ) {
                            when {
                                isDownloading -> {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "İndiriliyor %${downloadProgress.coerceIn(0, 100)}",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                isReadyToInstall -> {
                                    Icon(
                                        imageVector = Icons.Rounded.SystemUpdate,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Şimdi Kur",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                                hasDownloadError -> {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Tekrar Dene",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                                else -> {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDownload,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Şimdi Güncelle",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    if (onSkipVersion != null && !isDownloading && !isReadyToInstall) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            TextButton(
                                onClick = onSkipVersion,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("app_update_skip_version_button")
                            ) {
                                Text(
                                    text = "Bu sürümü atla (v$cleanVer)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class NoteCategoryVisual(
    val icon: ImageVector,
    val badgeBg: Color,
    val contentTint: Color
)

@Composable
private fun rememberNoteCategoryVisual(
    category: ReleaseNoteCategory,
    isDark: Boolean
): NoteCategoryVisual {
    return when (category) {
        ReleaseNoteCategory.FEATURE -> NoteCategoryVisual(
            icon = Icons.Rounded.AutoAwesome,
            badgeBg = if (isDark) TurquoiseContainer.copy(alpha = 0.65f) else TurquoiseLight,
            contentTint = if (isDark) TurquoiseLight else TurquoiseDark
        )
        ReleaseNoteCategory.FIX -> NoteCategoryVisual(
            icon = Icons.Rounded.Build,
            badgeBg = if (isDark) ExpiredRedDark.copy(alpha = 0.30f) else ExpiredRedContainer,
            contentTint = if (isDark) ExpiredRedBorder else ExpiredRedDark
        )
        ReleaseNoteCategory.ANALYTICS -> NoteCategoryVisual(
            icon = Icons.AutoMirrored.Rounded.TrendingUp,
            badgeBg = if (isDark) WarningBlueDark.copy(alpha = 0.30f) else WarningBlueContainer,
            contentTint = if (isDark) WarningBlueBorder else WarningBlueDark
        )
        ReleaseNoteCategory.PERFORMANCE -> NoteCategoryVisual(
            icon = Icons.Rounded.Speed,
            badgeBg = if (isDark) NormalGreenDark.copy(alpha = 0.30f) else NormalGreenContainer,
            contentTint = if (isDark) NormalGreenBorder else NormalGreenDark
        )
        ReleaseNoteCategory.UI -> NoteCategoryVisual(
            icon = Icons.Rounded.Palette,
            badgeBg = IndigoAccent.copy(alpha = if (isDark) 0.28f else 0.12f),
            contentTint = if (isDark) Color(0xFFA5B4FC) else Color(0xFF4338CA)
        )
        ReleaseNoteCategory.IMPROVEMENT -> NoteCategoryVisual(
            icon = Icons.Rounded.Check,
            badgeBg = if (isDark) MaterialTheme.colorScheme.surfaceVariant else Slate200.copy(alpha = 0.7f),
            contentTint = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Slate700
        )
    }
}

@Composable
private fun CategorizedReleaseNoteRow(
    item: CategorizedReleaseNote,
    isDark: Boolean
) {
    val visual = rememberNoteCategoryVisual(item.category, isDark)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(visual.badgeBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = visual.icon,
                contentDescription = item.category.label,
                tint = visual.contentTint,
                modifier = Modifier.size(14.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = visual.badgeBg
            ) {
                Text(
                    text = item.category.label.uppercase(java.util.Locale.forLanguageTag("tr-TR")),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp,
                    color = visual.contentTint,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                )
            }
            Text(
                text = item.text,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ReleaseNotesSkeletonRows() {
    val infiniteTransition = rememberInfiniteTransition(label = "notes_skeleton_transition")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "notes_skeleton_alpha"
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf(0.92f, 0.76f, 0.84f).forEach { fraction ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f * alpha))
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .height(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f * alpha))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(13.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f * alpha))
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdateDownloadProgressSection(
    downloadProgress: Int,
    downloadedBytes: Long,
    totalBytes: Long,
    fallbackSizeFormatted: String,
    fallbackSizeBytes: Long,
    isDark: Boolean
) {
    val clampedProgress = downloadProgress.coerceIn(0, 100)
    val isDownloadCompleted = clampedProgress >= 100

    val animatedFraction by animateFloatAsState(
        targetValue = clampedProgress / 100f,
        animationSpec = tween(durationMillis = 320),
        label = "update_download_progress_fraction"
    )

    val sizeText = if (downloadedBytes > 0L) {
        val totalFormatted = if (totalBytes > 0L) {
            AppUpdateChecker.formatBytes(totalBytes)
        } else {
            fallbackSizeFormatted.ifBlank { AppUpdateChecker.formatBytes(downloadedBytes) }
        }
        "${AppUpdateChecker.formatBytes(downloadedBytes)} / $totalFormatted"
    } else if (fallbackSizeFormatted.isNotBlank()) {
        val estimatedBytes = (clampedProgress * (fallbackSizeBytes.takeIf { it > 0L } ?: (40 * 1024 * 1024L))) / 100
        "${AppUpdateChecker.formatBytes(estimatedBytes)} / $fallbackSizeFormatted"
    } else {
        ""
    }

    val iconRotation: Float
    val shimmerProgress: Float
    if (!isDownloadCompleted) {
        val infiniteTransition = rememberInfiniteTransition(label = "update_download_infinite")
        val rot by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "update_icon_rotation"
        )
        val shimmer by infiniteTransition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "update_bar_shimmer"
        )
        iconRotation = rot
        shimmerProgress = shimmer
    } else {
        iconRotation = 0f
        shimmerProgress = 0f
    }

    val containerBg = if (isDownloadCompleted) {
        if (isDark) NormalGreenDark.copy(alpha = 0.25f) else NormalGreenContainer.copy(alpha = 0.55f)
    } else {
        if (isDark) TurquoiseContainer.copy(alpha = 0.42f) else TurquoiseLight.copy(alpha = 0.5f)
    }
    val containerBorder = if (isDownloadCompleted) {
        NormalGreenBorder.copy(alpha = if (isDark) 0.5f else 0.85f)
    } else {
        TurquoiseDark.copy(alpha = if (isDark) 0.45f else 0.3f)
    }
    val badgeBg = if (isDownloadCompleted) {
        if (isDark) NormalGreenDark.copy(alpha = 0.45f) else NormalGreenContainer
    } else {
        TurquoiseDark.copy(alpha = 0.14f)
    }
    val badgeTint = if (isDownloadCompleted) {
        if (isDark) NormalGreenBorder else NormalGreenDark
    } else {
        if (isDark) TurquoiseLight else TurquoiseDark
    }
    val barColor = if (isDownloadCompleted) {
        if (isDark) NormalGreen else NormalGreenDark
    } else {
        TurquoiseDark
    }
    val barTrackColor = if (isDownloadCompleted) {
        NormalGreenBorder.copy(alpha = 0.3f)
    } else {
        TurquoiseDark.copy(alpha = 0.16f)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("app_update_download_progress_card"),
        shape = RoundedCornerShape(14.dp),
        color = containerBg,
        border = BorderStroke(1.dp, containerBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDownloadCompleted) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "İndirme tamamlandı",
                            tint = badgeTint,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = "Güncelleme indiriliyor",
                            tint = badgeTint,
                            modifier = Modifier
                                .size(20.dp)
                                .rotate(iconRotation)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = if (isDownloadCompleted) "İndirme Tamamlandı" else "İndiriliyor...",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDownloadCompleted) {
                            if (isDark) NormalGreenBorder else NormalGreenDark
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isDownloadCompleted) {
                                        if (isDark) NormalGreenBorder else NormalGreenDark
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            ) {
                                append("%$clampedProgress")
                            }
                            if (sizeText.isNotBlank()) {
                                withStyle(
                                    SpanStyle(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                ) {
                                    append("  •  $sizeText")
                                }
                            }
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(barTrackColor)
            ) {
                val fillModifier = Modifier
                    .fillMaxWidth(fraction = animatedFraction.coerceIn(0.03f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))

                if (isDownloadCompleted) {
                    Box(modifier = fillModifier.background(barColor))
                } else {
                    val shimmerBrush = Brush.linearGradient(
                        colors = listOf(
                            TurquoiseDark,
                            TurquoisePrimary,
                            Color(0xFF99F6E4),
                            TurquoisePrimary,
                            TurquoiseDark
                        ),
                        start = Offset((shimmerProgress - 0.35f) * 600f, 0f),
                        end = Offset((shimmerProgress + 0.35f) * 600f, 0f)
                    )
                    Box(modifier = fillModifier.background(shimmerBrush))
                }
            }
        }
    }
}
