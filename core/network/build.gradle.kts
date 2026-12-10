plugins { alias(libs.plugins.android.lib); alias(libs.plugins.kotlin) }
android {
    namespace = "app.sonavo.network"
    compileSdk = 35
    defaultConfig { minSdk = 26 }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
