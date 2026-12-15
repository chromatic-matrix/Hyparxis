import java.util.Properties
plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
android {
    namespace = "net.magnum.astra"; compileSdk = 34; buildToolsVersion = "34.0.0"
    defaultConfig { applicationId = "net.magnum.astra"; minSdk = 26; targetSdk = 34; versionCode = 138; versionName = "1.33.0" }
    signingConfigs { create("suite") {
        val p = Properties().apply { rootProject.file("signing/signing.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) } }
        if (p.isNotEmpty()) { storeFile = rootProject.file("signing/magus-suite.keystore"); storePassword = p.getProperty("storePassword"); keyAlias = p.getProperty("keyAlias"); keyPassword = p.getProperty("keyPassword") }
    } }
    buildTypes {
        debug { signingConfig = signingConfigs.getByName("suite") }
        release { isMinifyEnabled = true; isShrinkResources = true; ndk { abiFilters += "arm64-v8a" }; proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), rootProject.file("proguard-suite.pro")); signingConfig = signingConfigs.getByName("suite") }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
    testOptions { unitTests { isIncludeAndroidResources = true; all { it.jvmArgs("-Xmx3g"); it.maxHeapSize = "3g" } } }
    sourceSets["main"].assets.srcDirs("../core/build-assets")
    // The database ships gzipped (core.sqlite.gzdb, ~10 MB instead of 50 MB); the raw file stays in build-assets for the build tools only.
    androidResources { noCompress += listOf("gzdb") }
    androidResources { noCompress += listOf("sqlite") }
}
dependencies { implementation(project(":ui")); implementation("androidx.core:core-ktx:1.13.1") 
    // On-JVM smoke tests that really start every screen with the real content database (Robolectric), added 1 Dec 2026.
    testImplementation("junit:junit:4.13.2"); testImplementation("org.robolectric:robolectric:4.13"); testImplementation("androidx.compose.ui:ui-test-junit4"); testImplementation("androidx.test.ext:junit:1.2.1")
}

// Tests read the owner birth profile from a Git-ignored file (never from the code).
tasks.withType<Test>().configureEach { systemProperty("owner.profile", rootProject.file("private/owner_profile.properties").absolutePath) }

// stripRawDatabase: remove the uncompressed core.sqlite from the merged assets; the app unpacks core.sqlite.gzdb on first launch.
tasks.matching { it.name.matches(Regex("merge(Debug|Release)Assets")) }.configureEach { doLast { outputs.files.forEach { File(it, "core.sqlite").delete() } } }
