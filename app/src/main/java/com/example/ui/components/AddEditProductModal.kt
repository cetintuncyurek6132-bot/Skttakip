package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Product
import com.example.data.parseShelfQrPayload
import com.example.ui.screens.ProductNameOcrScannerDialog
import com.example.ui.theme.AppFontFamily
import com.example.ui.theme.ExpiredRedContainer
import com.example.ui.theme.ExpiredRedDark
import com.example.ui.theme.Slate50
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoisePrimary
import com.example.util.ProductDataHealer
import com.example.util.TurkishFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditProductModal(
    product: Product?,
    prefilledBarcode: String,
    onDismiss: () -> Unit,
    onSave: (
        barkod: String,
        urunKodu: String,
        urunAdi: String,
        kategori: String,
        sktTarihi: Long,
        stokAdedi: Int,
        fiyat: Double?,
        isImportant: Boolean
    ) -> Unit,
    onDelete: ((Product) -> Unit)? = null
) {
    val context = LocalContext.current
    val parsedPrefill = remember(prefilledBarcode) {
        if (prefilledBarcode.isNotBlank()) parseShelfQrPayload(prefilledBarcode) else null
    }

    val healedProduct = remember(product) {
        product?.let { ProductDataHealer.autoHealProduct(it) }
    }

    var barkod by remember(product, prefilledBarcode) {
        mutableStateOf(
            healedProduct?.barkod ?: parsedPrefill?.barcode?.ifEmpty { null } ?: prefilledBarcode
        )
    }
    var urunKodu by remember(product, prefilledBarcode) {
        mutableStateOf(
            healedProduct?.urunKodu ?: (
                if (parsedPrefill?.isShelfQr == true &&
                    !parsedPrefill.productCode.isNullOrBlank() &&
                    parsedPrefill.productCode != parsedPrefill.barcode
                ) {
                    parsedPrefill.productCode
                } else {
                    ""
                }
            )
        )
    }
    var urunAdi by remember(product, prefilledBarcode) {
        mutableStateOf(healedProduct?.urunAdi ?: parsedPrefill?.productName ?: "")
    }
    val initialCategory = remember(healedProduct, parsedPrefill) {
        if (healedProduct != null) {
            com.example.util.CategoryClassifier.classify(healedProduct.urunAdi, healedProduct.kategori)
        } else if (!parsedPrefill?.productName.isNullOrBlank()) {
            com.example.util.CategoryClassifier.classify(parsedPrefill!!.productName)
        } else {
            "Gıda"
        }
    }
    var kategori by remember(product, prefilledBarcode) { mutableStateOf(initialCategory) }
    var userOverrodeCategory by remember(product, prefilledBarcode) { mutableStateOf(false) }
    var fiyatText by remember(product, prefilledBarcode) {
        mutableStateOf(
            healedProduct?.fiyat?.let { f ->
                if (f % 1.0 == 0.0) f.toInt().toString() else f.toString()
            } ?: parsedPrefill?.price?.let { f ->
                if (f % 1.0 == 0.0) f.toInt().toString() else f.toString()
            } ?: ""
        )
    }
    var isImportant by remember(product, prefilledBarcode) {
        mutableStateOf(healedProduct?.isImportant ?: false)
    }

    val categories = listOf("Dolap", "Gıda")
    var expandedCategoryMenu by remember { mutableStateOf(false) }

    var showFullQrScanner by remember { mutableStateOf(false) }
    var showProductNameOcrScanner by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(product, prefilledBarcode) {
        if (product != null) {
            val healed = ProductDataHealer.autoHealProduct(product)
            barkod = healed.barkod
            urunKodu = healed.urunKodu
            urunAdi = healed.urunAdi
            kategori = if (healed.kategori.isNotBlank()) {
                healed.kategori
            } else {
                com.example.util.CategoryClassifier.classifyCategory(healed.urunAdi)
            }
            userOverrodeCategory = false
            fiyatText = healed.fiyat?.let { f ->
                if (f % 1.0 == 0.0) f.toInt().toString() else f.toString()
            } ?: ""
            isImportant = healed.isImportant
        } else if (prefilledBarcode.isNotBlank()) {
            val parsed = parseShelfQrPayload(prefilledBarcode)
            if (parsed.barcode.isNotBlank()) barkod = parsed.barcode
            urunKodu = if (parsed.isShelfQr && !parsed.productCode.isNullOrBlank() && parsed.productCode != parsed.barcode) {
                parsed.productCode
            } else {
                ""
            }
            if (!parsed.productName.isNullOrBlank()) {
                urunAdi = parsed.productName
                kategori = com.example.util.CategoryClassifier.classify(parsed.productName)
                userOverrodeCategory = false
            }
            if (parsed.price != null && parsed.price > 0.0) {
                fiyatText = if (parsed.price % 1.0 == 0.0) parsed.price.toInt().toString() else parsed.price.toString()
            }
        } else {
            barkod = ""
            urunKodu = ""
            urunAdi = ""
            kategori = "Gıda"
            userOverrodeCategory = false
            fiyatText = ""
            isImportant = false
        }
    }

    if (showFullQrScanner) {
        PriceQrScannerDialog(
            expectedBarcode = if (product != null) (product.barkod.ifBlank { barkod.trim() }) else "",
            expectedProductCode = if (product != null) (product.urunKodu.ifBlank { urunKodu.trim() }) else "",
            expectedProductName = product?.urunAdi ?: urunAdi.trim(),
            onDismiss = { showFullQrScanner = false },
            onPriceScanned = { scannedPrice, rawQr ->
                val shelfData = parseShelfQrPayload(rawQr)
                if (shelfData.barcode.isNotBlank()) {
                    barkod = shelfData.barcode
                }
                if (!shelfData.productCode.isNullOrBlank()) {
                    urunKodu = shelfData.productCode
                }
                val finalPrice = shelfData.price ?: scannedPrice
                if (finalPrice > 0.0) {
                    fiyatText = if (finalPrice % 1.0 == 0.0) finalPrice.toInt().toString() else finalPrice.toString()
                }
                if (!shelfData.productName.isNullOrBlank()) {
                    urunAdi = shelfData.productName
                    kategori = com.example.util.CategoryClassifier.classify(shelfData.productName)
                    userOverrodeCategory = false
                }
                Toast.makeText(context, "Raf etiketi okundu", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showProductNameOcrScanner) {
        ProductNameOcrScannerDialog(
            onDismiss = { showProductNameOcrScanner = false },
            onProductNameDetected = { detectedName ->
                val formatted = detectedName.uppercase(TurkishFormat.LOCALE)
                urunAdi = formatted
                kategori = com.example.util.CategoryClassifier.classifyCategory(formatted)
                userOverrodeCategory = false
                showProductNameOcrScanner = false
                Toast.makeText(context, "Yazı okundu: $formatted", Toast.LENGTH_SHORT).show()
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
                            imageVector = if (product != null) Icons.Outlined.Edit else Icons.Outlined.AddBox,
                            contentDescription = null,
                            tint = TurquoiseDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (product != null) "Ürünü Düzenle" else "Yeni Ürün Ekle",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Ürün kartı, reyon ve fiyat bilgileri",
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

        // Scrollable Form Body
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Quick QR Autofill Button
            Surface(
                onClick = { showFullQrScanner = true },
                shape = RoundedCornerShape(12.dp),
                color = TurquoisePrimary.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, TurquoiseDark.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("scan_qr_label_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.QrCodeScanner,
                        contentDescription = "Raf Etiketi Oku",
                        tint = TurquoiseDark,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Raf Etiketi (QR) ile Doldur",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TurquoiseDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Section 1: Kimlik & Tanım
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
                        text = "Kimlik ve Tanım",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TurquoiseDark
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModernProductInputField(
                            label = "Barkod",
                            value = barkod,
                            onValueChange = { barkod = it },
                            placeholder = "869...",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            inputTestTag = "input_barkod",
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )

                        ModernProductInputField(
                            label = "Ürün Kodu",
                            value = urunKodu,
                            onValueChange = { urunKodu = it },
                            placeholder = "Örn: 1300...",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    ModernProductInputField(
                        label = "Ürün Adı",
                        value = urunAdi,
                        onValueChange = {
                            val formatted = it.uppercase(TurkishFormat.LOCALE)
                            urunAdi = formatted
                            if (!userOverrodeCategory && formatted.isNotBlank()) {
                                kategori = com.example.util.CategoryClassifier.classifyCategory(formatted)
                            }
                        },
                        placeholder = "Örn: KLASİK PEYNİR 350G",
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters
                        ),
                        inputTestTag = "input_urun_adi",
                        isDark = isDark,
                        trailingContent = {
                            IconButton(
                                onClick = { showProductNameOcrScanner = true },
                                modifier = Modifier.testTag("scan_product_name_ocr_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CameraAlt,
                                    contentDescription = "Yazı Oku",
                                    tint = TurquoiseDark,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Section 2: Reyon & Fiyat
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
                        text = "Reyon ve Fiyat",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TurquoiseDark
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Reyon",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 2.dp, bottom = 5.dp)
                            )
                            Box(modifier = Modifier.fillMaxWidth()) {
                                val fieldShape = RoundedCornerShape(12.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .clip(fieldShape)
                                        .background(if (isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f) else Slate50)
                                        .border(
                                            width = if (expandedCategoryMenu) 1.5.dp else 1.dp,
                                            color = if (expandedCategoryMenu) TurquoiseDark else MaterialTheme.colorScheme.outlineVariant,
                                            shape = fieldShape
                                        )
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = ripple(bounded = true, color = TurquoiseDark)
                                        ) { expandedCategoryMenu = true }
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = kategori,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = "Reyon Seç",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                DropdownMenu(
                                    expanded = expandedCategoryMenu,
                                    onDismissRequest = { expandedCategoryMenu = false },
                                    containerColor = cardBg,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    categories.forEach { cat ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = cat,
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            onClick = {
                                                kategori = cat
                                                userOverrodeCategory = true
                                                expandedCategoryMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        ModernProductInputField(
                            label = "Fiyat (₺)",
                            value = fiyatText,
                            onValueChange = { fiyatText = it },
                            placeholder = "0.00",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            inputTestTag = "input_fiyat",
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Section 3: Priority Toggle Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cardBg,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isImportant) Color(0xFFFEF3C7) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isImportant) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                    contentDescription = null,
                                    tint = if (isImportant) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Önemli Ürün",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Ana sayfada öncelikli takip edilir",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Switch(
                        checked = isImportant,
                        onCheckedChange = { isImportant = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = TurquoiseDark,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = MaterialTheme.colorScheme.outlineVariant,
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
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
            if (product != null && onDelete != null) {
                Button(
                    onClick = {
                        if (isSaving) return@Button
                        isSaving = true
                        onDelete(product)
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpiredRedContainer,
                        contentColor = ExpiredRedDark
                    ),
                    border = BorderStroke(1.dp, ExpiredRedDark.copy(alpha = 0.25f)),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(0.36f)
                        .height(50.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Sil",
                        tint = ExpiredRedDark,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Sil",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp,
                        color = ExpiredRedDark,
                        maxLines = 1
                    )
                }
            }

            Button(
                onClick = {
                    if (isSaving) return@Button
                    val enteredName = urunAdi.trim()
                    val enteredBarkod = barkod.trim()
                    val enteredCode = urunKodu.trim()
                    val enteredCategory = kategori.trim()

                    val trimmedFiyat = fiyatText.trim().replace(',', '.')
                    val validFiyat = if (trimmedFiyat.isNotBlank()) {
                        trimmedFiyat.toDoubleOrNull()?.takeIf { it > 0.0 }?.let { parsedDouble ->
                            (Math.round(parsedDouble * 100.0) / 100.0)
                        }
                    } else {
                        null
                    }

                    val candidate = Product(
                        id = product?.id ?: 0,
                        barkod = enteredBarkod.ifBlank {
                            if (enteredCode.isNotBlank()) "2500$enteredCode"
                            else "NO_BARCODE_${(enteredName + enteredCode).hashCode().toString().replace("-", "N")}"
                        },
                        urunKodu = enteredCode,
                        urunAdi = enteredName,
                        kategori = enteredCategory,
                        sktTarihi = product?.sktTarihi ?: 0L,
                        stokAdedi = product?.stokAdedi ?: 0,
                        fiyat = validFiyat,
                        isImportant = isImportant
                    )
                    val finalHealed = ProductDataHealer.autoHealProduct(candidate)

                    if (finalHealed.urunAdi.isNotBlank()) {
                        isSaving = true
                        onSave(
                            finalHealed.barkod,
                            finalHealed.urunKodu,
                            finalHealed.urunAdi,
                            finalHealed.kategori,
                            finalHealed.sktTarihi,
                            finalHealed.stokAdedi,
                            finalHealed.fiyat,
                            finalHealed.isImportant
                        )
                    } else {
                        Toast.makeText(context, "Lütfen ürün adını girin", Toast.LENGTH_SHORT).show()
                    }
                },
                enabled = !isSaving,
                modifier = Modifier
                    .weight(if (product != null && onDelete != null) 0.64f else 1f)
                    .height(50.dp)
                    .testTag("save_product_button"),
                colors = ButtonDefaults.buttonColors(containerColor = TurquoiseDark),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (product != null) "Güncelle" else "Kaydet",
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun ModernProductInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    inputTestTag: String? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    var isFocused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val boxShape = RoundedCornerShape(12.dp)

    Column(modifier = modifier) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (isFocused) TurquoiseDark else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 2.dp, bottom = 5.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(boxShape)
                .background(if (isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f) else Slate50)
                .border(
                    width = if (isFocused) 1.5.dp else 1.dp,
                    color = if (isFocused) TurquoiseDark else MaterialTheme.colorScheme.outlineVariant,
                    shape = boxShape
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    focusRequester.requestFocus()
                }
                .padding(start = 12.dp, end = if (trailingContent != null) 2.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    keyboardOptions = keyboardOptions,
                    cursorBrush = SolidColor(TurquoiseDark),
                    textStyle = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { isFocused = it.isFocused }
                        .then(
                            if (inputTestTag != null) Modifier.testTag(inputTestTag) else Modifier
                        )
                )
            }

            if (trailingContent != null) {
                trailingContent()
            }
        }
    }
}
