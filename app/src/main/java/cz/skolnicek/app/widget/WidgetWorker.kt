package cz.skolnicek.app.widget

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import cz.skolnicek.app.SkolnicekApp

class WidgetWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        WidgetUpdater.updateAll(applicationContext)
        val app = applicationContext as? SkolnicekApp
        if (app != null) {
            WidgetUpdateScheduler.schedule(applicationContext, app.container.repository.snapshot())
        }
        return Result.success()
    }
}
