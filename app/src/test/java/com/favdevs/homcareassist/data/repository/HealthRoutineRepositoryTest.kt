package com.favdevs.homcareassist.data.repository

import com.favdevs.homcareassist.auth.AuthenticationService
import com.favdevs.homcareassist.data.database.dao.HealthRoutineDao
import com.favdevs.homcareassist.data.models.HealthRoutine
import com.favdevs.homcareassist.data.models.RoutineCompletion
import com.favdevs.homcareassist.data.models.RoutineType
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
class HealthRoutineRepositoryTest {

    @Mock
    private lateinit var healthRoutineDao: HealthRoutineDao

    @Mock
    private lateinit var authService: AuthenticationService

    private lateinit var healthRoutineRepository: HealthRoutineRepository

    private val testUserId = "test-user-123"
    private val testRoutine = HealthRoutine(
        id = "routine-1",
        userId = testUserId,
        title = "Morning Medication",
        description = "Take morning pills",
        type = RoutineType.MEDICATION,
        scheduledTime = "08:00",
        daysOfWeek = listOf(1, 2, 3, 4, 5), // Monday to Friday
        isActive = true,
        reminderMinutesBefore = 5,
        voicePrompt = "Time for morning medication",
        createdAt = Date(),
        updatedAt = Date()
    )

    private val testCompletion = RoutineCompletion(
        id = "completion-1",
        routineId = "routine-1",
        userId = testUserId,
        completedAt = Date(),
        wasOnTime = true,
        notes = "Completed successfully"
    )

    @Before
    fun setUp() {
        healthRoutineRepository = HealthRoutineRepository(healthRoutineDao, authService)
    }

    @Test
    fun `getActiveRoutines should return flow from dao`() = runTest {
        val expectedRoutines = listOf(testRoutine)
        whenever(healthRoutineDao.getActiveRoutines(testUserId))
            .thenReturn(flowOf(expectedRoutines))

        val result = healthRoutineRepository.getActiveRoutines(testUserId)
        val routines = result.first()

        assert(routines == expectedRoutines)
        verify(healthRoutineDao).getActiveRoutines(testUserId)
    }

    @Test
    fun `getRoutinesByType should return filtered routines`() = runTest {
        val expectedRoutines = listOf(testRoutine)
        whenever(healthRoutineDao.getRoutinesByType(testUserId, RoutineType.MEDICATION))
            .thenReturn(flowOf(expectedRoutines))

        val result = healthRoutineRepository.getRoutinesByType(testUserId, RoutineType.MEDICATION)
        val routines = result.first()

        assert(routines == expectedRoutines)
        verify(healthRoutineDao).getRoutinesByType(testUserId, RoutineType.MEDICATION)
    }

    @Test
    fun `getTodayCompletions should return completions for current day`() = runTest {
        val expectedCompletions = listOf(testCompletion)
        whenever(healthRoutineDao.getCompletionsInDateRange(eq(testUserId), any(), any()))
            .thenReturn(flowOf(expectedCompletions))

        val result = healthRoutineRepository.getTodayCompletions(testUserId)
        val completions = result.first()

        assert(completions == expectedCompletions)
        verify(healthRoutineDao).getCompletionsInDateRange(eq(testUserId), any(), any())
    }

    @Test
    fun `getWeeklyCompletions should return completions for past week`() = runTest {
        val expectedCompletions = listOf(testCompletion)
        whenever(healthRoutineDao.getCompletionsInDateRange(eq(testUserId), any(), any()))
            .thenReturn(flowOf(expectedCompletions))

        val result = healthRoutineRepository.getWeeklyCompletions(testUserId)
        val completions = result.first()

        assert(completions == expectedCompletions)
        verify(healthRoutineDao).getCompletionsInDateRange(eq(testUserId), any(), any())
    }

    @Test
    fun `getRoutineCount should return count from dao`() = runTest {
        whenever(healthRoutineDao.getRoutineCount(testUserId)).thenReturn(5)

        val count = healthRoutineRepository.getRoutineCount(testUserId)

        assert(count == 5)
        verify(healthRoutineDao).getRoutineCount(testUserId)
    }

    @Test
    fun `getRoutineCount should return 0 on exception`() = runTest {
        whenever(healthRoutineDao.getRoutineCount(testUserId))
            .thenThrow(RuntimeException("Database error"))

        val count = healthRoutineRepository.getRoutineCount(testUserId)

        assert(count == 0)
    }

    @Test
    fun `getRoutineCount without userId should use current user`() = runTest {
        whenever(authService.getCurrentUserIdOrDefault()).thenReturn(testUserId)
        whenever(healthRoutineDao.getRoutineCount(testUserId)).thenReturn(3)

        val count = healthRoutineRepository.getRoutineCount()

        assert(count == 3)
        verify(authService).getCurrentUserIdOrDefault()
        verify(healthRoutineDao).getRoutineCount(testUserId)
    }

    @Test
    fun `findRoutineByName should return routine with matching title`() = runTest {
        val routines = listOf(
            testRoutine,
            testRoutine.copy(id = "routine-2", title = "Evening Exercise")
        )
        whenever(healthRoutineDao.getActiveRoutines(testUserId))
            .thenReturn(flowOf(routines))

        val result = healthRoutineRepository.findRoutineByName(testUserId, "Morning")

        assert(result == testRoutine)
        verify(healthRoutineDao).getActiveRoutines(testUserId)
    }

    @Test
    fun `findRoutineByName should return routine with matching type`() = runTest {
        val routines = listOf(testRoutine)
        whenever(healthRoutineDao.getActiveRoutines(testUserId))
            .thenReturn(flowOf(routines))

        val result = healthRoutineRepository.findRoutineByName(testUserId, "MEDICATION")

        assert(result == testRoutine)
    }

    @Test
    fun `findRoutineByName should return routine with partial match`() = runTest {
        val routines = listOf(testRoutine)
        whenever(healthRoutineDao.getActiveRoutines(testUserId))
            .thenReturn(flowOf(routines))

        val result = healthRoutineRepository.findRoutineByName(testUserId, "Medication")

        assert(result == testRoutine)
    }

    @Test
    fun `findRoutineByName should return null when no match found`() = runTest {
        val routines = listOf(testRoutine)
        whenever(healthRoutineDao.getActiveRoutines(testUserId))
            .thenReturn(flowOf(routines))

        val result = healthRoutineRepository.findRoutineByName(testUserId, "Nonexistent")

        assert(result == null)
    }

    @Test
    fun `completeRoutine should be callable without exception`() = runTest {
        val routineId = "routine-123"

        healthRoutineRepository.completeRoutine(testUserId, routineId)
    }
}