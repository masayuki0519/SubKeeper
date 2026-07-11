package com.subkeeper.app.ui.navigation

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.subkeeper.app.ui.edit.SubscriptionEditScreen
import com.subkeeper.app.ui.list.SubscriptionListScreen
import com.subkeeper.app.ui.select.ServiceSelectionScreen

@Composable
fun SubKeeperNavHost(navController: NavHostController) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        (context as? Activity)?.intent?.let { navController.handleDeepLink(it) }
    }

    NavHost(navController = navController, startDestination = Screen.LIST) {
        composable(Screen.LIST) {
            SubscriptionListScreen(
                onAddClick = { navController.navigate(Screen.SELECT_SERVICE) },
                onItemClick = { id -> navController.navigate(Screen.editRoute(id)) },
            )
        }
        composable(Screen.SELECT_SERVICE) {
            ServiceSelectionScreen(
                onBackClick = { navController.popBackStack() },
                onServiceChosen = {
                    navController.navigate(Screen.editRoute()) {
                        popUpTo(Screen.SELECT_SERVICE) { inclusive = true }
                    }
                },
            )
        }
        composable(
            route = Screen.EDIT_ROUTE,
            arguments = listOf<NamedNavArgument>(
                navArgument(Screen.EDIT_ARG_ID) {
                    type = NavType.LongType
                    defaultValue = Screen.NEW_SUBSCRIPTION_ID
                },
            ),
            deepLinks = listOf(navDeepLink { uriPattern = Screen.EDIT_DEEP_LINK_PATTERN }),
        ) {
            SubscriptionEditScreen(
                onBackClick = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
            )
        }
    }
}
