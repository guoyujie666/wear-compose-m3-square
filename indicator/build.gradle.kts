plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.plugin.compose")
    `maven-publish`
    signing
}
group = "io.github.guoyujie666"
version = providers.gradleProperty("libraryVersion").get()
android {
    namespace = "io.github.guoyujie666.wearsquare"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig { minSdk = 26 }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    buildFeatures { compose = true }
    publishing { singleVariant("release") { withSourcesJar() } }
    testOptions { unitTests { isIncludeAndroidResources = true } }
}
dependencies {
    api("androidx.wear.compose:compose-material3:1.7.2")
    api("androidx.wear.compose:compose-foundation:1.7.2")
    api(platform("androidx.compose:compose-bom:2026.12.00"))
    api("androidx.compose.foundation:foundation")
    testImplementation("junit:junit:4.13.2")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("androidx.test.ext:junit:1.3.0")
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

// The only configured publishing repository is local. No task uploads to Central.
val artifactName = "wear-compose-m3-square"
val upstreamUrl = "https://github.com/guoyujie666/wear-compose-m3-square"
val apiDocsJar by tasks.registering(Jar::class) {
    archiveClassifier.set("javadoc")
    from(rootProject.file("docs/api"))
    from(listOf(rootProject.file("LICENSE"), rootProject.file("NOTICE"))) { into("META-INF") }
}
tasks.withType<Jar>().matching { it.name == "sourceReleaseJar" || it.name.contains("SourcesJar", ignoreCase = true) }.configureEach {
    from(listOf(rootProject.file("LICENSE"), rootProject.file("NOTICE"))) { into("META-INF") }
}

publishing {
    repositories {
        maven {
            name = "CentralStaging"
            url = rootProject.layout.buildDirectory.dir("central-staging").get().asFile.toURI()
        }
    }
    publications {
        register<MavenPublication>("release") {
            groupId = project.group.toString()
            artifactId = artifactName
            version = project.version.toString()
            artifact(apiDocsJar)
            pom {
                name.set("Wear Compose M3 Square")
                description.set("Adaptive Material 3 scroll and page indicators for square, rectangular and round Wear OS devices.")
                url.set(upstreamUrl)
                licenses {
                    license {
                        name.set("The Apache License, Version 2.0")
                        url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                        distribution.set("repo")
                    }
                }
                developers {
                    developer {
                        id.set("guoyujie666")
                        name.set("guoyujie666")
                        url.set("https://github.com/guoyujie666")
                    }
                }
                scm {
                    url.set(upstreamUrl)
                    connection.set("scm:git:$upstreamUrl.git")
                    developerConnection.set("scm:git:ssh://git@github.com/guoyujie666/wear-compose-m3-square.git")
                }
            }
            // AGP registers the release component after evaluating the Android DSL.
            afterEvaluate { from(components["release"]) }
        }
    }
}

// Explicit opt-in so ordinary tests and CI never require a signing key.
// Use a preconfigured gpg keyring or a securely injected, ASCII-armored key.
if (providers.gradleProperty("centralSign").orNull == "true") {
    signing {
        val key = providers.environmentVariable("MAVEN_SIGNING_KEY").orNull
        val passphrase = providers.environmentVariable("MAVEN_SIGNING_PASSWORD").orNull
        val keyId = providers.environmentVariable("MAVEN_SIGNING_KEY_ID").orNull
        if (key != null) {
            if (keyId != null) useInMemoryPgpKeys(keyId, key, passphrase)
            else useInMemoryPgpKeys(key, passphrase)
        } else {
            useGpgCmd()
        }
        sign(publishing.publications["release"])
    }
}
