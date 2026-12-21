package com.example.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.UUID

enum class IadeRedNedeni(val displayName: String) {
    DEPO_KABUL_ETMEDI("Depo kabul etmedi"),
    SARTLARA_UYGUN_DEGIL("İade şartlarına uygun değil"),
    HASARLI_URUN("Hasarlı ürün"),
    SKT_NEDENIYLE_RED("SKT sorunu"),
    IRSALIYE_EKSIK("İrsaliye / Belge eksiği"),
    DIGER("Diğer")
}

enum class IadeOncelik(val displayName: String) {
    NORMAL("Normal"),
    ONEMLI("Önemli"),
    KRITIK("Kritik")
}

enum class IadeDurumu(val displayName: String) {
    DEVAM_EDIYOR("Devam Ediyor"),
    ONAYLANDI("Onaylandı"),
    REDDEDILDI("Reddedildi")
}

@Immutable
data class DepoIadeKaydi(
    val id: String = UUID.randomUUID().toString(),
    val urunAdi: String,
    val urunKodu: String? = null,
    val irsaliyeGorselPath: String? = null,
    val iadeTarihi: String,
    val iadeTarihiMillis: Long = System.currentTimeMillis(),
    val redNedeni: String = IadeRedNedeni.DEPO_KABUL_ETMEDI.displayName,
    val aciklama: String = "",
    val oncelik: IadeOncelik = IadeOncelik.NORMAL,
    val durum: IadeDurumu = IadeDurumu.DEVAM_EDIYOR,
    val hatirlatmaTarihi: String = "",
    val hatirlatmaTarihiMillis: Long? = null,
    val olusturmaTarihiMillis: Long = System.currentTimeMillis(),
    val guncellemeTarihiMillis: Long = System.currentTimeMillis(),
    val approvedAt: Long? = null,
    val isArchived: Boolean = false
) {
    val isKritik: Boolean get() = oncelik == IadeOncelik.KRITIK
    val hasGorsel: Boolean get() = !irsaliyeGorselPath.isNullOrBlank() && File(irsaliyeGorselPath).exists()
}

@Immutable
data class TakipStats(
    val toplamKayit: Int,
    val devamEdenSayisi: Int,
    val onaylananSayisi: Int,
    val reddedilenSayisi: Int,
    val gorselliKayitSayisi: Int
)

object DepoIadeManager {
    private const val PREFS_NAME = "depo_iade_takip_prefs"
    private const val KEY_RECORDS_JSON = "depo_iade_records_v2"
    private const val NOTIFICATION_CHANNEL_ID = "depo_iade_channel"

    private val _recordsVersion = MutableStateFlow(0L)
    val recordsVersion: StateFlow<Long> = _recordsVersion.asStateFlow()

    @Volatile
    private var cachedRawJson: String? = null

    @Volatile
    private var cachedRecords: List<DepoIadeKaydi>? = null

    fun getTodayDateString(): String {
        return com.example.util.SafeDateFormatter.nowNumericDate()
    }

    fun parseDateToMillis(dateStr: String): Long {
        val parsed = com.example.util.SafeDateFormatter.parseNumericDate(dateStr)
        return if (parsed > 0L) parsed else System.currentTimeMillis()
    }

    fun formatMillisToDate(millis: Long): String {
        return com.example.util.SafeDateFormatter.numericDate(millis)
    }

