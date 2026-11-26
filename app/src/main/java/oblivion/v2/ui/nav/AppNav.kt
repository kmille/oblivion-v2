package oblivion.v2.ui.nav

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import oblivion.v2.feature.dashboard.DashboardScreen
import oblivion.v2.feature.deadman.DeadmanScreen
import oblivion.v2.feature.debug.DebugScreen
import oblivion.v2.feature.guard.GuardScreen
import oblivion.v2.feature.scheduled.ScheduledWipeScreen

object Routes {
    const val DASHBOARD = "dashboard"
    const val GUARD = "guard"
    const val DEADMAN = "deadman"
    const val SCHEDULED = "scheduled"
    const val DEBUG = "debug"
}

@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = Routes.DASHBOARD,
    ) {
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                onOpenGuard = { navController.navigate(Routes.GUARD) },
                onOpenDeadman = { navController.navigate(Routes.DEADMAN) },
                onOpenScheduled = { navController.navigate(Routes.SCHEDULED) },
                onOpenDebug = { navController.navigate(Routes.DEBUG) },
            )
        }
        composable(Routes.GUARD) {
            GuardScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.DEADMAN) {
            DeadmanScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.SCHEDULED) {
            ScheduledWipeScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.DEBUG) {
            DebugScreen(
                onBack = { navController.popBackStack() },
            )
        }
    }
}
