plugins { id("com.android.application"); id("org.jetbrains.kotlin.plugin.compose") }
android {
    namespace = "io.github.guoyujie666.wearsquare.demo"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "io.github.guoyujie666.wearsquare.demo"
        minSdk = 26; targetSdk = 35; versionCode = 3; versionName = providers.gradleProperty("libraryVersion").get()
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    buildFeatures { compose = true }
    testOptions { unitTests { isIncludeAndroidResources = true } }
}
dependencies {
    if (providers.gradleProperty("useStagedMaven").orNull == "true") {
        implementation("io.github.guoyujie666:wear-compose-m3-square:" + providers.gradleProperty("libraryVersion").get())
    } else {
        implementation(project(":indicator"))
    }
    implementation("androidx.activity:activity-compose:1.13.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("androidx.test.ext:junit:1.3.0")
    testImplementation("org.robolectric:robolectric:4.18.1")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
