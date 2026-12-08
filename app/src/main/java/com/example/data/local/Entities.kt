package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "Sweet Explorer",
    val avatarIndex: Int = 0,
    val highestUnlockedLevel: Int = 1,
    val totalScore: Long = 0L,
    val totalStars: Int = 0,
    val coins: Int = 300,
    val hammerCount: Int = 3,
    val shuffleCount: Int = 3,
    val extraMovesCount: Int = 2,
    val soundEnabled: Boolean = true,
    val dailyStreak: Int = 0,
    val lastDailyClaimEpochDay: Long = -1L
)

@Entity(tableName = "level_progress")
data class LevelProgressEntity(
    @PrimaryKey val levelNumber: Int,
    val bestScore: Int = 0,
    val stars: Int = 0,
    val completed: Boolean = false,
    val attempts: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "leaderboard_entries")
data class LeaderboardEntryEntity(
    @PrimaryKey val id: String,
    val playerName: String,
    val avatarIndex: Int,
    val totalScore: Long,
    val totalStars: Int,
    val highestLevel: Int,
    val isCurrentUser: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)
