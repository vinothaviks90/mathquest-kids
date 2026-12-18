package ca.mathquest.kids

import android.app.Application
import ca.mathquest.kids.di.AppContainer
import ca.mathquest.kids.work.DailyRefreshWorker

class MathQuestApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        DailyRefreshWorker.schedule(this)
    }
}
