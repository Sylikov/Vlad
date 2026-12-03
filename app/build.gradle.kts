import java.io.File
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.vlad.industry"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.vlad.industry"
        minSdk = 24
        targetSdk = 34
        versionCode = 11
        versionName = "0.8.1"
    }
    buildTypes {
        release { isMinifyEnabled = false }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    testOptions { unitTests.isIncludeAndroidResources = true; unitTests.all { t -> val d = File("/root/robo"); if (d.exists()) { t.systemProperty("robolectric.offline", "true"); t.systemProperty("robolectric.dependency.dir", d.path) } } }
}
dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
}
