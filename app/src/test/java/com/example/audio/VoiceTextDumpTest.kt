package com.example.audio

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AdventureEngine
import com.example.data.CurriculumRepository
import com.example.data.DynamicQuestionEngine
import com.example.data.PhonicsEngine
import com.example.data.StudyCardCatalog
import com.example.data.SubjectKey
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

    private fun addItem(item: PracticeItem, subject: SubjectKey, source: String) {
        val lang = langOf(subject)
        add(SpeechUnits.itemPrompt(item, lang), "$source:prompt")
        add(SpeechUnits.itemFeedback(item, true), "$source:feedback")
        add(SpeechUnits.itemFeedback(item, false), "$source:feedback")
        if (item.type == "mcq") item.options.forEach { add(SpeechUnits.option(it, lang), "$source:option") }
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
