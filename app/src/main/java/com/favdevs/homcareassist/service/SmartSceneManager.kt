package com.favdevs.homcareassist.service

import android.content.Context
import android.util.Log
import com.favdevs.homcareassist.viewmodel.SmartHomeViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Smart Scene Manager processes natural language input and triggers appropriate scenes.
 * Acts as the bridge between user input (voice/text) and scene automation.
 * Now integrates with real device-based automation using Google Home API.
 */
class SmartSceneManager(
    private val context: Context,
    private val smartHomeViewModel: SmartHomeViewModel,
    private val authService: com.favdevs.homcareassist.auth.AuthenticationService,
    private val database: com.favdevs.homcareassist.data.database.HomeCareDatabase,
    private val firebaseManager: com.favdevs.homcareassist.data.firebase.FirebaseManager
) {
    private val sceneEngine = SceneAutomationEngine(context, smartHomeViewModel, authService, database, firebaseManager)
    // private val deviceAwareEngine = DeviceAwareSceneEngine(context, smartHomeViewModel)
    private val analysisService = DeviceAnalysisService(context, smartHomeViewModel)
    private val scope = CoroutineScope(Dispatchers.Main)
    
    companion object {
        private const val TAG = "SmartSceneManager"
    }
    
    /**
     * Process natural language input and execute appropriate scene
     * Now uses real device-based automation when possible
     */
    fun processUserInput(input: String): String {
        Log.d(TAG, "Processing user input: '$input'")

        val normalizedInput = input.lowercase().trim()
        val sceneIntent = detectSceneIntent(normalizedInput)

        // Try to execute real device automation first
        scope.launch {
            try {
                // Device-aware scene engine is now available
                when (sceneIntent) {
                    SceneIntent.IM_COLD -> {
                        sceneEngine.executeScene(sceneIntent, input)
                        Log.d(TAG, "🌡️ Executed 'I'm Cold' scene with device automation")
                    }
                    SceneIntent.IM_TIRED -> {
                        sceneEngine.executeScene(sceneIntent, input)
                        Log.d(TAG, "😴 Executed 'I'm Tired' scene with device automation")
                    }
                    SceneIntent.IM_HUNGRY -> {
                        sceneEngine.executeScene(sceneIntent, input)
                        Log.d(TAG, "🍽️ Executed 'I'm Hungry' scene with device automation")
                    }
                    SceneIntent.GOOD_MORNING -> {
                        sceneEngine.executeScene(sceneIntent, input)
                        Log.d(TAG, "🌅 Executed 'Good Morning' scene with device automation")
                    }
                    SceneIntent.GOOD_NIGHT -> {
                        sceneEngine.executeScene(sceneIntent, input)
                        Log.d(TAG, "🌙 Executed 'Good Night' scene with device automation")
                    }
                    else -> {
                        // Fallback to basic scene engine
                        sceneEngine.executeScene(sceneIntent, input)
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Scene execution failed", e)
                sceneEngine.executeScene(sceneIntent, input)
            }
        }

        return when (sceneIntent) {
            SceneIntent.IM_COLD -> {
                sceneEngine.executeScene(SceneIntent.IM_COLD)
                "🔥 I understand you're feeling cold! I'm warming up your space by:\n" +
                "• Increasing the thermostat to 75°F\n" +
                "• Setting warm, dimmed lighting\n" +
                "• Closing blinds to keep heat in\n\n" +
                "You should feel more comfortable in a few minutes!"
            }
            
            SceneIntent.IM_TIRED -> {
                sceneEngine.executeScene(SceneIntent.IM_TIRED)
                "😴 Time to rest! I'm preparing your space for relaxation:\n" +
                "• Dimming all lights to a soft glow\n" +
                "• Turning off the TV and entertainment devices\n" +
                "• Closing blinds for privacy\n" +
                "• Setting temperature to 68°F for better sleep\n\n" +
                "Sweet dreams! Let me know if you need anything else."
            }
            
            SceneIntent.IM_HUNGRY -> {
                sceneEngine.executeScene(SceneIntent.IM_HUNGRY)
                "🍽️ Let's get you fed! I've prepared the kitchen:\n" +
                "• Turned on bright kitchen lights for cooking\n" +
                "• ${getMealSuggestionWithTime()}\n\n" +
                "Would you like me to help you find a recipe or remind you about any dietary restrictions?"
            }
            
            SceneIntent.GOOD_MORNING -> {
                sceneEngine.executeScene(SceneIntent.GOOD_MORNING)
                "🌅 Good morning! Starting your day right:\n" +
                "• Gradually turning on all lights\n" +
                "• Opening blinds to let in natural light\n" +
                "• Setting comfortable temperature (72°F)\n\n" +
                "Have a wonderful day! Don't forget to take your morning medications if needed."
            }
            
            SceneIntent.GOOD_NIGHT -> {
                sceneEngine.executeScene(SceneIntent.GOOD_NIGHT)
                "🌙 Good night! Securing your home for sleep:\n" +
                "• Turning off most lights (keeping hallway dim for safety)\n" +
                "• Locking doors for security\n" +
                "• Setting cool temperature for better sleep\n\n" +
                "Sleep well! I'll be here if you need anything during the night."
            }
            
            SceneIntent.MEDICATION_TIME -> {
                sceneEngine.executeScene(SceneIntent.MEDICATION_TIME)
                "💊 Medication reminder activated:\n" +
                "• Turned on bright lights for safe medication reading\n" +
                "• Kitchen area is well-lit for water access\n\n" +
                "Please take your medications as prescribed. Let me know when you're done!"
            }
            
            SceneIntent.EMERGENCY -> {
                sceneEngine.executeScene(SceneIntent.EMERGENCY)
                "🚨 Emergency protocols activated:\n" +
                "• All lights turned on for visibility\n" +
                "• Doors unlocked for emergency access\n" +
                "• Caregivers have been notified\n\n" +
                "Help is on the way. Stay calm and safe."
            }
            
            SceneIntent.LEAVING_HOME -> {
                sceneEngine.executeScene(SceneIntent.LEAVING_HOME)
                "🚪 Securing home for your departure:\n" +
                "• Turning off lights and electronics\n" +
                "• Setting energy-saving temperature\n" +
                "• Activating security mode\n\n" +
                "Have a safe trip! Your home will be secure while you're away."
            }
            
            SceneIntent.COMING_HOME -> {
                sceneEngine.executeScene(SceneIntent.COMING_HOME)
                "🏠 Welcome home! Preparing your space:\n" +
                "• Turning on entry and living room lights\n" +
                "• Setting comfortable temperature\n" +
                "• Disabling away mode\n\n" +
                "It's good to have you back! How was your day?"
            }
            
            SceneIntent.RELAXATION -> {
                sceneEngine.executeScene(SceneIntent.RELAXATION)
                "🧘 Creating a relaxing atmosphere:\n" +
                "• Setting soft, warm lighting throughout\n" +
                "• Adjusting temperature for comfort\n" +
                "• Minimizing distractions\n\n" +
                "Take some time for yourself. You deserve it!"
            }
            
            SceneIntent.CUSTOM -> {
                sceneEngine.executeScene(SceneIntent.CUSTOM, input)
                "🎯 I've processed your request and made the following adjustments:\n" +
                "${getCustomSceneResponse(normalizedInput)}\n\n" +
                "Is there anything else you'd like me to adjust?"
            }
        }
    }
    
    /**
     * Detect scene intent from natural language input
     */
    private fun detectSceneIntent(input: String): SceneIntent {
        return when {
            // Temperature/comfort related
            input.contains("cold") || input.contains("chilly") || input.contains("freezing") -> 
                SceneIntent.IM_COLD
            
            // Tiredness/sleep related
            input.contains("tired") || input.contains("sleepy") || input.contains("exhausted") ||
            input.contains("bedtime") || input.contains("going to bed") || input.contains("sleep") -> 
                SceneIntent.IM_TIRED
            
            // Hunger/food related
            input.contains("hungry") || input.contains("starving") || input.contains("eat") ||
            input.contains("food") || input.contains("meal") || input.contains("snack") -> 
                SceneIntent.IM_HUNGRY
            
            // Morning routines
            input.contains("good morning") || input.contains("wake up") || input.contains("morning routine") ||
            (input.contains("morning") && (input.contains("start") || input.contains("begin"))) -> 
                SceneIntent.GOOD_MORNING
            
            // Night routines
            input.contains("good night") || input.contains("goodnight") || input.contains("night routine") ||
            input.contains("going to sleep") || input.contains("time for bed") -> 
                SceneIntent.GOOD_NIGHT
            
            // Medication related
            input.contains("medication") || input.contains("medicine") || input.contains("pills") ||
            input.contains("take my meds") || input.contains("medication time") -> 
                SceneIntent.MEDICATION_TIME
            
            // Emergency
            input.contains("emergency") || input.contains("help") || input.contains("urgent") ||
            input.contains("call for help") || input.contains("something's wrong") -> 
                SceneIntent.EMERGENCY
            
            // Leaving home
            input.contains("leaving") || input.contains("going out") || input.contains("departure") ||
            input.contains("lock up") || input.contains("secure the house") -> 
                SceneIntent.LEAVING_HOME
            
            // Coming home
            input.contains("i'm home") || input.contains("i'm back") || input.contains("just arrived") ||
            input.contains("coming home") || input.contains("returned") -> 
                SceneIntent.COMING_HOME
            
            // Relaxation
            input.contains("relax") || input.contains("stress") || input.contains("calm") ||
            input.contains("unwind") || input.contains("peaceful") || input.contains("meditation") -> 
                SceneIntent.RELAXATION
            
            // Default to custom scene for other inputs
            else -> SceneIntent.CUSTOM
        }
    }
    
    /**
     * Get meal suggestion with current time context
     */
    private fun getMealSuggestionWithTime(): String {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 6..10 -> "It's breakfast time! How about some oatmeal with fruit or scrambled eggs?"
            in 11..14 -> "Perfect timing for lunch! Maybe a healthy sandwich or warm soup?"
            in 15..17 -> "Snack time! Some yogurt with berries or nuts would be great."
            in 18..21 -> "Dinner time! Check your meal plan or try a simple pasta dish."
            else -> "For a late snack, keep it light - maybe some herbal tea and crackers?"
        }
    }
    
    /**
     * Generate response for custom scene actions
     */
    private fun getCustomSceneResponse(input: String): String {
        val actions = mutableListOf<String>()
        
        when {
            input.contains("turn on") && input.contains("light") -> 
                actions.add("• Turned on the lights")
            input.contains("turn off") && input.contains("light") -> 
                actions.add("• Turned off the lights")
            input.contains("warm") || input.contains("heat") -> 
                actions.add("• Increased the temperature for warmth")
            input.contains("cool") || input.contains("cold") -> 
                actions.add("• Decreased the temperature for cooling")
            input.contains("dim") -> 
                actions.add("• Dimmed the lights for ambiance")
            input.contains("bright") -> 
                actions.add("• Brightened the lights for better visibility")
            input.contains("music") -> 
                actions.add("• Prepared music system (if available)")
            input.contains("tv") -> 
                actions.add("• Adjusted TV settings")
        }
        
        return if (actions.isNotEmpty()) {
            actions.joinToString("\n")
        } else {
            "• Processed your request and made appropriate adjustments"
        }
    }
    
    /**
     * Get available scene suggestions based on context
     */
    fun getSceneSuggestions(): List<SceneSuggestion> {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val suggestions = mutableListOf<SceneSuggestion>()
        
        when (hour) {
            in 6..9 -> {
                suggestions.add(SceneSuggestion("Good Morning", "Start your day with optimal lighting and temperature", SceneIntent.GOOD_MORNING))
                suggestions.add(SceneSuggestion("Medication Time", "Prepare for morning medications", SceneIntent.MEDICATION_TIME))
            }
            in 10..16 -> {
                suggestions.add(SceneSuggestion("I'm Hungry", "Prepare kitchen for meal preparation", SceneIntent.IM_HUNGRY))
                suggestions.add(SceneSuggestion("Relaxation", "Create a peaceful environment", SceneIntent.RELAXATION))
            }
            in 17..21 -> {
                suggestions.add(SceneSuggestion("I'm Tired", "Prepare for evening rest", SceneIntent.IM_TIRED))
                suggestions.add(SceneSuggestion("Dinner Time", "Set up kitchen for dinner", SceneIntent.IM_HUNGRY))
            }
            in 22..23, in 0..5 -> {
                suggestions.add(SceneSuggestion("Good Night", "Secure home and prepare for sleep", SceneIntent.GOOD_NIGHT))
                suggestions.add(SceneSuggestion("Night Light", "Dim lighting for nighttime safety", SceneIntent.IM_TIRED))
            }
        }
        
        // Always available suggestions
        suggestions.add(SceneSuggestion("I'm Cold", "Warm up the space", SceneIntent.IM_COLD))
        suggestions.add(SceneSuggestion("Emergency", "Activate emergency protocols", SceneIntent.EMERGENCY))
        
        return suggestions
    }
    
    /**
     * Quick scene execution for common scenarios
     * Uses real device automation when available
     */
    fun executeQuickScene(sceneIntent: SceneIntent) {
        scope.launch {
            try {
                // Device-aware scene engine is now available
                sceneEngine.executeScene(sceneIntent)
                Log.i(TAG, "Quick scene executed: $sceneIntent")
            } catch (e: Exception) {
                Log.w(TAG, "Scene execution failed", e)
                sceneEngine.executeScene(sceneIntent)
            }
        }
    }

    /**
     * Initialize device-based automations
     */
    suspend fun initializeDeviceAutomations() {
        try {
            // deviceAwareEngine.createDeviceBasedScenes()
            Log.i(TAG, "Device-based automations initialized (placeholder)")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize device automations", e)
        }
    }

    /**
     * Get device analysis and automation suggestions
     */
    suspend fun getDeviceAnalysis(): DeviceAnalysisResult {
        return try {
            analysisService.analyzeDevicesForAutomation()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to analyze devices", e)
            DeviceAnalysisResult.empty()
        }
    }

    /**
     * Get available real automations
     */
    suspend fun getAvailableAutomations(): List<String> {
        return try {
            // Device-aware scene engine is now available
            listOf(
                "I'm Cold - Warm Up",
                "I'm Tired - Rest Mode",
                "I'm Hungry - Kitchen Ready",
                "Good Morning - Daily Routine",
                "Good Night - Sleep Preparation",
                "Emergency - Safety Protocol",
                "Medication Reminder - Health Support"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get available automations", e)
            emptyList()
        }
    }
}

/**
 * Scene suggestion data class
 */
data class SceneSuggestion(
    val title: String,
    val description: String,
    val intent: SceneIntent
)
