package com.favdevs.homcareassist.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.favdevs.homcareassist.data.models.IntakeStatus
import com.favdevs.homcareassist.data.models.Medication
import com.favdevs.homcareassist.data.models.MedicationIntake
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for Medication and MedicationIntake entities
 */
@Dao
interface MedicationDao {

    @Query("SELECT * FROM medications WHERE userId = :userId AND isActive = 1")
    fun getActiveMedications(userId: String): Flow<List<Medication>>

    @Query("SELECT * FROM medications WHERE id = :medicationId")
    fun getMedication(medicationId: String): Flow<Medication?>

    @Query("SELECT * FROM medications WHERE userId = :userId AND pillsRemaining IS NOT NULL AND pillsRemaining <= :threshold")
    fun getMedicationsNeedingRefill(userId: String, threshold: Int = 7): Flow<List<Medication>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedication(medication: Medication)

    @Update
    suspend fun updateMedication(medication: Medication)

    @Delete
    suspend fun deleteMedication(medication: Medication)

    // Medication Intakes
    @Query("SELECT * FROM medication_intakes WHERE medicationId = :medicationId ORDER BY scheduledTime DESC")
    fun getMedicationIntakes(medicationId: String): Flow<List<MedicationIntake>>

    @Query("SELECT * FROM medication_intakes WHERE userId = :userId AND status = :status")
    fun getIntakesByStatus(userId: String, status: IntakeStatus): Flow<List<MedicationIntake>>

    @Query("SELECT * FROM medication_intakes WHERE userId = :userId AND scheduledTime >= :startDate AND scheduledTime <= :endDate")
    fun getIntakesInDateRange(
        userId: String,
        startDate: Long,
        endDate: Long
    ): Flow<List<MedicationIntake>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIntake(intake: MedicationIntake)

    @Update
    suspend fun updateIntake(intake: MedicationIntake)

    @Query("DELETE FROM medication_intakes WHERE medicationId = :medicationId")
    suspend fun deleteIntakesForMedication(medicationId: String)

    // Count methods for database optimization
    @Query("SELECT COUNT(*) FROM medications WHERE userId = :userId AND isActive = 1")
    suspend fun getMedicationCount(userId: String): Int

    @Query("SELECT COUNT(*) FROM medication_intakes WHERE userId = :userId AND scheduledTime >= :startDate AND scheduledTime <= :endDate")
    suspend fun getIntakeCountInDateRange(userId: String, startDate: Long, endDate: Long): Int
}
