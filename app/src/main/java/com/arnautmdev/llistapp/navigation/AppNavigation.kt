package com.arnautmdev.llistapp.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.arnautmdev.llistapp.ui.screens.AccountScreen
import com.arnautmdev.llistapp.ui.screens.AuthScreen
import com.arnautmdev.llistapp.ui.screens.HomeScreen
import com.arnautmdev.llistapp.ui.screens.ListDetailsScreen
import com.arnautmdev.llistapp.ui.screens.NewListScreen
import com.arnautmdev.llistapp.ui.screens.OnboardingScreen
import com.arnautmdev.llistapp.ui.screens.SearchScreen
import com.arnautmdev.llistapp.ui.viewmodel.AuthUiState
import com.arnautmdev.llistapp.ui.viewmodel.AuthViewModel
import com.arnautmdev.llistapp.ui.viewmodel.ListViewModel
import com.arnautmdev.llistapp.ui.viewmodel.SettingsViewModel

object Screen {
    const val Onboarding = "onboarding"
    const val Auth = "auth"
    const val Home = "home"
    const val ListDetails = "list_details/{listId}"
    const val NewList = "new_list"
    const val Search = "search"
    const val Account = "account"

    fun listDetailsRoute(listId: String) = "list_details/$listId"
}

@Composable
fun AppNavHost(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    listViewModel: ListViewModel,
    settingsViewModel: SettingsViewModel,
    webClientId: String
) {
    val authState by authViewModel.uiState.collectAsState()
    val onboardingCompleted by settingsViewModel.onboardingCompleted.collectAsState()
    val currentUser = authViewModel.currentUser
    val isAuthenticated = currentUser != null || authState is AuthUiState.Success

    // Wait for local onboarding preference to load when unauthenticated to avoid screen flash
    if (!isAuthenticated && onboardingCompleted == null) {
        return
    }

    val startDestination = when {
        isAuthenticated -> Screen.Home
        onboardingCompleted == true -> Screen.Auth
        else -> Screen.Onboarding
    }

    LaunchedEffect(authState, onboardingCompleted) {
        if (!isAuthenticated && onboardingCompleted != null) {
            val target = if (onboardingCompleted == true) Screen.Auth else Screen.Onboarding
            val currentRoute = navController.currentBackStackEntry?.destination?.route
            if (currentRoute != null && currentRoute != Screen.Auth && currentRoute != Screen.Onboarding) {
                navController.navigate(target) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Onboarding) {
            OnboardingScreen(
                onFinish = {
                    settingsViewModel.setOnboardingCompleted(true)
                    navController.navigate(Screen.Auth) {
                        popUpTo(Screen.Onboarding) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Auth) {
            AuthScreen(
                authViewModel = authViewModel,
                onAuthSuccess = {
                    navController.navigate(Screen.Home) {
                        popUpTo(Screen.Auth) { inclusive = true }
                    }
                },
                webClientId = webClientId
            )
        }

        composable(Screen.Home) {
            HomeScreen(
                listViewModel = listViewModel,
                onOpenList = { listId ->
                    navController.navigate(Screen.listDetailsRoute(listId))
                },
                onNavigateNewList = {
                    navController.navigate(Screen.NewList)
                },
                onNavigateBottomNav = { route ->
                    navController.navigate(route) {
                        popUpTo(Screen.Home) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }

        composable(
            route = Screen.ListDetails,
            arguments = listOf(navArgument("listId") { type = NavType.StringType })
        ) { backStackEntry ->
            val listId = backStackEntry.arguments?.getString("listId") ?: ""
            val uid = authViewModel.currentUser?.uid ?: ""
            ListDetailsScreen(
                listId = listId,
                listViewModel = listViewModel,
                onBack = { navController.popBackStack() },
                currentUserId = uid
            )
        }

        composable(Screen.NewList) {
            val uid = authViewModel.currentUser?.uid ?: ""
            NewListScreen(
                listViewModel = listViewModel,
                onBack = { navController.popBackStack() },
                onListCreated = { _ ->
                    if (!navController.popBackStack(Screen.Home, inclusive = false)) {
                        navController.navigate(Screen.Home) {
                            popUpTo(Screen.Home) { inclusive = true }
                        }
                    }
                },
                currentUserId = uid
            )
        }

        composable(Screen.Search) {
            SearchScreen(
                listViewModel = listViewModel,
                onOpenList = { listId ->
                    navController.navigate(Screen.listDetailsRoute(listId))
                },
                onNavigateBottomNav = { route ->
                    navController.navigate(route) {
                        popUpTo(Screen.Home) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }

        composable(Screen.Account) {
            AccountScreen(
                authViewModel = authViewModel,
                settingsViewModel = settingsViewModel,
                onBack = { navController.popBackStack() },
                onNavigateBottomNav = { route ->
                    navController.navigate(route) {
                        popUpTo(Screen.Home) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    }
}
