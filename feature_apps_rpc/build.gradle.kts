plugins {
    id ("presly.android.library")
    id ("presly.android.library.compose")
    id ("presly.android.feature")
}

android {
    namespace = "com.sandip.presly.feature_apps_rpc"
}

dependencies {
    implementation(projects.featureRpcBase)
    implementation(libs.lifecycle.runtime.compose)
    implementation (libs.material.icons.extended)
}