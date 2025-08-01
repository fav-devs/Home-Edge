/*
 * Copyright 2024 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.favdevs.homcareassist.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.favdevs.homcareassist.data.models.ActivityLog
import com.favdevs.homcareassist.data.models.ActivityType
import com.favdevs.homcareassist.data.models.WellnessSummary
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for ActivityLog and WellnessSummary entities
 */
@Dao
interface ActivityDao {

    // Activity Logs
    @Query("SELECT * FROM activity_logs WHERE userId = :userId ORDER BY startTime DESC")
    fun getActivityLogs(userId: String): Flow<List<ActivityLog>>

    @Query("SELECT * FROM activity_logs WHERE userId = :userId AND activityType = :type ORDER BY startTime DESC")
    fun getActivitiesByType(userId: String, type: ActivityType): Flow<List<ActivityLog>>

    @Query("SELECT * FROM activity_logs WHERE userId = :userId AND startTime >= :startDate AND startTime <= :endDate ORDER BY startTime DESC")
    fun getActivitiesInDateRange(
        userId: String,
        startDate: Long,
        endDate: Long
    ): Flow<List<ActivityLog>>

    @Query("SELECT * FROM activity_logs WHERE userId = :userId AND location = :location ORDER BY startTime DESC")
    fun getActivitiesByLocation(userId: String, location: String): Flow<List<ActivityLog>>

    @Query("SELECT * FROM activity_logs WHERE userId = :userId ORDER BY startTime DESC LIMIT 1")
    fun getLastActivity(userId: String): Flow<ActivityLog?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: ActivityLog)

    @Update
    suspend fun updateActivity(activity: ActivityLog)

    @Query("DELETE FROM activity_logs WHERE userId = :userId AND startTime < :cutoffDate")
    suspend fun deleteOldActivities(userId: String, cutoffDate: Long)

    // Wellness Summaries
    @Query("SELECT * FROM wellness_summaries WHERE userId = :userId ORDER BY date DESC")
    fun getWellnessSummaries(userId: String): Flow<List<WellnessSummary>>

    @Query("SELECT * FROM wellness_summaries WHERE userId = :userId AND date = :date LIMIT 1")
    fun getWellnessSummaryForDate(userId: String, date: Long): Flow<WellnessSummary?>

    @Query("SELECT * FROM wellness_summaries WHERE userId = :userId ORDER BY date DESC LIMIT 1")
    fun getLatestWellnessSummary(userId: String): Flow<WellnessSummary?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWellnessSummary(summary: WellnessSummary)

    @Update
    suspend fun updateWellnessSummary(summary: WellnessSummary)

    @Query("DELETE FROM wellness_summaries WHERE userId = :userId AND date < :cutoffDate")
    suspend fun deleteOldSummaries(userId: String, cutoffDate: Long)
}
