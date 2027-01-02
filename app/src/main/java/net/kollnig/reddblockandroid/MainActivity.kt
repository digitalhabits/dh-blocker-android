package net.kollnig.reddblockandroid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import net.kollnig.reddblockandroid.ui.screen.CreateScheduleScreen
import net.kollnig.reddblockandroid.ui.screen.FrictionGateScreen
import net.kollnig.reddblockandroid.ui.screen.HomeScreen
import net.kollnig.reddblockandroid.ui.screen.OpeningSettingsScreen
import net.kollnig.reddblockandroid.ui.theme.ReDDBlockAndroidTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ReDDBlockAndroidTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    // State for friction gate callbacks
    var pendingFrictionAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var frictionWordCount by remember { mutableIntStateOf(15) }

    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(
                onEditPause = { navController.navigate("opening_pause") },
                onCreateSchedule = { navController.navigate("create_schedule") },
                onEditSchedule = { schedule ->
                    navController.navigate("edit_schedule/${schedule.id}")
                },
                onFrictionGateRequired = { wordCount, onPassed ->
                    frictionWordCount = wordCount
                    pendingFrictionAction = onPassed
                    navController.navigate("friction_gate")
                }
            )
        }

        composable("opening_pause") {
            OpeningSettingsScreen(onBack = { navController.popBackStack() })
        }

        composable("create_schedule") {
            CreateScheduleScreen(
                scheduleId = null,
                onBackPressed = { navController.popBackStack() },
                onSaveComplete = { navController.popBackStack() },
                onFrictionGateRequired = { wordCount, onPassed ->
                    frictionWordCount = wordCount
                    pendingFrictionAction = onPassed
                    navController.navigate("friction_gate")
                }
            )
        }

        composable(
            "edit_schedule/{scheduleId}",
            arguments = listOf(navArgument("scheduleId") { type = NavType.StringType })
        ) { backStackEntry ->
            CreateScheduleScreen(
                scheduleId = backStackEntry.arguments?.getString("scheduleId"),
                onBackPressed = { navController.popBackStack() },
                onSaveComplete = { navController.popBackStack() },
                onFrictionGateRequired = { wordCount, onPassed ->
                    frictionWordCount = wordCount
                    pendingFrictionAction = onPassed
                    navController.navigate("friction_gate")
                }
            )
        }

        composable("friction_gate") { backStackEntry ->
            // A stricter follow-up gate must start with fresh word progress.
            key(backStackEntry.id) {
                FrictionGateScreen(
                    wordCount = frictionWordCount,
                    onPassed = {
                        val completedAction = pendingFrictionAction
                        pendingFrictionAction = null
                        navController.popBackStack()
                        completedAction?.invoke()
                    },
                    onBackPressed = {
                        pendingFrictionAction = null
                        navController.popBackStack()
                    }
                )
            }
        }

    }
}
