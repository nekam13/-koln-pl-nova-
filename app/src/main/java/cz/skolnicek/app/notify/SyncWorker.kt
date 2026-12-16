package cz.skolnicek.app.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import cz.skolnicek.app.SkolnicekApp

class SyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? SkolnicekApp ?: return Result.success()
        app.container.repository.load()
        app.container.syncManager.sync()
        return Result.success()
    }
}
