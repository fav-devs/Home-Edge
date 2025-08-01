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

package com.favdevs.homcareassist.data.repository

import com.favdevs.homcareassist.auth.AuthenticationService
import com.favdevs.homcareassist.data.database.dao.HealthRoutineDao
import com.favdevs.homcareassist.data.models.HealthRoutine
import com.favdevs.homcareassist.data.models.RoutineCompletion
import com.favdevs.homcareassist.data.models.RoutineType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository for managing health routine data
 */
@Singleton
class HealthRoutineRepository @Inject constructor(
    private val healthRoutineDao: HealthRoutineDao,
    private val authService: AuthenticationService
) {

    /**
     * Get all active routines for a user
     */
    fun getActiveRoutines(userId: String): Flow<List<HealthRoutine>> {
        return healthRoutineDao.getActiveRoutines(userId)
    }

    /**
     * Get routines by type
     */
    fun getRoutinesByType(userId: String, type: RoutineType): Flow<List<HealthRoutine>> {
        return healthRoutineDao.getRoutinesByType(userId, type)
    }

    /**
     * Get today's routine completions
     */
    fun getTodayCompletions(userId: String): Flow<List<RoutineCompletion>> {
        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val endOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

        return healthRoutineDao.getCompletionsInDateRange(userId, startOfDay, endOfDay)
    }

    /**
     * Get weekly routine progress
     */
    fun getWeeklyCompletions(userId: String): Flow<List<RoutineCompletion>> {
        val calendar = Calendar.getInstance()
        val endOfWeek = calendar.timeInMillis

        calendar.add(Calendar.DAY_OF_WEEK, -7)
        val startOfWeek = calendar.timeInMillis

        return healthRoutineDao.getCompletionsInDateRange(userId, startOfWeek, endOfWeek)
    }

    /**
     * Get simple routine count for user
     */
    suspend fun getRoutineCount(userId: String): Int {
        return try {
            healthRoutineDao.getRoutineCount(userId)
        } catch (e: Exception) {
            0
        }
    }

    /**
     * Get routine count for current authenticated user
     */
    suspend fun getRoutineCount(): Int {
        val userId = authService.getCurrentUserIdOrDefault()
        return getRoutineCount(userId)
    }

    /**
     * Mark routine as completed (simplified)
     */
    suspend fun completeRoutine(userId: String, routineId: String) {
        // Simplified implementation - would create completion record
        // For now, just a placeholder
    }

    /**
     * Find routine by name or type
     */
    suspend fun findRoutineByName(userId: String, routineName: String): HealthRoutine? {
        val routines = getActiveRoutines(userId).first()
        return routines.find { routine ->
            routine.title.contains(routineName, ignoreCase = true) ||
                    routine.type.name.contains(routineName, ignoreCase = true) ||
                    routineName.contains(routine.title, ignoreCase = true)
        }
    }
}

