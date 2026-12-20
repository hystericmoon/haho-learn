package com.example.report

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.SpacedRepetitionScheduler
import com.example.data.local.PortfolioEntryEntity
import com.example.data.local.SkillMasteryEntity
import com.example.data.local.TopicProgressEntity
import com.example.ui.CpElementSummary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WeeklyReportData(
    val childName: String,
    val kelas: Int,
    val fase: String,
    val generatedDateLabel: String,
    val totalStars: Int,
    val totalStickers: Int,
    val topicsCompletedTotal: Int,
    val topicsPlayedLast7Days: Int,
    val averageMasteryPercent: Int,
    val dueReviewCount: Int,
    val portfolioCount: Int,
    val elementSummaries: List<CpElementSummary>,
    val recommendationText: String
)

/**
 * 100% Free, Offline Printable & Shareable Weekly Parent Report Generator.
 * - Shareable text report via Android Share Sheet (WhatsApp, Email, Telegram, Notes).
 * - Printable / Save-as-PDF report via native Android PrintManager + PdfDocument (no WebView/Chromium).
 */
object WeeklyReportGenerator {
    private const val SEVEN_DAYS_MS = 7L * 24L * 60L * 60L * 1000L

    fun buildReportData(
        childName: String,
        kelas: Int,
        fase: String,
        totalStars: Int,
        totalStickers: Int,
        progressByTopic: Map<String, TopicProgressEntity>,
        masteryBySkill: Map<String, SkillMasteryEntity>,
        portfolioEntries: List<PortfolioEntryEntity>,
        elementSummaries: List<CpElementSummary>,
        nowMillis: Long = System.currentTimeMillis()
    ): WeeklyReportData {
        val cutoff = nowMillis - SEVEN_DAYS_MS
        val completedTotal = progressByTopic.values.count { it.starsEarned >= 1 }
        val playedRecently = progressByTopic.values.count { it.lastPlayedAt >= cutoff }
        val masteryList = masteryBySkill.values.toList()
        val avgMastery = if (masteryList.isNotEmpty()) {
            masteryList.map { it.masteryPercent }.average().toInt()
        } else 0
        val dueSkills = SpacedRepetitionScheduler.getDueSkills(masteryList, fase = fase, nowMillis = nowMillis)

        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID"))
        val dateLabel = dateFormat.format(Date(nowMillis))

        val recommendation = when {
            dueSkills.isNotEmpty() ->
                "Ada ${dueSkills.size} materi yang siap diulang lewat fitur Ulang Pintar agar makin kuat diingat."
            playedRecently == 0 ->
                "Yuk, ajak $childName menuntaskan 1 topik singkat (5 menit) minggu ini agar kebiasaan belajar tetap terjaga!"
            avgMastery >= 80 ->
                "Penguasaan materi $childName sangat baik ($avgMastery%)! Boleh lanjut ke topik baru atau Latihan Eja & Lafal."
            else ->
                "Teruskan latihan rutin 10–15 menit per hari dan bacakan cerita bersama untuk memperkuat pemahaman."
        }

        return WeeklyReportData(
            childName = childName,
            kelas = kelas,
            fase = fase,
            generatedDateLabel = dateLabel,
            totalStars = totalStars,
            totalStickers = totalStickers,
            topicsCompletedTotal = completedTotal,
            topicsPlayedLast7Days = playedRecently,
            averageMasteryPercent = avgMastery,
            dueReviewCount = dueSkills.size,
            portfolioCount = portfolioEntries.size,
            elementSummaries = elementSummaries,
            recommendationText = recommendation
        )
    }

