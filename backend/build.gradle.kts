plugins {
    java
    war
    alias(libs.plugins.appengine)
}

tasks.withType<JavaCompile>().configureEach {
    options.release = libs.versions.javaServer.get().toInt()
    options.encoding = "UTF-8"
}

dependencies {
    implementation(libs.objectify)
    implementation(libs.appengine.api)
    implementation(libs.endpoints.framework) {
        exclude(group = "io.swagger") // only its command line tools need it
    }
    // With Jackson 2.11 and newer, Endpoints Framework starts only if each field of the API's classes has a getter.
    implementation(platform(libs.jackson.bom))
    constraints {
        // Endpoints Framework and Objectify ask for versions with known vulnerabilities.
        implementation(libs.guava)
        implementation(libs.google.oauth.client)
        implementation(libs.commons.codec)
        implementation(libs.commons.fileupload)
        implementation(libs.commons.io)
        implementation(libs.httpclient)
    }
    implementation(libs.javax.inject)
    compileOnly(libs.servlet.api)

    testImplementation(libs.junit)
    testImplementation(libs.appengine.testing)
    testImplementation(libs.appengine.api.stubs)
    testImplementation(libs.jetty.ee8.servlet)
}

appengine {
    deploy {
        projectId = "flappy-82268100"
        version = findProperty("appengine.deploy.version") as String? ?: "GCLOUD_CONFIG"

        val promoteProp = findProperty("appengine.deploy.promote") as String?
        if (promoteProp != null) {
            promote = promoteProp.toBoolean()
        }
    }
}

tasks.register<JavaExec>("runLocal") {
    description = "Runs the score server on http://localhost:8080 with an in-memory datastore; --args=--empty leaves out the sample scores."
    classpath = sourceSets["test"].runtimeClasspath
    mainClass = "com.mz800.flappy.backend.LocalServer"
}
