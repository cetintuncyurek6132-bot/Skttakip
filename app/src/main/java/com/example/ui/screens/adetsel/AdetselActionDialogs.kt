package com.example.ui.screens.adetsel

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdetselKayit
import com.example.data.Product
import com.example.data.getDisplayName
import com.example.ui.components.ModuleExportDialog
import com.example.ui.theme.ExpiredRed
import com.example.ui.theme.TurquoiseDark
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.TurquoisePrimary
import com.example.util.BackupExportHelper

@Composable
fun AdetselAddProductConfirmDialog(
    product: Product,
    allProducts: List<Product>,
    onConfirm: (Product) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val accentTint = if (isDark) TurquoiseLight else TurquoiseDark

    val systemStock = remember(product, allProducts) {
        val matchingStock = allProducts.filter {
            !it.isDeleted && (
                (it.barkod.isNotBlank() && !it.barkod.startsWith("NO_BARCODE_") && barcodeEqualsNormalized(it.barkod, product.barkod)) ||
                    (it.urunKodu.isNotBlank() && barcodeEqualsNormalized(it.urunKodu, product.urunKodu))
                )
        }.sumOf { it.stokAdedi }
        if (matchingStock > 0) matchingStock else product.stokAdedi
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
        icon = {
            Surface(
                shape = CircleShape,
                color = TurquoisePrimary.copy(alpha = 0.15f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Inventory2,
                        contentDescription = null,
                        tint = accentTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        },
        title = {
            Text(
                text = "Sayıma Ürün Ekle",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = TurquoisePrimary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.35f))
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = product.getDisplayName().take(1).uppercase(java.util.Locale.forLanguageTag("tr-TR")),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp,
                                    color = accentTint
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = product.getDisplayName(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            if (product.urunKodu.isNotBlank()) {
                                Text(
                                    text = "Kod: ${product.urunKodu}",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            if (product.barkod.isNotBlank() && !product.barkod.startsWith("NO_BARCODE_")) {
                                Text(
                                    text = "Barkod: ${product.barkod}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = TurquoisePrimary.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Mevcut Sistem Stoğu:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = TurquoiseDark
                        ) {
                            Text(
                                text = "$systemStock Adet",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(product) },
                colors = ButtonDefaults.buttonColors(containerColor = TurquoiseDark),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("adetsel_confirm_add_product_button")
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = Color.White
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sayıma Ekle", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("adetsel_cancel_add_product_button")
            ) {
                Text("Vazgeç", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            }
        }
    )
}

@Composable
fun AdetselDeleteConfirmDialog(
    kayit: AdetselKayit,
    allProducts: List<Product>,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val deleteDisplayName = remember(kayit, allProducts) {
        resolveAdetselDisplayName(kayit, allProducts)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = ExpiredRed)
        },
        title = {
            Text(text = "Adetsel Kaydını Sil", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        },
        text = {
            Text(
                text = "\"$deleteDisplayName\" kaydını listeden silmek istediğinize emin misiniz?",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(containerColor = ExpiredRed),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Sil", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Vazgeç", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
fun AdetselClearCompletedDialog(
    onConfirmClear: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(imageVector = Icons.Default.ClearAll, contentDescription = null, tint = ExpiredRed)
        },
        title = {
            Text(text = "Yapılan Sayımları Temizle", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        },
        text = {
            Text(
                text = "Tamamlanmış tüm adetsel sayım geçmişi silinecektir.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmClear,
                colors = ButtonDefaults.buttonColors(containerColor = ExpiredRed),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Temizle", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Vazgeç", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
fun AdetselBatchCompleteConfirmDialog(
    pendingCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(imageVector = Icons.Default.DoneAll, contentDescription = null, tint = TurquoiseDark)
        },
        title = {
            Text(text = "Tümünü Tam Say", fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
        },
        text = {
            Text(
                text = "Listelenen $pendingCount bekleyen ürün mevcut raf adetleriyle 'Tam' olarak Yapıldı sekmesine taşınacaktır.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = TurquoiseDark),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("adetsel_batch_complete_confirm")
            ) {
                Text("Tamamla", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Vazgeç", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
fun AdetselExportHostDialog(
    context: Context,
    pendingRecords: List<AdetselKayit>,
    completedRecords: List<AdetselKayit>,
    allProducts: List<Product>,
    onDismiss: () -> Unit
) {
    val allSayimRecords = remember(pendingRecords, completedRecords, allProducts) {
        resolveRecordsDisplayNames(pendingRecords + completedRecords, allProducts)
    }

    ModuleExportDialog(
        title = "Sayım Sonucunu Dışa Aktar",
        subtitle = "Mağaza sayım sonuçlarını (Barkod, Ürün Adı, Sistem Stoğu, Sayılan, Fark) dışa aktarın.",
        recordCountText = "${allSayimRecords.size} Sayım Kaydı (${pendingRecords.size} Yapılacak, ${completedRecords.size} Yapıldı)",
        onExportCsvDownload = {
            if (allSayimRecords.isEmpty()) {
                Toast.makeText(context, "Dışa aktarılacak sayım kaydı bulunamadı.", Toast.LENGTH_SHORT).show()
            } else {
                val csv = BackupExportHelper.exportAdetselSayimToCsv(allSayimRecords)
                val fileName = BackupExportHelper.generateBackupFileName("adetsel_sayim_listesi", "csv")
                val res = BackupExportHelper.saveFileToDownloads(context, csv, fileName, "text/csv")
                if (res.isSuccess) {
                    Toast.makeText(context, "CSV dosyası İndirilenler klasörüne kaydedildi:\n$fileName", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "Kayıt hatası: ${res.exceptionOrNull()?.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
                onDismiss()
            }
        },
        onExportCsvShare = {
            if (allSayimRecords.isEmpty()) {
                Toast.makeText(context, "Dışa aktarılacak sayım kaydı bulunamadı.", Toast.LENGTH_SHORT).show()
            } else {
                val csv = BackupExportHelper.exportAdetselSayimToCsv(allSayimRecords)
                val fileName = BackupExportHelper.generateBackupFileName("adetsel_sayim_listesi", "csv")
                BackupExportHelper.shareFile(
                    context = context,
                    content = csv,
                    fileName = fileName,
                    mimeType = "text/csv",
                    subject = "Adetsel Sayım Listesi (CSV)",
                    bodyText = "Ekli CSV dosyasında ${allSayimRecords.size} adet sayım kaydı bulunmaktadır."
                )
                onDismiss()
            }
        },
        onExportTxtDownload = {
            if (allSayimRecords.isEmpty()) {
                Toast.makeText(context, "Dışa aktarılacak sayım kaydı bulunamadı.", Toast.LENGTH_SHORT).show()
            } else {
                val txt = BackupExportHelper.exportAdetselSayimToTxt(allSayimRecords)
                val fileName = BackupExportHelper.generateBackupFileName("adetsel_sayim_raporu", "txt")
                val res = BackupExportHelper.saveFileToDownloads(context, txt, fileName, "text/plain")
                if (res.isSuccess) {
                    Toast.makeText(context, "Metin raporu İndirilenler klasörüne kaydedildi:\n$fileName", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "Kayıt hatası: ${res.exceptionOrNull()?.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
                onDismiss()
            }
        },
        onExportTxtShare = {
            if (allSayimRecords.isEmpty()) {
                Toast.makeText(context, "Dışa aktarılacak sayım kaydı bulunamadı.", Toast.LENGTH_SHORT).show()
            } else {
                val txt = BackupExportHelper.exportAdetselSayimToTxt(allSayimRecords)
                val fileName = BackupExportHelper.generateBackupFileName("adetsel_sayim_raporu", "txt")
                BackupExportHelper.shareFile(
                    context = context,
                    content = txt,
                    fileName = fileName,
                    mimeType = "text/plain",
                    subject = "Adetsel Sayım Raporu (.txt)",
                    bodyText = "Ekli metin raporunda mağaza sayım sonuçları (Barkod, Ürün Adı, Sistem Stoğu, Sayılan, Fark) yer almaktadır."
                )
                onDismiss()
            }
        },
        onExportJsonDownload = {
            if (allSayimRecords.isEmpty()) {
                Toast.makeText(context, "Dışa aktarılacak sayım kaydı bulunamadı.", Toast.LENGTH_SHORT).show()
            } else {
                val json = BackupExportHelper.exportAdetselSayimToJson(allSayimRecords)
                val fileName = BackupExportHelper.generateBackupFileName("adetsel_sayim_listesi", "json")
                val res = BackupExportHelper.saveFileToDownloads(context, json, fileName, "application/json")
                if (res.isSuccess) {
                    Toast.makeText(context, "JSON yedeği İndirilenler klasörüne kaydedildi:\n$fileName", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "Kayıt hatası: ${res.exceptionOrNull()?.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
                onDismiss()
            }
        },
        onExportJsonShare = {
            if (allSayimRecords.isEmpty()) {
                Toast.makeText(context, "Dışa aktarılacak sayım kaydı bulunamadı.", Toast.LENGTH_SHORT).show()
            } else {
                val json = BackupExportHelper.exportAdetselSayimToJson(allSayimRecords)
                val fileName = BackupExportHelper.generateBackupFileName("adetsel_sayim_listesi", "json")
                BackupExportHelper.shareFile(
                    context = context,
                    content = json,
                    fileName = fileName,
                    mimeType = "application/json",
                    subject = "Adetsel Sayım Listesi JSON Yedeği",
                    bodyText = "Ekli JSON dosyasında ${allSayimRecords.size} adet sayım kaydı bulunmaktadır."
                )
                onDismiss()
            }
        },
        onDismiss = onDismiss
    )
}
