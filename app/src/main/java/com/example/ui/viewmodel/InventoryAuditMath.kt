package com.example.ui.viewmodel

import com.example.data.InventoryAuditEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class MonthEndProjectionResult(
    val elapsedCalendarDays: Long,
    val daysInMonth: Int,
    val dailyAverageRevenue: Double,
    val dailyAverageFireCost: Double,
    val projectedMonthEndRevenue: Double,
    val projectedMonthEndFireCost: Double,
    val projectedMonthEndRatio: Double,
    val remainingDaysInMonth: Int = 0,
    val isDeltaBased: Boolean = false
)

fun millisToLocalDate(
    millis: Long,
    zoneId: ZoneId = ZoneId.systemDefault()
): LocalDate {
    val safeMillis = if (millis > 0L) millis else System.currentTimeMillis()
    return Instant.ofEpochMilli(safeMillis).atZone(zoneId).toLocalDate()
}

/**
 * İki kayıt arasındaki gerçek takvim günü farkını hesaplar.
 * Aynı gün veya ters sıra durumunda bölme hatasını önlemek için en az 1 gün döner.
 */
fun calculateCalendarDaysBetween(
    previousMillis: Long,
    currentMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault()
): Long {
    if (previousMillis <= 0L || currentMillis <= 0L) return 1L
    val prevDate = Instant.ofEpochMilli(previousMillis).atZone(zoneId).toLocalDate()
    val currDate = Instant.ofEpochMilli(currentMillis).atZone(zoneId).toLocalDate()
    return ChronoUnit.DAYS.between(prevDate, currDate).coerceAtLeast(1L)
}

/**
 * Parçalı Envanter haftalık veri girişlerinde `auditDateMillis` sayım başlangıç tarihine sabitlenmiş olabilir;
 * diğer akışlarda `auditDateMillis` doğrudan her kaydın kendi tarihidir.
 * Tarihler birbirinden farklı günlere sahipse `auditDateMillis` kullanılır, aksi halde `updatedAt`/`createdAt` esas alınır.
 */
fun shouldUseAuditDateDirectly(
    audits: List<InventoryAuditEntity>,
    zoneId: ZoneId = ZoneId.systemDefault()
): Boolean {
    if (audits.isEmpty()) return true
    val resolveUpdateDate = { audit: InventoryAuditEntity ->
        val updateTs = when {
            audit.updatedAt > 0L -> audit.updatedAt
            audit.createdAt > 0L -> audit.createdAt
            else -> audit.auditDateMillis
        }
        millisToLocalDate(updateTs, zoneId)
    }
    val hasLockedAuditDate = audits
        .groupBy { millisToLocalDate(it.auditDateMillis, zoneId) }
        .values
        .any { sameAuditDayGroup ->
            sameAuditDayGroup.map(resolveUpdateDate).distinct().size > 1
        }
    if (hasLockedAuditDate) return false

    val distinctAuditDays = audits
        .map { millisToLocalDate(it.auditDateMillis, zoneId) }
        .distinct()
        .size
    val distinctUpdateDays = audits
        .map(resolveUpdateDate)
        .distinct()
        .size
    return distinctAuditDays > 1 && distinctAuditDays >= distinctUpdateDays
}

fun resolveAuditRecordTimestamp(
    audit: InventoryAuditEntity,
    useAuditDateDirectly: Boolean
): Long {
    return if (useAuditDateDirectly) {
        when {
            audit.auditDateMillis > 0L -> audit.auditDateMillis
            audit.updatedAt > 0L -> audit.updatedAt
            else -> audit.createdAt
        }
    } else {
        when {
            audit.updatedAt > 0L -> audit.updatedAt
            audit.createdAt > 0L -> audit.createdAt
            else -> audit.auditDateMillis
        }
    }
}

fun chronologicalAuditComparator(useAuditDateDirectly: Boolean): Comparator<InventoryAuditEntity> {
    return compareBy<InventoryAuditEntity> { resolveAuditRecordTimestamp(it, useAuditDateDirectly) }
        .thenBy { it.auditDateMillis }
        .thenBy { it.updatedAt }
        .thenBy { it.createdAt }
        .thenBy { it.id }
}

/**
 * Önceki kayıt ile mevcut kayıt arasındaki gerçek takvim günü farkına bölerek
 * günlük ortalama satış farkını hesaplar:
 * gunlukOrtalamaSatis = (currentRecord.revenue - previousRecord.revenue) / gecenGun
 */
