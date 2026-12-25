import java.util.Properties
plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
// Magus Suite: the three apps merged into one, with Today, Sky (Astra), Library (Arcana), Practice (Magus) and Search.
// A separate application id, so it installs beside the three original apps (beta beside stable).
android {
    namespace = "net.magnum.suite"; compileSdk = 35; buildToolsVersion = "34.0.0"
    defaultConfig { applicationId = "net.magnum.suite"; minSdk = 26; targetSdk = 34; versionCode = 155; versionName = "1.54.0-beta" }
    signingConfigs { create("suite") {
        val p = Properties().apply { rootProject.file("signing/signing.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) } }
        if (p.isNotEmpty()) { storeFile = rootProject.file("signing/magus-suite.keystore"); storePassword = p.getProperty("storePassword"); keyAlias = p.getProperty("keyAlias"); keyPassword = p.getProperty("keyPassword") }
    } }
    buildTypes {
        debug { signingConfig = signingConfigs.getByName("suite") }
        release { isMinifyEnabled = true; isShrinkResources = true; ndk { abiFilters += "arm64-v8a" }; proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), rootProject.file("proguard-suite.pro")); signingConfig = signingConfigs.getByName("suite") }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17"; freeCompilerArgs += listOf("-Xskip-metadata-version-check") }   // ML Kit GenAI is built with a newer Kotlin
    buildFeatures { compose = true }
    testOptions { unitTests { isIncludeAndroidResources = true; all { it.jvmArgs("-Xmx3g"); it.maxHeapSize = "3g" } } }
    // Shared content (database, figures, images) plus the Magus-only files, written by tools/gen_suite_assets.py without duplicates.
    sourceSets["main"].assets.srcDirs("../core/build-assets", "magus-extra-assets")
    androidResources { noCompress += listOf("gzdb", "html") }
}
dependencies {
    implementation(project(":core")); implementation(project(":ui"))
    implementation(project(":lib-astra")); implementation(project(":lib-arcana")); implementation(project(":lib-magus"))
    // Gemini Nano on the phone (owner choice E2: local by default), through ML Kit GenAI Prompt API (AICore).
    implementation("com.google.mlkit:genai-prompt:1.0.0")
    // AR (owner approval 14 Dec 2026): ARCore through SceneView (Filament), the 9 ft circle and later the walkable Tree
    implementation("io.github.sceneview:arsceneview:2.3.0")
    implementation("com.google.ar:core:1.58.0")              // the ARCore client built for Android 17 (SceneView 2.3.0 brings 1.48, built for Android 15)
    implementation("androidx.camera:camera-camera2:1.5.2"); implementation("androidx.camera:camera-lifecycle:1.5.2"); implementation("androidx.camera:camera-view:1.5.2")   // Compass AR: the plain camera picture
    testImplementation("junit:junit:4.13.2"); testImplementation("org.robolectric:robolectric:4.13"); testImplementation("androidx.compose.ui:ui-test-junit4"); testImplementation("androidx.test.ext:junit:1.2.1")
}
tasks.withType<Test>().configureEach { systemProperty("owner.profile", rootProject.file("private/owner_profile.properties").absolutePath) }
tasks.matching { it.name.matches(Regex("merge(Debug|Release)Assets")) }.configureEach { doLast { outputs.files.forEach { File(it, "core.sqlite").delete() } } }
