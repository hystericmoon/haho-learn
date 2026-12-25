package com.example.games.congklak

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CongklakEngineTest {

    private fun assertSeedConservation(result: CongklakMoveResult, expectedTotal: Int) {
        for ((idx, step) in result.steps.withIndex()) {
            val sum = step.pitsAfter.sum() + step.seedsInHand
            assertEquals(
                "Seed conservation broken at step $idx ($step)",
                expectedTotal,
                sum
            )
            assertTrue("Negative pit count at step $idx", step.pitsAfter.all { it >= 0 })
            assertTrue("Negative hand count at step $idx", step.seedsInHand >= 0)
        }
        assertEquals(expectedTotal, result.finalState.totalSeedsOnBoard())
    }

    @Test
    fun initialBoard_hasCorrectSeedsAndEmptyStores_bothSizes() {
        val small = CongklakEngine.createGame(CongklakBoardSize.SMALL)
        assertEquals(12, small.pits.size)
        assertEquals(40, small.totalSeedsOnBoard())
        assertEquals(0, small.storeCount(CongklakPlayer.PLAYER_1))
        assertEquals(0, small.storeCount(CongklakPlayer.PLAYER_2))
        for (i in small.boardSize.holeRangeOf(CongklakPlayer.PLAYER_1)) assertEquals(4, small.pits[i])
        for (i in small.boardSize.holeRangeOf(CongklakPlayer.PLAYER_2)) assertEquals(4, small.pits[i])

        val large = CongklakEngine.createGame(CongklakBoardSize.LARGE)
        assertEquals(16, large.pits.size)
        assertEquals(98, large.totalSeedsOnBoard())
        assertEquals(0, large.storeCount(CongklakPlayer.PLAYER_1))
        assertEquals(0, large.storeCount(CongklakPlayer.PLAYER_2))
        for (i in large.boardSize.holeRangeOf(CongklakPlayer.PLAYER_1)) assertEquals(7, large.pits[i])
        for (i in large.boardSize.holeRangeOf(CongklakPlayer.PLAYER_2)) assertEquals(7, large.pits[i])
    }

    @Test
    fun rule_rejectsEmptyHoleOpponentHoleAndStores() {
        for (size in CongklakBoardSize.entries) {
            val base = CongklakEngine.createGame(size)
            val pits = base.pits.toMutableList()
            pits[0] = 0
            val state = base.copy(pits = pits, currentPlayer = CongklakPlayer.PLAYER_1)

            // Empty own hole
            assertNull(CongklakEngine.playMove(state, 0))
            // Own store & opponent store
            assertNull(CongklakEngine.playMove(state, size.player1StoreIndex))
            assertNull(CongklakEngine.playMove(state, size.player2StoreIndex))
            // Opponent hole
            assertNull(CongklakEngine.playMove(state, size.holeRangeOf(CongklakPlayer.PLAYER_2).first))
        }
    }

    @Test
    fun rule_extraTurn_whenLastSeedLandsInOwnStore_bothPlayersBothSizes() {
        for (size in CongklakBoardSize.entries) {
            for (player in CongklakPlayer.entries) {
                val pits = MutableList(size.totalPits) { 0 }
                val ownHoles = size.holeRangeOf(player).toList()
                val oppHoles = size.holeRangeOf(player.opponent()).toList()
                val lastOwnHole = ownHoles.last()
                // 1 seed in last hole lands directly in own store, keep 1 seed in first own hole so game continues
                pits[lastOwnHole] = 1
                pits[ownHoles.first()] = 2
                pits[oppHoles.first()] = 2
                pits[size.storeIndexOf(player.opponent())] = size.totalSeeds - 5

                val state = CongklakGameState(
                    boardSize = size,
                    mode = CongklakMode.TWO_PLAYER,
                    difficulty = CongklakDifficulty.EASY,
                    pits = pits,
                    currentPlayer = player
                )
                val res = CongklakEngine.playMove(state, lastOwnHole)!!
                assertSeedConservation(res, size.totalSeeds)
                assertTrue("Expected extra turn for $player on $size", res.extraTurn)
                assertEquals(player, res.finalState.currentPlayer)
                assertEquals(1, res.finalState.storeCount(player))
                assertFalse(res.gameEnded)
            }
        }
    }

    @Test
    fun rule_relayScoop_whenLastSeedLandsInNonEmptyHoleOnEitherSide_bothPlayersBothSizes() {
        for (size in CongklakBoardSize.entries) {
            for (player in CongklakPlayer.entries) {
                val pits = MutableList(size.totalPits) { 0 }
                val ownHoles = size.holeRangeOf(player).toList()
                val oppHoles = size.holeRangeOf(player.opponent()).toList()
                // Put 2 seeds in lastOwnHole -> drops 1 in ownStore, 2nd lands in oppHoles[0] (which has 1 seed -> relay!)
                // Relay scoops 2 seeds from oppHoles[0] -> drops in oppHoles[1] (empty) and oppHoles[2] (empty) -> stops!
                pits[ownHoles.last()] = 2
                pits[oppHoles[0]] = 1
                pits[ownHoles.first()] = 3
                pits[size.storeIndexOf(player)] = size.totalSeeds - 6

                val state = CongklakGameState(
                    boardSize = size,
                    mode = CongklakMode.TWO_PLAYER,
                    difficulty = CongklakDifficulty.EASY,
                    pits = pits,
                    currentPlayer = player
                )
                val res = CongklakEngine.playMove(state, ownHoles.last())!!
                assertSeedConservation(res, size.totalSeeds)

                val scoops = res.steps.filterIsInstance<CongklakStep.Scoop>()
                assertEquals("Should scoop initially and once on relay", 2, scoops.size)
                assertFalse(scoops[0].isRelay)
                assertTrue(scoops[1].isRelay)
                assertEquals(oppHoles[0], scoops[1].pitIndex)
                assertEquals(2, scoops[1].pickedCount)
                assertEquals(0, res.finalState.pits[oppHoles[0]])
                assertEquals(1, res.finalState.pits[oppHoles[1]])
                assertEquals(1, res.finalState.pits[oppHoles[2]])
                assertEquals(player.opponent(), res.finalState.currentPlayer)
                assertFalse(res.extraTurn)
            }
        }
    }

    @Test
    fun rule_tembakCapture_whenLastSeedLandsInEmptyOwnHoleWithOppositeSeeds_bothPlayersBothSizes() {
        for (size in CongklakBoardSize.entries) {
            for (player in CongklakPlayer.entries) {
                val pits = MutableList(size.totalPits) { 0 }
                val ownHoles = size.holeRangeOf(player).toList()
                val startHole = ownHoles[0]
                val landingHole = ownHoles[1]
                val oppositeHole = size.oppositeHole(landingHole)
                val otherOppHole = size.holeRangeOf(player.opponent()).first { it != oppositeHole }

                pits[startHole] = 1
                pits[landingHole] = 0
                pits[oppositeHole] = 5
                pits[otherOppHole] = 2
                pits[size.storeIndexOf(player.opponent())] = size.totalSeeds - 8

                val state = CongklakGameState(
                    boardSize = size,
                    mode = CongklakMode.TWO_PLAYER,
                    difficulty = CongklakDifficulty.EASY,
                    pits = pits,
                    currentPlayer = player
                )
                val res = CongklakEngine.playMove(state, startHole)!!
                assertSeedConservation(res, size.totalSeeds)
                assertEquals(6, res.capturedCount)
                assertEquals(6, res.finalState.storeCount(player))
                assertEquals(0, res.finalState.pits[landingHole])
                assertEquals(0, res.finalState.pits[oppositeHole])
                assertEquals(player.opponent(), res.finalState.currentPlayer)
                assertFalse(res.extraTurn)

                val captures = res.steps.filterIsInstance<CongklakStep.Capture>()
                assertEquals(1, captures.size)
                assertEquals(landingHole, captures[0].landingPitIndex)
                assertEquals(oppositeHole, captures[0].oppositePitIndex)
                assertEquals(6, captures[0].capturedCount)
            }
        }
    }

    @Test
    fun rule_noCapture_whenOppositeIsEmpty_orEmptyHoleIsOnOpponentSide() {
        for (size in CongklakBoardSize.entries) {
            // Case A: empty own hole, empty opposite -> seed stays, no capture
            val pitsA = MutableList(size.totalPits) { 0 }
            pitsA[0] = 1
            pitsA[size.holeRangeOf(CongklakPlayer.PLAYER_2).first] = 3
            pitsA[size.player2StoreIndex] = size.totalSeeds - 4
            val stateA = CongklakGameState(size, CongklakMode.TWO_PLAYER, CongklakDifficulty.EASY, pitsA, CongklakPlayer.PLAYER_1)
            val resA = CongklakEngine.playMove(stateA, 0)!!
            assertSeedConservation(resA, size.totalSeeds)
            assertEquals(0, resA.capturedCount)
            assertEquals(1, resA.finalState.pits[1])
            assertEquals(CongklakPlayer.PLAYER_2, resA.finalState.currentPlayer)

            // Case B: empty opponent hole whose opposite (own side) HAS seeds -> NO capture, seed stays
            val pitsB = MutableList(size.totalPits) { 0 }
            val p1Last = size.holeRangeOf(CongklakPlayer.PLAYER_1).last
            val p2First = size.holeRangeOf(CongklakPlayer.PLAYER_2).first
            val oppOfP2First = size.oppositeHole(p2First) // == p1Last
            assertEquals(p1Last, oppOfP2First)
            // Put 2 seeds in p1Last - 1 -> drops in p1Last (now 2? no keep p1Last=0, put 2 seeds in p1Last so it drops in store + p2First)
            // Keep p1Last with 2 seeds AND put 3 seeds in p1Last - 1; let's drop into p2First + 1 whose opposite is p1Last - 1 (has 3 seeds!)
            pitsB[p1Last] = 3 // drops in: store (1), p2First (1), p2First+1 (1, empty! opposite is p1Last-1 which has 4 seeds)
            pitsB[p1Last - 1] = 4
            pitsB[size.player2StoreIndex] = size.totalSeeds - 7
            val stateB = CongklakGameState(size, CongklakMode.TWO_PLAYER, CongklakDifficulty.EASY, pitsB, CongklakPlayer.PLAYER_1)
            val resB = CongklakEngine.playMove(stateB, p1Last)!!
            assertSeedConservation(resB, size.totalSeeds)
            assertEquals(0, resB.capturedCount)
            assertEquals(1, resB.finalState.pits[p2First + 1])
            assertEquals(4, resB.finalState.pits[p1Last - 1])
            assertEquals(CongklakPlayer.PLAYER_2, resB.finalState.currentPlayer)
        }
    }

    @Test
    fun rule_skipsOpponentStoreAndWrapsAllTheWayRound_bothPlayersBothSizes() {
        for (size in CongklakBoardSize.entries) {
            for (player in CongklakPlayer.entries) {
                val ownHoles = size.holeRangeOf(player).toList()
                val ownStore = size.storeIndexOf(player)
                val oppStore = size.storeIndexOf(player.opponent())

                // Full lap length = 2 * holesPerSide + 1 (all holes + own store, skipping opponent store).
                val lap = size.holesPerSide * 2 + 1
                val pits = MutableList(size.totalPits) { 0 }
                val startHole = ownHoles[0]
                // Start with exactly `lap` seeds: drops 1 in every other pit + own store, and the last seed back into startHole!
                // Because startHole was scooped to 0, landing back in startHole hits an empty own hole whose opposite NOW has 1 seed -> Tembak!
                pits[startHole] = lap
                pits[ownStore] = size.totalSeeds - lap

                val state = CongklakGameState(
                    boardSize = size,
                    mode = CongklakMode.TWO_PLAYER,
                    difficulty = CongklakDifficulty.EASY,
                    pits = pits,
                    currentPlayer = player
                )
                val res = CongklakEngine.playMove(state, startHole)!!
                assertSeedConservation(res, size.totalSeeds)

                // Verify opponent store was NEVER dropped into
                val drops = res.steps.filterIsInstance<CongklakStep.Drop>()
                assertEquals(lap, drops.size)
                assertTrue("Opponent store must always be skipped", drops.none { it.toPitIndex == oppStore })
                assertEquals("Opponent store must remain 0", 0, res.finalState.pits[oppStore])

                // Last drop landed back on startHole -> Tembak captured startHole (1) + opposite (1) = 2 seeds!
                assertEquals(startHole, drops.last().toPitIndex)
                assertEquals(2, res.capturedCount)
                // Own store gained 1 from passing + 2 from Tembak = 3
                assertEquals(3, res.seedsGainedInStore)
            }
        }
    }

    @Test
    fun rule_gameEndsWhenNextPlayerRowIsEmpty_andOtherPlayerSweepsRemainingSeeds() {
        for (size in CongklakBoardSize.entries) {
            // Case 1: P1 ends turn normally, P2 has no seeds -> P1 sweeps remaining P1 seeds
            val pits = MutableList(size.totalPits) { 0 }
            pits[0] = 1
            pits[2] = 5
            pits[size.player2StoreIndex] = size.totalSeeds - 6
            val state = CongklakGameState(size, CongklakMode.TWO_PLAYER, CongklakDifficulty.EASY, pits, CongklakPlayer.PLAYER_1)
            val res = CongklakEngine.playMove(state, 0)!!
            assertSeedConservation(res, size.totalSeeds)
            assertTrue(res.gameEnded)
            assertTrue(res.finalState.isFinished)
            assertEquals(6, res.finalState.storeCount(CongklakPlayer.PLAYER_1))
            assertEquals(0, res.finalState.rowSeedCount(CongklakPlayer.PLAYER_1))
            assertEquals(0, res.finalState.rowSeedCount(CongklakPlayer.PLAYER_2))

            // Case 2: P1 gets extra turn by emptying their very last seed into store -> P1 has 0 seeds on their own turn -> P2 sweeps!
            val pits2 = MutableList(size.totalPits) { 0 }
            val p1Last = size.holeRangeOf(CongklakPlayer.PLAYER_1).last
            val p2First = size.holeRangeOf(CongklakPlayer.PLAYER_2).first
            pits2[p1Last] = 1
            pits2[p2First] = 7
            pits2[size.player1StoreIndex] = size.totalSeeds - 8
            val state2 = CongklakGameState(size, CongklakMode.TWO_PLAYER, CongklakDifficulty.EASY, pits2, CongklakPlayer.PLAYER_1)
            val res2 = CongklakEngine.playMove(state2, p1Last)!!
            assertSeedConservation(res2, size.totalSeeds)
            assertTrue(res2.gameEnded)
            assertFalse("Game ended so no extra turn remains", res2.extraTurn)
            assertEquals(7, res2.finalState.storeCount(CongklakPlayer.PLAYER_2))
            assertEquals(size.totalSeeds - 7, res2.finalState.storeCount(CongklakPlayer.PLAYER_1))
        }
    }

    @Test
    fun thousandRandomGames_bothSizes_allFinishWithin200Choices_andConserveSeeds() {
        for (size in CongklakBoardSize.entries) {
            val rng = Random(20261225L + size.holesPerSide)
            var maxChoices = 0
            for (gameNum in 0 until 1000) {
                var state = CongklakEngine.createGame(
                    boardSize = size,
                    mode = CongklakMode.TWO_PLAYER,
                    seed = gameNum.toLong() + 1L
                )
                var choices = 0
                while (!state.isFinished && choices < 200) {
                    val moves = state.validMoves()
                    assertTrue("Game $gameNum stuck with no moves before finish", moves.isNotEmpty())
                    val pick = moves[rng.nextInt(moves.size)]
                    val res = CongklakEngine.playMove(state, pick)!!
                    // Check seed conservation on every step for first 50 games (fast) and final state for all 1,000
                    if (gameNum < 50) {
                        assertSeedConservation(res, size.totalSeeds)
                    } else {
                        assertEquals(size.totalSeeds, res.finalState.totalSeedsOnBoard())
                    }
                    state = res.finalState
                    choices++
                }
                assertTrue(
                    "Game $gameNum on $size did not finish within 200 choices (choices=$choices)",
                    state.isFinished
                )
                assertEquals(
                    size.totalSeeds,
                    state.storeCount(CongklakPlayer.PLAYER_1) + state.storeCount(CongklakPlayer.PLAYER_2)
                )
                assertNotNull(state.outcome())
                if (choices > maxChoices) maxChoices = choices
            }
            assertTrue("All 1,000 games on $size finished within 200 choices (max=$maxChoices)", maxChoices <= 200)
        }
    }

    @Test
    fun aiStrength_400GamesAgainstRandom_sulitOver75Percent_mudahBetween35And65Percent() {
        fun playSeries(difficulty: CongklakDifficulty, games: Int): Double {
            val rng = Random(99100L + difficulty.ordinal * 777L)
            var aiWins = 0
            for (i in 0 until games) {
                // Alternate who goes first to measure pure AI strength cleanly
                val startingPlayer = if (i % 2 == 0) CongklakPlayer.PLAYER_1 else CongklakPlayer.PLAYER_2
                var state = CongklakEngine.createGame(
                    boardSize = CongklakBoardSize.SMALL,
                    mode = CongklakMode.VS_HAHO,
                    difficulty = difficulty,
                    startingPlayer = startingPlayer,
                    seed = 1000L + i
                )
                while (!state.isFinished) {
                    val hole = if (state.currentPlayer == CongklakPlayer.PLAYER_2) {
                        CongklakEngine.chooseAiHole(state, difficulty, rng)!!
                    } else {
                        val moves = state.validMoves()
                        moves[rng.nextInt(moves.size)]
                    }
                    state = CongklakEngine.playMove(state, hole)!!.finalState
                }
                if (state.outcome() == CongklakOutcome.PLAYER_2_WIN) {
                    aiWins++
                }
            }
            return aiWins.toDouble() / games.toDouble()
        }

        val sulitWinRate = playSeries(CongklakDifficulty.HARD, 400)
        val mudahWinRate = playSeries(CongklakDifficulty.EASY, 400)

        assertTrue(
            "Expected Sulit win rate > 75% on Papan Kecil, got ${(sulitWinRate * 100).toInt()}%",
            sulitWinRate > 0.75
        )
        assertTrue(
            "Expected Mudah win rate between 35% and 65% on Papan Kecil, got ${(mudahWinRate * 100).toInt()}%",
            mudahWinRate in 0.35..0.65
        )
    }

    @Test
    fun saveAndRestore_midGame_andCorruptJsonNeverCrashes() {
        var state = CongklakEngine.createGame(
            boardSize = CongklakBoardSize.LARGE,
            mode = CongklakMode.VS_HAHO,
            difficulty = CongklakDifficulty.MEDIUM,
            seed = 42L
        )
        // Play 5 moves into the game
        val rng = Random(42L)
        repeat(5) {
            if (!state.isFinished) {
                val moves = state.validMoves()
                state = CongklakEngine.playMove(state, moves[rng.nextInt(moves.size)])!!.finalState
            }
        }

        val original = CongklakSave(
            unlockedSeedIds = setOf(CongklakSeedSet.SAWO.id, CongklakSeedSet.KERANG.id, CongklakSeedSet.KERIKIL.id),
            selectedSeedId = CongklakSeedSet.KERANG.id,
            lastMode = CongklakMode.TWO_PLAYER,
            lastBoardSize = CongklakBoardSize.LARGE,
            lastDifficulty = CongklakDifficulty.HARD,
            hasPlayedOnce = true,
            activeGame = state
        )

        val json = original.toJsonString()
        val restored = CongklakSave.fromJsonString(json)

        assertEquals(original, restored)
        assertEquals(state.pits, restored.activeGame?.pits)
        assertEquals(state.currentPlayer, restored.activeGame?.currentPlayer)

        // Unlock progression on finish
        val (afterFinish, unlocked) = restored.withFinishedGame()
        assertEquals(CongklakSeedSet.SAGA, unlocked)
        assertNull(afterFinish.activeGame)
        assertTrue(CongklakSeedSet.SAGA.id in afterFinish.unlockedSeedIds)

        // Corrupt JSON gracefully returns a fresh save
        val freshFromGarbage = CongklakSave.fromJsonString("{not valid json")
        assertEquals(CongklakSave(), freshFromGarbage)

        // Tampered seed total drops activeGame safely
        val tamperedJson = json.replace("\"pits\":[", "\"pits\":[999,")
        val recovered = CongklakSave.fromJsonString(tamperedJson)
        assertNull(recovered.activeGame)
        assertTrue(CongklakSeedSet.SAWO.id in recovered.unlockedSeedIds)
    }
}
