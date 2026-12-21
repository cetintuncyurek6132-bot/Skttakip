package com.example.ui.components

import android.widget.Toast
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Product
import com.example.ui.screens.DateOcrScannerDialog
import com.example.ui.theme.AppFontFamily
import com.example.ui.theme.Slate50
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoisePrimary
import com.example.util.SafeDateFormatter
import com.example.util.TurkishFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSktModal(
    product: Product,
    isEditMode: Boolean = false,
    onDismiss: () -> Unit,
    onSaveSkt: (product: Product, sktTarihi: Long, stokAdedi: Int) -> Unit
) {
    var stokAdedi by remember(product, isEditMode) {
        mutableStateOf(if (isEditMode) product.stokAdedi.coerceAtLeast(0).toString() else "1")
    }
    val initialDateMillis = remember(product, isEditMode) {
        if (isEditMode && product.sktTarihi > 0L) product.sktTarihi else System.currentTimeMillis()
    }
    var selectedDateMillis by remember(initialDateMillis) { mutableStateOf(initialDateMillis) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showOcrScanner by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var hasAddedBatchInSession by remember { mutableStateOf(false) }
    var lastSavedDateMillis by remember { mutableStateOf<Long?>(null) }
    var lastSavedAdetStr by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(product, isEditMode) {
        stokAdedi = if (isEditMode) product.stokAdedi.coerceAtLeast(0).toString() else "1"
        selectedDateMillis = if (isEditMode && product.sktTarihi > 0L) {
            product.sktTarihi
        } else {
            System.currentTimeMillis()
        }
    }

    if (showOcrScanner) {
        DateOcrScannerDialog(
            onDismiss = { showOcrScanner = false },
            onDateDetected = { dateMillis, _ ->
                selectedDateMillis = dateMillis
                showOcrScanner = false
            }
        )
    }

    if (showDatePicker) {
        CustomBoxedCalendarDialog(
            initialDateMillis = selectedDateMillis,
            onDismissRequest = { showDatePicker = false },
            onDateSelected = { selectedMillis ->
                selectedDateMillis = selectedMillis
            }
        )
    }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val sheetBg = if (isDark) MaterialTheme.colorScheme.background else Slate50
    val cardBg = MaterialTheme.colorScheme.surface

    AppBottomSheetWrapper(
        onDismissRequest = onDismiss,
        containerColor = sheetBg
    ) { _ ->
        // Top Corporate Accent Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(TurquoiseDark)
        )

        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBg)
                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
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
                    color = TurquoisePrimary.copy(alpha = 0.14f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isEditMode) Icons.Outlined.EditCalendar else Icons.Outlined.EventAvailable,
                            contentDescription = null,
                            tint = TurquoiseDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEditMode) "Tarih ve Adet Düzenle" else "SKT ve Adet Girişi",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Son kullanma tarihi ve parti adedi belirleyin",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Kapat",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant)
        )

        // Scrollable Body
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1) Product Summary Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cardBg,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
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
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = product.urunAdi.uppercase(TurkishFormat.LOCALE),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 19.sp
                        )
                        val codeDisplay = if (product.urunKodu.isNotBlank()) {
                            "Kod: ${product.urunKodu} • Barkod: ${product.barkod}"
                        } else {
                            "Barkod: ${product.barkod}"
                        }
                        Text(
                            text = codeDisplay,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 2) Date Selection Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cardBg,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Son Kullanma Tarihi",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f) else Slate50,
                            border = BorderStroke(1.dp, TurquoiseDark.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true, color = TurquoiseDark)
                                ) { showDatePicker = true }
                                .testTag("input_new_skt_date")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = SafeDateFormatter.shortDate(selectedDateMillis),
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = "Tarih Seç",
                                    tint = TurquoiseDark,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = { showOcrScanner = true },
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = TurquoisePrimary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, TurquoiseDark.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CameraAlt,
                                    contentDescription = "Tarih Oku",
                                    tint = TurquoiseDark,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Tarih Oku",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TurquoiseDark,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // 3) Quantity Stepper Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cardBg,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "SKT Adedi",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Full-Width Clean Segmented Stepper (52.dp tall, 56.dp wide tap targets)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f) else Slate50,
                        border = BorderStroke(1.dp, TurquoiseDark.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(56.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = ripple(bounded = true, color = TurquoiseDark)
                                    ) {
                                        val current = stokAdedi.toIntOrNull() ?: 0
                                        val minStock = if (isEditMode) 0 else 1
                                        if (current > minStock) stokAdedi = (current - 1).toString()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "Azalt",
                                    tint = TurquoiseDark,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(26.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                            )

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                BasicTextField(
                                    value = stokAdedi,
                                    onValueChange = { newValue ->
                                        if (newValue.all { it.isDigit() } && newValue.length <= 4) {
                                            stokAdedi = newValue
                                        }
                                    },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        fontFamily = AppFontFamily,
                                        textAlign = TextAlign.Center,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 21.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    cursorBrush = SolidColor(TurquoiseDark),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("skt_modal_quantity_input")
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(26.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(56.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = ripple(bounded = true, color = TurquoiseDark)
                                    ) {
                                        val current = stokAdedi.toIntOrNull() ?: 0
                                        stokAdedi = (current + 1).toString()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Artır",
                                    tint = TurquoiseDark,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    // Quick-Add Chips Row (48.dp touch target)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1, 5, 10, 24).forEach { addCount ->
                            Surface(
                                onClick = {
                                    val current = stokAdedi.toIntOrNull() ?: 0
                                    stokAdedi = (current + addCount).toString()
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = TurquoisePrimary.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, TurquoiseDark.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+$addCount",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = TurquoiseDark,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky Bottom Action Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBg)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val context = LocalContext.current
            if (!isEditMode) {
                Button(
                    onClick = {
                        if (isSaving) return@Button
                        isSaving = true
                        val count = stokAdedi.toIntOrNull()?.coerceAtLeast(1) ?: 1
                        onSaveSkt(product, selectedDateMillis, count)
                        Toast.makeText(context, "SKT eklendi ($count adet)", Toast.LENGTH_SHORT).show()
                        hasAddedBatchInSession = true
                        lastSavedDateMillis = selectedDateMillis
                        lastSavedAdetStr = "1"
                        stokAdedi = "1"
                        isSaving = false
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("submit_add_skt_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TurquoisePrimary.copy(alpha = 0.14f),
                        contentColor = TurquoiseDark
                    ),
                    border = BorderStroke(1.dp, TurquoiseDark.copy(alpha = 0.35f)),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Ekle",
                        tint = TurquoiseDark,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Ekle",
                        fontWeight = FontWeight.ExtraBold,
                        color = TurquoiseDark,
                        fontSize = 14.sp
                    )
                }
            }

            Button(
                onClick = {
                    if (isSaving) return@Button
                    isSaving = true
                    val isAlreadyCommitted = hasAddedBatchInSession &&
                        (lastSavedDateMillis == selectedDateMillis) &&
                        (lastSavedAdetStr == stokAdedi)
                    if (!isAlreadyCommitted) {
                        val count = if (isEditMode) {
                            stokAdedi.toIntOrNull()?.coerceAtLeast(0) ?: 0
                        } else {
                            stokAdedi.toIntOrNull()?.coerceAtLeast(1) ?: 1
                        }
                        onSaveSkt(product, selectedDateMillis, count)
                        val msg = if (isEditMode) "SKT güncellendi ($count adet)" else "Kaydedildi"
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Kaydedildi", Toast.LENGTH_SHORT).show()
                    }
                    onDismiss()
                },
                enabled = !isSaving,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("save_and_close_skt_button"),
                colors = ButtonDefaults.buttonColors(containerColor = TurquoiseDark),
                contentPadding = PaddingValues(horizontal = 12.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Kaydet",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Kaydet",
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    fontSize = 14.sp
                )
            }
        }
    }
}
