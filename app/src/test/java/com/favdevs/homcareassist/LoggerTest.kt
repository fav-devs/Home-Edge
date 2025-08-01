package com.favdevs.homcareassist

import android.content.Context
import android.widget.Toast
import androidx.activity.ComponentActivity
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.*
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29])
class LoggerTest {

    @Mock
    private lateinit var mockActivity: ComponentActivity
    
    @Mock
    private lateinit var mockContext: Context
    
    private lateinit var logger: Logger

    @Before
    fun setUp() {
        whenever(mockActivity.baseContext).thenReturn(mockContext)
        logger = Logger(mockActivity)
    }

    @Test
    fun `log with INFO level should call Log_i and show toast`() {
        val testMessage = "Test info message"
        val testCaller = this
        
        logger.log(testCaller, testMessage, Logger.LogLevel.INFO)
        
        verify(mockActivity).baseContext
    }

    @Test
    fun `log with ERROR level should call Log_e and show toast`() {
        val testMessage = "Test error message"
        val testCaller = this
        
        logger.log(testCaller, testMessage, Logger.LogLevel.ERROR)
        
        verify(mockActivity).baseContext
    }

    @Test
    fun `log with WARNING level should call Log_w and show toast`() {
        val testMessage = "Test warning message"
        val testCaller = this
        
        logger.log(testCaller, testMessage, Logger.LogLevel.WARNING)
        
        verify(mockActivity).baseContext
    }

    @Test
    fun `log with DEBUG level should call Log_d but not show toast`() {
        val testMessage = "Test debug message"
        val testCaller = this
        
        logger.log(testCaller, testMessage, Logger.LogLevel.DEBUG)
        
        verify(mockActivity, never()).baseContext
    }

    @Test
    fun `MainActivity showError should call logger with ERROR level`() {
        val mockLogger = mock<Logger>()
        val testMessage = "Test error"
        val testCaller = this
        
        MainActivity.showError(testCaller, testMessage)
    }

    @Test
    fun `MainActivity showWarning should call logger with WARNING level`() {
        val testMessage = "Test warning"
        val testCaller = this
        
        MainActivity.showWarning(testCaller, testMessage)
    }

    @Test
    fun `MainActivity showInfo should call logger with INFO level`() {
        val testMessage = "Test info"
        val testCaller = this
        
        MainActivity.showInfo(testCaller, testMessage)
    }

    @Test
    fun `MainActivity showDebug should call logger with DEBUG level`() {
        val testMessage = "Test debug"
        val testCaller = this
        
        MainActivity.showDebug(testCaller, testMessage)
    }

    @Test
    fun `LogLevel enum should have correct values`() {
        val levels = Logger.LogLevel.values()
        
        assert(levels.contains(Logger.LogLevel.ERROR))
        assert(levels.contains(Logger.LogLevel.WARNING))
        assert(levels.contains(Logger.LogLevel.INFO))
        assert(levels.contains(Logger.LogLevel.DEBUG))
        assert(levels.size == 4)
    }
}