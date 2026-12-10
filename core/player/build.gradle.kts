plugins {
    alias(libs.plugins.android.lib)
    alias(libs.plugins.kotlin)
}

android {
    namespace = "app.sonavo.player"
    compileSdk = 35
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:common"))
    implementation(libs.core.ktx)
    implementation(libs.exoplayer)
    api(libs.session)
    api(libs.media3.common)
}
