package com.example.ui.screens.adetsel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.ui.theme.Slate200
import com.example.ui.theme.TurquoiseContainer
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoiseLight

/**
 * Sayım ekranı üst hızlı aksiyon çubuğu.
 * İlerleme kartı kaldırılarak liste alanına maksimum dikey yer ayrılmıştır.
 */
@Composable
fun AdetselSummaryHeader(
    @Suppress("UNUSED_PARAMETER") stats: AdetselSummaryStats,
    onOpenQuickCount: () -> Unit,
    onOpenManualAdd: () -> Unit,
    onShareClick: () -> Unit,
    onExportClick: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onDiscrepancyFilterClick: (String) -> Unit = {}
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val accentTint = if (isDark) TurquoiseLight else TurquoiseDark
    val iconBorder = if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.5f) else Slate200

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = onOpenQuickCount,
            modifier = Modifier
                .weight(1.25f)
                .height(48.dp)
                .testTag("adetsel_quick_count_cta"),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = TurquoiseDark,
                contentColor = Color.White
            )
        ) {
            Icon(
                imageVector = Icons.Default.QrCodeScanner,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Hızlı Sayım",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            onClick = onOpenManualAdd,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, iconBorder),
            modifier = Modifier
                .weight(0.85f)
                .height(48.dp)
                .testTag("adetsel_manual_add_cta")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Manuel Ürün Ekle",
                    tint = accentTint,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Ekle",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentTint,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        IconButton(
            onClick = onShareClick,
            modifier = Modifier.testTag("adetsel_share_button")
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, iconBorder),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Raporu Paylaş",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        IconButton(
            onClick = onExportClick,
            modifier = Modifier.testTag("adetsel_export_button")
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isDark) TurquoiseContainer.copy(alpha = 0.5f) else TurquoiseLight.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, TurquoiseDark.copy(alpha = 0.25f)),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.FileDownload,
                        contentDescription = "Dışa Aktar",
                        tint = accentTint,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}
