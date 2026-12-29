plugins {
    alias(libs.plugins.android.library)
}

// To play against a local score server: -PscoreServer=http://10.0.2.2:8080 (debug builds only)
val scoreServer = findProperty("scoreServer") ?: "https://flappy-82268100.appspot.com"

android {
    namespace = "net.panuska.tlappy.mobile"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
        buildConfigField("String", "VERSION_NAME", "\"${libs.versions.appVersionName.get()}\"")
        buildConfigField("String", "SCORE_SERVER", "\"$scoreServer\"")
    }
    buildFeatures {
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.toVersion(libs.versions.javaGame.get())
        targetCompatibility = JavaVersion.toVersion(libs.versions.javaGame.get())
    }
    testOptions {
        unitTests.isReturnDefaultValues = true // calls of Android do nothing
    }
}

dependencies {
    api(project(":core"))

    testImplementation(libs.json) // the one in Android's library for tests is empty
    testImplementation(libs.junit)
    testImplementation(libs.mockito)
}
