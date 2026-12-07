package app.obol

import android.app.Application
import app.obol.di.AppContainer

class ObolApplication : Application() {
    /** Manual dependency injection: one container for the app's lifetime. */
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
