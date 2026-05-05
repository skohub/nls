package dev.nls.watch.ui

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import dev.nls.watch.ui.detail.DetailScreen
import dev.nls.watch.ui.log.LogScreen
import dev.nls.watch.ui.onboarding.PhoneCheckScreen

object Routes {
    const val PHONE_CHECK = "phone_check"
    const val LOG = "log"
    const val DETAIL = "detail/{notificationId}"
    fun detail(id: String) = "detail/${Uri.encode(id)}"
}

@Composable
fun WatchNavigation() {
    val context = LocalContext.current
    val navController = rememberSwipeDismissableNavController()
    val startDestination = if (isPhoneCheckComplete(context)) Routes.LOG else Routes.PHONE_CHECK

    SwipeDismissableNavHost(
        navController = navController,
        startDestination = startDestination,
    ) {
        composable(Routes.PHONE_CHECK) {
            PhoneCheckScreen(onComplete = {
                markPhoneCheckComplete(context)
                navController.navigate(Routes.LOG) {
                    popUpTo(Routes.PHONE_CHECK) { inclusive = true }
                }
            })
        }
        composable(Routes.LOG) {
            LogScreen(onEntryClick = { id ->
                navController.navigate(Routes.detail(id))
            })
        }
        composable(Routes.DETAIL) { backStackEntry ->
            val notificationId = backStackEntry.arguments?.getString("notificationId")
                ?.let { Uri.decode(it) } ?: return@composable
            DetailScreen(notificationId = notificationId)
        }
    }
}

private fun isPhoneCheckComplete(context: Context): Boolean {
    return context.getSharedPreferences("nls_prefs", Context.MODE_PRIVATE)
        .getBoolean("phone_check_complete", false)
}

private fun markPhoneCheckComplete(context: Context) {
    context.getSharedPreferences("nls_prefs", Context.MODE_PRIVATE)
        .edit()
        .putBoolean("phone_check_complete", true)
        .apply()
}
