package dev.nls.watch

import android.app.Application
import android.util.Log
import dev.nls.watch.data.AppDatabase
import dev.nls.watch.work.PurgeWorker

class WatchApp : Application() {

    companion object {
        private const val TAG = "WatchApp"
    }

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    override fun onCreate() {
        super.onCreate()
        PurgeWorker.enqueuePeriodicPurge(this)
        PurgeWorker.runImmediatePurge(this)
        Log.d(TAG, "WatchApp initialized")
    }
}
