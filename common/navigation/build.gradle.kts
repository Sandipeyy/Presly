plugins {
    id ("presly.android.library")
    id ("presly.android.library.compose")
}

android {
    namespace = "com.sandip.presly.navigation"
}

dependencies {
    implementation (libs.compose.ui)
    implementation (libs.compose.navigation)
    implementation (libs.accompanist.navigation.animation)
}