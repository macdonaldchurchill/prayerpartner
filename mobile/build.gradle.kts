import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// The Android app: native Kotlin and Jetpack Compose. It shares its paintings, voice and readings with ../web.
plugins {
    id("com.android.application") version "8.13.2"
    id("org.jetbrains.kotlin.android") version "2.2.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.21"
}

android {
    namespace = "foundation.prayerpartner.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "foundation.prayerpartner.app"
        minSdk = 26
        targetSdk = 36
        versionCode = (System.getenv("BUILD_NUMBER") ?: "1").toInt()
        versionName = "3.0.${System.getenv("BUILD_NUMBER") ?: "0"}"
    }

    signingConfigs {
        // The shared test key, so each test build installs over the last. Not for the Play Store.
        getByName("debug") {
            storeFile = file("../app/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        // The owner's private key, for every public release. It is never in this repository: on GitHub it comes
        // from two secrets (see README.md), on a computer from these two environment variables.
        System.getenv("PRAYER_KEYSTORE")?.takeIf { it.isNotBlank() && file(it).exists() }?.let { path ->
            create("owner") {
                storeFile = file(path)
                storePassword = System.getenv("PRAYER_KEYSTORE_PASSWORD")
                keyAlias = "prayerpartner"
                keyPassword = System.getenv("PRAYER_KEYSTORE_PASSWORD")
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("owner") ?: signingConfigs.getByName("debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    buildFeatures { buildConfig = true; compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("shared"))
    lint { warningsAsErrors = false; abortOnError = true }
}

kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }

// The paintings, the recorded voice and the readings are shared with the website.
val shared by tasks.registering(Sync::class) {
    description = "Packs the paintings, the voice and the readings."
    from("../web/public") { include("art/*.webp", "voice/*.mp3") }
    from("../web/src/lib") { include("liturgy.json") }
    into(layout.buildDirectory.dir("shared"))
}
tasks.named("preBuild") { dependsOn(shared) }

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.12.01"))
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20250517")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
}