    fun buildPlainTextReport(report: WeeklyReportData): String {
        val sb = StringBuilder()
        sb.appendLine("LAPORAN BELAJAR MINGGUAN — HAHO LEARN")
        sb.appendLine("Tanggal: ${report.generatedDateLabel}")
        sb.appendLine("Nama Anak: ${report.childName} (Kelas ${report.kelas} SD • Fase ${report.fase})")
        sb.appendLine("Kurikulum: Kurikulum Merdeka (CP 046/H/KR/2025)")
        sb.appendLine("----------------------------------------")
        sb.appendLine("RINGKASAN CAPAIAN:")
        sb.appendLine("• Total Bintang: ${report.totalStars}")
        sb.appendLine("• Stiker Nusantara: ${report.totalStickers}")
        sb.appendLine("• Topik Tuntas: ${report.topicsCompletedTotal} topik")
        sb.appendLine("• Aktivitas 7 Hari Terakhir: ${report.topicsPlayedLast7Days} topik dipelajari")
        sb.appendLine("• Rata-rata Penguasaan Materi: ${report.averageMasteryPercent}%")
        sb.appendLine("• Karya Seni Anak: ${report.portfolioCount} karya")
        sb.appendLine("• Jadwal Ulang Pintar: ${report.dueReviewCount} materi")
        if (report.elementSummaries.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("CAPAIAN PER ELEMEN CP:")
            report.elementSummaries.forEach { el ->
                val masteryPart = el.averageMasteryPercent?.let { " | Penguasaan $it%" }.orEmpty()
                sb.appendLine("- ${el.subject.label} (${el.elementName}): ${el.completedTopics}/${el.totalTopics} topik$masteryPart")
            }
        }
        sb.appendLine()
        sb.appendLine("SARAN PENDAMPINGAN:")
        sb.appendLine(report.recommendationText)
        sb.appendLine()
        sb.append("Dibuat tanpa internet dan gratis sepenuhnya dengan Haho Learn.")
        return sb.toString()
    }

    fun buildPrintableHtml(report: WeeklyReportData): String {
        val rowsHtml = if (report.elementSummaries.isEmpty()) {
            "<tr><td colspan='4'>Belum ada data elemen CP untuk Fase ${escapeHtml(report.fase)}.</td></tr>"
        } else {
            report.elementSummaries.joinToString("\n") { el ->
                val pct = if (el.totalTopics > 0) (el.completedTopics * 100) / el.totalTopics else 0
                val masteryStr = el.averageMasteryPercent?.let { "$it%" } ?: "-"
                """
                <tr>
                  <td><strong>${escapeHtml(el.subject.label)}</strong></td>
                  <td>${escapeHtml(el.elementName)}<br/><span class="muted">CP ${escapeHtml(el.cpSource)}</span></td>
                  <td>${el.completedTopics} / ${el.totalTopics} ($pct%)</td>
                  <td>$masteryStr</td>
                </tr>
                """.trimIndent()
            }
        }

        return """
            <!DOCTYPE html>
            <html lang="id">
            <head>
              <meta charset="utf-8"/>
              <title>Laporan Belajar ${escapeHtml(report.childName)}</title>
              <style>
                body { font-family: sans-serif; color: #2A1B4A; margin: 24px; background: #FFFBF2; }
                .header { border: 2px solid #2A1B4A; border-radius: 16px; padding: 16px 20px; background: #FFE08A; }
                h1 { margin: 0 0 6px 0; font-size: 20px; }
                .meta { font-size: 13px; color: #5D4C7E; }
                .stats { display: flex; flex-wrap: wrap; gap: 10px; margin: 16px 0; }
                .stat { flex: 1 1 120px; border: 2px solid #2A1B4A; border-radius: 12px; padding: 10px 12px; background: #FFFFFF; }
                .stat-val { font-size: 20px; font-weight: bold; }
                .stat-lbl { font-size: 11px; color: #5D4C7E; }
                table { width: 100%; border-collapse: collapse; background: #FFFFFF; margin-top: 12px; }
                th, td { border: 1.5px solid #2A1B4A; padding: 8px 10px; text-align: left; font-size: 12px; }
                th { background: #8FD3FF; }
                .muted { font-size: 10px; color: #5D4C7E; }
                .rec { margin-top: 16px; border: 2px solid #2A1B4A; border-radius: 12px; padding: 12px 14px; background: #D8F7E1; font-size: 13px; }
                .footer { margin-top: 18px; font-size: 11px; color: #5D4C7E; text-align: center; }
              </style>
            </head>
            <body>
              <div class="header">
                <h1>Laporan Belajar Mingguan — Haho Learn</h1>
                <div class="meta">
                  <strong>${escapeHtml(report.childName)}</strong> • Kelas ${report.kelas} SD (Fase ${escapeHtml(report.fase)}) • Dicetak ${escapeHtml(report.generatedDateLabel)}
                </div>
              </div>
              <div class="stats">
                <div class="stat"><div class="stat-val">${report.totalStars}</div><div class="stat-lbl">Total Bintang</div></div>
                <div class="stat"><div class="stat-val">${report.topicsCompletedTotal}</div><div class="stat-lbl">Topik Tuntas</div></div>
                <div class="stat"><div class="stat-val">${report.topicsPlayedLast7Days}</div><div class="stat-lbl">Aktif 7 Hari</div></div>
                <div class="stat"><div class="stat-val">${report.averageMasteryPercent}%</div><div class="stat-lbl">Rata-rata Penguasaan</div></div>
                <div class="stat"><div class="stat-val">${report.dueReviewCount}</div><div class="stat-lbl">Siap Ulang Pintar</div></div>
              </div>
              <table>
                <thead>
                  <tr>
                    <th>Mata Pelajaran</th>
                    <th>Elemen Capaian Pembelajaran</th>
                    <th>Topik Selesai</th>
                    <th>Penguasaan</th>
                  </tr>
                </thead>
                <tbody>
                  $rowsHtml
                </tbody>
              </table>
              <div class="rec">
                <strong>Saran Pendampingan Orang Tua:</strong><br/>
                ${escapeHtml(report.recommendationText)}
              </div>
              <div class="footer">
                Haho Learn — Kurikulum Merdeka SD (CP 046/H/KR/2025) • Gratis &amp; Tanpa Internet
              </div>
            </body>
            </html>
        """.trimIndent()
    }

