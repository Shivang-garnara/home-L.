import java.util.Properties

pluginManagement {
    val localProperties = java.util.Properties().apply {
        val localPropertiesFile = settings.rootDir.resolve("local.properties")
        if (localPropertiesFile.exists()) {
            localPropertiesFile.inputStream().use { load(it) }
        }
    }
    val gprUser: String = localProperties.getProperty("gpr.user") ?: providers.gradleProperty("gpr.user").orNull ?: System.getenv("GPR_USER") ?: "RajeshQtonz"
    val gprKey: String = localProperties.getProperty("gpr.key") ?: providers.gradleProperty("gpr.key").orNull ?: System.getenv("GPR_KEY") ?: ""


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
        maven { url = uri("https://jitpack.io") }

        maven { url = uri("https://maven.aliyun.com/repository/jcenter") }


        maven {
            url = uri("https://android-sdk.is.com/")
        }

        maven {
            url = uri("https://artifact.bytedance.com/repository/pangle")
        }

        maven {
            url = uri("https://sdk.tapjoy.com/")
        }

        maven {
            url = uri("https://dl-maven-android.mintegral.com/repository/mbridge_android_sdk_oversea")
        }

        maven {
            url = uri("https://cboost.jfrog.io/artifactory/chartboost-ads/")
        }

        maven {
            url = uri("https://dl.appnext.com/")
        }

        maven {
            url = uri("https://maven.pkg.github.com/RajeshQtonz/PM-Studio")
            credentials {
                username = gprUser
                password = gprKey
            }
        }
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

val localProperties = Properties().apply {
    val localPropertiesFile = settings.rootDir.resolve("local.properties")
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use { load(it) }
    }
}
val gprUser: String = localProperties.getProperty("gpr.user") ?: providers.gradleProperty("gpr.user").orNull ?: System.getenv("GPR_USER") ?: "RajeshQtonz"
val gprKey: String = localProperties.getProperty("gpr.key") ?: providers.gradleProperty("gpr.key").orNull ?: System.getenv("GPR_KEY") ?: ""

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()

        maven { url = uri("https://jitpack.io") }

        maven { url = uri("https://maven.aliyun.com/repository/jcenter") }

        maven {
            url = uri("https://android-sdk.is.com/")
        }

        maven {
            url = uri("https://artifact.bytedance.com/repository/pangle")
        }

        maven {
            url = uri("https://sdk.tapjoy.com/")
        }

        maven {
            url = uri("https://dl-maven-android.mintegral.com/repository/mbridge_android_sdk_oversea")
        }

        maven {
            url = uri("https://cboost.jfrog.io/artifactory/chartboost-ads/")
        }

        maven {
            url = uri("https://dl.appnext.com/")
        }

        maven {
            url = uri("https://maven.pkg.github.com/RajeshQtonz/PM-Studio")
            credentials {
                username = gprUser
                password = gprKey
            }
        }
    }
}

rootProject.name = "LauncherAI"
include(":app")

 