pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        if (providers.gradleProperty("useStagedMaven").orNull == "true") {
            exclusiveContent {
                forRepository {
                    maven { url = uri("build/central-staging") }
                }
                filter { includeModule("io.github.guoyujie666", "wear-compose-m3-square") }
            }
        }
        google()
        mavenCentral()
    }
}
rootProject.name = "wear-compose-m3-square"
include(":indicator", ":sample")
