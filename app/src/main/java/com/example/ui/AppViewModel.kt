package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.DailyClaimResult
import com.example.data.local.GameRepository
import com.example.data.local.LeaderboardEntryEntity
import com.example.data.local.LevelProgressEntity
import com.example.data.local.PlayerProfileEntity
import com.example.game.BoosterType
import com.example.game.DailyRewardTier
import com.example.game.LevelCatalog
import com.example.game.SoundEffectsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppUiState(
    val profile: PlayerProfileEntity = PlayerProfileEntity(),
    val levelProgress: Map<Int, LevelProgressEntity> = emptyMap(),
    val leaderboard: List<LeaderboardEntryEntity> = emptyList(),
    val selectedWorld: Int = 1,
    val canClaimDailyReward: Boolean = false,
    val nextDailyDay: Int = 1,
    val recentlyClaimedReward: DailyRewardTier? = null,
    val statusBanner: String? = null
)

class AppViewModel(
    val repository: GameRepository,
    val soundManager: SoundEffectsManager
) : ViewModel() {

    private val selectedWorldFlow = MutableStateFlow(1)
    private val recentlyClaimedFlow = MutableStateFlow<DailyRewardTier?>(null)
    private val statusBannerFlow = MutableStateFlow<String?>(null)
    private var syncedInitialWorld = false

    val uiState: StateFlow<AppUiState> = combine(
        repository.playerProfile,
        repository.levelProgressMap,
        repository.leaderboard,
        selectedWorldFlow,
        recentlyClaimedFlow
    ) { profile, progressMap, board, selectedWorld, claimed ->
        soundManager.enabled = profile.soundEnabled
        if (!syncedInitialWorld && profile.highestUnlockedLevel > 1) {
            syncedInitialWorld = true
            val world = LevelCatalog.getWorldForLevel(profile.highestUnlockedLevel).worldNumber
            selectedWorldFlow.value = world
        }
        AppUiState(
            profile = profile,
            levelProgress = progressMap,
            leaderboard = board,
            selectedWorld = selectedWorld,
            canClaimDailyReward = repository.canClaimDailyReward(profile),
            nextDailyDay = repository.nextClaimDayNumber(profile),
            recentlyClaimedReward = claimed,
            statusBanner = statusBannerFlow.value
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
    }

    fun selectWorld(worldNumber: Int) {
        selectedWorldFlow.value = worldNumber.coerceIn(1, 10)
    }

    fun toggleSound() {
        viewModelScope.launch {
            val enabled = repository.toggleSound()
            soundManager.enabled = enabled
            if (enabled) soundManager.playPop(1)
        }
    }

    fun claimDailyReward() {
        viewModelScope.launch {
            val result: DailyClaimResult = repository.claimDailyReward()
            if (result.claimed && result.reward != null) {
                soundManager.playRewardClaim()
                recentlyClaimedFlow.value = result.reward
            }
        }
    }

    fun dismissClaimedRewardDialog() {
        recentlyClaimedFlow.value = null
    }

    fun updatePlayerIdentity(name: String, avatarIndex: Int) {
        viewModelScope.launch {
            repository.updatePlayerIdentity(name, avatarIndex)
        }
    }

    fun purchaseBooster(type: BoosterType, cost: Int) {
        viewModelScope.launch {
            val ok = repository.purchaseBoosterWithCoins(type, cost)
            if (ok) {
                soundManager.playRewardClaim()
            }
        }
    }
}
