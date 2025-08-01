package com.favdevs.homcareassist.config

import com.favdevs.homcareassist.BuildConfig

/**
 * Configuration for AI services
 */
object AIConfig {

    /**
     * Get Gemini AI API Key from BuildConfig
     */
    fun getGeminiApiKey(): String {
        return BuildConfig.GEMINI_API_KEY
    }

    /**
     * Get Google Home OAuth Client ID from BuildConfig
     */
    fun getGoogleHomeClientId(): String {
        return BuildConfig.GOOGLE_HOME_CLIENT_ID
    }

    /**
     * Check if AI features are properly configured
     */
    fun isConfigured(): Boolean {
        val apiKey = getGeminiApiKey()
        return apiKey.isNotBlank() &&
                apiKey != "your_gemini_api_key_here" &&
                apiKey != "YOUR_GEMINI_API_KEY_HERE"
    }

    /**
     * Check if Google Home features are properly configured
     */
    fun isGoogleHomeConfigured(): Boolean {
        val clientId = getGoogleHomeClientId()
        return clientId.isNotBlank() &&
                clientId != "your_google_home_client_id_here"
    }

    /**
     * Get configuration status message
     */
    fun getConfigurationMessage(): String {
        return when {
            isConfigured() && isGoogleHomeConfigured() ->
                "✅ AI Assistant and Smart Home are ready!"

            isConfigured() ->
                "✅ AI Assistant ready | ⚠️ Configure Google Home OAuth in local.properties"

            isGoogleHomeConfigured() ->
                "⚠️ Configure Gemini API key in local.properties | ✅ Smart Home ready"

            else ->
                "⚠️ Configure API keys in local.properties:\n" +
                        "• GEMINI_API_KEY (get from https://makersuite.google.com/app/apikey)\n" +
                        "• GOOGLE_HOME_CLIENT_ID (from Google Cloud Console)"
        }
    }

    /**
     * Get detailed setup instructions
     */
    fun getSetupInstructions(): String {
        return """
            🔧 API Key Setup Instructions:
            
            1. Open local.properties file in project root
            2. Add your API keys:
            
            GEMINI_API_KEY=your_actual_gemini_key_here
            GOOGLE_HOME_CLIENT_ID=your_actual_client_id_here
            
            3. Get Gemini API key:
               • Visit: https://makersuite.google.com/app/apikey
               • Create new API key
               • Copy and paste into local.properties
            
            4. Get Google Home Client ID:
               • Visit: https://console.cloud.google.com/
               • Create OAuth 2.0 credentials
               • Copy Client ID into local.properties
               
            5. Rebuild the app
            
            Note: local.properties is ignored by git for security
        """.trimIndent()
    }
}
