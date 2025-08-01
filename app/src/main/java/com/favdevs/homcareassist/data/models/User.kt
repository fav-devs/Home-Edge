package com.favdevs.homcareassist.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

/**
 * User entity representing the elderly person using HomeCare Assist
 */
@Entity(tableName = "users")
data class User(
    @PrimaryKey
    val id: String,
    val name: String,
    val dateOfBirth: Date,
    val profileImageUrl: String? = null,
    val emergencyPhrase: String = "Help me",
    val preferredLanguage: String = "en",
    val accessibilitySettings: AccessibilitySettings = AccessibilitySettings(),
    val createdAt: Date = Date(),
    val updatedAt: Date = Date()
)

/**
 * Accessibility settings for elderly users
 */
data class AccessibilitySettings(
    val largeText: Boolean = true,
    val highContrast: Boolean = false,
    val voiceEnabled: Boolean = true,
    val hapticFeedback: Boolean = true,
    val slowAnimations: Boolean = true
)
