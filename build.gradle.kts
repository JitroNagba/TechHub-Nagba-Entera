// build.gradle.kts (Project: TechHub)

plugins {
    id("org.jetbrains.kotlin.android") version "2.2.20" apply false // Use your Kotlin version

    // 2. You must declare the Google Services plugin version here
    id("com.google.gms.google-services") version "4.4.4" apply false

    // 3. And the Android Application plugin version
    id("com.android.application") version "8.12.3" apply false // Use your Android Gradle Plugin version
}