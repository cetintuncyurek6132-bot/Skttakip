package com.example.util.image

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object BitmapSharingHelper {

    private fun copyBitmapSafely(bitmap: Bitmap): Bitmap? {
        if (bitmap.isRecycled) return null
        return try {
            bitmap.copy(bitmap.config ?: Bitmap.Config.ARGB_8888, false)
        } catch (_: Throwable) {
            null
        }
    }

    fun shareBitmap(context: Context, bitmap: Bitmap, fileNamePrefix: String = "skt_rapor") {
        val safeCopy = copyBitmapSafely(bitmap) ?: run {
            Toast.makeText(context, "Görsel hazırlanamadı, lütfen tekrar deneyin.", Toast.LENGTH_SHORT).show()
            return
        }
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val cachePath = File(appContext.cacheDir, "images")
                cachePath.mkdirs()
                val now = System.currentTimeMillis()
                val maxAgeMs = 24L * 60L * 60L * 1000L
                cachePath.listFiles()?.forEach { oldFile ->
                    if (oldFile.isFile && (now - oldFile.lastModified()) > maxAgeMs) {
                        oldFile.delete()
                    }
                }
                val imageFile = File(cachePath, "${fileNamePrefix}_${now}.png")
                FileOutputStream(imageFile).use { stream ->
                    safeCopy.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }

                val contentUri = FileProvider.getUriForFile(
                    appContext,
                    "${appContext.packageName}.fileprovider",
                    imageFile
                )

                if (contentUri != null) {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, contentUri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }

                    val whatsappIntent = Intent(shareIntent).apply {
                        setPackage("com.whatsapp")
                    }

                    withContext(Dispatchers.Main) {
                        try {
                            context.startActivity(whatsappIntent)
                        } catch (_: Exception) {
                            try {
                                val chooser = Intent.createChooser(shareIntent, "Rapor Görselini Paylaş")
                                chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                context.startActivity(chooser)
                            } catch (_: Exception) {
                                Toast.makeText(context, "Paylaşım uygulaması bulunamadı.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Paylaşım hatası: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            } finally {
                if (!safeCopy.isRecycled) {
                    safeCopy.recycle()
                }
            }
        }
    }

    fun shareBitmapWithText(
        context: Context,
        bitmap: Bitmap,
        textMessage: String = "",
        fileNamePrefix: String = "skt_onizleme"
    ) {
        // Strict requirement: ONLY image is shared, no automated text / caption sent to WhatsApp
        shareBitmap(context, bitmap, fileNamePrefix)
    }

    fun shareBitmapsToWhatsApp(
        context: Context,
        bitmaps: List<Bitmap>,
        fileNamePrefix: String = "skt_paylasim"
    ) {
        if (bitmaps.isEmpty()) return
        val safeCopies = bitmaps.mapNotNull { copyBitmapSafely(it) }
        if (safeCopies.isEmpty()) {
            Toast.makeText(context, "Görseller hazırlanamadı, lütfen tekrar deneyin.", Toast.LENGTH_SHORT).show()
            return
        }
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val cachePath = File(appContext.cacheDir, "whatsapp_share")
                if (cachePath.exists()) {
                    cachePath.listFiles()?.forEach { it.delete() }
                }
                cachePath.mkdirs()

                val uris = ArrayList<android.net.Uri>()
                val timestamp = System.currentTimeMillis()

                safeCopies.forEachIndexed { index, bmp ->
                    val imageFile = File(cachePath, "${fileNamePrefix}_${timestamp}_p${index + 1}.png")
                    FileOutputStream(imageFile).use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    val contentUri = FileProvider.getUriForFile(
                        appContext,
                        "${appContext.packageName}.fileprovider",
                        imageFile
                    )
                    uris.add(contentUri)
                }

                if (uris.isEmpty()) return@launch

                val shareIntent = if (uris.size == 1) {
                    Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uris[0])
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                } else {
                    Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                        type = "image/png"
                        putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                }

                val whatsappIntent = Intent(shareIntent).apply {
                    setPackage("com.whatsapp")
                }

                withContext(Dispatchers.Main) {
                    try {
                        context.startActivity(whatsappIntent)
                    } catch (_: Exception) {
                        try {
                            val w4bIntent = Intent(shareIntent).apply {
                                setPackage("com.whatsapp.w4b")
                            }
                            context.startActivity(w4bIntent)
                        } catch (_: Exception) {
                            try {
                                val chooser = Intent.createChooser(shareIntent, "Görselleri Paylaş")
                                chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                context.startActivity(chooser)
                            } catch (_: Exception) {
                                Toast.makeText(context, "Paylaşım uygulaması bulunamadı.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Paylaşım hatası: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            } finally {
                safeCopies.forEach { copy ->
                    if (!copy.isRecycled) copy.recycle()
                }
            }
        }
    }

    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, fileNamePrefix: String = "skt_rapor") {
        val safeCopy = copyBitmapSafely(bitmap) ?: run {
            Toast.makeText(context, "Görsel kaydedilemedi", Toast.LENGTH_SHORT).show()
            return
        }
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val fileName = "${fileNamePrefix}_${System.currentTimeMillis()}.png"
                val contentValues = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/SKT_Takip")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }

                val resolver = appContext.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)

                if (uri != null) {
                    val compressedOk = resolver.openOutputStream(uri)?.use { outStream ->
                        safeCopy.compress(Bitmap.CompressFormat.PNG, 100, outStream)
                    } ?: false

                    if (compressedOk) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            contentValues.clear()
                            contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                            resolver.update(uri, contentValues, null, null)
                        }
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Görsel galeriye kaydedildi", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        try {
                            resolver.delete(uri, null, null)
                        } catch (_: Exception) {}
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Görsel galeriye yazılamadı", Toast.LENGTH_SHORT).show()
                        }
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Görsel kaydedilemedi", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Hata: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            } finally {
                if (!safeCopy.isRecycled) {
                    safeCopy.recycle()
                }
            }
        }
    }
}
