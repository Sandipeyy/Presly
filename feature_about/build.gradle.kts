plugins {
    id ("presly.android.library")
    id ("presly.android.library.compose")
    id ("presly.android.feature")
    id ("presly.android.hilt")
}

android {
    namespace = "com.sandip.presly.feature_about"

    defaultConfig {
        buildConfigField("String","VERSION_NAME", "\"${libs.versions.version.name.get()}\"")
    }
}

dependencies {
    implementation (libs.coil)
    implementation (libs.material.icons.extended)
    implementation (libs.activity.compose)
}
