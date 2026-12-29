plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "net.panuska.tlappy.core"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.toVersion(libs.versions.javaGame.get())
        targetCompatibility = JavaVersion.toVersion(libs.versions.javaGame.get())
    }
    testOptions {
        unitTests {
            isReturnDefaultValues = true // calls of Android do nothing
            all { it.jvmArgs("--add-opens=java.base/java.lang=ALL-UNNAMED") } // the tests seed Math.random()
        }
    }
}

dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.mockito)
}
