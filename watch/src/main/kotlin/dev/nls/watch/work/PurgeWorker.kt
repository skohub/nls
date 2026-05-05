package dev.nls.watch.work

import android.content.Context
import androidx.wear.tiles.TileService
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dev.nls.watch.data.AppDatabase
import dev.nls.watch.data.PrefsManager
import dev.nls.watch.tile.NotificationTileService
import java.util.concurrent.TimeUnit

class PurgeWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val dao = AppDatabase.getInstance(applicationContext).notificationDao()

        val ttlHours = PrefsManager.getTtlHours(applicationContext)
        val ttlMillis = ttlHours * 60 * 60 * 1000L
        val cutoff = System.currentTimeMillis() - ttlMillis
        val countBefore = dao.count()
        dao.deleteOlderThan(cutoff)

        // Entry cap enforcement
        val count = dao.count()
        if (count > 500) {
            dao.deleteOldest(count - 500)
        }

        if (dao.count() < countBefore) {
            TileService.getUpdater(applicationContext)
                .requestUpdate(NotificationTileService::class.java)
        }

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "nls_purge_periodic"

        fun enqueuePeriodicPurge(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .build()

            val request = PeriodicWorkRequestBuilder<PurgeWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        fun runImmediatePurge(context: Context) {
            val request = OneTimeWorkRequestBuilder<PurgeWorker>().build()
            WorkManager.getInstance(context).enqueue(request)
        }
    }
}
