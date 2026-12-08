package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.PlayerProfileEntity
import com.example.game.BlastKind
import com.example.game.BoardCell
import com.example.game.CandyPiece
import com.example.game.CellKind
import com.example.game.GamePhase
import com.example.game.GridPos
import com.example.game.LevelCatalog
import com.example.game.LevelObjective
import com.example.game.SpecialType
import com.example.ui.GamePlayViewModel
import com.example.ui.GameUiState
import com.example.ui.ObjectiveProgress
import com.example.ui.components.drawGlossyCandy
import com.example.ui.components.drawWaferTile
import com.example.ui.theme.CandyPalette
import kotlin.math.abs

@Composable
fun GameBoardScreen(
    viewModel: GamePlayViewModel,
    profile: PlayerProfileEntity,
    onToggleSound: () -> Unit,
    onNavigateBack: () -> Unit,
    onPlayNextLevel: (Int) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val world = remember(state.config.worldNumber) {
        LevelCatalog.worlds[(state.config.worldNumber - 1).coerceIn(0, 9)]
    }

    val infiniteTransition = rememberInfiniteTransition(label = "board_pulse")
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_phase"
    )
    val hintPulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hint_pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        world.accentColor.copy(alpha = 0.95f),
                        Color(0xFF3E1266),
                        Color(0xFF1F0A38)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: Back, Level Title & World, Restart, Sound
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .testTag("game_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back_button),
                        tint = Color.White
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.label_level_number, state.config.levelNumber),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = "${world.name} • ${state.config.title}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = { viewModel.restartLevel() },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                            .testTag("game_restart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.action_retry),
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                            .testTag("game_sound_button")
                    ) {
                        Icon(
                            imageVector = if (profile.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = stringResource(R.string.cd_sound_toggle),
                            tint = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // HUD Strip: Moves Counter + Goals + Score/Stars
            GameHudCard(
                state = state,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            )

            // Hammer Mode Active Tip
            AnimatedVisibility(visible = state.hammerModeActive) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CandyPalette.GoldStar,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text(
                        text = "Tap any candy, frosting, or wafer to SMASH!",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF2B1200),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }

            // Main Match-3 Board centered in remaining space
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Match3BoardGrid(
                    state = state,
                    pulsePhase = pulsePhase,
                    hintPulse = hintPulse,
                    onCellTap = { viewModel.onCellTapped(it) },
                    onSwipe = { from, dr, dc -> viewModel.onSwipe(from, dr, dc) }
                )

                // Floating Combo Callout
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.callout != null,
                    enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                    exit = scaleOut() + fadeOut()
                ) {
                    state.callout?.let { callout ->
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color(0xE622093B),
                            border = androidx.compose.foundation.BorderStroke(2.5.dp, callout.color),
                            shadowElevation = 12.dp
                        ) {
                            Text(
                                text = callout.text,
                                style = MaterialTheme.typography.headlineMedium,
                                color = callout.color,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                // Auto Reshuffle Banner
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.reshuffleBanner,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xE600897B)
                    ) {
                        Text(
                            text = "No Moves Left — Reshuffling!",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // Bottom Booster Dock
            BoosterDock(
                hammerCount = profile.hammerCount,
                shuffleCount = profile.shuffleCount,
                extraMovesCount = profile.extraMovesCount,
                hammerActive = state.hammerModeActive,
                onHammerClick = { viewModel.toggleHammerMode(profile.hammerCount > 0) },
                onShuffleClick = { viewModel.useShuffleBooster() },
                onExtraMovesClick = { viewModel.useExtraMovesBooster(buyIfEmptyWithCoins = false) },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .navigationBarsPadding()
            )
        }

        // Victory Modal Overlay
        if (state.phase == GamePhase.VICTORY) {
            VictoryOverlay(
                state = state,
                onReplay = { viewModel.restartLevel() },
                onNextLevel = {
                    val next = (state.config.levelNumber + 1).coerceAtMost(LevelCatalog.TOTAL_LEVELS)
                    onPlayNextLevel(next)
                },
                onBackToMap = onNavigateBack
            )
        }

        // Out of Moves Modal Overlay
        if (state.phase == GamePhase.OUT_OF_MOVES) {
            OutOfMovesOverlay(
                coins = profile.coins,
                extraMovesBoosters = profile.extraMovesCount,
                onContinueMoves = { viewModel.useExtraMovesBooster(buyIfEmptyWithCoins = true) },
                onRetry = { viewModel.restartLevel() },
                onBackToMap = onNavigateBack
            )
        }
    }
}

@Composable
private fun GameHudCard(
    state: GameUiState,
    modifier: Modifier = Modifier
) {
    val (star1, star2, star3) = state.config.starThresholds
    val progress = (state.score.toFloat() / star3.coerceAtLeast(1)).coerceIn(0f, 1f)
    val movesWarning = state.movesLeft <= 5

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xCC2A0F45)),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Moves Pill
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (movesWarning) Color(0xFFD50000) else Color(0xFFE91E63)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${state.movesLeft}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = stringResource(R.string.label_moves),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }

                // Objectives Row
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    state.objectiveProgress.forEach { item ->
                        ObjectivePill(item = item)
                    }
                }

                // Score Column
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.label_score),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Text(
                        text = "%,d".format(state.score),
                        style = MaterialTheme.typography.titleMedium,
                        color = CandyPalette.GoldGlow
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 3-Star Progress Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(50)),
                    color = CandyPalette.GoldStar,
                    trackColor = Color.White.copy(alpha = 0.16f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    listOf(star1, star2, star3).forEach { threshold ->
                        val earned = state.score >= threshold
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (earned) CandyPalette.GoldStar else Color.White.copy(alpha = 0.25f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ObjectivePill(item: ObjectiveProgress) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        when (val obj = item.objective) {
            is LevelObjective.CollectCandy -> {
                Canvas(modifier = Modifier.size(22.dp)) {
                    drawGlossyCandy(CandyPiece(0L, obj.color), pulsePhase = 0f)
                }
            }
            is LevelObjective.ClearFrosting -> {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(CandyPalette.IceFrostMid)
                        .border(2.dp, Color.White, RoundedCornerShape(6.dp))
                )
            }
            is LevelObjective.BreakWafers -> {
                Canvas(modifier = Modifier.size(22.dp)) {
                    drawWaferTile(strength = 2)
                }
            }
            is LevelObjective.DetonateSpecials -> {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = CandyPalette.GoldStar,
                    modifier = Modifier.size(22.dp)
                )
            }
            is LevelObjective.ScoreTarget -> {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = CandyPalette.GoldStar,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        if (item.isComplete) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Objective complete",
                tint = Color(0xFF69F0AE),
                modifier = Modifier.size(16.dp)
            )
        } else {
            val label = when (item.objective) {
                is LevelObjective.ScoreTarget -> "${(item.remaining + 99) / 100 * 100}"
                else -> "${item.remaining}"
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun Match3BoardGrid(
    state: GameUiState,
    pulsePhase: Float,
    hintPulse: Float,
    onCellTap: (GridPos) -> Unit,
    onSwipe: (GridPos, Int, Int) -> Unit
) {
    val rows = state.config.rows
    val cols = state.config.cols

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 500.dp)
            .aspectRatio(1f)
            .shadow(16.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(CandyPalette.BoardFrameOuter, CandyPalette.BoardFrameInner)
                )
            )
            .border(3.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
            .padding(6.dp)
            .testTag("match3_game_board")
    ) {
        val cellSizePx = constraints.maxWidth.toFloat() / cols

        Column(modifier = Modifier.fillMaxSize()) {
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    for (c in 0 until cols) {
                        val pos = GridPos(r, c)
                        val cell = state.board.getOrNull(r)?.getOrNull(c) ?: BoardCell(r, c)
                        val isSelected = state.selectedPos == pos
                        val isHinted = state.hintPair?.let { it.first == pos || it.second == pos } == true
                        val isClearing = pos in state.clearingPositions

                        BoardTileView(
                            cell = cell,
                            isCheckerLight = (r + c) % 2 == 0,
                            isSelected = isSelected,
                            isHinted = isHinted,
                            isClearing = isClearing,
                            pulsePhase = pulsePhase,
                            hintPulse = hintPulse,
                            cellSizePx = cellSizePx,
                            onTap = { onCellTap(pos) },
                            onSwipe = { dr, dc -> onSwipe(pos, dr, dc) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        )
                    }
                }
            }
        }

        // Explosions & Beam VFX Overlay
        if (state.blastEffects.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val tileW = size.width / cols
                val tileH = size.height / rows
                state.blastEffects.forEach { fx ->
                    val cx = (fx.col + 0.5f) * tileW
                    val cy = (fx.row + 0.5f) * tileH
                    when (fx.kind) {
                        BlastKind.ROW_BEAM -> {
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    listOf(Color.White.copy(alpha = 0.2f), fx.color, Color.White, fx.color, Color.White.copy(alpha = 0.2f))
                                ),
                                start = Offset(0f, cy),
                                end = Offset(size.width, cy),
                                strokeWidth = tileH * 0.62f,
                                cap = StrokeCap.Round
                            )
                        }
                        BlastKind.COL_BEAM -> {
                            drawLine(
                                brush = Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.2f), fx.color, Color.White, fx.color, Color.White.copy(alpha = 0.2f))
                                ),
                                start = Offset(cx, 0f),
                                end = Offset(cx, size.height),
                                strokeWidth = tileW * 0.62f,
                                cap = StrokeCap.Round
                            )
                        }
                        BlastKind.BOMB_RING -> {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color.White, fx.color.copy(alpha = 0.7f), Color.Transparent),
                                    center = Offset(cx, cy),
                                    radius = tileW * 1.9f
                                ),
                                radius = tileW * 1.9f,
                                center = Offset(cx, cy)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.85f),
                                radius = tileW * 1.45f,
                                center = Offset(cx, cy),
                                style = Stroke(width = 6f)
                            )
                        }
                        BlastKind.RAINBOW_ZAP -> {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color.White, CandyPalette.GoldStar, fx.color, Color.Transparent),
                                    center = Offset(cx, cy),
                                    radius = tileW * 0.9f
                                ),
                                radius = tileW * 0.9f,
                                center = Offset(cx, cy)
                            )
                        }
                        BlastKind.POP -> {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.75f),
                                radius = tileW * 0.42f,
                                center = Offset(cx, cy),
                                style = Stroke(width = 4f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoardTileView(
    cell: BoardCell,
    isCheckerLight: Boolean,
    isSelected: Boolean,
    isHinted: Boolean,
    isClearing: Boolean,
    pulsePhase: Float,
    hintPulse: Float,
    cellSizePx: Float,
    onTap: () -> Unit,
    onSwipe: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (cell.kind == CellKind.HOLE) {
        Box(modifier = modifier)
        return
    }

    val clearScale by animateFloatAsState(
        targetValue = if (isClearing) 1.32f else if (isSelected) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tile_scale"
    )

    var dragAccumX by remember(cell.row, cell.col) { mutableFloatStateOf(0f) }
    var dragAccumY by remember(cell.row, cell.col) { mutableFloatStateOf(0f) }
    var swipeDispatched by remember(cell.row, cell.col) { mutableStateOf(false) }

    val baseTileColor = if (isCheckerLight) CandyPalette.BoardCellLight else CandyPalette.BoardCellDark
    val frostBg = when (cell.frostingLayers) {
        2 -> CandyPalette.IceFrostDeep.copy(alpha = 0.72f)
        1 -> CandyPalette.IceFrostMid.copy(alpha = 0.50f)
        else -> baseTileColor
    }

    Box(
        modifier = modifier
            .padding(1.5.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(frostBg)
            .then(
                when {
                    isSelected -> Modifier.border(2.5.dp, CandyPalette.GoldStar, RoundedCornerShape(10.dp))
                    isHinted -> Modifier.border(2.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(10.dp))
                    cell.frostingLayers >= 2 -> Modifier.border(2.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                    cell.frostingLayers == 1 -> Modifier.border(1.5.dp, CandyPalette.IceFrostLight, RoundedCornerShape(10.dp))
                    else -> Modifier
                }
            )
            .clickable { onTap() }
            .pointerInput(cell.row, cell.col) {
                detectDragGestures(
                    onDragStart = {
                        dragAccumX = 0f
                        dragAccumY = 0f
                        swipeDispatched = false
                    },
                    onDrag = { _, dragAmount ->
                        if (swipeDispatched) return@detectDragGestures
                        dragAccumX += dragAmount.x
                        dragAccumY += dragAmount.y
                        val threshold = (cellSizePx * 0.34f).coerceAtLeast(18f)
                        if (abs(dragAccumX) > threshold || abs(dragAccumY) > threshold) {
                            swipeDispatched = true
                            if (abs(dragAccumX) >= abs(dragAccumY)) {
                                onSwipe(0, if (dragAccumX > 0) 1 else -1)
                            } else {
                                onSwipe(if (dragAccumY > 0) 1 else -1, 0)
                            }
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        if (cell.kind == CellKind.WAFER) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawWaferTile(cell.waferStrength)
            }
        } else {
            cell.candy?.let { piece ->
                val effectiveScale = if (isHinted && !isClearing) hintPulse else clearScale
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(effectiveScale)
                ) {
                    drawGlossyCandy(
                        piece = piece,
                        pulsePhase = pulsePhase,
                        scale = if (isClearing) 0.78f else 1f
                    )
                }
            }
        }
    }
}

@Composable
private fun BoosterDock(
    hammerCount: Int,
    shuffleCount: Int,
    extraMovesCount: Int,
    hammerActive: Boolean,
    onHammerClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onExtraMovesClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = Color(0xCC2A0F45),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BoosterChip(
                icon = Icons.Rounded.Gavel,
                label = stringResource(R.string.label_booster_hammer),
                count = hammerCount,
                accentColor = Color(0xFFFF4081),
                selected = hammerActive,
                testTag = "booster_hammer_button",
                onClick = onHammerClick
            )
            BoosterChip(
                icon = Icons.Rounded.Shuffle,
                label = stringResource(R.string.label_booster_shuffle),
                count = shuffleCount,
                accentColor = Color(0xFF00BFA5),
                selected = false,
                testTag = "booster_shuffle_button",
                onClick = onShuffleClick
            )
            BoosterChip(
                icon = Icons.Rounded.AddCircle,
                label = stringResource(R.string.label_booster_extra_moves),
                count = extraMovesCount,
                accentColor = Color(0xFFFFB300),
                selected = false,
                testTag = "booster_moves_button",
                onClick = onExtraMovesClick
            )
        }
    }
}

@Composable
private fun BoosterChip(
    icon: ImageVector,
    label: String,
    count: Int,
    accentColor: Color,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = count > 0 || selected,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) CandyPalette.GoldStar else accentColor.copy(alpha = if (count > 0) 0.9f else 0.3f),
        modifier = Modifier
            .height(50.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color(0xFF2B1200) else Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) Color(0xFF2B1200) else Color.White
                )
                Text(
                    text = "x$count",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) Color(0xFF4A2500) else Color.White.copy(alpha = 0.88f)
                )
            }
        }
    }
}

