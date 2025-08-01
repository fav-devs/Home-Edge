/* Copyright 2025 Google LLC

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    https://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
*/

package com.favdevs.homcareassist

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.favdevs.homcareassist.data.database.HomeCareDatabase
import com.favdevs.homcareassist.data.firebase.FirebaseManager
import com.favdevs.homcareassist.data.firebase.FirebaseRepository
import com.favdevs.homcareassist.ui.theme.GoogleHomeAPISampleAppTheme
import com.favdevs.homcareassist.ui.theme.HomeCareAssistTheme
import com.favdevs.homcareassist.test.GeminiLiveTestScreen
import com.favdevs.homcareassist.view.HomeAppView
import com.favdevs.homcareassist.view.homecare.ModernHomeCareMainView
import com.favdevs.homcareassist.view.homecare.HomeCareNavigation
import com.favdevs.homcareassist.viewmodel.HomeAppViewModel
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {

    private lateinit var homeApp: HomeApp
    private lateinit var homeAppVM: HomeAppViewModel
    private lateinit var homeCareDatabase: HomeCareDatabase
    private lateinit var firebaseManager: FirebaseManager
    private lateinit var firebaseRepository: FirebaseRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize logger for logging and displaying messages:
        logger = Logger(this)

        // Initialize the main app class to interact with the APIs:
        homeApp = HomeApp(baseContext, lifecycleScope, this)
        // Initialize the viewmodel representing the main app:
        homeAppVM = HomeAppViewModel(homeApp)
        // Initialize the HomeCare database:
        homeCareDatabase = HomeCareDatabase.getDatabase(this)

        // Initialize Firebase Repository first
        firebaseRepository = FirebaseRepository(
            FirebaseFirestore.getInstance(),
            FirebaseAuth.getInstance()
        )
        
        // Initialize Firebase Manager with repository
        firebaseManager = FirebaseManager(this, firebaseRepository)

        // Configure edge-to-edge display with proper insets handling
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // Configure status bar for dark theme
        val windowInsetsController = WindowInsetsControllerCompat(window, window.decorView)
        windowInsetsController.isAppearanceLightStatusBars = false // Dark status bar content

        // Set the content of the screen to display the HomeCare Assist app:
        setContent {
            HomeCareAssistTheme(darkTheme = true) {
                // Use the new HomeCare navigation system directly without Surface wrapper
                // HomeCareNavigation handles its own background and padding
                HomeCareNavigation(homeApp = homeAppVM.homeApp)
            }
        }
    }


    companion object {
        private lateinit var logger: Logger

        // Exposed utility functions for logging and displaying messages:
        fun showError(caller: Any, message: String) {
            logger.log(caller, message, Logger.LogLevel.ERROR)
        }

        fun showWarning(caller: Any, message: String) {
            logger.log(caller, message, Logger.LogLevel.WARNING)
        }

        fun showInfo(caller: Any, message: String) {
            logger.log(caller, message, Logger.LogLevel.INFO)
        }

        fun showDebug(caller: Any, message: String) {
            logger.log(caller, message, Logger.LogLevel.DEBUG)
        }
    }
}

/*  Logger - Utility class for logging and displaying messages
*   This helps us to communicate unexpected states on screen, as well as to record them appropriately
*   so when it comes you to report an issue we can make sure the states are captured in adb logs.
*  */
class Logger(val activity: ComponentActivity) {

    enum class LogLevel {
        ERROR,
        WARNING,
        INFO,
        DEBUG
    }

    fun log(caller: Any, message: String, level: LogLevel) {
        // Log the message in accordance to its level:
        when (level) {
            LogLevel.ERROR -> Log.e(caller.javaClass.name, message)
            LogLevel.WARNING -> Log.w(caller.javaClass.name, message)
            LogLevel.INFO -> Log.i(caller.javaClass.name, message)
            LogLevel.DEBUG -> Log.d(caller.javaClass.name, message)
        }
        // For levels above debug, Also show the message on screen:
        if (level != LogLevel.DEBUG)
            Toast.makeText(activity.baseContext, message, Toast.LENGTH_LONG).show()
    }
}

// Old navigation system removed - now using HomeCareNavigation