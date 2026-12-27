plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose)
}

android {
    namespace = "app.gym.test3d"
    compileSdk = 36
    defaultConfig {
        applicationId = "app.gym.test3d"
        minSdk = 31
        targetSdk = 36
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toInt() ?: 1
        versionName = "0.1.$versionCode"
    }
    signingConfigs {
        // A public throwaway key, so that a newer test build installs over an older one.
        // The real app needs its own key, which must never be in the repository.
        create("test") {
            storeFile = file("../signing/test-only.keystore")
            storePassword = "android"
            keyAlias = "test"
            keyPassword = "android"
        }
    }
    buildTypes {
        // Speed is only worth measuring in an optimised build.
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs["test"]
        }
    }
    buildFeatures { compose = true }
    androidResources { noCompress += "bin" }
}

dependencies {
    implementation(project(":exercise-player"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    testImplementation(libs.junit)
}
