package com.example.game

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.random.Random

data class ResolutionStepResult(
    val board: List<List<BoardCell>>,
    val clearedPositions: Set<GridPos>,
    val scoreGained: Int,
    val collectedByColor: Map<CandyColor, Int>,
    val frostingCleared: Int,
    val wafersBroken: Int,
    val specialsDetonated: Int,
    val effects: List<BlastEffect>,
    val comboHeadline: String? = null
)

class Match3Engine(
    private val config: LevelConfig
) {
    private val colors = CandyColor.forCount(config.colorCount)
    private val rng = Random(config.seed xor System.nanoTime())
    private var nextPieceId = 1L
    private var nextEffectId = 1L

    fun nextId(): Long = nextPieceId++

    fun createInitialBoard(): List<List<BoardCell>> {
        val grid = MutableList(config.rows) { r ->
            MutableList(config.cols) { c ->
                val pos = GridPos(r, c)
                when {
                    pos in config.holes -> BoardCell(r, c, CellKind.HOLE)
                    pos in config.waferMap -> BoardCell(
                        r, c, CellKind.WAFER,
                        waferStrength = config.waferMap[pos] ?: 1
                    )
                    else -> BoardCell(
                        r, c, CellKind.NORMAL,
                        frostingLayers = config.frostingMap[pos] ?: 0
                    )
                }
            }
        }

        // Fill candies without creating immediate 3-in-a-row matches
        for (r in 0 until config.rows) {
            for (c in 0 until config.cols) {
                if (!grid[r][c].canHoldCandy) continue
                val forbidden = mutableSetOf<CandyColor>()
                if (c >= 2) {
                    val left1 = grid[r][c - 1].candy?.color
                    val left2 = grid[r][c - 2].candy?.color
                    if (left1 != null && left1 == left2) forbidden.add(left1)
                }
                if (r >= 2) {
                    val up1 = grid[r - 1][c].candy?.color
                    val up2 = grid[r - 2][c].candy?.color
                    if (up1 != null && up1 == up2) forbidden.add(up1)
                }
                val candidates = colors.filter { it !in forbidden }.ifEmpty { colors }
                val chosen = candidates[rng.nextInt(candidates.size)]
                grid[r][c] = grid[r][c].copy(candy = CandyPiece(nextId(), chosen))
            }
        }

        val immutable = grid.map { it.toList() }
        return if (findHintMove(immutable) != null) immutable else shuffleCandies(immutable)
    }

    fun areAdjacent(a: GridPos, b: GridPos): Boolean {
        return (abs(a.row - b.row) + abs(a.col - b.col)) == 1
    }

    fun swapCandies(board: List<List<BoardCell>>, a: GridPos, b: GridPos): List<List<BoardCell>> {
        val mutable = board.map { it.toMutableList() }.toMutableList()
        val candyA = mutable[a.row][a.col].candy
        val candyB = mutable[b.row][b.col].candy
        mutable[a.row][a.col] = mutable[a.row][a.col].copy(candy = candyB)
        mutable[b.row][b.col] = mutable[b.row][b.col].copy(candy = candyA)
        return mutable.map { it.toList() }
    }

    fun isSpecialSwap(board: List<List<BoardCell>>, a: GridPos, b: GridPos): Boolean {
        val c1 = board[a.row][a.col].candy ?: return false
        val c2 = board[b.row][b.col].candy ?: return false
        if (c1.special == SpecialType.COLOR_BOMB || c2.special == SpecialType.COLOR_BOMB) return true
        return c1.special != SpecialType.NONE && c2.special != SpecialType.NONE
    }

    fun resolveSpecialSwap(
        board: List<List<BoardCell>>,
        a: GridPos,
        b: GridPos
    ): ResolutionStepResult {
        val mutable = board.map { it.toMutableList() }.toMutableList()
        val pieceA = mutable[a.row][a.col].candy!!
        val pieceB = mutable[b.row][b.col].candy!!

        val toClear = mutableSetOf<GridPos>(a, b)
        val effects = mutableListOf<BlastEffect>()
        val convertToSpecial = mutableMapOf<GridPos, SpecialType>()
        var headline = "MEGA COMBO!"
        var bonusScore = 450

        val s1 = pieceA.special
        val s2 = pieceB.special

        when {
            // Color Bomb + Color Bomb = Supernova Board Wipe!
            s1 == SpecialType.COLOR_BOMB && s2 == SpecialType.COLOR_BOMB -> {
                headline = "SUGAR SUPERNOVA!"
                bonusScore = 2500
                for (r in 0 until config.rows) {
                    for (c in 0 until config.cols) {
                        if (mutable[r][c].kind != CellKind.HOLE) {
                            toClear.add(GridPos(r, c))
                        }
                    }
                }
                effects.add(BlastEffect(nextEffectId++, b.row, b.col, Color(0xFFFFD600), BlastKind.BOMB_RING))
                effects.add(BlastEffect(nextEffectId++, a.row, a.col, Color(0xFFFF4081), BlastKind.RAINBOW_ZAP))
            }

            // Color Bomb + Striped or Wrapped = Transform all matching color candies & detonate!
            (s1 == SpecialType.COLOR_BOMB && s2 != SpecialType.NONE) ||
                (s2 == SpecialType.COLOR_BOMB && s1 != SpecialType.NONE) -> {
                val targetPiece = if (s1 == SpecialType.COLOR_BOMB) pieceB else pieceA
                val targetColor = targetPiece.color
                val targetSpecial = targetPiece.special
                headline = if (targetSpecial == SpecialType.WRAPPED) "RAINBOW BOMBS!" else "RAINBOW LASERS!"
                bonusScore = 1500

                for (r in 0 until config.rows) {
                    for (c in 0 until config.cols) {
                        val candy = mutable[r][c].candy
                        if (candy != null && candy.color == targetColor) {
                            val pos = GridPos(r, c)
                            toClear.add(pos)
                            val assigned = when (targetSpecial) {
                                SpecialType.WRAPPED -> SpecialType.WRAPPED
                                else -> if (rng.nextBoolean()) SpecialType.STRIPED_H else SpecialType.STRIPED_V
                            }
                            convertToSpecial[pos] = assigned
                            effects.add(BlastEffect(nextEffectId++, r, c, targetColor.mainColor, BlastKind.RAINBOW_ZAP))
                        }
                    }
                }
            }

            // Color Bomb + Normal Candy = Blast all candies of that color
            s1 == SpecialType.COLOR_BOMB || s2 == SpecialType.COLOR_BOMB -> {
                val targetColor = if (s1 == SpecialType.COLOR_BOMB) pieceB.color else pieceA.color
                headline = "COLOR BLAST!"
                bonusScore = 900
                for (r in 0 until config.rows) {
                    for (c in 0 until config.cols) {
                        if (mutable[r][c].candy?.color == targetColor) {
                            toClear.add(GridPos(r, c))
                            effects.add(BlastEffect(nextEffectId++, r, c, targetColor.mainColor, BlastKind.RAINBOW_ZAP))
                        }
                    }
                }
            }

            // Wrapped + Wrapped = Giant 5x5 Explosion!
            s1 == SpecialType.WRAPPED && s2 == SpecialType.WRAPPED -> {
                headline = "MEGA 5x5 BLAST!"
                bonusScore = 1200
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val nr = b.row + dr
                        val nc = b.col + dc
                        if (nr in 0 until config.rows && nc in 0 until config.cols && mutable[nr][nc].kind != CellKind.HOLE) {
                            toClear.add(GridPos(nr, nc))
                        }
                    }
                }
                effects.add(BlastEffect(nextEffectId++, b.row, b.col, pieceB.color.mainColor, BlastKind.BOMB_RING))
            }

            // Striped + Wrapped = Giant 3-row & 3-col Cross Blast!
            (s1 == SpecialType.WRAPPED && (s2 == SpecialType.STRIPED_H || s2 == SpecialType.STRIPED_V)) ||
                (s2 == SpecialType.WRAPPED && (s1 == SpecialType.STRIPED_H || s1 == SpecialType.STRIPED_V)) -> {
                headline = "GIANT CROSS BLAST!"
                bonusScore = 1100
                for (d in -1..1) {
                    val rr = b.row + d
                    if (rr in 0 until config.rows) {
                        for (c in 0 until config.cols) {
                            if (mutable[rr][c].kind != CellKind.HOLE) toClear.add(GridPos(rr, c))
                        }
                        effects.add(BlastEffect(nextEffectId++, rr, b.col, pieceA.color.mainColor, BlastKind.ROW_BEAM))
                    }
                    val cc = b.col + d
                    if (cc in 0 until config.cols) {
                        for (r in 0 until config.rows) {
                            if (mutable[r][cc].kind != CellKind.HOLE) toClear.add(GridPos(r, cc))
                        }
                        effects.add(BlastEffect(nextEffectId++, b.row, cc, pieceB.color.mainColor, BlastKind.COL_BEAM))
                    }
                }
            }

            // Striped + Striped = Cross Row + Col Blast!
            else -> {
                headline = "CROSS LASER!"
                bonusScore = 750
                for (c in 0 until config.cols) {
                    if (mutable[b.row][c].kind != CellKind.HOLE) toClear.add(GridPos(b.row, c))
                }
                for (r in 0 until config.rows) {
                    if (mutable[r][b.col].kind != CellKind.HOLE) toClear.add(GridPos(r, b.col))
                }
                effects.add(BlastEffect(nextEffectId++, b.row, b.col, pieceA.color.mainColor, BlastKind.ROW_BEAM))
                effects.add(BlastEffect(nextEffectId++, b.row, b.col, pieceB.color.mainColor, BlastKind.COL_BEAM))
            }
        }

        // Apply temporary special conversions before chain expansion
        convertToSpecial.forEach { (pos, special) ->
            val current = mutable[pos.row][pos.col].candy
            if (current != null) {
                mutable[pos.row][pos.col] = mutable[pos.row][pos.col].copy(
                    candy = current.copy(special = special)
                )
            }
        }

        return applyClearsAndChains(
            mutable = mutable,
            initialClears = toClear,
            spawns = emptyMap(),
            cascadeStep = 1,
            baseBonus = bonusScore,
            initialEffects = effects,
            overrideHeadline = headline,
            explicitSpecialTriggers = 2
        )
    }

    fun resolveMatches(
        board: List<List<BoardCell>>,
        preferredPivot: GridPos? = null,
        secondaryPivot: GridPos? = null,
        cascadeStep: Int = 1
    ): ResolutionStepResult? {
        val horizRuns = mutableListOf<List<GridPos>>()
        val vertRuns = mutableListOf<List<GridPos>>()

        // Horizontal runs
        for (r in 0 until config.rows) {
            var c = 0
            while (c < config.cols) {
                val candy = board[r][c].candy
                if (candy == null || candy.special == SpecialType.COLOR_BOMB) {
                    c++
                    continue
                }
                var end = c + 1
                while (end < config.cols) {
                    val next = board[r][end].candy
                    if (next != null && next.special != SpecialType.COLOR_BOMB && next.color == candy.color) {
                        end++
                    } else {
                        break
                    }
                }
                if (end - c >= 3) {
                    horizRuns.add((c until end).map { GridPos(r, it) })
                }
                c = end
            }
        }

        // Vertical runs
        for (c in 0 until config.cols) {
            var r = 0
            while (r < config.rows) {
                val candy = board[r][c].candy
                if (candy == null || candy.special == SpecialType.COLOR_BOMB) {
                    r++
                    continue
                }
                var end = r + 1
                while (end < config.rows) {
                    val next = board[end][c].candy
                    if (next != null && next.special != SpecialType.COLOR_BOMB && next.color == candy.color) {
                        end++
                    } else {
                        break
                    }
                }
                if (end - r >= 3) {
                    vertRuns.add((r until end).map { GridPos(it, c) })
                }
                r = end
            }
        }

        if (horizRuns.isEmpty() && vertRuns.isEmpty()) return null

        // Group overlapping runs of the same color to detect L/T shapes vs straight 4/5+
        val allRuns = (horizRuns.map { it to true } + vertRuns.map { it to false })
        val visited = BooleanArray(allRuns.size)
        val allMatchedCells = mutableSetOf<GridPos>()
        val spawns = mutableMapOf<GridPos, CandyPiece>()

        for (i in allRuns.indices) {
            if (visited[i]) continue
            val clusterRuns = mutableListOf<Pair<List<GridPos>, Boolean>>()
            val queue = ArrayDeque<Int>()
            queue.add(i)
            visited[i] = true

            while (queue.isNotEmpty()) {
                val idx = queue.removeFirst()
                val current = allRuns[idx]
                clusterRuns.add(current)
                val currentSet = current.first.toSet()
                val currentColor = board[current.first.first().row][current.first.first().col].candy?.color
                for (j in allRuns.indices) {
                    if (!visited[j]) {
                        val otherColor = board[allRuns[j].first.first().row][allRuns[j].first.first().col].candy?.color
                        if (otherColor == currentColor && allRuns[j].first.any { it in currentSet }) {
                            visited[j] = true
                            queue.add(j)
                        }
                    }
                }
            }

            val clusterPositions = clusterRuns.flatMap { it.first }.toSet()
            allMatchedCells.addAll(clusterPositions)

            val color = board[clusterPositions.first().row][clusterPositions.first().col].candy!!.color
            val maxHoriz = clusterRuns.filter { it.second }.maxOfOrNull { it.first.size } ?: 0
            val maxVert = clusterRuns.filter { !it.second }.maxOfOrNull { it.first.size } ?: 0
            val hasBothDirections = maxHoriz >= 3 && maxVert >= 3

            val spawnType = when {
                maxHoriz >= 5 || maxVert >= 5 -> SpecialType.COLOR_BOMB
                hasBothDirections -> SpecialType.WRAPPED
                maxHoriz == 4 -> SpecialType.STRIPED_V // horizontal match creates vertical stripe
                maxVert == 4 -> SpecialType.STRIPED_H  // vertical match creates horizontal stripe
                else -> SpecialType.NONE
            }

            if (spawnType != SpecialType.NONE) {
                val pivot = when {
                    preferredPivot != null && preferredPivot in clusterPositions -> preferredPivot
                    secondaryPivot != null && secondaryPivot in clusterPositions -> secondaryPivot
                    hasBothDirections -> {
                        val hSet = clusterRuns.filter { it.second }.flatMap { it.first }.toSet()
                        clusterRuns.filter { !it.second }.flatMap { it.first }.firstOrNull { it in hSet }
                            ?: clusterPositions.first()
                    }
                    else -> clusterRuns.maxBy { it.first.size }.first[clusterRuns.maxBy { it.first.size }.first.size / 2]
                }
                spawns[pivot] = CandyPiece(nextId(), color, spawnType)
            }
        }

        val mutable = board.map { it.toMutableList() }.toMutableList()
        return applyClearsAndChains(
            mutable = mutable,
            initialClears = allMatchedCells,
            spawns = spawns,
            cascadeStep = cascadeStep,
            baseBonus = 0,
            initialEffects = emptyList(),
            overrideHeadline = null,
            explicitSpecialTriggers = 0
        )
    }

    fun smashSingleCell(board: List<List<BoardCell>>, target: GridPos): ResolutionStepResult? {
        val cell = board[target.row][target.col]
        if (cell.kind == CellKind.HOLE) return null
        if (cell.kind == CellKind.NORMAL && cell.candy == null && cell.frostingLayers == 0) return null

        val mutable = board.map { it.toMutableList() }.toMutableList()
        val effects = mutableListOf(
            BlastEffect(
                nextEffectId++,
                target.row,
                target.col,
                cell.candy?.color?.mainColor ?: Color(0xFFFFB300),
                BlastKind.BOMB_RING
            )
        )
        return applyClearsAndChains(
            mutable = mutable,
            initialClears = setOf(target),
            spawns = emptyMap(),
            cascadeStep = 1,
            baseBonus = 150,
            initialEffects = effects,
            overrideHeadline = "SMASH!",
            explicitSpecialTriggers = 0
        )
    }

    private fun applyClearsAndChains(
        mutable: MutableList<MutableList<BoardCell>>,
        initialClears: Set<GridPos>,
        spawns: Map<GridPos, CandyPiece>,
        cascadeStep: Int,
        baseBonus: Int,
        initialEffects: List<BlastEffect>,
        overrideHeadline: String?,
        explicitSpecialTriggers: Int
    ): ResolutionStepResult {
        val effects = initialEffects.toMutableList()
        val finalClears = initialClears.toMutableSet()
        val triggeredSpecials = mutableSetOf<GridPos>()
        val queue = ArrayDeque<GridPos>()
        queue.addAll(initialClears)

        var specialsDetonated = explicitSpecialTriggers

        // Chain-react any special candies caught inside the blast!
        while (queue.isNotEmpty()) {
            val pos = queue.removeFirst()
            if (pos in triggeredSpecials) continue
            val cell = mutable[pos.row][pos.col]
            val candy = cell.candy ?: continue
            if (candy.special == SpecialType.NONE) continue
            if (pos in spawns) continue

            triggeredSpecials.add(pos)
            specialsDetonated++

            when (candy.special) {
                SpecialType.STRIPED_H -> {
                    effects.add(BlastEffect(nextEffectId++, pos.row, pos.col, candy.color.mainColor, BlastKind.ROW_BEAM))
                    for (c in 0 until config.cols) {
                        val p = GridPos(pos.row, c)
                        if (mutable[p.row][p.col].kind != CellKind.HOLE && finalClears.add(p)) {
                            queue.add(p)
                        }
                    }
                }
                SpecialType.STRIPED_V -> {
                    effects.add(BlastEffect(nextEffectId++, pos.row, pos.col, candy.color.mainColor, BlastKind.COL_BEAM))
                    for (r in 0 until config.rows) {
                        val p = GridPos(r, pos.col)
                        if (mutable[p.row][p.col].kind != CellKind.HOLE && finalClears.add(p)) {
                            queue.add(p)
                        }
                    }
                }
                SpecialType.WRAPPED -> {
                    effects.add(BlastEffect(nextEffectId++, pos.row, pos.col, candy.color.mainColor, BlastKind.BOMB_RING))
                    for (dr in -1..1) {
                        for (dc in -1..1) {
                            val nr = pos.row + dr
                            val nc = pos.col + dc
                            if (nr in 0 until config.rows && nc in 0 until config.cols) {
                                val p = GridPos(nr, nc)
                                if (mutable[nr][nc].kind != CellKind.HOLE && finalClears.add(p)) {
                                    queue.add(p)
                                }
                            }
                        }
                    }
                }
                SpecialType.COLOR_BOMB -> {
                    val randomColor = colors[rng.nextInt(colors.size)]
                    effects.add(BlastEffect(nextEffectId++, pos.row, pos.col, randomColor.mainColor, BlastKind.RAINBOW_ZAP))
                    for (r in 0 until config.rows) {
                        for (c in 0 until config.cols) {
                            if (mutable[r][c].candy?.color == randomColor) {
                                val p = GridPos(r, c)
                                if (finalClears.add(p)) queue.add(p)
                            }
                        }
                    }
                }
                SpecialType.NONE -> Unit
            }
        }

        val collected = mutableMapOf<CandyColor, Int>()
        var frostingCleared = 0
        var wafersBroken = 0
        val damagedWafers = mutableSetOf<GridPos>()

        // Clear matched/blasted cells & decrement frosting / direct wafers
        for (pos in finalClears) {
            val cell = mutable[pos.row][pos.col]
            when (cell.kind) {
                CellKind.HOLE -> Unit
                CellKind.WAFER -> {
                    if (damagedWafers.add(pos)) {
                        val nextStrength = cell.waferStrength - 1
                        if (nextStrength <= 0) {
                            wafersBroken++
                            mutable[pos.row][pos.col] = cell.copy(kind = CellKind.NORMAL, waferStrength = 0, candy = null)
                            effects.add(BlastEffect(nextEffectId++, pos.row, pos.col, Color(0xFFD7A86E), BlastKind.POP))
                        } else {
                            mutable[pos.row][pos.col] = cell.copy(waferStrength = nextStrength)
                        }
                    }
                }
                CellKind.NORMAL -> {
                    val candy = cell.candy
                    if (candy != null) {
                        collected[candy.color] = (collected[candy.color] ?: 0) + 1
                        effects.add(BlastEffect(nextEffectId++, pos.row, pos.col, candy.color.mainColor, BlastKind.POP))
                    }
                    val newFrost = if (cell.frostingLayers > 0) {
                        frostingCleared++
                        cell.frostingLayers - 1
                    } else 0
                    val spawned = spawns[pos]
                    mutable[pos.row][pos.col] = cell.copy(
                        frostingLayers = newFrost,
                        candy = spawned
                    )
                }
            }
        }

        // Splash damage to Wafer blockers adjacent to normal matched cells
        val dirs = listOf(GridPos(-1, 0), GridPos(1, 0), GridPos(0, -1), GridPos(0, 1))
        for (pos in initialClears) {
            for (d in dirs) {
                val nr = pos.row + d.row
                val nc = pos.col + d.col
                if (nr in 0 until config.rows && nc in 0 until config.cols) {
                    val neighborPos = GridPos(nr, nc)
                    val neighbor = mutable[nr][nc]
                    if (neighbor.kind == CellKind.WAFER && damagedWafers.add(neighborPos)) {
                        val nextStrength = neighbor.waferStrength - 1
                        if (nextStrength <= 0) {
                            wafersBroken++
                            mutable[nr][nc] = neighbor.copy(kind = CellKind.NORMAL, waferStrength = 0, candy = null)
                            effects.add(BlastEffect(nextEffectId++, nr, nc, Color(0xFFD7A86E), BlastKind.POP))
                        } else {
                            mutable[nr][nc] = neighbor.copy(waferStrength = nextStrength)
                        }
                    }
                }
            }
        }

        val cascadeMultiplier = 1.0 + (cascadeStep - 1) * 0.45
        val rawPoints = (finalClears.size * 60) + (frostingCleared * 110) + (wafersBroken * 150) + (specialsDetonated * 220) + baseBonus
        val totalScore = (rawPoints * cascadeMultiplier).toInt()

        val headline = overrideHeadline ?: when {
            cascadeStep >= 5 || finalClears.size >= 14 -> "SUGAR CRUSH!!"
            cascadeStep == 4 || specialsDetonated >= 2 -> "DIVINE!"
            cascadeStep == 3 || finalClears.size >= 7 -> "DELICIOUS!"
            cascadeStep == 2 || spawns.isNotEmpty() -> "TASTY!"
            finalClears.size >= 4 -> "SWEET!"
            else -> null
        }

        return ResolutionStepResult(
            board = mutable.map { it.toList() },
            clearedPositions = finalClears,
            scoreGained = totalScore,
            collectedByColor = collected,
            frostingCleared = frostingCleared,
            wafersBroken = wafersBroken,
            specialsDetonated = specialsDetonated,
            effects = effects.take(36),
            comboHeadline = headline
        )
    }

    fun applyGravityAndRefill(board: List<List<BoardCell>>): List<List<BoardCell>> {
        val mutable = board.map { it.toMutableList() }.toMutableList()

        for (c in 0 until config.cols) {
            // Pull existing candies down within each column across playable cells
            val playableRows = (0 until config.rows).filter { mutable[it][c].canHoldCandy }
            val existingCandies = playableRows.mapNotNull { mutable[it][c].candy }
            val missingCount = playableRows.size - existingCandies.size
            val newCandies = List(missingCount) {
                CandyPiece(nextId(), colors[rng.nextInt(colors.size)], SpecialType.NONE)
            }
            val finalColumn = newCandies + existingCandies
            playableRows.forEachIndexed { idx, row ->
                mutable[row][c] = mutable[row][c].copy(candy = finalColumn[idx])
            }
        }

        return mutable.map { it.toList() }
    }

    fun findHintMove(board: List<List<BoardCell>>): Pair<GridPos, GridPos>? {
        var fallbackMove: Pair<GridPos, GridPos>? = null
        for (r in 0 until config.rows) {
            for (c in 0 until config.cols) {
                val pos = GridPos(r, c)
                val cell = board[r][c]
                if (!cell.canHoldCandy || cell.candy == null) continue

                val neighbors = listOfNotNull(
                    if (c + 1 < config.cols) GridPos(r, c + 1) else null,
                    if (r + 1 < config.rows) GridPos(r + 1, c) else null
                )
                for (nb in neighbors) {
                    val nbCell = board[nb.row][nb.col]
                    if (!nbCell.canHoldCandy || nbCell.candy == null) continue

                    if (isSpecialSwap(board, pos, nb)) {
                        return pos to nb
                    }
                    val swapped = swapCandies(board, pos, nb)
                    if (hasAnyMatch(swapped)) {
                        if (fallbackMove == null) fallbackMove = pos to nb
                    }
                }
            }
        }
        return fallbackMove
    }

    fun hasAnyMatch(board: List<List<BoardCell>>): Boolean {
        for (r in 0 until config.rows) {
            for (c in 0 until config.cols) {
                val candy = board[r][c].candy ?: continue
                if (candy.special == SpecialType.COLOR_BOMB) continue
                if (c + 2 < config.cols) {
                    val c1 = board[r][c + 1].candy
                    val c2 = board[r][c + 2].candy
                    if (c1 != null && c2 != null &&
                        c1.special != SpecialType.COLOR_BOMB && c2.special != SpecialType.COLOR_BOMB &&
                        c1.color == candy.color && c2.color == candy.color
                    ) return true
                }
                if (r + 2 < config.rows) {
                    val r1 = board[r + 1][c].candy
                    val r2 = board[r + 2][c].candy
                    if (r1 != null && r2 != null &&
                        r1.special != SpecialType.COLOR_BOMB && r2.special != SpecialType.COLOR_BOMB &&
                        r1.color == candy.color && r2.color == candy.color
                    ) return true
                }
            }
        }
        return false
    }

    fun shuffleCandies(board: List<List<BoardCell>>): List<List<BoardCell>> {
        val playablePositions = mutableListOf<GridPos>()
        val existingPieces = mutableListOf<CandyPiece>()
        for (r in 0 until config.rows) {
            for (c in 0 until config.cols) {
                val cell = board[r][c]
                if (cell.canHoldCandy && cell.candy != null) {
                    playablePositions.add(GridPos(r, c))
                    existingPieces.add(cell.candy)
                }
            }
        }
        if (playablePositions.size < 3) return board

        repeat(24) {
            val shuffled = existingPieces.shuffled(rng)
            val candidate = board.map { it.toMutableList() }.toMutableList()
            playablePositions.forEachIndexed { idx, pos ->
                candidate[pos.row][pos.col] = candidate[pos.row][pos.col].copy(candy = shuffled[idx])
            }
            val immutable = candidate.map { it.toList() }
            if (!hasAnyMatch(immutable) && findHintMove(immutable) != null) {
                return immutable
            }
        }

        // Guaranteed fallback: create a fresh valid pattern preserving specials
        val fallback = board.map { it.toMutableList() }.toMutableList()
        playablePositions.forEach { pos ->
            val old = fallback[pos.row][pos.col].candy!!
            val forbidden = mutableSetOf<CandyColor>()
            if (pos.col >= 2) {
                val l1 = fallback[pos.row][pos.col - 1].candy?.color
                val l2 = fallback[pos.row][pos.col - 2].candy?.color
                if (l1 != null && l1 == l2) forbidden.add(l1)
            }
            if (pos.row >= 2) {
                val u1 = fallback[pos.row - 1][pos.col].candy?.color
                val u2 = fallback[pos.row - 2][pos.col].candy?.color
                if (u1 != null && u1 == u2) forbidden.add(u1)
            }
            val pool = colors.filter { it !in forbidden }.ifEmpty { colors }
            fallback[pos.row][pos.col] = fallback[pos.row][pos.col].copy(
                candy = old.copy(color = pool[rng.nextInt(pool.size)])
            )
        }
        return fallback.map { it.toList() }
    }
}
