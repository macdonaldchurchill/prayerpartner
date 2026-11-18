import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Pure Kotlin module: the product rules (cloud, prayer day, sessions) live here
// with no Android dependencies, so they can be tested quickly with simulated clocks.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.android.lint)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    testImplementation(libs.junit)
}
