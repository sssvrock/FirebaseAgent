package com.vinodsakala.firebaseagent

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.vinodsakala.firebaseagent.core.theme.NexusAITheme
import com.vinodsakala.firebaseagent.presentation.auth.AuthViewModel
import com.vinodsakala.firebaseagent.presentation.auth.LoginScreen
import com.vinodsakala.firebaseagent.presentation.auth.RegisterScreen
import com.vinodsakala.firebaseagent.presentation.dashboard.DashboardScreen
import com.vinodsakala.firebaseagent.presentation.dashboard.DashboardViewModel
import com.vinodsakala.firebaseagent.presentation.splash.SplashScreen
import com.vinodsakala.firebaseagent.presentation.travel.TravelAdvisorScreen
import com.vinodsakala.firebaseagent.presentation.travel.TravelAdvisorViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NexusAITheme {
                val navController = rememberNavController()
                val authViewModel: AuthViewModel = hiltViewModel()

                NavHost(
                    navController = navController, startDestination = "splash",
                    enterTransition = {
                        slideInHorizontally(
                            initialOffsetX = { fullWidth -> fullWidth }, // enters from RIGHT
                            animationSpec = tween(300)
                        )
                    },
                    exitTransition = {
                        slideOutHorizontally(
                            targetOffsetX = { fullWidth -> -fullWidth }, // exits to LEFT
                            animationSpec = tween(300)
                        )
                    },
                    popEnterTransition = {
                        slideInHorizontally(
                            initialOffsetX = { fullWidth -> fullWidth }, // enters from RIGHT on back too
                            animationSpec = tween(300)
                        )
                    },
                    popExitTransition = {
                        slideOutHorizontally(
                            targetOffsetX = { fullWidth -> -fullWidth }, // exits to LEFT on back too
                            animationSpec = tween(300)
                        )
                    }
                ){
                    composable("splash") {
                        SplashScreen(
                            isLoggedIn = authViewModel.isUserLoggedIn(),
                            onNavigateNext = { loggedIn ->
                                val target = if (loggedIn) "dashboard" else "login"
                                navController.navigate(target) {
                                    popUpTo("splash") { inclusive = true }
                                }
                            }
                        )
                    }
                    composable("login") {
                        LoginScreen(
                            viewModel = authViewModel,
                            onNavigateToRegister = { navController.navigate("register") },
                            onLoginSuccess = {
                                navController.navigate("dashboard") {
                                    popUpTo("login") { inclusive = true }
                                }
                            }
                        )
                    }
                    composable("register") {
                        RegisterScreen(
                            viewModel = authViewModel,
                            onNavigateToLogin = { navController.popBackStack() },
                            onRegisterSuccess = {
                                navController.navigate("dashboard") {
                                    popUpTo("login") { inclusive = true }
                                }
                            }
                        )
                    }
                    composable("dashboard") {
                        val dashboardViewModel: DashboardViewModel = hiltViewModel()
                        DashboardScreen(
                            viewModel = dashboardViewModel,
                            onOpenTravelAdvisor = { navController.navigate("travel_advisor") },
                            onSignOut = {
                                authViewModel.signOut()
                                navController.navigate("login") {
                                    popUpTo("dashboard") { inclusive = true }
                                }
                            }
                        )
                    }
                    composable("travel_advisor") {
                        val travelViewModel: TravelAdvisorViewModel = hiltViewModel()
                        TravelAdvisorScreen(
                            viewModel = travelViewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}