package cz.skolnicek.app

import android.app.Application
import cz.skolnicek.app.notify.Notifications

class SkolnicekApp : Application() {

    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Notifications.createChannels(this)
        container.start()
    }
}
