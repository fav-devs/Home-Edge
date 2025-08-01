package com.favdevs.homcareassist.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.favdevs.homcareassist.data.database.dao.ActivityDao
import com.favdevs.homcareassist.data.database.dao.EmergencyDao
import com.favdevs.homcareassist.data.database.dao.HealthRoutineDao
import com.favdevs.homcareassist.data.database.dao.MedicationDao
import com.favdevs.homcareassist.data.database.dao.SmartHomeDao
import com.favdevs.homcareassist.data.database.dao.UserDao
import com.favdevs.homcareassist.data.models.ActivityLog
import com.favdevs.homcareassist.data.models.AutomationConfig
import com.favdevs.homcareassist.data.models.AutomationRule
import com.favdevs.homcareassist.data.models.DeviceState
import com.favdevs.homcareassist.data.models.EmergencyAlert
import com.favdevs.homcareassist.data.models.EmergencyContact
import com.favdevs.homcareassist.data.models.HealthRoutine
import com.favdevs.homcareassist.data.models.Medication
import com.favdevs.homcareassist.data.models.MedicationIntake
import com.favdevs.homcareassist.data.models.RoutineCompletion
import com.favdevs.homcareassist.data.models.SmartDevice
import com.favdevs.homcareassist.data.models.SmartRoom
import com.favdevs.homcareassist.data.models.SmartScene
import com.favdevs.homcareassist.data.models.User
import com.favdevs.homcareassist.data.models.WellnessSummary

/**
 * Room database for HomeCare Assist application
 */
@Database(
    entities = [
        User::class,
        HealthRoutine::class,
        RoutineCompletion::class,
        Medication::class,
        MedicationIntake::class,
        EmergencyContact::class,
        EmergencyAlert::class,
        ActivityLog::class,
        WellnessSummary::class,
        SmartDevice::class,
        DeviceState::class,
        SmartRoom::class,
        AutomationRule::class,
        AutomationConfig::class,
        SmartScene::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class HomeCareDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun healthRoutineDao(): HealthRoutineDao
    abstract fun medicationDao(): MedicationDao
    abstract fun smartHomeDao(): SmartHomeDao
    abstract fun emergencyDao(): EmergencyDao
    abstract fun activityDao(): ActivityDao
    abstract fun automationConfigDao(): AutomationConfigDao

    companion object {
        @Volatile
        private var INSTANCE: HomeCareDatabase? = null

        fun getDatabase(context: Context): HomeCareDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    HomeCareDatabase::class.java,
                    "homecare_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
