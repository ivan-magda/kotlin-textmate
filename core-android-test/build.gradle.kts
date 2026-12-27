plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    id("textmate.base")
}

val jvmVersion = libs.versions.jvmTarget.get().toInt()
kotlin {
    jvmToolchain(jvmVersion)
}

android {
    namespace = "dev.textmate.smoke"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        // Exercise core without Compose or core library desugaring.
        minSdk = 23
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.toVersion(jvmVersion)
        targetCompatibility = JavaVersion.toVersion(jvmVersion)
    }
}

dependencies {
    androidTestImplementation(project(":core"))
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.junit)
}
