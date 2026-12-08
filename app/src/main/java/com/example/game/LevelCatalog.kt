package com.example.game

import androidx.compose.ui.graphics.Color
import kotlin.random.Random

object LevelCatalog {

    const val TOTAL_LEVELS = 300

    val worlds: List<WorldInfo> = listOf(
        WorldInfo(1, "Strawberry Meadow", "Sweet Beginnings", 1, 30, Color(0xFFE91E63), Color(0xFFFF80AB)),
        WorldInfo(2, "Lemonade Lagoon", "Frosting Splash", 31, 60, Color(0xFFFFB300), Color(0xFFFFE082)),
        WorldInfo(3, "Mint Glacier", "Double Ice Chill", 61, 90, Color(0xFF00BFA5), Color(0xFF80CBC4)),
        WorldInfo(4, "Caramel Canyon", "Wafer Crunch", 91, 120, Color(0xFFD84315), Color(0xFFFFAB91)),
        WorldInfo(5, "Blueberry Bay", "Combo Currents", 121, 150, Color(0xFF1E88E5), Color(0xFF90CAF9)),
        WorldInfo(6, "Tangerine Grove", "Citrus Cascades", 151, 180, Color(0xFFFF6D00), Color(0xFFFFCC80)),
        WorldInfo(7, "Grapevine Castle", "Royal Chambers", 181, 210, Color(0xFF7B1FA2), Color(0xFFCE93D8)),
        WorldInfo(8, "Cotton Candy Clouds", "Sky High Blasts", 211, 240, Color(0xFFEC407A), Color(0xFFF48FB1)),
        WorldInfo(9, "Honeycomb Heights", "Master Puzzles", 241, 270, Color(0xFFF9A825), Color(0xFFFFF59D)),
        WorldInfo(10, "Royal Sugar Spire", "The 300th Summit", 271, 300, Color(0xFF5E17EB), Color(0xFFB388FF))
    )

    private val levelAdjectives = listOf(
        "Sugar", "Berry", "Fizz", "Glaze", "Swirl", "Sparkle", "Honey", "Frost",
        "Pop", "Crunch", "Gummy", "Jelly", "Caramel", "Velvet", "Rainbow", "Starlight",
        "Twirl", "Sorbet", "Taffy", "Lollipop", "Sprinkle", "Bonbon", "Truffle", "Nectar",
        "Zest", "Whipped", "Crystal", "Blossom", "Golden", "Royal"
    )

    private val levelNouns = listOf(
        "Garden", "Trail", "Bridge", "Fountain", "Cascade", "Plaza", "Vault", "Peak",
        "Hollow", "Terrace", "Spire", "Meadow", "Cove", "Arch", "Labyrinth", "Summit"
    )

    val allLevels: List<LevelConfig> by lazy {
        (1..TOTAL_LEVELS).map { generateLevel(it) }
    }

    fun getLevel(levelNumber: Int): LevelConfig {
        val clamped = levelNumber.coerceIn(1, TOTAL_LEVELS)
        return allLevels[clamped - 1]
    }

    fun getWorldForLevel(levelNumber: Int): WorldInfo {
        val worldIndex = ((levelNumber.coerceIn(1, TOTAL_LEVELS) - 1) / 30).coerceIn(0, worlds.lastIndex)
        return worlds[worldIndex]
    }

    fun getLevelsForWorld(worldNumber: Int): List<LevelConfig> {
        val start = ((worldNumber.coerceIn(1, 10) - 1) * 30) + 1
        val end = (start + 29).coerceAtMost(TOTAL_LEVELS)
        return (start..end).map { getLevel(it) }
    }

