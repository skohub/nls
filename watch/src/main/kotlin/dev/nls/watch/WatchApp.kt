package dev.nls.watch

import android.app.Application
import dev.nls.watch.data.AppDatabase
import dev.nls.watch.work.PurgeWorker

class WatchApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    override fun onCreate() {
        super.onCreate()
        PurgeWorker.enqueuePeriodicPurge(this)
        PurgeWorker.runImmediatePurge(this)
    }
}
