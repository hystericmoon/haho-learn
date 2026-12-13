package com.example.report

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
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
 * - Printable / Save-as-PDF report via native Android PrintManager + WebView HTML.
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

        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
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
        try {
            val webView = WebView(context)
            webView.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String?) {
                    try {
                        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                            ?: return
                        val safeName = report.childName.replace(Regex("[^A-Za-z0-9]"), "_")
                        val jobName = "Laporan_HahoLearn_${safeName}_Kelas${report.kelas}"
                        val adapter = view.createPrintDocumentAdapter(jobName)
                        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
                    } catch (_: Exception) {
                    }
                }
            }
            val html = buildPrintableHtml(report)
            webView.loadDataWithBaseURL(null, html, "text/HTML", "UTF-8", null)
        } catch (_: Exception) {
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
                  Siswa Kelas ${report.kelas} SD (Fase ${report.fase}) yang telah berlatih dengan tekun,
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
        val dateLabel = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).format(Date())
        val html = buildWorksheetHtml(childName, kelas, dateLabel, questions)
        printHtmlDocument(context, html, "Lembar_Latihan_${childName.replace(Regex("[^A-Za-z0-9]"), "_")}")
    }

    fun printAchievementCertificate(context: Context, report: WeeklyReportData) {
        val html = buildCertificateHtml(report)
        printHtmlDocument(context, html, "Sertifikat_${report.childName.replace(Regex("[^A-Za-z0-9]"), "_")}")
    }

    private fun printHtmlDocument(context: Context, html: String, jobName: String) {
        try {
            val webView = WebView(context)
            webView.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String?) {
                    try {
                        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                            ?: return
                        val adapter = view.createPrintDocumentAdapter(jobName)
                        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
                    } catch (_: Exception) {
                    }
                }
            }
            webView.loadDataWithBaseURL(null, html, "text/HTML", "UTF-8", null)
        } catch (_: Exception) {
        }
    }

    private fun escapeHtml(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
}
