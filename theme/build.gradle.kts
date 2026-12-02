plugins {
    id ("presly.android.library")
    id ("presly.android.library.compose")
}

android {
    namespace = "com.sandip.presly.ui.theme"
}

dependencies {
    implementation (libs.material3)
    implementation (libs.material3.windows.size)
    implementation (projects.domain)
    implementation (projects.common.preference)
    implementation (projects.color)
    implementation (libs.androidx.material)
    implementation (libs.accompanist.systemUiController)
}