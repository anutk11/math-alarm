import java.util.Properties
import java.io.FileInputStream
import org.gradle.api.GradleException

// AlarmClockXtreme v1.17.0
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
}

android {
    namespace = "com.sysadmindoc.alarmclock"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.sysadmindoc.alarmclock"
        minSdk = 26
        targetSdk = 36
        versionCode = 139
        versionName = "1.17.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ksp {
            arg("room.schemaLocation", "$projectDir/schemas")
        }
    }

    // Release signing - reads from keystore.properties (not committed to git)
    // Create keystore.properties in project root with:
    //   storeFile=path/to/keystore.jks
    //   storePassword=...
    //   keyAlias=...
    //   keyPassword=...
    signingConfigs {
        // מפתח חתימה קבוע לגרסת הבדיקה, כדי שכל בנייה בגיטהאב תתעדכן מעל
        // הקודמת במקום לדרוש הסרה. בלי זה כל בנייה מקבלת מפתח חדש.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        create("release") {
            val keystorePropertiesFile = rootProject.file("keystore.properties")
            if (keystorePropertiesFile.exists()) {
                val keystoreProperties = Properties()
                keystoreProperties.load(FileInputStream(keystorePropertiesFile))
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            val keystorePropertiesFile = rootProject.file("keystore.properties")
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
            applicationIdSuffix = ".debug"
            isDebuggable = true
            // en-XA (accented, longer text) and ar-XB (mirrored, right to left)
            // show clipping and leftover English before a translator does.
            // Set one per app: adb shell cmd locale set-app-locales
            // com.sysadmindoc.alarmclock.debug --locales en-XA
            isPseudoLocalesEnabled = true
        }
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("fdroid") {
            dimension = "distribution"
            manifestPlaceholders["wearActionBridgeEnabled"] = "false"
        }
    }

    // Required for F-Droid reproducible builds
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            // Robolectric needs the merged manifest/resources to bootstrap.
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
            // One JVM runs the whole Robolectric suite (1,200+ tests), which
            // outgrew Gradle's 512 MB default test heap.
            all { it.maxHeapSize = "1536m" }
        }
    }

    // v1.7.1: yt-dlp needs `libpython.zip.so` extracted to the lib/ABI dir so
    // it can read the bundled Python source on first init. AGP 8 defaults to
    // packing native libs *inside* the APK (faster start, smaller installs)
    // but yt-dlp expects them on disk. Forcing legacy packaging is what the
    // Aura app does for the same reason.
    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }

    sourceSets {
        getByName("androidTest").assets.directories.add("$projectDir/schemas")
    }
}

dependencies {
    // Compose BOM
    val composeBom = platform("androidx.compose:compose-bom:2026.06.00")
    implementation(composeBom)

    // Compose UI
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material3:material3-window-size-class")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // Core Android
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.13.0")

    // Barcode challenge camera scan (#51). zxing-cpp 3.1.x needs Kotlin
    // stdlib 2.3.20 or newer, which the Kotlin 2.4 build now resolves. The
    // move off 3.0.2 is part of the dependency refresh in ROADMAP.md.
    implementation("androidx.camera:camera-camera2:1.6.2")
    implementation("androidx.camera:camera-lifecycle:1.6.2")
    implementation("androidx.camera:camera-view:1.6.2")
    implementation("io.github.zxing-cpp:android:3.0.2")

    // Navigation
    implementation("androidx.navigation:navigation-compose:2.8.5")

    // Quarterly freshness review 2026-07-15: NewPipe 0.26.3,
    // youtubedl-android 0.18.1, and OkHttp 5.4.0 are current stable; Moshi was
    // updated to 1.15.2. Room moved to 2.8.5 with the AGP 9 / KSP2 migration
    // (2026-11-15). WorkManager 2.11 waits on compileSdk 37 (ROADMAP.md).

    // Room
    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")

    // Hilt
    implementation("com.google.dagger:hilt-android:2.60.1")
    ksp("com.google.dagger:hilt-compiler:2.60.1")
    implementation("androidx.hilt:hilt-lifecycle-viewmodel-compose:1.3.0")
    // Hilt WorkManager integration (F5, F13, F15 workers)
    implementation("androidx.hilt:hilt-work:1.3.0")
    ksp("androidx.hilt:hilt-compiler:1.3.0")

    // WorkManager (F5, F6, F13, F15)
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    // DataStore for preferences
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Retrofit + Moshi for Open-Meteo weather API and Nager.Date holidays
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-moshi:2.11.0")
    implementation("com.squareup.moshi:moshi:1.15.2")
    ksp("com.squareup.moshi:moshi-kotlin-codegen:1.15.2")
    // OkHttp (explicit — also used by WebhookService and HueSunriseWorker).
    // 5.x adds an HTTP/2 total-header-size limit (resource-exhaustion guard).
    implementation("com.squareup.okhttp3:okhttp:5.4.0")

    // Glance widget
    implementation("androidx.glance:glance-appwidget:1.1.1")
    implementation("androidx.glance:glance-material3:1.1.1")

    // Coroutines (unified with the :wear module on 1.11.0)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    // Media3 / ExoPlayer is the alarm audio backend. When it cannot play,
    // startMedia3DefaultFallback drops into the MediaPlayer path in AlarmService.
    implementation("androidx.media3:media3-exoplayer:1.10.1")
    // HLS (.m3u8) radio streams (#65). Media3 finds the module by reflection
    // and picks it from the address's extension, for the alarm and the preview.
    implementation("androidx.media3:media3-exoplayer-hls:1.10.1")

    constraints {
        // Both flavors: fdroid resolves Guava transitively too, not just the Play-only Health Connect graph.
        implementation("com.google.guava:guava:33.7.2-android") {
            because("OSV GHSA-xxph-c9ww-hj94 hits 33.6.0-android and the fdroid transitive 33.3.1-android")
        }
    }

    // Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("io.mockk:mockk:1.13.17")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
    testImplementation("org.robolectric:robolectric:4.14.1")
    // WorkManager test harness: drives WebhookRetryWorker.doWork() in the JVM so
    // the outcome->Result / retry-cap mapping is unit-tested without a device.
    testImplementation("androidx.work:work-testing:2.9.1")
    // TestNavHostController: TabNavigationTest drives the bottom-bar back stack.
    testImplementation("androidx.navigation:navigation-testing:2.8.5")
    // Drift guard: BackupManagerSettingsDriftTest reflects over AppSettings /
    // SettingsBackup constructor parameters so a new settings field can't ship
    // without a backup round-trip again.
    testImplementation(kotlin("reflect"))
    androidTestImplementation("androidx.room:room-testing:2.8.5")
    androidTestImplementation("androidx.test:core:1.6.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
}