    fun shareTextReport(context: Context, report: WeeklyReportData) {
        try {
            val text = buildPlainTextReport(report)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Laporan Belajar ${report.childName} — Haho Learn")
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(intent, "Bagikan Laporan Mingguan").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
        }
    }

    fun printOrSavePdfReport(context: Context, report: WeeklyReportData) {
        val safeName = report.childName.replace(Regex("[^A-Za-z0-9]"), "_")
        val jobName = "Laporan_HahoLearn_${safeName}_Kelas${report.kelas}"
        printNativePdf(context, jobName) {
            renderWeeklyReportPdf(report)
        }
    }

    /**
     * Builds a clean A4 printable practice worksheet HTML from weak-spot / pinned questions,
     * with writing space and a compact parent answer key at the bottom.
     */
    fun buildWorksheetHtml(
        childName: String,
        kelas: Int,
        dateLabel: String,
        questions: List<Pair<String, String>> // prompt to answer
    ): String {
        val itemsHtml = questions.mapIndexed { idx, (prompt, _) ->
            """
            <div class="qbox">
              <div class="qnum">${idx + 1}. ${escapeHtml(prompt)}</div>
              <div class="answer-line">Jawaban: ________________________________________________</div>
            </div>
            """.trimIndent()
        }.joinToString("\n")
        val keyHtml = questions.mapIndexed { idx, (_, ans) ->
            "<span><strong>${idx + 1}.</strong> ${escapeHtml(ans)}</span>"
        }.joinToString(" &nbsp;•&nbsp; ")

        return """
            <!DOCTYPE html>
            <html lang="id">
            <head>
              <meta charset="utf-8"/>
              <style>
                body { font-family: sans-serif; color: #1B2436; padding: 24px; line-height: 1.45; }
                .header { border: 3px solid #1B2436; border-radius: 14px; padding: 14px 18px; background: #FFFDF7; margin-bottom: 18px; }
                h1 { margin: 0 0 4px 0; font-size: 20px; }
                .meta { font-size: 13px; color: #525B76; }
                .qbox { border: 1.5px solid #D5DCE8; border-radius: 10px; padding: 10px 14px; margin-bottom: 10px; page-break-inside: avoid; }
                .qnum { font-weight: bold; font-size: 14px; margin-bottom: 10px; }
                .answer-line { font-size: 13px; color: #6B7280; }
                .key { margin-top: 18px; padding: 10px 14px; border-top: 2px dashed #9CA3AF; font-size: 11px; color: #4B5563; }
              </style>
            </head>
            <body>
              <div class="header">
                <h1>Lembar Latihan Mingguan — Haho Learn</h1>
                <div class="meta">Nama: <strong>${escapeHtml(childName)}</strong> • Kelas $kelas SD • Tanggal: ${escapeHtml(dateLabel)}</div>
              </div>
              $itemsHtml
              <div class="key">
                <strong>Kunci Jawaban Orang Tua:</strong> $keyHtml
              </div>
            </body>
            </html>
        """.trimIndent()
    }

