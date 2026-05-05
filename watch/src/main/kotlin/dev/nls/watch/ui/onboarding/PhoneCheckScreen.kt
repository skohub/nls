package dev.nls.watch.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.tasks.await

private sealed class PhoneCheckState {
    data object Checking : PhoneCheckState()
    data object Connected : PhoneCheckState()
    data object NotFound : PhoneCheckState()
}

@Composable
fun PhoneCheckScreen(onComplete: () -> Unit) {
    val context = LocalContext.current
    var state by remember { mutableStateOf<PhoneCheckState>(PhoneCheckState.Checking) }
    var checkTrigger by remember { mutableStateOf(0) }

    LaunchedEffect(checkTrigger) {
        state = PhoneCheckState.Checking
        state = try {
            val nodes = Wearable.getNodeClient(context).connectedNodes.await()
            if (nodes.isNotEmpty()) PhoneCheckState.Connected else PhoneCheckState.NotFound
        } catch (_: Exception) {
            PhoneCheckState.NotFound
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        when (state) {
            is PhoneCheckState.Checking -> {
                CircularProgressIndicator()
                Text(
                    text = "Checking phone...",
                    style = MaterialTheme.typography.body2,
                    textAlign = TextAlign.Center,
                )
            }
            is PhoneCheckState.Connected -> {
                Text(
                    text = "Phone connected",
                    style = MaterialTheme.typography.body1,
                    textAlign = TextAlign.Center,
                )
                Chip(
                    onClick = onComplete,
                    label = { Text("Continue") },
                    modifier = Modifier.fillMaxWidth(0.8f),
                    colors = ChipDefaults.primaryChipColors(),
                )
            }
            is PhoneCheckState.NotFound -> {
                Text(
                    text = "Phone not found.\nInstall companion app and ensure Bluetooth is on.",
                    style = MaterialTheme.typography.body2,
                    textAlign = TextAlign.Center,
                )
                Chip(
                    onClick = { checkTrigger++ },
                    label = { Text("Retry") },
                    modifier = Modifier.fillMaxWidth(0.8f),
                )
            }
        }
    }
}
