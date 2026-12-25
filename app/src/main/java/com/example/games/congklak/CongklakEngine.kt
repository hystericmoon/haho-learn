package com.example.games.congklak

import kotlin.random.Random

/**
 * Pure Kotlin rules engine and opponent AI for Congklak.
 * Zero Android or Compose dependencies. Deterministic via seeded [Random].
 *
 * The engine computes the entire move up front and returns a step list so the
 * animation layer only replays verified steps and can never disagree with the rules.
 */
object CongklakEngine {

    /** Bonus weight for landing in own store when evaluating Sulit / Sedang moves. */
    const val EXTRA_TURN_BONUS = 3

    /** Creates a fresh board with equal seeds in every small hole and empty stores. */
    fun createGame(
        boardSize: CongklakBoardSize = CongklakBoardSize.SMALL,
        mode: CongklakMode = CongklakMode.VS_HAHO,
        difficulty: CongklakDifficulty = CongklakDifficulty.EASY,
        startingPlayer: CongklakPlayer = CongklakPlayer.PLAYER_1,
        seed: Long = 1L
    ): CongklakGameState {
        val pits = List(boardSize.totalPits) { idx ->
            if (boardSize.isStore(idx)) 0 else boardSize.initialSeedsPerHole
        }
        return CongklakGameState(
            boardSize = boardSize,
            mode = mode,
            difficulty = difficulty,
            pits = pits,
            currentPlayer = startingPlayer,
            movesPlayed = 0,
            isFinished = false,
            rngSeed = seed
        )
    }

    /** Returns true if [pitIndex] is a legal choice for [state.currentPlayer]. */
    fun canPlayHole(state: CongklakGameState, pitIndex: Int): Boolean {
        if (state.isFinished) return false
        if (pitIndex !in state.boardSize.holeRangeOf(state.currentPlayer)) return false
        return state.pits[pitIndex] > 0
    }

    /** Next pit clockwise for [actor], always skipping the opponent's store. */
    fun nextPitClockwise(
        boardSize: CongklakBoardSize,
        currentPit: Int,
        actor: CongklakPlayer
    ): Int {
        val opponentStore = boardSize.storeIndexOf(actor.opponent())
        var next = (currentPit + 1) % boardSize.totalPits
        if (next == opponentStore) {
            next = (next + 1) % boardSize.totalPits
        }
        return next
    }

    /**
     * Executes a complete move starting from [holeIndex] for [state.currentPlayer].
     * Returns null if [holeIndex] is not a legal hole for the current player.
     */
    fun playMove(state: CongklakGameState, holeIndex: Int): CongklakMoveResult? {
        if (!canPlayHole(state, holeIndex)) return null

        val boardSize = state.boardSize
        val actor = state.currentPlayer
        val ownStore = boardSize.storeIndexOf(actor)
        val storeBefore = state.pits[ownStore]

        val pits = state.pits.toMutableList()
        val steps = mutableListOf<CongklakStep>()

        var currentPit = holeIndex
        var isRelay = false
        var extraTurn = false
        var capturedCount = 0

        while (true) {
            val picked = pits[currentPit]
            pits[currentPit] = 0
            var hand = picked
            steps += CongklakStep.Scoop(
                pitIndex = currentPit,
                pickedCount = picked,
                isRelay = isRelay,
                pitsAfter = pits.toList(),
                seedsInHand = hand
            )

            var fromPit = currentPit
            var lastLandedPit = currentPit
            while (hand > 0) {
                val target = nextPitClockwise(boardSize, fromPit, actor)
                hand -= 1
                pits[target] += 1
                val isLast = hand == 0
                steps += CongklakStep.Drop(
                    fromPitIndex = fromPit,
                    toPitIndex = target,
                    isStore = target == ownStore,
                    isLastInHand = isLast,
                    pitsAfter = pits.toList(),
                    seedsInHand = hand
                )
                fromPit = target
                lastLandedPit = target
            }

            // Decide what happens based on where the last seed landed.
            if (lastLandedPit == ownStore) {
                // Rule 3a: Last seed in own store -> choose another hole and play again.
                extraTurn = true
                break
            }

            val seedsNowInLanded = pits[lastLandedPit]
            if (seedsNowInLanded > 1) {
                // Rule 3b: Landed in a hole that already had seeds (on either side) -> scoop & keep going!
                currentPit = lastLandedPit
                isRelay = true
                continue
            }

            // Otherwise seedsNowInLanded == 1 (the hole was empty before this last seed).
            val ownerOfLanded = boardSize.ownerOfHole(lastLandedPit)
            if (ownerOfLanded == actor) {
                val opposite = boardSize.oppositeHole(lastLandedPit)
                val oppositeSeeds = pits[opposite]
                if (oppositeSeeds > 0) {
                    // Rule 3c: "Tembak!" Capture last seed + all opposite seeds into own store.
                    val totalCaptured = 1 + oppositeSeeds
                    pits[lastLandedPit] = 0
                    pits[opposite] = 0
                    pits[ownStore] += totalCaptured
                    capturedCount = totalCaptured
                    steps += CongklakStep.Capture(
                        landingPitIndex = lastLandedPit,
                        oppositePitIndex = opposite,
                        storeIndex = ownStore,
                        capturedCount = totalCaptured,
                        pitsAfter = pits.toList()
                    )
                }
            }
            // Rule 3c / 3d: Turn ends.
            break
        }

        // Determine who would play next, then check Rule 4 (game end condition).
        val nextPlayer = if (extraTurn) actor else actor.opponent()
        val nextPlayerHasSeeds = boardSize.holeRangeOf(nextPlayer).any { pits[it] > 0 }
        var gameEnded = false

        if (!nextPlayerHasSeeds) {
            gameEnded = true
            val sweeper = nextPlayer.opponent()
            val sweeperStore = boardSize.storeIndexOf(sweeper)
            val sweptPits = mutableListOf<Pair<Int, Int>>()
            var totalSwept = 0
            for (idx in boardSize.holeRangeOf(sweeper)) {
                val count = pits[idx]
                if (count > 0) {
                    sweptPits += idx to count
                    totalSwept += count
                    pits[idx] = 0
                }
            }
            if (totalSwept > 0) {
                pits[sweeperStore] += totalSwept
                steps += CongklakStep.EndSweep(
                    sweepingPlayer = sweeper,
                    sweptFromPits = sweptPits,
                    storeIndex = sweeperStore,
                    totalSwept = totalSwept,
                    pitsAfter = pits.toList()
                )
            }
        }

        // Advance deterministic RNG seed for subsequent AI choices.
        val nextSeed = state.rngSeed * 6364136223846793005L + 1442695040888963407L + holeIndex.toLong()

        val finalState = state.copy(
            pits = pits.toList(),
            currentPlayer = nextPlayer,
            movesPlayed = state.movesPlayed + 1,
            isFinished = gameEnded,
            rngSeed = nextSeed
        )

        return CongklakMoveResult(
            actor = actor,
            chosenHole = holeIndex,
            steps = steps,
            finalState = finalState,
            extraTurn = extraTurn && !gameEnded,
            capturedCount = capturedCount,
            seedsGainedInStore = finalState.pits[ownStore] - storeBefore,
            gameEnded = gameEnded
        )
    }