    /**
     * Builds a 100%-inanimate geometric A4 Achievement Certificate ("Sertifikat Pencari Ilmu").
     */
    fun buildCertificateHtml(report: WeeklyReportData): String {
        return """
            <!DOCTYPE html>
            <html lang="id">
            <head>
              <meta charset="utf-8"/>
              <style>
                body { font-family: Georgia, serif; color: #1B2436; padding: 28px; text-align: center; background: #FFFDF7; }
                .frame { border: 8px double #1B2436; border-radius: 18px; padding: 34px 28px; background: #FFFFFF; }
                .tag { display: inline-block; background: #FFE082; border: 2px solid #1B2436; border-radius: 999px; padding: 4px 16px; font-family: sans-serif; font-size: 12px; font-weight: bold; letter-spacing: 1px; }
                h1 { font-size: 32px; margin: 14px 0 6px 0; color: #1B2436; }
                .sub { font-family: sans-serif; font-size: 14px; color: #525B76; margin-bottom: 20px; }
                .name { font-size: 36px; font-weight: bold; color: #3D5AFE; border-bottom: 2px solid #1B2436; display: inline-block; padding: 0 24px 6px 24px; margin: 10px 0 18px 0; }
                .desc { font-family: sans-serif; font-size: 15px; max-width: 520px; margin: 0 auto 22px auto; line-height: 1.6; }
                .stats { font-family: sans-serif; font-size: 14px; font-weight: bold; background: #E8F5E9; border: 2px solid #1B2436; border-radius: 12px; padding: 10px 18px; display: inline-block; margin-bottom: 26px; }
                .sig { display: flex; justify-content: space-between; margin-top: 28px; font-family: sans-serif; font-size: 13px; color: #525B76; padding: 0 24px; }
                .sig-line { border-top: 1.5px solid #1B2436; width: 170px; padding-top: 6px; margin-top: 34px; }
              </style>
            </head>
            <body>
              <div class="frame">
                <div class="tag">HAHO LEARN • SERTIFIKAT APRESIASI</div>
                <h1>Sertifikat Pencari Ilmu</h1>
                <div class="sub">Diberikan dengan bangga atas semangat belajar dan ketekunan kepada:</div>
                <div class="name">${escapeHtml(report.childName)}</div>
                <div class="desc">
                  Siswa Kelas ${report.kelas} SD (Fase ${escapeHtml(report.fase)}) yang telah berlatih dengan tekun,
                  jujur, dan penuh semangat menuntut ilmu yang bermanfaat.
                </div>
                <div class="stats">
                  ★ ${report.totalStars} Bintang &nbsp;•&nbsp; ${report.topicsCompletedTotal} Topik Tuntas &nbsp;•&nbsp; Penguasaan ${report.averageMasteryPercent}%
                </div>
                <div class="sig">
                  <div>
                    <div>Tanggal: ${escapeHtml(report.generatedDateLabel)}</div>
                    <div class="sig-line">Orang Tua / Pendamping</div>
                  </div>
                  <div>
                    <div>Semoga ilmunya berkah!</div>
                    <div class="sig-line">Haho Learn Nusantara</div>
                  </div>
                </div>
              </div>
            </body>
            </html>
        """.trimIndent()
    }

