import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// GitHub Actions sets GITHUB_RUN_NUMBER, so every CI build gets a higher
// version code and a visible build number. Local builds use 1.
val buildNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1

// The optional AI edition (Milestone 12). A normal build has no AI and, as before, no INTERNET
// permission. An AI build is made only by passing the address of the AI proxy (a web address, never a
// key): ./gradlew assembleDebug -PaiProxyUrl=https://example.org/ai
val aiProxyUrl: String? = (project.findProperty("aiProxyUrl") as String?)?.takeIf { it.startsWith("https://") }

android {
    // Permanent application ID (decision P5). It can never change once published.
    namespace = "app.prayerhelper.android"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.prayerhelper.android"
        minSdk = 26
        targetSdk = 36
        versionCode = buildNumber
        versionName = "0.13.0-m12"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("boolean", "AI_BUILD", (aiProxyUrl != null).toString())
        buildConfigField("String", "AI_PROXY_URL", "\"${aiProxyUrl.orEmpty()}\"")
        // Without an AI proxy address the app has no network permission, as in every earlier milestone.
        manifestPlaceholders["networkPermission"] =
            if (aiProxyUrl != null) "android.permission.INTERNET" else "android.permission.POST_NOTIFICATIONS"
    }

    signingConfigs {
        // Shared DEBUG key committed to the repository so each new test APK
        // installs over the previous one. Release signing is set up in Milestone 13
        // and its keys will never be stored in this repository.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            // Needed so Robolectric can run the real screens in fast JVM tests.
            isIncludeAndroidResources = true
        }
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
        checkDependencies = true
        htmlReport = true
        xmlReport = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        // Apply annotations such as @StringRes to both the constructor parameter
        // and the property (the future Kotlin default; removes a compiler warning).
        freeCompilerArgs.add("-Xannotation-default-target=param-property")
    }
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:domain"))
    implementation(project(":core:data"))
    implementation(project(":core:content"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.hilt.android)
    implementation(libs.androidx.hilt.navigation.compose)
    ksp(libs.hilt.compiler)

    // Fast JVM tests (Robolectric runs the real screens without a phone).
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.espresso.core)

    // Tests that run on a real Android emulator in GitHub Actions.
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
