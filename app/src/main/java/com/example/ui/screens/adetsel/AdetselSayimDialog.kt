package com.example.ui.screens.adetsel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdetselKayit
import com.example.data.Product
import com.example.ui.theme.ExpiredRedBorder
import com.example.ui.theme.ExpiredRedContainer
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.NormalGreenBorder
import com.example.ui.theme.NormalGreenContainer
import com.example.ui.theme.NormalGreenDark
import com.example.ui.theme.TurquoiseContainer
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.theme.WarningBlueBorder
import com.example.ui.theme.WarningBlueContainer
import com.example.ui.theme.WarningBlueDark

/**
 * ADETSEL SAYIM DIALOG
 * Raftaki adedi düzenlemeyi (0 dahil, +1/+5/+10 hızlı artırma), not eklemeyi
 * ve tek pencereden "Sayımı Tamamla" (Tam / Eksik / Fazla) seçimini destekler.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdetselSayimDialog(
    kayit: AdetselKayit,
    allProducts: List<Product> = emptyList(),
    initialMode: String = "TAM",
    isEditCountOnly: Boolean = false,
    onDismiss: () -> Unit,
    onSaveQuantityOnly: ((newSayilanAdet: Int, notlar: String) -> Unit)? = null,
    onSave: (sonuc: String, fark: Int, sayilanAdet: Int, notlar: String) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val accentTint = if (isDark) TurquoiseLight else TurquoiseDark

    val initialStatus = remember(kayit.id, kayit.yapildiMi, kayit.sayimSonucu, initialMode) {
        if (kayit.yapildiMi && kayit.sayimSonucu.isNotBlank()) kayit.sayimSonucu else initialMode
    }
    val initialDiscrepancy = remember(kayit.id, kayit.yapildiMi, kayit.sayimSonucu, kayit.farkAdet, initialMode) {
        val absFark = kotlin.math.abs(kayit.farkAdet)
        when {
            kayit.yapildiMi && kayit.sayimSonucu != "TAM" -> maxOf(1, absFark).toString()
            initialMode == "TAM" -> "0"
            else -> "1"
        }
    }

    var sayilanText by remember(kayit.id, kayit.sayilanAdet) {
        mutableStateOf(kayit.sayilanAdet.coerceAtLeast(0).toString())
    }
    var completeInSameStep by remember(kayit.id, isEditCountOnly) {
        mutableStateOf(!isEditCountOnly || kayit.yapildiMi)
    }
    var selectedSonuc by remember(kayit.id, initialStatus) { mutableStateOf(initialStatus) }
    var discrepancyText by remember(kayit.id, initialDiscrepancy) { mutableStateOf(initialDiscrepancy) }
    var notlar by remember(kayit.id, kayit.notlar) { mutableStateOf(kayit.notlar) }

    val editedSayilanAdet = remember(sayilanText) {
        sayilanText.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
    }
    val discrepancyNumber = remember(discrepancyText) {
        discrepancyText.trim().toIntOrNull() ?: 0
    }

    val focusRequester = remember { FocusRequester() }

    fun adjustSayilan(delta: Int) {
        val next = maxOf(0, editedSayilanAdet + delta)
        sayilanText = next.toString()
    }

    fun adjustDiscrepancy(delta: Int) {
        val next = maxOf(1, discrepancyNumber + delta)
        discrepancyText = next.toString()
    }

    val showStatusSection = completeInSameStep || kayit.yapildiMi
    val headerTitle = when {
        kayit.yapildiMi -> "Sayım Kaydını Düzenle"
        isEditCountOnly && !completeInSameStep -> "Sayılan Adedi Düzenle"
        else -> "Adetsel Sayım"
    }

    val cardVariantBg = MaterialTheme.colorScheme.surfaceVariant
    val subtleText = MaterialTheme.colorScheme.onSurfaceVariant

    com.example.ui.components.AppBottomSheetWrapper(
        onDismissRequest = onDismiss
    ) { _ ->
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = TurquoisePrimary.copy(alpha = 0.16f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = null,
                            tint = accentTint,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = headerTitle,
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    color = accentTint
                )
            }

            IconButton(onClick = onDismiss) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(cardVariantBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Kapat",
                        tint = subtleText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Scrollable Body
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Product Info Box
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cardVariantBg.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                val resolvedName = remember(kayit, allProducts) {
                    resolveAdetselDisplayName(kayit, allProducts)
                }
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = resolvedName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "KOD: ${kayit.getDisplayCode()}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = subtleText,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Mevcut Raf: ${kayit.sayilanAdet}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentTint,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // RAFTAKİ SAYILAN ADET (- / + ve Klavye Girişi, 0 dahil)
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RAFTAKİ SAYILAN ADET",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = subtleText,
                        letterSpacing = 0.5.sp
                    )
                    if (editedSayilanAdet > 0) {
                        Text(
                            text = "Sıfırla (0)",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentTint,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { sayilanText = "0" }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cardVariantBg,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { adjustSayilan(-1) }
                            .testTag("sayim_qty_minus_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "Azalt",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDark) TurquoiseContainer.copy(alpha = 0.45f) else TurquoiseLight.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicTextField(
                                value = sayilanText,
                                onValueChange = { input ->
                                    val digits = input.filter { it.isDigit() }
                                    sayilanText = if (digits.length > 1) digits.trimStart('0').ifEmpty { "0" } else digits
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = TextStyle(
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.Black,
                                    textAlign = TextAlign.Center,
                                    color = accentTint
                                ),
                                cursorBrush = SolidColor(accentTint),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sayim_qty_input")
                            )
                            if (sayilanText.isEmpty()) {
                                Text(
                                    text = "0",
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentTint.copy(alpha = 0.4f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = TurquoiseDark,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { adjustSayilan(1) }
                            .testTag("sayim_qty_plus_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Artır",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Hızlı adet ekleme butonları (+1, +5, +10, +24)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1, 5, 10, 24).forEach { step ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = cardVariantBg.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .height(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { adjustSayilan(step) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "+$step",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentTint
                                )
                            }
                        }
                    }
                }
            }

            // İsteğe bağlı tek adımda tamamlama anahtarı (Sadece Raf adedi düzenlenirken göster)
            if (isEditCountOnly && !kayit.yapildiMi && onSaveQuantityOnly != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cardVariantBg.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { completeInSameStep = !completeInSameStep }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sayımı Şimdi Tamamla",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Adetle birlikte 'Yapıldı' sekmesine taşı",
                                fontSize = 11.sp,
                                color = subtleText
                            )
                        }
                        Switch(
                            checked = completeInSameStep,
                            onCheckedChange = { completeInSameStep = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = TurquoiseDark)
                        )
                    }
                }
            }

            if (showStatusSection) {
                Text(
                    text = "DURUM SEÇİN",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = subtleText,
                    letterSpacing = 0.5.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusSelectionPill(
                        label = "Tam",
                        subLabel = "0 Fark",
                        isSelected = selectedSonuc == "TAM",
                        activeBg = NormalGreenDark,
                        onClick = {
                            selectedSonuc = "TAM"
                            discrepancyText = "0"
                        },
                        modifier = Modifier.weight(1f)
                    )

                    StatusSelectionPill(
                        label = "Eksik",
                        subLabel = "Eksik Var (-)",
                        isSelected = selectedSonuc == "EKSIK",
                        activeBg = ExpiredRedDark,
                        onClick = {
                            selectedSonuc = "EKSIK"
                            if (discrepancyNumber == 0) discrepancyText = "1"
                        },
                        modifier = Modifier.weight(1f)
                    )

                    StatusSelectionPill(
                        label = "Fazla",
                        subLabel = "Fazla Var (+)",
                        isSelected = selectedSonuc == "FAZLA",
                        activeBg = WarningBlueDark,
                        onClick = {
                            selectedSonuc = "FAZLA"
                            if (discrepancyNumber == 0) discrepancyText = "1"
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (selectedSonuc == "TAM") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDark) NormalGreenDark.copy(alpha = 0.25f) else NormalGreenContainer,
                        border = BorderStroke(1.dp, NormalGreenBorder.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (isDark) NormalGreenBorder else NormalGreenDark,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Raf Adedi: $editedSayilanAdet (Tam)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (isDark) NormalGreenBorder else NormalGreenDark
                                )
                                Text(
                                    text = "Ürün raftaki $editedSayilanAdet adet ile kaydedilecek.",
                                    fontSize = 11.sp,
                                    color = subtleText
                                )
                            }
                        }
                    }
                } else {
                    val isEksik = selectedSonuc == "EKSIK"
                    val activeBg = if (isEksik) ExpiredRedDark else WarningBlueDark
                    val activeText = if (isDark) {
                        if (isEksik) ExpiredRedBorder else WarningBlueBorder
                    } else {
                        activeBg
                    }
                    val activeContainer = if (isDark) {
                        activeBg.copy(alpha = 0.25f)
                    } else if (isEksik) {
                        ExpiredRedContainer.copy(alpha = 0.35f)
                    } else {
                        WarningBlueContainer.copy(alpha = 0.35f)
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (isEksik) "KAÇ ADET EKSİK?" else "KAÇ ADET FAZLA?",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = activeText,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = cardVariantBg,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { adjustDiscrepancy(-1) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Remove,
                                        contentDescription = "Azalt",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = activeContainer,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicTextField(
                                        value = discrepancyText,
                                        onValueChange = { input ->
                                            discrepancyText = input.filter { it.isDigit() }
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        textStyle = TextStyle(
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Black,
                                            textAlign = TextAlign.Center,
                                            color = activeText
                                        ),
                                        cursorBrush = SolidColor(activeText),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(focusRequester)
                                    )
                                    if (discrepancyText.isEmpty()) {
                                        Text(
                                            text = "0",
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = activeText.copy(alpha = 0.4f),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = activeBg,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { adjustDiscrepancy(1) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Artır",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Not Alanı (İsteğe Bağlı)
            OutlinedTextField(
                value = notlar,
                onValueChange = { notlar = it },
                placeholder = { Text("Açıklama / Not (isteğe bağlı)...", fontSize = 12.sp, color = subtleText) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                textStyle = TextStyle(fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurface),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TurquoisePrimary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                    focusedContainerColor = cardVariantBg.copy(alpha = 0.45f),
                    unfocusedContainerColor = cardVariantBg.copy(alpha = 0.45f)
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Action Buttons (Vazgeç & Kaydet - 48dp yükseklik)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = onDismiss,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                color = cardVariantBg
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Vazgeç",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            val isQuantityOnlySave = isEditCountOnly && !kayit.yapildiMi && !completeInSameStep && onSaveQuantityOnly != null
            Button(
                onClick = {
                    if (isQuantityOnlySave) {
                        onSaveQuantityOnly?.invoke(editedSayilanAdet, notlar)
                    } else {
                        val finalFark = when (selectedSonuc) {
                            "TAM" -> 0
                            "EKSIK" -> -maxOf(1, discrepancyNumber)
                            "FAZLA" -> maxOf(1, discrepancyNumber)
                            else -> 0
                        }
                        onSave(selectedSonuc, finalFark, editedSayilanAdet, notlar)
                    }
                },
                modifier = Modifier
                    .weight(1.3f)
                    .height(48.dp)
                    .testTag("sayim_dialog_save_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        isQuantityOnlySave -> TurquoiseDark
                        selectedSonuc == "EKSIK" -> ExpiredRedDark
                        selectedSonuc == "FAZLA" -> WarningBlueDark
                        else -> NormalGreenDark
                    }
                )
            ) {
                Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = when {
                        isQuantityOnlySave -> "Adedi Güncelle"
                        kayit.yapildiMi -> "Güncelle"
                        selectedSonuc == "EKSIK" -> "Eksik Kaydet"
                        selectedSonuc == "FAZLA" -> "Fazla Kaydet"
                        else -> "Sayıldı Kaydet"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun StatusSelectionPill(
    label: String,
    subLabel: String,
    isSelected: Boolean,
    activeBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        color = if (isSelected) activeBg else MaterialTheme.colorScheme.surfaceVariant,
        border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subLabel,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (isSelected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
