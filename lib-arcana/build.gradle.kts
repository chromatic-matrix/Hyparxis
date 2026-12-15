plugins { id("com.android.library"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
// Library build of the arcana app's own sources (no copy): used by the combined Magus Suite app. The arcana app itself still builds from the same files.
android {
    namespace = "net.magnum.arcana"; compileSdk = 34; buildToolsVersion = "34.0.0"
    defaultConfig { minSdk = 26 }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    sourceSets["main"].java.srcDirs("../arcana/src/main/kotlin")
    sourceSets["main"].res.srcDirs("../arcana/src/main/res")
    sourceSets["main"].assets.srcDirs("../arcana/src/main/assets")
}
dependencies { implementation(project(":core")); implementation(project(":ui")); implementation("androidx.core:core-ktx:1.13.1") }
