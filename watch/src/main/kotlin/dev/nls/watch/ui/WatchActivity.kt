package dev.nls.watch.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import dev.nls.watch.ui.theme.WatchTheme

class WatchActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val navigateTo = intent?.getStringExtra("navigate_to")
        setContent {
            WatchTheme {
                WatchNavigation(initialRoute = navigateTo)
            }
        }
    }
}
