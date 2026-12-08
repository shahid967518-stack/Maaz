package com.example.ui

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.GameRepository
import com.example.game.BlastEffect
import com.example.game.BoardCell
import com.example.game.BoosterType
import com.example.game.CandyColor
import com.example.game.FloatingCallout
import com.example.game.GamePhase
import com.example.game.GridPos
import com.example.game.LevelCatalog
import com.example.game.LevelConfig
import com.example.game.LevelObjective
import com.example.game.Match3Engine
import com.example.game.SoundEffectsManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ObjectiveProgress(
    val objective: LevelObjective,
    val current: Int
) {
    val isComplete: Boolean get() = current >= objective.target
    val remaining: Int get() = (objective.target - current).coerceAtLeast(0)
}

data class GameUiState(
    val config: LevelConfig,
    val board: List<List<BoardCell>> = emptyList(),
    val score: Int = 0,
    val movesLeft: Int = config.moves,
    val objectiveProgress: List<ObjectiveProgress> = emptyList(),
    val selectedPos: GridPos? = null,
    val hintPair: Pair<GridPos, GridPos>? = null,
    val clearingPositions: Set<GridPos> = emptySet(),
    val blastEffects: List<BlastEffect> = emptyList(),
    val callout: FloatingCallout? = null,
    val phase: GamePhase = GamePhase.PLAYING,
    val hammerModeActive: Boolean = false,
    val cascadeLevel: Int = 0,
    val earnedStars: Int = 0,
    val rewardCoins: Int = 0,
    val reshuffleBanner: Boolean = false
)

