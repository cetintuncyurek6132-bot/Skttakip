package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.InventoryAuditEntity
import com.example.ui.components.AutoSizeMetricText
import com.example.ui.theme.CriticalOrangeBorder
import com.example.ui.theme.CriticalOrangeContainer
import com.example.ui.theme.CriticalOrangeDark
import com.example.ui.theme.ExpiredRedBorder
import com.example.ui.theme.ExpiredRedContainer
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.NormalGreenBorder
import com.example.ui.theme.NormalGreenContainer
import com.example.ui.theme.NormalGreenDark
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate50
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.viewmodel.CONTINUOUS_AUDIT_CATEGORIES
import com.example.ui.viewmodel.CombinedInventorySummary
import com.example.ui.viewmodel.filterAuditsForContinuousPeriod
import com.example.ui.viewmodel.formatContinuousPeriodKeyLabel
import com.example.ui.viewmodel.isContinuousAuditCategory
import com.example.ui.viewmodel.normalizeContinuousPeriodKey
import com.example.ui.viewmodel.normalizeInventoryCategoryKey
import com.example.ui.viewmodel.parseTurkishDecimalInput
import com.example.ui.viewmodel.resolveContinuousRecordDateMillis
import java.text.DecimalFormat
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class AuditCategorySpec(
    val key: String,
    val title: String,
    val icon: ImageVector,
    val pastelBg: Color,
    val iconTint: Color
)

data class QuadrupleStatus(
    val label: String,
    val textColor: Color,
    val bgColor: Color,
    val borderColor: Color
)

fun formatAuditCategoryLabel(rawCategory: String): String {
    return when (normalizeInventoryCategoryKey(rawCategory)) {
        "ET_TAVUK" -> "ET-TAVUK"
        "EKMEK" -> "EKMEK"
        "MEYVE_SEBZE" -> "MEYVE-SEBZE"
        "DONUK_MEYVE_SEBZE" -> "DONUK MEYVE-SEBZE"
        else -> rawCategory.trim()
    }
}

