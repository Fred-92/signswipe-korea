package com.signswipe.korea.adapters.storage

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    val previousReviewAddedAtEpochMillis: Long?,
    val previousReviewDueDate: String?,
    val previousReviewIntervalDays: Int?,
    val previousReviewRepetitions: Int?,
    val previousReviewLapses: Int?,
    val startedAtEpochMillis: Long,
)

@Entity(tableName = "review_entry")
data class ReviewEntity(
    @PrimaryKey val cardId: String,
    val active: Boolean,
    val addedAtEpochMillis: Long,
    val dueDate: String,
    val intervalDays: Int = 1,
    val repetitions: Int = 0,
    val lapses: Int = 0,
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

    @Query("SELECT * FROM review_entry WHERE active = 1 AND dueDate <= :today ORDER BY dueDate, addedAtEpochMillis")
    fun observeDueReview(today: String): Flow<List<ReviewEntity>>

    @Query("SELECT * FROM review_entry WHERE active = 1 AND dueDate <= :today")
    suspend fun dueReview(today: String): List<ReviewEntity>

    @Query("SELECT * FROM review_entry WHERE cardId = :cardId")
    suspend fun reviewEntry(cardId: String): ReviewEntity?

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
    version = 2,
    exportSchema = true,
)
abstract class SignSwipeDatabase : RoomDatabase() {
    abstract fun studyDao(): StudyDao
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE study_session ADD COLUMN previousReviewAddedAtEpochMillis INTEGER")
        db.execSQL("ALTER TABLE study_session ADD COLUMN previousReviewDueDate TEXT")
        db.execSQL("ALTER TABLE study_session ADD COLUMN previousReviewIntervalDays INTEGER")
        db.execSQL("ALTER TABLE study_session ADD COLUMN previousReviewRepetitions INTEGER")
        db.execSQL("ALTER TABLE study_session ADD COLUMN previousReviewLapses INTEGER")
        db.execSQL("ALTER TABLE review_entry ADD COLUMN intervalDays INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE review_entry ADD COLUMN repetitions INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE review_entry ADD COLUMN lapses INTEGER NOT NULL DEFAULT 0")
    }
}
