import com.android.build.gradle.internal.dsl.BaseAppModuleExtension




plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")

    id("com.google.gms.google-services")
}


android {
    namespace = "com.Nagba.techhub"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.Nagba.techhub"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {

    }
}


// build.gradle.kts (Module: app)

dependencies {

    // AndroidX Dependencies (using libs catalog)
    implementation(libs.core.ktx)
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.constraintlayout)
    implementation(libs.recyclerview)

    // --- FIREBASE Dependencies (CORRECT SYNTAX) ---
    // The string must be enclosed in double quotes " "
    implementation("com.google.firebase:firebase-auth:22.2.0")

    implementation("com.google.firebase:firebase-firestore:24.9.1")




    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)


}



