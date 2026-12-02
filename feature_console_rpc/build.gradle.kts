plugins {
    id ("presly.android.library")
    id ("presly.android.library.compose")
    id ("presly.android.feature")
    id ("presly.android.hilt")
}

android {
    namespace = "com.sandip.presly.feature_console_rpc"
}

dependencies {
    implementation (projects.featureRpcBase)
    implementation (libs.material.icons.extended)
    implementation (libs.coil)
    implementation (libs.activity.compose)
    implementation (libs.kotlinx.serialization.json)
}