fun calculateDailyAverageSales(
    previousRecord: InventoryAuditEntity,
    currentRecord: InventoryAuditEntity,
    useAuditDateDirectly: Boolean = true,
    zoneId: ZoneId = ZoneId.systemDefault()
): Pair<Double, Long> {
    val prevMillis = resolveAuditRecordTimestamp(previousRecord, useAuditDateDirectly)
    val currMillis = resolveAuditRecordTimestamp(currentRecord, useAuditDateDirectly)
    val gecenGun = calculateCalendarDaysBetween(prevMillis, currMillis, zoneId)
    val farkCiro = currentRecord.revenue.coerceAtLeast(0.0) - previousRecord.revenue.coerceAtLeast(0.0)
    val gunlukOrtalamaSatis = farkCiro / gecenGun.toDouble()
    return gunlukOrtalamaSatis to gecenGun
}

/**
 * Ay sonu tahmini ciro ve fire projeksiyonunu hesaplar:
 * - İki veya daha fazla farklı güne ait kayıt varsa ve son ciro ilk cirodan büyükse,
 *   ilk kaydın zaten birikmiş kümülatif tutarını tüm güne bölmek yerine gerçek günlük artış hızı
 *   (`(son - ilk) / aradaki takvim günü`) kullanılır.
 * - Ay sonu tahmini = `mevcut toplam + (günlük ortalama hız × ayda kalan gün)`.
 *   Böylece ay ortasında başlanan kayıtlarda veya döngü sıfırlamalarında tahmin şişmez.
 */
fun calculateMonthEndProjection(
    records: List<InventoryAuditEntity>,
    latestAudit: InventoryAuditEntity,
    zoneId: ZoneId = ZoneId.systemDefault()
): MonthEndProjectionResult {
    val pool = if (records.isNotEmpty()) records else listOf(latestAudit)
    val useAuditDate = shouldUseAuditDateDirectly(pool, zoneId)
    val chronological = pool.sortedWith(chronologicalAuditComparator(useAuditDate))

    val firstRecord = chronological.first()
    val lastRecord = chronological.last()

    val firstMillis = resolveAuditRecordTimestamp(firstRecord, useAuditDate)
    val lastMillis = resolveAuditRecordTimestamp(lastRecord, useAuditDate)

    val firstDate = millisToLocalDate(firstMillis, zoneId)
    val latestDate = millisToLocalDate(lastMillis, zoneId)

    val rawDeltaDays = ChronoUnit.DAYS.between(firstDate, latestDate)
    val gecenGun = rawDeltaDays.coerceAtLeast(1L)
    val ayinGunu = latestDate.lengthOfMonth().coerceAtLeast(1)
    val kalanGun = (ayinGunu - latestDate.dayOfMonth).coerceAtLeast(0)

    val ciro = latestAudit.revenue.coerceAtLeast(0.0)
    val fire = latestAudit.fireCost.coerceAtLeast(0.0)

    val firstRev = firstRecord.revenue.coerceAtLeast(0.0)
    val lastRev = lastRecord.revenue.coerceAtLeast(0.0)
    val firstFire = firstRecord.fireCost.coerceAtLeast(0.0)
    val lastFire = lastRecord.fireCost.coerceAtLeast(0.0)

    val hasValidDeltaSpan = chronological.size >= 2 && rawDeltaDays >= 1L && lastRev > firstRev
    val gunlukOrtCiro: Double
    val gunlukOrtFire: Double
    val isDeltaBased: Boolean

    if (hasValidDeltaSpan) {
        val deltaDaysDouble = rawDeltaDays.toDouble()
        gunlukOrtCiro = (lastRev - firstRev).coerceAtLeast(0.0) / deltaDaysDouble
        gunlukOrtFire = (lastFire - firstFire).coerceAtLeast(0.0) / deltaDaysDouble
        isDeltaBased = true
    } else {
        val auditStartMillis = lastRecord.auditDateMillis
        val spanDays = if (auditStartMillis > 0L &&
            millisToLocalDate(auditStartMillis, zoneId).isBefore(latestDate)
        ) {
            ChronoUnit.DAYS.between(millisToLocalDate(auditStartMillis, zoneId), latestDate).coerceAtLeast(1L)
        } else {
            gecenGun
        }
        gunlukOrtCiro = ciro / spanDays.toDouble()
        gunlukOrtFire = fire / spanDays.toDouble()
        isDeltaBased = false
    }

    val tahminiAySonuCiro = ciro + (gunlukOrtCiro * kalanGun.toDouble())
    val tahminiAySonuFire = fire + (gunlukOrtFire * kalanGun.toDouble())
    val tahminiAySonuOrani = if (tahminiAySonuCiro > 0.0) {
        (tahminiAySonuFire / tahminiAySonuCiro) * 100.0
    } else if (tahminiAySonuFire > 0.0) {
        100.0
    } else {
        0.0
    }

    return MonthEndProjectionResult(
        elapsedCalendarDays = gecenGun,
        daysInMonth = ayinGunu,
        dailyAverageRevenue = gunlukOrtCiro,
        dailyAverageFireCost = gunlukOrtFire,
        projectedMonthEndRevenue = tahminiAySonuCiro,
        projectedMonthEndFireCost = tahminiAySonuFire,
        projectedMonthEndRatio = tahminiAySonuOrani,
        remainingDaysInMonth = kalanGun,
        isDeltaBased = isDeltaBased
    )
}