    private fun generateLevel(level: Int): LevelConfig {
        val worldNum = ((level - 1) / 30) + 1
        val localIndex = (level - 1) % 30
        val seed = (level.toLong() * 2654435761L) xor 0x5A17C4D3L
        val rng = Random(seed)

        // Special Grand Finale for Level 300
        if (level == TOTAL_LEVELS) {
            return createGrandFinaleLevel(seed)
        }

        // Smoothly escalate candy color variety (4 -> 5 -> 6 colors)
        val colorCount = when {
            level <= 4 -> 4
            level <= 25 -> 5
            level <= 45 -> if (level % 3 == 0) 6 else 5
            else -> if (level % 7 == 0) 5 else 6 // occasional 5-color mega-combo levels
        }

        // Choose unique board shape pattern per level
        val shapeId = when {
            level <= 5 -> 0 // full 8x8 for friendly onboarding
            level <= 15 -> listOf(0, 1, 2)[level % 3]
            else -> (level * 5 + worldNum * 3) % 12
        }
        val holes = buildBoardHoles(shapeId)

        val playableCells = mutableListOf<GridPos>()
        for (r in 0 until 8) {
            for (c in 0 until 8) {
                val pos = GridPos(r, c)
                if (pos !in holes) playableCells.add(pos)
            }
        }

        // Frosting & Wafer layouts escalate across worlds
        val frostingMap = mutableMapOf<GridPos, Int>()
        val waferMap = mutableMapOf<GridPos, Int>()

        val hasFrosting = when {
            level <= 6 -> false
            worldNum == 1 -> level % 3 == 0
            worldNum in 2..3 -> level % 2 == 0 || localIndex >= 18
            else -> (level % 5) in listOf(0, 1, 3)
        }

        val hasWafers = when {
            level < 18 -> false
            worldNum <= 3 -> level % 5 == 0
            worldNum == 4 -> level % 2 == 0 || localIndex >= 15
            else -> (level % 4) in listOf(1, 2)
        }

        if (hasWafers) {
            val waferCount = (4 + (worldNum / 2) + (localIndex % 4)).coerceAtMost(12)
            val waferCandidates = playableCells.filter { it.row in 1..6 && it.col in 1..6 }.shuffled(rng)
            val doubleStrengthChance = ((worldNum - 3) * 0.14).coerceIn(0.0, 0.75)
            waferCandidates.take(waferCount).forEach { pos ->
                waferMap[pos] = if (rng.nextDouble() < doubleStrengthChance) 2 else 1
            }
        }

        if (hasFrosting) {
            val frostCandidates = playableCells.filter { it !in waferMap }.shuffled(rng)
            val frostCount = (6 + worldNum * 2 + (localIndex % 6)).coerceAtMost((frostCandidates.size * 0.45).toInt().coerceAtLeast(6))
            val doubleLayerChance = ((worldNum - 2) * 0.15).coerceIn(0.0, 0.70)
            frostCandidates.take(frostCount).forEach { pos ->
                frostingMap[pos] = if (rng.nextDouble() < doubleLayerChance) 2 else 1
            }
        }

        // Compute moves (generous early, tighter tactical puzzles later, always fair)
        val baseMoves = when {
            level <= 5 -> 24
            level <= 30 -> 22 + (localIndex % 5)
            level <= 120 -> 20 + (localIndex % 6)
            level <= 220 -> 19 + (localIndex % 6)
            else -> 18 + (localIndex % 7)
        }
        val extraMovesForObstacles = (waferMap.size / 4) + (frostingMap.values.sum() / 12)
        val moves = (baseMoves + extraMovesForObstacles).coerceIn(16, 32)

        // Objectives tailored to each level's board and archetype
        val objectives = mutableListOf<LevelObjective>()
        val availableColors = CandyColor.forCount(colorCount)
        val archetype = (level + worldNum * 2) % 6

        if (frostingMap.isNotEmpty() && (archetype in listOf(1, 3, 5) || worldNum in listOf(2, 3))) {
            objectives.add(LevelObjective.ClearFrosting(frostingMap.values.sum()))
        }

        if (waferMap.isNotEmpty() && (archetype in listOf(2, 4, 5) || worldNum == 4)) {
            objectives.add(LevelObjective.BreakWafers(waferMap.size))
        }

        if (objectives.isEmpty() || archetype in listOf(0, 2, 3)) {
            val colorGoalsCount = when {
                level <= 3 -> 1
                objectives.isNotEmpty() -> 1
                worldNum >= 6 && level % 2 == 0 -> 3
                else -> 2
            }
            val chosenColors = availableColors.shuffled(rng).take(colorGoalsCount)
            chosenColors.forEachIndexed { idx, candyColor ->
                val baseQty = 12 + (worldNum * 2) + ((localIndex + idx * 3) % 7)
                val qty = (baseQty * if (colorGoalsCount == 1) 1.25 else 0.9).toInt().coerceIn(10, 42)
                objectives.add(LevelObjective.CollectCandy(candyColor, qty))
            }
        }

        if (level >= 10 && (archetype == 4 || worldNum == 5 || worldNum == 8) && objectives.size < 3) {
            val specialTarget = (2 + (worldNum / 2) + (localIndex % 3)).coerceIn(2, 8)
            objectives.add(LevelObjective.DetonateSpecials(specialTarget))
        }

        // Always add a ScoreTarget on pure score levels or milestone levels (every 10th)
        val baseScoreTarget = (1_400 + level * 95 + (localIndex * 60)).coerceAtMost(36_000)
        if (objectives.isEmpty() || level == 1 || level % 10 == 0) {
            if (objectives.size < 3) {
                objectives.add(LevelObjective.ScoreTarget(baseScoreTarget))
            }
        }

        val star1 = (baseScoreTarget * 0.85).toInt()
        val star2 = (baseScoreTarget * 1.45).toInt()
        val star3 = (baseScoreTarget * 2.15).toInt()

        val title = when {
            level == 1 -> "First Sugar Pop"
            level % 30 == 0 -> "${worlds[worldNum - 1].name} Boss"
            else -> "${levelAdjectives[(level * 7 + worldNum) % levelAdjectives.size]} ${levelNouns[(level * 3 + localIndex) % levelNouns.size]}"
        }

        return LevelConfig(
            levelNumber = level,
            worldNumber = worldNum,
            title = title,
            rows = 8,
            cols = 8,
            moves = moves,
            colorCount = colorCount,
            starThresholds = Triple(star1, star2, star3),
            objectives = objectives.take(3),
            holes = holes,
            frostingMap = frostingMap,
            waferMap = waferMap,
            seed = seed
        )
    }

