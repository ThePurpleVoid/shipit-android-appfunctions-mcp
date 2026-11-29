plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "dev.shipit.demo"
    compileSdk = 37

    defaultConfig {
        applicationId = "dev.shipit.androidappfunctionsmcp"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    flavorDimensions += "state"
    productFlavors {
        create("broken") {
            dimension = "state"
            applicationIdSuffix = ".broken"
            resValue("string", "app_name", "Tasks (broken)")
        }
        create("fixed") {
            dimension = "state"
            applicationIdSuffix = ".fixed"
            resValue("string", "app_name", "Tasks (fixed)")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.appfunctions:appfunctions:1.0.0")
    ksp("androidx.appfunctions:appfunctions-compiler:1.0.0")
}
