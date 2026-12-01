plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "in.bharat.jarvis"
    compileSdk = 36

    defaultConfig {
        applicationId = "in.bharat.jarvis"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "0.3.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")

    // On-device LLM engine (GGUF / llama.cpp).
    implementation("com.llamatik:core:2.2.2")
    implementation("com.llamatik:sdk:2.2.2")
    implementation("com.llamatik:sdk-agent:2.2.2")

    // LiveKit Android transport SDK. Agent runtime remains a separately hosted service.
    implementation("io.livekit:livekit-android:2.31.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
