package com.example.ui.screens.adetsel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdetselKayit
import com.example.data.Product
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.TurquoisePrimary

/**
 * COMPACT YAPILACAK CARD
 * Sade, modern ve dengeli hizalanmış sayım kartı:
 * Sol: 38.dp ürün ikonu kutusu
 * Orta: Ürün adı + yan yana 26.dp KOD ve tıklanabilir Raf rozetleri
 * Sağ: Kompakt Yapıldı butonu ve 32.dp X silme butonu
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompactYapilacakCard(
    kayit: AdetselKayit,
    allProducts: List<Product> = emptyList(),
    onEditCount: () -> Unit,
    onCompleteClick: () -> Unit,
    onDelete: () -> Unit
) {
    val resolvedProductName = remember(kayit, allProducts) {
        resolveAdetselDisplayName(kayit, allProducts)
    }
    val formattedTimestamp = remember(kayit.eklenmeTarihi, kayit.islemTarihi) {
        formatAdetselTimestamp(kayit)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onEditCount() }
            .testTag("yapilacak_card_${kayit.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp, pressedElevation = 3.dp),
        border = BorderStroke(0.8.dp, Slate200)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Sol: 38.dp, 10.dp yuvarlatılmış hafif dolgulu ikon kutusu
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(TurquoiseLight.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Inventory2,
                    contentDescription = null,
                    tint = TurquoiseDark,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Orta: Ürün Adı & Kod / Raf Rozet Kutuları
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.Center
            ) {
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
                            .testTag("yapilacak_raf_badge_${kayit.id}")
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

                    if (formattedTimestamp != "-") {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = Slate100.copy(alpha = 0.7f),
                            modifier = Modifier
                                .height(26.dp)
                                .wrapContentWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = Slate500,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = formattedTimestamp,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Slate600,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Sağ: Kompakt Yapıldı Butonu & 32.dp Kaldır X Butonu
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = TurquoiseDark,
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onCompleteClick() }
                        .testTag("yapilacak_complete_button_${kayit.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Yapıldı",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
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
                        .testTag("yapilacak_delete_button_${kayit.id}")
                ) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Kaldır",
                            tint = Slate600,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}
