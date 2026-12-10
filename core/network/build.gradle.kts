plugins { alias(libs.plugins.android.lib); alias(libs.plugins.kotlin) }
android {
    buildFeatures { buildConfig = true }
    defaultConfig {
        val jamendoClientId = providers.gradleProperty("JAMENDO_CLIENT_ID")
            .orElse(providers.environmentVariable("JAMENDO_CLIENT_ID"))
            .getOrElse("")
        buildConfigField("String", "JAMENDO_CLIENT_ID", "\"$jamendoClientId\"")
    }
    namespace = "app.sonavo.network"
    compileSdk = 35
    defaultConfig { minSdk = 26 }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
