package com.example.data.local

import com.example.game.BoosterType
import com.example.game.DailyRewardTier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.TimeZone

data class DailyClaimResult(
    val claimed: Boolean,
    val reward: DailyRewardTier? = null,
    val newStreak: Int = 0
)

class GameRepository(private val dao: CandyBlastDao) {

    val playerProfile: Flow<PlayerProfileEntity> = dao.observePlayerProfile()
        .map { it ?: PlayerProfileEntity() }

    val levelProgressMap: Flow<Map<Int, LevelProgressEntity>> = dao.observeAllLevelProgress()
        .map { list -> list.associateBy { it.levelNumber } }

    val leaderboard: Flow<List<LeaderboardEntryEntity>> = dao.observeLeaderboard()

    suspend fun ensureInitialized() {
        val existingProfile = dao.getPlayerProfile()
        val profile = existingProfile ?: PlayerProfileEntity().also {
            dao.upsertPlayerProfile(it)
        }

        if (dao.getLeaderboardCount() == 0) {
            dao.upsertLeaderboardEntries(createSeedLeaderboard(profile))
        }
    }

    suspend fun recordLevelVictory(
        levelNumber: Int,
        score: Int,
        stars: Int,
        bonusCoins: Int
    ) {
        val existing = dao.getLevelProgress(levelNumber)
        val bestScore = maxOf(existing?.bestScore ?: 0, score)
        val bestStars = maxOf(existing?.stars ?: 0, stars.coerceIn(1, 3))
        val updatedProgress = LevelProgressEntity(
            levelNumber = levelNumber,
            bestScore = bestScore,
            stars = bestStars,
            completed = true,
            attempts = (existing?.attempts ?: 0) + 1,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsertLevelProgress(updatedProgress)

        val currentProfile = dao.getPlayerProfile() ?: PlayerProfileEntity()
        val totalScore = dao.getSumBestScores()
        val totalStars = dao.getSumStars()
        val nextUnlocked = (levelNumber + 1).coerceAtMost(300)
        val updatedProfile = currentProfile.copy(
            highestUnlockedLevel = maxOf(currentProfile.highestUnlockedLevel, nextUnlocked),
            totalScore = totalScore,
            totalStars = totalStars,
            coins = currentProfile.coins + bonusCoins
        )
        dao.upsertPlayerProfile(updatedProfile)
        syncCurrentUserLeaderboard(updatedProfile)
    }

    suspend fun recordLevelAttempt(levelNumber: Int) {
        val existing = dao.getLevelProgress(levelNumber)
        val updated = existing?.copy(
            attempts = existing.attempts + 1,
            updatedAtMillis = System.currentTimeMillis()
        ) ?: LevelProgressEntity(
            levelNumber = levelNumber,
            attempts = 1
        )
        dao.upsertLevelProgress(updated)
    }

    suspend fun consumeBooster(type: BoosterType): Boolean {
        val profile = dao.getPlayerProfile() ?: PlayerProfileEntity()
        val updated = when (type) {
            BoosterType.HAMMER -> {
                if (profile.hammerCount <= 0) return false
                profile.copy(hammerCount = profile.hammerCount - 1)
            }
            BoosterType.SHUFFLE -> {
                if (profile.shuffleCount <= 0) return false
                profile.copy(shuffleCount = profile.shuffleCount - 1)
            }
            BoosterType.EXTRA_MOVES -> {
                if (profile.extraMovesCount <= 0) return false
                profile.copy(extraMovesCount = profile.extraMovesCount - 1)
            }
        }
        dao.upsertPlayerProfile(updated)
        return true
    }

    suspend fun purchaseBoosterWithCoins(type: BoosterType, cost: Int): Boolean {
        val profile = dao.getPlayerProfile() ?: PlayerProfileEntity()
        if (profile.coins < cost) return false
        val updated = when (type) {
            BoosterType.HAMMER -> profile.copy(coins = profile.coins - cost, hammerCount = profile.hammerCount + 1)
            BoosterType.SHUFFLE -> profile.copy(coins = profile.coins - cost, shuffleCount = profile.shuffleCount + 1)
            BoosterType.EXTRA_MOVES -> profile.copy(coins = profile.coins - cost, extraMovesCount = profile.extraMovesCount + 1)
        }
        dao.upsertPlayerProfile(updated)
        return true
    }

    suspend fun toggleSound(): Boolean {
        val profile = dao.getPlayerProfile() ?: PlayerProfileEntity()
        val next = !profile.soundEnabled
        dao.upsertPlayerProfile(profile.copy(soundEnabled = next))
        return next
    }

    suspend fun updatePlayerIdentity(newName: String, avatarIndex: Int) {
        val cleaned = newName.trim().take(20).ifBlank { "Sweet Explorer" }
        val profile = dao.getPlayerProfile() ?: PlayerProfileEntity()
        val updated = profile.copy(
            displayName = cleaned,
            avatarIndex = avatarIndex.coerceIn(0, 5)
        )
        dao.upsertPlayerProfile(updated)
        syncCurrentUserLeaderboard(updated)
    }

    fun canClaimDailyReward(profile: PlayerProfileEntity, todayEpochDay: Long = currentEpochDay()): Boolean {
        return profile.lastDailyClaimEpochDay < todayEpochDay
    }

    fun nextClaimDayNumber(profile: PlayerProfileEntity, todayEpochDay: Long = currentEpochDay()): Int {
        if (profile.lastDailyClaimEpochDay < 0L) return 1
        val daysSince = todayEpochDay - profile.lastDailyClaimEpochDay
        return when {
            daysSince <= 0L -> ((profile.dailyStreak - 1).coerceAtLeast(0) % 7) + 1
            daysSince == 1L -> (profile.dailyStreak % 7) + 1
            else -> 1 // missed a day, reset streak to Day 1
        }
    }

    suspend fun claimDailyReward(todayEpochDay: Long = currentEpochDay()): DailyClaimResult {
        val profile = dao.getPlayerProfile() ?: PlayerProfileEntity()
        if (!canClaimDailyReward(profile, todayEpochDay)) {
            return DailyClaimResult(claimed = false, newStreak = profile.dailyStreak)
        }
        val dayNumber = nextClaimDayNumber(profile, todayEpochDay)
        val tier = DAILY_REWARD_TIERS[dayNumber - 1]
        val newStreak = if (todayEpochDay - profile.lastDailyClaimEpochDay == 1L) {
            profile.dailyStreak + 1
        } else {
            1
        }

        val updated = profile.copy(
            coins = profile.coins + tier.coins,
            hammerCount = profile.hammerCount + tier.hammers,
            shuffleCount = profile.shuffleCount + tier.shuffles,
            extraMovesCount = profile.extraMovesCount + tier.extraMoves,
            dailyStreak = newStreak,
            lastDailyClaimEpochDay = todayEpochDay
        )
        dao.upsertPlayerProfile(updated)
        return DailyClaimResult(claimed = true, reward = tier, newStreak = newStreak)
    }

    private suspend fun syncCurrentUserLeaderboard(profile: PlayerProfileEntity) {
        dao.upsertLeaderboardEntry(
            LeaderboardEntryEntity(
                id = CURRENT_USER_LEADERBOARD_ID,
                playerName = profile.displayName,
                avatarIndex = profile.avatarIndex,
                totalScore = profile.totalScore,
                totalStars = profile.totalStars,
                highestLevel = profile.highestUnlockedLevel,
                isCurrentUser = true,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    private fun createSeedLeaderboard(profile: PlayerProfileEntity): List<LeaderboardEntryEntity> {
        val rivals = listOf(
            LeaderboardEntryEntity("rival_01", "SugarQueen Maya", 0, 1_485_000L, 842, 300),
            LeaderboardEntryEntity("rival_02", "CaramelKing Leo", 5, 1_210_400L, 768, 284),
            LeaderboardEntryEntity("rival_03", "BerryBlitz Hana", 4, 982_650L, 691, 255),
            LeaderboardEntryEntity("rival_04", "MintMaster Kai", 2, 764_200L, 588, 221),
            LeaderboardEntryEntity("rival_05", "LemonDrop Sofia", 3, 590_800L, 472, 186),
            LeaderboardEntryEntity("rival_06", "GummyBear Noah", 1, 438_900L, 389, 154),
            LeaderboardEntryEntity("rival_07", "ChocoSwirl Aria", 0, 312_500L, 294, 122),
            LeaderboardEntryEntity("rival_08", "FizzPop Mateo", 5, 224_100L, 218, 95),
            LeaderboardEntryEntity("rival_09", "FrostingFox Chloe", 4, 148_700L, 152, 68),
            LeaderboardEntryEntity("rival_10", "JellySpark Omar", 2, 92_400L, 104, 46),
            LeaderboardEntryEntity("rival_11", "TaffyTwist Ava", 3, 54_800L, 68, 31),
            LeaderboardEntryEntity("rival_12", "PeachyPop Liam", 1, 28_600L, 39, 19),
            LeaderboardEntryEntity("rival_13", "SprinkleSam", 0, 12_400L, 18, 9),
            LeaderboardEntryEntity("rival_14", "CandyCub Mia", 2, 4_200L, 7, 4),
            LeaderboardEntryEntity(
                id = CURRENT_USER_LEADERBOARD_ID,
                playerName = profile.displayName,
                avatarIndex = profile.avatarIndex,
                totalScore = profile.totalScore,
                totalStars = profile.totalStars,
                highestLevel = profile.highestUnlockedLevel,
                isCurrentUser = true
            )
        )
        return rivals
    }

    companion object {
        const val CURRENT_USER_LEADERBOARD_ID = "current_user"

        fun currentEpochDay(): Long {
            val now = System.currentTimeMillis()
            val offset = TimeZone.getDefault().getOffset(now)
            return (now + offset) / 86_400_000L
        }

        val DAILY_REWARD_TIERS: List<DailyRewardTier> = listOf(
            DailyRewardTier(day = 1, title = "Sweet Welcome", coins = 150),
            DailyRewardTier(day = 2, title = "Hammer Treat", coins = 100, hammers = 1),
            DailyRewardTier(day = 3, title = "Sugar Stash", coins = 250),
            DailyRewardTier(day = 4, title = "Board Shaker", coins = 150, shuffles = 1),
            DailyRewardTier(day = 5, title = "Extra Turns", coins = 300, extraMoves = 1),
            DailyRewardTier(day = 6, title = "Double Smash", coins = 250, hammers = 2),
            DailyRewardTier(
                day = 7,
                title = "Royal Jackpot",
                coins = 1000,
                hammers = 2,
                shuffles = 2,
                extraMoves = 2,
                isMegaJackpot = true
            )
        )
    }
}
