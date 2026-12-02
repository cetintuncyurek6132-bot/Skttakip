package com.example.ui.screens.adetsel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AdetselKayit
import com.example.data.Product
import com.example.ui.theme.ExpiredRedBorder
import com.example.ui.theme.ExpiredRedContainer
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.NormalGreenBorder
import com.example.ui.theme.NormalGreenContainer
import com.example.ui.theme.NormalGreenDark
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.theme.WarningBlueBorder
import com.example.ui.theme.WarningBlueContainer
import com.example.ui.theme.WarningBlueDark

/**
 * ADETSEL SAYIM DIALOG
 * Direct difference entry: Tam (0) / Eksik (-X) / Fazla (+X)
 */
import androidx.compose.material3.ExperimentalMaterial3Api

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdetselSayimDialog(
    kayit: AdetselKayit,
    allProducts: List<Product> = emptyList(),
    initialMode: String = "TAM",
    onDismiss: () -> Unit,
    onSave: (sonuc: String, fark: Int, notlar: String) -> Unit
) {
    var selectedSonuc by remember { mutableStateOf(initialMode) } // "TAM", "EKSIK", "FAZLA"
    var discrepancyText by remember { mutableStateOf(if (initialMode == "TAM") "0" else "1") }
    var notlar by remember { mutableStateOf("") }

    val discrepancyNumber = remember(discrepancyText) {
        discrepancyText.trim().toIntOrNull() ?: 0
    }

    val calculatedFark = remember(selectedSonuc, discrepancyNumber) {
        when (selectedSonuc) {
            "TAM" -> 0
            "EKSIK" -> -discrepancyNumber
            "FAZLA" -> discrepancyNumber
            else -> 0
        }
    }

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(kayit, initialMode) {
        selectedSonuc = initialMode
        discrepancyText = if (initialMode == "TAM") "0" else "1"
        notlar = ""
    }

    fun adjustDiscrepancy(delta: Int) {
        val current = discrepancyNumber
        val next = maxOf(1, current + delta)
        discrepancyText = next.toString()
    }

    com.example.ui.components.AppBottomSheetWrapper(
        onDismissRequest = onDismiss
    ) { dismissSheet ->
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
                            text = "Adetsel Sayım",
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            color = TurquoiseDark
                        )
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Kapat", tint = Slate500, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // FORM İÇERİĞİ (Ezilmeyi önleyen kaydırılabilir gövde)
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
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF8FAFC),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                    val resolvedName = remember(kayit, allProducts) {
                        resolveAdetselDisplayName(kayit, allProducts)
                    }
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = resolvedName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Kod: ${kayit.getDisplayCode()}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Slate500,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Raf: ${kayit.sayilanAdet}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TurquoiseDark,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // DURUM SEÇİMİ (TAM / EKSİK / FAZLA)
                Text(
                    text = "DURUM SEÇİN",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate500,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 1. TAM (FARK: 0) - Doğrudan TAM olarak kaydedip taşır
                    StatusSelectionPill(
                        label = "Tam",
                        subLabel = "0 Fark",
                        isSelected = selectedSonuc == "TAM",
                        activeBg = NormalGreenDark,
                        onClick = {
                            selectedSonuc = "TAM"
                            discrepancyText = "0"
                            onSave("TAM", 0, notlar)
                        },
                        modifier = Modifier.weight(1f)
                    )

                    // 2. EKSİK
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

                    // 3. FAZLA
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

                Spacer(modifier = Modifier.height(12.dp))

                // DİNAMİK FARK GİRİŞİ ALANI
                if (selectedSonuc == "TAM") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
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
                                    text = if (kayit.sayilanAdet > 0) "Sayıldı (${kayit.sayilanAdet} Adet)" else "Tam (0 Fark)",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp,
                                    color = NormalGreenDark
                                )
                                Text(
                                    text = if (kayit.sayilanAdet > 0) "Ürün raftaki ${kayit.sayilanAdet} adet ile sayıldı olarak işaretlenecek." else "Sayımda eksik veya fazla adet bulunmuyor (Tam).",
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
                    val activeBorder = if (isEksik) ExpiredRedBorder else WarningBlueBorder

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (isEksik) "KAÇ ADET EKSİK?" else "KAÇ ADET FAZLA?",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = activeColor,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Minus Button (-1)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFFF1F5F9),
                                modifier = Modifier
                                    .size(48.dp)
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

                            // Sayı Giriş Alanı - Geniş, ferah ve persistent (klavye açılıp kapanmasını önler)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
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
                                            val digits = input.filter { it.isDigit() }
                                            discrepancyText = digits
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

                            // Plus Button (+1)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = activeColor,
                                modifier = Modifier
                                    .size(48.dp)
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

                Spacer(modifier = Modifier.height(10.dp))

                // Not Alanı (İsteğe Bağlı)
                OutlinedTextField(
                    value = notlar,
                    onValueChange = { notlar = it },
                    placeholder = { Text("Açıklama / Not (isteğe bağlı)...", fontSize = 11.5.sp, color = Slate500) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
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
                            .height(44.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF1F5F9)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Vazgeç", color = Slate700, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }

                    Button(
                        onClick = {
                            val finalFark = when (selectedSonuc) {
                                "TAM" -> 0
                                "EKSIK" -> -maxOf(1, discrepancyNumber)
                                "FAZLA" -> maxOf(1, discrepancyNumber)
                                else -> 0
                            }
                            onSave(selectedSonuc, finalFark, notlar)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when (selectedSonuc) {
                                "EKSIK" -> ExpiredRedDark
                                "FAZLA" -> WarningBlueDark
                                else -> NormalGreenDark
                            }
                        )
                    ) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when (selectedSonuc) {
                                "EKSIK" -> "Eksik Kaydet"
                                "FAZLA" -> "Fazla Kaydet"
                                else -> if (kayit.sayilanAdet > 0) "Sayıldı Olarak Kaydet" else "Tam Kaydet"
                            },
                            fontWeight = FontWeight.Black,
                            fontSize = 12.5.sp,
                            color = Color.White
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
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        color = if (isSelected) activeBg else Color(0xFFF8FAFC),
        shape = RoundedCornerShape(16.dp)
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
