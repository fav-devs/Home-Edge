package com.favdevs.homcareassist.service

import android.app.ActivityManager
import android.content.Context
import android.os.Debug
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * Service for monitoring app performance and memory usage
 */
class PerformanceMonitoringService(private val context: Context) {
    
    private val scope = CoroutineScope(Dispatchers.Default)
    private var monitoringJob: Job? = null
    
    private val _performanceMetrics = MutableStateFlow(PerformanceMetrics())
    val performanceMetrics: StateFlow<PerformanceMetrics> = _performanceMetrics.asStateFlow()
    
    private val operationTimes = ConcurrentHashMap<String, MutableList<Long>>()
    private val frameDrops = mutableListOf<Long>()
    
    companion object {
        private const val TAG = "PerformanceMonitor"
        private const val MONITORING_INTERVAL = 5000L // 5 seconds
        private const val MAX_OPERATION_HISTORY = 100
    }
    
    /**
     * Start performance monitoring
     */
    fun startMonitoring() {
        if (monitoringJob?.isActive == true) return
        
        monitoringJob = scope.launch {
            while (true) {
                collectMetrics()
                delay(MONITORING_INTERVAL)
            }
        }
        
        Log.i(TAG, "Performance monitoring started")
    }
    
    /**
     * Stop performance monitoring
     */
    fun stopMonitoring() {
        monitoringJob?.cancel()
        monitoringJob = null
        Log.i(TAG, "Performance monitoring stopped")
    }
    
    /**
     * Record operation timing
     */
    fun recordOperation(operationName: String, durationMs: Long) {
        val times = operationTimes.getOrPut(operationName) { mutableListOf() }
        
        synchronized(times) {
            times.add(durationMs)
            // Keep only recent operations
            if (times.size > MAX_OPERATION_HISTORY) {
                times.removeAt(0)
            }
        }
        
        // Log slow operations
        if (durationMs > 100) {
            Log.w(TAG, "Slow operation detected: $operationName took ${durationMs}ms")
        }
    }
    
    /**
     * Record frame drop
     */
    fun recordFrameDrop(timestamp: Long) {
        synchronized(frameDrops) {
            frameDrops.add(timestamp)
            // Keep only recent frame drops (last 60 seconds)
            val cutoff = System.currentTimeMillis() - 60000
            frameDrops.removeAll { it < cutoff }
        }
    }
    
    /**
     * Collect current performance metrics
     */
    private fun collectMetrics() {
        try {
            val memoryInfo = getMemoryInfo()
            val cpuUsage = getCpuUsage()
            val averageOperationTimes = getAverageOperationTimes()
            val recentFrameDrops = getRecentFrameDrops()
            
            val metrics = PerformanceMetrics(
                memoryUsageMB = memoryInfo.usedMemoryMB,
                availableMemoryMB = memoryInfo.availableMemoryMB,
                cpuUsagePercent = cpuUsage,
                averageOperationTimes = averageOperationTimes,
                frameDropsPerMinute = recentFrameDrops,
                timestamp = System.currentTimeMillis()
            )
            
            _performanceMetrics.value = metrics
            
            // Log warnings for performance issues
            checkPerformanceThresholds(metrics)
            
        } catch (e: Exception) {
            Log.e(TAG, "Error collecting performance metrics", e)
        }
    }
    
    /**
     * Get memory usage information
     */
    private fun getMemoryInfo(): MemoryInfo {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        
        val runtime = Runtime.getRuntime()
        val usedMemory = runtime.totalMemory() - runtime.freeMemory()
        val availableMemory = runtime.maxMemory() - usedMemory
        
        return MemoryInfo(
            usedMemoryMB = (usedMemory / 1024 / 1024).toInt(),
            availableMemoryMB = (availableMemory / 1024 / 1024).toInt(),
            totalMemoryMB = (runtime.maxMemory() / 1024 / 1024).toInt()
        )
    }
    
    /**
     * Get CPU usage (simplified estimation)
     */
    private fun getCpuUsage(): Float {
        // This is a simplified CPU usage estimation
        // In a real app, you might use more sophisticated methods
        return try {
            val startTime = Debug.threadCpuTimeNanos()
            Thread.sleep(100)
            val endTime = Debug.threadCpuTimeNanos()
            val cpuTime = (endTime - startTime) / 1_000_000f // Convert to milliseconds
            (cpuTime / 100f) * 100f // Percentage of 100ms sample
        } catch (e: Exception) {
            0f
        }
    }
    
    /**
     * Get average operation times
     */
    private fun getAverageOperationTimes(): Map<String, Double> {
        return operationTimes.mapValues { (_, times) ->
            synchronized(times) {
                if (times.isEmpty()) 0.0 else times.average()
            }
        }
    }
    
    /**
     * Get recent frame drops count
     */
    private fun getRecentFrameDrops(): Int {
        synchronized(frameDrops) {
            val oneMinuteAgo = System.currentTimeMillis() - 60000
            return frameDrops.count { it > oneMinuteAgo }
        }
    }
    
