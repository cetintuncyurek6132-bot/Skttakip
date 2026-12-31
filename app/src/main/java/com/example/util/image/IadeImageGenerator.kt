package com.example.util.image

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import com.example.data.DepoIadeKaydi
import com.example.data.IadeDurumu
import com.example.data.TakipStats
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object IadeImageGenerator {

    private val WHITESPACE_REGEX = Regex("\\s+")
    private val UNSUPPORTED_GLYPH_REGEX = Regex("[\\p{So}\\p{Cs}\\p{Cf}\\uFE0E\\uFE0F\\u200D\\u00A0\\u2028\\u2029\\uFFFC\\uFFFD]")

    private fun sanitizeText(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace("\r\n", " ")
            .replace('\n', ' ')
            .replace('\r', ' ')
            .replace('\t', ' ')
            .replace(UNSUPPORTED_GLYPH_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
    }

    private fun buildLayout(
        text: String,
        paint: TextPaint,
        maxWidth: Int,
        maxLines: Int
    ): StaticLayout {
        val safeWidth = maxWidth.coerceAtLeast(1)
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, safeWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.08f)
            .setIncludePad(false)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
    }

    private data class CardMeasure(
        val record: DepoIadeKaydi,
        val titleLayout: StaticLayout,
        val noteLayout: StaticLayout?,
        val reasonText: String,
        val statusBg: Int,
        val statusText: Int,
        val statusBorder: Int,
        val statusLabel: String,
        val accentColor: Int,
        val cardHeight: Float,
        val badgeWidth: Float
    )

    fun createIadeListBitmap(
        records: List<DepoIadeKaydi>,
        stats: TakipStats? = null
    ): Bitmap? {
        if (records.isEmpty()) return null
        val renderRecords = records.take(100)

        val width = 1080
        val outerPad = 40f
        val contentWidth = width - (outerPad * 2f)
        val headerHeight = 194f
        val summaryTop = headerHeight + 28f
        val summaryHeight = 114f
        val cardsStartY = summaryTop + summaryHeight + 28f
        val cardGap = 20f
        val cardPadX = 28f
        val cardPadTop = 26f
        val cardPadBottom = 22f
        val innerWidth = (contentWidth - (cardPadX * 2f)).toInt()

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 29f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 22f
            typeface = Typeface.DEFAULT
        }
        val badgeMeasurePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 19f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val seqPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 21f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // Kart yüksekliklerini metne göre dinamik hesapla (kesilme ve sıkışma olmasın)
        val measures = renderRecords.mapIndexed { index, record ->
            val (statusBgHex, statusBorderHex, statusTextHex, statusLabel, accentHex) = when (record.durum) {
                IadeDurumu.DEVAM_EDIYOR -> Quint("#FEF3C7", "#FCD34D", "#B45309", "Devam Ediyor", "#D97706")
                IadeDurumu.ONAYLANDI -> Quint("#DCFCE7", "#86EFAC", "#047857", "Onaylandı", "#059669")
                IadeDurumu.REDDEDILDI -> Quint("#FEE2E2", "#FCA5A5", "#B91C1C", "Reddedildi", "#DC2626")
            }

            val badgeW = badgeMeasurePaint.measureText(statusLabel) + 34f
            val seqText = "#${index + 1}"
            val seqReserved = seqPaint.measureText(seqText) + 30f
            val titleMaxW = (innerWidth - seqReserved - badgeW - 20f).toInt()
            val cleanTitle = sanitizeText(record.urunAdi).ifEmpty { "İsimsiz Ürün" }
            val titleLayout = buildLayout(cleanTitle, titlePaint, titleMaxW, 2)

            val cleanNote = sanitizeText(record.aciklama)
            val noteLayout = if (cleanNote.isNotEmpty()) {
                buildLayout(cleanNote, notePaint, innerWidth - 44, 4)
            } else {
                null
            }

            val reasonClean = sanitizeText(record.redNedeni).ifEmpty { "Belirtilmedi" }
            val noteBlockH = if (noteLayout != null) noteLayout.height + 28f + 16f else 0f
            val headerRowH = maxOf(titleLayout.height.toFloat(), 40f)
            val totalCardH = cardPadTop + headerRowH + 18f + 1f + 16f + 30f + 14f + noteBlockH + 34f + cardPadBottom

            CardMeasure(
                record = record,
                titleLayout = titleLayout,
                noteLayout = noteLayout,
                reasonText = reasonClean,
                statusBg = Color.parseColor(statusBgHex),
                statusText = Color.parseColor(statusTextHex),
                statusBorder = Color.parseColor(statusBorderHex),
                statusLabel = statusLabel,
                accentColor = Color.parseColor(accentHex),
                cardHeight = totalCardH,
                badgeWidth = badgeW
            )
        }

        val totalCardsHeight = measures.sumOf { (it.cardHeight + cardGap).toDouble() }.toFloat() -
            if (measures.isNotEmpty()) cardGap else 0f
        val footerHeight = 96f
        val totalHeight = (cardsStartY + totalCardsHeight + footerHeight).toInt()

        val bitmap = try {
            Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
        } catch (_: OutOfMemoryError) {
            return null
        }

        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rectF = RectF()

        // Yumuşak kurumsal arka plan
        canvas.drawColor(Color.parseColor("#EEF2F6"))

        // 1. ÜST HEADER (Modern Slate900 + TurquoisePrimary şerit)
        paint.color = Color.parseColor("#0F172A")
        canvas.drawRect(0f, 0f, width.toFloat(), headerHeight, paint)

        // Sağ üstte sade dekoratif vurgu halkası
        paint.color = Color.parseColor("#14B8A6")
        paint.alpha = 26
        canvas.drawCircle(width - 40f, 20f, 175f, paint)
        paint.alpha = 18
        canvas.drawCircle(width - 150f, headerHeight + 10f, 120f, paint)
        paint.alpha = 255

        // Alt turkuaz vurgu çizgisi
        paint.color = Color.parseColor("#00C2AB")
        canvas.drawRect(0f, headerHeight - 6f, width.toFloat(), headerHeight, paint)

        // Marka ikonu (yuvarlak kare içinde keskin vektör liste/onay ikonu)
        drawBrandIcon(canvas, paint, outerPad, 40f, 76f)

        val titleLeft = outerPad + 98f
        paint.color = Color.parseColor("#5EEAD4")
        paint.textSize = 18f
        paint.letterSpacing = 0.08f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("DEPO & TEDARİK YÖNETİMİ", titleLeft, 66f, paint)
        paint.letterSpacing = 0f

        paint.color = Color.WHITE
        paint.textSize = 40f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("İade ve Depo Takip Raporu", titleLeft, 112f, paint)

        // Tarih & toplam rozetleri
        val sdf = SimpleDateFormat("dd.MM.yyyy • HH:mm", Locale.forLanguageTag("tr-TR"))
        val dateStr = sdf.format(Date())
        paint.textSize = 20f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.color = Color.parseColor("#CBD5E1")
        canvas.drawText("Rapor Tarihi: $dateStr", titleLeft, 152f, paint)

        // Sağ alt toplam kayıt rozeti
        val totalPillText = "${records.size} Kayıt"
        paint.textSize = 20f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val totalPillW = paint.measureText(totalPillText) + 36f
        val totalPillRight = width - outerPad
        val totalPillLeft = totalPillRight - totalPillW
        val totalPillTop = 126f
        rectF.set(totalPillLeft, totalPillTop, totalPillRight, totalPillTop + 38f)
        paint.color = Color.parseColor("#1E293B")
        canvas.drawRoundRect(rectF, 19f, 19f, paint)
        paint.color = Color.parseColor("#334155")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f
        canvas.drawRoundRect(rectF, 19f, 19f, paint)
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#5EEAD4")
        canvas.drawText(totalPillText, totalPillLeft + 18f, totalPillTop + 26f, paint)

        // 2. ÖZET KPI KARTLARI (4 adet, üst renk şeritli, yüksek kontrastlı)
        val computedStats = stats ?: TakipStats(
            toplamKayit = records.size,
            devamEdenSayisi = records.count { it.durum == IadeDurumu.DEVAM_EDIYOR },
            onaylananSayisi = records.count { it.durum == IadeDurumu.ONAYLANDI },
            reddedilenSayisi = records.count { it.durum == IadeDurumu.REDDEDILDI },
            gorselliKayitSayisi = records.count { it.hasGorsel }
        )

        val statGap = 16f
        val statW = (contentWidth - (statGap * 3f)) / 4f
        val statItems = listOf(
            Triple("TOPLAM", "${computedStats.toplamKayit}", "#0D9488"),
            Triple("DEVAM EDEN", "${computedStats.devamEdenSayisi}", "#D97706"),
            Triple("ONAYLANAN", "${computedStats.onaylananSayisi}", "#059669"),
            Triple("REDDEDİLEN", "${computedStats.reddedilenSayisi}", "#DC2626")
        )

        statItems.forEachIndexed { i, (label, count, accentHex) ->
            val left = outerPad + i * (statW + statGap)
            val right = left + statW
            val accentColor = Color.parseColor(accentHex)

            rectF.set(left, summaryTop, right, summaryTop + summaryHeight)
            paint.color = Color.WHITE
            canvas.drawRoundRect(rectF, 18f, 18f, paint)

            paint.color = Color.parseColor("#CBD5E1")
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.5f
            canvas.drawRoundRect(rectF, 18f, 18f, paint)
            paint.style = Paint.Style.FILL

            // Üst renk şeridi
            rectF.set(left + 20f, summaryTop, right - 20f, summaryTop + 6f)
            paint.color = accentColor
            canvas.drawRoundRect(rectF, 3f, 3f, paint)

            // Sayı (büyük ve okunaklı)
            paint.color = accentColor
            paint.textSize = 40f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            val countW = paint.measureText(count)
            canvas.drawText(count, left + (statW - countW) / 2f, summaryTop + 62f, paint)

            // Etiket
            paint.color = Color.parseColor("#475569")
            paint.textSize = 15f
            paint.letterSpacing = 0.04f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            val labelW = paint.measureText(label)
            canvas.drawText(label, left + (statW - labelW) / 2f, summaryTop + 92f, paint)
            paint.letterSpacing = 0f
        }

        // 3. KAYIT KARTLARI
        var currentY = cardsStartY
        measures.forEachIndexed { index, m ->
            val rec = m.record
            val cardLeft = outerPad
            val cardRight = width - outerPad
            val cardTop = currentY
            val cardBottom = cardTop + m.cardHeight

            // Kart gövdesi
            rectF.set(cardLeft, cardTop, cardRight, cardBottom)
            paint.color = Color.WHITE
            canvas.drawRoundRect(rectF, 20f, 20f, paint)

            paint.color = if (rec.isKritik) Color.parseColor("#FCA5A5") else Color.parseColor("#CBD5E1")
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = if (rec.isKritik) 2.5f else 1.5f
            canvas.drawRoundRect(rectF, 20f, 20f, paint)
            paint.style = Paint.Style.FILL

            // Sol üst durum göstergesi (sade ince yuvarlak vurgu şeridi)
            rectF.set(cardLeft, cardTop + 24f, cardLeft + 7f, cardBottom - 24f)
            paint.color = m.accentColor
            canvas.drawRoundRect(rectF, 4f, 4f, paint)

            val innerLeft = cardLeft + cardPadX
            val innerRight = cardRight - cardPadX

            // Sıra numarası rozeti
            val seqText = "#${index + 1}"
            val seqW = seqPaint.measureText(seqText) + 20f
            val seqTop = cardTop + cardPadTop
            rectF.set(innerLeft, seqTop, innerLeft + seqW, seqTop + 36f)
            paint.color = Color.parseColor("#CCFBF1")
            canvas.drawRoundRect(rectF, 10f, 10f, paint)
            seqPaint.color = Color.parseColor("#0F766E")
            canvas.drawText(seqText, innerLeft + 10f, seqTop + 25.5f, seqPaint)

            // Durum rozeti (sağ üst)
            val badgeH = 38f
            val badgeL = innerRight - m.badgeWidth
            rectF.set(badgeL, seqTop, innerRight, seqTop + badgeH)
            paint.color = m.statusBg
            canvas.drawRoundRect(rectF, 10f, 10f, paint)
            paint.color = m.statusBorder
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.5f
            canvas.drawRoundRect(rectF, 10f, 10f, paint)
            paint.style = Paint.Style.FILL
            badgeMeasurePaint.color = m.statusText
            canvas.drawText(m.statusLabel, badgeL + 17f, seqTop + 26f, badgeMeasurePaint)

            // Ürün adı (StaticLayout ile 2 satıra kadar temiz sarmalama)
            val titleX = innerLeft + seqW + 14f
            canvas.save()
            canvas.translate(titleX, seqTop + 2f)
            m.titleLayout.draw(canvas)
            canvas.restore()

            val headerRowH = maxOf(m.titleLayout.height.toFloat(), 40f)
            val dividerY = seqTop + headerRowH + 18f

            // Ayırıcı çizgi
            paint.color = Color.parseColor("#E2E8F0")
            canvas.drawRect(innerLeft, dividerY, innerRight, dividerY + 1.5f, paint)

            // Meta satırı (Neden • Tarih • Kod • Kritik rozeti)
            val metaY = dividerY + 16f
            var cursorX = innerLeft

            // Kritik öncelik rozeti (emoji yerine vektör kırmızı nokta!)
            if (rec.isKritik) {
                val critLabel = "KRİTİK"
                paint.textSize = 17f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                val critW = paint.measureText(critLabel) + 38f
                rectF.set(cursorX, metaY, cursorX + critW, metaY + 30f)
                paint.color = Color.parseColor("#FEE2E2")
                canvas.drawRoundRect(rectF, 8f, 8f, paint)
                paint.color = Color.parseColor("#DC2626")
                canvas.drawCircle(cursorX + 14f, metaY + 15f, 5f, paint)
                canvas.drawText(critLabel, cursorX + 26f, metaY + 21f, paint)
                cursorX += critW + 14f
            }

            val cleanDate = sanitizeText(rec.iadeTarihi).ifEmpty { "-" }
            val cleanCode = sanitizeText(rec.urunKodu.orEmpty())
            val metaParts = buildList {
                add("Tarih: $cleanDate")
                if (cleanCode.isNotEmpty()) add("Kod: $cleanCode")
                add("Neden: ${m.reasonText}")
            }.joinToString("   •   ")

            paint.textSize = 20f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.color = Color.parseColor("#475569")
            val safeMeta = ImageDrawingUtils.truncateText(paint, metaParts, innerRight - cursorX)
            canvas.drawText(safeMeta, cursorX, metaY + 22f, paint)

            // Açıklama / Not kutusu (tam sarmalanmış, yüksek okunabilirlik)
            var afterMetaY = metaY + 30f + 14f
            if (m.noteLayout != null) {
                val noteBoxH = m.noteLayout.height + 28f
                rectF.set(innerLeft, afterMetaY, innerRight, afterMetaY + noteBoxH)
                paint.color = Color.parseColor("#F8FAFC")
                canvas.drawRoundRect(rectF, 12f, 12f, paint)
                paint.color = Color.parseColor("#E2E8F0")
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.2f
                canvas.drawRoundRect(rectF, 12f, 12f, paint)
                paint.style = Paint.Style.FILL

                // Sol gri vurgu çubuğu
                rectF.set(innerLeft, afterMetaY + 8f, innerLeft + 5f, afterMetaY + noteBoxH - 8f)
                paint.color = Color.parseColor("#94A3B8")
                canvas.drawRoundRect(rectF, 3f, 3f, paint)

                canvas.save()
                canvas.translate(innerLeft + 22f, afterMetaY + 14f)
                m.noteLayout.draw(canvas)
                canvas.restore()

                afterMetaY += noteBoxH + 16f
            }

            // Alt satır: Vektör ikonlu İrsaliye durumu + takip tarihi
            val statusCenterY = afterMetaY + 15f
            if (rec.hasGorsel) {
                drawStatusCheckCircle(canvas, paint, innerLeft + 11f, statusCenterY, 11f, Color.parseColor("#059669"))
                paint.color = Color.parseColor("#047857")
                paint.textSize = 19f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText("İrsaliye görseli eklendi", innerLeft + 30f, statusCenterY + 6.5f, paint)
            } else {
                drawAlertCircle(canvas, paint, innerLeft + 11f, statusCenterY, 11f, Color.parseColor("#D97706"))
                paint.color = Color.parseColor("#B45309")
                paint.textSize = 19f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText("İrsaliye görseli eksik", innerLeft + 30f, statusCenterY + 6.5f, paint)
            }

            val cleanReminder = sanitizeText(rec.hatirlatmaTarihi)
            if (cleanReminder.isNotEmpty()) {
                val reminderText = "Takip: $cleanReminder"
                paint.color = Color.parseColor("#64748B")
                paint.textSize = 18f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                val remW = paint.measureText(reminderText)
                canvas.drawText(reminderText, innerRight - remW, statusCenterY + 6f, paint)
            }

            currentY += m.cardHeight + cardGap
        }

        // 4. ALT BİLGİ (Temiz kurumsal imza)
        val footerTop = totalHeight - footerHeight + 16f
        paint.color = Color.parseColor("#CBD5E1")
        canvas.drawRect(outerPad, footerTop, width - outerPad, footerTop + 1.5f, paint)

        paint.color = Color.parseColor("#475569")
        paint.textSize = 18f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("SKT Takip  •  Depo & İade Yönetimi", outerPad, footerTop + 44f, paint)

        val rightFooter = "${records.size} kayıt listelendi"
        paint.color = Color.parseColor("#64748B")
        paint.textSize = 18f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val rfW = paint.measureText(rightFooter)
        canvas.drawText(rightFooter, width - outerPad - rfW, footerTop + 44f, paint)

        return bitmap
    }

    private fun drawBrandIcon(canvas: Canvas, paint: Paint, left: Float, top: Float, size: Float) {
        val box = RectF(left, top, left + size, top + size)
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#00C2AB")
        canvas.drawRoundRect(box, 20f, 20f, paint)

        // Koyu iç çizgili checklist vektörü
        paint.color = Color.parseColor("#0F172A")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 5f
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND

        val pad = size * 0.24f
        val lineW = size - pad * 2f
        val rows = listOf(0.28f, 0.5f, 0.72f)
        rows.forEachIndexed { idx, frac ->
            val y = top + size * frac
            if (idx < 2) {
                val path = Path().apply {
                    moveTo(left + pad, y)
                    lineTo(left + pad + 6f, y + 6f)
                    lineTo(left + pad + 16f, y - 6f)
                }
                canvas.drawPath(path, paint)
            } else {
                canvas.drawCircle(left + pad + 6f, y, 4f, paint)
            }
            canvas.drawLine(left + pad + 26f, y, left + pad + lineW, y, paint)
        }
        paint.style = Paint.Style.FILL
    }

    private fun drawStatusCheckCircle(canvas: Canvas, paint: Paint, cx: Float, cy: Float, radius: Float, color: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
        canvas.drawCircle(cx, cy, radius, paint)

        paint.color = Color.WHITE
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        val path = Path().apply {
            moveTo(cx - 5f, cy + 0.5f)
            lineTo(cx - 1.5f, cy + 4f)
            lineTo(cx + 5.5f, cy - 3.5f)
        }
        canvas.drawPath(path, paint)
        paint.style = Paint.Style.FILL
    }

    private fun drawAlertCircle(canvas: Canvas, paint: Paint, cx: Float, cy: Float, radius: Float, color: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
        canvas.drawCircle(cx, cy, radius, paint)

        paint.color = Color.WHITE
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(cx, cy - 5f, cx, cy + 1f, paint)
        paint.style = Paint.Style.FILL
        canvas.drawCircle(cx, cy + 5.5f, 1.7f, paint)
    }

    private data class Quint<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E
    )
}
