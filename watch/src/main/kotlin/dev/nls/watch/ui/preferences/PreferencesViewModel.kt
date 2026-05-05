package dev.nls.watch.ui.preferences

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.nls.watch.data.AppDatabase
import dev.nls.watch.data.AppInfo
import dev.nls.watch.data.PrefsManager
import dev.nls.watch.work.PurgeWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn

class PreferencesViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getInstance(application).notificationDao()
    private val context = application.applicationContext

    private val _ttlHours = MutableStateFlow(PrefsManager.getTtlHours(context))
    val ttlHours: StateFlow<Int> = _ttlHours.asStateFlow()

    val apps: StateFlow<List<AppInfo>> = dao.observeDistinctApps()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _blockedPackages = MutableStateFlow(PrefsManager.getBlockedPackages(context))
    val blockedPackages: StateFlow<Set<String>> = _blockedPackages.asStateFlow()

    fun setTtlHours(hours: Int) {
        PrefsManager.setTtlHours(context, hours)
        _ttlHours.value = hours
        PurgeWorker.runImmediatePurge(context)
    }

    fun toggleAppBlocked(packageName: String) {
        val current = _blockedPackages.value.toMutableSet()
        if (packageName in current) current.remove(packageName) else current.add(packageName)
        PrefsManager.setBlockedPackages(context, current)
        _blockedPackages.value = current
    }
}
