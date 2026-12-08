package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LevelProgressEntity
import com.example.game.BoosterType
import com.example.game.CandyPiece
import com.example.game.LevelCatalog
import com.example.game.LevelConfig
import com.example.game.LevelObjective
import com.example.game.WorldInfo
import com.example.ui.AppUiState
import com.example.ui.components.drawGlossyCandy
import com.example.ui.components.drawWaferTile
import com.example.ui.theme.CandyPalette

@Composable
fun AdventureMapScreen(
    uiState: AppUiState,
    onSelectWorld: (Int) -> Unit,
    onPlayLevel: (Int) -> Unit,
    onToggleSound: () -> Unit,
    onBuyBooster: (BoosterType, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = uiState.profile
    val selectedWorld = remember(uiState.selectedWorld) {
        LevelCatalog.worlds[(uiState.selectedWorld - 1).coerceIn(0, 9)]
    }
    val worldLevels = remember(uiState.selectedWorld) {
        LevelCatalog.getLevelsForWorld(uiState.selectedWorld)
    }
    var previewLevel by remember { mutableStateOf<LevelConfig?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Banner with Candy Kingdom Art + Play Next Level CTA
            item {
                HeroCandyBanner(
                    highestUnlocked = profile.highestUnlockedLevel,
                    totalStars = profile.totalStars,
                    coins = profile.coins,
                    soundEnabled = profile.soundEnabled,
                    onToggleSound = onToggleSound,
                    onPlayCurrent = { onPlayLevel(profile.highestUnlockedLevel) }
                )
            }

            // World Selector (10 Worlds = 300 Levels)
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "10 Candy Worlds",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.label_world_progress, profile.highestUnlockedLevel),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(LevelCatalog.worlds) { world ->
                            val isSelected = world.worldNumber == uiState.selectedWorld
                            val isUnlocked = profile.highestUnlockedLevel >= world.startLevel
                            val worldStars = (world.startLevel..world.endLevel).sumOf { lvl ->
                                uiState.levelProgress[lvl]?.stars ?: 0
                            }
                            WorldChipCard(
                                world = world,
                                stars = worldStars,
                                isSelected = isSelected,
                                isUnlocked = isUnlocked,
                                onClick = { onSelectWorld(world.worldNumber) }
                            )
                        }
                    }
                }
            }

            // Selected World Header + 30 Level Nodes (5 per row x 6 rows = 30 levels per world)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "World ${selectedWorld.worldNumber}: ${selectedWorld.name}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = selectedWorld.accentColor
                                )
                                Text(
                                    text = "${selectedWorld.subtitle} • Levels ${selectedWorld.startLevel}–${selectedWorld.endLevel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = selectedWorld.accentColor.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = CandyPalette.GoldStar,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    val wStars = (selectedWorld.startLevel..selectedWorld.endLevel)
                                        .sumOf { uiState.levelProgress[it]?.stars ?: 0 }
                                    Text(
                                        text = "$wStars / 90",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = selectedWorld.accentColor
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // 6 rows of 5 levels = 30 levels per world
                        val rows = worldLevels.chunked(5)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            rows.forEachIndexed { rowIdx, rowLevels ->
                                val ordered = if (rowIdx % 2 == 1) rowLevels.reversed() else rowLevels
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ordered.forEach { lvl ->
                                        val progress = uiState.levelProgress[lvl.levelNumber]
                                        val unlocked = lvl.levelNumber <= profile.highestUnlockedLevel
                                        val isCurrent = lvl.levelNumber == profile.highestUnlockedLevel
                                        LevelNodeTile(
                                            level = lvl,
                                            progress = progress,
                                            unlocked = unlocked,
                                            isCurrent = isCurrent,
                                            accentColor = selectedWorld.accentColor,
                                            onClick = {
                                                if (unlocked) previewLevel = lvl
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Sweet Booster Shop Strip
            item {
                BoosterShopCard(
                    coins = profile.coins,
                    hammers = profile.hammerCount,
                    shuffles = profile.shuffleCount,
                    extraMoves = profile.extraMovesCount,
                    onBuy = onBuyBooster,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }

    previewLevel?.let { lvl ->
        LevelPreviewDialog(
            config = lvl,
            progress = uiState.levelProgress[lvl.levelNumber],
            onDismiss = { previewLevel = null },
            onStart = {
                previewLevel = null
                onPlayLevel(lvl.levelNumber)
            }
        )
    }
}

@Composable
private fun HeroCandyBanner(
    highestUnlocked: Int,
    totalStars: Int,
    coins: Int,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onPlayCurrent: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(255.dp)
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_candy_kingdom_hero_1796734179732),
            contentDescription = stringResource(R.string.cd_hero_banner),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x88240840),
                            Color(0x55240840),
                            Color(0xE6260942)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Stats Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBadgePill(
                        icon = Icons.Rounded.Star,
                        iconTint = CandyPalette.GoldStar,
                        text = "$totalStars"
                    )
                    StatBadgePill(
                        icon = Icons.Rounded.MonetizationOn,
                        iconTint = CandyPalette.YellowLight,
                        text = "%,d".format(coins)
                    )
                }

                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0x771E0636))
                        .testTag("home_sound_toggle")
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        contentDescription = stringResource(R.string.cd_sound_toggle),
                        tint = Color.White
                    )
                }
            }

            // Title + Play Current Level Button
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displayMedium,
                    color = Color.White
                )
                Text(
                    text = "${stringResource(R.string.app_subtitle)} • 300 Unique Puzzle Levels",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onPlayCurrent,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFF2E63),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("hero_play_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_play_level, highestUnlocked),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun StatBadgePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    text: String
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color(0x991E0636),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(text = text, style = MaterialTheme.typography.labelLarge, color = Color.White)
        }
    }
}

