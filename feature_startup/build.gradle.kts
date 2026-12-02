plugins {
    id ("presly.android.library")
    id ("presly.android.library.compose")
    id ("presly.android.feature")
}

android {
    namespace = "com.sandip.presly.feature_startup"
}

dependencies {
    implementation (libs.activity.compose)
    implementation (libs.material.icons.extended)
    implementation (libs.accompanist.permission)
    implementation (libs.kotlinx.serialization.json)
}