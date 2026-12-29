plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "net.panuska.tlappy.test"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "net.panuska.tlappy.test"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.toVersion(libs.versions.javaGame.get())
        targetCompatibility = JavaVersion.toVersion(libs.versions.javaGame.get())
    }
}

dependencies {
    implementation(project(":mobile"))
    implementation(libs.junit)
}
