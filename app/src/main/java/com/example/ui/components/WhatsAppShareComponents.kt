package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Product
import com.example.data.getDisplayName
import com.example.ui.theme.CriticalOrange
import com.example.ui.theme.CriticalOrangeDark
import com.example.ui.theme.ExpiredRed
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.NormalGreen
import com.example.ui.theme.NormalGreenDark
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.SoonYellowDark
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoisePrimary

internal data class ShareCategoryMeta(
    val category: ShareCategory,
    val title: String,
    val subtitle: String,
    val count: Int,
    val icon: ImageVector,
    val accent: Color,
    val accentText: Color,
    val testTag: String
)

@Composable
internal fun ShareStepIndicator(
    isPreviewMode: Boolean,
    modifier: Modifier = Modifier
) {
    val activeBg = TurquoisePrimary.copy(alpha = 0.14f)
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ShareStepPill(
            stepNumber = "1",
            label = "Ürün Seçimi",
            isActive = !isPreviewMode,
            isCompleted = isPreviewMode,
            activeBg = activeBg,
            inactiveColor = inactiveColor,
            modifier = Modifier.weight(1f)
        )
        ShareStepPill(
            stepNumber = "2",
            label = "Önizle & Paylaş",
            isActive = isPreviewMode,
            isCompleted = false,
            activeBg = activeBg,
            inactiveColor = inactiveColor,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ShareStepPill(
    stepNumber: String,
    label: String,
    isActive: Boolean,
    isCompleted: Boolean,
    activeBg: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (isActive) MaterialTheme.colorScheme.surface else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "step_bg"
    )
    val badgeColor by animateColorAsState(
        targetValue = when {
            isActive -> TurquoisePrimary
            isCompleted -> NormalGreen
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "step_badge"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(if (isActive || isCompleted) badgeColor else activeBg),
            contentAlignment = Alignment.Center
        ) {
            if (isCompleted) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            } else {
                Text(
                    text = stepNumber,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isActive) Color.White else TurquoiseDark
                )
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            color = if (isActive) MaterialTheme.colorScheme.onSurface else inactiveColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun ShareCategoryGrid(
    categories: List<ShareCategoryMeta>,
    selectedCategory: ShareCategory,
    onSelectCategory: (ShareCategory) -> Unit,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        categories.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { meta ->
                    ShareCategoryCard(
                        meta = meta,
                        isSelected = meta.category == selectedCategory,
                        isDark = isDark,
                        onClick = { onSelectCategory(meta.category) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ShareCategoryCard(
    meta: ShareCategoryMeta,
    isSelected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            isSelected -> meta.accent.copy(alpha = if (isDark) 0.22f else 0.11f)
            isDark -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "cat_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) meta.accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "cat_border"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(width = if (isSelected) 1.5.dp else 1.dp, color = borderColor),
        shadowElevation = if (isSelected) 1.dp else 0.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 68.dp)
            .testTag(meta.testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isSelected) meta.accent else meta.accent.copy(alpha = if (isDark) 0.24f else 0.13f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = meta.icon,
                        contentDescription = null,
                        tint = if (isSelected) Color.White else if (isDark) meta.accent else meta.accentText,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (isSelected) meta.accent else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = meta.count.toString(),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = meta.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = meta.subtitle,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isSelected && !isDark) meta.accentText else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun buildShareCategories(
    todayCount: Int,
    weekCount: Int,
    days8To15Count: Int,
    allCount: Int
): List<ShareCategoryMeta> = remember(todayCount, weekCount, days8To15Count, allCount) {
    listOf(
        ShareCategoryMeta(
            category = ShareCategory.TODAY_FINAL,
            title = "Bugün Son",
            subtitle = "Bugün & geçmiş",
            count = todayCount,
            icon = Icons.Outlined.WarningAmber,
            accent = ExpiredRed,
            accentText = ExpiredRedDark,
            testTag = "share_tab_today"
        ),
        ShareCategoryMeta(
            category = ShareCategory.WEEK_2_TO_7,
            title = "Son 1 Hafta",
            subtitle = "1–7 gün kaldı",
            count = weekCount,
            icon = Icons.Outlined.Schedule,
            accent = CriticalOrange,
            accentText = CriticalOrangeDark,
            testTag = "share_tab_week_2_7"
        ),
        ShareCategoryMeta(
            category = ShareCategory.DAYS_8_TO_15,
            title = "8–15 Gün",
            subtitle = "Yaklaşan SKT",
            count = days8To15Count,
            icon = Icons.Outlined.DateRange,
            accent = SoonYellowDark,
            accentText = SoonYellowDark,
            testTag = "share_tab_days_8_15"
        ),
        ShareCategoryMeta(
            category = ShareCategory.ALL_PRODUCTS,
            title = "Tüm Ürünler",
            subtitle = "Kayıtlı tüm liste",
            count = allCount,
            icon = Icons.Outlined.Inventory2,
            accent = TurquoiseDark,
            accentText = TurquoiseDark,
            testTag = "share_tab_all"
        )
    )
}

@Composable
internal fun ShareProductRow(
    product: Product,
    todayMidnight: Long,
    isSelected: Boolean,
    isDark: Boolean,
    onToggle: () -> Unit
) {
    val days = product.getRemainingDays(todayMidnight)
    val hasSkt = product.sktTarihi > 0L && days < 9999L

    val badgeColor: Color
    val badgeTop: String
    val badgeBottom: String

    when {
        !hasSkt -> {
            badgeColor = if (isDark) Color(0xFF64748B) else Slate400
            badgeTop = "SKT"
            badgeBottom = "YOK"
        }
        days < 0L -> {
            badgeColor = ExpiredRedDark
            badgeTop = "SÜRESİ"
            badgeBottom = "GEÇTİ"
        }
        days == 0L -> {
            badgeColor = ExpiredRed
            badgeTop = "BUGÜN"
            badgeBottom = "SON"
        }
        days <= 2L -> {
            badgeColor = ExpiredRed
            badgeTop = days.toString()
            badgeBottom = "GÜN"
        }
        days <= 4L -> {
            badgeColor = CriticalOrange
            badgeTop = days.toString()
            badgeBottom = "GÜN"
        }
        days <= 7L -> {
            badgeColor = SoonYellowDark
            badgeTop = days.toString()
            badgeBottom = "GÜN"
        }
        else -> {
            badgeColor = NormalGreenDark
            badgeTop = days.toString()
            badgeBottom = "GÜN"
        }
    }

    val cardBg by animateColorAsState(
        targetValue = if (isSelected) {
            TurquoisePrimary.copy(alpha = if (isDark) 0.16f else 0.08f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "prod_bg"
    )
    val cardBorder by animateColorAsState(
        targetValue = if (isSelected) TurquoisePrimary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "prod_border"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(width = if (isSelected) 1.5.dp else 1.dp, color = cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = TurquoisePrimary),
                onClick = onToggle
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left Day Capsule matching PNG share design
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = badgeTop,
                        fontSize = if (badgeTop.length <= 2) 16.sp else 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        lineHeight = 16.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = badgeBottom,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.92f),
                        lineHeight = 10.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Middle: Product Title & Clean Metadata
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = product.getDisplayName(),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 17.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val sktLabel = if (hasSkt) "SKT: ${product.getFormattedSkt()}" else "SKT Girilmedi"
                    val codeSuffix = if (product.urunKodu.isNotBlank()) " • ${product.urunKodu}" else ""
                    Text(
                        text = "$sktLabel$codeSuffix",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (hasSkt) MaterialTheme.colorScheme.onSurfaceVariant else Slate400,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = if (isDark) NormalGreen.copy(alpha = 0.18f) else Color(0xFFECFDF5),
                        border = BorderStroke(
                            width = 0.8.dp,
                            color = if (isDark) NormalGreen.copy(alpha = 0.4f) else Color(0xFFA7F3D0)
                        )
                    ) {
                        Text(
                            text = "${product.stokAdedi} Ad.",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDark) Color(0xFF6EE7B7) else NormalGreenDark,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Right: Tactile Selection Circle
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) TurquoisePrimary else Color.Transparent)
                    .then(
                        if (!isSelected) {
                            Modifier.background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            )
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Seçili",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.8.dp, if (isDark) Slate400 else Slate300),
                        modifier = Modifier.size(24.dp)
                    ) {}
                }
            }
        }
    }
}
