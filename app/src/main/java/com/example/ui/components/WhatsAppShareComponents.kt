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
    val count: Int,
    val icon: ImageVector,
    val accent: Color,
    val accentText: Color,
    val selectedBgLight: Color,
    val selectedBgDark: Color,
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
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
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
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .padding(horizontal = 8.dp, vertical = 6.dp),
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
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        categories.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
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
            isSelected -> if (isDark) meta.selectedBgDark else meta.selectedBgLight
            isDark -> Color(0xFF1E293B)
            else -> Color.White
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "cat_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) meta.accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "cat_border"
    )

    val shape = RoundedCornerShape(12.dp)
    Surface(
        shape = shape,
        color = bgColor,
        border = BorderStroke(width = if (isSelected) 1.5.dp else 1.dp, color = borderColor),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = meta.accent),
                onClick = onClick
            )
            .testTag(meta.testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(
                        if (isSelected) {
                            meta.accent
                        } else if (isDark) {
                            meta.selectedBgDark
                        } else {
                            meta.selectedBgLight
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = meta.icon,
                    contentDescription = null,
                    tint = if (isSelected) Color.White else if (isDark) meta.accent else meta.accentText,
                    modifier = Modifier.size(15.dp)
                )
            }

            Text(
                text = meta.title,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (isSelected) meta.accent else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = meta.count.toString(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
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
            count = todayCount,
            icon = Icons.Outlined.WarningAmber,
            accent = ExpiredRed,
            accentText = ExpiredRedDark,
            selectedBgLight = Color(0xFFFEF2F2),
            selectedBgDark = Color(0xFF331B1D),
            testTag = "share_tab_today"
        ),
        ShareCategoryMeta(
            category = ShareCategory.WEEK_2_TO_7,
            title = "Son 1 Hafta",
            count = weekCount,
            icon = Icons.Outlined.Schedule,
            accent = CriticalOrange,
            accentText = CriticalOrangeDark,
            selectedBgLight = Color(0xFFFFF7ED),
            selectedBgDark = Color(0xFF332215),
            testTag = "share_tab_week_2_7"
        ),
        ShareCategoryMeta(
            category = ShareCategory.DAYS_8_TO_15,
            title = "8–15 Gün",
            count = days8To15Count,
            icon = Icons.Outlined.DateRange,
            accent = SoonYellowDark,
            accentText = SoonYellowDark,
            selectedBgLight = Color(0xFFFEFCE8),
            selectedBgDark = Color(0xFF2E2813),
            testTag = "share_tab_days_8_15"
        ),
        ShareCategoryMeta(
            category = ShareCategory.ALL_PRODUCTS,
            title = "Tüm Ürünler",
            count = allCount,
            icon = Icons.Outlined.Inventory2,
            accent = TurquoiseDark,
            accentText = TurquoiseDark,
            selectedBgLight = Color(0xFFF0FDFA),
            selectedBgDark = Color(0xFF132E2B),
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
            if (isDark) Color(0xFF132E2B) else Color(0xFFF0FDFA)
        } else {
            if (isDark) Color(0xFF1E293B) else Color.White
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
