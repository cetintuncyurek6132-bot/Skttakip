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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.ui.theme.NormalGreen
import com.example.ui.theme.NormalGreenBorder
import com.example.ui.theme.NormalGreenContainer
import com.example.ui.theme.NormalGreenDark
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

    // Gemini API çağrısı bir suspend işlem olduğu için state ile yönetilmeli
    var noteItems by remember { mutableStateOf<List<String>>(emptyList()) }
    var isLoadingNotes by remember { mutableStateOf(true) }
    val sourceNotes = updateInfo.rawReleaseNotes.ifBlank { updateInfo.releaseNotes }

    LaunchedEffect(sourceNotes, cleanVer) {
        isLoadingNotes = true
        try {
            val translated = ReleaseNotesTranslator.translateSmart(
                rawNotes = sourceNotes,
                versionName = cleanVer
            ).filterNot { ReleaseNotesTranslator.isVersionHeaderNote(it) }
            noteItems = if (translated.isNotEmpty()) {
                translated
            } else {
                ReleaseNotesTranslator.getCorporateFallback(cleanVer)
            }
        } catch (_: Exception) {
            noteItems = ReleaseNotesTranslator.getCorporateFallback(cleanVer)
        } finally {
            isLoadingNotes = false
        }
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
            shadowElevation = 12.dp,
            tonalElevation = 1.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .background(if (isReadyToInstall) NormalGreenDark else TurquoiseDark)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                // Üst sağ kapatma butonu + Hero İkonu
                Box(modifier = Modifier.fillMaxWidth()) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("app_update_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Kapat",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = if (isReadyToInstall) {
                            NormalGreen.copy(alpha = 0.16f)
                        } else {
                            TurquoisePrimary.copy(alpha = 0.14f)
                        },
                        modifier = Modifier
                            .size(56.dp)
                            .align(Alignment.Center)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isReadyToInstall) {
                                    Icons.Default.SystemUpdate
                                } else {
                                    Icons.Default.RocketLaunch
                                },
                                contentDescription = null,
                                tint = if (isReadyToInstall) {
                                    if (isDark) NormalGreenBorder else NormalGreenDark
                                } else {
                                    if (isDark) TurquoiseLight else TurquoiseDark
                                },
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = when {
                        isReadyToInstall -> "Güncelleme Kuruluma Hazır"
                        isDownloading -> "Güncelleme İndiriliyor"
                        else -> "Yeni Sürüm Hazır!"
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Sürüm Karşılaştırma & Boyut Rozetleri
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val versionBadgeText = if (
                        currentCleanVer.isNotBlank() &&
                        !currentCleanVer.equals(cleanVer, ignoreCase = true)
                    ) {
                        "v$currentCleanVer → v$cleanVer"
                    } else {
                        "Sürüm: v$cleanVer"
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDark) TurquoiseContainer.copy(alpha = 0.65f) else TurquoiseLight,
                        border = BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = versionBadgeText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) TurquoiseLight else TurquoiseDark,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    if (updateInfo.apkSizeFormatted.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = "Boyut: ${updateInfo.apkSizeFormatted}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Kaydırılabilir Orta İçerik Alanı (küçük ekranlarda butonların taşmasını önler)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = when {
                            isReadyToInstall ->
                                "Kurulum paketi indirildi. Tek dokunuşla yeni sürüme geçebilirsiniz."
                            isDownloading ->
                                "İndirme devam ederken pencereyi kapatıp uygulamayı kullanmaya devam edebilirsiniz."
                            else ->
                                "Uygulamayı en güncel özellikler ve performans iyileştirmeleriyle kullanmak için güncelleyin."
                        },
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        lineHeight = 17.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                    )

                    // Güncelleme Notları ("Neler Yeni?" Kutusu)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.45f else 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp, max = 220.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NewReleases,
                                    contentDescription = null,
                                    tint = if (isDark) TurquoiseLight else TurquoiseDark,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Neler Yeni?",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) TurquoiseLight else TurquoiseDark
                                )
                            }

                            if (isLoadingNotes) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    repeat(3) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.85f)
                                                .height(14.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                                        )
                                    }
                                }
                            } else {
                                noteItems.forEach { note ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = NormalGreen,
                                            modifier = Modifier
                                                .size(15.dp)
                                                .padding(top = 2.dp)
                                        )
                                        Text(
                                            text = note,
                                            fontSize = 12.5.sp,
                                            lineHeight = 18.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // İndirme Durumu (Animasyonlu İkon + Shimmer Progress Bar & Canlı MB Takibi)
                    val showDownloadSection = isDownloading || isReadyToInstall
                    if (showDownloadSection) {
                        UpdateDownloadProgressSection(
                            downloadProgress = if (isReadyToInstall) 100 else downloadProgress,
                            downloadedBytes = downloadedBytes,
                            totalBytes = totalBytes,
                            fallbackSizeFormatted = updateInfo.apkSizeFormatted,
                            fallbackSizeBytes = updateInfo.apkSizeBytes,
                            isDark = isDark
                        )
                    }

                    // İzin Uyarısı (APK indirildi ama Android "Bilinmeyen Uygulamalara İzin Ver" kapalıysa)
                    if (isReadyToInstall && !canInstallPackages) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDark) TurquoiseContainer.copy(alpha = 0.35f) else WarningBlueContainer.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, WarningBlueBorder.copy(alpha = if (isDark) 0.5f else 0.9f)),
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
                                    imageVector = Icons.Default.Info,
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

                    // Hata Durumu Kartı
                    if (hasDownloadError) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDark) ExpiredRedDark.copy(alpha = 0.25f) else ExpiredRedContainer.copy(alpha = 0.8f),
                            border = BorderStroke(1.dp, ExpiredRedBorder.copy(alpha = if (isDark) 0.5f else 0.9f)),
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
                                    imageVector = Icons.Default.WarningAmber,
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
                }

                Spacer(modifier = Modifier.height(16.dp))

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
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            text = if (isDownloading) "Arka Planda İndir" else "Daha Sonra",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val primaryColor = when {
                        isReadyToInstall -> NormalGreenDark
                        else -> TurquoisePrimary
                    }

                    Button(
                        onClick = {
                            when {
                                isReadyToInstall -> onInstallDownloaded?.invoke()
                                else -> onConfirmUpdate()
                            }
                        },
                        enabled = !isDownloading,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("app_update_confirm_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryColor,
                            contentColor = Color.White,
                            disabledContainerColor = TurquoisePrimary.copy(alpha = 0.65f),
                            disabledContentColor = Color.White.copy(alpha = 0.9f)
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
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            isReadyToInstall -> {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = Color.White
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Şimdi Kur",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                            hasDownloadError -> {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = Color.White
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Tekrar Dene",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                            else -> {
                                Icon(
                                    imageVector = Icons.Default.CloudDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = Color.White
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Şimdi Güncelle",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // İsteğe Bağlı "Bu sürümü atla" seçeneği (sadece otomatik açılışta, indirme yokken)
                if (onSkipVersion != null && !isDownloading && !isReadyToInstall) {
                    Spacer(modifier = Modifier.height(4.dp))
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

    // İndirme sürerken dönen/nabız atan animasyon ve shimmer; tamamlanınca animasyonu durdur
    val iconRotation: Float
    val pulseAlpha: Float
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
        val alpha by infiniteTransition.animateFloat(
            initialValue = 0.5f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "update_icon_pulse_alpha"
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
        pulseAlpha = alpha
        shimmerProgress = shimmer
    } else {
        iconRotation = 0f
        pulseAlpha = 1f
        shimmerProgress = 0f
    }

    val containerBg = if (isDownloadCompleted) {
        if (isDark) NormalGreenDark.copy(alpha = 0.28f) else NormalGreenContainer.copy(alpha = 0.55f)
    } else {
        if (isDark) TurquoiseContainer.copy(alpha = 0.45f) else TurquoiseLight.copy(alpha = 0.55f)
    }
    val containerBorder = if (isDownloadCompleted) {
        NormalGreenBorder.copy(alpha = if (isDark) 0.55f else 0.8f)
    } else {
        TurquoisePrimary.copy(alpha = 0.4f)
    }
    val badgeBg = if (isDownloadCompleted) {
        if (isDark) NormalGreenDark.copy(alpha = 0.45f) else NormalGreenContainer
    } else {
        TurquoisePrimary.copy(alpha = 0.18f)
    }
    val badgeTint = if (isDownloadCompleted) {
        if (isDark) NormalGreenBorder else NormalGreenDark
    } else {
        if (isDark) TurquoiseLight else TurquoiseDark
    }
    val barColor = if (isDownloadCompleted) {
        if (isDark) NormalGreen else NormalGreenDark
    } else {
        TurquoisePrimary
    }
    val barTrackColor = if (isDownloadCompleted) {
        NormalGreenBorder.copy(alpha = 0.3f)
    } else {
        TurquoisePrimary.copy(alpha = 0.18f)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("app_update_download_progress_card"),
        shape = RoundedCornerShape(16.dp),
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
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = badgeBg,
                    modifier = Modifier
                        .size(40.dp)
                        .graphicsLayer {
                            alpha = pulseAlpha
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isDownloadCompleted) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "İndirme tamamlandı",
                                tint = badgeTint,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = "Güncelleme indiriliyor",
                                tint = badgeTint,
                                modifier = Modifier
                                    .size(22.dp)
                                    .rotate(iconRotation)
                                    .graphicsLayer {
                                        scaleX = -1f
                                    }
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (isDownloadCompleted) "İndirme Tamamlandı" else "Güncelleme İndiriliyor...",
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
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Black,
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
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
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

            // 8.dp kalınlıkta, tamamen yuvarlak (RoundedCornerShape(50)) ve shimmer efektli ilerleme çubuğu
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(barTrackColor)
            ) {
                val fillModifier = Modifier
                    .fillMaxWidth(fraction = animatedFraction.coerceIn(0.02f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))

                if (isDownloadCompleted) {
                    Box(
                        modifier = fillModifier.background(barColor)
                    )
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
                    Box(
                        modifier = fillModifier.background(shimmerBrush)
                    )
                }
            }
        }
    }
}
