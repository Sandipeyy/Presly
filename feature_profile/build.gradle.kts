plugins {
    id ("presly.android.library")
    id ("presly.android.library.compose")
    id ("presly.android.feature")
    id ("presly.android.hilt")
}

android {
    namespace = "com.sandip.presly.feature_profile"
}

dependencies {
    implementation (projects.theme)
    implementation (projects.gateway)
    implementation (libs.coil)
    implementation (libs.activity.compose)
    implementation (libs.kotlinx.serialization.json)
}