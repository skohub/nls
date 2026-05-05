package dev.nls.watch.ui.theme

import androidx.compose.runtime.Composable
import androidx.wear.compose.material.Colors
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Typography

@Composable
fun WatchTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colors = Colors(),
        typography = Typography(),
        content = content,
    )
}
