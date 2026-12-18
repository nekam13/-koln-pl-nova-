package cz.skolnicek.app.widget

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import cz.skolnicek.app.data.model.AppState
import cz.skolnicek.app.data.model.ScheduleEngine
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

object WidgetUpdateScheduler {

    private const val UNIQUE_PERIODIC = "skolnicek-widget-periodic"
    private const val UNIQUE_BOUNDARY = "skolnicek-widget-boundary"

    fun schedule(context: Context, state: AppState) {
        val workManager = try {
            WorkManager.getInstance(context)
        } catch (_: Exception) {
            return
        }
        try {
            val periodic = PeriodicWorkRequestBuilder<WidgetWorker>(15, TimeUnit.MINUTES).build()
            workManager.enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC,
                ExistingPeriodicWorkPolicy.UPDATE,
                periodic,
            )

            val now = LocalDateTime.now()
            val boundary = nextBoundary(state, now) ?: return
            val delay = Duration.between(now, boundary).toMillis().coerceAtLeast(0L)
            val request = OneTimeWorkRequestBuilder<WidgetWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .build()
            workManager.enqueueUniqueWork(UNIQUE_BOUNDARY, ExistingWorkPolicy.REPLACE, request)
        } catch (_: Exception) {
            // Widget nesmí shodit aplikaci, když WorkManager není dostupný.
        }
    }

    private fun nextBoundary(state: AppState, now: LocalDateTime): LocalDateTime? {
        val threshold = now.plusSeconds(30)
        val candidates = mutableListOf<LocalDateTime>()
        for (offset in 0L..7L) {
            val date = now.toLocalDate().plusDays(offset)
            ScheduleEngine.lessonsForDate(state, date)
                .filter { !it.dropped }
                .forEach { lesson ->
                    ScheduleEngine.dateTime(date, lesson.start)?.let { candidates += it }
                    ScheduleEngine.dateTime(date, lesson.end)?.let { candidates += it }
                }
            ScheduleEngine.activitiesForDate(state, date).forEach { activity ->
                ScheduleEngine.dateTime(date, activity.start)?.let { candidates += it }
                ScheduleEngine.dateTime(date, activity.end)?.let { candidates += it }
            }
        }
        return candidates.filter { it.isAfter(threshold) }.minOrNull()
    }
}