    /**
     * Check performance thresholds and log warnings
     */
    private fun checkPerformanceThresholds(metrics: PerformanceMetrics) {
        // Memory warning
        if (metrics.memoryUsageMB > 200) {
            Log.w(TAG, "High memory usage: ${metrics.memoryUsageMB}MB")
        }
        
        // CPU warning
        if (metrics.cpuUsagePercent > 80) {
            Log.w(TAG, "High CPU usage: ${metrics.cpuUsagePercent}%")
        }
        
        // Frame drops warning
        if (metrics.frameDropsPerMinute > 10) {
            Log.w(TAG, "High frame drops: ${metrics.frameDropsPerMinute} drops per minute")
        }
        
        // Slow operations warning
        metrics.averageOperationTimes.forEach { (operation, avgTime) ->
            if (avgTime > 200) {
                Log.w(TAG, "Slow operation: $operation averages ${avgTime}ms")
            }
        }
    }
    
    /**
     * Get performance summary
     */
    fun getPerformanceSummary(): PerformanceSummary {
        val metrics = _performanceMetrics.value
        val slowOperations = metrics.averageOperationTimes.filter { it.value > 100 }
        
        return PerformanceSummary(
            overallHealth = calculateOverallHealth(metrics),
            memoryHealth = if (metrics.memoryUsageMB < 150) "Good" else if (metrics.memoryUsageMB < 250) "Warning" else "Critical",
            cpuHealth = if (metrics.cpuUsagePercent < 50) "Good" else if (metrics.cpuUsagePercent < 80) "Warning" else "Critical",
            uiHealth = if (metrics.frameDropsPerMinute < 5) "Good" else if (metrics.frameDropsPerMinute < 15) "Warning" else "Critical",
            slowOperations = slowOperations,
            recommendations = generateRecommendations(metrics)
        )
    }
    
    /**
     * Calculate overall health score
     */
    private fun calculateOverallHealth(metrics: PerformanceMetrics): String {
        var score = 100
        
        // Deduct points for high memory usage
        if (metrics.memoryUsageMB > 150) score -= 20
        if (metrics.memoryUsageMB > 250) score -= 30
        
        // Deduct points for high CPU usage
        if (metrics.cpuUsagePercent > 50) score -= 15
        if (metrics.cpuUsagePercent > 80) score -= 25
        
        // Deduct points for frame drops
        if (metrics.frameDropsPerMinute > 5) score -= 10
        if (metrics.frameDropsPerMinute > 15) score -= 20
        
        // Deduct points for slow operations
        val slowOps = metrics.averageOperationTimes.count { it.value > 100 }
        score -= slowOps * 5
        
        return when {
            score >= 80 -> "Excellent"
            score >= 60 -> "Good"
            score >= 40 -> "Fair"
            else -> "Poor"
        }
    }
    
    /**
     * Generate performance recommendations
     */
    private fun generateRecommendations(metrics: PerformanceMetrics): List<String> {
        val recommendations = mutableListOf<String>()
        
        if (metrics.memoryUsageMB > 200) {
            recommendations.add("Consider reducing memory usage by optimizing image loading and caching")
        }
        
        if (metrics.cpuUsagePercent > 70) {
            recommendations.add("Optimize CPU-intensive operations and consider background processing")
        }
        
        if (metrics.frameDropsPerMinute > 10) {
            recommendations.add("Optimize UI rendering and reduce complex animations")
        }
        
        val slowOps = metrics.averageOperationTimes.filter { it.value > 150 }
        if (slowOps.isNotEmpty()) {
            recommendations.add("Optimize slow operations: ${slowOps.keys.joinToString(", ")}")
        }
        
        if (recommendations.isEmpty()) {
            recommendations.add("Performance is optimal!")
        }
        
        return recommendations
    }
}

/**
 * Performance metrics data class
 */
data class PerformanceMetrics(
    val memoryUsageMB: Int = 0,
    val availableMemoryMB: Int = 0,
    val cpuUsagePercent: Float = 0f,
    val averageOperationTimes: Map<String, Double> = emptyMap(),
    val frameDropsPerMinute: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Memory information data class
 */
private data class MemoryInfo(
    val usedMemoryMB: Int,
    val availableMemoryMB: Int,
    val totalMemoryMB: Int
)

/**
 * Performance summary data class
 */
data class PerformanceSummary(
    val overallHealth: String,
    val memoryHealth: String,
    val cpuHealth: String,
    val uiHealth: String,
    val slowOperations: Map<String, Double>,
    val recommendations: List<String>
)

/**
 * Extension function for easy operation timing
 */
inline fun <T> PerformanceMonitoringService.measureOperation(
    operationName: String,
    operation: () -> T
): T {
    val startTime = System.currentTimeMillis()
    val result = operation()
    val duration = System.currentTimeMillis() - startTime
    recordOperation(operationName, duration)
    return result
}