@Composable
private fun VictoryOverlay(
    state: GameUiState,
    onReplay: () -> Unit,
    onNextLevel: () -> Unit,
    onBackToMap: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8110422)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "SWEET VICTORY!",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Level ${state.config.levelNumber} Cleared",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (i in 1..3) {
                        val earned = i <= state.earnedStars
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (earned) CandyPalette.GoldStar else Color.Gray.copy(alpha = 0.28f),
                            modifier = Modifier.size(if (i == 2) 56.dp else 44.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.label_score),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "%,d".format(state.score),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.label_coins),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "+${state.rewardCoins}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = CandyPalette.YellowDark
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                if (state.config.levelNumber < LevelCatalog.TOTAL_LEVELS) {
                    Button(
                        onClick = onNextLevel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("victory_next_level_button"),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(
                            text = "${stringResource(R.string.action_next_level)} (${state.config.levelNumber + 1})",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReplay,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("victory_replay_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(stringResource(R.string.action_retry))
                    }
                    OutlinedButton(
                        onClick = onBackToMap,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("victory_map_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(stringResource(R.string.action_back_to_map))
                    }
                }
            }
        }
    }
}

@Composable
private fun OutOfMovesOverlay(
    coins: Int,
    extraMovesBoosters: Int,
    onContinueMoves: () -> Unit,
    onRetry: () -> Unit,
    onBackToMap: () -> Unit
) {
    val canContinue = extraMovesBoosters > 0 || coins >= 120
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8110422)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "OUT OF MOVES!",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "So close! Grab +5 extra moves to finish your sweet combo or try again fresh.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))

                if (canContinue) {
                    Button(
                        onClick = onContinueMoves,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("out_of_moves_continue_button"),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CandyPalette.YellowDark)
                    ) {
                        val label = if (extraMovesBoosters > 0) {
                            "Use +5 Moves Booster ($extraMovesBoosters left)"
                        } else {
                            "Continue +5 Moves (120 Coins)"
                        }
                        Text(text = label, style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("out_of_moves_retry_button"),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text(stringResource(R.string.action_retry), style = MaterialTheme.typography.labelLarge)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onBackToMap,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("out_of_moves_map_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(stringResource(R.string.action_back_to_map))
                }
            }
        }
    }
}