class GamePlayViewModel(
    private val levelNumber: Int,
    private val repository: GameRepository,
    private val soundManager: SoundEffectsManager
) : ViewModel() {

    private val config: LevelConfig = LevelCatalog.getLevel(levelNumber)
    private var engine = Match3Engine(config)
    private var calloutIdCounter = 1L
    private var hintTimerJob: Job? = null

    private val _uiState = MutableStateFlow(createFreshState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.recordLevelAttempt(levelNumber)
        }
        restartHintTimer()
    }

    private fun createFreshState(): GameUiState {
        engine = Match3Engine(config)
        val initialBoard = engine.createInitialBoard()
        return GameUiState(
            config = config,
            board = initialBoard,
            score = 0,
            movesLeft = config.moves,
            objectiveProgress = config.objectives.map { ObjectiveProgress(it, 0) },
            phase = GamePhase.PLAYING
        )
    }

    fun restartLevel() {
        hintTimerJob?.cancel()
        _uiState.value = createFreshState()
        viewModelScope.launch {
            repository.recordLevelAttempt(levelNumber)
        }
        restartHintTimer()
    }

    fun toggleHammerMode(hasHammers: Boolean) {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING) return
        if (!state.hammerModeActive && !hasHammers) return
        _uiState.update {
            it.copy(hammerModeActive = !it.hammerModeActive, selectedPos = null)
        }
    }

    fun useShuffleBooster() {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING) return
        viewModelScope.launch {
            val consumed = repository.consumeBooster(BoosterType.SHUFFLE)
            if (!consumed) return@launch
            soundManager.playSpecialBlast()
            val shuffled = engine.shuffleCandies(state.board)
            _uiState.update {
                it.copy(
                    board = shuffled,
                    selectedPos = null,
                    hintPair = null,
                    hammerModeActive = false,
                    callout = FloatingCallout(calloutIdCounter++, "SHUFFLED!", Color(0xFF00BFA5))
                )
            }
            restartHintTimer()
            delay(850)
            _uiState.update { it.copy(callout = null) }
        }
    }

    fun useExtraMovesBooster(buyIfEmptyWithCoins: Boolean = false) {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING && state.phase != GamePhase.OUT_OF_MOVES) return
        viewModelScope.launch {
            var consumed = repository.consumeBooster(BoosterType.EXTRA_MOVES)
            if (!consumed && buyIfEmptyWithCoins) {
                if (repository.purchaseBoosterWithCoins(BoosterType.EXTRA_MOVES, 120)) {
                    consumed = repository.consumeBooster(BoosterType.EXTRA_MOVES)
                }
            }
            if (!consumed) return@launch
            soundManager.playRewardClaim()
            _uiState.update {
                it.copy(
                    movesLeft = it.movesLeft + 5,
                    phase = GamePhase.PLAYING,
                    callout = FloatingCallout(calloutIdCounter++, "+5 MOVES!", Color(0xFFFFC107))
                )
            }
            restartHintTimer()
            delay(900)
            _uiState.update { it.copy(callout = null) }
        }
    }

    fun onCellTapped(pos: GridPos) {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING) return
        val cell = state.board.getOrNull(pos.row)?.getOrNull(pos.col) ?: return

        if (state.hammerModeActive) {
            if (cell.kind == com.example.game.CellKind.HOLE) return
            executeHammerSmash(pos)
            return
        }

        if (!cell.canHoldCandy || cell.candy == null) return

        val currentSelected = state.selectedPos
        when {
            currentSelected == null -> {
                _uiState.update { it.copy(selectedPos = pos, hintPair = null) }
            }
            currentSelected == pos -> {
                _uiState.update { it.copy(selectedPos = null) }
            }
            engine.areAdjacent(currentSelected, pos) -> {
                attemptSwap(currentSelected, pos)
            }
            else -> {
                _uiState.update { it.copy(selectedPos = pos, hintPair = null) }
            }
        }
    }

    fun onSwipe(from: GridPos, dRow: Int, dCol: Int) {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING || state.hammerModeActive) return
        val to = GridPos(from.row + dRow, from.col + dCol)
        if (to.row !in 0 until config.rows || to.col !in 0 until config.cols) return
        val fromCell = state.board[from.row][from.col]
        val toCell = state.board[to.row][to.col]
        if (!fromCell.canHoldCandy || !toCell.canHoldCandy || fromCell.candy == null || toCell.candy == null) return
        attemptSwap(from, to)
    }

    private fun executeHammerSmash(pos: GridPos) {
        hintTimerJob?.cancel()
        viewModelScope.launch {
            val currentBoard = _uiState.value.board
            val result = engine.smashSingleCell(currentBoard, pos) ?: return@launch
            val consumed = repository.consumeBooster(BoosterType.HAMMER)
            if (!consumed) {
                _uiState.update { it.copy(hammerModeActive = false) }
                return@launch
            }

            soundManager.playSpecialBlast()
            _uiState.update {
                it.copy(
                    phase = GamePhase.ANIMATING,
                    hammerModeActive = false,
                    selectedPos = null,
                    hintPair = null,
                    clearingPositions = result.clearedPositions,
                    blastEffects = result.effects,
                    callout = result.comboHeadline?.let { txt ->
                        FloatingCallout(calloutIdCounter++, txt, Color(0xFFFF6D1F))
                    }
                )
            }
            delay(200)
            applyStepTotals(result)
            val afterGravity = engine.applyGravityAndRefill(result.board)
            _uiState.update {
                it.copy(board = afterGravity, clearingPositions = emptySet(), blastEffects = emptyList())
            }
            delay(170)
            runCascadeLoop(afterGravity, startStep = 2)
        }
    }

    private fun attemptSwap(a: GridPos, b: GridPos) {
        hintTimerJob?.cancel()
        val initialBoard = _uiState.value.board
        val specialSwap = engine.isSpecialSwap(initialBoard, a, b)
        val swapped = engine.swapCandies(initialBoard, a, b)

        viewModelScope.launch {
            soundManager.playSwap()
            _uiState.update {
                it.copy(
                    board = swapped,
                    selectedPos = null,
                    hintPair = null,
                    phase = GamePhase.ANIMATING
                )
            }
            delay(150)

            if (specialSwap) {
                _uiState.update { it.copy(movesLeft = (it.movesLeft - 1).coerceAtLeast(0)) }
                val specialResult = engine.resolveSpecialSwap(swapped, a, b)
                soundManager.playSpecialBlast()
                _uiState.update {
                    it.copy(
                        clearingPositions = specialResult.clearedPositions,
                        blastEffects = specialResult.effects,
                        cascadeLevel = 1,
                        callout = specialResult.comboHeadline?.let { txt ->
                            FloatingCallout(calloutIdCounter++, txt, Color(0xFFFFD600))
                        }
                    )
                }
                delay(240)
                applyStepTotals(specialResult)
                val refilled = engine.applyGravityAndRefill(specialResult.board)
                _uiState.update {
                    it.copy(board = refilled, clearingPositions = emptySet(), blastEffects = emptyList())
                }
                delay(180)
                runCascadeLoop(refilled, startStep = 2)
                return@launch
            }

            val firstMatch = engine.resolveMatches(swapped, preferredPivot = b, secondaryPivot = a, cascadeStep = 1)
            if (firstMatch == null) {
                // Invalid swap -> bounce back
                soundManager.playInvalidSwap()
                delay(80)
                _uiState.update {
                    it.copy(board = initialBoard, phase = GamePhase.PLAYING)
                }
                restartHintTimer()
                return@launch
            }

            // Valid normal swap!
            _uiState.update { it.copy(movesLeft = (it.movesLeft - 1).coerceAtLeast(0)) }
            if (firstMatch.specialsDetonated > 0) soundManager.playSpecialBlast() else soundManager.playPop(1)
            _uiState.update {
                it.copy(
                    clearingPositions = firstMatch.clearedPositions,
                    blastEffects = firstMatch.effects,
                    cascadeLevel = 1,
                    callout = firstMatch.comboHeadline?.let { txt ->
                        FloatingCallout(calloutIdCounter++, txt, Color(0xFFFF4081))
                    }
                )
            }
            delay(200)
            applyStepTotals(firstMatch)
            val refilled = engine.applyGravityAndRefill(firstMatch.board)
            _uiState.update {
                it.copy(board = refilled, clearingPositions = emptySet(), blastEffects = emptyList())
            }
            delay(175)
            runCascadeLoop(refilled, startStep = 2)
        }
    }

    private suspend fun runCascadeLoop(startBoard: List<List<BoardCell>>, startStep: Int) {
        var currentBoard = startBoard
        var step = startStep

        while (true) {
            val match = engine.resolveMatches(currentBoard, cascadeStep = step) ?: break
            if (match.specialsDetonated > 0) soundManager.playSpecialBlast() else soundManager.playPop(step)

            val calloutColor = when {
                step >= 4 -> Color(0xFFFFD600)
                step == 3 -> Color(0xFF00E5FF)
                else -> Color(0xFFFF4081)
            }

            _uiState.update {
                it.copy(
                    clearingPositions = match.clearedPositions,
                    blastEffects = match.effects,
                    cascadeLevel = step,
                    callout = match.comboHeadline?.let { txt ->
                        FloatingCallout(calloutIdCounter++, txt, calloutColor)
                    } ?: it.callout
                )
            }
            delay(190)
            applyStepTotals(match)
            currentBoard = engine.applyGravityAndRefill(match.board)
            _uiState.update {
                it.copy(board = currentBoard, clearingPositions = emptySet(), blastEffects = emptyList())
            }
            delay(165)
            step++
        }

        // Check win / out-of-moves / deadlock
        val stateNow = _uiState.value
        val allDone = stateNow.objectiveProgress.all { it.isComplete }

        if (allDone) {
            finalizeVictory()
            return
        }

        if (stateNow.movesLeft <= 0) {
            _uiState.update {
                it.copy(phase = GamePhase.OUT_OF_MOVES, callout = null, cascadeLevel = 0)
            }
            return
        }

        // Check if board has any valid moves left -> auto shuffle!
        if (engine.findHintMove(currentBoard) == null) {
            _uiState.update { it.copy(reshuffleBanner = true) }
            delay(500)
            val reshuffled = engine.shuffleCandies(currentBoard)
            soundManager.playSpecialBlast()
            _uiState.update {
                it.copy(board = reshuffled, reshuffleBanner = false)
            }
        }

        _uiState.update { it.copy(phase = GamePhase.PLAYING, cascadeLevel = 0) }
        restartHintTimer()
        delay(650)
        _uiState.update { it.copy(callout = null) }
    }

    private fun applyStepTotals(step: com.example.game.ResolutionStepResult) {
        _uiState.update { state ->
            val newScore = state.score + step.scoreGained
            val updatedObjectives = state.objectiveProgress.map { item ->
                val delta = when (val obj = item.objective) {
                    is LevelObjective.ScoreTarget -> newScore - item.current
                    is LevelObjective.CollectCandy -> step.collectedByColor[obj.color] ?: 0
                    is LevelObjective.ClearFrosting -> step.frostingCleared
                    is LevelObjective.BreakWafers -> step.wafersBroken
                    is LevelObjective.DetonateSpecials -> step.specialsDetonated
                }
                item.copy(current = (item.current + delta).coerceAtMost(item.objective.target))
            }
            state.copy(
                score = newScore,
                objectiveProgress = updatedObjectives
            )
        }
    }

    private suspend fun finalizeVictory() {
        val stateNow = _uiState.value
        // Sugar Rush Move Bonus for leftover moves!
        val bonusFromMoves = stateNow.movesLeft * 250
        val finalScore = stateNow.score + bonusFromMoves
        val (s1, s2, s3) = config.starThresholds
        val stars = when {
            finalScore >= s3 -> 3
            finalScore >= s2 -> 2
            else -> 1
        }
        val coinsEarned = 35 + (stars * 25) + (if (levelNumber % 10 == 0) 60 else 0)

        soundManager.playVictory()
        repository.recordLevelVictory(
            levelNumber = levelNumber,
            score = finalScore,
            stars = stars,
            bonusCoins = coinsEarned
        )

        _uiState.update {
            it.copy(
                score = finalScore,
                earnedStars = stars,
                rewardCoins = coinsEarned,
                phase = GamePhase.VICTORY,
                callout = FloatingCallout(calloutIdCounter++, "LEVEL COMPLETE!", Color(0xFFFFD600))
            )
        }
    }

    private fun restartHintTimer() {
        hintTimerJob?.cancel()
        hintTimerJob = viewModelScope.launch {
            delay(4_500)
            val state = _uiState.value
            if (state.phase == GamePhase.PLAYING && state.hintPair == null) {
                val hint = engine.findHintMove(state.board)
                if (hint != null) {
                    _uiState.update { it.copy(hintPair = hint) }
                }
            }
        }
    }
}
