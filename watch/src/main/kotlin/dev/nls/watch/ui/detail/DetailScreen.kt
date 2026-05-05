package dev.nls.watch.ui.detail

import android.app.Activity
import android.app.RemoteInput
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.input.RemoteInputIntentHelper
import dev.nls.watch.ui.log.AppIcon
import dev.nls.watch.ui.log.formatRelativeTime

private const val REPLY_KEY = "reply_text"

@Composable
fun DetailScreen(
    notificationId: String,
    viewModel: DetailViewModel = viewModel(
        factory = DetailViewModelFactory(notificationId),
    ),
) {
    val entry by viewModel.entry.collectAsStateWithLifecycle()
    val replyState by viewModel.replyState.collectAsStateWithLifecycle()
    val listState = rememberScalingLazyListState(initialCenterItemIndex = 0)

    val replyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val results = RemoteInput.getResultsFromIntent(result.data!!)
            val replyText = results?.getCharSequence(REPLY_KEY)?.toString()
            if (!replyText.isNullOrBlank()) {
                viewModel.sendReply(replyText)
            }
        }
    }

    val currentEntry = entry ?: return

    Scaffold(
        timeText = { TimeText() },
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) },
    ) {
        ScalingLazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(top = 24.dp, bottom = 16.dp),
            autoCentering = null,
        ) {
            // App icon
            item {
                AppIcon(
                    appLabel = currentEntry.appLabel,
                    iconBytes = currentEntry.iconBytes,
                    size = 36,
                )
            }

            // App name + time
            item {
                Text(
                    text = "${currentEntry.appLabel} · ${formatRelativeTime(currentEntry.timestamp)}",
                    style = MaterialTheme.typography.body2,
                    color = MaterialTheme.colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            // Title
            item {
                Text(
                    text = currentEntry.title,
                    style = MaterialTheme.typography.title3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 4.dp),
                )
            }

            // Body
            item {
                Text(
                    text = currentEntry.body,
                    style = MaterialTheme.typography.body2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                )
            }

            // Spacer before reply section
            item {
                Spacer(modifier = Modifier.height(6.dp))
            }

            // Reply section
            if (!currentEntry.replyExpired) {
                if (replyState is ReplyState.Sending) {
                    item {
                        Text(
                            text = "Sending...",
                            style = MaterialTheme.typography.caption1,
                            color = MaterialTheme.colors.onSurfaceVariant,
                        )
                    }
                } else {
                    if (replyState is ReplyState.Sent || currentEntry.replied) {
                        item {
                            Text(
                                text = "Replied",
                                style = MaterialTheme.typography.caption1,
                                color = MaterialTheme.colors.primary,
                            )
                        }
                    }
                    if (replyState is ReplyState.Error) {
                        item {
                            Text(
                                text = "Failed to send",
                                style = MaterialTheme.typography.caption1,
                                color = MaterialTheme.colors.error,
                            )
                        }
                    }
                    item {
                        Chip(
                            onClick = {
                                val remoteInput = RemoteInput.Builder(REPLY_KEY)
                                    .setLabel("Reply")
                                    .build()
                                val intent = RemoteInputIntentHelper.createActionRemoteInputIntent()
                                RemoteInputIntentHelper.putRemoteInputsExtra(
                                    intent,
                                    listOf(remoteInput)
                                )
                                replyLauncher.launch(intent)
                            },
                            label = {
                                Text(
                                    text = "Reply",
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center,
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 36.dp),
                            colors = ChipDefaults.primaryChipColors(),
                        )
                    }
                }
            }
            if (currentEntry.replyExpired) {
                item {
                    Text(
                        text = "Reply window expired",
                        style = MaterialTheme.typography.caption1,
                        color = MaterialTheme.colors.error,
                    )
                }
            }
        }
    }
}
