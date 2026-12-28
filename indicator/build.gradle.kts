plugins { id("com.android.library"); id("org.jetbrains.kotlin.plugin.compose") }
group = "io.github.guoyujie666"
version = "0.1.0"
android {
    namespace = "io.github.guoyujie666.wearsquare"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig { minSdk = 26 }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    buildFeatures { compose = true }
    testOptions { unitTests { isIncludeAndroidResources = true } }
}
dependencies {
    api("androidx.wear.compose:compose-material3:1.7.2")
    api("androidx.wear.compose:compose-foundation:1.7.2")
    api(platform("androidx.compose:compose-bom:2026.12.00"))
    api("androidx.compose.foundation:foundation")
    testImplementation("junit:junit:4.13.2")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("org.robolectric:robolectric:4.18.1")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    debugImplementation("androidx.activity:activity-compose:1.13.0")
}

dependencies.constraints {
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.navigationevent:navigationevent-compose:1.2.0")
    implementation("org.jetbrains.kotlin:kotlin-stdlib:2.4.21")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-core:1.13.0")
}
