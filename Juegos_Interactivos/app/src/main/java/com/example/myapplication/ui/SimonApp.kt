package com.example.myapplication.ui

import android.app.Application
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import com.example.myapplication.ui.theme.Fog
import com.example.myapplication.ui.theme.GlowTeal
import com.example.myapplication.ui.theme.Night
import com.example.myapplication.ui.theme.NightElevated
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.myapplication.auth.SessionManager
import com.example.myapplication.ui.admin.AdminHomeScreen
import com.example.myapplication.ui.admin.AdminViewModel
import com.example.myapplication.ui.admin.UserDetailScreen
import com.example.myapplication.ui.admin.UserDetailViewModel
import com.example.myapplication.ui.admin.UserDetailViewModelFactory
import com.example.myapplication.ui.auth.AuthViewModel
import com.example.myapplication.ui.auth.LoginScreen
import com.example.myapplication.ui.auth.RegisterScreen
import com.example.myapplication.ui.home.UserHomeScreen
import com.example.myapplication.ui.home.UserHomeViewModel
import com.example.myapplication.ui.navigation.Routes
import com.example.myapplication.ui.theme.SimonTheme
import kotlinx.coroutines.launch

@Composable
fun SimonApp() {
    SimonTheme {
        val snackbarHostState = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        val navController = rememberNavController()
        val context = LocalContext.current
        val application = context.applicationContext as Application
        val sessionManager = remember { SessionManager(context) }
        val authViewModel: AuthViewModel = viewModel()
        val authState by authViewModel.uiState.collectAsStateWithLifecycle()

        val showMessage: (String) -> Unit = { message ->
            scope.launch { snackbarHostState.showSnackbar(message) }
        }

        LaunchedEffect(authState.ready) {
            if (!authState.ready) return@LaunchedEffect
            if (!sessionManager.isLoggedIn) return@LaunchedEffect
            val dest = if (sessionManager.isAdmin) Routes.ADMIN else Routes.HOME
            val current = navController.currentDestination?.route
            if (current == null || current == Routes.LOGIN) {
                navController.navigate(dest) {
                    popUpTo(Routes.LOGIN) { inclusive = true }
                }
            }
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Night,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = NightElevated,
                        contentColor = Fog,
                        actionColor = GlowTeal
                    )
                }
            }
        ) { _ ->
            NavHost(
                navController = navController,
                startDestination = Routes.LOGIN,
                enterTransition = {
                    fadeIn(tween(420)) +
                        scaleIn(initialScale = 0.86f, animationSpec = tween(480)) +
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(480)
                        )
                },
                exitTransition = {
                    fadeOut(tween(260)) + scaleOut(targetScale = 1.06f, animationSpec = tween(280))
                },
                popEnterTransition = {
                    fadeIn(tween(360)) + scaleIn(initialScale = 0.92f, animationSpec = tween(420))
                },
                popExitTransition = {
                    fadeOut(tween(260)) +
                        scaleOut(targetScale = 0.9f, animationSpec = tween(320)) +
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween(400)
                        )
                }
            ) {
                composable(Routes.LOGIN) {
                    LoginScreen(
                        viewModel = authViewModel,
                        onNavigateRegister = { navController.navigate(Routes.REGISTER) },
                        onNavigateHome = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.LOGIN) { inclusive = true }
                            }
                        },
                        onNavigateAdmin = {
                            navController.navigate(Routes.ADMIN) {
                                popUpTo(Routes.LOGIN) { inclusive = true }
                            }
                        },
                        onMessage = showMessage
                    )
                }
                composable(Routes.REGISTER) {
                    RegisterScreen(
                        viewModel = authViewModel,
                        onBack = { navController.popBackStack() },
                        onMessage = showMessage
                    )
                }
                composable(Routes.HOME) {
                    val homeVm: UserHomeViewModel = viewModel()
                    UserHomeScreen(
                        viewModel = homeVm,
                        onLoggedOut = {
                            navController.navigate(Routes.LOGIN) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                        onMessage = showMessage
                    )
                }
                composable(Routes.ADMIN) {
                    val adminVm: AdminViewModel = viewModel()
                    AdminHomeScreen(
                        viewModel = adminVm,
                        onOpenUser = { navController.navigate(Routes.userDetail(it)) },
                        onLoggedOut = {
                            navController.navigate(Routes.LOGIN) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                        onMessage = showMessage
                    )
                }
                composable(
                    route = Routes.USER_DETAIL,
                    arguments = listOf(navArgument("userId") { type = NavType.IntType })
                ) { entry ->
                    val userId = entry.arguments?.getInt("userId") ?: 0
                    val detailVm: UserDetailViewModel = viewModel(
                        factory = UserDetailViewModelFactory(application, userId)
                    )
                    UserDetailScreen(
                        viewModel = detailVm,
                        onBack = { navController.popBackStack() },
                        onMessage = showMessage
                    )
                }
            }
        }
    }
}
