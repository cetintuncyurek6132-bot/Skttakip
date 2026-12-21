package com.example.ui.screens.scanner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.ui.theme.Slate900
import com.example.ui.theme.SoonYellow
import com.example.ui.theme.TurquoiseDark

@Composable
fun ScannerTopControls(
    isFixQrMode: Boolean,
    openMode: ScannerOpenMode = ScannerOpenMode.BARCODE_SEARCH,
    isFlashOn: Boolean,
    onCloseClick: () -> Unit,
    onModeChange: (Boolean) -> Unit,
    onFlashToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillContainerColor = Slate900.copy(alpha = 0.78f)
    val pillBorder = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))

    Row(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(25f)
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. Close Button (X) — 48.dp touch target
        Surface(
            onClick = onCloseClick,
            shape = CircleShape,
            color = pillContainerColor,
            border = pillBorder,
            modifier = Modifier
                .size(48.dp)
                .testTag("scanner_close_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Kapat",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // 2. Corporate Segmented Mode Selector
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = pillContainerColor,
            border = pillBorder,
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .height(48.dp)
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                val standardModeLabel = when (openMode) {
                    ScannerOpenMode.BARCODE_SEARCH -> "Barkod Ara"
                    ScannerOpenMode.ADETSEL_SAYIM -> "Sayım Modu"
                    ScannerOpenMode.LABEL_FIX -> "Etiket Düzelt"
                }

                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (!isFixQrMode) TurquoiseDark else Color.Transparent)
                        .clickable { onModeChange(false) }
                        .padding(horizontal = 12.dp)
                        .testTag("scanner_tab_barcode_search"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.QrCodeScanner,
                            contentDescription = null,
                            tint = if (!isFixQrMode) Color.White else Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = standardModeLabel,
                            color = if (!isFixQrMode) Color.White else Color.White.copy(alpha = 0.76f),
                            fontWeight = if (!isFixQrMode) FontWeight.ExtraBold else FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (openMode != ScannerOpenMode.ADETSEL_SAYIM) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isFixQrMode) TurquoiseDark else Color.Transparent)
                            .clickable { onModeChange(true) }
                            .padding(horizontal = 12.dp)
                            .testTag("scanner_tab_label_fix"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.AutoFixHigh,
                                contentDescription = null,
                                tint = if (isFixQrMode) Color.White else Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Etiket Düzelt",
                                color = if (isFixQrMode) Color.White else Color.White.copy(alpha = 0.76f),
                                fontWeight = if (isFixQrMode) FontWeight.ExtraBold else FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 3. Flash Toggle Button — 48.dp touch target
        Surface(
            onClick = onFlashToggle,
            shape = CircleShape,
            color = if (isFlashOn) SoonYellow.copy(alpha = 0.24f) else pillContainerColor,
            border = if (isFlashOn) BorderStroke(1.dp, SoonYellow.copy(alpha = 0.7f)) else pillBorder,
            modifier = Modifier
                .size(48.dp)
                .testTag("flash_toggle_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isFlashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                    contentDescription = "Flaş",
                    tint = if (isFlashOn) SoonYellow else Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
