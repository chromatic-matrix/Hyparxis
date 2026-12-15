import java.util.Properties
plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
android {
    namespace = "net.magus.app"; compileSdk = 34; buildToolsVersion = "34.0.0"
    defaultConfig { applicationId = "net.magus.app"; minSdk = 26; targetSdk = 34; versionCode = 87; versionName = "1.75.0" }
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
    buildFeatures { compose = true }
    androidResources { noCompress += listOf("html") }
    testOptions { unitTests { isIncludeAndroidResources = true; all { it.jvmArgs("-Xmx3g"); it.testLogging { showStandardStreams = true } } } }
}
// Shared astronomy and daily-data code (same engine as Astra Operandi and Arcana Magnum). The content database is not bundled.
// Shared Compose layer (:ui: nebula theme, fonts, settings, HUD/astrolabe) since 1.13.0, so Magus gets the same upgrades as the other two.
dependencies { implementation(project(":core")); implementation(project(":ui")); testImplementation("junit:junit:4.13.2")
    // On-JVM smoke tests that really start each screen (Robolectric): added 1 Dec 2026 after an owner-reported crash that static checks missed.
    testImplementation("org.robolectric:robolectric:4.13"); testImplementation("androidx.compose.ui:ui-test-junit4"); testImplementation("androidx.test.ext:junit:1.2.1") }

// Tests read the owner birth profile from a Git-ignored file (never from the code).
tasks.withType<Test>().configureEach { systemProperty("owner.profile", rootProject.file("private/owner_profile.properties").absolutePath) }
