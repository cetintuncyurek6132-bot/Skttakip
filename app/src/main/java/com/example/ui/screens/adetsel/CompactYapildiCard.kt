package com.example.ui.screens.adetsel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.example.ui.theme.Slate200
import com.example.ui.theme.TurquoiseContainer
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.theme.WarningBlueBorder
import com.example.ui.theme.WarningBlueContainer
import com.example.ui.theme.WarningBlueDark

/**
 * COMPACT YAPILDI CARD
 * Karanlık mod uyumlu, 48dp dokunma hedefli, kategori ve not rozetli tamamlanmış sayım kartı.
 */
@OptIn(ExperimentalLayoutApi::class)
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
    val statusBg: Color
    val statusText: Color
    val statusBorder: Color
    val statusLabel: String

    val absFark = kotlin.math.abs(kayit.farkAdet)
    when (kayit.sayimSonucu) {
        "EKSIK" -> {
            statusBg = if (isDark) ExpiredRedDark.copy(alpha = 0.28f) else ExpiredRedContainer
            statusText = if (isDark) ExpiredRedBorder else ExpiredRedDark
            statusBorder = ExpiredRedBorder
            val miktar = if (absFark == 0) 1 else absFark
            statusLabel = "$miktar Adet Eksik"
        }
        "FAZLA" -> {
            statusBg = if (isDark) WarningBlueDark.copy(alpha = 0.28f) else WarningBlueContainer
            statusText = if (isDark) WarningBlueBorder else WarningBlueDark
            statusBorder = WarningBlueBorder
            val miktar = if (absFark == 0) 1 else absFark
            statusLabel = "$miktar Adet Fazla"
        }
        else -> {
            statusBg = if (isDark) NormalGreenDark.copy(alpha = 0.28f) else NormalGreenContainer
            statusText = if (isDark) NormalGreenBorder else NormalGreenDark
            statusBorder = NormalGreenBorder
            statusLabel = "TAM"
        }
    }

    val accentTint = if (isDark) TurquoiseLight else TurquoiseDark
    val badgeContainer = MaterialTheme.colorScheme.surfaceVariant
    val badgeText = MaterialTheme.colorScheme.onSurfaceVariant
    val rafContainer = if (isDark) TurquoiseContainer.copy(alpha = 0.45f) else TurquoiseLight.copy(alpha = 0.25f)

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
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 0.5.dp),
        border = BorderStroke(
            1.dp,
            if (isDark) statusBorder.copy(alpha = 0.4f) else Slate200
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .fillMaxHeight()
                    .background(statusBorder)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(12.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = statusBg
                ) {
                    Text(
                        text = statusLabel,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusText,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = badgeContainer.copy(alpha = 0.75f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = badgeText,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = formattedDate,
                            fontSize = 10.5.sp,
                            color = badgeText,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = resolvedProductName,
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
                lineHeight = 19.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = badgeContainer,
                    modifier = Modifier.wrapContentWidth()
                ) {
                    Text(
                        text = "KOD: ${kayit.getDisplayCode()}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeText,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (resolvedCategory.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = badgeContainer.copy(alpha = 0.75f),
                        modifier = Modifier.wrapContentWidth()
                    ) {
                        Text(
                            text = resolvedCategory,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentTint,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = rafContainer,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(28.dp)
                        .wrapContentWidth()
                        .clip(RoundedCornerShape(7.dp))
                        .clickable { onEditCount() }
                        .testTag("yapildi_raf_badge_${kayit.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp)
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

            if (kayit.notlar.isNotBlank()) {
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = "Not: ${kayit.notlar}",
                    fontSize = 11.5.sp,
                    color = badgeText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                thickness = 0.8.dp
            )
            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(
                        onClick = onUndo,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = accentTint,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Tekrar Sayıma Al",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentTint,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    TextButton(
                        onClick = onViewDetail,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = badgeText,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Detay",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeText,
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
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(badgeContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Sil",
                            tint = ExpiredRed,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            }
        }
    }
}