@Composable
private fun WorldChipCard(
    world: WorldInfo,
    stars: Int,
    isSelected: Boolean,
    isUnlocked: Boolean,
    onClick: () -> Unit
) {
    val bg = if (isSelected) world.accentColor else MaterialTheme.colorScheme.surface
    val content = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        border = androidx.compose.foundation.BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) Color.White.copy(alpha = 0.7f) else world.accentColor.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .width(152.dp)
            .testTag("world_chip_${world.worldNumber}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "W${world.worldNumber}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) CandyPalette.GoldGlow else world.accentColor
                )
                if (!isUnlocked) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Locked world",
                        tint = content.copy(alpha = 0.55f),
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text(
                        text = "$stars★",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) CandyPalette.GoldGlow else CandyPalette.YellowDark
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = world.name,
                style = MaterialTheme.typography.titleSmall,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Lv ${world.startLevel}–${world.endLevel}",
                style = MaterialTheme.typography.labelSmall,
                color = content.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
private fun LevelNodeTile(
    level: LevelConfig,
    progress: LevelProgressEntity?,
    unlocked: Boolean,
    isCurrent: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBoss = level.levelNumber % 30 == 0
    val stars = progress?.stars ?: 0
    val tileBg = when {
        isCurrent -> accentColor
        unlocked && progress?.completed == true -> accentColor.copy(alpha = 0.16f)
        unlocked -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }

    Box(
        modifier = modifier
            .height(62.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(tileBg)
            .then(
                when {
                    isCurrent -> Modifier.border(2.5.dp, CandyPalette.GoldStar, RoundedCornerShape(16.dp))
                    isBoss && unlocked -> Modifier.border(1.5.dp, CandyPalette.GoldStar, RoundedCornerShape(16.dp))
                    else -> Modifier
                }
            )
            .clickable(enabled = unlocked, onClick = onClick)
            .testTag("level_node_${level.levelNumber}"),
        contentAlignment = Alignment.Center
    ) {
        if (!unlocked) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Locked level ${level.levelNumber}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${level.levelNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                )
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (isBoss) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = "Boss level",
                        tint = CandyPalette.GoldStar,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = "${level.levelNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCurrent) Color.White else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                    for (i in 1..3) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (i <= stars) CandyPalette.GoldStar else if (isCurrent) Color.White.copy(alpha = 0.35f) else Color.Gray.copy(alpha = 0.25f),
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BoosterShopCard(
    coins: Int,
    hammers: Int,
    shuffles: Int,
    extraMoves: Int,
    onBuy: (BoosterType, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Sweet Booster Shop",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Spend your earned coins on power-ups for tricky levels.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShopBoosterTile(
                    icon = Icons.Rounded.Gavel,
                    title = "Hammer",
                    owned = hammers,
                    cost = 100,
                    canAfford = coins >= 100,
                    accent = Color(0xFFE91E63),
                    onClick = { onBuy(BoosterType.HAMMER, 100) },
                    modifier = Modifier.weight(1f)
                )
                ShopBoosterTile(
                    icon = Icons.Rounded.Shuffle,
                    title = "Shuffle",
                    owned = shuffles,
                    cost = 80,
                    canAfford = coins >= 80,
                    accent = Color(0xFF00897B),
                    onClick = { onBuy(BoosterType.SHUFFLE, 80) },
                    modifier = Modifier.weight(1f)
                )
                ShopBoosterTile(
                    icon = Icons.Rounded.AddCircle,
                    title = "+5 Moves",
                    owned = extraMoves,
                    cost = 120,
                    canAfford = coins >= 120,
                    accent = Color(0xFFE68A00),
                    onClick = { onBuy(BoosterType.EXTRA_MOVES, 120) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ShopBoosterTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    owned: Int,
    cost: Int,
    canAfford: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = canAfford,
        shape = RoundedCornerShape(18.dp),
        color = accent.copy(alpha = if (canAfford) 0.14f else 0.06f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(text = "Owned: $owned", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = if (canAfford) accent else Color.Gray.copy(alpha = 0.35f)
            ) {
                Text(
                    text = "$cost 🪙",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun LevelPreviewDialog(
    config: LevelConfig,
    progress: LevelProgressEntity?,
    onDismiss: () -> Unit,
    onStart: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Column {
                Text(
                    text = "Level ${config.levelNumber} • ${config.title}",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "${config.moves} Moves • ${config.colorCount} Candy Colors",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Level Objectives:",
                    style = MaterialTheme.typography.titleSmall
                )
                config.objectives.forEach { obj ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when (obj) {
                            is LevelObjective.CollectCandy -> {
                                Canvas(modifier = Modifier.size(22.dp)) {
                                    drawGlossyCandy(CandyPiece(0L, obj.color), 0f)
                                }
                                Text("Collect ${obj.target} ${obj.color.displayName} candies")
                            }
                            is LevelObjective.ClearFrosting -> {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(CandyPalette.IceFrostMid)
                                )
                                Text("Clear ${obj.target} frosting layers")
                            }
                            is LevelObjective.BreakWafers -> {
                                Canvas(modifier = Modifier.size(22.dp)) {
                                    drawWaferTile(2)
                                }
                                Text("Crunch ${obj.target} wafer blockers")
                            }
                            is LevelObjective.DetonateSpecials -> {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CandyPalette.GoldStar)
                                Text("Trigger ${obj.target} special candies")
                            }
                            is LevelObjective.ScoreTarget -> {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = CandyPalette.GoldStar)
                                Text("Reach %,d points".format(obj.target))
                            }
                        }
                    }
                }

                if (progress != null && progress.bestScore > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Personal Best: %,d pts (${progress.stars}★)".format(progress.bestScore),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onStart,
                modifier = Modifier.testTag("dialog_start_level_button")
            ) {
                Text("Play Now")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
