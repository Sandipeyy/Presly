plugins {
    id ("presly.android.library")
    id ("presly.android.library.compose")
    id ("presly.android.feature")
    id ("presly.android.hilt")
}

android {
    namespace = "com.sandip.presly.feature_logs"
}

dependencies {
    implementation (projects.theme)
    implementation(libs.activity.compose)
}