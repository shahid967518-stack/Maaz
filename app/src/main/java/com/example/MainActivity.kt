package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.CandyBlastDatabase
import com.example.data.local.GameRepository
import com.example.game.SoundEffectsManager
import com.example.ui.AppViewModel
import com.example.ui.GamePlayViewModel
import com.example.ui.screens.AdventureMapScreen
import com.example.ui.screens.DailyRewardsScreen
import com.example.ui.screens.GameBoardScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.theme.CandyBlastTheme

const val ROUTE_ADVENTURE = "adventure"
const val ROUTE_REWARDS = "rewards"
const val ROUTE_LEADERBOARD = "leaderboard"
const val ROUTE_PLAY = "play/{levelNumber}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = CandyBlastDatabase.getInstance(applicationContext)
        val repository = GameRepository(db.candyBlastDao())
        val soundManager = SoundEffectsManager()

        setContent {
            CandyBlastTheme {
                CandyBlastApp(
                    repository = repository,
                    soundManager = soundManager
                )
            }
        }
    }
}

@Composable
private fun CandyBlastApp(
    repository: GameRepository,
    soundManager: SoundEffectsManager
) {
    val appFactory = remember(repository, soundManager) {
        viewModelFactory {
            initializer { AppViewModel(repository, soundManager) }
        }
    }
    val appViewModel: AppViewModel = viewModel(factory = appFactory)
    val uiState by appViewModel.uiState.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_ADVENTURE
    val showBottomBar = currentRoute in setOf(ROUTE_ADVENTURE, ROUTE_REWARDS, ROUTE_LEADERBOARD)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == ROUTE_ADVENTURE,
                        onClick = {
                            navController.navigate(ROUTE_ADVENTURE) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == ROUTE_ADVENTURE) Icons.Rounded.Map else Icons.Outlined.Map,
                                contentDescription = stringResource(R.string.nav_adventure)
                            )
                        },
                        label = { Text(stringResource(R.string.nav_adventure)) },
                        modifier = Modifier.testTag("nav_tab_adventure")
                    )

                    NavigationBarItem(
                        selected = currentRoute == ROUTE_REWARDS,
                        onClick = {
                            navController.navigate(ROUTE_REWARDS) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (uiState.canClaimDailyReward) {
                                        Badge()
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (currentRoute == ROUTE_REWARDS) Icons.Rounded.CardGiftcard else Icons.Outlined.CardGiftcard,
                                    contentDescription = stringResource(R.string.nav_rewards)
                                )
                            }
                        },
                        label = { Text(stringResource(R.string.nav_rewards)) },
                        modifier = Modifier.testTag("nav_tab_rewards")
                    )

                    NavigationBarItem(
                        selected = currentRoute == ROUTE_LEADERBOARD,
                        onClick = {
                            navController.navigate(ROUTE_LEADERBOARD) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == ROUTE_LEADERBOARD) Icons.Rounded.EmojiEvents else Icons.Outlined.EmojiEvents,
                                contentDescription = stringResource(R.string.nav_leaderboard)
                            )
                        },
                        label = { Text(stringResource(R.string.nav_leaderboard)) },
                        modifier = Modifier.testTag("nav_tab_leaderboard")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = ROUTE_ADVENTURE
            ) {
                composable(ROUTE_ADVENTURE) {
                    AdventureMapScreen(
                        uiState = uiState,
                        onSelectWorld = { appViewModel.selectWorld(it) },
                        onPlayLevel = { level ->
                            navController.navigate("play/$level")
                        },
                        onToggleSound = { appViewModel.toggleSound() },
                        onBuyBooster = { type, cost -> appViewModel.purchaseBooster(type, cost) }
                    )
                }

                composable(ROUTE_REWARDS) {
                    DailyRewardsScreen(
                        uiState = uiState,
                        onClaimReward = { appViewModel.claimDailyReward() },
                        onDismissCelebration = { appViewModel.dismissClaimedRewardDialog() }
                    )
                }

                composable(ROUTE_LEADERBOARD) {
                    LeaderboardScreen(
                        uiState = uiState,
                        onUpdateIdentity = { name, avatar ->
                            appViewModel.updatePlayerIdentity(name, avatar)
                        }
                    )
                }

                composable(
                    route = ROUTE_PLAY,
                    arguments = listOf(navArgument("levelNumber") { type = NavType.IntType })
                ) { entry ->
                    val levelNum = entry.arguments?.getInt("levelNumber") ?: 1
                    val playFactory = remember(levelNum, repository, soundManager) {
                        viewModelFactory {
                            initializer { GamePlayViewModel(levelNum, repository, soundManager) }
                        }
                    }
                    val gameViewModel: GamePlayViewModel = viewModel(
                        key = "level_$levelNum",
                        factory = playFactory
                    )
                    GameBoardScreen(
                        viewModel = gameViewModel,
                        profile = uiState.profile,
                        onToggleSound = { appViewModel.toggleSound() },
                        onNavigateBack = { navController.popBackStack() },
                        onPlayNextLevel = { nextLevel ->
                            navController.navigate("play/$nextLevel") {
                                popUpTo(ROUTE_ADVENTURE) { inclusive = false }
                            }
                        }
                    )
                }
            }
        }
    }
}