    fun printWeeklyWorksheet(
        context: Context,
        childName: String,
        kelas: Int,
        questions: List<Pair<String, String>>
    ) {
        val dateLabel = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID")).format(Date())
        val safeName = childName.replace(Regex("[^A-Za-z0-9]"), "_")
        printNativePdf(context, "Lembar_Latihan_$safeName") {
            renderWorksheetPdf(childName, kelas, dateLabel, questions)
        }
    }

    fun printAchievementCertificate(context: Context, report: WeeklyReportData) {
        val safeName = report.childName.replace(Regex("[^A-Za-z0-9]"), "_")
        printNativePdf(context, "Sertifikat_$safeName") {
            renderCertificatePdf(report)
        }
    }

    private const val A4_WIDTH_PT = 595
    private const val A4_HEIGHT_PT = 842
    private const val MARGIN_PT = 36f

    private fun printNativePdf(
        context: Context,
        jobName: String,
        buildDocument: () -> PdfDocument
    ) {
        try {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
            val adapter = object : PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback,
                    extras: Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder("$jobName.pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                        .build()
                    callback.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>,
                    destination: ParcelFileDescriptor,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onWriteCancelled()
                        return
                    }
                    val document = buildDocument()
                    try {
                        java.io.FileOutputStream(destination.fileDescriptor).use { out ->
                            document.writeTo(out)
                        }
                        callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback.onWriteFailed(e.message)
                    } finally {
                        document.close()
                    }
                }
            }
            val attrs = PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()
            printManager.print(jobName, adapter, attrs)
        } catch (_: Exception) {
        }
    }

    private fun renderWeeklyReportPdf(report: WeeklyReportData): PdfDocument {
        val doc = PdfDocument()
        val contentWidth = A4_WIDTH_PT - MARGIN_PT * 2
        val inkColor = Color.parseColor("#2A1B4A")
        val mutedColor = Color.parseColor("#5D4C7E")

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = inkColor
            strokeWidth = 1.5f
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 11f
            typeface = Typeface.SANS_SERIF
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 10f
            typeface = Typeface.SANS_SERIF
        }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN_PT

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > A4_HEIGHT_PT - MARGIN_PT) {
                doc.finishPage(page)
                pageNumber += 1
                page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageNumber).create())
                canvas = page.canvas
                y = MARGIN_PT
            }
        }

        // Header banner
        val headerRect = RectF(MARGIN_PT, y, A4_WIDTH_PT - MARGIN_PT, y + 66f)
        fillPaint.color = Color.parseColor("#FFE08A")
        canvas.drawRoundRect(headerRect, 12f, 12f, fillPaint)
        canvas.drawRoundRect(headerRect, 12f, 12f, strokePaint)
        canvas.drawText("Laporan Belajar Mingguan — Haho Learn", MARGIN_PT + 16f, y + 28f, titlePaint)
        canvas.drawText(
            "${report.childName} • Kelas ${report.kelas} SD (Fase ${report.fase}) • Dicetak ${report.generatedDateLabel}",
            MARGIN_PT + 16f,
            y + 49f,
            mutedPaint
        )
        y += 80f

        // 5 stat tiles
        val stats = listOf(
            report.totalStars.toString() to "Total Bintang",
            report.topicsCompletedTotal.toString() to "Topik Tuntas",
            report.topicsPlayedLast7Days.toString() to "Aktif 7 Hari",
            "${report.averageMasteryPercent}%" to "Penguasaan",
            report.dueReviewCount.toString() to "Ulang Pintar"
        )
        val gap = 8f
        val tileW = (contentWidth - gap * (stats.size - 1)) / stats.size
        val statValPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 16f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        stats.forEachIndexed { index, (value, label) ->
            val left = MARGIN_PT + index * (tileW + gap)
            val rect = RectF(left, y, left + tileW, y + 50f)
            fillPaint.color = Color.WHITE
            canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
            canvas.drawRoundRect(rect, 8f, 8f, strokePaint)
            canvas.drawText(value, left + 10f, y + 24f, statValPaint)
            canvas.drawText(label, left + 10f, y + 40f, mutedPaint)
        }
        y += 66f

        // Table header
        val col1 = contentWidth * 0.25f
        val col2 = contentWidth * 0.43f
        val col3 = contentWidth * 0.18f
        val col4 = contentWidth * 0.14f

        fun drawTableHeader() {
            val rowH = 26f
            ensureSpace(rowH)
            val rect = RectF(MARGIN_PT, y, MARGIN_PT + contentWidth, y + rowH)
            fillPaint.color = Color.parseColor("#8FD3FF")
            canvas.drawRect(rect, fillPaint)
            canvas.drawRect(rect, strokePaint)
            canvas.drawText("Mata Pelajaran", MARGIN_PT + 8f, y + 17f, bodyBoldPaint)
            canvas.drawText("Elemen Capaian", MARGIN_PT + col1 + 8f, y + 17f, bodyBoldPaint)
            canvas.drawText("Selesai", MARGIN_PT + col1 + col2 + 8f, y + 17f, bodyBoldPaint)
            canvas.drawText("Nilai", MARGIN_PT + col1 + col2 + col3 + 8f, y + 17f, bodyBoldPaint)
            y += rowH
        }

        drawTableHeader()
        if (report.elementSummaries.isEmpty()) {
            val rowRect = RectF(MARGIN_PT, y, MARGIN_PT + contentWidth, y + 28f)
            fillPaint.color = Color.WHITE
            canvas.drawRect(rowRect, fillPaint)
            canvas.drawRect(rowRect, strokePaint)
            canvas.drawText(
                "Belum ada data elemen CP untuk Fase ${report.fase}.",
                MARGIN_PT + 8f,
                y + 18f,
                bodyPaint
            )
            y += 28f
        } else {
            report.elementSummaries.forEach { el ->
                val pct = if (el.totalTopics > 0) (el.completedTopics * 100) / el.totalTopics else 0
                val masteryStr = el.averageMasteryPercent?.let { "$it%" } ?: "-"
                val subjLayout = buildStaticLayout(el.subject.label, bodyBoldPaint, (col1 - 14f).toInt())
                val elemLayout = buildStaticLayout("${el.elementName}\nCP ${el.cpSource}", bodyPaint, (col2 - 14f).toInt())
                val rowH = maxOf(subjLayout.height, elemLayout.height) + 14f
                ensureSpace(rowH)
                val rowRect = RectF(MARGIN_PT, y, MARGIN_PT + contentWidth, y + rowH)
                fillPaint.color = Color.WHITE
                canvas.drawRect(rowRect, fillPaint)
                canvas.drawRect(rowRect, strokePaint)
                drawLayoutAt(canvas, subjLayout, MARGIN_PT + 7f, y + 7f)
                drawLayoutAt(canvas, elemLayout, MARGIN_PT + col1 + 7f, y + 7f)
                canvas.drawText("${el.completedTopics}/${el.totalTopics} ($pct%)", MARGIN_PT + col1 + col2 + 7f, y + 18f, bodyPaint)
                canvas.drawText(masteryStr, MARGIN_PT + col1 + col2 + col3 + 7f, y + 18f, bodyPaint)
                y += rowH
            }
        }
        y += 16f

        // Recommendation box
        val recLayout = buildStaticLayout(report.recommendationText, bodyPaint, (contentWidth - 24f).toInt())
        val recH = recLayout.height + 36f
        ensureSpace(recH + 28f)
        val recRect = RectF(MARGIN_PT, y, MARGIN_PT + contentWidth, y + recH)
        fillPaint.color = Color.parseColor("#D8F7E1")
        canvas.drawRoundRect(recRect, 10f, 10f, fillPaint)
        canvas.drawRoundRect(recRect, 10f, 10f, strokePaint)
        canvas.drawText("Saran Pendampingan Orang Tua:", MARGIN_PT + 12f, y + 18f, bodyBoldPaint)
        drawLayoutAt(canvas, recLayout, MARGIN_PT + 12f, y + 26f)
        y += recH + 18f

        // Footer
        val footerPaint = TextPaint(mutedPaint).apply { textAlign = Paint.Align.CENTER }
        canvas.drawText(
            "Haho Learn — Kurikulum Merdeka SD (CP 046/H/KR/2025) • Gratis & Tanpa Internet",
            A4_WIDTH_PT / 2f,
            y,
            footerPaint
        )

        doc.finishPage(page)
        return doc
    }

    private fun renderWorksheetPdf(
        childName: String,
        kelas: Int,
        dateLabel: String,
        questions: List<Pair<String, String>>
    ): PdfDocument {
        val doc = PdfDocument()
        val contentWidth = A4_WIDTH_PT - MARGIN_PT * 2
        val inkColor = Color.parseColor("#1B2436")
        val mutedColor = Color.parseColor("#525B76")

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = inkColor
            strokeWidth = 2f
        }
        val boxStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.parseColor("#D5DCE8")
            strokeWidth = 1.2f
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val questionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 11f
            typeface = Typeface.SANS_SERIF
        }
        val keyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4B5563")
            textSize = 10f
            typeface = Typeface.SANS_SERIF
        }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN_PT

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > A4_HEIGHT_PT - MARGIN_PT) {
                doc.finishPage(page)
                pageNumber += 1
                page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageNumber).create())
                canvas = page.canvas
                y = MARGIN_PT
            }
        }

        // Header
        val headerRect = RectF(MARGIN_PT, y, A4_WIDTH_PT - MARGIN_PT, y + 60f)
        fillPaint.color = Color.parseColor("#FFFDF7")
        canvas.drawRoundRect(headerRect, 10f, 10f, fillPaint)
        canvas.drawRoundRect(headerRect, 10f, 10f, borderPaint)
        canvas.drawText("Lembar Latihan Mingguan — Haho Learn", MARGIN_PT + 14f, y + 26f, titlePaint)
        canvas.drawText("Nama: $childName • Kelas $kelas SD • Tanggal: $dateLabel", MARGIN_PT + 14f, y + 46f, mutedPaint)
        y += 74f

        questions.forEachIndexed { idx, (prompt, _) ->
            val qLayout = buildStaticLayout("${idx + 1}. $prompt", questionPaint, (contentWidth - 24f).toInt())
            val boxH = qLayout.height + 34f
            ensureSpace(boxH + 10f)
            val rect = RectF(MARGIN_PT, y, A4_WIDTH_PT - MARGIN_PT, y + boxH)
            fillPaint.color = Color.WHITE
            canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
            canvas.drawRoundRect(rect, 8f, 8f, boxStrokePaint)
            drawLayoutAt(canvas, qLayout, MARGIN_PT + 12f, y + 10f)
            canvas.drawText(
                "Jawaban: ____________________________________________",
                MARGIN_PT + 12f,
                y + qLayout.height + 24f,
                mutedPaint
            )
            y += boxH + 10f
        }

        if (questions.isNotEmpty()) {
            val keyText = "Kunci Jawaban Orang Tua: " + questions.mapIndexed { idx, (_, ans) ->
                "${idx + 1}. $ans"
            }.joinToString("  •  ")
            val keyLayout = buildStaticLayout(keyText, keyPaint, contentWidth.toInt())
            ensureSpace(keyLayout.height + 20f)
            canvas.drawLine(MARGIN_PT, y + 6f, A4_WIDTH_PT - MARGIN_PT, y + 6f, boxStrokePaint)
            drawLayoutAt(canvas, keyLayout, MARGIN_PT, y + 14f)
        }

        doc.finishPage(page)
        return doc
    }

    private fun renderCertificatePdf(report: WeeklyReportData): PdfDocument {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, 1).create())
        val canvas = page.canvas
        val inkColor = Color.parseColor("#1B2436")
        val centerX = A4_WIDTH_PT / 2f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.parseColor("#FFFDF7")
        }
        canvas.drawRect(0f, 0f, A4_WIDTH_PT.toFloat(), A4_HEIGHT_PT.toFloat(), bgPaint)

        // Double frame
        val frameOuter = RectF(36f, 70f, A4_WIDTH_PT - 36f, A4_HEIGHT_PT - 70f)
        val frameInner = RectF(44f, 78f, A4_WIDTH_PT - 44f, A4_HEIGHT_PT - 78f)
        bgPaint.color = Color.WHITE
        canvas.drawRoundRect(frameOuter, 16f, 16f, bgPaint)
        val frameStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = inkColor
            strokeWidth = 3f
        }
        canvas.drawRoundRect(frameOuter, 16f, 16f, frameStroke)
        frameStroke.strokeWidth = 1.5f
        canvas.drawRoundRect(frameInner, 12f, 12f, frameStroke)

        // Top badge
        val tagRect = RectF(centerX - 135f, 118f, centerX + 135f, 146f)
        bgPaint.color = Color.parseColor("#FFE082")
        canvas.drawRoundRect(tagRect, 14f, 14f, bgPaint)
        canvas.drawRoundRect(tagRect, 14f, 14f, frameStroke)
        val tagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("HAHO LEARN • SERTIFIKAT APRESIASI", centerX, 136f, tagPaint)

        // Title & subtitle
        val serifTitle = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 28f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Sertifikat Pencari Ilmu", centerX, 198f, serifTitle)

        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#525B76")
            textSize = 13f
            typeface = Typeface.SANS_SERIF
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Diberikan dengan bangga atas semangat belajar dan ketekunan kepada:", centerX, 232f, subPaint)

        // Child Name
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3D5AFE")
            textSize = 32f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(report.childName, centerX, 296f, namePaint)
        canvas.drawLine(centerX - 140f, 308f, centerX + 140f, 308f, frameStroke)

        // Description
        val descPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 14f
            typeface = Typeface.SANS_SERIF
        }
        val descLayout = buildStaticLayout(
            "Siswa Kelas ${report.kelas} SD (Fase ${report.fase}) yang telah berlatih dengan tekun, jujur, dan penuh semangat menuntut ilmu yang bermanfaat.",
            descPaint,
            420,
            Layout.Alignment.ALIGN_CENTER
        )
        drawLayoutAt(canvas, descLayout, centerX - 210f, 336f)

        // Stats pill
        val statsRect = RectF(centerX - 200f, 418f, centerX + 200f, 456f)
        bgPaint.color = Color.parseColor("#E8F5E9")
        canvas.drawRoundRect(statsRect, 10f, 10f, bgPaint)
        canvas.drawRoundRect(statsRect, 10f, 10f, frameStroke)
        val statsPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "★ ${report.totalStars} Bintang  •  ${report.topicsCompletedTotal} Topik Tuntas  •  Penguasaan ${report.averageMasteryPercent}%",
            centerX,
            442f,
            statsPaint
        )

        // Signature lines
        val sigY = 590f
        canvas.drawText("Tanggal: ${report.generatedDateLabel}", 165f, sigY - 50f, subPaint)
        canvas.drawLine(90f, sigY, 240f, sigY, frameStroke)
        canvas.drawText("Orang Tua / Pendamping", 165f, sigY + 18f, subPaint)

        canvas.drawText("Semoga ilmunya berkah!", A4_WIDTH_PT - 165f, sigY - 50f, subPaint)
        canvas.drawLine(A4_WIDTH_PT - 240f, sigY, A4_WIDTH_PT - 90f, sigY, frameStroke)
        canvas.drawText("Haho Learn Nusantara", A4_WIDTH_PT - 165f, sigY + 18f, subPaint)

        doc.finishPage(page)
        return doc
    }

    private fun buildStaticLayout(
        text: String,
        paint: TextPaint,
        widthPx: Int,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): StaticLayout {
        val safeWidth = widthPx.coerceAtLeast(1)
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, safeWidth)
            .setAlignment(alignment)
            .setIncludePad(false)
            .build()
    }

    private fun drawLayoutAt(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun escapeHtml(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
}