    private fun createGrandFinaleLevel(seed: Long): LevelConfig {
        val holes = setOf(
            GridPos(0, 0), GridPos(0, 7), GridPos(7, 0), GridPos(7, 7)
        )
        val wafers = mapOf(
            GridPos(3, 3) to 2, GridPos(3, 4) to 2,
            GridPos(4, 3) to 2, GridPos(4, 4) to 2,
            GridPos(2, 2) to 1, GridPos(2, 5) to 1,
            GridPos(5, 2) to 1, GridPos(5, 5) to 1
        )
        val frosting = mutableMapOf<GridPos, Int>()
        for (r in 1..6) {
            for (c in 1..6) {
                val p = GridPos(r, c)
                if (p !in wafers && (r == 1 || r == 6 || c == 1 || c == 6)) {
                    frosting[p] = 2
                }
            }
        }
        return LevelConfig(
            levelNumber = 300,
            worldNumber = 10,
            title = "Grand Sugar Finale",
            rows = 8,
            cols = 8,
            moves = 30,
            colorCount = 6,
            starThresholds = Triple(22_000, 36_000, 52_000),
            objectives = listOf(
                LevelObjective.ClearFrosting(frosting.values.sum()),
                LevelObjective.BreakWafers(wafers.size),
                LevelObjective.DetonateSpecials(8)
            ),
            holes = holes,
            frostingMap = frosting,
            waferMap = wafers,
            seed = seed
        )
    }

    private fun buildBoardHoles(shapeId: Int): Set<GridPos> {
        return when (shapeId) {
            0 -> emptySet() // Full 8x8
            1 -> setOf( // Rounded Corners
                GridPos(0, 0), GridPos(0, 7), GridPos(7, 0), GridPos(7, 7)
            )
            2 -> setOf( // Octagon Chamfer
                GridPos(0, 0), GridPos(0, 1), GridPos(1, 0),
                GridPos(0, 6), GridPos(0, 7), GridPos(1, 7),
                GridPos(6, 0), GridPos(7, 0), GridPos(7, 1),
                GridPos(6, 7), GridPos(7, 6), GridPos(7, 7)
            )
            3 -> setOf( // Center Jewel Cutout
                GridPos(3, 3), GridPos(3, 4), GridPos(4, 3), GridPos(4, 4)
            )
            4 -> setOf( // Hourglass Waist
                GridPos(3, 0), GridPos(4, 0), GridPos(3, 7), GridPos(4, 7),
                GridPos(3, 1), GridPos(4, 1), GridPos(3, 6), GridPos(4, 6)
            )
            5 -> setOf( // Diamond Arena
                GridPos(0, 0), GridPos(0, 1), GridPos(0, 6), GridPos(0, 7),
                GridPos(1, 0), GridPos(1, 7),
                GridPos(6, 0), GridPos(6, 7),
                GridPos(7, 0), GridPos(7, 1), GridPos(7, 6), GridPos(7, 7)
            )
            6 -> setOf( // Twin Bridges
                GridPos(0, 3), GridPos(0, 4), GridPos(7, 3), GridPos(7, 4),
                GridPos(3, 3), GridPos(4, 4)
            )
            7 -> setOf( // Sugar Frame
                GridPos(2, 2), GridPos(2, 5), GridPos(5, 2), GridPos(5, 5)
            )
            8 -> setOf( // Top Crown Arch
                GridPos(0, 0), GridPos(0, 3), GridPos(0, 4), GridPos(0, 7),
                GridPos(7, 0), GridPos(7, 7)
            )
            9 -> setOf( // Diagonal Pockets
                GridPos(0, 0), GridPos(0, 1), GridPos(1, 0),
                GridPos(6, 7), GridPos(7, 6), GridPos(7, 7)
            )
            10 -> setOf( // Side Windows
                GridPos(2, 0), GridPos(5, 0), GridPos(2, 7), GridPos(5, 7),
                GridPos(0, 2), GridPos(0, 5), GridPos(7, 2), GridPos(7, 5)
            )
            else -> setOf( // Royal Cross
                GridPos(0, 0), GridPos(0, 7), GridPos(1, 3), GridPos(1, 4),
                GridPos(6, 3), GridPos(6, 4), GridPos(7, 0), GridPos(7, 7)
            )
        }
    }
}
