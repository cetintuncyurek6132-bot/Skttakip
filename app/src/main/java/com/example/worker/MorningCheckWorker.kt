package com.example.worker

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import com.example.data.DepoIadeManager
import com.example.data.ExpiryStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.concurrent.TimeUnit

class MorningCheckWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        return withContext(Dispatchers.IO) {
            try {
                performDirectCheckAndNotify(context)
                Result.success()
            } catch (e: Exception) {
                Log.e("MorningCheckWorker", "Work failed", e)
                Result.retry()
            }
        }
    }

    companion object {
        const val CHANNEL_ID = "skt_alerts_channel"
        const val WORK_NAME = "skt_morning_periodic_check"
        private const val NOTIFICATION_ID = 1001
        private const val TAKIP_NOTIFICATION_ID = 1002
        private const val ALARM_REQUEST_CODE = 2001

        /**
         * Checks products from database and triggers a rich notification.
         */
        suspend fun performDirectCheckAndNotify(context: Context) {
            val prefs = context.getSharedPreferences("app_settings_prefs", Context.MODE_PRIVATE)
            val morningReminderEnabled = prefs.getBoolean("morning_reminder", true)
            val criticalAlertEnabled = prefs.getBoolean("critical_alert", true)
            if (!morningReminderEnabled && !criticalAlertEnabled) {
                return
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                if (!hasPermission) {
                    return
                }
            }

            val db = AppDatabase.getDatabase(context)
            val products = try {
                db.productDao().getAllProductsList()
            } catch (e: Exception) {
                emptyList()
            }

            val validProducts = products.filter { !it.isDeleted && it.sktTarihi > 0L && it.stokAdedi > 0 }
            val overdue2DaysUnremoved = validProducts.filter { it.getRemainingDays() <= -2 }
            val expired = validProducts.filter { it.getExpiryStatus() == ExpiryStatus.EXPIRED }
            val critical = validProducts.filter { it.getExpiryStatus() == ExpiryStatus.CRITICAL }
            val totalRiskCount = expired.size + critical.size
            val dueTakipRecords = DepoIadeManager.getDueReminderRecords(context)

            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            createNotificationChannel(notificationManager)

            if (dueTakipRecords.isNotEmpty()) {
                val takipIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("navigate_to", "takip")
                }
                val takipPendingIntent = PendingIntent.getActivity(
                    context,
                    TAKIP_NOTIFICATION_ID,
                    takipIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val takipSummary = dueTakipRecords.take(3).joinToString("\n") {
                    "• ${it.urunAdi} (${it.redNedeni})"
                }
                val takipBuilder = NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification_skt)
                    .setContentTitle("📦 ${dueTakipRecords.size} İade / Depo Takip Hatırlatması")
                    .setContentText("Kontrol zamanı gelen iade takip kayıtlarınız var.")
                    .setStyle(
                        NotificationCompat.BigTextStyle()
                            .bigText("Kontrol bekleyen iade/depo kayıtları:\n$takipSummary\n\nDetayları görmek için dokunun.")
                    )
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setCategory(NotificationCompat.CATEGORY_REMINDER)
                    .setAutoCancel(true)
                    .setContentIntent(takipPendingIntent)
                notificationManager.notify(TAKIP_NOTIFICATION_ID, takipBuilder.build())
            }

            if (totalRiskCount > 0 && !criticalAlertEnabled && !morningReminderEnabled) {
                return
            }
            if (totalRiskCount == 0 && !morningReminderEnabled) {
                return
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("navigate_to", "products")
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val (title, shortText, bigText) = when {
                overdue2DaysUnremoved.isNotEmpty() -> {
                    val overdueSummary = overdue2DaysUnremoved.take(4).joinToString("\n") {
                        "• ${it.urunAdi} (${it.getRemainingDays()} gün - ${it.stokAdedi} Adet Rafta!)"
                    }
                    val totalOverdueStock = overdue2DaysUnremoved.sumOf { it.stokAdedi }
                    Triple(
                        "🛑 DİKKAT: SKT'si 2+ Gün Geçmiş $totalOverdueStock Adet Ürün Rafta!",
                        "${overdue2DaysUnremoved.size} ürünün SKT'si 2 günden fazla geçti ve raftan kaldırılmadı!",
                        "🛑 RAFTAN KALDIRILMAYAN GÜNÜ GEÇMİŞ ÜRÜNLER (${overdue2DaysUnremoved.size} Çeşit / $totalOverdueStock Adet):\n$overdueSummary\n\nMüşteri güvenliği için lütfen bu ürünleri DERHAL raftan kaldırıp imha/iade işlemini tamamlayın."
                    )
                }
                expired.isNotEmpty() && critical.isNotEmpty() -> {
                    val expSummary = expired.take(3).joinToString("\n") { "• ${it.urunAdi} (Süresi Geçti)" }
                    val critSummary = critical.take(3).joinToString("\n") { "• ${it.urunAdi} (${it.getRemainingDays()} gün kaldı)" }
                    Triple(
                        "🚨 $totalRiskCount Üründe SKT Riski Var!",
                        "${expired.size} ürünün süresi doldu, ${critical.size} ürün kritik eşikte.",
                        "🚨 SÜRESİ GEÇENLER (${expired.size}):\n$expSummary\n\n⚠️ KRİTİK ÜRÜNLER (${critical.size}):\n$critSummary\n\nReyonları kontrol etmek için dokunun."
                    )
                }
                expired.isNotEmpty() -> {
                    val expSummary = expired.take(4).joinToString("\n") { "• ${it.urunAdi} (${it.stokAdedi} adet)" }
                    Triple(
                        "🚨 ${expired.size} Ürünün Son Kullanma Tarihi Geçti!",
                        "Reyonda süresi dolmuş ürünler tespit edildi. İade/imha işlemi yapın.",
                        "🚨 SÜRESİ GEÇEN ÜRÜNLER:\n$expSummary\n\nÜrünleri raftan kaldırmak için dokunun."
                    )
                }
                critical.isNotEmpty() -> {
                    val critSummary = critical.take(4).joinToString("\n") { "• ${it.urunAdi} (${it.getRemainingDays()} gün kaldı)" }
                    Triple(
                        "⚠️ ${critical.size} Ürünün SKT Tarihi Yaklaşıyor!",
                        "Kritik eşikteki ürünler için indirim veya öne çekme yapabilirsiniz.",
                        "⚠️ KRİTİK YAKLAŞANLAR:\n$critSummary\n\nDetayları incelemek için dokunun."
                    )
                }
                else -> {
                    Triple(
                        "✅ Günlük SKT Durumu Güncel",
                        "Reyonlar güvende. Kritik veya süresi dolan ürün bulunmuyor.",
                        "✅ Tüm Ürünler Güvende:\nKritik veya süresi geçen ürün bulunmuyor. Ürün listesini incelemek için dokunun."
                    )
                }
            }

            val isUrgentRisk = totalRiskCount > 0 && criticalAlertEnabled
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_skt)
                .setContentTitle(title)
                .setContentText(shortText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
                .setPriority(if (isUrgentRisk) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_LOW)
                .setCategory(if (isUrgentRisk) NotificationCompat.CATEGORY_REMINDER else NotificationCompat.CATEGORY_STATUS)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)

            if (isUrgentRisk) {
                builder.setDefaults(NotificationCompat.DEFAULT_ALL)
            } else {
                builder.setSilent(true)
            }

            notificationManager.notify(NOTIFICATION_ID, builder.build())
        }

        private fun createNotificationChannel(notificationManager: NotificationManager) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "SKT ve Reyon Uyarıları",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Günü geçen, yaklaşan ürünler ve günlük kontrol hatırlatmaları"
                    enableLights(true)
                    enableVibration(true)
                    setShowBadge(true)
                }
                notificationManager.createNotificationChannel(channel)
            }
        }

        /**
         * Schedules WorkManager periodic check and AlarmManager exact alarm for 09:10 SKT notifications.
         */
        fun scheduleDailyMorningCheck(context: Context) {
            // 1. Exact AlarmManager (Doze-mode resilient 09:10 alarm)
            scheduleExactAlarm(context)

            // 2. WorkManager backup check
            try {
                val constraints = Constraints.Builder()
                    .setRequiresBatteryNotLow(false)
                    .build()

                val now = Calendar.getInstance()
                val target = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 9)
                    set(Calendar.MINUTE, 10)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (target.before(now) || target.equals(now)) {
                    target.add(Calendar.DAY_OF_MONTH, 1)
                }
                val initialDelayMillis = target.timeInMillis - now.timeInMillis

                val periodicWorkRequest = PeriodicWorkRequestBuilder<MorningCheckWorker>(
                    24, TimeUnit.HOURS,
                    15, TimeUnit.MINUTES
                )
                    .setConstraints(constraints)
                    .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
                    .build()

                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    periodicWorkRequest
                )
            } catch (e: Exception) {
                Log.w("MorningCheckWorker", "WorkManager schedule failed: ${e.message}")
            }
        }

        fun scheduleExactAlarm(context: Context) {
            try {
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
                val intent = Intent(context, AlarmReceiver::class.java).apply {
                    action = "com.example.action.DAILY_SKT_CHECK"
                }
                val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                } else {
                    PendingIntent.FLAG_UPDATE_CURRENT
                }
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    ALARM_REQUEST_CODE,
                    intent,
                    flags
                )

                val now = Calendar.getInstance()
                val target = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 9)
                    set(Calendar.MINUTE, 10)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (target.before(now) || target.equals(now)) {
                    target.add(Calendar.DAY_OF_MONTH, 1)
                }

                val triggerTimeMillis = target.timeInMillis

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerTimeMillis,
                            pendingIntent
                        )
                    } else {
                        alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerTimeMillis,
                            pendingIntent
                        )
                    }
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTimeMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP,
                        triggerTimeMillis,
                        pendingIntent
                    )
                }
                Log.i("MorningCheckWorker", "Exact alarm scheduled for 09:10 at ${target.time}")
            } catch (e: Exception) {
                Log.w("MorningCheckWorker", "Failed to schedule exact alarm: ${e.message}")
            }
        }

        /**
         * Triggers an immediate notification to test receiving alerts on phone.
         */
        suspend fun triggerTestNotificationDirectly(context: Context) {
            performDirectCheckAndNotify(context)
        }
    }
}
