package com.example

import com.example.game.BoardCell
import com.example.game.CandyColor
import com.example.game.CandyPiece
import com.example.game.CellKind
import com.example.game.GridPos
import com.example.game.LevelCatalog
import com.example.game.Match3Engine
import com.example.game.SpecialType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Match3EngineAndLevelsTest {

    @Test
    fun levelCatalogContainsExactly300UniqueValidLevels() {
        val levels = LevelCatalog.allLevels
        assertEquals(300, levels.size)
        assertEquals(10, LevelCatalog.worlds.size)

        levels.forEachIndexed { idx, config ->
            val expectedNum = idx + 1
            assertEquals(expectedNum, config.levelNumber)
            assertTrue("Level $expectedNum should have positive moves", config.moves in 16..32)
            assertTrue("Level $expectedNum should have objectives", config.objectives.isNotEmpty())
            assertTrue("Level $expectedNum colorCount must be 4..6", config.colorCount in 4..6)
        }
    }

    @Test
    fun sampleLevelsInitializeWithoutImmediateMatchesAndHaveValidMoves() {
        val sampleLevelNumbers = listOf(1, 15, 30, 60, 100, 150, 200, 250, 300)
        for (lvl in sampleLevelNumbers) {
            val config = LevelCatalog.getLevel(lvl)
            val engine = Match3Engine(config)
            val board = engine.createInitialBoard()
            assertFalse("Level $lvl should not start with pre-existing matches", engine.hasAnyMatch(board))
            assertNotNull("Level $lvl should have at least one valid move", engine.findHintMove(board))
        }
    }

    @Test
    fun fourInARowCreatesStripedAndFiveInARowCreatesColorBomb() {
        val config = LevelCatalog.getLevel(1)
        val engine = Match3Engine(config)

        // Build clean checkerboard board with a single 4-in-a-row RED at row 0 cols 0..3
        val board4 = List(8) { r ->
            List(8) { c ->
                val color = if (r == 0 && c in 0..3) {
                    CandyColor.RED
                } else {
                    CandyColor.entries[(r * 2 + c + 1) % 4 + 1] // BLUE, GREEN, YELLOW, PURPLE
                }
                BoardCell(r, c, CellKind.NORMAL, candy = CandyPiece((r * 8 + c + 1).toLong(), color))
            }
        }
        val res4 = engine.resolveMatches(board4, preferredPivot = GridPos(0, 2))
        assertNotNull(res4)
        assertEquals(SpecialType.STRIPED_V, res4!!.board[0][2].candy?.special)

        // Build board with 5-in-a-row BLUE at col 0 rows 0..4
        val board5 = List(8) { r ->
            List(8) { c ->
                val color = if (c == 0 && r in 0..4) {
                    CandyColor.BLUE
                } else {
                    CandyColor.entries[(r * 2 + c + 2) % 4 + 2] // GREEN, YELLOW, PURPLE, ORANGE
                }
                BoardCell(r, c, CellKind.NORMAL, candy = CandyPiece((r * 8 + c + 100).toLong(), color))
            }
        }
        val res5 = engine.resolveMatches(board5, preferredPivot = GridPos(2, 0))
        assertNotNull(res5)
        assertEquals(SpecialType.COLOR_BOMB, res5!!.board[2][0].candy?.special)
    }

    @Test
    fun specialCombosClearExpectedTiles() {
        val config = LevelCatalog.getLevel(1)
        val engine = Match3Engine(config)
        val board = engine.createInitialBoard().map { it.toMutableList() }.toMutableList()
        board[3][3] = board[3][3].copy(candy = CandyPiece(9001L, CandyColor.RED, SpecialType.COLOR_BOMB))
        board[3][4] = board[3][4].copy(candy = CandyPiece(9002L, CandyColor.BLUE, SpecialType.COLOR_BOMB))

        val supernova = engine.resolveSpecialSwap(board, GridPos(3, 3), GridPos(3, 4))
        assertEquals(64, supernova.clearedPositions.size)
        assertEquals("SUGAR SUPERNOVA!", supernova.comboHeadline)
    }
}
