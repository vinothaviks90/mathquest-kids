package ca.mathquest.kids.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import ca.mathquest.kids.data.db.MathQuestDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Manual backup/restore through the system document picker. Validation
 *  (BackupCodec.parse) always completes before any database write. */
class BackupRepository(
    private val context: Context,
    private val db: MathQuestDatabase
) {
    suspend fun exportTo(uri: Uri) {
        val data = snapshot()
        val text = BackupCodec.serialize(data)
        withContext(Dispatchers.IO) {
            context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                ?: throw IllegalStateException("Could not open the backup destination")
        }
    }

    /** Returns the number of profiles restored. Throws BackupFormatException
     *  (or IllegalStateException) without touching the database on bad files. */
    suspend fun importFrom(uri: Uri): Int {
        val text = withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.readText()
                ?: throw IllegalStateException("Could not open the backup file")
        }
        val data = BackupCodec.parse(text) // full validation first
        withContext(Dispatchers.IO) {
            db.clearAllTables()
            db.withTransaction {
            data.profiles.forEach { db.profileDao().insert(it) }
            data.masteries.forEach { db.masteryDao().upsert(it) }
            data.attempts.forEach { db.attemptDao().insert(it) }
            data.levelProgress.forEach { db.progressDao().upsert(it) }
            data.wallets.forEach { db.walletDao().upsert(it) }
            data.achievements.forEach { db.achievementDao().insert(it) }
            data.daily.forEach { db.dailyDao().upsert(it) }
            data.cosmetics.forEach { db.cosmeticDao().insert(it) }
            }
        }
        return data.profiles.size
    }

    private suspend fun snapshot(): BackupData = BackupData(
        exportedAtMillis = System.currentTimeMillis(),
        profiles = db.profileDao().getAllOnce(),
        masteries = db.masteryDao().getAllOnce(),
        attempts = db.attemptDao().getAllOnce(),
        levelProgress = db.progressDao().getAllOnce(),
        wallets = db.walletDao().getAllOnce(),
        achievements = db.achievementDao().getAllOnce(),
        daily = db.dailyDao().getAllOnce(),
        cosmetics = db.cosmeticDao().getAllOnce()
    )
}
