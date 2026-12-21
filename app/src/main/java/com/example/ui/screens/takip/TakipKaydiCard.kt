package com.example.ui.screens.takip

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DepoIadeKaydi
import com.example.data.DepoIadeManager
import com.example.data.IadeDurumu
import com.example.data.IadeOncelik
import com.example.ui.theme.ExpiredRed
import com.example.ui.theme.ExpiredRedContainer
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoiseLight

@Composable
fun TakipKaydiCard(
    record: DepoIadeKaydi,
    isArchived: Boolean = false,
    onArchiveToggle: () -> Unit = {},
    onStatusChange: (IadeDurumu) -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onShareClick: () -> Unit,
    onImageClick: (String) -> Unit = {},
    onClick: () -> Unit = {}
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val statusColor = when (record.durum) {
        IadeDurumu.DEVAM_EDIYOR -> Color(0xFFD97706)
        IadeDurumu.ONAYLANDI -> Color(0xFF16A34A)
        IadeDurumu.REDDEDILDI -> ExpiredRed
    }

    val statusBg = when (record.durum) {
        IadeDurumu.DEVAM_EDIYOR -> if (isDark) Color(0xFFD97706).copy(alpha = 0.2f) else Color(0xFFFEF3C7)
        IadeDurumu.ONAYLANDI -> if (isDark) Color(0xFF16A34A).copy(alpha = 0.2f) else Color(0xFFDCFCE7)
        IadeDurumu.REDDEDILDI -> if (isDark) ExpiredRed.copy(alpha = 0.2f) else ExpiredRedContainer
    }

    val prioColor = when (record.oncelik) {
        IadeOncelik.KRITIK -> ExpiredRed
        IadeOncelik.ONEMLI -> Color(0xFFEA580C)
        IadeOncelik.NORMAL -> Slate500
    }

    val borderColor = if (isDark) {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    } else if (record.isKritik) {
        ExpiredRed.copy(alpha = 0.35f)
    } else {
        Slate200
    }
    val dividerColor = if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.35f) else Slate100
    val subtleIconBg = if (isDark) MaterialTheme.colorScheme.surfaceVariant else Slate100
    val subtleIconTint = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Slate700
    val primaryText = if (isDark) MaterialTheme.colorScheme.onSurface else Slate900
    val secondaryText = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Slate500
    val codeTint = if (isDark) TurquoiseLight else TurquoiseDark

    val cardShape = RoundedCornerShape(14.dp)
    Card(
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 0.5.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true)
            ) { onClick() }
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
                    .background(statusColor)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, end = 10.dp, top = 11.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Üst Satır: Ürün Adı, Kodu ve Tarih / Sağda Rozetler
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = record.urunAdi,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = primaryText,
                                fontSize = 14.5.sp,
                                lineHeight = 19.sp
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!record.urunKodu.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Tag,
                                        contentDescription = null,
                                        tint = codeTint,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = record.urunKodu,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = codeTint,
                                        maxLines = 1
                                    )
                                }
                                Text("•", color = Slate400, fontSize = 10.sp)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = null,
                                    tint = secondaryText,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = record.iadeTarihi,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = secondaryText,
                                        fontSize = 11.5.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        }

                        if (record.durum == IadeDurumu.ONAYLANDI) {
                            val approvedTime = record.approvedAt ?: record.guncellemeTarihiMillis
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF16A34A),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Onay: ${DepoIadeManager.formatMillisToDate(approvedTime)}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = Color(0xFF16A34A),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            color = statusBg,
                            shape = RoundedCornerShape(7.dp),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.28f))
                        ) {
                            Text(
                                text = record.durum.displayName,
                                color = statusColor,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                            )
                        }

                        if (record.oncelik != IadeOncelik.NORMAL) {
                            Surface(
                                color = if (isDark) {
                                    prioColor.copy(alpha = 0.2f)
                                } else if (record.isKritik) {
                                    ExpiredRedContainer
                                } else {
                                    Color(0xFFFFF7ED)
                                },
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = record.oncelik.displayName,
                                    color = prioColor,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = dividerColor, thickness = 1.dp)

                // 2. Alt Kısım: Durum butonları ile Arşiv/Paylaş/Düzenle/Sil ikonları (48dp touch target)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (record.durum == IadeDurumu.DEVAM_EDIYOR) {
                        FilledTonalButton(
                            onClick = { onStatusChange(IadeDurumu.ONAYLANDI) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (isDark) Color(0xFF16A34A).copy(alpha = 0.22f) else Color(0xFFDCFCE7),
                                contentColor = Color(0xFF16A34A)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(34.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Onayla", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        FilledTonalButton(
                            onClick = { onStatusChange(IadeDurumu.REDDEDILDI) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (isDark) ExpiredRed.copy(alpha = 0.22f) else ExpiredRedContainer,
                                contentColor = ExpiredRed
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(34.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Reddet", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onStatusChange(IadeDurumu.DEVAM_EDIYOR) },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, borderColor),
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(34.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Yeniden Aç", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    IconButton(onClick = onArchiveToggle) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isArchived) {
                                        if (isDark) Color(0xFFD97706).copy(alpha = 0.22f) else Color(0xFFFEF3C7)
                                    } else {
                                        subtleIconBg
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                                contentDescription = if (isArchived) "Arşivden Çıkar" else "Arşivle",
                                tint = if (isArchived) Color(0xFFD97706) else subtleIconTint,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    IconButton(onClick = onShareClick) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isDark) Color(0xFF2E7D32).copy(alpha = 0.22f) else Color(0xFFE8F5E9)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "WhatsApp Paylaş",
                                tint = if (isDark) Color(0xFF86EFAC) else Color(0xFF2E7D32),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    IconButton(onClick = onEditClick) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(subtleIconBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Düzenle",
                                tint = subtleIconTint,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    IconButton(onClick = onDeleteClick) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isDark) ExpiredRed.copy(alpha = 0.22f) else ExpiredRedContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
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
