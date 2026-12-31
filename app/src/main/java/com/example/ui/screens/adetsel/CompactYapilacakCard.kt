package com.example.ui.screens.adetsel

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.TurquoiseContainer
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.TurquoisePrimary

/**
 * COMPACT YAPILACAK CARD
 * Temiz, kesintisiz (clipping olmayan), 48dp dokunma hedefli ve karanlık mod uyumlu sayım kartı.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompactYapilacakCard(
    kayit: AdetselKayit,
    allProducts: List<Product> = emptyList(),
    onEditCount: () -> Unit,
    onQuickDelta: ((Int) -> Unit)? = null,
    onCompleteClick: () -> Unit,
    onDelete: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val resolvedProductName = remember(kayit, allProducts) {
        resolveAdetselDisplayName(kayit, allProducts)
    }
    val resolvedCategory = remember(kayit, allProducts) {
        resolveAdetselCategory(kayit, allProducts)
    }
    val formattedTimestamp = remember(kayit.eklenmeTarihi, kayit.islemTarihi) {
        formatAdetselTimestamp(kayit)
    }

    val accentTint = if (isDark) TurquoiseLight else TurquoiseDark
    val metaColor = MaterialTheme.colorScheme.onSurfaceVariant
    val subtleBg = if (isDark) MaterialTheme.colorScheme.surfaceVariant else Slate100
    val categoryBg = if (isDark) TurquoiseContainer.copy(alpha = 0.5f) else TurquoiseLight.copy(alpha = 0.55f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onEditCount() }
            .testTag("yapilacak_card_${kayit.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isDark) 0.dp else 1.dp,
            pressedElevation = 2.dp
        ),
        border = BorderStroke(
            1.dp,
            if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.55f) else Slate200
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // ÜST BÖLÜM: Başlık + Tek Satır Bilgi + Kaldır Butonu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 2.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 4.dp, end = 4.dp)
                ) {
                    Text(
                        text = resolvedProductName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        lineHeight = 18.5.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (resolvedCategory.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = categoryBg,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            ) {
                                Text(
                                    text = resolvedCategory,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentTint,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = kayit.getDisplayCode(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = metaColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )

                        if (formattedTimestamp != "-" && formattedTimestamp.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.align(Alignment.CenterVertically)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = metaColor.copy(alpha = 0.85f),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = formattedTimestamp,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = metaColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    if (kayit.notlar.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Not: ${kayit.notlar}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = metaColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("yapilacak_delete_button_${kayit.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(subtleBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Kaldır",
                            tint = metaColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 14.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                thickness = 0.7.dp
            )

            // ALT AKSİYON ÇUBUĞU: Kesintisiz 48dp yüksekliğinde Stepper + Yapıldı Butonu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Birleşik Adet Stepper Kapsülü
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = subtleBg,
                    border = BorderStroke(
                        1.dp,
                        if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.4f) else Slate200
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onQuickDelta != null) {
                            val canDecrement = kayit.sayilanAdet > 0
                            IconButton(
                                onClick = { onQuickDelta(-1) },
                                enabled = canDecrement,
                                modifier = Modifier.testTag("yapilacak_minus_button_${kayit.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "Adedi Azalt",
                                    tint = if (canDecrement) MaterialTheme.colorScheme.onSurface else metaColor.copy(alpha = 0.35f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .widthIn(min = 56.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onEditCount() }
                                .padding(horizontal = 6.dp)
                                .testTag("yapilacak_raf_badge_${kayit.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "${kayit.sayilanAdet}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    color = accentTint,
                                    maxLines = 1
                                )
                                Text(
                                    text = "raf",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = metaColor,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Adedi Düzenle",
                                    tint = accentTint.copy(alpha = 0.8f),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }

                        if (onQuickDelta != null) {
                            IconButton(
                                onClick = { onQuickDelta(1) },
                                modifier = Modifier.testTag("yapilacak_plus_button_${kayit.id}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(TurquoisePrimary.copy(alpha = if (isDark) 0.25f else 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Adedi Artır",
                                        tint = accentTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Tek Dokunuşla Sayıldı / Yapıldı Tamamlama Butonu
                Button(
                    onClick = onCompleteClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TurquoiseDark,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("yapilacak_complete_button_${kayit.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Yapıldı",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
