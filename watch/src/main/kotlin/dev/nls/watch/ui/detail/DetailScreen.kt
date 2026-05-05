package dev.nls.watch.ui.detail

import android.app.Activity
import android.app.RemoteInput
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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
    val listState = rememberScalingLazyListState()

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
        ) {
            item {
                Text(
                    text = "${currentEntry.appLabel} · ${formatRelativeTime(currentEntry.timestamp)}",
                    style = MaterialTheme.typography.caption1,
                    color = MaterialTheme.colors.onSurfaceVariant,
                )
            }
            item {
                Text(
                    text = currentEntry.title,
                    style = MaterialTheme.typography.title2,
                )
            }
            item {
                Text(
                    text = currentEntry.body,
                    style = MaterialTheme.typography.body1,
                )
            }
            if (currentEntry.hasReplyAction && !currentEntry.replied && !currentEntry.replyExpired) {
                item {
                    when (replyState) {
                        is ReplyState.Idle -> {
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
                                label = { Text("Reply") },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ChipDefaults.primaryChipColors(),
                            )
                        }
                        is ReplyState.Sending -> {
                            Chip(
                                onClick = {},
                                label = { Text("Sending...") },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = false,
                            )
                        }
                        is ReplyState.Sent -> {
                            Chip(
                                onClick = {},
                                label = { Text("Sent") },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = false,
                            )
                        }
                        is ReplyState.Error -> {
                            Chip(
                                onClick = {},
                                label = { Text("Failed to send") },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = false,
                            )
                        }
                    }
                }
            }
            if (currentEntry.replied) {
                item {
                    Text(
                        text = "Replied",
                        style = MaterialTheme.typography.caption1,
                        color = MaterialTheme.colors.primary,
                    )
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
