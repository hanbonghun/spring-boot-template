rootProject.name = "spring-boot-template"

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
    }
}

include(
    "core:core-domain",
    "core:core-api",
    "clients:client-http",
    "storage:storage-jpa",
    "storage:storage-redis",
    "support:observability",
    "support:security",
    "tests:api-docs",
)
