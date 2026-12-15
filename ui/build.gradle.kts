plugins { id("com.android.library"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
android {
    namespace = "net.magnum.ui"; compileSdk = 34; buildToolsVersion = "34.0.0"
    defaultConfig { minSdk = 26 }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    androidResources { noCompress += listOf("tflite", "glb") }
}
dependencies {
    api(project(":core"))
    api(platform("androidx.compose:compose-bom:2024.10.01"))
    api("androidx.compose.material3:material3")
    api("androidx.compose.ui:ui")
    api("androidx.compose.material:material-icons-core")
    api("androidx.activity:activity-compose:1.9.3")
    implementation("com.google.ai.edge.litert:litert:1.4.0")   // LiteRT 1.4.0 (same org.tensorflow.lite API; 16 KB-aligned native library, audit APK-01) for on-device AI upscaling of figures from the owner's own copies (Real-ESRGAN general x4v3, BSD-3)
    // Filament (Apache-2.0): physically based 3D for the armillary sphere and later 3D rooms
}

// Tests read the owner birth profile from a Git-ignored file (never from the code).
tasks.withType<Test>().configureEach { systemProperty("owner.profile", rootProject.file("private/owner_profile.properties").absolutePath) }
