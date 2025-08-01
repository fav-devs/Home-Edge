package com.favdevs.homcareassist.data.database

import androidx.room.withTransaction
import com.favdevs.homcareassist.auth.AuthenticationService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Database optimization utilities for better performance
 */
@Singleton
class DatabaseOptimizer @Inject constructor(
    private val database: HomeCareDatabase,
    private val authService: AuthenticationService
) {

    /**
     * Execute database operations on IO dispatcher for better performance
     */
    suspend fun <T> executeOnIO(block: suspend () -> T): T {
        return withContext(Dispatchers.IO) {
            block()
        }
    }

    /**
     * Execute multiple operations in a single transaction
     */
    suspend fun <T> executeInTransaction(block: suspend () -> T): T {
        return database.withTransaction {
            block()
        }
    }

    /**
     * Optimize flow operations with proper dispatchers
     */
    fun <T> optimizeFlow(flow: Flow<T>): Flow<T> {
        return flow.flowOn(Dispatchers.IO)
    }

    /**
     * Batch insert operations for better performance
     */
    suspend fun <T> batchInsert(
        items: List<T>,
        batchSize: Int = 100,
        insertOperation: suspend (List<T>) -> Unit
    ) {
        executeOnIO {
            items.chunked(batchSize).forEach { batch ->
                executeInTransaction {
                    insertOperation(batch)
                }
            }
        }
    }

    /**
     * Paginated query helper
     */
    fun <T> paginatedQuery(
        pageSize: Int = 50,
        queryFunction: (limit: Int, offset: Int) -> Flow<List<T>>
    ): Flow<List<T>> {
        return queryFunction(pageSize, 0).flowOn(Dispatchers.IO)
    }

    /**
     * Cache frequently accessed data
     */
    private val cache = mutableMapOf<String, Any>()

    fun <T> getCachedData(key: String): T? {
        @Suppress("UNCHECKED_CAST")
        return cache[key] as? T
    }

    fun <T> setCachedData(key: String, data: T) {
        cache[key] = data as Any
    }

    fun clearCache() {
        cache.clear()
    }

    /**
     * Memory-efficient data loading with caching
     */
    suspend fun <T> loadWithCache(
        cacheKey: String,
        loader: suspend () -> T,
        cacheTimeout: Long = 5 * 60 * 1000 // 5 minutes
    ): T {
        val cached = getCachedData<CachedData<T>>(cacheKey)
        
        return if (cached != null && System.currentTimeMillis() - cached.timestamp < cacheTimeout) {
            cached.data
        } else {
            val data = executeOnIO { loader() }
            setCachedData(cacheKey, CachedData(data, System.currentTimeMillis()))
            data
        }
    }

    /**
     * Optimize database queries with proper indexing hints
     */
    fun optimizeQueries() {
        // This would typically involve database-specific optimizations
        // For Room, we rely on proper @Index annotations in entities
    }

    /**
     * Clean up old data to maintain performance
     */
    suspend fun cleanupOldData(daysToKeep: Int = 30) {
        executeInTransaction {
            val cutoffTime = System.currentTimeMillis() - (daysToKeep * 24 * 60 * 60 * 1000L)

            // Clean up old activity logs (this method exists)
            database.activityDao().deleteOldActivities("", cutoffTime)

            // Add cleanup methods to other DAOs
            val currentUserId = authService.getCurrentUserIdOrDefault()
            // Note: These methods would need to be added to the DAOs if needed
            // database.medicationDao().deleteOldIntakes(currentUserId, cutoffTime)
            // database.healthRoutineDao().deleteOldCompletions(currentUserId, cutoffTime)
        }
    }

    /**
     * Database health check
     */
    suspend fun performHealthCheck(): DatabaseHealth {
        return executeOnIO {
            val currentUserId = authService.getCurrentUserIdOrDefault()
            // Use the new count methods from the DAOs
            val medicationCount = database.medicationDao().getMedicationCount(currentUserId)
            val routineCount = database.healthRoutineDao().getRoutineCount(currentUserId)
            val deviceCount = database.smartHomeDao().getTotalDeviceCount(currentUserId)
            
            DatabaseHealth(
                totalMedications = medicationCount,
                totalRoutines = routineCount,
                totalDevices = deviceCount,
                cacheSize = cache.size,
                lastOptimized = System.currentTimeMillis()
            )
        }
    }

    /**
     * Vacuum database for better performance (SQLite specific)
     */
    suspend fun vacuumDatabase() {
        executeOnIO {
            // Room doesn't directly expose VACUUM, but we can use raw query
            try {
                database.openHelper.writableDatabase.execSQL("VACUUM")
            } catch (e: Exception) {
                // Handle vacuum errors gracefully
            }
        }
    }
}

/**
 * Cached data wrapper
 */
private data class CachedData<T>(
    val data: T,
    val timestamp: Long
)

/**
 * Database health information
 */
data class DatabaseHealth(
    val totalMedications: Int,
    val totalRoutines: Int,
    val totalDevices: Int,
    val cacheSize: Int,
    val lastOptimized: Long
)

/**
 * Extension functions for DAO optimization
 */

// Add these methods to existing DAOs for cleanup operations
interface OptimizedMedicationDao {
    suspend fun deleteOldIntakes(cutoffTime: Long)
    suspend fun getMedicationCount(): Int
}

interface OptimizedHealthRoutineDao {
    suspend fun deleteOldCompletions(cutoffTime: Long)
    suspend fun getRoutineCount(): Int
}

interface OptimizedSmartHomeDao {
    suspend fun getDeviceCount(): Int
}

interface OptimizedActivityDao {
    suspend fun deleteOldLogs(cutoffTime: Long)
}

/**
 * Performance monitoring for database operations
 */
class DatabasePerformanceMonitor {
    private val operationTimes = mutableMapOf<String, MutableList<Long>>()

    fun recordOperation(operationName: String, duration: Long) {
        operationTimes.getOrPut(operationName) { mutableListOf() }.add(duration)
    }

    fun getAverageTime(operationName: String): Double {
        val times = operationTimes[operationName] ?: return 0.0
        return times.average()
    }

    fun getSlowOperations(thresholdMs: Long = 100): Map<String, Double> {
        return operationTimes.mapValues { it.value.average() }
            .filter { it.value > thresholdMs }
    }

    fun reset() {
        operationTimes.clear()
    }
}

/**
 * Inline function for measuring database operation performance
 */
inline fun <T> measureDatabaseOperation(
    operationName: String,
    monitor: DatabasePerformanceMonitor,
    operation: () -> T
): T {
    val startTime = System.currentTimeMillis()
    val result = operation()
    val duration = System.currentTimeMillis() - startTime
    monitor.recordOperation(operationName, duration)
    return result
}
