package com.example.ui.screens.adetsel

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.ui.theme.ExpiredRedContainer
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.NormalGreenContainer
import com.example.ui.theme.NormalGreenDark
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.theme.WarningBlueContainer
import com.example.ui.theme.WarningBlueDark

/**
 * ADETSEL SAYIM DIALOG
 * Supports both editing the shelf counted quantity (0 included) and
 * completing/updating count status (Tam / Eksik / Fazla).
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

    LaunchedEffect(kayit.id, kayit.sayilanAdet, initialMode, isEditCountOnly) {
        sayilanText = kayit.sayilanAdet.coerceAtLeast(0).toString()
        selectedSonuc = if (kayit.yapildiMi && kayit.sayimSonucu.isNotBlank()) kayit.sayimSonucu else initialMode
        val absFark = kotlin.math.abs(kayit.farkAdet)
        discrepancyText = when {
            kayit.yapildiMi && kayit.sayimSonucu != "TAM" -> maxOf(1, absFark).toString()
            initialMode == "TAM" -> "0"
            else -> "1"
        }
        notlar = kayit.notlar
    }

    fun adjustSayilan(delta: Int) {
        val current = editedSayilanAdet
        val next = maxOf(0, current + delta)
        sayilanText = next.toString()
    }

    fun adjustDiscrepancy(delta: Int) {
        val current = discrepancyNumber
        val next = maxOf(1, current + delta)
        discrepancyText = next.toString()
    }

    val showStatusSection = !isEditCountOnly || kayit.yapildiMi
    val headerTitle = when {
        isEditCountOnly && !kayit.yapildiMi -> "Sayılan Adedi Düzenle"
        kayit.yapildiMi -> "Sayım Kaydını Düzenle"
        else -> "Adetsel Sayım"
    }

    com.example.ui.components.AppBottomSheetWrapper(
        onDismissRequest = onDismiss
    ) { _ ->
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = TurquoisePrimary.copy(alpha = 0.15f),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = null,
                            tint = TurquoiseDark,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = headerTitle,
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    color = TurquoiseDark
                )
            }

            IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Kapat",
                    tint = Slate500,
                    modifier = Modifier.size(18.dp)
                )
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
                color = Color(0xFFF8FAFC),
                modifier = Modifier.fillMaxWidth()
            ) {
                val resolvedName = remember(kayit, allProducts) {
                    resolveAdetselDisplayName(kayit, allProducts)
                }
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = resolvedName,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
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
                            color = Slate500,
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
                            color = TurquoiseDark,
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
                        color = Slate500,
                        letterSpacing = 0.5.sp
                    )
                    if (editedSayilanAdet > 0) {
                        Text(
                            text = "Sıfırla (0)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TurquoiseDark,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { sayilanText = "0" }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFF1F5F9),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { adjustSayilan(-1) }
                            .testTag("sayim_qty_minus_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "Adedi Azalt",
                                tint = Slate700,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = TurquoiseLight.copy(alpha = 0.16f),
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
                                    color = TurquoiseDark
                                ),
                                cursorBrush = SolidColor(TurquoiseDark),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sayim_qty_input")
                            )
                            if (sayilanText.isEmpty()) {
                                Text(
                                    text = "0",
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TurquoiseDark.copy(alpha = 0.4f),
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
                                contentDescription = "Adedi Artır",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            if (showStatusSection) {
                Text(
                    text = "DURUM SEÇİN",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate500,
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
                        color = NormalGreenContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = NormalGreenDark,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Raf Adedi: $editedSayilanAdet (Tam)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = NormalGreenDark
                                )
                                Text(
                                    text = "Ürün raftaki $editedSayilanAdet adet ile kaydedilecek.",
                                    fontSize = 11.sp,
                                    color = Slate700
                                )
                            }
                        }
                    }
                } else {
                    val isEksik = selectedSonuc == "EKSIK"
                    val activeColor = if (isEksik) ExpiredRedDark else WarningBlueDark
                    val activeContainer = if (isEksik) ExpiredRedContainer.copy(alpha = 0.25f) else WarningBlueContainer.copy(alpha = 0.25f)

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (isEksik) "KAÇ ADET EKSİK?" else "KAÇ ADET FAZLA?",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = activeColor,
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
                                color = Color(0xFFF1F5F9),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { adjustDiscrepancy(-1) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Remove,
                                        contentDescription = "Azalt",
                                        tint = Slate700,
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
                                            color = activeColor
                                        ),
                                        cursorBrush = SolidColor(activeColor),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(focusRequester)
                                    )
                                    if (discrepancyText.isEmpty()) {
                                        Text(
                                            text = "0",
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = activeColor.copy(alpha = 0.4f),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = activeColor,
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
                placeholder = { Text("Açıklama / Not (isteğe bağlı)...", fontSize = 11.5.sp, color = Slate500) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                textStyle = TextStyle(fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TurquoisePrimary,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color(0xFFF8FAFC),
                    unfocusedContainerColor = Color(0xFFF8FAFC)
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Action Buttons (Vazgeç & Kaydet)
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
                    .height(46.dp),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFF1F5F9)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Vazgeç", color = Slate700, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            val isQuantityOnlySave = isEditCountOnly && !kayit.yapildiMi && onSaveQuantityOnly != null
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
                    .weight(1.25f)
                    .height(46.dp)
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
                Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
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
        color = if (isSelected) activeBg else Color(0xFFF8FAFC),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Black,
                color = if (isSelected) Color.White else Slate900
            )
            Text(
                text = subLabel,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                color = if (isSelected) Color.White.copy(alpha = 0.85f) else Slate500
            )
        }
    }
}
