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
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.favdevs.homcareassist.data.models.AlertSeverity
import com.favdevs.homcareassist.data.models.AlertType
import com.favdevs.homcareassist.data.models.EmergencyAlert
import com.favdevs.homcareassist.data.models.EmergencyContact
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for EmergencyContact and EmergencyAlert entities
 */
@Dao
interface EmergencyDao {

    // Emergency Contacts
    @Query("SELECT * FROM emergency_contacts WHERE userId = :userId ORDER BY isPrimary DESC, name ASC")
    fun getEmergencyContacts(userId: String): Flow<List<EmergencyContact>>

    @Query("SELECT * FROM emergency_contacts WHERE userId = :userId AND isPrimary = 1 LIMIT 1")
    fun getPrimaryContact(userId: String): Flow<EmergencyContact?>

    @Query("SELECT * FROM emergency_contacts WHERE userId = :userId AND canReceiveAlerts = 1")
    fun getContactsForAlerts(userId: String): Flow<List<EmergencyContact>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: EmergencyContact)

    @Update
    suspend fun updateContact(contact: EmergencyContact)

    @Delete
    suspend fun deleteContact(contact: EmergencyContact)

    // Emergency Alerts
    @Query("SELECT * FROM emergency_alerts WHERE userId = :userId ORDER BY triggeredAt DESC")
    fun getEmergencyAlerts(userId: String): Flow<List<EmergencyAlert>>

    @Query("SELECT * FROM emergency_alerts WHERE userId = :userId AND resolvedAt IS NULL")
    fun getActiveAlerts(userId: String): Flow<List<EmergencyAlert>>

    @Query("SELECT * FROM emergency_alerts WHERE userId = :userId AND type = :type ORDER BY triggeredAt DESC")
    fun getAlertsByType(userId: String, type: AlertType): Flow<List<EmergencyAlert>>

    @Query("SELECT * FROM emergency_alerts WHERE userId = :userId AND severity = :severity ORDER BY triggeredAt DESC")
    fun getAlertsBySeverity(userId: String, severity: AlertSeverity): Flow<List<EmergencyAlert>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: EmergencyAlert)

    @Update
    suspend fun updateAlert(alert: EmergencyAlert)

    @Query("DELETE FROM emergency_alerts WHERE id = :alertId")
    suspend fun deleteAlert(alertId: String)
}
