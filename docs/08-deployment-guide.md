# Deployment Guide

## 🚀 **Overview**

This guide covers the complete deployment process for HomeCare Assist, from development setup to production release on the Google Play Store. It includes build configuration, testing procedures, and distribution strategies.

## 🛠️ **Development Setup**

### **Prerequisites**
- **Android Studio**: Arctic Fox (2020.3.1) or later
- **JDK**: Java 11 or later
- **Android SDK**: API 24+ (Android 7.0+)
- **Git**: Version control system
- **Google Cloud Account**: For Firebase and Google Home APIs

### **Project Setup**
```bash
# Clone the repository
git clone https://github.com/your-org/homecare-assist.git
cd homecare-assist

# Create local.properties file
echo "GEMINI_API_KEY=your_gemini_api_key_here" >> local.properties
echo "sdk.dir=/path/to/android/sdk" >> local.properties

# Sync project with Gradle files
./gradlew sync
```

### **Configuration Files**

#### **google-services.json**
```json
{
  "project_info": {
    "project_number": "71044806012",
    "project_id": "homecare-assist-3390e",
    "storage_bucket": "homecare-assist-3390e.appspot.com"
  },
  "client": [{
    "client_info": {
      "mobilesdk_app_id": "1:71044806012:android:abcdef123456789",
      "android_client_info": {
        "package_name": "com.example.googlehomeapisampleapp"
      }
    },
    "oauth_client": [{
      "client_id": "71044806012-6f310mpea2imsnjd38lqef69p45vuciv.apps.googleusercontent.com",
      "client_type": 3
    }]
  }]
}
```

#### **local.properties**
```properties
sdk.dir=/Users/username/Library/Android/sdk
GEMINI_API_KEY=your_actual_gemini_api_key
GOOGLE_HOME_CLIENT_ID=your_google_home_oauth_client_id
```

## 🏗️ **Build Configuration**

### **Build Variants**

```kotlin
// app/build.gradle.kts
android {
    buildTypes {
        debug {
            isDebuggable = true
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            buildConfigField("String", "API_BASE_URL", "\"https://api-dev.homecare-assist.com\"")
        }
        
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            buildConfigField("String", "API_BASE_URL", "\"https://api.homecare-assist.com\"")
            
            signingConfig = signingConfigs.getByName("release")
        }
        
        staging {
            initWith(getByName("release"))
            applicationIdSuffix = ".staging"
            versionNameSuffix = "-staging"
            buildConfigField("String", "API_BASE_URL", "\"https://api-staging.homecare-assist.com\"")
        }
    }
}
```

### **Signing Configuration**

```kotlin
android {
    signingConfigs {
        create("release") {
            storeFile = file("../keystore/homecare-release.jks")
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS")
            keyPassword = System.getenv("KEY_PASSWORD")
        }
    }
}
```

## 🔐 **Security Setup**

### **Keystore Generation**
```bash
# Generate release keystore
keytool -genkey -v -keystore homecare-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias homecare-key

# Get SHA-1 fingerprint for Google services
keytool -list -v -keystore homecare-release.jks -alias homecare-key
```

### **ProGuard Configuration**
```proguard
# app/proguard-rules.pro

# Keep Room database classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao class *

# Keep Retrofit and OkHttp classes
-keep class retrofit2.** { *; }
-keep class okhttp3.** { *; }

# Keep Firebase classes
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }

# Keep Google Home SDK classes
-keep class com.google.home.** { *; }

# Keep Gemini AI classes
-keep class com.google.ai.client.generativeai.** { *; }
```

## 🧪 **Testing Strategy**

### **Automated Testing**

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Run instrumented tests
./gradlew connectedDebugAndroidTest

# Run UI tests
./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.example.googlehomeapisampleapp.ui.MedicationFlowTest

# Generate test coverage report
./gradlew createDebugCoverageReport
```

### **Manual Testing Checklist**

#### **Core Functionality**
- [ ] Medication CRUD operations
- [ ] Reminder notifications
- [ ] Health routine tracking
- [ ] AI assistant responses
- [ ] Smart home device discovery
- [ ] Family communication features

#### **Accessibility Testing**
- [ ] TalkBack navigation
- [ ] Large text support
- [ ] High contrast mode
- [ ] Voice input functionality
- [ ] Touch target sizes (minimum 48dp)

#### **Performance Testing**
- [ ] App startup time < 3 seconds
- [ ] Smooth scrolling (60 FPS)
- [ ] Memory usage < 100MB
- [ ] Battery drain < 5% per hour
- [ ] Network efficiency

## 📦 **Build Process**

### **Debug Build**
```bash
# Build debug APK
./gradlew assembleDebug

# Install on connected device
./gradlew installDebug

# Build and install in one command
./gradlew installDebug
```

### **Release Build**
```bash
# Build release APK
./gradlew assembleRelease

# Build Android App Bundle (recommended for Play Store)
./gradlew bundleRelease

