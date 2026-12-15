plugins { id("com.android.library"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "net.magnum.core"; compileSdk = 34; buildToolsVersion = "34.0.0"
    defaultConfig { minSdk = 26 }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    androidResources { noCompress += listOf("sqlite") }
    testOptions { unitTests.isReturnDefaultValues = true }
}
dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}

// Tests read the owner birth profile from a Git-ignored file (never from the code).
tasks.withType<Test>().configureEach { systemProperty("owner.profile", rootProject.file("private/owner_profile.properties").absolutePath) }
