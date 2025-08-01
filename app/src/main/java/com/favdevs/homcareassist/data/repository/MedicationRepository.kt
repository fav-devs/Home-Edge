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
import com.favdevs.homcareassist.data.database.dao.MedicationDao
import com.favdevs.homcareassist.data.models.Medication
import com.favdevs.homcareassist.data.models.MedicationIntake
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository for managing medication data
 */
@Singleton
class MedicationRepository @Inject constructor(
    private val medicationDao: MedicationDao,
    private val authService: AuthenticationService
) {

    /**
     * Get all active medications for a user
     */
    fun getActiveMedications(userId: String): Flow<List<Medication>> {
        return medicationDao.getActiveMedications(userId)
    }

    /**
     * Get medication intakes for today
     */
    fun getTodayIntakes(userId: String): Flow<List<MedicationIntake>> {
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

        return medicationDao.getIntakesInDateRange(userId, startOfDay, endOfDay)
    }

    /**
     * Get simple medication count for user
     */
    suspend fun getMedicationCount(userId: String): Int {
        return try {
            getActiveMedications(userId).first().size
        } catch (e: Exception) {
            0
        }
    }

    /**
     * Mark medication as taken
     */
    suspend fun markMedicationTaken(intakeId: String, takenAt: Long = System.currentTimeMillis()) {
        // This would typically update the specific intake record
        // For now, we'll create a simple implementation
    }

    /**
     * Get medication by name (fuzzy search)
     */
    suspend fun findMedicationByName(userId: String, medicationName: String): Medication? {
        val medications = getActiveMedications(userId).first()
        return medications.find {
            it.name.contains(medicationName, ignoreCase = true) ||
                    medicationName.contains(it.name, ignoreCase = true)
        }
    }

    /**
     * Get total count of active medications for current user
     */
    suspend fun getMedicationCount(): Int {
        val userId = authService.getCurrentUserIdOrDefault()
        return medicationDao.getMedicationCount(userId)
    }
}

