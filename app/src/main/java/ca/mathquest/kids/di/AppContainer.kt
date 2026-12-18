package ca.mathquest.kids.di

import android.content.Context
import androidx.room.Room
import ca.mathquest.kids.audio.Narrator
import ca.mathquest.kids.audio.SoundManager
import ca.mathquest.kids.data.backup.BackupRepository
import ca.mathquest.kids.data.db.MathQuestDatabase
import ca.mathquest.kids.data.repo.ProfileRepository
import ca.mathquest.kids.data.repo.ProgressRepository
import ca.mathquest.kids.data.repo.SettingsRepository

/**
 * Manual dependency container (service locator) created once by the
 * Application. Chosen over a code-generation DI framework so that every
 * generated source in the project is Kotlin and the whole graph is visible
 * in one file — there is no hidden magic for a children's app of this size.
 */
class AppContainer(appContext: Context) {

    private val context: Context = appContext.applicationContext

    val database: MathQuestDatabase by lazy {
        Room.databaseBuilder(context, MathQuestDatabase::class.java, MathQuestDatabase.NAME)
            // Version 1 — no migrations yet. Future versions MUST register
            // explicit Migration objects here (never destructive fallback:
            // children's progress must survive upgrades).
            .build()
    }

    val profileRepository: ProfileRepository by lazy { ProfileRepository(database) }
    val progressRepository: ProgressRepository by lazy { ProgressRepository(database) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(context) }
    val backupRepository: BackupRepository by lazy { BackupRepository(context, database) }
    val soundManager: SoundManager by lazy { SoundManager() }
    val narrator: Narrator by lazy { Narrator(context) }
}
