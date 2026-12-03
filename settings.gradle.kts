pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

fun capturGitlabProperty(name: String): String =
    providers.gradleProperty(name).orNull?.takeIf { it.isNotBlank() }
        ?: throw GradleException(
            "Gradle property '$name' is not set. Add the Captur GitLab repository URL " +
                "and credentials to ~/.gradle/gradle.properties; see Getting started in README.md."
        )

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven {
            url = uri(capturGitlabProperty("capturGitlabMavenUrl"))
            content { includeGroup("ai.captur") }
            credentials {
                username = capturGitlabProperty("capturGitlabUsername")
                password = capturGitlabProperty("capturGitlabToken")
            }
            authentication { create<BasicAuthentication>("basic") }
        }
    }
}

rootProject.name = "CapturDemoAndroid"
include(":app")
