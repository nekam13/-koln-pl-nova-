package cz.skolnicek.app

import android.content.Context
import cz.skolnicek.app.data.db.AppDatabase
import cz.skolnicek.app.data.prefs.UserPrefs
import cz.skolnicek.app.data.repo.AppRepository
import cz.skolnicek.app.data.sync.SyncManager
import cz.skolnicek.app.notify.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database = AppDatabase.build(appContext)
    val prefs = UserPrefs(appContext)
    val repository = AppRepository(database)
    val syncManager = SyncManager(appContext, prefs, scope)

    init {
        syncManager.stateProvider = { repository.snapshot() }
        syncManager.remoteApplier = { remote ->
            repository.replaceFromRemote(remote)
            ReminderScheduler.reschedule(appContext, repository.snapshot())
        }
        repository.onStateSaved = { state ->
            syncManager.onLocalChange()
            scope.launch { ReminderScheduler.reschedule(appContext, state) }
        }
    }

    fun start() {
        scope.launch {
            repository.load()
            syncManager.start()
            ReminderScheduler.reschedule(appContext, repository.snapshot())
        }
    }
}