/**
 * Parçalı envanterde iki ardışık kayıt arasında yeni bir sayım döngüsü sıfırlaması olup olmadığını tespit eder.
 * Küçük yazım düzeltmeleri sıfırlama sayılmaz; yalnızca %50'den büyük düşüş veya ileri alınmış auditDateMillis sıfırlama kabul edilir.
 */
fun isPeriodicCycleResetRecord(
    previousRecord: InventoryAuditEntity,
    currentRecord: InventoryAuditEntity,
    useAuditDateDirectly: Boolean,
    zoneId: ZoneId = ZoneId.systemDefault()
): Boolean {
    val prevRev = previousRecord.revenue.coerceAtLeast(0.0)
    val currRev = currentRecord.revenue.coerceAtLeast(0.0)
    if (prevRev <= 0.0 || currRev >= prevRev) return false
    val prevMillis = resolveAuditRecordTimestamp(previousRecord, useAuditDateDirectly)
    val currMillis = resolveAuditRecordTimestamp(currentRecord, useAuditDateDirectly)
    if (prevMillis <= 0L || currMillis <= 0L) return false
    if (!millisToLocalDate(currMillis, zoneId).isAfter(millisToLocalDate(prevMillis, zoneId))) {
        return false
    }
    val auditDateMovedForward = previousRecord.auditDateMillis > 0L &&
        currentRecord.auditDateMillis > 0L &&
        millisToLocalDate(currentRecord.auditDateMillis, zoneId)
            .isAfter(millisToLocalDate(previousRecord.auditDateMillis, zoneId))
    val isMajorDropReset = currRev > 0.0 && currRev < (prevRev * 0.5)
    return isMajorDropReset || auditDateMovedForward
}

/**
 * Parçalı envanter kayıtları arasından yalnızca en son aktif sayım döngüsüne ait kayıtları döndürür.
 * Böylece Ay Sonu Projeksiyonu önceki döngünün başlangıç tarihini kullanarak geçen günü şişirmez.
 */
fun filterAuditsForLatestPeriodicCycle(
    audits: List<InventoryAuditEntity>,
    zoneId: ZoneId = ZoneId.systemDefault()
): List<InventoryAuditEntity> {
    if (audits.size <= 1) return audits
    val useAuditDate = shouldUseAuditDateDirectly(audits, zoneId)
    val chronological = audits.sortedWith(chronologicalAuditComparator(useAuditDate))
    var cycleStartIndex = 0
    for (i in 1 until chronological.size) {
        if (isPeriodicCycleResetRecord(chronological[i - 1], chronological[i], useAuditDate, zoneId)) {
            cycleStartIndex = i
        }
    }
    return chronological.subList(cycleStartIndex, chronological.size)
}

fun parseTurkishDecimalInput(
    raw: String,
    allowThreeDigitThousandsDots: Boolean = true
): Double {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return 0.0
    val normalized = when {
        trimmed.contains('.') && trimmed.contains(',') ->
            trimmed.replace(".", "").replace(',', '.')
        trimmed.count { it == '.' } > 1 ->
            trimmed.replace(".", "")
        allowThreeDigitThousandsDots && Regex("^\\d{1,3}(\\.\\d{3})+$").matches(trimmed) ->
            trimmed.replace(".", "")
        else ->
            trimmed.replace(',', '.')
    }
    return normalized.toDoubleOrNull() ?: 0.0
}

private val TURKISH_LOCALE = java.util.Locale.forLanguageTag("tr-TR")

