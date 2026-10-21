package com.signswipe.korea.adapters.storage

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "study_session")
data class SessionEntity(
    @PrimaryKey val id: String,
    val deckId: String,
    val orderedCardIds: String,
    val currentIndex: Int,
    val stage: String,
    val attempts: String,
    val undoIndex: Int?,
    val undoStage: String?,
    val undoAttempts: String?,
    val previousReviewActive: Boolean?,
    val startedAtEpochMillis: Long,
)

@Entity(tableName = "review_entry")
data class ReviewEntity(
    @PrimaryKey val cardId: String,
    val active: Boolean,
    val addedAtEpochMillis: Long,
    val dueDate: String,
)

@Entity(tableName = "progress_daily")
data class ProgressEntity(
    @PrimaryKey val localDate: String,
    val answered: Int,
    val known: Int,
    val review: Int,
    val completedSessions: Int,
)

@Dao
interface StudyDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: SessionEntity)

    @Query("SELECT * FROM study_session WHERE id = :id")
    suspend fun session(id: String): SessionEntity?

    @Query("SELECT * FROM study_session WHERE stage != 'COMPLETE' ORDER BY startedAtEpochMillis DESC LIMIT 1")
    suspend fun activeSession(): SessionEntity?

    @Query("SELECT * FROM review_entry WHERE active = 1 ORDER BY addedAtEpochMillis DESC")
    fun observeReview(): Flow<List<ReviewEntity>>

    @Query("SELECT * FROM review_entry WHERE active = 1")
    suspend fun review(): List<ReviewEntity>

    @Query("SELECT active FROM review_entry WHERE cardId = :cardId")
    suspend fun reviewActive(cardId: String): Boolean?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReview(entry: ReviewEntity)

    @Query("UPDATE review_entry SET active = 0 WHERE cardId = :cardId")
    suspend fun deactivateReview(cardId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: ProgressEntity)

    @Query("SELECT * FROM progress_daily ORDER BY localDate")
    fun observeProgress(): Flow<List<ProgressEntity>>

    @Query("SELECT * FROM progress_daily WHERE localDate = :date")
    suspend fun progress(date: String): ProgressEntity?

    @Query("DELETE FROM study_session")
    suspend fun deleteSessions()

    @Query("DELETE FROM review_entry")
    suspend fun deleteReview()

    @Query("DELETE FROM progress_daily")
    suspend fun deleteProgress()
}

@Database(
    entities = [SessionEntity::class, ReviewEntity::class, ProgressEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class SignSwipeDatabase : RoomDatabase() {
    abstract fun studyDao(): StudyDao
}
