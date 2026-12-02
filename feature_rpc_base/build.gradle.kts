plugins {
    id ("presly.android.library")
    id ("presly.android.feature")
    id ("presly.android.hilt")
}

android {
    namespace = "com.sandip.presly.feature_rpc_base"
}

dependencies {
    implementation (libs.blankj.utilcodex)
    implementation(libs.androidx.material)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.coil)
}