private val MONTH_NAME_TO_NUMBER = mapOf(
    "ocak" to 1, "oca" to 1, "january" to 1, "jan" to 1,
    "şubat" to 2, "subat" to 2, "şub" to 2, "sub" to 2, "february" to 2, "feb" to 2,
    "mart" to 3, "mar" to 3, "march" to 3,
    "nisan" to 4, "nis" to 4, "april" to 4, "apr" to 4,
    "mayıs" to 5, "mayis" to 5, "may" to 5,
    "haziran" to 6, "haz" to 6, "june" to 6, "jun" to 6,
    "temmuz" to 7, "tem" to 7, "july" to 7, "jul" to 7,
    "ağustos" to 8, "agustos" to 8, "ağu" to 8, "agu" to 8, "august" to 8, "aug" to 8,
    "eylül" to 9, "eylul" to 9, "eyl" to 9, "september" to 9, "sep" to 9,
    "ekim" to 10, "eki" to 10, "october" to 10, "oct" to 10,
    "kasım" to 11, "kasim" to 11, "kas" to 11, "november" to 11, "nov" to 11,
    "aralık" to 12, "aralik" to 12, "ara" to 12, "december" to 12, "dec" to 12
)

private val TURKISH_MONTH_NAMES = listOf(
    "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
    "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"
)

fun resolveContinuousRecordDateMillis(audit: InventoryAuditEntity): Long {
    return when {
        audit.auditDateMillis > 0L -> audit.auditDateMillis
        audit.updatedAt > 0L -> audit.updatedAt
        audit.createdAt > 0L -> audit.createdAt
        else -> System.currentTimeMillis()
    }
}

/**
 * Sürekli envanter dönem bilgisini (ör. "Aralık 2026", "12/2026", "2026-W50" veya boş)
 * karşılaştırılabilir "YYYY-MM" anahtarına dönüştürür.
 */
fun normalizeContinuousPeriodKey(
    rawPeriod: String,
    fallbackDateMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault()
): String {
    val fallbackDate = millisToLocalDate(fallbackDateMillis, zoneId)
    val cleaned = rawPeriod.substringBefore("•").trim()
    if (cleaned.isEmpty()) {
        return String.format(java.util.Locale.US, "%04d-%02d", fallbackDate.year, fallbackDate.monthValue)
    }

    Regex("^(\\d{1,2})[./-](\\d{4})$").matchEntire(cleaned)?.let { match ->
        val month = (match.groupValues[1].toIntOrNull() ?: fallbackDate.monthValue).coerceIn(1, 12)
        val year = match.groupValues[2].toIntOrNull() ?: fallbackDate.year
        return String.format(java.util.Locale.US, "%04d-%02d", year, month)
    }

    Regex("^(\\d{4})[./-](\\d{1,2})$").matchEntire(cleaned)?.let { match ->
        val year = match.groupValues[1].toIntOrNull() ?: fallbackDate.year
        val month = (match.groupValues[2].toIntOrNull() ?: fallbackDate.monthValue).coerceIn(1, 12)
        return String.format(java.util.Locale.US, "%04d-%02d", year, month)
    }

    val parts = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
    val monthToken = parts.firstOrNull().orEmpty().lowercase(TURKISH_LOCALE)
    val mappedMonth = MONTH_NAME_TO_NUMBER[monthToken]
        ?: MONTH_NAME_TO_NUMBER[monthToken.replace('ı', 'i').replace('ş', 's').replace('ğ', 'g').replace('ü', 'u')]
    if (mappedMonth != null) {
        val explicitYear = parts.getOrNull(1)?.takeIf { it.all(Char::isDigit) && it.length == 4 }?.toIntOrNull()
        val year = explicitYear ?: fallbackDate.year
        return String.format(java.util.Locale.US, "%04d-%02d", year, mappedMonth)
    }

    return String.format(java.util.Locale.US, "%04d-%02d", fallbackDate.year, fallbackDate.monthValue)
}

fun formatContinuousPeriodKeyLabel(periodKey: String): String {
    val parts = periodKey.split("-")
    val year = parts.getOrNull(0)?.toIntOrNull()
    val month = parts.getOrNull(1)?.toIntOrNull()
    return if (year != null && month != null && month in 1..12) {
        "${TURKISH_MONTH_NAMES[month - 1]} $year"
    } else {
        periodKey
    }
}

