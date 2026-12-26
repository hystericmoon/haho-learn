package com.example.audio

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AdventureEngine
import com.example.data.CoPlayDiscussionCatalog
import com.example.data.CurriculumRepository
import com.example.data.DynamicQuestionEngine
import com.example.data.FlashcardDeckCatalog
import com.example.data.MengajiCatalog
import com.example.data.MengajiMethod
import com.example.data.PhonicsEngine
import com.example.data.SpeakingCatalog
import com.example.data.SpeakingTrack
import com.example.data.StoryCatalog
import com.example.data.StudyCardCatalog
import com.example.data.SubjectKey
import com.example.data.TracingCatalog
import com.example.data.TracingCategory
import com.example.data.local.HahoDatabase
import com.example.data.model.CurriculumTopic
import com.example.data.model.PracticeItem
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.random.Random

/**
 * Writes build/voice/texts.json (repo root): every unit the app can speak, see docs/voice-clips.md.
 * Run with HAHO_VOICE_DUMP=1. Uses the app's own loaders and the same SpeechUnits functions the
 * ViewModel calls, so the dump equals what the ViewModel would pass to the speaker.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VoiceTextDumpTest {
    private class Entry(val unit: VoiceUnit, val source: String)

    private val found = HashMap<String, Entry>()

    private fun add(units: List<VoiceUnit>, source: String) {
        for (u in units) found.putIfAbsent(u.key, Entry(u, source))
    }

    private fun langOf(subject: SubjectKey) = if (subject == SubjectKey.BINGGRIS) SpeechUnits.EN else SpeechUnits.ID

    private fun langCode(raw: String): String = when (raw) {
        "en" -> SpeechUnits.EN
        "ar" -> SpeechUnits.AR
        else -> SpeechUnits.ID
    }

    private fun addItem(item: PracticeItem, subject: SubjectKey, source: String) {
        val lang = langOf(subject)
        add(SpeechUnits.itemPrompt(item, lang), "$source:prompt")
        add(SpeechUnits.itemFeedback(item, true), "$source:feedback")
        add(SpeechUnits.itemFeedback(item, false), "$source:feedback")
        if (item.type == "mcq") item.options.forEach { add(SpeechUnits.option(it, lang), "$source:option") }
    }

    private fun addStudioAndMengajiCatalogs(context: Context) {
        // 5. Mengaji (Qaidah Madaniyyah & Nooraniyyah): every unique tile audioText in Arabic.
        for (method in MengajiMethod.entries) {
            for (page in MengajiCatalog.loadPages(context, method)) {
                for (tile in page.allTiles) {
                    if (tile.audioText.isNotBlank()) {
                        add(
                            SpeechUnits.option(tile.audioText, SpeechUnits.AR),
                            "mengaji/${method.id}/${page.id}"
                        )
                    }
                }
            }
        }

        // 6. Flashcards (all grades/tracks, including Arabic & Baina Yadaik).
        for (kelas in listOf(1, 3, 5)) {
            val decks = FlashcardDeckCatalog.decksFor(
                kelas = kelas,
                arabicEnabled = true,
                bainaYadaikEnabled = true
            )
            for (deck in decks) {
                for (card in deck.cards) {
                    add(
                        SpeechUnits.option(card.audioText, langCode(card.audioLang)),
                        "flashcards/${deck.id}/${card.id}"
                    )
                }
            }
        }

        // 7. Tracing (LETTERS, NUMBERS, HIJAIYAH).
        for (category in TracingCategory.entries) {
            for (ch in TracingCatalog.itemsFor(category)) {
                val lang = if (ch.audioLang == "ar") SpeechUnits.AR else SpeechUnits.ID
                add(
                    SpeechUnits.option(ch.audioText, lang),
                    "tracing/${category.id}/${ch.id}"
                )
            }
        }

        // 8. Speaking (ARABIC, ENGLISH, INDONESIAN across all grade bands K1-2, K3-4, K5-6).
        for (track in SpeakingTrack.entries) {
            for (kelas in listOf(1, 3, 5)) {
                for (phrase in SpeakingCatalog.phrasesFor(track, kelas)) {
                    add(
                        SpeechUnits.option(phrase.text, langCode(phrase.audioLang)),
                        "speaking/${track.id}/${phrase.id}"
                    )
                }
            }
        }

        // 9. Co-Play family discussion cards (exact combined string matching CoPlayScreen.kt).
        for (card in CoPlayDiscussionCatalog.allCards) {
            add(
                SpeechUnits.option("${card.title}. ${card.questionForChild}", SpeechUnits.ID),
                "coplay/${card.id}"
            )
        }

        // 10. Pojok Cerita (Sirah, Sahabat, Ulama/Salaf stories — exact strings matching StoryCornerScreen + ViewModel).
        for (story in StoryCatalog.loadStories(context)) {
            for ((idx, page) in story.pages.withIndex()) {
                val spoken = StoryCatalog.spokenText(page.text)
                if (spoken.isNotBlank()) {
                    add(
                        SpeechUnits.option(spoken, SpeechUnits.ID),
                        "story/${story.id}/p${idx + 1}"
                    )
                }
            }
            val hikmahSpoken = StoryCatalog.spokenText("Hikmah hari ini. ${story.hikmah}")
            if (hikmahSpoken.isNotBlank()) {
                add(
                    SpeechUnits.option(hikmahSpoken, SpeechUnits.ID),
                    "story/${story.id}/hikmah"
                )
            }
        }
    }

    @Test
    fun `studio and mengaji catalogs emit expected voice units`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        addStudioAndMengajiCatalogs(context)

        val sources = found.values.map { it.source }
        val mengajiCount = sources.count { it.startsWith("mengaji/") }
        val flashcardsCount = sources.count { it.startsWith("flashcards/") }
        val tracingCount = sources.count { it.startsWith("tracing/") }
        val speakingCount = sources.count { it.startsWith("speaking/") }
        val coplayCount = sources.count { it.startsWith("coplay/") }
        val storyCount = sources.count { it.startsWith("story/") }

        assertTrue("Expected Mengaji units, got $mengajiCount", mengajiCount > 500)
        assertTrue("Expected Flashcard units, got $flashcardsCount", flashcardsCount >= 60)
        assertTrue("Expected Tracing units, got $tracingCount", tracingCount >= 40)
        assertTrue("Expected Speaking units, got $speakingCount", speakingCount >= 20)
        assertTrue("Expected Co-Play units, got $coplayCount", coplayCount == CoPlayDiscussionCatalog.allCards.size)
        assertTrue("Expected Story units (>= 100), got $storyCount", storyCount >= 100)
        assertTrue(
            "Expected Arabic units from Mengaji/Flashcards/Tracing/Speaking",
            found.values.any { it.unit.lang == SpeechUnits.AR }
        )
        assertTrue(
            "Expected English units from Flashcards/Speaking",
            found.values.any { it.unit.lang == SpeechUnits.EN }
        )
        assertTrue(
            "Expected Indonesian units from Flashcards/Tracing/Speaking/Co-Play",
            found.values.any { it.unit.lang == SpeechUnits.ID }
        )
    }

    @Test
    fun `dump every speakable unit`() = runBlocking {
        assumeTrue("set HAHO_VOICE_DUMP=1 to run", System.getenv("HAHO_VOICE_DUMP") == "1")
        val seeds = (System.getenv("HAHO_VOICE_SEEDS") ?: "3000").toInt()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = CurriculumRepository(context, HahoDatabase.getInstance(context).hahoDao())

        // 1. Bundled content through the app's own loaders.
        val topics = ArrayList<Pair<SubjectKey, CurriculumTopic>>()
        for (subject in SubjectKey.entries) {
            for (fase in listOf("A", "B", "C")) {
                if (fase !in subject.supportedFases) continue
                val cur = try { repo.loadCurriculum(subject.id, fase) } catch (_: Exception) { continue }
                for (el in cur.elements) for (t in el.topics) topics.add(subject to t)
            }
        }
        var generatedTopics = 0
        for ((subject, topic) in topics) {
            val src = "${subject.id}/${topic.id}"
            val lang = langOf(subject)
            when (topic.primaryActivityType) {
                "read" -> {
                    val lesson = repo.loadReadingLesson(subject.id, topic.itemsFile)
                    add(SpeechUnits.lessonPassage(lesson, lang), "$src:passage")
                    lesson.questions.forEach { addItem(it, subject, "$src:${it.id}") }
                    if (!lesson.listenOnly && subject != SubjectKey.BARAB && subject != SubjectKey.BAINA_YADAIK) {
                        // Replays can make a fresh procedural story: collect all of them.
                        repeat(seeds) { seed ->
                            val l = DynamicQuestionEngine.prepareReadingLesson(
                                subject, lesson, forceProcedural = true, random = Random(seed)
                            )
                            add(SpeechUnits.lessonPassage(l, lang), "$src:live-passage")
                            l.questions.forEach { addItem(it, subject, "$src:live-${it.id.substringBeforeLast('-')}") }
                        }
                    }
                }
                "scenario" -> {
                    val lesson = repo.loadScenarioLesson(subject.id, topic.itemsFile)
                    for (step in lesson.steps) {
                        add(SpeechUnits.scenarioStep(step), "$src:${step.id}")
                        step.choices.forEach { add(SpeechUnits.scenarioOutcome(it), "$src:${it.id}") }
                    }
                }
                "create", "reflect" -> {
                    add(SpeechUnits.createPrompt(repo.loadCreateLesson(subject.id, topic.itemsFile)), "$src:create")
                }
                else -> {
                    val bundled = repo.loadTopicItems(subject.id, topic.itemsFile)
                    bundled.forEach { addItem(it, subject, "$src:${it.id}") }
                    StudyCardCatalog.cardsForTopic(subject, topic, "").forEach { card ->
                        add(SpeechUnits.option(card.audioText, SpeechUnits.ID), "$src:studycard")
                    }
                    val first = DynamicQuestionEngine.prepareSessionItems(subject, topic, bundled, Random(0))
                    if (first.any { it.audioParts != null }) {
                        generatedTopics++
                        repeat(seeds) { seed ->
                            DynamicQuestionEngine.prepareSessionItems(subject, topic, bundled, Random(seed + 1))
                                .forEach { addItem(it, subject, "$src:live-${it.id.substringBeforeLast('-').substringBeforeLast('-')}") }
                        }
                    }
                }
            }
        }

        // 2. Phonics: word (normal and slow), sentence, every syllable (slow).
        for (card in PhonicsEngine.allCards()) {
            add(SpeechUnits.phonicsWord(card, false), "phonics:${card.id}")
            add(SpeechUnits.phonicsWord(card, true), "phonics:${card.id}")
            add(SpeechUnits.phonicsSentence(card), "phonics:${card.id}")
            card.syllables.forEach { add(SpeechUnits.phonicsSyllable(card, it), "phonics:${card.id}") }
        }

        // 3. Adventure stories: every landmark x friend x subject x topic title.
        val titles = topics.map { it.first to it.second.title }.distinct()
        for ((subject, title) in titles) {
            for (landmark in AdventureEngine.landmarkNames) for (friend in AdventureEngine.companionNames) {
                add(SpeechUnits.adventureStory(AdventureEngine.storyParts(landmark, friend, subject, title)), "adventure")
            }
        }

        // 4. Fixed Kotlin phrases and number clips.
        SpeechUnits.FIXED_PHRASES.forEach { add(SpeechUnits.single(it, SpeechUnits.ID), "fixed") }
        for (n in 0..999) {
            add(SpeechUnits.fromParts(listOf(NumberWords.id(n)), SpeechUnits.ID), "number")
            if (n in 1..999) add(SpeechUnits.fromParts(listOf(NumberWords.idRibu(n)), SpeechUnits.ID), "number-ribu")
            if (n in 1..99) add(SpeechUnits.fromParts(listOf(NumberWords.idJuta(n)), SpeechUnits.ID), "number-juta")
            if (n in 0..99) add(SpeechUnits.fromParts(listOf(NumberWords.en(n)), SpeechUnits.EN), "number-en")
        }

        // 5-9. Mengaji, Flashcards, Tracing, Speaking, and Co-Play catalogs.
        addStudioAndMengajiCatalogs(context)

        // Write the dump.
        val sorted = found.entries.sortedBy { it.key }
        val arr = JSONArray()
        for ((key, e) in sorted) {
            arr.put(
                JSONObject()
                    .put("key", key)
                    .put("lang", e.unit.lang)
                    .put("slow", e.unit.slow)
                    .put("text", e.unit.text)
                    .put("source", e.source)
            )
        }
        val root = File("..").canonicalFile
        val out = File(root, "build/voice/texts.json")
        out.parentFile!!.mkdirs()
        out.writeText(arr.toString(1))

        val groups = sorted.groupBy { "${it.value.unit.lang}/${if (it.value.unit.slow) "slow" else "normal"}" }
        println("VOICE DUMP: ${out.path}")
        groups.toSortedMap().forEach { (g, list) ->
            println("VOICE DUMP  $g: ${list.size} units, ${list.sumOf { it.value.unit.text.length }} chars")
        }
        println("VOICE DUMP  TOTAL: ${sorted.size} units, ${sorted.sumOf { it.value.unit.text.length }} chars, generator topics: $generatedTopics, seeds: $seeds")
        assertTrue(sorted.size > 1000)
    }
}
