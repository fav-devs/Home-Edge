package com.favdevs.homcareassist.data.repository

import com.favdevs.homcareassist.auth.AuthenticationService
import com.favdevs.homcareassist.data.database.dao.MedicationDao
import com.favdevs.homcareassist.data.models.IntakeStatus
import com.favdevs.homcareassist.data.models.Medication
import com.favdevs.homcareassist.data.models.MedicationIntake
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.*
import java.util.*

@RunWith(MockitoJUnitRunner::class)
class MedicationRepositoryTest {

    @Mock
    private lateinit var medicationDao: MedicationDao

    @Mock
    private lateinit var authService: AuthenticationService

    private lateinit var medicationRepository: MedicationRepository

    private val testUserId = "test-user-123"
    private val testMedication = Medication(
        id = "med-1",
        userId = testUserId,
        name = "Test Medicine",
        dosage = "10mg",
        instructions = "Take with food",
        prescribedBy = "Dr. Test",
        startDate = Date(),
        endDate = null,
        timesPerDay = 2,
        scheduleHours = listOf("08:00", "20:00"),
        sideEffects = emptyList(),
        isActive = true,
        pillsRemaining = 30,
        refillReminderDays = 7,
        createdAt = Date(),
        updatedAt = Date()
    )

    private val testMedicationIntake = MedicationIntake(
        id = "intake-1",
        medicationId = "med-1",
        userId = testUserId,
        scheduledTime = Date(),
        actualTime = null,
        status = IntakeStatus.PENDING,
        notes = null
    )

    @Before
    fun setUp() {
        medicationRepository = MedicationRepository(medicationDao, authService)
    }

    @Test
    fun `getActiveMedications should return flow from dao`() = runTest {
        val expectedMedications = listOf(testMedication)
        whenever(medicationDao.getActiveMedications(testUserId))
            .thenReturn(flowOf(expectedMedications))

        val result = medicationRepository.getActiveMedications(testUserId)
        val medications = result.first()

        assert(medications == expectedMedications)
        verify(medicationDao).getActiveMedications(testUserId)
    }

    @Test
    fun `getTodayIntakes should return intakes for current day`() = runTest {
        val expectedIntakes = listOf(testMedicationIntake)
        whenever(medicationDao.getIntakesInDateRange(eq(testUserId), any(), any()))
            .thenReturn(flowOf(expectedIntakes))

        val result = medicationRepository.getTodayIntakes(testUserId)
        val intakes = result.first()

        assert(intakes == expectedIntakes)
        verify(medicationDao).getIntakesInDateRange(eq(testUserId), any(), any())
    }

    @Test
    fun `getMedicationCount should return count from active medications`() = runTest {
        val expectedMedications = listOf(testMedication, testMedication.copy(id = "med-2"))
        whenever(medicationDao.getActiveMedications(testUserId))
            .thenReturn(flowOf(expectedMedications))

        val count = medicationRepository.getMedicationCount(testUserId)

        assert(count == 2)
        verify(medicationDao).getActiveMedications(testUserId)
    }

    @Test
    fun `getMedicationCount should return 0 on exception`() = runTest {
        whenever(medicationDao.getActiveMedications(testUserId))
            .thenThrow(RuntimeException("Database error"))

        val count = medicationRepository.getMedicationCount(testUserId)

        assert(count == 0)
    }

    @Test
    fun `findMedicationByName should return medication with matching name`() = runTest {
        val medications = listOf(
            testMedication,
            testMedication.copy(id = "med-2", name = "Another Medicine")
        )
        whenever(medicationDao.getActiveMedications(testUserId))
            .thenReturn(flowOf(medications))

        val result = medicationRepository.findMedicationByName(testUserId, "Test")

        assert(result == testMedication)
        verify(medicationDao).getActiveMedications(testUserId)
    }

    @Test
    fun `findMedicationByName should return medication with partial match`() = runTest {
        val medications = listOf(testMedication)
        whenever(medicationDao.getActiveMedications(testUserId))
            .thenReturn(flowOf(medications))

        val result = medicationRepository.findMedicationByName(testUserId, "Medicine")

        assert(result == testMedication)
    }

    @Test
    fun `findMedicationByName should return null when no match found`() = runTest {
        val medications = listOf(testMedication)
        whenever(medicationDao.getActiveMedications(testUserId))
            .thenReturn(flowOf(medications))

        val result = medicationRepository.findMedicationByName(testUserId, "Nonexistent")

        assert(result == null)
    }

    @Test
    fun `getMedicationCount without userId should use current user`() = runTest {
        whenever(authService.getCurrentUserIdOrDefault()).thenReturn(testUserId)
        whenever(medicationDao.getMedicationCount(testUserId)).thenReturn(3)

        val count = medicationRepository.getMedicationCount()

        assert(count == 3)
        verify(authService).getCurrentUserIdOrDefault()
        verify(medicationDao).getMedicationCount(testUserId)
    }

    @Test
    fun `markMedicationTaken should be callable without exception`() = runTest {
        val intakeId = "intake-123"
        val takenAt = System.currentTimeMillis()

        medicationRepository.markMedicationTaken(intakeId, takenAt)
    }

    @Test
    fun `markMedicationTaken with default timestamp should be callable`() = runTest {
        val intakeId = "intake-123"

        medicationRepository.markMedicationTaken(intakeId)
    }
}