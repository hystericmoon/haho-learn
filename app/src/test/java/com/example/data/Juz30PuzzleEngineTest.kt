package com.example.data

import com.example.audio.Juz30RecitationPlayer
import com.example.audio.Juz30Reciter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Juz30PuzzleEngineTest {

    private fun loadAllSurahs() =
        Juz30Catalog.loadSurahs(RuntimeEnvironment.getApplication())

    @Test
    fun catalogLoadsAll37VerifiedSurahsAnd564Ayahs() {
        val surahs = loadAllSurahs()
        assertEquals("Expected 37 Surahs in Juz 30 (78-114)", 37, surahs.size)
        assertEquals(78, surahs.first().number)
        assertEquals(114, surahs.last().number)
        assertEquals((78..114).toList(), surahs.map { it.number })

        val totalAyahs = surahs.sumOf { it.ayahs.size }
        assertEquals("Expected 564 verified ayahs in Juz 30", 564, totalAyahs)

        for (surah in surahs) {
            assertEquals("Surah ${surah.number} ayahCount matches loaded ayahs", surah.ayahCount, surah.ayahs.size)
            assertTrue("Surah ${surah.number} has Arabic name", surah.arabicName.isNotBlank())
            assertTrue("Surah ${surah.number} has Indonesian meaning", surah.indonesianName.isNotBlank())
            for (ayah in surah.ayahs) {
                assertTrue("Surah ${surah.number}:${ayah.ayah} has displayWords", ayah.displayWords.isNotEmpty())
                assertTrue("Surah ${surah.number}:${ayah.ayah} has Arabic text", ayah.fullArabic.isNotBlank())
                assertTrue("Surah ${surah.number}:${ayah.ayah} has Latin text", ayah.latin.isNotBlank())
                assertTrue("Surah ${surah.number}:${ayah.ayah} has Kemenag meaning", ayah.translationId.isNotBlank())
            }
        }
    }

    @Test
    fun sortSurahsSupportsSurahOrderAndShortestFirst() {
        val surahs = loadAllSurahs()

        val bySurahOrder = Juz30PuzzleEngine.sortSurahs(surahs, Juz30SortOrder.SURAH_ORDER)
        assertEquals((78..114).toList(), bySurahOrder.map { it.number })

        val byShortest = Juz30PuzzleEngine.sortSurahs(surahs, Juz30SortOrder.SHORTEST_FIRST)
        assertEquals(3, byShortest.first().ayahCount)
        assertEquals(46, byShortest.last().ayahCount)
        for (i in 0 until byShortest.lastIndex) {
            val a = byShortest[i]
            val b = byShortest[i + 1]
            assertTrue(
                "Expected ${a.number}(${a.ayahCount}) <= ${b.number}(${b.ayahCount})",
                a.ayahCount < b.ayahCount || (a.ayahCount == b.ayahCount && a.number > b.number)
            )
        }
    }

    @Test
    fun buildStagesSplitsLongSurahsCleanlyWithoutOrphans() {
        val surahs = loadAllSurahs()

        for (surah in surahs) {
            val stages = Juz30PuzzleEngine.buildStages(surah)
            assertTrue("Surah ${surah.number} has at least 1 stage", stages.isNotEmpty())

            if (surah.ayahs.size <= 7) {
                assertEquals("Short Surah ${surah.number} stays 1 full stage", 1, stages.size)
                assertEquals(surah.ayahs.size, stages.first().ayahs.size)
            } else {
                assertTrue("Long Surah ${surah.number} splits into >1 stages", stages.size >= 2)
                for (stage in stages) {
                    assertTrue(
                        "Stage ${stage.id} must avoid 1-2 ayah orphan (got ${stage.ayahs.size})",
                        stage.ayahs.size in 4..6
                    )
                }
            }

            // Full sequential coverage of every ayah in the Surah
            val flattened = stages.flatMap { it.ayahs }.map { it.ayah }
            assertEquals((1..surah.ayahs.size).toList(), flattened)
        }
    }

    @Test
    fun all37SurahsGenerateValidDeterministicBlendedRoundsWithDedupedDistractors() {
        val surahs = loadAllSurahs()

        for (surah in surahs) {
            val stages = Juz30PuzzleEngine.buildStages(surah)
            for (stage in stages) {
                val seed = surah.number * 1000L + stage.stageIndex
                val roundsA = Juz30PuzzleEngine.generateStageRounds(stage, surah, surahs, seed)
                val roundsB = Juz30PuzzleEngine.generateStageRounds(stage, surah, surahs, seed)

                assertEquals("Deterministic rounds for ${stage.id}", roundsA, roundsB)
                assertTrue("Non-empty rounds for ${stage.id}", roundsA.isNotEmpty())

                val modes = roundsA.map { it.mode }.toSet()
                assertTrue(
                    "Stage ${stage.id} should include FillBlanks, got $modes",
                    Juz30GameMode.FILL_BLANKS in modes
                )
                assertTrue(
                    "Stage ${stage.id} should include MissingAyah, got $modes",
                    Juz30GameMode.MISSING_AYAH in modes
                )

                for (round in roundsA) {
                    when (round) {
                        is Juz30Round.FillBlanks -> {
                            assertTrue(
                                "FillBlanks ${round.id} has 1-2 blanks",
                                round.blankIndices.size in 1..2
                            )
                            assertTrue(
                                "FillBlanks ${round.id} has wordBank >= blanks + 3",
                                round.wordBank.size >= round.blankIndices.size + 3
                            )
                            val missingNormalized = round.blankIndices.map { idx ->
                                Juz30PuzzleEngine.normalizeArabic(round.words[idx])
                            }
                            val bankNormalized = round.wordBank.map { it.normalized }
                            for (need in missingNormalized) {
                                assertTrue(
                                    "Word bank for ${round.id} contains required word $need",
                                    need in bankNormalized
                                )
                            }
                            // Distractors (everything beyond the required missing words) must not duplicate each other or answers
                            val distractorNorms = bankNormalized.toMutableList()
                            for (need in missingNormalized) {
                                distractorNorms.remove(need)
                            }
                            assertEquals(
                                "Distractors in ${round.id} must be unique by normalized Arabic",
                                distractorNorms.size,
                                distractorNorms.toSet().size
                            )
                            for (d in distractorNorms) {
                                assertTrue(
                                    "Distractor '$d' in ${round.id} must not duplicate a missing answer",
                                    d !in missingNormalized
                                )
                            }
                        }

                        is Juz30Round.ContinueAyah -> {
                            assertTrue("ContinueAyah ${round.id} has prompt prefix", round.promptPrefix.isNotBlank())
                            assertEquals("ContinueAyah ${round.id} has 4 choices", 4, round.choices.size)
                            assertEquals(
                                "ContinueAyah ${round.id} has exactly 1 correct choice",
                                1,
                                round.choices.count { it.isCorrect }
                            )
                            val uniqueNorms = round.choices.map { it.normalized }.toSet()
                            assertEquals(
                                "ContinueAyah ${round.id} choices are deduplicated",
                                4,
                                uniqueNorms.size
                            )
                        }

                        is Juz30Round.MissingAyah -> {
                            assertEquals("MissingAyah ${round.id} has 3-ayah sequence", 3, round.sequenceAyahs.size)
                            assertTrue(
                                "MissingAyah ${round.id} missing index in 0..2",
                                round.missingIndexInSequence in 0..2
                            )
                            assertEquals("MissingAyah ${round.id} has 4 choices", 4, round.choices.size)
                            assertEquals(
                                "MissingAyah ${round.id} has exactly 1 correct choice",
                                1,
                                round.choices.count { it.isCorrect }
                            )
                            val uniqueNorms = round.choices.map { it.normalized }.toSet()
                            assertEquals(
                                "MissingAyah ${round.id} choices are deduplicated",
                                4,
                                uniqueNorms.size
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun normalizeArabicStripsHarakatTatweelAndUnifiesAlefVariants() {
        val withHarakat = "إِنَّا أَعْطَيْنَـٰكَ ٱلْكَوْثَرَ"
        val plain = "انا اعطينك الكوثر"
        assertEquals(
            Juz30PuzzleEngine.normalizeArabic(plain),
            Juz30PuzzleEngine.normalizeArabic(withHarakat)
        )
        assertNotEquals(
            Juz30PuzzleEngine.normalizeArabic("قل هو الله احد"),
            Juz30PuzzleEngine.normalizeArabic("قل اعوذ برب الفلق")
        )
    }

    @Test
    fun starScoringAndPersistenceEncodingFollowRules() {
        // 0 mistakes = 3 stars
        assertEquals(3, Juz30PuzzleEngine.calculateStars(totalRounds = 5, mistakes = 0))
        // <= 2 mistakes = 2 stars
        assertEquals(2, Juz30PuzzleEngine.calculateStars(totalRounds = 5, mistakes = 1))
        assertEquals(2, Juz30PuzzleEngine.calculateStars(totalRounds = 5, mistakes = 2))
        // <= 35% of 10 rounds (3 mistakes) = 2 stars
        assertEquals(2, Juz30PuzzleEngine.calculateStars(totalRounds = 10, mistakes = 3))
        // > 2 mistakes and > 35% = 1 star
        assertEquals(1, Juz30PuzzleEngine.calculateStars(totalRounds = 5, mistakes = 3))

        val original = mapOf("108-1" to 3, "112-1" to 2, "78-1" to 1)
        val encoded = Juz30PuzzleEngine.encodeStarsMap(original)
        val decoded = Juz30PuzzleEngine.decodeStarsMap(encoded)
        assertEquals(original, decoded)
        assertEquals(emptyMap<String, Int>(), Juz30PuzzleEngine.decodeStarsMap(null))
        assertEquals(emptyMap<String, Int>(), Juz30PuzzleEngine.decodeStarsMap(""))
    }

    @Test
    fun recitationPlayerFormatsEveryAyahUrlsSafely() {
        assertEquals("078001.mp3", Juz30RecitationPlayer.formatAyahFileName(78, 1))
        assertEquals("114006.mp3", Juz30RecitationPlayer.formatAyahFileName(114, 6))
        assertEquals(
            "https://everyayah.com/data/Husary_Muallim_128kbps/108001.mp3",
            Juz30RecitationPlayer.buildEveryAyahUrl(108, 1, Juz30Reciter.HUSARY_MUALLIM)
        )
        assertEquals(
            "https://everyayah.com/data/Alafasy_128kbps/112004.mp3",
            Juz30RecitationPlayer.buildEveryAyahUrl(112, 4, Juz30Reciter.ALAFASY)
        )
    }
}