    /**
     * Evaluates a single legal hole one move ahead:
     * score = seeds gained in own store during this move + 3 if landing in own store (extra turn).
     */
    fun scoreMoveOneStepAhead(state: CongklakGameState, holeIndex: Int): Int {
        val result = playMove(state, holeIndex) ?: return Int.MIN_VALUE
        val bonus = if (result.extraTurn) EXTRA_TURN_BONUS else 0
        return result.seedsGainedInStore + bonus
    }

    /**
     * Picks the best hole for [state.currentPlayer] using one-move lookahead.
     * Ties are broken using [rng] so play stays lively and unbiased.
     */
    fun chooseBestHole(state: CongklakGameState, rng: Random = Random(state.rngSeed)): Int? {
        val moves = state.validMoves()
        if (moves.isEmpty()) return null
        var bestScore = Int.MIN_VALUE
        val bestHoles = mutableListOf<Int>()
        for (hole in moves) {
            val score = scoreMoveOneStepAhead(state, hole)
            if (score > bestScore) {
                bestScore = score
                bestHoles.clear()
                bestHoles += hole
            } else if (score == bestScore) {
                bestHoles += hole
            }
        }
        return bestHoles[rng.nextInt(bestHoles.size)]
    }

    /**
     * Chooses a move for Haho according to [difficulty]:
     * - [CongklakDifficulty.EASY]: random valid hole
     * - [CongklakDifficulty.MEDIUM]: 50% random, 50% best hole
     * - [CongklakDifficulty.HARD]: always the best hole (1-move lookahead)
     */
    fun chooseAiHole(
        state: CongklakGameState,
        difficulty: CongklakDifficulty = state.difficulty,
        rng: Random = Random(state.rngSeed)
    ): Int? {
        val moves = state.validMoves()
        if (moves.isEmpty()) return null
        return when (difficulty) {
            CongklakDifficulty.EASY -> moves[rng.nextInt(moves.size)]
            CongklakDifficulty.MEDIUM -> {
                if (rng.nextBoolean()) {
                    chooseBestHole(state, rng)
                } else {
                    moves[rng.nextInt(moves.size)]
                }
            }
            CongklakDifficulty.HARD -> chooseBestHole(state, rng)
        }
    }

    /**
     * Returns the best opening hole for the first-game fingertip hint (deterministic).
     */
    fun findHintHole(state: CongklakGameState): Int? {
        val moves = state.validMoves()
        if (moves.isEmpty()) return null
        var bestHole = moves.first()
        var bestScore = Int.MIN_VALUE
        for (hole in moves) {
            val score = scoreMoveOneStepAhead(state, hole)
            if (score > bestScore) {
                bestScore = score
                bestHole = hole
            }
        }
        return bestHole
    }
}
