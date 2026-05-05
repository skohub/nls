package dev.nls.watch.ui.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.wearable.Wearable
import dev.nls.watch.data.AppDatabase
import dev.nls.watch.data.NotificationEntry
import dev.nls.watch.shared.MessagePaths
import dev.nls.watch.shared.ReplyRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.Json

class DetailViewModel(
    application: Application,
    private val notificationId: String,
) : AndroidViewModel(application) {

    private val dao = AppDatabase.getInstance(application).notificationDao()

    private val _entry = MutableStateFlow<NotificationEntry?>(null)
    val entry: StateFlow<NotificationEntry?> = _entry.asStateFlow()

    private val _replyState = MutableStateFlow<ReplyState>(ReplyState.Idle)
    val replyState: StateFlow<ReplyState> = _replyState.asStateFlow()

    init {
        viewModelScope.launch {
            _entry.value = dao.getById(notificationId)
        }
    }

    fun sendReply(text: String) {
        _replyState.value = ReplyState.Sending
        viewModelScope.launch {
            try {
                val request = ReplyRequest(id = notificationId, replyText = text)
                val bytes = Json.encodeToString(ReplyRequest.serializer(), request).toByteArray()
                val nodeId = resolvePhoneNodeId()
                Wearable.getMessageClient(getApplication<Application>())
                    .sendMessage(nodeId, MessagePaths.NOTIFICATION_REPLY, bytes)
                    .await()
                _replyState.value = ReplyState.Sent
            } catch (_: Exception) {
                _replyState.value = ReplyState.Error
            }
        }
    }

    private suspend fun resolvePhoneNodeId(): String {
        val nodes = Wearable.getNodeClient(getApplication<Application>())
            .connectedNodes.await()
        return nodes.firstOrNull()?.id
            ?: throw IllegalStateException("No connected phone node")
    }
}

sealed class ReplyState {
    data object Idle : ReplyState()
    data object Sending : ReplyState()
    data object Sent : ReplyState()
    data object Error : ReplyState()
}