fun calculateDaysSinceAudit(auditDateMillis: Long, todayMidnight: Long): Long {
    val auditCal = Calendar.getInstance().apply {
        timeInMillis = auditDateMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val diffMillis = maxOf(0L, todayMidnight - auditCal.timeInMillis)
    return TimeUnit.MILLISECONDS.toDays(diffMillis)
}

@Composable
fun CombinedStoreInventoryCard(
    summary: CombinedInventorySummary,
    combinedTargetRatio: Double = 2.0,
    continuousTargetRatio: Double = 5.0,
    onEditCombinedTargetClick: () -> Unit = {},
    moneyFormatter: DecimalFormat,
    ratioFormatter: DecimalFormat,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        label = "combined_card_chevron_rotation"
    )

    val hasCombinedRatio = summary.hasData && summary.combinedRatio != null
    val hasTotalZeroRevWithFire = summary.hasData && summary.totalHasZeroRevWithFire
    val hasCombinedStatus = hasCombinedRatio || hasTotalZeroRevWithFire
    val isCombinedOverTarget = hasTotalZeroRevWithFire ||
        (hasCombinedRatio && (summary.combinedRatio ?: 0.0) > combinedTargetRatio)
    val isContinuousOverTarget = summary.continuousHasZeroRevWithFire ||
        (summary.continuousRatio != null && summary.continuousRatio > continuousTargetRatio)
    val isSystemRisky = isCombinedOverTarget

    val cardBg = Color.White
    val cardBorder = Slate200

    val totalAccentColor = when {
        !hasCombinedStatus -> TurquoiseDark
        isCombinedOverTarget -> ExpiredRedDark
        else -> NormalGreenDark
    }
    val totalBoxBorder = when {
        !hasCombinedStatus -> TurquoisePrimary.copy(alpha = 0.35f)
        isCombinedOverTarget -> ExpiredRedBorder.copy(alpha = 0.7f)
        else -> NormalGreenBorder.copy(alpha = 0.7f)
    }

    val statusChipText = when {
        !hasCombinedStatus -> "Veri Bekleniyor"
        isSystemRisky -> "Durum: Riskli"
        else -> "Durum: İyi"
    }
    val statusChipBg = when {
        !hasCombinedStatus -> TurquoisePrimary.copy(alpha = 0.12f)
        isSystemRisky -> ExpiredRedContainer
        else -> NormalGreenContainer
    }
    val statusChipBorder = when {
        !hasCombinedStatus -> TurquoisePrimary.copy(alpha = 0.3f)
        isSystemRisky -> ExpiredRedBorder
        else -> NormalGreenBorder
    }
    val statusChipTextColor = when {
        !hasCombinedStatus -> TurquoiseDark
        isSystemRisky -> ExpiredRedDark
        else -> NormalGreenDark
    }

    val formattedTotalRatio = when {
        summary.combinedRatio != null -> "%${ratioFormatter.format(summary.combinedRatio)}"
        hasTotalZeroRevWithFire -> "Ciro Yok"
        else -> "%-"
    }

    Surface(
        onClick = { isExpanded = !isExpanded },
        modifier = modifier
            .fillMaxWidth()
            .testTag("combined_store_inventory_card"),
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Kurumsal üst vurgu şeridi
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .background(totalAccentColor)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                // Başlık + Sağ Üst Durum Rozeti + Aşağı/Yukarı Ok (Chevron)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = totalAccentColor.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, totalAccentColor.copy(alpha = 0.22f)),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Assessment,
                                    contentDescription = null,
                                    tint = totalAccentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Birleşik Envanter",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Slate900,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("combined_store_title")
                            )
                            Text(
                                text = "Hedef: %${ratioFormatter.format(combinedTargetRatio)} • Parçalı & Sürekli",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Slate700.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = statusChipBg,
                            border = BorderStroke(0.8.dp, statusChipBorder),
                            modifier = Modifier.testTag("combined_store_status_badge")
                        ) {
                            Text(
                                text = statusChipText,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = statusChipTextColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = if (isExpanded) "Daralt" else "Genişlet",
                            tint = Slate700,
                            modifier = Modifier
                                .size(22.dp)
                                .rotate(chevronRotation)
                        )
                    }
                }

                // Kapalı Durum Özeti: Genel Mağaza Oranı + Kısa P/S Göstergeleri
                AnimatedVisibility(
                    visible = !isExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Slate100,
                                border = BorderStroke(0.8.dp, Slate200)
                            ) {
                                Text(
                                    text = "P: ${if (summary.periodicRatio != null) "%${ratioFormatter.format(summary.periodicRatio)}" else "%-"}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Slate700,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Slate100,
                                border = BorderStroke(0.8.dp, Slate200)
                            ) {
                                Text(
                                    text = "S: ${if (summary.continuousRatio != null) "%${ratioFormatter.format(summary.continuousRatio)}" else "%-"}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isContinuousOverTarget) ExpiredRedDark else Slate700,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "Toplam",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Slate700.copy(alpha = 0.72f),
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                            AutoSizeMetricText(
                                text = formattedTotalRatio,
                                maxFontSize = 22.sp,
                                minFontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                color = if (hasCombinedRatio || hasTotalZeroRevWithFire) totalAccentColor else Slate900
                            )
                        }
                    }
                }

                // Açılır İçerik: T, P, S Detay Kutuları + Hedefler + Toplam Ciro/Fire
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 3 Sütun: T (Toplam), P (Parçalı), S (Sürekli)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // T (Toplam)
                            Surface(
                                modifier = Modifier
                                    .weight(1.24f)
                                    .fillMaxHeight()
                                    .testTag("combined_metric_total"),
                                shape = RoundedCornerShape(12.dp),
                                color = totalAccentColor.copy(alpha = 0.05f),
                                border = BorderStroke(1.1.dp, totalBoxBorder)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        MetricLetterBadge(
                                            letter = "T",
                                            bgColor = totalAccentColor,
                                            textColor = Color.White
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Toplam",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Slate800,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(7.dp))

                                    AutoSizeMetricText(
                                        text = formattedTotalRatio,
                                        maxFontSize = 21.sp,
                                        minFontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (hasCombinedRatio || hasTotalZeroRevWithFire) totalAccentColor else Slate900,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Surface(
                                        onClick = onEditCombinedTargetClick,
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color.White,
                                        border = BorderStroke(0.9.dp, Slate200),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("edit_combined_target_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = "Hedef: %${ratioFormatter.format(combinedTargetRatio)}",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Slate800,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Genel Hedefi Düzenle",
                                                tint = TurquoiseDark,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // P (Parçalı)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("combined_metric_periodic"),
                                shape = RoundedCornerShape(12.dp),
                                color = Slate50,
                                border = BorderStroke(1.dp, Slate200)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        MetricLetterBadge(
                                            letter = "P",
                                            bgColor = TurquoisePrimary.copy(alpha = 0.16f),
                                            textColor = TurquoiseDark
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Parçalı",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Slate700,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(7.dp))
                                    AutoSizeMetricText(
                                        text = if (summary.periodicRatio != null) {
                                            "%${ratioFormatter.format(summary.periodicRatio)}"
                                        } else {
                                            "%-"
                                        },
                                        maxFontSize = 20.sp,
                                        minFontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Slate900,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            // S (Sürekli)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("combined_metric_continuous"),
                                shape = RoundedCornerShape(12.dp),
                                color = Slate50,
                                border = BorderStroke(1.dp, Slate200)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        MetricLetterBadge(
                                            letter = "S",
                                            bgColor = Color(0xFFDBEAFE),
                                            textColor = Color(0xFF1D4ED8)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Sürekli",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Slate700,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(7.dp))
                                    AutoSizeMetricText(
                                        text = if (summary.continuousRatio != null) {
                                            "%${ratioFormatter.format(summary.continuousRatio)}"
                                        } else if (summary.continuousHasZeroRevWithFire) {
                                            "Ciro Yok"
                                        } else {
                                            "%-"
                                        },
                                        maxFontSize = 20.sp,
                                        minFontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isContinuousOverTarget) ExpiredRedDark else Slate900,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        // Akıllı Yönlendirme Uyarı Kutusu (Genel Hedef Aşıldığında)
                        if (isCombinedOverTarget) {
                            val worst = summary.worstDeviationCategory
                            val guidanceText = if (worst != null) {
                                "Mağaza hedefi aşıldı. En büyük sapma ${worst.displayName} reyonunda; öncelikle bu reyonu kontrol edin."
                            } else {
                                "Mağaza hedefi aşıldı. Fire oranını düşürmek için reyonları kontrol edin."
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("combined_store_smart_guidance_banner"),
                                shape = RoundedCornerShape(10.dp),
                                color = ExpiredRedContainer.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, ExpiredRedBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WarningAmber,
                                        contentDescription = null,
                                        tint = ExpiredRedDark,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = guidanceText,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ExpiredRedDark,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Kurumsal 2 Sütunlu Toplam Ciro / Toplam Fire Özeti
                        HorizontalDivider(thickness = 0.8.dp, color = Slate200)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Toplam Ciro",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Slate700.copy(alpha = 0.72f)
                                )
                                AutoSizeMetricText(
                                    text = "${moneyFormatter.format(summary.totalRevenue)} ₺",
                                    maxFontSize = 13.5.sp,
                                    minFontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Slate900,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .padding(vertical = 2.dp)
                                    .background(Slate200)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Toplam Fire",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Slate700.copy(alpha = 0.72f)
                                )
                                AutoSizeMetricText(
                                    text = "${moneyFormatter.format(summary.totalFireCost)} ₺",
                                    maxFontSize = 13.5.sp,
                                    minFontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (summary.totalFireCost > 0.0) ExpiredRedDark else Slate900,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricLetterBadge(
    letter: String,
    bgColor: Color,
    textColor: Color
) {
    Surface(
        shape = CircleShape,
        color = bgColor,
        modifier = Modifier.size(20.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = letter,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Black,
                color = textColor
            )
        }
    }
}

@Composable
fun InventoryTrackingTabRow(
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabTitles = remember { listOf("Parçalı Envanter", "Sürekli Envanter") }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("inventory_tracking_tab_row"),
        shape = RoundedCornerShape(14.dp),
        color = Slate100,
        border = BorderStroke(1.dp, Slate200)
    ) {
        TabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = Color.Transparent,
            contentColor = TurquoiseDark,
            divider = {},
            indicator = {},
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            tabTitles.forEachIndexed { index, title ->
                val isSelected = selectedTabIndex == index
                val animatedBgColor by animateColorAsState(
                    targetValue = if (isSelected) Color.White else Color.Transparent,
                    animationSpec = tween(durationMillis = 220),
                    label = "tab_bg_$index"
                )
                val animatedTextColor by animateColorAsState(
                    targetValue = if (isSelected) Slate900 else Slate700.copy(alpha = 0.78f),
                    animationSpec = tween(durationMillis = 220),
                    label = "tab_text_$index"
                )
                Tab(
                    selected = isSelected,
                    onClick = { onTabSelected(index) },
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(animatedBgColor)
                        .testTag("inventory_tracking_tab_$index")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(TurquoiseDark)
                            )
                        }
                        Text(
                            text = title,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = animatedTextColor,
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
fun PeriodicCategoryCardsRow(
    categories: List<AuditCategorySpec>,
    audits: List<InventoryAuditEntity>,
    todayMidnight: Long,
    moneyFormatter: DecimalFormat,
    ratioFormatter: DecimalFormat,
    onCategoryClick: (AuditCategorySpec) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        categories.forEach { spec ->
            val sortedCategoryAudits = remember(audits, spec.key) {
                audits.filter {
                    normalizeInventoryCategoryKey(it.category) == normalizeInventoryCategoryKey(spec.key)
                }.sortedWith(
                    compareByDescending<InventoryAuditEntity> { it.updatedAt }
                        .thenByDescending { it.auditDateMillis }
                        .thenByDescending { it.createdAt }
                        .thenByDescending { it.id }
                )
            }
            val latestAudit = sortedCategoryAudits.getOrNull(0)
            val previousAudit = sortedCategoryAudits.getOrNull(1)

            val daysElapsed = remember(latestAudit, todayMidnight) {
                if (latestAudit == null || latestAudit.auditDateMillis <= 0L) {
                    null
                } else {
                    calculateDaysSinceAudit(latestAudit.auditDateMillis, todayMidnight)
                }
            }
            val remainingDays = remember(daysElapsed) {
                if (daysElapsed == null) null else 90L - daysElapsed
            }

            val currentRatioVal = remember(latestAudit) {
                if (latestAudit != null && latestAudit.revenue > 0.0) {
                    (latestAudit.fireCost / latestAudit.revenue) * 100.0
                } else null
            }
            val prevRatioVal = remember(previousAudit) {
                if (previousAudit != null && previousAudit.revenue > 0.0) {
                    (previousAudit.fireCost / previousAudit.revenue) * 100.0
                } else null
            }

            val ratioPercentText = remember(latestAudit, currentRatioVal) {
                when {
                    latestAudit == null -> "%-"
                    currentRatioVal != null -> "%${ratioFormatter.format(currentRatioVal)}"
                    latestAudit.fireCost > 0.0 -> "Ciro Yok"
                    else -> "%0"
                }
            }
            val elapsedText = if (daysElapsed == null) "Geçen: -" else "Geçen: $daysElapsed Gün"

            val (remainingLabel, statusColor, statusBgColor, statusBorderColor) = when {
                remainingDays == null -> QuadrupleStatus(
                    "Kayıt Yok",
                    ExpiredRedDark,
                    ExpiredRedContainer,
                    ExpiredRedBorder
                )
                remainingDays < 0L -> QuadrupleStatus(
                    "${abs(remainingDays)} Gün Gecikti",
                    ExpiredRedDark,
                    ExpiredRedContainer,
                    ExpiredRedBorder
                )
                remainingDays in 0L..30L -> QuadrupleStatus(
                    "Kalan: $remainingDays Gün",
                    CriticalOrangeDark,
                    CriticalOrangeContainer,
                    CriticalOrangeBorder
                )
                else -> QuadrupleStatus(
                    "Kalan: $remainingDays Gün",
                    NormalGreenDark,
                    NormalGreenContainer,
                    NormalGreenBorder
                )
            }

            val effectivePeriodicTarget = if ((latestAudit?.targetRatio ?: 0.0) > 0.0) {
                latestAudit!!.targetRatio
            } else {
                1.0
            }
            val formattedPeriodicTarget = remember(effectivePeriodicTarget, ratioFormatter) {
                DecimalFormat("0.00", ratioFormatter.decimalFormatSymbols).format(effectivePeriodicTarget)
            }
            val isPeriodicRatioOverTarget = latestAudit != null && (
                (latestAudit.revenue > 0.0 && (currentRatioVal ?: 0.0) > effectivePeriodicTarget) ||
                    (latestAudit.revenue <= 0.0 && latestAudit.fireCost > 0.0)
                )
            val periodicRatioTextColor = when {
                latestAudit == null -> Slate500
                isPeriodicRatioOverTarget -> ExpiredRedDark
                else -> NormalGreenDark
            }
            val currentCiroText = if (latestAudit != null) {
                "${moneyFormatter.format(latestAudit.revenue)} ₺"
            } else {
                "- ₺"
            }
            val currentFireText = if (latestAudit != null) {
                "${moneyFormatter.format(latestAudit.fireCost)} ₺"
            } else {
                "- ₺"
            }

            Card(
                onClick = { onCategoryClick(spec) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("inventory_card_${spec.key}"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Slate200),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Kategori üst vurgu çizgisi
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(spec.iconTint)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 7.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = spec.pastelBg,
                            border = BorderStroke(0.8.dp, spec.iconTint.copy(alpha = 0.22f)),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = spec.icon,
                                    contentDescription = spec.title,
                                    tint = spec.iconTint,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }

                        Text(
                            text = spec.title,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Slate900,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AutoSizeMetricText(
                                text = ratioPercentText,
                                maxFontSize = 18.sp,
                                minFontSize = 11.5.sp,
                                fontWeight = FontWeight.Black,
                                color = periodicRatioTextColor,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (currentRatioVal != null && prevRatioVal != null) {
                                val diff = currentRatioVal - prevRatioVal
                                if (abs(diff) > 0.0001) {
                                    val isDown = diff < 0.0
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = if (isDown) "↓" else "↑",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (isDown) NormalGreenDark else ExpiredRedDark,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Slate100,
                            border = BorderStroke(0.7.dp, Slate200)
                        ) {
                            AutoSizeMetricText(
                                text = "Hedef %$formattedPeriodicTarget",
                                maxFontSize = 9.sp,
                                minFontSize = 7.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate700,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }

                        HorizontalDivider(thickness = 0.7.dp, color = Slate100)

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Ciro",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                color = Slate700.copy(alpha = 0.7f),
                                maxLines = 1
                            )
                            AutoSizeMetricText(
                                text = currentCiroText,
                                maxFontSize = 10.5.sp,
                                minFontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Slate900,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Fire",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                color = Slate700.copy(alpha = 0.7f),
                                maxLines = 1
                            )
                            AutoSizeMetricText(
                                text = currentFireText,
                                maxFontSize = 10.5.sp,
                                minFontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if ((latestAudit?.fireCost ?: 0.0) > 0.0 && isPeriodicRatioOverTarget) {
                                    ExpiredRedDark
                                } else {
                                    Slate800
                                },
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        AutoSizeMetricText(
                            text = elapsedText,
                            maxFontSize = 9.5.sp,
                            minFontSize = 8.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate700.copy(alpha = 0.75f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = statusBgColor.copy(alpha = 0.65f),
                            border = BorderStroke(0.8.dp, statusBorderColor.copy(alpha = 0.85f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AutoSizeMetricText(
                                text = remainingLabel,
                                maxFontSize = 9.5.sp,
                                minFontSize = 7.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = statusColor,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 3.5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatContinuousPeriodBadgeLabel(rawPeriod: String?, hasAudit: Boolean): String {
    if (!hasAudit) return "Kayıt Yok"
    val trimmed = rawPeriod.orEmpty().substringBefore("•").trim()
    if (trimmed.isEmpty()) return "Dönem Yok"

    // ISO-hafta veya yıl-ay biçimleri dahil tüm dönem metinlerini normalize edip Türkçe ay adını çıkar
    val hasExplicitRecognizablePeriod = Regex("^(\\d{1,2})[./-](\\d{4})$").matches(trimmed) ||
        Regex("^(\\d{4})[./-](\\d{1,2})$").matches(trimmed) ||
        Regex("^(\\d{4})-W\\d{1,2}$", RegexOption.IGNORE_CASE).matches(trimmed)
    if (hasExplicitRecognizablePeriod) {
        val normKey = normalizeContinuousPeriodKey(trimmed, System.currentTimeMillis())
        val monthOnly = formatContinuousPeriodKeyLabel(normKey).substringBefore(" ")
        if (monthOnly.isNotBlank()) return monthOnly
    }

    val normKey = normalizeContinuousPeriodKey(trimmed, System.currentTimeMillis())
    val fullLabel = formatContinuousPeriodKeyLabel(normKey)
    val firstWord = trimmed.split(Regex("\\s+")).firstOrNull().orEmpty()
    val trLocale = java.util.Locale.forLanguageTag("tr-TR")
    val turkishMonths = listOf(
        "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
        "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"
    )
    val folded = firstWord.lowercase(trLocale)
        .replace('ı', 'i').replace('ş', 's').replace('ğ', 'g').replace('ü', 'u')
    val matchedMonth = turkishMonths.firstOrNull { month ->
        val mLower = month.lowercase(trLocale)
        mLower == firstWord.lowercase(trLocale) ||
            mLower.replace('ı', 'i').replace('ş', 's').replace('ğ', 'g').replace('ü', 'u') == folded
    }
    if (matchedMonth != null) return matchedMonth
    val fallbackMonth = fullLabel.substringBefore(" ")
    return if (trimmed.contains("W", ignoreCase = true) && fallbackMonth.isNotBlank()) {
        fallbackMonth
    } else {
        firstWord.lowercase(trLocale).replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(trLocale) else ch.toString()
        }
    }
}

@Composable
fun ContinuousCategoryCardsRow(
    categories: List<AuditCategorySpec>,
    audits: List<InventoryAuditEntity>,
    moneyFormatter: DecimalFormat,
    ratioFormatter: DecimalFormat,
    onCategoryClick: (AuditCategorySpec, InventoryAuditEntity?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        categories.forEach { spec ->
            val sortedCategoryAudits = remember(audits, spec.key) {
                audits.filter {
                    normalizeInventoryCategoryKey(it.category) == normalizeInventoryCategoryKey(spec.key)
                }.sortedWith(
                    compareByDescending<InventoryAuditEntity> { it.updatedAt }
                        .thenByDescending { it.auditDateMillis }
                        .thenByDescending { it.createdAt }
                        .thenByDescending { it.id }
                )
            }
            val latestAudit = sortedCategoryAudits.getOrNull(0)
            val previousAudit = remember(sortedCategoryAudits, latestAudit) {
                if (latestAudit == null) {
                    null
                } else {
                    val activeKey = normalizeContinuousPeriodKey(
                        rawPeriod = latestAudit.auditPeriod,
                        fallbackDateMillis = resolveContinuousRecordDateMillis(latestAudit)
                    )
                    val samePeriodChron = filterAuditsForContinuousPeriod(
                        audits = sortedCategoryAudits,
                        activePeriod = activeKey,
                        fallbackDateMillis = resolveContinuousRecordDateMillis(latestAudit)
                    )
                    if (samePeriodChron.size >= 2) samePeriodChron[samePeriodChron.lastIndex - 1] else null
                }
            }

            val currentRatioVal = remember(latestAudit) {
                if (latestAudit != null && latestAudit.revenue > 0.0) {
                    (latestAudit.fireCost / latestAudit.revenue) * 100.0
                } else null
            }
            val prevRatioVal = remember(previousAudit) {
                if (previousAudit != null && previousAudit.revenue > 0.0) {
                    (previousAudit.fireCost / previousAudit.revenue) * 100.0
                } else null
            }

            val ratioPercentText = remember(latestAudit, currentRatioVal) {
                when {
                    latestAudit == null -> "%-"
                    currentRatioVal != null -> "%${ratioFormatter.format(currentRatioVal)}"
                    latestAudit.fireCost > 0.0 -> "Ciro Yok"
                    else -> "%0"
                }
            }

            val revenueText = remember(latestAudit) {
                if (latestAudit != null) {
                    "${moneyFormatter.format(latestAudit.revenue.coerceAtLeast(0.0))} ₺"
                } else {
                    "-"
                }
            }
            val fireText = remember(latestAudit) {
                if (latestAudit != null) {
                    "${moneyFormatter.format(latestAudit.fireCost.coerceAtLeast(0.0))} ₺"
                } else {
                    "-"
                }
            }

            val effectiveTarget = if ((latestAudit?.targetRatio ?: 0.0) > 0.0) {
                latestAudit!!.targetRatio
            } else {
                1.0
            }
            val isOverTarget = latestAudit != null && (
                (latestAudit.revenue > 0.0 && (currentRatioVal ?: 0.0) > effectiveTarget) ||
                    (latestAudit.revenue <= 0.0 && latestAudit.fireCost > 0.0)
                )

            val periodBadgeLabel = remember(latestAudit) {
                formatContinuousPeriodBadgeLabel(
                    rawPeriod = latestAudit?.auditPeriod,
                    hasAudit = latestAudit != null
                )
            }

            val ratioColor = when {
                latestAudit == null -> Slate500
                isOverTarget -> ExpiredRedDark
                else -> NormalGreenDark
            }

            Card(
                onClick = { onCategoryClick(spec, latestAudit) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("continuous_inventory_card_${spec.key}"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Slate200),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Kategori üst vurgu çizgisi
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(spec.iconTint)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp, vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Üst: İkon + Kategori Başlığı
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = spec.pastelBg,
                                border = BorderStroke(0.7.dp, spec.iconTint.copy(alpha = 0.22f)),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = spec.icon,
                                        contentDescription = spec.title,
                                        tint = spec.iconTint,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            Text(
                                text = spec.title,
                                fontSize = 9.5.sp,
                                lineHeight = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Slate900,
                                minLines = 2,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(5.dp))

                        // Orta: Oran (%X)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AutoSizeMetricText(
                                text = ratioPercentText,
                                maxFontSize = 15.sp,
                                minFontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                color = ratioColor,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (currentRatioVal != null && prevRatioVal != null) {
                                val diff = currentRatioVal - prevRatioVal
                                if (abs(diff) > 0.0001) {
                                    val isDown = diff < 0.0
                                    Spacer(modifier = Modifier.width(1.dp))
                                    Text(
                                        text = if (isDown) "↓" else "↑",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (isDown) NormalGreenDark else ExpiredRedDark,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(5.dp))

                        // Alt Orta: Ciro ve Fire
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Ciro",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Medium,
                                color = Slate700.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                            AutoSizeMetricText(
                                text = revenueText,
                                maxFontSize = 9.5.sp,
                                minFontSize = 7.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Slate900,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = "Fire",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Medium,
                                color = Slate700.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                            AutoSizeMetricText(
                                text = fireText,
                                maxFontSize = 9.5.sp,
                                minFontSize = 7.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isOverTarget) ExpiredRedDark else Slate800,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // En Alt: Dönem Rozeti
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Slate100,
                            border = BorderStroke(0.7.dp, Slate200),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                AutoSizeMetricText(
                                    text = periodBadgeLabel,
                                    maxFontSize = 9.sp,
                                    minFontSize = 7.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Slate700,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContinuousTotalTargetStrip(
    continuousTargetRatio: Double,
    ratioFormatter: DecimalFormat,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onEditClick,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("continuous_total_target_strip"),
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.35f)),
        shadowElevation = 0.5.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = TurquoisePrimary.copy(alpha = 0.12f),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.TrackChanges,
                            contentDescription = null,
                            tint = TurquoiseDark,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = "Sürekli Toplam Hedefi: %${ratioFormatter.format(continuousTargetRatio)}",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Slate900,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = TurquoisePrimary.copy(alpha = 0.10f),
                border = BorderStroke(0.8.dp, TurquoisePrimary.copy(alpha = 0.35f)),
                modifier = Modifier.testTag("edit_continuous_target_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Sürekli Hedefi Düzenle",
                        tint = TurquoiseDark,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Düzenle",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TurquoiseDark
                    )
                }
            }
        }
    }
}

@Composable
fun ContinuousInventoryTotalCard(
    latestAudits: List<InventoryAuditEntity>,
    continuousTargetRatio: Double = 5.0,
    moneyFormatter: DecimalFormat,
    ratioFormatter: DecimalFormat,
    modifier: Modifier = Modifier
) {
    val totalRevenue = remember(latestAudits) {
        latestAudits.sumOf { it.revenue.coerceAtLeast(0.0) }
    }
    val totalFire = remember(latestAudits) {
        latestAudits.sumOf { it.fireCost.coerceAtLeast(0.0) }
    }
    val generalRatio = remember(totalRevenue, totalFire) {
        if (totalRevenue > 0.0) (totalFire / totalRevenue) * 100.0 else null
    }
    val hasZeroRevWithFire = totalRevenue <= 0.0 && totalFire > 0.0
    val isOverTarget = hasZeroRevWithFire || (generalRatio != null && generalRatio > continuousTargetRatio)

    val cardBg = Color.White
    val cardBorder = Slate200
    val accentColor = when {
        generalRatio == null && !hasZeroRevWithFire -> TurquoiseDark
        isOverTarget -> ExpiredRedDark
        else -> NormalGreenDark
    }
    val ratioBoxBg = when {
        generalRatio == null && !hasZeroRevWithFire -> Slate50
        isOverTarget -> ExpiredRedContainer.copy(alpha = 0.50f)
        else -> NormalGreenContainer.copy(alpha = 0.50f)
    }
    val ratioBoxBorder = when {
        generalRatio == null && !hasZeroRevWithFire -> Slate200
        isOverTarget -> ExpiredRedBorder.copy(alpha = 0.8f)
        else -> NormalGreenBorder.copy(alpha = 0.8f)
    }
    val progressFraction = when {
        hasZeroRevWithFire -> 1f
        generalRatio != null && continuousTargetRatio > 0.0 -> (generalRatio / continuousTargetRatio).toFloat().coerceIn(0f, 1f)
        else -> 0f
    }
    val statusCaption = when {
        hasZeroRevWithFire -> "Ciro Yok"
        generalRatio == null -> "Veri Yok"
        isOverTarget -> "Hedef Aşıldı"
        else -> "Hedef İçinde"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("continuous_inventory_total_card"),
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        shadowElevation = 1.5.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(accentColor)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = accentColor.copy(alpha = 0.10f),
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Assessment,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = "Sürekli Envanter Toplamı",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Slate900,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Slate100,
                        border = BorderStroke(0.8.dp, Slate200)
                    ) {
                        Text(
                            text = "Hedef %${ratioFormatter.format(continuousTargetRatio)} • ${latestAudits.size}/${CONTINUOUS_AUDIT_CATEGORIES.size}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Slate700,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Hedef İlerleme Çubuğu
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Slate100)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(99.dp))
                            .background(accentColor)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Sol Sütun: Toplam Ciro ve Toplam Fire
                    Column(
                        modifier = Modifier
                            .weight(1.3f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(11.dp),
                            color = Slate50,
                            border = BorderStroke(0.9.dp, Slate200)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Payments,
                                        contentDescription = null,
                                        tint = TurquoiseDark,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Toplam Ciro",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Slate700,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                AutoSizeMetricText(
                                    text = "${moneyFormatter.format(totalRevenue)} ₺",
                                    maxFontSize = 13.sp,
                                    minFontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Slate900,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(11.dp),
                            color = Slate50,
                            border = BorderStroke(0.9.dp, Slate200)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = ExpiredRedDark,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Toplam Fire",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Slate700,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                AutoSizeMetricText(
                                    text = "${moneyFormatter.format(totalFire)} ₺",
                                    maxFontSize = 13.sp,
                                    minFontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (totalFire > 0.0) ExpiredRedDark else Slate900,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Sağ Sütun: Genel Oran (%X)
                    Surface(
                        modifier = Modifier
                            .weight(0.88f)
                            .fillMaxHeight()
                            .testTag("continuous_total_general_ratio"),
                        shape = RoundedCornerShape(12.dp),
                        color = ratioBoxBg,
                        border = BorderStroke(1.dp, ratioBoxBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Genel Oran",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate700,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            AutoSizeMetricText(
                                text = when {
                                    generalRatio != null -> "%${ratioFormatter.format(generalRatio)}"
                                    hasZeroRevWithFire -> "Ciro Yok"
                                    else -> "%-"
                                },
                                maxFontSize = 22.sp,
                                minFontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = accentColor,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = statusCaption,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = accentColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WeeklyTrendSummaryCard(
    title: String,
    categories: List<AuditCategorySpec>,
    audits: List<InventoryAuditEntity>,
    ratioFormatter: DecimalFormat
) {
    val perCategorySorted = remember(audits, categories) {
        categories.map { spec ->
            val specKey = normalizeInventoryCategoryKey(spec.key)
            val isContinuousSpec = isContinuousAuditCategory(specKey)
            val sorted = audits.filter {
                normalizeInventoryCategoryKey(it.category) == specKey
            }.sortedWith(
                compareByDescending<InventoryAuditEntity> { it.updatedAt }
                    .thenByDescending { it.auditDateMillis }
                    .thenByDescending { it.createdAt }
                    .thenByDescending { it.id }
            )
            if (sorted.size >= 2 && isContinuousSpec) {
                val latest = sorted[0]
                val latestPeriodKey = normalizeContinuousPeriodKey(
                    rawPeriod = latest.auditPeriod,
                    fallbackDateMillis = resolveContinuousRecordDateMillis(latest)
                )
                val samePeriodPrev = sorted.drop(1).firstOrNull { candidate ->
                    normalizeContinuousPeriodKey(
                        rawPeriod = candidate.auditPeriod,
                        fallbackDateMillis = resolveContinuousRecordDateMillis(candidate)
                    ) == latestPeriodKey
                }
                listOfNotNull(latest, samePeriodPrev)
            } else {
                sorted
            }
        }
    }

    // Yalnızca hem güncel hem önceki kaydı bulunan eşleşmiş kategorileri karşılaştırarak ağırlıklı oran sapmasını önle
    val comparablePairs = remember(perCategorySorted) {
        perCategorySorted.mapNotNull { list ->
            val curr = list.getOrNull(0)
            val prev = list.getOrNull(1)
            if (curr != null && prev != null) curr to prev else null
        }
    }
    val thisWeekEntries = remember(perCategorySorted, comparablePairs) {
        if (comparablePairs.isNotEmpty()) comparablePairs.map { it.first }
        else perCategorySorted.mapNotNull { it.getOrNull(0) }
    }
    val lastWeekEntries = remember(comparablePairs) {
        comparablePairs.map { it.second }
    }

    val thisWeekTotalRevenue = thisWeekEntries.sumOf { it.revenue.coerceAtLeast(0.0) }
    val thisWeekTotalFire = thisWeekEntries.sumOf { it.fireCost.coerceAtLeast(0.0) }
    val thisWeekRatio = if (thisWeekTotalRevenue > 0.0) {
        (thisWeekTotalFire / thisWeekTotalRevenue) * 100.0
    } else null

    val lastWeekTotalRevenue = lastWeekEntries.sumOf { it.revenue.coerceAtLeast(0.0) }
    val lastWeekTotalFire = lastWeekEntries.sumOf { it.fireCost.coerceAtLeast(0.0) }
    val lastWeekRatio = if (lastWeekTotalRevenue > 0.0) {
        (lastWeekTotalFire / lastWeekTotalRevenue) * 100.0
    } else null

    val hasComparison = thisWeekRatio != null && lastWeekRatio != null
    val ratioDiff = if (hasComparison) thisWeekRatio!! - lastWeekRatio!! else 0.0
    val isImproved = hasComparison && ratioDiff < -0.0001
    val isWorsened = hasComparison && ratioDiff > 0.0001

    val badgeBg = when {
        isImproved -> NormalGreenContainer
        isWorsened -> ExpiredRedContainer
        else -> TurquoisePrimary.copy(alpha = 0.14f)
    }
    val badgeBorder = when {
        isImproved -> NormalGreenBorder
        isWorsened -> ExpiredRedBorder
        else -> TurquoisePrimary.copy(alpha = 0.35f)
    }
    val badgeText = when {
        isImproved -> NormalGreenDark
        isWorsened -> ExpiredRedDark
        else -> TurquoiseDark
    }
    val statusLabel = when {
        isImproved -> "↓ İyileşme Var"
        isWorsened -> "↑ Kötüleşme Var"
        hasComparison -> "Değişim Yok"
        thisWeekRatio != null -> "İlk Hafta Verisi"
        else -> "Veri Bekleniyor"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("general_weekly_trend_card"),
        shape = RoundedCornerShape(18.dp),
        color = Slate50,
        border = BorderStroke(1.2.dp, Slate200)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Slate900,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = badgeBg,
                    border = BorderStroke(1.dp, badgeBorder)
                ) {
                    Text(
                        text = statusLabel,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeText,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Slate200)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        AutoSizeMetricText(
                            text = "Bu Hafta: Oran ${if (thisWeekRatio != null) "%${ratioFormatter.format(thisWeekRatio)}" else "%-"}",
                            maxFontSize = 12.5.sp,
                            minFontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Slate900,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Toplam Fire / Toplam Ciro",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate700,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Slate200)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        AutoSizeMetricText(
                            text = "Geçen Hafta: Oran ${if (lastWeekRatio != null) "%${ratioFormatter.format(lastWeekRatio)}" else "%-"}",
                            maxFontSize = 12.5.sp,
                            minFontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Slate800,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = if (hasComparison) {
                                val diffStr = ratioFormatter.format(abs(ratioDiff))
                                if (isImproved) "%$diffStr düşüş sağlandı"
                                else if (isWorsened) "%$diffStr artış oluştu"
                                else "Oran sabit kaldı"
                            } else {
                                "Önceki hafta kaydı yok"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isImproved) NormalGreenDark else if (isWorsened) ExpiredRedDark else Slate700,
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
fun SmartCategoryAnalysisCard(
    spec: AuditCategorySpec,
    latestAudit: InventoryAuditEntity?,
    moneyFormatter: DecimalFormat,
    ratioFormatter: DecimalFormat,
    onClick: () -> Unit = {}
) {
    if (latestAudit == null) {
        Card(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("smart_analysis_card_${spec.key}"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Slate50),
            border = BorderStroke(1.dp, Slate200),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = spec.pastelBg,
                        border = BorderStroke(1.dp, Slate200),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = spec.icon,
                                contentDescription = spec.title,
                                tint = spec.iconTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = spec.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Slate900
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Slate200)
                ) {
                    Text(
                        text = "Henüz veri girilmedi",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate700,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
        return
    }

    val revenue = latestAudit.revenue.coerceAtLeast(0.0)
    val fireCost = latestAudit.fireCost.coerceAtLeast(0.0)
    val targetRatio = if (latestAudit.targetRatio > 0.0) latestAudit.targetRatio else 1.0
    val hedefOndalik = targetRatio / 100.0
    val gerekliMinCiro = if (fireCost <= 0.0 || hedefOndalik <= 0.0) 0.0 else fireCost / hedefOndalik
    val maksFire = if (revenue <= 0.0 || hedefOndalik <= 0.0) 0.0 else revenue * hedefOndalik
    val currentRatio = if (revenue > 0.0) (fireCost / revenue) * 100.0 else 0.0
    val isOverTarget = (revenue > 0.0 && currentRatio > targetRatio) || (revenue <= 0.0 && fireCost > 0.0)

    val accentColor = if (isOverTarget) ExpiredRedDark else NormalGreenDark
    val statusBg = if (isOverTarget) {
        ExpiredRedContainer.copy(alpha = 0.65f)
    } else {
        NormalGreenContainer.copy(alpha = 0.65f)
    }
    val statusBorder = if (isOverTarget) ExpiredRedBorder else NormalGreenBorder
    val statusIcon = if (isOverTarget) Icons.Default.WarningAmber else Icons.Default.CheckCircle
    val targetRatioTwoDecimals = remember(targetRatio, ratioFormatter) {
        DecimalFormat("0.00", ratioFormatter.decimalFormatSymbols).format(targetRatio)
    }

    val progressFraction = when {
        revenue <= 0.0 && fireCost > 0.0 -> 1f
        targetRatio > 0.0 -> (currentRatio / targetRatio).toFloat().coerceIn(0f, 1f)
        else -> 0f
    }
    val insightText = when {
        revenue <= 0.0 && fireCost > 0.0 -> "Ciro girişi yapıldığında hedef sapması hesaplanır."
        isOverTarget -> "Hedef için fireyi ${moneyFormatter.format((fireCost - maksFire).coerceAtLeast(0.0))} ₺ azaltın veya ${moneyFormatter.format((gerekliMinCiro - revenue).coerceAtLeast(0.0))} ₺ ek ciro sağlayın."
        else -> "Hedef içinde • ${moneyFormatter.format((maksFire - fireCost).coerceAtLeast(0.0))} ₺ güvenlik marjınız bulunuyor."
    }

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("smart_analysis_card_${spec.key}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Slate200),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(spec.iconTint)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Üst Satır: Kategori İkonu + Başlık + Hedef + Sağda Durum Rozeti & Ok
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = spec.pastelBg,
                            border = BorderStroke(0.8.dp, spec.iconTint.copy(alpha = 0.22f)),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = spec.icon,
                                    contentDescription = spec.title,
                                    tint = spec.iconTint,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = spec.title,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Slate900,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Hedef Oran: %$targetRatioTwoDecimals",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Slate700.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = statusBg,
                            border = BorderStroke(1.dp, statusBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = statusIcon,
                                    contentDescription = if (isOverTarget) "Hedef Üstü" else "Hedef Altı",
                                    tint = accentColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (revenue <= 0.0 && fireCost > 0.0) {
                                        "Ciro Yok"
                                    } else {
                                        "%${ratioFormatter.format(currentRatio)}"
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    color = accentColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Detayları Gör",
                            tint = Slate700.copy(alpha = 0.5f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Hedef İlerleme Çubuğu
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Slate100)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(99.dp))
                            .background(accentColor)
                    )
                }

                // Kurumsal 2 Sütunlu Rapor Tablosu: Gerekli Min. Ciro | Maks. İzin Verilen Fire
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = Slate50,
                    border = BorderStroke(0.9.dp, Slate200)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max)
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Payments,
                                    contentDescription = null,
                                    tint = TurquoiseDark,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Gerekli Min. Ciro",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Slate700.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            AutoSizeMetricText(
                                text = "${moneyFormatter.format(gerekliMinCiro)} ₺",
                                maxFontSize = 14.5.sp,
                                minFontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Slate900,
                                modifier = Modifier.fillMaxWidth()
                            )
                            AutoSizeMetricText(
                                text = "Mevcut: ${moneyFormatter.format(revenue)} ₺",
                                maxFontSize = 10.5.sp,
                                minFontSize = 8.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Slate700.copy(alpha = 0.75f),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .padding(vertical = 2.dp)
                                .background(Slate200)
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = ExpiredRedDark,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Maks. Fire Limiti",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Slate700.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            AutoSizeMetricText(
                                text = "${moneyFormatter.format(maksFire)} ₺",
                                maxFontSize = 14.5.sp,
                                minFontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Slate900,
                                modifier = Modifier.fillMaxWidth()
                            )
                            AutoSizeMetricText(
                                text = "Mevcut: ${moneyFormatter.format(fireCost)} ₺",
                                maxFontSize = 10.5.sp,
                                minFontSize = 8.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isOverTarget) ExpiredRedDark else Slate700.copy(alpha = 0.75f),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Aksiyon / Güvenlik Marjı Özeti
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = statusBg.copy(alpha = 0.72f),
                    border = BorderStroke(0.7.dp, statusBorder.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = insightText,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun TargetRatioEditDialog(
    title: String,
    subtitle: String,
    initialValue: Double,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var inputText by remember(initialValue) {
        val formatted = if (initialValue % 1.0 == 0.0) {
            initialValue.toLong().toString()
        } else {
            initialValue.toString()
        }
        mutableStateOf(formatted)
    }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = Color.White,
        title = {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Slate900
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = subtitle,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Slate700
                )
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { raw ->
                        inputText = raw.filter { it.isDigit() || it == '.' || it == ',' }
                        showError = false
                    },
                    label = {
                        Text(
                            text = "Hedef Oran (%)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    suffix = {
                        Text(
                            text = "%",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TurquoiseDark
                        )
                    },
                    placeholder = {
                        Text(text = "Örn: 2.0", fontSize = 13.sp, color = Slate500)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Slate900
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TurquoisePrimary,
                        unfocusedBorderColor = Slate200,
                        focusedContainerColor = Slate50,
                        unfocusedContainerColor = Slate50
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("target_ratio_dialog_input")
                )
                if (showError) {
                    Text(
                        text = "Lütfen 0'dan büyük geçerli bir oran girin.",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = ExpiredRedDark
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = parseTurkishDecimalInput(
                        raw = inputText,
                        allowThreeDigitThousandsDots = false
                    )
                    if (parsed <= 0.0) {
                        showError = true
                    } else {
                        onSave(parsed)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TurquoiseDark),
                modifier = Modifier.testTag("target_ratio_dialog_save_button")
            ) {
                Text(
                    text = "Kaydet",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "İptal",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate700
                )
            }
        }
    )
}


