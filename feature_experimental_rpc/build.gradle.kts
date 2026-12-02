plugins {
    id ("presly.android.library")
    id ("presly.android.library.compose")
    id ("presly.android.hilt")
    id ("presly.android.feature")
}

android {
    namespace = "com.sandip.presly.feature_experimental_rpc"
}

dependencies {
    implementation(libs.material.icons.extended)
    implementation(libs.activity.compose)
    implementation(libs.blankj.utilcodex)
    implementation(libs.coil)
    implementation(projects.featureRpcBase)
}
