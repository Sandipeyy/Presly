plugins {
    id ("presly.android.library")
    id ("presly.android.library.compose")
    id ("presly.android.feature")
}

android {
    namespace = "com.sandip.presly.feature_media_rpc"
}

dependencies {
    implementation(projects.featureRpcBase)
    implementation(libs.material.icons.extended)
}