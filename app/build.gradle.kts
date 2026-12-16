plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

/**
 * API address. Debug builds use localhost:8000 on the device, which run.sh forwards to this computer with
 * `adb reverse` (emulator or USB phone). Override with -Piis.baseUrl=... or in gradle.properties.
 */
val debugBaseUrl = (project.findProperty("iis.baseUrl") as String?) ?: "http://localhost:8000/api/"
val releaseBaseUrl = (project.findProperty("iis.releaseBaseUrl") as String?) ?: "https://iis.example.edu.kh/api/"

android {
    namespace = "com.smartintern.student"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.smartintern.student"
        minSdk = 24
        targetSdk = 35
        versionCode = 2
        versionName = "2.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildTypes {
        debug { buildConfigField("String", "BASE_URL", "\"$debugBaseUrl\"") }
        release {
            isMinifyEnabled = false
            buildConfigField("String", "BASE_URL", "\"$releaseBaseUrl\"")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
    testOptions {
        unitTests.isReturnDefaultValues = true
        // The connection test (ConnectionTest) runs only when given a server, e.g.
        // ./gradlew testDebugUnitTest -Piis.server=http://127.0.0.1:8765 -Piis.db=smart_internship_audit
        unitTests.all { t ->
            t.systemProperty("iis.server", (project.findProperty("iis.server") as String?).orEmpty())
            t.systemProperty("iis.db", (project.findProperty("iis.db") as String?).orEmpty())
            t.systemProperty("iis.report", layout.buildDirectory.file("reports/iis-connection.md").get().asFile.path)
            t.outputs.upToDateWhen { false }
            t.testLogging { events("passed", "failed"); showStandardStreams = true }
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.navigation:navigation-compose:2.8.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    // QR codes: scanning a supervisor's attendance code, and showing one
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.3")

    testImplementation("junit:junit:4.13.2")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")

    androidTestImplementation(platform("androidx.compose:compose-bom:2024.10.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    // Espresso 3.7 / test 1.7: older versions call InputManager.getInstance, which Android 16+ removed.
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test:core:1.7.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
