@file:Suppress("UnstableApiUsage")

plugins {
    id("presly.android.application")
    id("presly.android.application.compose")
    id("presly.android.hilt")
}

android {
    namespace = "com.sandip.presly"

    defaultConfig {
        applicationId = "com.sandip.presly"
        versionCode = libs.versions.version.code.get().toInt()
        versionName = libs.versions.version.name.get()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }
    // Release builds must use the permanent project signing key. Never fall back to
    // the debug key, which would prevent users from installing future updates.
    val releaseSigningValues = listOf(
        System.getenv("CM_KEYSTORE_PATH"),
        System.getenv("CM_KEYSTORE_PASSWORD"),
        System.getenv("CM_KEY_ALIAS"),
        System.getenv("CM_KEY_PASSWORD"),
    )
    val hasReleaseSigning = releaseSigningValues.all { !it.isNullOrBlank() }

    if (hasReleaseSigning) {
        signingConfigs {
            create("presly") {
                storeFile = file(System.getenv("CM_KEYSTORE_PATH")!!)
                storePassword = System.getenv("CM_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("CM_KEY_ALIAS")
                keyPassword = System.getenv("CM_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("presly")
            }
            isShrinkResources = true
            isMinifyEnabled = true
        }
    }

    packagingOptions.resources.excludes.add("/META-INF/{AL2.0,LGPL2.1}")

    // Disables dependency metadata when building APKs.
    dependenciesInfo {
        // Disables dependency metadata when building APKs.
        // This is for the signed .apk that we post to GitHub releases
        includeInApk = false
        // Disables dependency metadata when building Android App Bundles.
        // This is for the Google Play Store if we ever decide to publish there
        includeInBundle = true
    }
}
dependencies {
    implementation (projects.domain)
    implementation (projects.theme)
    implementation (projects.featureStartup)
    implementation (projects.featureCrashHandler)
    implementation (projects.featureProfile)
    implementation (projects.featureAbout)
    implementation (projects.featureSettings)
    implementation (projects.featureLogs)
    implementation (projects.featureRpcBase)
    implementation (projects.featureAppsRpc)
    implementation (projects.featureMediaRpc)
    implementation (projects.featureConsoleRpc)
    implementation (projects.featureCustomRpc)
    implementation (projects.featureExperimentalRpc)
    implementation (projects.featureHome)
    implementation (projects.common.preference)
    implementation (projects.common.navigation)

    // Extras
    implementation (libs.app.compat)
    implementation (libs.accompanist.navigation.animation)
    implementation (libs.kotlinx.serialization.json)


    // Material
    implementation (libs.material3)
    implementation (libs.androidx.material)
    implementation (libs.material3.windows.size)
}
val validateReleaseSigning = tasks.register("validateReleaseSigning") {
    doLast {
        val required = listOf(
            "CM_KEYSTORE_PATH",
            "CM_KEYSTORE_PASSWORD",
            "CM_KEY_ALIAS",
            "CM_KEY_PASSWORD",
        )
        val missing = required.filter { System.getenv(it).isNullOrBlank() }
        check(missing.isEmpty()) {
            "Release signing is not configured. Missing: ${missing.joinToString()}. " +
                "Configure the permanent keystore used for previous Presly releases."
        }
    }
}

tasks.matching { it.name == "assembleRelease" || it.name == "bundleRelease" }
    .configureEach { dependsOn(validateReleaseSigning) }
