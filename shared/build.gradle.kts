plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.multiplatform)
    alias(libs.plugins.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.serialization)
}

kotlin {
    android {
        namespace = "app.gym.shared"
        compileSdk { version = release(37) { minorApiLevel = 1 } }
        minSdk = 31
        androidResources { enable = true }
    }
    // Runs the tests and draws the screens without a phone. The iPhone targets join when that app is built.
    jvm()

    compilerOptions { optIn.addAll("kotlin.uuid.ExperimentalUuidApi", "kotlin.time.ExperimentalTime") }

    sourceSets {
        commonMain.dependencies {
            api(libs.cmp.ui)
            implementation(libs.cmp.foundation)
            implementation(libs.cmp.material3)
            implementation(libs.cmp.resources)
            implementation(libs.coroutines)
            implementation(libs.datetime)
            implementation(libs.serialization)
            api(libs.ktor.core)
            implementation(libs.sqlite.bundled)
        }
        jvmTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.cmp.desktop)
            implementation(libs.cmp.ui.test)
            implementation(libs.ktor.mock)
            implementation(libs.ktor.okhttp)
        }
    }
}

compose.resources { packageOfResClass = "app.gym.resources" }

tasks.withType<Test>().configureEach {
    // Where the walk through the app leaves its pictures.
    systemProperty("screens", layout.buildDirectory.dir("screens").get().asFile.path)
    // So that a result from the cache brings its pictures too
    outputs.dir(layout.buildDirectory.dir("screens"))
    testLogging { exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
}
