package cz.skolnicek.app.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import cz.skolnicek.app.SkolnicekApp
import cz.skolnicek.app.data.model.AppState

internal object WidgetRepository {
    suspend fun state(context: Context): AppState = try {
        (context.applicationContext as SkolnicekApp).container.repository.snapshot()
    } catch (_: Exception) {
        AppState()
    }
}

object WidgetUpdater {
    suspend fun updateAll(context: Context) {
        try {
            CompactWidget().updateAll(context)
        } catch (_: Exception) {
            // Widget nesmí shodit aplikaci, když launcher nebo Glance není dostupný.
        }
        try {
            DayWidget().updateAll(context)
        } catch (_: Exception) {
        }
    }
}
