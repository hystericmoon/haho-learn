package com.example

import com.example.data.CoPlayDiscussionCatalog
import com.example.data.CoPlayTheme
import com.example.data.ScrapbookCatalog
import com.example.data.ScrapbookPlacement
import com.example.data.SpeakingCatalog
import com.example.data.SpeakingTrack
import com.example.data.TracingCatalog
import com.example.data.TracingCategory
import com.example.report.WeeklyReportData
import com.example.report.WeeklyReportGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveTwoStudioTest {

    @Test
    fun tracingCatalogProvidesLettersNumbersAndHijaiyah() {
        for (cat in TracingCategory.entries) {
            val items = TracingCatalog.itemsFor(cat)
            assertTrue("Expected items for ${cat.name}", items.size >= 10)
            assertTrue(items.all { it.glyph.isNotBlank() && it.audioText.isNotBlank() })
        }
        val hijaiyah = TracingCatalog.itemsFor(TracingCategory.HIJAIYAH)
        assertTrue(hijaiyah.all { it.isArabic && it.audioLang == "ar" })
    }

    @Test
    fun speakingCatalogAdaptsToGradeAndArabicTracks() {
        val noArabic = SpeakingCatalog.tracksFor(arabicEnabled = false, bainaYadaikEnabled = false)
        assertEquals(listOf(SpeakingTrack.ENGLISH, SpeakingTrack.INDONESIAN), noArabic)

        val withArabic = SpeakingCatalog.tracksFor(arabicEnabled = false, bainaYadaikEnabled = true)
        assertEquals(SpeakingTrack.ARABIC, withArabic.first())

        for (kelas in 1..6) {
            val en = SpeakingCatalog.phrasesFor(SpeakingTrack.ENGLISH, kelas)
            assertTrue(en.size >= 4)
            assertTrue(en.all { it.audioLang == "en" && it.meaning.isNotBlank() })
        }
    }

    @Test
    fun scrapbookUnlocksProgressivelyAndRoundTripsJson() {
        val starter = ScrapbookCatalog.unlockedStamps(totalStars = 0)
        assertEquals(4, starter.size)
        val master = ScrapbookCatalog.unlockedStamps(totalStars = 40)
        assertEquals(ScrapbookCatalog.stamps.size, master.size)

        val sample = listOf(
            ScrapbookPlacement("perahu_origami", 0.25f, 0.60f),
            ScrapbookPlacement("lentera_ilmu", 0.72f, 0.35f)
        )
        val encoded = ScrapbookCatalog.encodePlacements(sample)
        val decoded = ScrapbookCatalog.decodePlacements(encoded)
        assertEquals(sample, decoded)
    }

    @Test
    fun coPlayCatalogCoversAllThreeFamilyThemes() {
        for (theme in CoPlayTheme.entries) {
            val cards = CoPlayDiscussionCatalog.cardsFor(theme)
            assertTrue("Expected cards for ${theme.name}", cards.size >= 3)
            assertTrue(cards.all { it.questionForChild.isNotBlank() && it.parentGuide.isNotBlank() })
        }
    }

    @Test
    fun weeklyWorksheetAndCertificateHtmlIncludeKeyDetailsAndEscapeHtml() {
        val html = WeeklyReportGenerator.buildWorksheetHtml(
            childName = "Zaid <A>",
            kelas = 3,
            dateLabel = "13 Des 2026",
            questions = listOf("7 × 8 = ..." to "56", "Ibukota negara?" to "Jakarta")
        )
        assertTrue(html.contains("Zaid &lt;A&gt;"))
        assertTrue(html.contains("Kelas 3 SD"))
        assertTrue(html.contains("Kunci Jawaban Orang Tua"))
        assertTrue(html.contains("56"))

        val report = WeeklyReportData(
            childName = "Aisyah",
            kelas = 2,
            fase = "A",
            generatedDateLabel = "13 Des 2026",
            totalStars = 18,
            totalStickers = 5,
            topicsCompletedTotal = 7,
            topicsPlayedLast7Days = 3,
            averageMasteryPercent = 88,
            dueReviewCount = 1,
            portfolioCount = 2,
            elementSummaries = emptyList(),
            recommendationText = "Teruskan semangat belajar!"
        )
        val cert = WeeklyReportGenerator.buildCertificateHtml(report)
        assertTrue(cert.contains("Sertifikat Pencari Ilmu"))
        assertTrue(cert.contains("Aisyah"))
        assertTrue(cert.contains("18 Bintang"))
    }
}
