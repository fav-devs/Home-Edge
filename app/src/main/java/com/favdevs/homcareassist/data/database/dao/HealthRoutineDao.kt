package com.favdevs.homcareassist.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.favdevs.homcareassist.data.models.HealthRoutine
import com.favdevs.homcareassist.data.models.RoutineCompletion
import com.favdevs.homcareassist.data.models.RoutineType
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for HealthRoutine and RoutineCompletion entities
 */
@Dao
interface HealthRoutineDao {

    @Query("SELECT * FROM health_routines WHERE userId = :userId AND isActive = 1")
    fun getActiveRoutines(userId: String): Flow<List<HealthRoutine>>

    @Query("SELECT * FROM health_routines WHERE userId = :userId AND type = :type AND isActive = 1")
    fun getRoutinesByType(userId: String, type: RoutineType): Flow<List<HealthRoutine>>

    @Query("SELECT * FROM health_routines WHERE id = :routineId")
    fun getRoutine(routineId: String): Flow<HealthRoutine?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutine(routine: HealthRoutine)

    @Update
    suspend fun updateRoutine(routine: HealthRoutine)

    @Delete
    suspend fun deleteRoutine(routine: HealthRoutine)

    // Routine Completions
    @Query("SELECT * FROM routine_completions WHERE routineId = :routineId ORDER BY completedAt DESC")
    fun getRoutineCompletions(routineId: String): Flow<List<RoutineCompletion>>

    @Query("SELECT * FROM routine_completions WHERE userId = :userId AND completedAt >= :startDate AND completedAt <= :endDate")
    fun getCompletionsInDateRange(
        userId: String,
        startDate: Long,
        endDate: Long
    ): Flow<List<RoutineCompletion>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletion(completion: RoutineCompletion)

    @Query("DELETE FROM routine_completions WHERE routineId = :routineId")
    suspend fun deleteCompletionsForRoutine(routineId: String)

    // Count methods for database optimization
    @Query("SELECT COUNT(*) FROM health_routines WHERE userId = :userId AND isActive = 1")
    suspend fun getRoutineCount(userId: String): Int

    @Query("SELECT COUNT(*) FROM routine_completions WHERE userId = :userId AND completedAt >= :startDate AND completedAt <= :endDate")
    suspend fun getCompletionCountInDateRange(userId: String, startDate: Long, endDate: Long): Int
}
