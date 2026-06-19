package com.tecsup.autocareparking.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tecsup.autocareparking.data.repository.AutoRepository
import com.tecsup.autocareparking.ui.screens.AssistantScreen
import com.tecsup.autocareparking.ui.screens.CarSetupScreen
import com.tecsup.autocareparking.ui.screens.ExpensesScreen
import com.tecsup.autocareparking.ui.screens.HomeScreen
import com.tecsup.autocareparking.ui.screens.LogDetailScreen
import com.tecsup.autocareparking.ui.screens.LogFormScreen
import com.tecsup.autocareparking.ui.screens.RoutesScreen
import com.tecsup.autocareparking.viewmodel.AssistantViewModel
import com.tecsup.autocareparking.viewmodel.AutoViewModelFactory
import com.tecsup.autocareparking.viewmodel.CarSetupViewModel
import com.tecsup.autocareparking.viewmodel.ExpensesViewModel
import com.tecsup.autocareparking.viewmodel.HomeViewModel
import com.tecsup.autocareparking.viewmodel.LogDetailViewModel
import com.tecsup.autocareparking.viewmodel.LogFormViewModel
import com.tecsup.autocareparking.viewmodel.RoutesViewModel

private object Routes {
    const val SETUP = "setup"
    const val HOME = "home"
    const val EXPENSES = "expenses"
    const val ASSISTANT = "assistant"
    const val ROUTES = "routes"
    const val DETAIL = "detail/{logId}"
    const val FORM = "form?logId={logId}"
}

private data class HudItem(
    val route: String,
    val label: String,
    val icon: @Composable () -> Unit
)

private val hudItems = listOf(
    HudItem(Routes.HOME, "Inicio") { Icon(Icons.Default.Home, contentDescription = null) },
    HudItem(Routes.EXPENSES, "Gastos") { Icon(Icons.Default.Paid, contentDescription = null) },
    HudItem(Routes.ASSISTANT, "Asistente") { Icon(Icons.Default.Chat, contentDescription = null) },
    HudItem(Routes.ROUTES, "Rutas") { Icon(Icons.Default.Map, contentDescription = null) }
)

@Composable
fun AutoCareNavHost(repository: AutoRepository) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showHud = currentRoute in hudItems.map { it.route }

    Scaffold(
        bottomBar = {
            if (showHud) {
                NavigationBar {
                    hudItems.forEach { item ->
                        NavigationBarItem(
                            selected = backStackEntry?.destination.isTopLevelRoute(item.route),
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = item.icon,
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        }
    ) { outerPadding ->
        NavHost(
            navController = navController,
            startDestination = if (repository.getCarModel().isBlank()) Routes.SETUP else Routes.HOME,
            modifier = Modifier.padding(outerPadding)
        ) {
            composable(Routes.SETUP) {
                val viewModel: CarSetupViewModel = viewModel(
                    factory = AutoViewModelFactory(repository)
                )
                CarSetupScreen(
                    viewModel = viewModel,
                    onSaved = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.SETUP) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Routes.HOME) {
                val viewModel: HomeViewModel = viewModel(
                    factory = AutoViewModelFactory(repository)
                )
                HomeScreen(
                    viewModel = viewModel,
                    onOpenLog = { logId -> navController.navigate("detail/$logId") },
                    onEditCar = { navController.navigate(Routes.SETUP) },
                    onLogout = {
                        viewModel.logout()
                        navController.navigate(Routes.SETUP) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Routes.EXPENSES) {
                val viewModel: ExpensesViewModel = viewModel(
                    factory = AutoViewModelFactory(repository)
                )
                ExpensesScreen(
                    viewModel = viewModel,
                    onCreateLog = { navController.navigate("form") },
                    onOpenLog = { logId -> navController.navigate("detail/$logId") }
                )
            }

            composable(Routes.ASSISTANT) {
                val viewModel: AssistantViewModel = viewModel(
                    factory = AutoViewModelFactory(repository)
                )
                AssistantScreen(viewModel = viewModel)
            }

            composable(Routes.ROUTES) {
                val viewModel: RoutesViewModel = viewModel(
                    factory = AutoViewModelFactory(repository)
                )
                RoutesScreen(viewModel = viewModel)
            }

            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument("logId") { type = NavType.LongType })
            ) { entry ->
                val logId = entry.arguments?.getLong("logId") ?: 0L
                val viewModel: LogDetailViewModel = viewModel(
                    key = "detail-$logId",
                    factory = AutoViewModelFactory(repository, logId)
                )
                LogDetailScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate("form?logId=$id") }
                )
            }

            composable(
                route = Routes.FORM,
                arguments = listOf(
                    navArgument("logId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) { entry ->
                val rawLogId = entry.arguments?.getLong("logId") ?: -1L
                val logId = rawLogId.takeIf { it > 0 }
                val viewModel: LogFormViewModel = viewModel(
                    key = "form-${logId ?: "new"}",
                    factory = AutoViewModelFactory(repository, logId)
                )
                LogFormScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onSaved = { savedId ->
                        navController.navigate("detail/$savedId") {
                            popUpTo(Routes.EXPENSES)
                        }
                    }
                )
            }
        }
    }
}

private fun NavDestination?.isTopLevelRoute(route: String): Boolean = this?.route == route
