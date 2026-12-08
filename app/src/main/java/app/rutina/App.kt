package app.rutina

import android.app.Application
import app.rutina.data.Repo
import app.rutina.notify.Alarms

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Repo.init(this)
        Alarms.createChannel(this)
        Repo.onChange { Alarms.refreshAll(it) }
        Alarms.refreshAll(this)
    }
}
