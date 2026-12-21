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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.ui.theme.Slate200
import com.example.ui.theme.TurquoiseContainer
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.TurquoisePrimary

/**
 * COMPACT YAPILACAK CARD
 * Karanlık mod uyumlu, 48dp dokunma hedefli, satır içi (- / Raf: X / +) hızlı adet artır/azalt
 * ve tek dokunuşla "Sayıldı" tamamlama destekli sayım kartı.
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

    val badgeContainer = MaterialTheme.colorScheme.surfaceVariant
    val badgeText = MaterialTheme.colorScheme.onSurfaceVariant
    val accentTint = if (isDark) TurquoiseLight else TurquoiseDark
    val rafContainer = if (isDark) TurquoiseContainer.copy(alpha = 0.45f) else TurquoiseLight.copy(alpha = 0.25f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onEditCount() }
            .testTag("yapilacak_card_${kayit.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 0.5.dp, pressedElevation = 2.dp),
        border = BorderStroke(
            1.dp,
            if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.55f) else Slate200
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
                    .background(TurquoiseDark)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
            // ÜST SATIR: İkon + Ürün Bilgileri + Kaldır Butonu (48dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(TurquoisePrimary.copy(alpha = if (isDark) 0.22f else 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Inventory2,
                        contentDescription = null,
                        tint = accentTint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp, end = 4.dp)
                ) {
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
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }

                        if (resolvedCategory.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = rafContainer,
                                modifier = Modifier.wrapContentWidth()
                            ) {
                                Text(
                                    text = resolvedCategory,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentTint,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (formattedTimestamp != "-") {
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = badgeContainer.copy(alpha = 0.7f),
                                modifier = Modifier.wrapContentWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = badgeText,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = formattedTimestamp,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = badgeText,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    if (kayit.notlar.isNotBlank()) {
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = "Not: ${kayit.notlar}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = badgeText,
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
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(badgeContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Kaldır",
                            tint = badgeText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                thickness = 0.8.dp
            )
            Spacer(modifier = Modifier.height(6.dp))

            // ALT SATIR: Satır İçi Hızlı Raf Stepper (- / Raf: X / +) + Yapıldı Butonu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (onQuickDelta != null) {
                        val canDecrement = kayit.sayilanAdet > 0
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (canDecrement) badgeContainer else badgeContainer.copy(alpha = 0.45f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .clickable(enabled = canDecrement) { onQuickDelta(-1) }
                                .testTag("yapilacak_minus_button_${kayit.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "Adedi Azalt",
                                    tint = if (canDecrement) MaterialTheme.colorScheme.onSurface else badgeText.copy(alpha = 0.4f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = rafContainer,
                        border = BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { onEditCount() }
                            .testTag("yapilacak_raf_badge_${kayit.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Text(
                                text = "Raf: ${kayit.sayilanAdet}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = accentTint,
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Adedi Düzenle",
                                tint = accentTint,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    if (onQuickDelta != null) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = TurquoisePrimary.copy(alpha = if (isDark) 0.28f else 0.16f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { onQuickDelta(1) }
                                .testTag("yapilacak_plus_button_${kayit.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Adedi Artır",
                                    tint = accentTint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = TurquoiseDark,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onCompleteClick() }
                        .testTag("yapilacak_complete_button_${kayit.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Yapıldı",
                            fontSize = 12.sp,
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
    }
}
