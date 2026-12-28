plugins { id("com.android.application"); id("org.jetbrains.kotlin.plugin.compose") }
android {
    namespace = "io.github.guoyujie666.wearsquare.demo"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "io.github.guoyujie666.wearsquare.demo"
        minSdk = 26; targetSdk = 35; versionCode = 2; versionName = "0.1.1"
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    buildFeatures { compose = true }
}
dependencies {
    if (providers.gradleProperty("useStagedMaven").orNull == "true") {
        implementation("io.github.guoyujie666:wear-compose-m3-square:0.1.1")
    } else {
        implementation(project(":indicator"))
    }
    implementation("androidx.activity:activity-compose:1.13.0")
}
