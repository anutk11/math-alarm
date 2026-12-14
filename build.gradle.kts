
// AlarmClockXtreme v1.17.0
// Top-level build file
// AGP 9 compiles Kotlin itself and brings KGP 2.2.10 along. This pins the
// newer compiler, and the Compose compiler plugin below has to match it.
buildscript {
    repositories {
        mavenCentral()
    }
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21")
    }
}

plugins {
    id("com.android.application") version "9.3.3" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
    id("com.google.devtools.ksp") version "2.3.12" apply false
    id("com.google.dagger.hilt.android") version "2.60.1" apply false
}
