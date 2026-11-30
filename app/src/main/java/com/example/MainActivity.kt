package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.arkanoid.ui.ArkanoidGameScreen
import com.example.dinorun.ui.DinoGameScreen
import com.example.menu.ui.GameSelectorScreen
import com.example.menu.ui.RoadmapScreen
import com.example.platformer.ui.SuperPixieGameScreen
import com.example.raptor.ui.RaptorGameScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
    @Serializable
    data object Menu : AppRoute

    @Serializable
    data object DinoRun : AppRoute

    @Serializable
    data object Raptor : AppRoute

    @Serializable
    data object Arkanoid : AppRoute

    @Serializable
    data object SuperPixie : AppRoute

    @Serializable
    data object Roadmap : AppRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Black
                ) {
                    PixieApp()
                }
            }
        }
    }
}

@Composable
fun PixieApp(
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = AppRoute.Menu,
        enterTransition = { fadeIn(animationSpec = tween(220)) },
        exitTransition = { fadeOut(animationSpec = tween(220)) },
        popEnterTransition = { fadeIn(animationSpec = tween(220)) },
        popExitTransition = { fadeOut(animationSpec = tween(220)) }
    ) {
        registerMenuAndRoadmapRoutes(navController)
        registerGameRoutes(navController)
    }
}

private fun NavGraphBuilder.registerMenuAndRoadmapRoutes(
    navController: NavHostController
) {
    composable<AppRoute.Menu> {
        GameSelectorScreen(
            onLaunchDinorun = { navController.navigateSingleTop(AppRoute.DinoRun) },
            onLaunchRaptor = { navController.navigateSingleTop(AppRoute.Raptor) },
            onLaunchArkanoid = { navController.navigateSingleTop(AppRoute.Arkanoid) },
            onLaunchSuperPixie = { navController.navigateSingleTop(AppRoute.SuperPixie) },
            onOpenRoadmap = { navController.navigateSingleTop(AppRoute.Roadmap) }
        )
    }
    composable<AppRoute.Roadmap> {
        RoadmapScreen(
            onBack = { navController.returnToMenu() },
            onLaunchGame = { gameId -> navController.launchGameById(gameId) }
        )
    }
}

private fun NavGraphBuilder.registerGameRoutes(
    navController: NavHostController
) {
    composable<AppRoute.DinoRun> {
        DinoGameScreen(onExitToMenu = { navController.returnToMenu() })
    }
    composable<AppRoute.Raptor> {
        RaptorGameScreen(onExitToMenu = { navController.returnToMenu() })
    }
    composable<AppRoute.Arkanoid> {
        ArkanoidGameScreen(onExitToMenu = { navController.returnToMenu() })
    }
    composable<AppRoute.SuperPixie> {
        SuperPixieGameScreen(onExitToMenu = { navController.returnToMenu() })
    }
}

private fun NavHostController.navigateSingleTop(route: AppRoute) {
    navigate(route) {
        launchSingleTop = true
    }
}

private fun NavHostController.returnToMenu() {
    popBackStack<AppRoute.Menu>(inclusive = false)
}

private fun NavHostController.launchGameById(gameId: String) {
    val route = when (gameId) {
        "dinorun" -> AppRoute.DinoRun
        "raptor" -> AppRoute.Raptor
        "arkanoid" -> AppRoute.Arkanoid
        "superpixie" -> AppRoute.SuperPixie
        else -> null
    } ?: return

    navigate(route) {
        popUpTo<AppRoute.Menu> { inclusive = false }
        launchSingleTop = true
    }
}
