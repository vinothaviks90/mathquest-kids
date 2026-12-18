package ca.mathquest.kids.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import ca.mathquest.kids.data.repo.dataStore
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Prepares the daily challenge each day: it stamps today's date into
 * preferences so the app can show the challenge as "ready" instantly and
 * consistently all day. The challenge questions themselves are generated
 * deterministically from the date (DailyChallenge), fully offline.
 */
class DailyRefreshWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val key = stringPreferencesKey("daily_prepared_for")
        applicationContext.dataStore.edit { prefs ->
            prefs[key] = LocalDate.now().toString()
        }
        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<DailyRefreshWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(1, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "daily-challenge-refresh", ExistingPeriodicWorkPolicy.KEEP, request
            )
        }
    }
}