# Sign APK manually (if needed)
jarsigner -verbose -sigalg SHA256withRSA -digestalg SHA-256 -keystore homecare-release.jks app-release-unsigned.apk homecare-key
```

## 🏪 **Google Play Store Deployment**

### **Play Console Setup**

1. **Create App Listing**
   - App name: "HomeCare Assist"
   - Short description: "Medication management and health tracking for elderly users"
   - Full description: Comprehensive app description with features
   - Screenshots: High-quality screenshots for all supported devices

2. **Content Rating**
   - Target audience: Adults 65+
   - Content rating: Everyone
   - Health & medical information disclaimer

3. **Privacy Policy**
   - HIPAA compliance statement
   - Data collection and usage
   - Third-party integrations (Google, Firebase)
   - User rights and data control

### **Release Management**

#### **Internal Testing**
```bash
# Build and upload to internal testing track
./gradlew bundleRelease
# Upload to Play Console internal testing track
```

#### **Closed Testing (Alpha/Beta)**
```bash
# Configure testing groups
# - Healthcare professionals
# - Elderly user focus groups
# - Family caregiver testers
# - Accessibility advocates
```

#### **Production Release**
```bash
# Staged rollout strategy
# - 1% rollout for 24 hours
# - 5% rollout for 48 hours
# - 20% rollout for 1 week
# - 100% rollout if no critical issues
```

## 🔄 **CI/CD Pipeline**

### **GitHub Actions Workflow**

```yaml
# .github/workflows/android.yml
name: Android CI/CD

on:
  push:
    branches: [ main, develop ]
  pull_request:
    branches: [ main ]

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
    - uses: actions/checkout@v3
    
    - name: Set up JDK 11
      uses: actions/setup-java@v3
      with:
        java-version: '11'
        distribution: 'temurin'
    
    - name: Cache Gradle packages
      uses: actions/cache@v3
      with:
        path: |
          ~/.gradle/caches
          ~/.gradle/wrapper
        key: ${{ runner.os }}-gradle-${{ hashFiles('**/*.gradle*', '**/gradle-wrapper.properties') }}
    
    - name: Run tests
      run: ./gradlew test
    
    - name: Run instrumented tests
      uses: reactivecircus/android-emulator-runner@v2
      with:
        api-level: 29
        script: ./gradlew connectedCheck

  build:
    needs: test
    runs-on: ubuntu-latest
    if: github.ref == 'refs/heads/main'
    
    steps:
    - uses: actions/checkout@v3
    
    - name: Set up JDK 11
      uses: actions/setup-java@v3
      with:
        java-version: '11'
        distribution: 'temurin'
    
    - name: Build release APK
      run: ./gradlew assembleRelease
      env:
        KEYSTORE_PASSWORD: ${{ secrets.KEYSTORE_PASSWORD }}
        KEY_ALIAS: ${{ secrets.KEY_ALIAS }}
        KEY_PASSWORD: ${{ secrets.KEY_PASSWORD }}
    
    - name: Upload to Play Store
      uses: r0adkll/upload-google-play@v1
      with:
        serviceAccountJsonPlainText: ${{ secrets.SERVICE_ACCOUNT_JSON }}
        packageName: com.example.googlehomeapisampleapp
        releaseFiles: app/build/outputs/bundle/release/app-release.aab
        track: internal
```

## 📊 **Monitoring & Analytics**

### **Firebase Analytics Setup**
```kotlin
// Track key user actions
FirebaseAnalytics.getInstance(this).logEvent("medication_added") {
    param("medication_name", medicationName)
    param("user_age_group", "65_plus")
}

// Track feature usage
FirebaseAnalytics.getInstance(this).logEvent("smart_home_device_controlled") {
    param("device_type", deviceType)
    param("control_method", "voice_command")
}
```

### **Crashlytics Integration**
```kotlin
// Custom crash reporting
FirebaseCrashlytics.getInstance().apply {
    setUserId(userId)
    setCustomKey("medication_count", medicationCount)
    setCustomKey("smart_devices_count", deviceCount)
}
```

### **Performance Monitoring**
```kotlin
// Track critical user flows
val trace = FirebasePerformance.getInstance().newTrace("medication_reminder_flow")
trace.start()
// ... medication reminder logic
trace.stop()
```

## 🔧 **Environment Configuration**

### **Development Environment**
- **API Endpoints**: Development servers
- **Logging**: Verbose logging enabled
- **Debug Tools**: Flipper, LeakCanary enabled
- **Mock Data**: Test data for offline development

### **Staging Environment**
- **API Endpoints**: Staging servers
- **Logging**: Info level logging
- **Testing**: Beta user testing
- **Data**: Sanitized production-like data

### **Production Environment**
- **API Endpoints**: Production servers
- **Logging**: Error level only
- **Monitoring**: Full analytics and crash reporting
- **Data**: Real user data with privacy protection

## 📱 **Device Testing Matrix**

### **Primary Test Devices**
- **Samsung Galaxy Tab A** (Large screen, elderly-friendly)
- **Google Pixel 6** (Latest Android features)
- **Samsung Galaxy S21** (Popular Android device)
- **OnePlus 9** (Performance testing)

### **Accessibility Testing Devices**
- **Devices with TalkBack enabled**
- **High contrast mode testing**
- **Large font size testing**
- **Voice input testing**

### **Smart Home Testing Setup**
- **Google Nest Hub** (Smart display integration)
- **Philips Hue Lights** (Smart lighting control)
- **Nest Thermostat** (Temperature control)
- **August Smart Lock** (Security integration)

## 🚨 **Emergency Procedures**

### **Hotfix Deployment**
```bash
# Create hotfix branch
git checkout -b hotfix/critical-medication-bug

# Fix the issue and test
./gradlew testDebugUnitTest

# Build and deploy emergency release
./gradlew bundleRelease
# Upload to Play Store with expedited review request
```

### **Rollback Procedure**
1. **Immediate**: Halt staged rollout in Play Console
2. **Assessment**: Analyze crash reports and user feedback
3. **Decision**: Rollback to previous version or push hotfix
4. **Communication**: Notify users and stakeholders
5. **Post-mortem**: Document incident and prevention measures

---

**Next Document**: [09-user-guide.md](./09-user-guide.md) - End-user documentation and tutorials
