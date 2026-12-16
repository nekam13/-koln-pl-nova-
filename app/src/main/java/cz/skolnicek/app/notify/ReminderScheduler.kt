package cz.skolnicek.app.notify

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import cz.skolnicek.app.data.model.AppState
import cz.skolnicek.app.data.model.ScheduleEngine
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDateTime
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    private const val TAG_TRIGGER = "skolnicek-reminder-trigger"
    private const val UNIQUE_SCAN = "skolnicek-reminder-scan"
    private const val UNIQUE_REFRESH = "skolnicek-reminder-refresh"

    private data class Trigger(
        val at: LocalDateTime,
        val key: String,
        val type: String,
        val date: String,
        val lessonKey: String?,
        val examId: String?,
        val title: String,
        val body: String,
    )

    fun reschedule(context: Context, state: AppState) {
        val workManager = try {
            WorkManager.getInstance(context)
        } catch (_: Exception) {
            // WorkManager nemusí být v některých prostředích inicializovaný.
            return
        }
        try {
            schedule(workManager, state)
        } catch (_: Exception) {
            // Plánování nesmí shodit aplikaci; zkusí se znovu při další změně.
        }
    }

    private fun schedule(workManager: WorkManager, state: AppState) {
        workManager.cancelAllWorkByTag(TAG_TRIGGER)

        if (!state.settings.notifications.enabled) {
            workManager.cancelUniqueWork(UNIQUE_SCAN)
            workManager.cancelUniqueWork(UNIQUE_REFRESH)
            return
        }

        val now = LocalDateTime.now()
        val lead = state.settings.notifications.lessonLead
        buildTriggers(state, now, lead).forEach { trigger ->
            val delay = Duration.between(now, trigger.at).toMillis().coerceAtLeast(0L)
            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .addTag(TAG_TRIGGER)
                .setInputData(
                    workDataOf(
                        ReminderWorker.KEY_TYPE to trigger.type,
                        ReminderWorker.KEY_KEY to trigger.key,
                        ReminderWorker.KEY_DATE to trigger.date,
                        ReminderWorker.KEY_LESSON to trigger.lessonKey,
                        ReminderWorker.KEY_EXAM to trigger.examId,
                        ReminderWorker.KEY_TITLE to trigger.title,
                        ReminderWorker.KEY_BODY to trigger.body,
                    ),
                )
                .build()
            workManager.enqueueUniqueWork("skolnicek-${trigger.key}", ExistingWorkPolicy.REPLACE, request)
        }

        val scan = PeriodicWorkRequestBuilder<ReminderWorker>(15, TimeUnit.MINUTES)
            .setInputData(workDataOf(ReminderWorker.KEY_TYPE to ReminderWorker.TYPE_SCAN))
            .build()
        workManager.enqueueUniquePeriodicWork(UNIQUE_SCAN, ExistingPeriodicWorkPolicy.UPDATE, scan)

        val refresh = PeriodicWorkRequestBuilder<ReminderWorker>(6, TimeUnit.HOURS)
            .setInputData(workDataOf(ReminderWorker.KEY_TYPE to ReminderWorker.TYPE_REFRESH))
            .build()
        workManager.enqueueUniquePeriodicWork(UNIQUE_REFRESH, ExistingPeriodicWorkPolicy.UPDATE, refresh)
    }

    fun cancelAll(context: Context) {
        val workManager = WorkManager.getInstance(context)
        workManager.cancelAllWorkByTag(TAG_TRIGGER)
        workManager.cancelUniqueWork(UNIQUE_SCAN)
        workManager.cancelUniqueWork(UNIQUE_REFRESH)
    }

    private fun buildTriggers(state: AppState, now: LocalDateTime, lead: Int): List<Trigger> {
        val triggers = mutableListOf<Trigger>()
        val today = now.toLocalDate()

        for (offset in 0..7) {
            val date = today.plusDays(offset.toLong())
            val day = ScheduleEngine.scheduleForDate(state, date)
            day.lessons.filter { !it.dropped }.forEach { lesson ->
                val start = ScheduleEngine.dateTime(date, lesson.start) ?: return@forEach
                val at = start.minusMinutes(lead.toLong())
                if (!at.isAfter(now)) return@forEach
                val subject = state.subjectName(lesson.subjectId)
                triggers += Trigger(
                    at = at,
                    key = "lesson-$date-${lesson.sourceId}",
                    type = ReminderWorker.TYPE_LESSON,
                    date = date.toString(),
                    lessonKey = lesson.sourceId,
                    examId = null,
                    title = "Za chvíli: $subject",
                    body = "${lesson.start}–${lesson.end} · ${lesson.room.ifBlank { "bez místnosti" }}",
                )
            }
        }

        val reminderHour = state.settings.notifications.testReminderHour
        state.currentExams.filter { it.gradeId == null }.forEach { exam ->
            val examDate = ScheduleEngine.parseDate(exam.date) ?: return@forEach
            if (examDate.isBefore(today)) return@forEach
            val subject = state.subjectName(exam.subjectId)

            val eve = examDate.minusDays(1).atTime(reminderHour, 0)
            if (eve.isAfter(now) && eve.isBefore(now.plusDays(9))) {
                triggers += Trigger(
                    at = eve,
                    key = "exam-eve-${exam.id}",
                    type = ReminderWorker.TYPE_EXAM_EVE,
                    date = exam.date,
                    lessonKey = null,
                    examId = exam.id,
                    title = "Zítra píšeš písemku",
                    body = "${exam.title} · $subject",
                )
            }

            val monday = examDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val weekend = monday.minusDays(2).atTime(10, 0)
            if (weekend.isAfter(now) && weekend.isBefore(now.plusDays(15))) {
                triggers += Trigger(
                    at = weekend,
                    key = "exam-weekend-${exam.id}",
                    type = ReminderWorker.TYPE_EXAM_WEEKEND,
                    date = exam.date,
                    lessonKey = null,
                    examId = exam.id,
                    title = "Příští týden tě čeká písemka",
                    body = "${exam.title} · $subject · ${ScheduleEngine.formattedDateShort(examDate)}",
                )
            }
        }

        return triggers.distinctBy { it.key }.sortedBy { it.at }
    }
}
