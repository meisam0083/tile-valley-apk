import java.io.FileInputStream
import java.util.Properties

plugins {
    id("com.android.application")
}

val keystoreProps = Properties()
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreFile = rootProject.file("keystore/tilevalley-release.keystore")
val hasKeystore = keystorePropsFile.exists() && keystoreFile.exists()
if (keystorePropsFile.exists()) {
    keystoreProps.load(FileInputStream(keystorePropsFile))
}

android {
    namespace = "com.tilevalley.meisam"
    compileSdk = 35
    buildToolsVersion = "35.0.0"

    defaultConfig {
        applicationId = "com.tilevalley.meisam"
        minSdk = 24
        targetSdk = 34
        versionCode = 3
        versionName = "1.2"
    }

    signingConfigs {
        if (hasKeystore) {
            create("release") {
                storeFile = keystoreFile
                storePassword = keystoreProps.getProperty("storePassword", "tilevalley")
                keyAlias = keystoreProps.getProperty("keyAlias", "tilevalley")
                keyPassword = keystoreProps.getProperty("keyPassword", "tilevalley")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (hasKeystore) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}

dependencies {
    implementation("com.appodeal.ads.sdk:core:4.4.0")
    implementation("com.android.billingclient:billing:7.1.1")
}
