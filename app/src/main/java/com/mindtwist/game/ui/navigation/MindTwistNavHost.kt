package com.mindtwist.game.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mindtwist.game.data.model.UserProgress
import com.mindtwist.game.di.AppContainer
import com.mindtwist.game.ui.screens.game.GameScreen
import com.mindtwist.game.ui.screens.game.GameViewModel
import com.mindtwist.game.ui.screens.home.HomeScreen
import com.mindtwist.game.ui.screens.levels.LevelSelectScreen
import com.mindtwist.game.ui.screens.settings.SettingsScreen
import com.mindtwist.game.ui.screens.store.StoreScreen

object Routes {
    const val HOME = "home"
    const val GAME = "game/{levelId}"
    const val LEVELS = "levels"
    const val SETTINGS = "settings"
    const val STORE = "store"

    fun game(levelId: Int = -1): String = "game/$levelId"
}

@Composable
fun MindTwistNavHost(appContainer: AppContainer) {
    val navController = rememberNavController()
    val progress by appContainer.progressRepository.progressFlow
        .collectAsStateWithLifecycle(initialValue = UserProgress())

    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                currentLevelId = progress.currentLevelId,
                bulbs = progress.bulbs,
                onPlayClick = { navController.navigate(Routes.game(-1)) },
                onLevelsClick = { navController.navigate(Routes.LEVELS) },
                onSettingsClick = { navController.navigate(Routes.SETTINGS) }
            )
        }

        composable(
            route = Routes.GAME,
            arguments = listOf(navArgument(GameViewModel.ARG_LEVEL_ID) {
                type = NavType.IntType
                defaultValue = -1
            })
        ) {
            val gameViewModel: GameViewModel = viewModel(
                factory = GameViewModel.factory(
                    puzzleRepository = appContainer.puzzleRepository,
                    progressRepository = appContainer.progressRepository,
                    handlerRegistry = appContainer.handlerRegistry,
                    adsService = appContainer.adsService,
                    soundHapticsManager = appContainer.soundHapticsManager
                )
            )
            GameScreen(
                viewModel = gameViewModel,
                onNavigateHome = { navController.popBackStack(Routes.HOME, inclusive = false) },
                onNavigateLevels = {
                    navController.navigate(Routes.LEVELS) {
                        popUpTo(Routes.HOME)
                    }
                },
                onNavigateSettings = { navController.navigate(Routes.SETTINGS) },
                onNavigateStore = { navController.navigate(Routes.STORE) }
            )
        }

        composable(Routes.LEVELS) {
            val puzzles = remember { appContainer.puzzleRepository.getPuzzles() }
            LevelSelectScreen(
                puzzles = puzzles,
                progress = progress,
                onSelectLevel = { levelId ->
                    navController.navigate(Routes.game(levelId)) {
                        popUpTo(Routes.HOME)
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                progress = progress,
                progressRepository = appContainer.progressRepository,
                billingService = appContainer.billingService,
                onOpenStore = { navController.navigate(Routes.STORE) },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.STORE) {
            StoreScreen(
                billingService = appContainer.billingService,
                progress = progress,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
