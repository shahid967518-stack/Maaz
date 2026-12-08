package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CandyPalette

enum class CandyColor(
    val displayName: String,
    val mainColor: Color,
    val lightColor: Color,
    val darkColor: Color
) {
    RED("Ruby Berry", CandyPalette.RedMain, CandyPalette.RedLight, CandyPalette.RedDark),
    BLUE("Sapphire Drop", CandyPalette.BlueMain, CandyPalette.BlueLight, CandyPalette.BlueDark),
    GREEN("Emerald Mint", CandyPalette.GreenMain, CandyPalette.GreenLight, CandyPalette.GreenDark),
    YELLOW("Lemon Star", CandyPalette.YellowMain, CandyPalette.YellowLight, CandyPalette.YellowDark),
    PURPLE("Plum Swirl", CandyPalette.PurpleMain, CandyPalette.PurpleLight, CandyPalette.PurpleDark),
    ORANGE("Tangerine Orb", CandyPalette.OrangeMain, CandyPalette.OrangeLight, CandyPalette.OrangeDark);

    companion object {
        fun forCount(count: Int): List<CandyColor> = entries.take(count.coerceIn(4, entries.size))
    }
}

enum class SpecialType {
    NONE,
    STRIPED_H,
    STRIPED_V,
    WRAPPED,
    COLOR_BOMB
}

data class CandyPiece(
    val id: Long,
    val color: CandyColor,
    val special: SpecialType = SpecialType.NONE
)

enum class CellKind {
    NORMAL,
    HOLE,
    WAFER
}

data class BoardCell(
    val row: Int,
    val col: Int,
    val kind: CellKind = CellKind.NORMAL,
    val frostingLayers: Int = 0, // 0, 1, or 2 ice/frosting layers under candy
    val waferStrength: Int = 0,  // 0, 1, or 2 hits for wafer blockers
    val candy: CandyPiece? = null
) {
    val isPlayable: Boolean
        get() = kind == CellKind.NORMAL

    val canHoldCandy: Boolean
        get() = kind == CellKind.NORMAL
}

data class GridPos(val row: Int, val col: Int)

sealed interface LevelObjective {
    val target: Int

    data class ScoreTarget(override val target: Int) : LevelObjective
    data class CollectCandy(val color: CandyColor, override val target: Int) : LevelObjective
    data class ClearFrosting(override val target: Int) : LevelObjective
    data class BreakWafers(override val target: Int) : LevelObjective
    data class DetonateSpecials(override val target: Int) : LevelObjective
}

data class WorldInfo(
    val worldNumber: Int,
    val name: String,
    val subtitle: String,
    val startLevel: Int,
    val endLevel: Int,
    val accentColor: Color,
    val secondaryColor: Color
)

data class LevelConfig(
    val levelNumber: Int,
    val worldNumber: Int,
    val title: String,
    val rows: Int = 8,
    val cols: Int = 8,
    val moves: Int,
    val colorCount: Int,
    val starThresholds: Triple<Int, Int, Int>,
    val objectives: List<LevelObjective>,
    val holes: Set<GridPos>,
    val frostingMap: Map<GridPos, Int>,
    val waferMap: Map<GridPos, Int>,
    val seed: Long
)

data class DailyRewardTier(
    val day: Int,
    val title: String,
    val coins: Int,
    val hammers: Int = 0,
    val shuffles: Int = 0,
    val extraMoves: Int = 0,
    val isMegaJackpot: Boolean = false
)

enum class BoosterType {
    HAMMER,
    SHUFFLE,
    EXTRA_MOVES
}

enum class BlastKind {
    POP,
    ROW_BEAM,
    COL_BEAM,
    BOMB_RING,
    RAINBOW_ZAP
}

data class BlastEffect(
    val id: Long,
    val row: Int,
    val col: Int,
    val color: Color,
    val kind: BlastKind
)

data class FloatingCallout(
    val id: Long,
    val text: String,
    val color: Color
)

enum class GamePhase {
    PLAYING,
    ANIMATING,
    VICTORY,
    OUT_OF_MOVES
}
