plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.fluidstuffs.padhid"
    compileSdk = 37
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "com.fluidstuffs.padhid"
        minSdk = 28          // BluetoothHidDevice needs API 28+
        targetSdk = 35
        versionCode = 3
        versionName = "1.2"
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    lint { checkReleaseBuilds = false }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    packaging { resources { excludes += arrayOf("META-INF/*.version", "META-INF/**/LICENSE.txt") } }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.compose.runtime)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.foundation)
    implementation(libs.compose.animation)
    implementation("top.yukonga.miuix.kmp:miuix-ui:0.9.2")   // HyperOS design system (Apache-2.0)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
}
