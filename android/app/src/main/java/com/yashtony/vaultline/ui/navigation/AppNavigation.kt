package com.yashtony.vaultline.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.yashtony.vaultline.ui.screen.DashboardScreen
import com.yashtony.vaultline.ui.screen.LoginScreen
import com.yashtony.vaultline.ui.screen.TransferScreen
import com.yashtony.vaultline.ui.viewmodel.AuthViewModel

object Routes {
    const val LOGIN     = "login"
    const val DASHBOARD = "dashboard"
    const val TRANSFER  = "transfer"
}

@Composable
fun AppNavigation() {
    val nav = rememberNavController()
    val authVm: AuthViewModel = hiltViewModel()
    val authState by authVm.state.collectAsState()

    val startDestination = if (authState.signedIn) Routes.DASHBOARD else Routes.LOGIN

    NavHost(navController = nav, startDestination = startDestination) {

        composable(Routes.LOGIN) {
            LoginScreen(onAuthenticated = {
                nav.navigate(Routes.DASHBOARD) {
                    popUpTo(Routes.LOGIN) { inclusive = true }
                }
            })
        }

        composable(Routes.DASHBOARD) {
            DashboardScreen(
                onTransfer  = { nav.navigate(Routes.TRANSFER) },
                onSignedOut = {
                    nav.navigate(Routes.LOGIN) {
                        popUpTo(Routes.DASHBOARD) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.TRANSFER) {
            TransferScreen(
                onDone = { nav.popBackStack() },
                onBack = { nav.popBackStack() }
            )
        }
    }
}
