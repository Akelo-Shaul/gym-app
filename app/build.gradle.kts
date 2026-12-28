plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose)
}

android {
    namespace = "app.gym"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig {
        // The name of the app is still open. Google Play never lets this id change, so settle it before the first upload.
        applicationId = "app.gym.preview"
        minSdk = 31
        targetSdk = 36
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toInt() ?: 1
        versionName = "0.2.$versionCode"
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
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs["test"]
        }
    }
    buildFeatures { compose = true }
    androidResources { noCompress += "bin" }
}

dependencies {
    implementation(project(":shared"))
    implementation(project(":exercise-player"))
    implementation(platform(libs.compose.bom))
    implementation(libs.activity.compose)
    implementation(libs.ktor.okhttp)
    implementation(libs.credentials)
    implementation(libs.credentials.play)
    implementation(libs.googleid)
}
