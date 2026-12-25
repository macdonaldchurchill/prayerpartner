import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// The Android app. Its screens are the web app in ../web, built and packed inside the APK.
// What lives here is what only Android can do: alarms, notifications, speech, saving and sharing.
plugins {
    id("com.android.application") version "8.13.2"
    id("org.jetbrains.kotlin.android") version "2.2.21"
}

android {
    namespace = "foundation.prayerpartner.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "foundation.prayerpartner.app"
        minSdk = 26
        targetSdk = 36
        versionCode = (System.getenv("BUILD_NUMBER") ?: "1").toInt()
        versionName = "2.0.${System.getenv("BUILD_NUMBER") ?: "0"}"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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

    buildFeatures { buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("webAssets"))
    lint { warningsAsErrors = false; abortOnError = true }
}

kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }

val webDist = file("../web/dist")
val packWeb by tasks.registering(Sync::class) {
    description = "Packs the built web app into the APK."
    from(webDist) { exclude("bible/**", "sw.js", "manifest.webmanifest", "**/*.woff", "icon-*.png") }
    into(layout.buildDirectory.dir("webAssets/www"))
    doFirst { require(File(webDist, "index.html").exists()) { "Build the web app first: cd web && npm ci && npm run build" } }
}
tasks.named("preBuild") { dependsOn(packWeb) }

dependencies {
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.activity:activity-ktx:1.11.0")
    implementation("androidx.webkit:webkit:1.14.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20250517")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")
}
