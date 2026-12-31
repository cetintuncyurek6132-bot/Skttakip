package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import com.example.util.SafeDateFormatter
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class BackupMetadata(
    val fileName: String,
    val filePath: String,
    val timestamp: Long,
    val formattedDate: String,
    val productCount: Int,
    val sktCount: Int = 0,
    val depoRecordCount: Int,
    val adetselCount: Int = 0,
    val inventoryAuditCount: Int = 0,
    val fileSizeFormatted: String,
    val isAutoBackup: Boolean,
    val tag: String = if (isAutoBackup) "Oto" else "Manuel"
) {
    val file: File get() = File(filePath)
}

data class BackupRestoreResult(
    val success: Boolean,
    val message: String,
    val productsRestored: Int = 0,
    val sktEntriesRestored: Int = 0,
    val depoRecordsRestored: Int = 0,
    val adetselRecordsRestored: Int = 0,
    val inspectionReportsRestored: Int = 0,
    val stockLogsRestored: Int = 0,
    val inventoryAuditsRestored: Int = 0,
    val remindersRestored: Boolean = false
)

object DataBackupManager {
    const val CURRENT_DATA_SCHEMA_VERSION = 4
    private const val BACKUPS_DIR = "app_data_backups"

    private val trLocale = Locale.forLanguageTag("tr-TR")
    private val isoExportFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT)
    private val parseDateFormatters: List<DateTimeFormatter> = listOf(
        DateTimeFormatter.ofPattern("dd/MM/yyyy", trLocale),
        DateTimeFormatter.ofPattern("dd.MM.yyyy", trLocale),
        DateTimeFormatter.ofPattern("yyyy-MM-dd", trLocale),
        DateTimeFormatter.ofPattern("dd-MM-yyyy", trLocale)
    )

    fun getBackupDirectory(context: Context): File {
        val dir = File(context.filesDir, BACKUPS_DIR)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    private fun getSettingsPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences("skt_settings_prefs", Context.MODE_PRIVATE)
    }

    fun generateDefaultExportFileName(): String {
        val dateStr = SafeDateFormatter.nowFilenameDate()
        return "SKT_TAKIP_YEDEK_$dateStr.json"
    }

    /**
     * Creates a complete unified JSON backup of all application data:
     * - Ürünler ve eklenen SKT ve stok adetleri
     * - Takip sayfası kayıtları (İade & operasyon takibi)
     * - Adetsel sayfası kayıtları (Yapılacak & Yapıldı sayımlar)
     * - Stok hareketleri (Satış / Fire / SKT Giriş)
     * - Envanter Takip kayıtları (InventoryAuditEntity)
     * - Tur ve denetim raporları
     */
    suspend fun createUnifiedBackupJson(
        context: Context,
        productDao: ProductDao,
        reportDao: InspectionReportDao? = null,
        adetselDao: AdetselDao? = null,
        stockLogDao: StockLogDao? = null,
        inventoryAuditDao: InventoryAuditDao? = null
    ): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        val now = System.currentTimeMillis()
        val db = AppDatabase.getDatabase(context)
        val effectiveInventoryAuditDao = inventoryAuditDao ?: db.inventoryAuditDao()

        // 1. Metadata
        root.put("version", CURRENT_DATA_SCHEMA_VERSION)
        root.put("appName", "SKT & Mağaza Takip")
        val exportDateStr = Instant.ofEpochMilli(now)
            .atZone(ZoneId.systemDefault())
            .format(isoExportFormatter)
        root.put("exportDate", exportDateStr)
        root.put("exportTimestamp", now)
        root.put("backupDate", now)

        // 2. Products (Ürünler, SKT tarihleri ve stok adetleri)
        val products = productDao.getAllProductsList()
        val productsArray = JSONArray()
        for (p in products) {
            val pObj = JSONObject()
            pObj.put("id", p.id)
            pObj.put("barkod", p.barkod)
            pObj.put("urunKodu", p.urunKodu)
            pObj.put("urunAdi", p.urunAdi)
            pObj.put("kategori", p.kategori)
            pObj.put("sktTarihi", p.sktTarihi)
            pObj.put("stokAdedi", p.stokAdedi)
            pObj.put("eklenmeTarihi", p.eklenmeTarihi)
            pObj.put("isImportant", p.isImportant)
            pObj.put("sonKontrolTarihi", p.sonKontrolTarihi)
            if (p.fiyat != null) {
                pObj.put("fiyat", p.fiyat)
            }
            productsArray.put(pObj)
        }
        root.put("products", productsArray)

        // 3. Takip Sayfası Kayıtları (Depo İade / Operasyon Takip)
        val depoRecords = DepoIadeManager.loadRecords(context)
        val depoArray = JSONArray()
        for (d in depoRecords) {
            val dObj = JSONObject()
            dObj.put("id", d.id)
            dObj.put("urunAdi", d.urunAdi)
            if (!d.urunKodu.isNullOrBlank()) dObj.put("urunKodu", d.urunKodu)
            if (d.irsaliyeGorselPath != null) dObj.put("irsaliyeGorselPath", d.irsaliyeGorselPath)
            dObj.put("iadeTarihi", d.iadeTarihi)
            dObj.put("iadeTarihiMillis", d.iadeTarihiMillis)
            dObj.put("redNedeni", d.redNedeni)
            dObj.put("aciklama", d.aciklama)
            dObj.put("oncelik", d.oncelik.name)
            dObj.put("durum", d.durum.name)
            dObj.put("hatirlatmaTarihi", d.hatirlatmaTarihi)
            if (d.hatirlatmaTarihiMillis != null) dObj.put("hatirlatmaTarihiMillis", d.hatirlatmaTarihiMillis)
            dObj.put("olusturmaTarihiMillis", d.olusturmaTarihiMillis)
            dObj.put("guncellemeTarihiMillis", d.guncellemeTarihiMillis)
            dObj.put("isArchived", d.isArchived)
            depoArray.put(dObj)
        }
        root.put("depoIadeKayitlari", depoArray)
        root.put("iadeTakipList", depoArray)

        // 4. Adetsel Sayfası Kayıtları (Yapılacak ve Yapıldı Adetsel Sayım Kayıtları)
        val adetselList = adetselDao?.getAllAdetselKayitlariDirect() ?: emptyList()
        val adetselArray = JSONArray()
        for (a in adetselList) {
            val aObj = JSONObject()
            aObj.put("id", a.id)
            aObj.put("productId", a.productId)
            aObj.put("urunAdi", a.urunAdi)
            aObj.put("urunKodu", a.urunKodu)
            aObj.put("barkod", a.barkod)
            aObj.put("kategori", a.kategori)
            aObj.put("eklenmeTarihi", a.eklenmeTarihi)
            aObj.put("yapildiMi", a.yapildiMi)
            aObj.put("sayimSonucu", a.sayimSonucu)
            aObj.put("beklenenAdet", a.beklenenAdet)
            aObj.put("sayilanAdet", a.sayilanAdet)
            aObj.put("farkAdet", a.farkAdet)
            aObj.put("notlar", a.notlar)
            aObj.put("islemTarihi", a.islemTarihi)
            adetselArray.put(aObj)
        }
        root.put("adetselKayitlar", adetselArray)
        root.put("sayimList", adetselArray)

        // 5. Stok Hareketleri (StockLog / Satış / Fire / SKT Giriş)
        val stockLogs = stockLogDao?.getAllLogsList() ?: emptyList()
        val stockLogArray = JSONArray()
        for (log in stockLogs) {
            val lObj = JSONObject()
            lObj.put("id", log.id)
            lObj.put("barcode", log.barcode)
            lObj.put("productName", log.productName)
            lObj.put("actionType", log.actionType)
            lObj.put("quantity", log.quantity)
            if (log.sktDate != null) lObj.put("sktDate", log.sktDate)
            if (log.daysRemaining != null) lObj.put("daysRemaining", log.daysRemaining)
            lObj.put("timestamp", log.timestamp)
            stockLogArray.put(lObj)
        }
        root.put("stockLogs", stockLogArray)

        // 6. Envanter Takip Kayıtları (InventoryAuditEntity)
        val inventoryAudits = effectiveInventoryAuditDao.getAllAuditsList()
        val inventoryAuditArray = JSONArray()
        for (audit in inventoryAudits) {
            val auditObj = JSONObject()
            auditObj.put("id", audit.id)
            auditObj.put("category", audit.category)
            auditObj.put("auditDateMillis", audit.auditDateMillis)
            auditObj.put("revenue", audit.revenue)
            auditObj.put("fireCost", audit.fireCost)
            auditObj.put("targetRatio", audit.targetRatio)
            auditObj.put("notes", audit.notes)
            auditObj.put("createdAt", audit.createdAt)
            auditObj.put("updatedAt", audit.updatedAt)
            auditObj.put("auditPeriod", audit.auditPeriod)
            inventoryAuditArray.put(auditObj)
        }
        root.put("inventoryAudits", inventoryAuditArray)
        root.put("envanterKayitlari", inventoryAuditArray)

        root.toString(2)
    }

    /**
     * Creates an automated or manual backup file in internal storage.
     */
    suspend fun saveAutoBackupToStorage(
        context: Context,
        productDao: ProductDao,
        reportDao: InspectionReportDao? = null,
        adetselDao: AdetselDao? = null,
        stockLogDao: StockLogDao? = null,
        inventoryAuditDao: InventoryAuditDao? = null,
        tag: String = "auto"
    ): File? {
        return try {
            val jsonContent = createUnifiedBackupJson(
                context = context,
                productDao = productDao,
                reportDao = reportDao,
                adetselDao = adetselDao,
                stockLogDao = stockLogDao,
                inventoryAuditDao = inventoryAuditDao
            )
            val dir = getBackupDirectory(context)
            val timestampStr = SafeDateFormatter.nowFilenameDateTime()
            val fileName = "backup_${tag}_$timestampStr.json"
            val file = File(dir, fileName)
            file.writeText(jsonContent, Charsets.UTF_8)

            // If it's a manual backup, also export a copy to Downloads so user can access it in file manager
            if (tag == "manual") {
                try {
                    com.example.util.BackupExportHelper.saveJsonToDownloads(context, jsonContent, fileName)
                } catch (_: Exception) {}
            }

            // Rotate backups (keep latest 2 files)
            rotateBackups(dir, 2)

            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Lists all existing backup files saved locally.
     */
    fun listLocalBackups(context: Context): List<BackupMetadata> {
        val dir = getBackupDirectory(context)
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".json") } ?: return emptyList()

        return files.sortedByDescending { it.lastModified() }.mapNotNull { file ->
            try {
                val content = file.readText(Charsets.UTF_8)
                val json = JSONObject(content)
                val timestamp = json.optLong("exportTimestamp", file.lastModified())
                val productsArr = json.optJSONArray("products") ?: json.optJSONArray("urunler")
                val depoArr = json.optJSONArray("depoIadeKayitlari")
                    ?: json.optJSONArray("iadeTakipList")
                    ?: json.optJSONArray("depoKayitlari")
                val adetselArr = json.optJSONArray("adetselKayitlar")
                    ?: json.optJSONArray("sayimList")
                    ?: json.optJSONArray("adetsel")
                val auditArr = json.optJSONArray("inventoryAudits") ?: json.optJSONArray("envanterKayitlari")

                var sktCount = 0
                if (productsArr != null) {
                    for (i in 0 until productsArr.length()) {
                        val pObj = productsArr.optJSONObject(i)
                        if (pObj != null && pObj.optLong("sktTarihi", 0L) > 0L) {
                            sktCount++
                        }
                    }
                }

                val sizeBytes = file.length()
                val sizeStr = when {
                    sizeBytes < 1024 -> "$sizeBytes B"
                    sizeBytes < 1024 * 1024 -> "${sizeBytes / 1024} KB"
                    else -> String.format(Locale.getDefault(), "%.1f MB", sizeBytes.toDouble() / (1024 * 1024))
                }

                BackupMetadata(
                    fileName = file.name,
                    filePath = file.absolutePath,
                    timestamp = timestamp,
                    formattedDate = SafeDateFormatter.shortDateTime(timestamp),
                    productCount = productsArr?.length() ?: 0,
                    sktCount = sktCount,
                    depoRecordCount = depoArr?.length() ?: 0,
                    adetselCount = adetselArr?.length() ?: 0,
                    inventoryAuditCount = auditArr?.length() ?: 0,
                    fileSizeFormatted = sizeStr,
                    isAutoBackup = file.name.contains("auto") || file.name.contains("migration")
                )
            } catch (e: Exception) {
                null
            }
        }
    }

    /**
     * Restores application data from a JSON string, supporting both legacy formats and current schema.
     */
    suspend fun restoreFromJson(
        context: Context,
        jsonString: String,
        productDao: ProductDao,
        reportDao: InspectionReportDao? = null,
        adetselDao: AdetselDao? = null,
        stockLogDao: StockLogDao? = null,
        inventoryAuditDao: InventoryAuditDao? = null,
        mergeWithExisting: Boolean = true
    ): BackupRestoreResult = withContext(Dispatchers.IO) {
        try {
            val trimmed = jsonString.trim()
            if (trimmed.isEmpty()) {
                return@withContext BackupRestoreResult(false, "Yedek dosyası boş!")
            }

            var productsRestored = 0
            var depoRestored = 0
            var adetselRestored = 0
            var inspectionRestored = 0
            var stockLogsRestored = 0
            var inventoryAuditsRestored = 0
            var remindersRestored = false

            val parsedProducts = mutableListOf<Product>()
            val parsedDepoRecords = mutableListOf<DepoIadeKaydi>()
            val parsedAdetselKayitlar = mutableListOf<AdetselKayit>()
            val parsedReports = mutableListOf<InspectionReport>()
            val parsedStockLogs = mutableListOf<StockLog>()
            val parsedInventoryAudits = mutableListOf<InventoryAuditEntity>()

            if (trimmed.startsWith("[")) {
                // Legacy / Direct array of products
                val arr = JSONArray(trimmed)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    parseProductFromFlexibleJson(obj)?.let { parsedProducts.add(it) }
                }
            } else {
                val root = JSONObject(trimmed)

                // 1. Products array (handles "products", "urunler", "items", "data")
                val prodArray = root.optJSONArray("products")
                    ?: root.optJSONArray("urunler")
                    ?: root.optJSONArray("items")
                    ?: root.optJSONArray("data")

                if (prodArray != null) {
                    for (i in 0 until prodArray.length()) {
                        val pObj = prodArray.getJSONObject(i)
                        parseProductFromFlexibleJson(pObj)?.let { parsedProducts.add(it) }
                    }
                }

                // 2. Takip Sayfası Kayıtları (handles "depoIadeKayitlari", "iadeTakipList", "depoKayitlari", "iadeKayitlari", "takipKayitlari")
                val depoArr = root.optJSONArray("depoIadeKayitlari")
                    ?: root.optJSONArray("iadeTakipList")
                    ?: root.optJSONArray("depoKayitlari")
                    ?: root.optJSONArray("iadeKayitlari")
                    ?: root.optJSONArray("takipKayitlari")

                if (depoArr != null) {
                    for (i in 0 until depoArr.length()) {
                        val dObj = depoArr.getJSONObject(i)
                        parseDepoRecordFromFlexibleJson(dObj)?.let { parsedDepoRecords.add(it) }
                    }
                }

                // 3. Adetsel Sayfası Kayıtları (handles "adetselKayitlar", "sayimList", "adetsel", "adetselSayimlar")
                val adetselArr = root.optJSONArray("adetselKayitlar")
                    ?: root.optJSONArray("sayimList")
                    ?: root.optJSONArray("adetsel")
                    ?: root.optJSONArray("adetselSayimlar")

                if (adetselArr != null) {
                    for (i in 0 until adetselArr.length()) {
                        val aObj = adetselArr.getJSONObject(i)
                        parseAdetselKayitFromJson(aObj)?.let { parsedAdetselKayitlar.add(it) }
                    }
                }

                // 4. Inspection Reports
                val repArr = root.optJSONArray("inspectionReports") ?: root.optJSONArray("reports")
                if (repArr != null) {
                    for (i in 0 until repArr.length()) {
                        val rObj = repArr.getJSONObject(i)
                        parseInspectionReportFromJson(rObj)?.let { parsedReports.add(it) }
                    }
                }

                // 5. Stock Logs (Satış / Fire / SKT Giriş)
                val stockLogArr = root.optJSONArray("stockLogs")
                if (stockLogArr != null) {
                    for (i in 0 until stockLogArr.length()) {
                        val sObj = stockLogArr.getJSONObject(i)
                        parsedStockLogs.add(
                            StockLog(
                                id = 0,
                                barcode = sObj.optString("barcode", ""),
                                productName = sObj.optString("productName", ""),
                                actionType = sObj.optString("actionType", "SATIS"),
                                quantity = sObj.optInt("quantity", 1),
                                sktDate = if (sObj.has("sktDate") && !sObj.isNull("sktDate")) sObj.optLong("sktDate") else null,
                                daysRemaining = if (sObj.has("daysRemaining") && !sObj.isNull("daysRemaining")) sObj.optInt("daysRemaining") else null,
                                timestamp = sObj.optLong("timestamp", System.currentTimeMillis())
                            )
                        )
                    }
                }

                // 6. Envanter Takip Kayıtları (InventoryAuditEntity)
                val auditArr = root.optJSONArray("inventoryAudits")
                    ?: root.optJSONArray("envanterKayitlari")
                    ?: root.optJSONArray("inventory_audits")
                if (auditArr != null) {
                    for (i in 0 until auditArr.length()) {
                        val auditObj = auditArr.getJSONObject(i)
                        parseInventoryAuditFromJson(auditObj)?.let { parsedInventoryAudits.add(it) }
                    }
                }
            }

            // Perform Save / Merge within an atomic Room transaction
            val db = AppDatabase.getDatabase(context)
            val effectiveInventoryAuditDao = inventoryAuditDao ?: db.inventoryAuditDao()

            db.runInTransaction {
                if (!mergeWithExisting) {
                    productDao.deleteAllProducts()
                    adetselDao?.deleteAllAdetselKayitlar()
                    stockLogDao?.deleteAllLogs()
                    effectiveInventoryAuditDao.deleteAllAudits()
                }

                // 1. Ürünler ve SKT / Adetlerini Yükle
                if (parsedProducts.isNotEmpty()) {
                    if (!mergeWithExisting) {
                        productDao.insertAll(parsedProducts.map { it.copy(id = 0) })
                        productsRestored = parsedProducts.size
                    } else {
                        val existing = productDao.getAllProductsList()
                        val existingMap = existing.associateBy {
                            when {
                                it.barkod.isNotBlank() -> "B:${it.barkod.trim()}_${it.sktTarihi}"
                                it.urunKodu.isNotBlank() -> "K:${it.urunKodu.trim()}_${it.sktTarihi}"
                                else -> "N:${it.urunAdi.trim().lowercase(Locale.forLanguageTag("tr-TR"))}_${it.sktTarihi}"
                            }
                        }

                        for (prod in parsedProducts) {
                            val key = when {
                                prod.barkod.isNotBlank() -> "B:${prod.barkod.trim()}_${prod.sktTarihi}"
                                prod.urunKodu.isNotBlank() -> "K:${prod.urunKodu.trim()}_${prod.sktTarihi}"
                                else -> "N:${prod.urunAdi.trim().lowercase(Locale.forLanguageTag("tr-TR"))}_${prod.sktTarihi}"
                            }
                            val match = existingMap[key]
                            if (match != null) {
                                val mergedPrice = prod.fiyat ?: match.fiyat
                                productDao.updateProduct(prod.copy(id = match.id, fiyat = mergedPrice))
                            } else {
                                productDao.insertProduct(prod.copy(id = 0))
                            }
                            productsRestored++
                        }
                    }
                }

                // 2. Adetsel Sayfası Kayıtlarını Yükle
                if (adetselDao != null && parsedAdetselKayitlar.isNotEmpty()) {
                    if (!mergeWithExisting) {
                        adetselDao.insertAdetselKayitlarBatch(parsedAdetselKayitlar.map { it.copy(id = 0) })
                        adetselRestored = parsedAdetselKayitlar.size
                    } else {
                        val existingAdetsel = adetselDao.getAllAdetselKayitlariDirect()
                        val existingKeys = existingAdetsel.map {
                            "${it.barkod.trim()}_${it.urunKodu.trim()}_${it.yapildiMi}_${it.islemTarihi}"
                        }.toSet()

                        val toInsert = mutableListOf<AdetselKayit>()
                        for (ak in parsedAdetselKayitlar) {
                            val key = "${ak.barkod.trim()}_${ak.urunKodu.trim()}_${ak.yapildiMi}_${ak.islemTarihi}"
                            if (!existingKeys.contains(key)) {
                                toInsert.add(ak.copy(id = 0))
                                adetselRestored++
                            }
                        }
                        if (toInsert.isNotEmpty()) {
                            adetselDao.insertAdetselKayitlarBatch(toInsert)
                        }
                    }
                }

                // 3. Inspection Reports
                if (reportDao != null) {
                    for (ir in parsedReports) {
                        reportDao.insertReport(ir.copy(id = 0))
                        inspectionRestored++
                    }
                }

                // 4. Stok Hareketleri (StockLog / Satış / Fire)
                if (stockLogDao != null && parsedStockLogs.isNotEmpty()) {
                    if (!mergeWithExisting) {
                        stockLogDao.insertAll(parsedStockLogs.map { it.copy(id = 0) })
                        stockLogsRestored = parsedStockLogs.size
                    } else {
                        val existingLogs = stockLogDao.getAllLogsList()
                        val existingKeys = existingLogs.map { "${it.barcode}_${it.actionType}_${it.timestamp}" }.toSet()
                        val toInsert = mutableListOf<StockLog>()
                        for (log in parsedStockLogs) {
                            val key = "${log.barcode}_${log.actionType}_${log.timestamp}"
                            if (!existingKeys.contains(key)) {
                                toInsert.add(log.copy(id = 0))
                                stockLogsRestored++
                            }
                        }
                        if (toInsert.isNotEmpty()) {
                            stockLogDao.insertAll(toInsert)
                        }
                    }
                }

                // 5. Envanter Takip Kayıtları (InventoryAuditEntity)
                if (parsedInventoryAudits.isNotEmpty()) {
                    if (!mergeWithExisting) {
                        effectiveInventoryAuditDao.insertAllAudits(parsedInventoryAudits.map { it.copy(id = 0) })
                        inventoryAuditsRestored = parsedInventoryAudits.size
                    } else {
                        val existingAudits = effectiveInventoryAuditDao.getAllAuditsList()
                        val existingByKey = existingAudits.associateBy {
                            "${normalizeBackupAuditCategoryKey(it.category)}_${it.auditDateMillis}_${it.createdAt}"
                        }
                        val toInsert = mutableListOf<InventoryAuditEntity>()
                        for (audit in parsedInventoryAudits) {
                            val key = "${normalizeBackupAuditCategoryKey(audit.category)}_${audit.auditDateMillis}_${audit.createdAt}"
                            val match = existingByKey[key]
                            if (match == null) {
                                toInsert.add(audit.copy(id = 0))
                                inventoryAuditsRestored++
                            } else if (audit.updatedAt > match.updatedAt) {
                                effectiveInventoryAuditDao.updateAudit(audit.copy(id = match.id))
                                inventoryAuditsRestored++
                            }
                        }
                        if (toInsert.isNotEmpty()) {
                            effectiveInventoryAuditDao.insertAllAudits(toInsert)
                        }
                    }
                }
            }

            // 6. Takip Sayfası Kayıtlarını Yükle (Sadece veritabanı işlemi başarıyla bittikten sonra)
            if (parsedDepoRecords.isNotEmpty() || !mergeWithExisting) {
                if (!mergeWithExisting) {
                    DepoIadeManager.clearAllRecords(context)
                    DepoIadeManager.saveRecords(context, parsedDepoRecords)
                    depoRestored = parsedDepoRecords.size
                } else {
                    val existingDepo = DepoIadeManager.loadRecords(context).toMutableList()
                    val existingIds = existingDepo.map { it.id }.toSet()
                    for (rec in parsedDepoRecords) {
                        if (existingIds.contains(rec.id)) {
                            val idx = existingDepo.indexOfFirst { it.id == rec.id }
                            if (idx >= 0) existingDepo[idx] = rec
                        } else {
                            existingDepo.add(rec)
                        }
                        depoRestored++
                    }
                    DepoIadeManager.saveRecords(context, existingDepo)
                }
            }

            val sktWithDateCount = parsedProducts.count { it.sktTarihi > 0L }
            val message = buildString {
                append("Yedek başarıyla geri yüklendi!\n")
                append("• $productsRestored ürün")
                if (sktWithDateCount > 0) {
                    append(" ($sktWithDateCount SKT & adet kaydı)")
                }
                append("\n")
                append("• $depoRestored takip kaydı\n")
                append("• $adetselRestored adetsel sayım kaydı")
                if (stockLogsRestored > 0) {
                    append("\n• $stockLogsRestored stok hareketi (satış/fire)")
                }
                if (inventoryAuditsRestored > 0) {
                    append("\n• $inventoryAuditsRestored envanter takip kaydı")
                }
                append(" aktarıldı.")
                if (inventoryAuditsRestored > 0) {
                    append("\n✅ Envanter kayıtları geri yüklendi.")
                } else if (parsedInventoryAudits.isNotEmpty()) {
                    append("\nℹ️ Envanter kayıtları zaten güncel.")
                }
            }

            BackupRestoreResult(
                success = true,
                message = message,
                productsRestored = productsRestored,
                sktEntriesRestored = sktWithDateCount,
                depoRecordsRestored = depoRestored,
                adetselRecordsRestored = adetselRestored,
                inspectionReportsRestored = inspectionRestored,
                stockLogsRestored = stockLogsRestored,
                inventoryAuditsRestored = inventoryAuditsRestored,
                remindersRestored = remindersRestored
            )
        } catch (e: Exception) {
            e.printStackTrace()
            BackupRestoreResult(
                success = false,
                message = "Yedek geri yüklenirken hata oluştu: ${e.localizedMessage}"
            )
        }
    }

    /**
     * Safe schema evolution parser: extracts product from diverse key names & missing fields.
     */
    private fun parseProductFromFlexibleJson(obj: JSONObject): Product? {
        val barkod = obj.optString("barkod", "")
            .ifBlank { obj.optString("barcode", "") }
            .ifBlank { obj.optString("ean", "") }
            .ifBlank { obj.optString("gtin", "") }
            .trim()

        val urunAdi = obj.optString("urunAdi", "")
            .ifBlank { obj.optString("urun_adi", "") }
            .ifBlank { obj.optString("name", "") }
            .ifBlank { obj.optString("productName", "") }
            .ifBlank { obj.optString("title", "") }
            .trim()

        if (barkod.isBlank() && urunAdi.isBlank()) return null

        val urunKodu = obj.optString("urunKodu", "")
            .ifBlank { obj.optString("urun_kodu", "") }
            .ifBlank { obj.optString("code", "") }
            .ifBlank { obj.optString("itemCode", "") }
            .trim()
            .ifBlank { "0000" }

        val kategori = obj.optString("kategori", "")
            .ifBlank { obj.optString("category", "") }
            .ifBlank { "Genel" }
            .trim()

        val rawSkt = obj.optLong("sktTarihi", 0L)
        val sktTarihi = if (rawSkt > 0L) rawSkt else {
            val exp = obj.optLong("expiryDate", 0L)
            if (exp > 0L) exp else {
                val expStr = obj.optString("expiryDate", "").ifBlank { obj.optString("skt", "") }
                parseDateStringToMillis(expStr)
            }
        }

        val stokAdedi = obj.optInt("stokAdedi", -1).let {
            if (it >= 0) it else obj.optInt("quantity", -1).let { q ->
                if (q >= 0) q else obj.optInt("stok", 1)
            }
        }

        val eklenmeTarihi = obj.optLong("eklenmeTarihi", System.currentTimeMillis())
        val isImportant = obj.optBoolean("isImportant", false)
        val sonKontrolTarihi = obj.optLong("sonKontrolTarihi", 0L)
        val fiyat = when {
            obj.has("fiyat") && !obj.isNull("fiyat") -> {
                val d = obj.optDouble("fiyat")
                if (!d.isNaN() && d >= 0.0) d else {
                    val s = obj.optString("fiyat", "")
                    s.replace("₺", "").replace("TL", "", ignoreCase = true).replace(',', '.').trim().toDoubleOrNull()?.takeIf { it >= 0.0 }
                }
            }
            obj.has("price") && !obj.isNull("price") -> {
                val d = obj.optDouble("price")
                if (!d.isNaN() && d >= 0.0) d else {
                    val s = obj.optString("price", "")
                    s.replace("₺", "").replace("TL", "", ignoreCase = true).replace(',', '.').trim().toDoubleOrNull()?.takeIf { it >= 0.0 }
                }
            }
            obj.has("fiyati") && !obj.isNull("fiyati") -> {
                val d = obj.optDouble("fiyati")
                if (!d.isNaN() && d >= 0.0) d else {
                    val s = obj.optString("fiyati", "")
                    s.replace("₺", "").replace("TL", "", ignoreCase = true).replace(',', '.').trim().toDoubleOrNull()?.takeIf { it >= 0.0 }
                }
            }
            else -> null
        }

        val rawProduct = Product(
            id = 0,
            barkod = barkod.ifBlank { urunKodu },
            urunKodu = urunKodu,
            urunAdi = urunAdi.uppercase(Locale.forLanguageTag("tr-TR")).ifBlank { "İSİMSİZ ÜRÜN" },
            kategori = kategori,
            sktTarihi = sktTarihi,
            stokAdedi = stokAdedi,
            eklenmeTarihi = eklenmeTarihi,
            isImportant = isImportant,
            sonKontrolTarihi = sonKontrolTarihi,
            fiyat = fiyat
        )

        return com.example.util.ProductDataHealer.autoHealProduct(rawProduct)
    }

    private fun parseDepoRecordFromFlexibleJson(obj: JSONObject): DepoIadeKaydi? {
        val urunAdi = obj.optString("urunAdi", "").ifBlank { obj.optString("name", "") }.trim()
        if (urunAdi.isBlank()) return null

        val urunKodu = obj.optString("urunKodu", "").trim().takeIf { it.isNotBlank() }
        val id = obj.optString("id", "").ifBlank { java.util.UUID.randomUUID().toString() }
        val irsaliyeGorselPath = obj.optString("irsaliyeGorselPath", "").takeIf { it.isNotBlank() }
        val iadeTarihi = obj.optString("iadeTarihi", DepoIadeManager.getTodayDateString())
        val iadeTarihiMillis = obj.optLong("iadeTarihiMillis", System.currentTimeMillis())
        val redNedeni = obj.optString("redNedeni", IadeRedNedeni.DEPO_KABUL_ETMEDI.displayName)
        val aciklama = obj.optString("aciklama", "").ifBlank { obj.optString("notes", "") }

        val oncelik = try {
            IadeOncelik.valueOf(obj.optString("oncelik", "NORMAL"))
        } catch (e: Exception) {
            IadeOncelik.NORMAL
        }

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

        val hatirlatmaTarihi = obj.optString("hatirlatmaTarihi", "")
        val hatirlatmaTarihiMillis = if (obj.has("hatirlatmaTarihiMillis") && !obj.isNull("hatirlatmaTarihiMillis")) {
            obj.optLong("hatirlatmaTarihiMillis")
        } else null

        val olusturmaTarihiMillis = obj.optLong("olusturmaTarihiMillis", System.currentTimeMillis())
        val guncellemeTarihiMillis = obj.optLong("guncellemeTarihiMillis", System.currentTimeMillis())

        return DepoIadeKaydi(
            id = id,
            urunAdi = urunAdi,
            urunKodu = urunKodu,
            irsaliyeGorselPath = irsaliyeGorselPath,
            iadeTarihi = iadeTarihi,
            iadeTarihiMillis = iadeTarihiMillis,
            redNedeni = redNedeni,
            aciklama = aciklama,
            oncelik = oncelik,
            durum = durum,
            hatirlatmaTarihi = hatirlatmaTarihi,
            hatirlatmaTarihiMillis = hatirlatmaTarihiMillis,
            olusturmaTarihiMillis = olusturmaTarihiMillis,
            guncellemeTarihiMillis = guncellemeTarihiMillis,
            isArchived = obj.optBoolean("isArchived", false)
        )
    }

    private fun parseInspectionReportFromJson(obj: JSONObject): InspectionReport? {
        val reyon = obj.optString("reyonAdi", "").ifBlank { "Dolap Ürünleri" }
        return InspectionReport(
            id = 0,
            tarih = obj.optLong("tarih", System.currentTimeMillis()),
            reyonAdi = reyon,
            tarananUrunSayisi = obj.optInt("tarananUrunSayisi", 0),
            suresiGecenSayisi = obj.optInt("suresiGecenSayisi", 0),
            kritikUrunSayisi = obj.optInt("kritikUrunSayisi", 0),
            fireTutari = obj.optDouble("fireTutari", 0.0)
        )
    }

    private fun parseAdetselKayitFromJson(obj: JSONObject): AdetselKayit? {
        val urunAdi = obj.optString("urunAdi", "")
            .ifBlank { obj.optString("name", "") }
            .ifBlank { obj.optString("urun_adi", "") }
            .trim()
        val barkod = obj.optString("barkod", "")
            .ifBlank { obj.optString("barcode", "") }
            .trim()
        val urunKodu = obj.optString("urunKodu", "")
            .ifBlank { obj.optString("code", "") }
            .ifBlank { obj.optString("urun_kodu", "") }
            .trim()

        if (urunAdi.isBlank() && barkod.isBlank() && urunKodu.isBlank()) return null

        return AdetselKayit(
            id = 0,
            productId = obj.optInt("productId", 0),
            urunAdi = urunAdi.ifBlank { "İSİMSİZ ÜRÜN" },
            urunKodu = urunKodu,
            barkod = barkod,
            kategori = obj.optString("kategori", "Genel").ifBlank { "Genel" },
            eklenmeTarihi = obj.optLong("eklenmeTarihi", System.currentTimeMillis()),
            yapildiMi = obj.optBoolean("yapildiMi", false),
            sayimSonucu = obj.optString("sayimSonucu", ""),
            beklenenAdet = obj.optInt("beklenenAdet", 0),
            sayilanAdet = obj.optInt("sayilanAdet", 0),
            farkAdet = obj.optInt("farkAdet", 0),
            notlar = obj.optString("notlar", ""),
            islemTarihi = obj.optLong("islemTarihi", 0L)
        )
    }

    private fun normalizeBackupAuditCategoryKey(rawCategory: String): String {
        return rawCategory
            .trim()
            .uppercase(Locale.forLanguageTag("tr-TR"))
            .replace('-', '_')
            .replace(' ', '_')
    }

    private fun parseInventoryAuditFromJson(obj: JSONObject): InventoryAuditEntity? {
        val category = obj.optString("category", "")
            .ifBlank { obj.optString("kategori", "") }
            .trim()
        if (category.isBlank()) return null

        val auditDateMillis = obj.optLong("auditDateMillis", System.currentTimeMillis())
        val revenue = obj.optDouble("revenue", 0.0).let { if (it.isNaN() || it < 0.0) 0.0 else it }
        val fireCost = obj.optDouble("fireCost", 0.0).let { if (it.isNaN() || it < 0.0) 0.0 else it }
        val targetRatio = obj.optDouble("targetRatio", 0.0).let { if (it.isNaN() || it < 0.0) 0.0 else it }
        val notes = obj.optString("notes", "").ifBlank { obj.optString("notlar", "") }
        val createdAt = obj.optLong("createdAt", auditDateMillis)
        val updatedAt = obj.optLong("updatedAt", createdAt).let { if (it > 0L) it else createdAt }
        val auditPeriod = if (obj.has("auditPeriod") && !obj.isNull("auditPeriod")) {
            obj.optString("auditPeriod", "").trim()
        } else {
            computeAuditPeriod(updatedAt)
        }

        return InventoryAuditEntity(
            id = 0,
            category = category,
            auditDateMillis = auditDateMillis,
            revenue = revenue,
            fireCost = fireCost,
            targetRatio = targetRatio,
            notes = notes,
            createdAt = createdAt,
            updatedAt = updatedAt,
            auditPeriod = auditPeriod
        )
    }

    private fun parseDateStringToMillis(dateStr: String): Long {
        if (dateStr.isBlank()) return 0L
        val trimmed = dateStr.trim()
        val zone = ZoneId.systemDefault()
        for (formatter in parseDateFormatters) {
            try {
                return LocalDate.parse(trimmed, formatter)
                    .atStartOfDay(zone)
                    .toInstant()
                    .toEpochMilli()
            } catch (_: Exception) {
                // Try next format
            }
        }
        return try {
            LocalDateTime.parse(trimmed, isoExportFormatter)
                .atZone(zone)
                .toInstant()
                .toEpochMilli()
        } catch (_: Exception) {
            0L
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val exp = (Math.log(bytes.toDouble()) / Math.log(1024.0)).toInt()
        val pre = "KMGTPE"[exp - 1]
        return String.format(Locale.US, "%.1f %sB", bytes / Math.pow(1024.0, exp.toDouble()), pre)
    }

    private fun rotateBackups(dir: File, maxFiles: Int) {
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".json") } ?: return
        if (files.size > maxFiles) {
            val sorted = files.sortedBy { it.lastModified() }
            val toDeleteCount = files.size - maxFiles
            for (i in 0 until toDeleteCount) {
                sorted[i].delete()
            }
        }
    }
}
