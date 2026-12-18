package ca.mathquest.kids.data.repo

import ca.mathquest.kids.data.db.ChildProfileEntity
import ca.mathquest.kids.data.db.MathQuestDatabase
import kotlinx.coroutines.flow.Flow

class ProfileRepository(
    private val db: MathQuestDatabase
) {
    private val dao get() = db.profileDao()

    fun profiles(): Flow<List<ChildProfileEntity>> = dao.observeAll()
    suspend fun get(id: Long): ChildProfileEntity? = dao.getById(id)
    suspend fun allOnce(): List<ChildProfileEntity> = dao.getAllOnce()

    suspend fun create(nickname: String, ageGroupId: String, avatarId: Int): Long =
        dao.insert(
            ChildProfileEntity(
                nickname = nickname.trim().ifBlank { "Explorer" },
                ageGroup = ageGroupId,
                avatarId = avatarId,
                createdAtMillis = System.currentTimeMillis()
            )
        )

    suspend fun update(profile: ChildProfileEntity) = dao.upsert(profile)
    suspend fun delete(id: Long) = dao.delete(id)
}
