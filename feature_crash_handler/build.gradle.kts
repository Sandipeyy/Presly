plugins {
    id ("presly.android.library")
    id ("presly.android.library.compose")
    id ("presly.android.feature")
}

android {
    namespace = "com.sandip.presly.feature_crash_handler"
}

dependencies {
    implementation (projects.data)
    implementation (libs.activity.compose)
    implementation(libs.crashx)
    implementation (libs.blankj.utilcodex)
    implementation (libs.material.icons.extended)
    implementation (projects.theme)
}