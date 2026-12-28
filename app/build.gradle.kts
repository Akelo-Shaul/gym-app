plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose)
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.crashlytics) apply false
}

// The file comes from the Firebase console. Without it the app builds the same, but sends no reports.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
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
        buildConfigField("String", "SHOP_KEY", "\"${providers.gradleProperty("shopKey").get()}\"")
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
    buildFeatures {
        compose = true
        buildConfig = true
    }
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
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    implementation(libs.revenuecat)
}