fun filterAuditsForContinuousPeriod(
    audits: List<InventoryAuditEntity>,
    activePeriod: String,
    fallbackDateMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault()
): List<InventoryAuditEntity> {
    if (audits.isEmpty()) return emptyList()
    val targetKey = normalizeContinuousPeriodKey(activePeriod, fallbackDateMillis, zoneId)
    return audits
        .filter { audit ->
            normalizeContinuousPeriodKey(
                rawPeriod = audit.auditPeriod,
                fallbackDateMillis = resolveContinuousRecordDateMillis(audit),
                zoneId = zoneId
            ) == targetKey
        }
        .sortedWith(
            compareBy<InventoryAuditEntity> { resolveContinuousRecordDateMillis(it) }
                .thenBy { it.createdAt }
                .thenBy { it.updatedAt }
                .thenBy { it.id }
        )
}

data class ContinuousChartPoint(
    val audit: InventoryAuditEntity,
    val dateMillis: Long,
    val ratioPercent: Double?,
    val isZeroRevenueWithFire: Boolean
)

data class ContinuousPeriodTrendSummary(
    val previousRatio: Double?,
    val latestRatio: Double?,
    val diffFromPrevious: Double?,
    val displayStartRatio: Double,
    val displayMinRatio: Double,
    val displayLatestRatio: Double,
    val zeroRatioSkippedCount: Int,
    val hasValidComparison: Boolean,
    val isImproved: Boolean,
    val isWorsened: Boolean
)

/**
 * Sürekli envanter dönem trend özetini hesaplar:
 * - Üst rozet ve iyileşme/kötüleşme karşılaştırması bir ÖNCEKİ geçerli kayıt ile SON kayıt arasında yapılır.
 * - "Baş" ve "Min" etiketleri, dönem içinde sıfırdan büyük fire oranı varsa firesiz (%0) günler yerine
 *   gerçek fire başlangıç yüzdesi ve en düşük fire yüzdesini gösterir.
 */
fun computeContinuousPeriodTrendSummary(
    validPoints: List<ContinuousChartPoint>
): ContinuousPeriodTrendSummary {
    if (validPoints.isEmpty()) {
        return ContinuousPeriodTrendSummary(
            previousRatio = null,
            latestRatio = null,
            diffFromPrevious = null,
            displayStartRatio = 0.0,
            displayMinRatio = 0.0,
            displayLatestRatio = 0.0,
            zeroRatioSkippedCount = 0,
            hasValidComparison = false,
            isImproved = false,
            isWorsened = false
        )
    }

    val allRatios = validPoints.map { it.ratioPercent ?: 0.0 }
    val nonZeroRatios = allRatios.filter { it > 0.0001 }
    val hasNonZero = nonZeroRatios.isNotEmpty()

    val displayStartRatio = if (hasNonZero) nonZeroRatios.first() else allRatios.first()
    val displayMinRatio = if (hasNonZero) nonZeroRatios.minOrNull() ?: 0.0 else allRatios.minOrNull() ?: 0.0
    val displayLatestRatio = allRatios.last()
    val zeroRatioSkippedCount = if (hasNonZero) allRatios.size - nonZeroRatios.size else 0

    val hasValidComparison = validPoints.size >= 2
    val previousRatio = if (hasValidComparison) allRatios[allRatios.lastIndex - 1] else null
    val latestRatio = allRatios.last()
    val diffFromPrevious = if (previousRatio != null) latestRatio - previousRatio else null

    return ContinuousPeriodTrendSummary(
        previousRatio = previousRatio,
        latestRatio = latestRatio,
        diffFromPrevious = diffFromPrevious,
        displayStartRatio = displayStartRatio,
        displayMinRatio = displayMinRatio,
        displayLatestRatio = displayLatestRatio,
        zeroRatioSkippedCount = zeroRatioSkippedCount,
        hasValidComparison = hasValidComparison,
        isImproved = hasValidComparison && (diffFromPrevious ?: 0.0) < -0.0001,
        isWorsened = hasValidComparison && (diffFromPrevious ?: 0.0) > 0.0001
    )
}

fun buildContinuousChartPoints(
    chronologicalAudits: List<InventoryAuditEntity>
): List<ContinuousChartPoint> {
    return chronologicalAudits.map { item ->
        val rev = item.revenue.coerceAtLeast(0.0)
        val fire = item.fireCost.coerceAtLeast(0.0)
        val zeroRevWithFire = rev <= 0.0 && fire > 0.0
        val ratio = when {
            zeroRevWithFire -> null
            rev > 0.0 -> (fire / rev) * 100.0
            else -> 0.0
        }
        ContinuousChartPoint(
            audit = item,
            dateMillis = resolveContinuousRecordDateMillis(item),
            ratioPercent = ratio,
            isZeroRevenueWithFire = zeroRevWithFire
        )
    }
}
