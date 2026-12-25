package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "saved_lessons")
data class SavedLessonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val topic: String,
    val gradeName: String,
    val subjectName: String,
    val lessonJson: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "exam_attempts")
data class ExamAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val topic: String,
    val score: Int,
    val maxScore: Int,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "quiz_scores")
data class QuizScoreEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val topic: String,
    val score: Int,
    val levelReached: Int,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val durationMinutes: Int,
    val completedAt: Long = System.currentTimeMillis(),
)

@Dao
interface SaboortyDao {
    @Query("SELECT * FROM saved_lessons ORDER BY createdAt DESC LIMIT 30")
    fun observeLessons(): Flow<List<SavedLessonEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLesson(entity: SavedLessonEntity): Long

    @Query("DELETE FROM saved_lessons WHERE id = :id")
    suspend fun deleteLesson(id: Long)

    @Query("SELECT * FROM exam_attempts ORDER BY timestamp DESC LIMIT 20")
    fun observeExamAttempts(): Flow<List<ExamAttemptEntity>>

    @Insert
    suspend fun insertExamAttempt(entity: ExamAttemptEntity)

    @Query("SELECT * FROM quiz_scores ORDER BY score DESC LIMIT 10")
    fun observeTopQuizScores(): Flow<List<QuizScoreEntity>>

    @Insert
    suspend fun insertQuizScore(entity: QuizScoreEntity)

    @Query("SELECT * FROM study_sessions ORDER BY completedAt DESC LIMIT 50")
    fun observeStudySessions(): Flow<List<StudySessionEntity>>

    @Insert
    suspend fun insertStudySession(entity: StudySessionEntity)
}

@Database(
    entities = [
        SavedLessonEntity::class,
        ExamAttemptEntity::class,
        QuizScoreEntity::class,
        StudySessionEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class SaboortyDatabase : RoomDatabase() {
    abstract fun dao(): SaboortyDao

    companion object {
        @Volatile
        private var instance: SaboortyDatabase? = null

        fun getInstance(context: Context): SaboortyDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SaboortyDatabase::class.java,
                    "saboorty_local.db",
                ).build().also { instance = it }
            }
    }
}
