plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.cutline.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.cutline.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 6
        versionName = "0.12.4"
    }

    buildTypes {
        release {
            // Phase 0: no minification yet; release signing stays untouched (Ask First).
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    val media3Version = "1.11.1"
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    // Android 12+ splash API with backward-compatible exit animation (instant launch)
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    // SAF document tree APIs for the custom export folder (PR2; Apache-2.0 AndroidX)
    implementation("androidx.documentfile:documentfile:1.0.1")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")

    implementation(project(":core"))

    // Media3 ≥ 1.11 (B-frame trim fixes #3527/#3647) — approved in specs/splitter.md
    implementation("androidx.media3:media3-common:$media3Version")
    implementation("androidx.media3:media3-exoplayer:$media3Version")
    implementation("androidx.media3:media3-ui:$media3Version")
    // Exact frame-accurate re-encode (Phase 2, approved in specs/trimmer.md)
    implementation("androidx.media3:media3-transformer:$media3Version")

    // Foreground export with live progress (approved Phase 1 scope)
    implementation("androidx.work:work-runtime-ktx:2.10.0")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
}
