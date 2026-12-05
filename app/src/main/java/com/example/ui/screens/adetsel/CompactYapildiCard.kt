package com.example.ui.screens.adetsel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.theme.WarningBlueBorder
import com.example.ui.theme.WarningBlueContainer
import com.example.ui.theme.WarningBlueDark

/**
 * COMPACT YAPILDI CARD
 * Temiz yüzey rengi, yumuşak 14.dp köşeler, 26.dp KOD ve düzenlenebilir Raf rozetleri.
 * Karta veya Raf rozetine tıklandığında sayılan adet düzenleme penceresini açar.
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
    val statusBg: Color
    val statusText: Color
    val statusBorder: Color
    val statusLabel: String

    val absFark = kotlin.math.abs(kayit.farkAdet)
    when (kayit.sayimSonucu) {
        "EKSIK" -> {
            statusBg = ExpiredRedContainer
            statusText = ExpiredRedDark
            statusBorder = ExpiredRedBorder
            val miktar = if (absFark == 0) 1 else absFark
            statusLabel = "$miktar Adet Eksik"
        }
        "FAZLA" -> {
            statusBg = WarningBlueContainer
            statusText = WarningBlueDark
            statusBorder = WarningBlueBorder
            val miktar = if (absFark == 0) 1 else absFark
            statusLabel = "$miktar Adet Fazla"
        }
        else -> {
            statusBg = NormalGreenContainer
            statusText = NormalGreenDark
            statusBorder = NormalGreenBorder
            statusLabel = "TAM"
        }
    }

    Card(
        onClick = onEditCount,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("yapildi_card_${kayit.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        border = BorderStroke(0.8.dp, statusBorder.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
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

                val formattedDate = remember(kayit.eklenmeTarihi, kayit.islemTarihi) {
                    formatAdetselTimestamp(kayit)
                }

                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = Slate100.copy(alpha = 0.75f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = Slate500,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = formattedDate,
                            fontSize = 10.5.sp,
                            color = Slate600,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val resolvedProductName = remember(kayit, allProducts) {
                resolveAdetselDisplayName(kayit, allProducts)
            }

            Text(
                text = resolvedProductName,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                color = Slate900,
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
                    color = Slate100,
                    modifier = Modifier
                        .height(26.dp)
                        .wrapContentWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Text(
                            text = "KOD: ${kayit.getDisplayCode()}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate700,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = TurquoiseLight.copy(alpha = 0.18f),
                    modifier = Modifier
                        .height(26.dp)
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
                            color = TurquoiseDark,
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Adedi Düzenle",
                            tint = TurquoisePrimary,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }

                if (kayit.notlar.isNotBlank()) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier.height(26.dp)
                    ) {
                        Text(
                            text = "Not: ${kayit.notlar}",
                            fontSize = 11.sp,
                            color = Slate700,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = Slate200.copy(alpha = 0.7f), thickness = 0.8.dp)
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
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = TurquoiseDark,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Tekrar Sayıma Al",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TurquoiseDark,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    TextButton(
                        onClick = onViewDetail,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = Slate600,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Detay",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate600,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Slate100,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("yapildi_delete_button_${kayit.id}")
                ) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.fillMaxSize()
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
