plugins { alias(libs.plugins.android.app); alias(libs.plugins.kotlin); alias(libs.plugins.compose) }
android {
    namespace = "app.sonavo"
    compileSdk = 35
    defaultConfig { applicationId = "app.sonavo"; minSdk = 26; targetSdk = 35; versionCode = 1; versionName = "0.1.0" }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(project(":core:player"))
    implementation(project(":core:network"))
    implementation(platform(libs.compose.bom))
    implementation(libs.material3)
    implementation(libs.activity)
}
