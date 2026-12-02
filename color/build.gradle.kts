
plugins {
    id ("presly.android.library")
    id ("presly.android.library.compose")
}
android {
    namespace = "com.presly.color"
}
dependencies {
    api(libs.compose.ui)
    api(libs.core.ktx)
    api(libs.material3)
}