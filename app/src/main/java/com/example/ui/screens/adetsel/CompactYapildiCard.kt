package com.example.ui.screens.adetsel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdetselKayit
import com.example.data.Product
import com.example.ui.theme.ExpiredRed
import com.example.ui.theme.ExpiredRedBorder
import com.example.ui.theme.ExpiredRedContainer
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.NormalGreenBorder
import com.example.ui.theme.NormalGreenContainer
import com.example.ui.theme.NormalGreenDark
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.TurquoiseContainer
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.WarningBlueBorder
import com.example.ui.theme.WarningBlueContainer
import com.example.ui.theme.WarningBlueDark
import kotlin.math.abs

/**
 * COMPACT YAPILDI CARD
 * Temiz, kesintisiz, 48dp dokunma hedefli tamamlanmış sayım kartı.
 */
@Composable
fun CompactYapildiCard(
    kayit: AdetselKayit,
    allProducts: List<Product> = emptyList(),
    onUndo: () -> Unit,
    onDelete: () -> Unit,
    onEditCount: () -> Unit,
    onViewDetail: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val absFark = abs(kayit.farkAdet)
    val statusBg: Color
    val statusText: Color
    val statusLabel: String

    when (kayit.sayimSonucu) {
        "EKSIK" -> {
            statusBg = if (isDark) ExpiredRedDark.copy(alpha = 0.28f) else ExpiredRedContainer
            statusText = if (isDark) ExpiredRedBorder else ExpiredRedDark
            val miktar = if (absFark == 0) 1 else absFark
            statusLabel = "$miktar Eksik"
        }
        "FAZLA" -> {
            statusBg = if (isDark) WarningBlueDark.copy(alpha = 0.28f) else WarningBlueContainer
            statusText = if (isDark) WarningBlueBorder else WarningBlueDark
            val miktar = if (absFark == 0) 1 else absFark
            statusLabel = "$miktar Fazla"
        }
        else -> {
            statusBg = if (isDark) NormalGreenDark.copy(alpha = 0.28f) else NormalGreenContainer
            statusText = if (isDark) NormalGreenBorder else NormalGreenDark
            statusLabel = "TAM"
        }
    }

    val accentTint = if (isDark) TurquoiseLight else TurquoiseDark
    val metaColor = MaterialTheme.colorScheme.onSurfaceVariant
    val subtleBg = if (isDark) MaterialTheme.colorScheme.surfaceVariant else Slate100
    val rafContainer = if (isDark) TurquoiseContainer.copy(alpha = 0.45f) else TurquoiseLight.copy(alpha = 0.45f)

    val resolvedProductName = remember(kayit, allProducts) {
        resolveAdetselDisplayName(kayit, allProducts)
    }
    val resolvedCategory = remember(kayit, allProducts) {
        resolveAdetselCategory(kayit, allProducts)
    }
    val formattedDate = remember(kayit.eklenmeTarihi, kayit.islemTarihi) {
        formatAdetselTimestamp(kayit)
    }

    Card(
        onClick = onEditCount,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("yapildi_card_${kayit.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp),
        border = BorderStroke(
            1.dp,
            if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.55f) else Slate200
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 8.dp)
            ) {
                // Üst Satır: Sonuç Rozeti + Tarih + Raf Adedi
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = statusBg
                        ) {
                            Text(
                                text = statusLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = statusText,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        Text(
                            text = formattedDate,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = metaColor,
                            maxLines = 1
                        )
                    }

                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onEditCount() }
                            .testTag("yapildi_raf_badge_${kayit.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .height(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(rafContainer)
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Raf: ${kayit.sayilanAdet}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentTint,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Adedi Düzenle",
                                    tint = accentTint,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = resolvedProductName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    lineHeight = 18.5.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                val metaText = buildString {
                    append("KOD: ${kayit.getDisplayCode()}")
                    if (resolvedCategory.isNotBlank()) {
                        append(" • ")
                        append(resolvedCategory)
                    }
                }
                Text(
                    text = metaText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = metaColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (kayit.notlar.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Not: ${kayit.notlar}",
                        fontSize = 11.sp,
                        color = metaColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 14.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                thickness = 0.7.dp
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    TextButton(
                        onClick = onUndo,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = accentTint,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Tekrar Say",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentTint,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    TextButton(
                        onClick = onViewDetail,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = metaColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Detay",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = metaColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("yapildi_delete_button_${kayit.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(subtleBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Sil",
                            tint = ExpiredRed,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}
