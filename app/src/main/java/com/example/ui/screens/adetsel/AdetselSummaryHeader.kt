package com.example.ui.screens.adetsel

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ExpiredRedBorder
import com.example.ui.theme.ExpiredRedContainer
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.NormalGreen
import com.example.ui.theme.NormalGreenBorder
import com.example.ui.theme.NormalGreenContainer
import com.example.ui.theme.NormalGreenDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.TurquoiseContainer
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.theme.WarningBlueBorder
import com.example.ui.theme.WarningBlueContainer
import com.example.ui.theme.WarningBlueDark

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdetselSummaryHeader(
    stats: AdetselSummaryStats,
    onOpenQuickCount: () -> Unit,
    onOpenManualAdd: () -> Unit,
    onShareClick: () -> Unit,
    onExportClick: () -> Unit,
    onDiscrepancyFilterClick: (String) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val animatedProgress by animateFloatAsState(
        targetValue = stats.completionFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 350),
        label = "adetsel_progress"
    )
    val percent = (stats.completionFraction * 100f).toInt().coerceIn(0, 100)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = if (isDark) 0.dp else 1.dp,
        border = BorderStroke(
            1.dp,
            if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.55f) else Slate200
        )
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
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            // Üst Satır: İlerleme ve Özet Sayaçlar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (stats.totalCount == 0) {
                            "Sayım Başlatmaya Hazır"
                        } else {
                            "Sayım İlerlemesi • %$percent"
                        },
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (stats.totalCount == 0) {
                            "Kamera ile hızlı sayım başlatın veya ürün ekleyin"
                        } else {
                            "${stats.completedCount}/${stats.totalCount} ürün tamamlandı • ${stats.totalCountedUnits} raf adedi"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        lineHeight = 15.sp
                    )
                }

                // Paylaş & Dışa Aktar Aksiyon İkonları (48.dp touch target)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onShareClick,
                        modifier = Modifier.testTag("adetsel_share_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isDark) NormalGreenDark.copy(alpha = 0.28f)
                                    else NormalGreenContainer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Raporu Paylaş",
                                tint = if (isDark) NormalGreenBorder else NormalGreenDark,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onExportClick,
                        modifier = Modifier.testTag("adetsel_export_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isDark) TurquoiseContainer.copy(alpha = 0.55f)
                                    else TurquoiseLight.copy(alpha = 0.65f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = "Dışa Aktar",
                                tint = if (isDark) TurquoiseLight else TurquoiseDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // İlerleme Çubuğu (Kayıt varsa)
            if (stats.totalCount > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    if (animatedProgress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = animatedProgress.coerceIn(0.03f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(TurquoiseDark, NormalGreen)
                                    )
                                )
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SummaryStatPill(
                        label = "Bekleyen: ${stats.pendingCount}",
                        bg = if (isDark) TurquoiseContainer.copy(alpha = 0.45f) else TurquoiseLight.copy(alpha = 0.6f),
                        border = TurquoisePrimary.copy(alpha = 0.35f),
                        textColor = if (isDark) TurquoiseLight else TurquoiseDark
                    )
                    SummaryStatPill(
                        label = "Tam: ${stats.tamCount}",
                        bg = if (isDark) NormalGreenDark.copy(alpha = 0.28f) else NormalGreenContainer.copy(alpha = 0.7f),
                        border = NormalGreenBorder.copy(alpha = 0.7f),
                        textColor = if (isDark) NormalGreenBorder else NormalGreenDark,
                        onClick = { onDiscrepancyFilterClick("TAM") }
                    )
                    if (stats.eksikCount > 0) {
                        SummaryStatPill(
                            label = "Eksik: ${stats.eksikCount}",
                            bg = if (isDark) ExpiredRedDark.copy(alpha = 0.28f) else ExpiredRedContainer.copy(alpha = 0.8f),
                            border = ExpiredRedBorder.copy(alpha = 0.8f),
                            textColor = if (isDark) ExpiredRedBorder else ExpiredRedDark,
                            onClick = { onDiscrepancyFilterClick("EKSIK") }
                        )
                    }
                    if (stats.fazlaCount > 0) {
                        SummaryStatPill(
                            label = "Fazla: ${stats.fazlaCount}",
                            bg = if (isDark) WarningBlueDark.copy(alpha = 0.28f) else WarningBlueContainer.copy(alpha = 0.8f),
                            border = WarningBlueBorder.copy(alpha = 0.8f),
                            textColor = if (isDark) WarningBlueBorder else WarningBlueDark,
                            onClick = { onDiscrepancyFilterClick("FAZLA") }
                        )
                    }
                }
            }

            // Ana Hızlı Aksiyon Satırı (Hızlı Sayım Kamera + Manuel Ürün Ekle)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onOpenQuickCount,
                    modifier = Modifier
                        .weight(1.45f)
                        .height(48.dp)
                        .testTag("adetsel_quick_count_cta"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TurquoiseDark,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Hızlı Sayım",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onOpenManualAdd,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("adetsel_manual_add_cta"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    border = BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isDark) TurquoiseLight else TurquoiseDark
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Manuel Ekle",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun SummaryStatPill(
    label: String,
    bg: Color,
    border: Color,
    textColor: Color,
    onClick: (() -> Unit)? = null
) {
    val baseMod = if (onClick != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
    } else {
        Modifier
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = baseMod
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