    fun saveImageToInternalStorage(context: Context, uri: Uri): String? {
        return try {
            val dir = File(context.filesDir, "irsaliyeler")
            if (!dir.exists()) {
                dir.mkdirs()
            }
            val fileName = "irsaliye_${System.currentTimeMillis()}.jpg"
            val destFile = File(dir, fileName)
            val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
                true
            } ?: false
            if (!copied || !destFile.exists() || destFile.length() == 0L) {
                if (destFile.exists()) destFile.delete()
                null
            } else {
                destFile.absolutePath
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Physically deletes an invoice image from internal storage to prevent disk bloating.
     */
    fun deleteImageFile(imagePath: String?) {
        if (!imagePath.isNullOrBlank()) {
            try {
                val file = File(imagePath)
                if (file.exists()) {
                    file.delete()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * Deletes a record and removes its physical image file from storage.
     */
    fun deleteRecord(context: Context, recordId: String): List<DepoIadeKaydi> {
        val current = loadRecords(context).toMutableList()
        val toDelete = current.find { it.id == recordId }
        if (toDelete != null) {
            deleteImageFile(toDelete.irsaliyeGorselPath)
            current.remove(toDelete)
            saveRecords(context, current)
        }
        return current
    }

    /**
     * Clears all records and deletes all invoice images in storage.
     */
    fun clearAllRecords(context: Context) {
        val current = loadRecords(context)
        for (item in current) {
            deleteImageFile(item.irsaliyeGorselPath)
        }
        try {
            val dir = File(context.filesDir, "irsaliyeler")
            if (dir.exists() && dir.isDirectory) {
                dir.listFiles()?.forEach { it.delete() }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        saveRecords(context, emptyList())
    }

    fun loadRecords(context: Context): List<DepoIadeKaydi> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val jsonStr = prefs.getString(KEY_RECORDS_JSON, null)
        if (jsonStr == null) {
            cachedRawJson = null
            cachedRecords = emptyList()
            return emptyList()
        }
        val currentCached = cachedRecords
        if (currentCached != null && jsonStr == cachedRawJson) {
            return currentCached
        }

        return try {
            val jsonArray = JSONArray(jsonStr)
            val list = ArrayList<DepoIadeKaydi>(jsonArray.length())
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val rawDurum = obj.optString("durum", "DEVAM_EDIYOR")
                val durum = try {
                    IadeDurumu.valueOf(rawDurum)
                } catch (e: Exception) {
                    when (rawDurum) {
                        "COZULDU" -> IadeDurumu.ONAYLANDI
                        "REDDEDILDI" -> IadeDurumu.REDDEDILDI
                        else -> IadeDurumu.DEVAM_EDIYOR
                    }
                }

                list.add(
                    DepoIadeKaydi(
                        id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString() },
                        urunAdi = obj.optString("urunAdi", ""),
                        urunKodu = obj.optString("urunKodu", "").takeIf { it.isNotBlank() },
                        irsaliyeGorselPath = obj.optString("irsaliyeGorselPath", "").takeIf { it.isNotBlank() },
                        iadeTarihi = obj.optString("iadeTarihi", getTodayDateString()),
                        iadeTarihiMillis = obj.optLong("iadeTarihiMillis", System.currentTimeMillis()),
                        redNedeni = obj.optString("redNedeni", IadeRedNedeni.DEPO_KABUL_ETMEDI.displayName),
                        aciklama = obj.optString("aciklama", ""),
                        oncelik = try {
                            IadeOncelik.valueOf(obj.optString("oncelik", "NORMAL"))
                        } catch (e: Exception) {
                            IadeOncelik.NORMAL
                        },
                        durum = durum,
                        hatirlatmaTarihi = obj.optString("hatirlatmaTarihi", ""),
                        hatirlatmaTarihiMillis = if (obj.has("hatirlatmaTarihiMillis") && !obj.isNull("hatirlatmaTarihiMillis")) {
                            obj.optLong("hatirlatmaTarihiMillis")
                        } else null,
                        olusturmaTarihiMillis = obj.optLong("olusturmaTarihiMillis", System.currentTimeMillis()),
                        guncellemeTarihiMillis = obj.optLong("guncellemeTarihiMillis", System.currentTimeMillis()),
                        approvedAt = if (obj.has("approvedAt") && !obj.isNull("approvedAt")) {
                            obj.optLong("approvedAt")
                        } else null,
                        isArchived = obj.optBoolean("isArchived", false)
                    )
                )
            }
            cachedRawJson = jsonStr
            cachedRecords = list
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveRecords(context: Context, records: List<DepoIadeKaydi>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val jsonArray = JSONArray()
        for (item in records) {
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("urunAdi", item.urunAdi)
            if (!item.urunKodu.isNullOrBlank()) {
                obj.put("urunKodu", item.urunKodu)
            }
            if (item.irsaliyeGorselPath != null) {
                obj.put("irsaliyeGorselPath", item.irsaliyeGorselPath)
            }
            obj.put("iadeTarihi", item.iadeTarihi)
            obj.put("iadeTarihiMillis", item.iadeTarihiMillis)
            obj.put("redNedeni", item.redNedeni)
            obj.put("aciklama", item.aciklama)
            obj.put("oncelik", item.oncelik.name)
            obj.put("durum", item.durum.name)
            obj.put("hatirlatmaTarihi", item.hatirlatmaTarihi)
            if (item.hatirlatmaTarihiMillis != null) {
                obj.put("hatirlatmaTarihiMillis", item.hatirlatmaTarihiMillis)
            }
            obj.put("olusturmaTarihiMillis", item.olusturmaTarihiMillis)
            obj.put("guncellemeTarihiMillis", item.guncellemeTarihiMillis)
            if (item.approvedAt != null) {
                obj.put("approvedAt", item.approvedAt)
            }
            obj.put("isArchived", item.isArchived)
            jsonArray.put(obj)
        }
        val serialized = jsonArray.toString()
        prefs.edit().putString(KEY_RECORDS_JSON, serialized).apply()
        cachedRawJson = serialized
        cachedRecords = records.toList()
        _recordsVersion.value = _recordsVersion.value + 1L
    }

    fun getDueReminderRecords(context: Context, referenceMillis: Long = System.currentTimeMillis()): List<DepoIadeKaydi> {
        val endOfToday = Calendar.getInstance().apply {
            timeInMillis = referenceMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
        return loadRecords(context).filter { kayit ->
            !kayit.isArchived &&
                kayit.durum == IadeDurumu.DEVAM_EDIYOR &&
                kayit.hatirlatmaTarihiMillis != null &&
                kayit.hatirlatmaTarihiMillis <= endOfToday
        }
    }

    fun calculateStats(records: List<DepoIadeKaydi>): TakipStats {
        val toplam = records.size
        val devamEden = records.count { it.durum == IadeDurumu.DEVAM_EDIYOR }
        val onaylanan = records.count { it.durum == IadeDurumu.ONAYLANDI }
        val reddedilen = records.count { it.durum == IadeDurumu.REDDEDILDI }
        val gorselli = records.count { it.hasGorsel }

        return TakipStats(
            toplamKayit = toplam,
            devamEdenSayisi = devamEden,
            onaylananSayisi = onaylanan,
            reddedilenSayisi = reddedilen,
            gorselliKayitSayisi = gorselli
        )
    }

    fun scheduleNotification(context: Context, kayit: DepoIadeKaydi) {
        if (kayit.hatirlatmaTarihiMillis == null) return
        try {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    NOTIFICATION_CHANNEL_ID,
                    "Takip Hatırlatıcıları",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "İade ve operasyon takip kayıtları hatırlatmaları"
                }
                notificationManager.createNotificationChannel(channel)
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("navigate_to", "takip")
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                kayit.id.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_skt)
                .setContentTitle("${kayit.urunAdi} için kontrol zamanı geldi (${kayit.durum.displayName}).")
                .setContentText("Durum: ${kayit.durum.displayName} (${kayit.redNedeni}) kontrol zamanı.")
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText("Ürün: ${kayit.urunAdi}\nDurum: ${kayit.durum.displayName} | Neden: ${kayit.redNedeni}\nNot: ${kayit.aciklama.ifBlank { "İade durumunu kontrol ediniz." }}")
                )
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            val todayMidnight = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            if (kayit.hatirlatmaTarihiMillis <= todayMidnight + 86400000L) {
                notificationManager.notify(kayit.id.hashCode(), notification)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
