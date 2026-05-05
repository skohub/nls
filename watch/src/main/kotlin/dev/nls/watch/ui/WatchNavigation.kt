package dev.nls.watch.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import dev.nls.watch.data.PrefsManager
import dev.nls.watch.ui.detail.DetailScreen
import dev.nls.watch.ui.log.LogScreen
import dev.nls.watch.ui.onboarding.PhoneCheckScreen
import dev.nls.watch.ui.preferences.PreferencesScreen

object Routes {
    const val PHONE_CHECK = "phone_check"
    const val LOG = "log"
    const val DETAIL = "detail/{notificationId}"
    const val PREFERENCES = "preferences"
    fun detail(id: String) = "detail/${Uri.encode(id)}"
}

@Composable
fun WatchNavigation(initialRoute: String? = null) {
    val context = LocalContext.current
    val navController = rememberSwipeDismissableNavController()
    val startDestination = if (PrefsManager.isPhoneCheckComplete(context)) Routes.LOG else Routes.PHONE_CHECK

    LaunchedEffect(initialRoute) {
        if (initialRoute != null && PrefsManager.isPhoneCheckComplete(context)) {
            navController.navigate(initialRoute)
        }
    }

    SwipeDismissableNavHost(
        navController = navController,
        startDestination = startDestination,
    ) {
        composable(Routes.PHONE_CHECK) {
            PhoneCheckScreen(onComplete = {
                PrefsManager.markPhoneCheckComplete(context)
                navController.navigate(Routes.LOG) {
                    popUpTo(Routes.PHONE_CHECK) { inclusive = true }
                }
            })
        }
        composable(Routes.LOG) {
            LogScreen(
                onEntryClick = { id ->
                    navController.navigate(Routes.detail(id))
                },
                onSettingsClick = {
                    navController.navigate(Routes.PREFERENCES)
                },
            )
        }
        composable(Routes.DETAIL) { backStackEntry ->
            val notificationId = backStackEntry.arguments?.getString("notificationId")
                ?.let { Uri.decode(it) } ?: return@composable
            DetailScreen(notificationId = notificationId)
        }
        composable(Routes.PREFERENCES) {
            PreferencesScreen()
        }
    }
}
