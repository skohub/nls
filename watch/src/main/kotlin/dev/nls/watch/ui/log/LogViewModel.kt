package dev.nls.watch.ui.log

import android.app.Application
import android.content.SharedPreferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.nls.watch.data.AppDatabase
import dev.nls.watch.data.NotificationEntry
import dev.nls.watch.data.PrefsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class LogViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getInstance(application).notificationDao()
    private val context = application.applicationContext
    private val refreshTrigger = MutableStateFlow(0L)

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "blocked_packages") {
            refreshTrigger.value = System.currentTimeMillis()
        }
    }

    init {
        PrefsManager.prefs(context).registerOnSharedPreferenceChangeListener(prefsListener)
    }

    override fun onCleared() {
        PrefsManager.prefs(context).unregisterOnSharedPreferenceChangeListener(prefsListener)
        super.onCleared()
    }

    val notifications: StateFlow<List<NotificationEntry>> =
        combine(dao.observeAll(), refreshTrigger) { entries, _ ->
            val blocked = PrefsManager.getBlockedPackages(context)
            if (blocked.isEmpty()) entries
            else entries.filter { it.packageName !in blocked }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
