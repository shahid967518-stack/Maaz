package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.GameRepository
import com.example.game.DailyRewardTier
import com.example.ui.AppUiState
import com.example.ui.theme.CandyPalette

@Composable
fun DailyRewardsScreen(
    uiState: AppUiState,
    onClaimReward: () -> Unit,
    onDismissCelebration: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = uiState.profile
    val tiers = GameRepository.DAILY_REWARD_TIERS
    val activeDay = uiState.nextDailyDay
    val canClaim = uiState.canClaimDailyReward

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Treasure Chest Hero Card
            item {
                Card(
                    shape = RoundedCornerShape(28.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(225.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_daily_treasure_chest_1796734176680),
                            contentDescription = stringResource(R.string.cd_treasure_chest),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x55240840), Color(0xDD240840))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xCCFF6D1F)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.label_daily_streak, profile.dailyStreak),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0x991A062E)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.MonetizationOn,
                                            contentDescription = null,
                                            tint = CandyPalette.GoldStar,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "%,d".format(profile.coins),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            Column {
                                Text(
                                    text = "Daily Sugar Rewards",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = "Return every day to unlock bigger coin piles and free boosters!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = onClaimReward,
                                    enabled = canClaim,
                                    shape = RoundedCornerShape(18.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CandyPalette.GoldStar,
                                        contentColor = Color(0xFF2B1200)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("claim_daily_reward_button")
                                ) {
                                    Icon(
                                        imageVector = if (canClaim) Icons.Rounded.CardGiftcard else Icons.Rounded.CheckCircle,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (canClaim) {
                                            "Claim Day $activeDay Reward!"
                                        } else {
                                            stringResource(R.string.action_claimed_today)
                                        },
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7-Day Calendar (Days 1..6 in 2x3 rows + Day 7 Royal Jackpot)
            item {
                Text(
                    text = "7-Day Treasure Calendar",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                val firstSix = tiers.take(6).chunked(3)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    firstSix.forEach { rowTiers ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowTiers.forEach { tier ->
                                val isClaimed = isDayAlreadyClaimed(tier.day, activeDay, canClaim)
                                val isToday = tier.day == activeDay && canClaim
                                DailyTierTile(
                                    tier = tier,
                                    isClaimed = isClaimed,
                                    isToday = isToday,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Day 7 Mega Jackpot
            item {
                val day7 = tiers.last()
                val isClaimed = isDayAlreadyClaimed(7, activeDay, canClaim)
                val isToday = activeDay == 7 && canClaim
                JackpotDayCard(
                    tier = day7,
                    isClaimed = isClaimed,
                    isToday = isToday
                )
            }

            // Current Vault Summary
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Your Booster Vault",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            VaultStat("Hammers", "${profile.hammerCount}")
                            VaultStat("Shuffles", "${profile.shuffleCount}")
                            VaultStat("+5 Moves", "${profile.extraMovesCount}")
                            VaultStat("Coins", "%,d".format(profile.coins))
                        }
                    }
                }
            }
        }
    }

    uiState.recentlyClaimedReward?.let { reward ->
        AlertDialog(
            onDismissRequest = onDismissCelebration,
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = "Day ${reward.day} Claimed!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = reward.title,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text("• +${reward.coins} Gold Coins")
                    if (reward.hammers > 0) Text("• +${reward.hammers} Lollipop Hammer(s)")
                    if (reward.shuffles > 0) Text("• +${reward.shuffles} Board Shuffle(s)")
                    if (reward.extraMoves > 0) Text("• +${reward.extraMoves} +5 Moves Booster(s)")
                }
            },
            confirmButton = {
                Button(onClick = onDismissCelebration) {
                    Text("Awesome!")
                }
            }
        )
    }
}

private fun isDayAlreadyClaimed(day: Int, activeDay: Int, canClaim: Boolean): Boolean {
    return if (canClaim) {
        day < activeDay
    } else {
        day <= activeDay
    }
}

@Composable
private fun DailyTierTile(
    tier: DailyRewardTier,
    isClaimed: Boolean,
    isToday: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = when {
        isToday -> MaterialTheme.colorScheme.primaryContainer
        isClaimed -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.surface
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .border(
                width = if (isToday) 2.5.dp else 1.dp,
                color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "DAY ${tier.day}",
            style = MaterialTheme.typography.labelMedium,
            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        if (isClaimed) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Claimed",
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(26.dp)
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.CardGiftcard,
                contentDescription = null,
                tint = if (isToday) MaterialTheme.colorScheme.primary else CandyPalette.YellowDark,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "+${tier.coins} 🪙",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        val extra = when {
            tier.hammers > 0 -> "+${tier.hammers} Hammer"
            tier.shuffles > 0 -> "+${tier.shuffles} Shuffle"
            tier.extraMoves > 0 -> "+${tier.extraMoves} Moves"
            else -> tier.title
        }
        Text(
            text = extra,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun JackpotDayCard(
    tier: DailyRewardTier,
    isClaimed: Boolean,
    isToday: Boolean
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isToday) 3.dp else 1.5.dp,
                color = CandyPalette.GoldStar,
                shape = RoundedCornerShape(24.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF42146E))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "DAY 7 • ROYAL MEGA JACKPOT",
                    style = MaterialTheme.typography.labelLarge,
                    color = CandyPalette.GoldGlow
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "+${tier.coins} Coins & 2x Every Booster!",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Text(
                    text = "2 Hammers • 2 Shuffles • 2 Extra Moves",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Icon(
                imageVector = if (isClaimed) Icons.Rounded.CheckCircle else Icons.Rounded.CardGiftcard,
                contentDescription = "Day 7 jackpot",
                tint = CandyPalette.GoldStar,
                modifier = Modifier.size(44.dp)
            )
        }
    }
}

@Composable
private fun VaultStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
