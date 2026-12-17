package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.outlined.AssignmentReturn
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Storefront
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ExpiredRed
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.theme.WarningBlueDark
import kotlin.math.roundToInt

@Composable
fun SktBottomNavBar(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    onScanClick: () -> Unit,
    userRoleCode: String = "MS",
    urgentProductCount: Int = 0,
    activeTakipCount: Int = 0,
    pendingSayimCount: Int = 0
) {
    val haptic = LocalHapticFeedback.current
    val surfaceColor = MaterialTheme.colorScheme.surface
    val isDark = surfaceColor.luminance() < 0.5f
    val accentTint = if (isDark) TurquoiseLight else TurquoiseDark
    val scanInteractionSource = remember { MutableInteractionSource() }
    val isScanPressed by scanInteractionSource.collectIsPressedAsState()
    val scanScale by animateFloatAsState(
        targetValue = if (isScanPressed) 0.92f else 1.0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "scan_button_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = surfaceColor,
            shadowElevation = 10.dp,
            border = BorderStroke(
                width = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.5f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Sekme: "Ana Sayfa"
                BottomNavItem(
                    label = "Ana Sayfa",
                    activeIcon = Icons.Filled.Storefront,
                    inactiveIcon = Icons.Outlined.Storefront,
                    selected = currentRoute == "panel",
                    onClick = {
                        if (currentRoute == "panel") return@BottomNavItem
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNavigate("panel")
                    },
                    modifier = Modifier.weight(1f)
                )

                // 2. Sekme: "Ürünler"
                BottomNavItem(
                    label = "Ürünler",
                    activeIcon = Icons.Filled.Inventory2,
                    inactiveIcon = Icons.Outlined.Inventory2,
                    selected = currentRoute == "products",
                    badgeCount = urgentProductCount,
                    badgeColor = ExpiredRed,
                    onClick = {
                        if (currentRoute == "products") return@BottomNavItem
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNavigate("products")
                    },
                    modifier = Modifier.weight(1f)
                )

                // 3. Sekme (ORTA): "Tara" -> Etiket ve dokunma alanı
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = false, radius = 34.dp),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onScanClick()
                            }
                        ),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Text(
                        text = "Tara",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                // 4. Sekme: "İade Takip"
                BottomNavItem(
                    label = "İade Takip",
                    activeIcon = Icons.AutoMirrored.Filled.AssignmentReturn,
                    inactiveIcon = Icons.AutoMirrored.Outlined.AssignmentReturn,
                    selected = currentRoute == "takip" || currentRoute == "reports",
                    badgeCount = activeTakipCount,
                    badgeColor = WarningBlueDark,
                    onClick = {
                        if (currentRoute == "takip" || currentRoute == "reports") return@BottomNavItem
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNavigate("takip")
                    },
                    modifier = Modifier.weight(1f)
                )

                // 5. Sekme: "Sayım"
                BottomNavItem(
                    label = "Sayım",
                    activeIcon = Icons.AutoMirrored.Filled.FactCheck,
                    inactiveIcon = Icons.AutoMirrored.Outlined.FactCheck,
                    selected = currentRoute == "adetsel",
                    badgeCount = pendingSayimCount,
                    badgeColor = TurquoiseDark,
                    onClick = {
                        if (currentRoute == "adetsel") return@BottomNavItem
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNavigate("adetsel")
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. Sekme (ORTA): "Tara" -> Yükseltilmiş, modern squircle tarayıcı butonu
        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onScanClick()
            },
            interactionSource = scanInteractionSource,
            shape = RoundedCornerShape(18.dp),
            color = surfaceColor,
            shadowElevation = 8.dp,
            border = BorderStroke(2.5.dp, surfaceColor),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = (-20).dp)
                .size(54.dp)
                .graphicsLayer {
                    scaleX = scanScale
                    scaleY = scanScale
                }
                .testTag("scan_floating_button")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                TurquoiseLight,
                                TurquoisePrimary,
                                TurquoiseDark
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.QrCodeScanner,
                    contentDescription = "Kamera Barkod Tara",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
fun BottomNavItem(
    label: String,
    activeIcon: ImageVector,
    inactiveIcon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    badgeColor: Color = ExpiredRed
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val isDark = surfaceColor.luminance() < 0.5f
    val activeColor = if (isDark) TurquoiseLight else TurquoiseDark
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

    val itemColor by animateColorAsState(
        targetValue = if (selected) activeColor else inactiveColor,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "nav_item_color"
    )

    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1.0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 450f),
        label = "nav_icon_scale"
    )

    val capsuleColor by animateColorAsState(
        targetValue = if (selected) {
            TurquoisePrimary.copy(alpha = if (isDark) 0.22f else 0.14f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "nav_capsule_color"
    )

    val capsuleWidth by animateDpAsState(
        targetValue = if (selected) 54.dp else 36.dp,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 450f),
        label = "nav_capsule_width"
    )

    val fontWeightValue by animateFloatAsState(
        targetValue = if (selected) 700f else 500f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "nav_font_weight"
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(capsuleWidth)
                    .height(30.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(capsuleColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (selected) activeIcon else inactiveIcon,
                    contentDescription = label,
                    tint = itemColor,
                    modifier = Modifier
                        .size(23.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        }
                )
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = badgeCount > 0,
                enter = fadeIn(tween(150)) + scaleIn(spring(dampingRatio = 0.7f, stiffness = 500f)),
                exit = fadeOut(tween(150)) + scaleOut(tween(150)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-3).dp)
            ) {
                val badgeText = if (badgeCount > 99) "99+" else badgeCount.toString()
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                        .border(1.5.dp, surfaceColor, CircleShape)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeText,
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 10.sp,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(3.dp))

        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight(fontWeightValue.roundToInt().coerceIn(400, 800)),
            color = itemColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
