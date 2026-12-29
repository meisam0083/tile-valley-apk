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
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.tilevalley.meisam"
        minSdk = 24
        targetSdk = 36
        versionCode = 5
        versionName = "1.3.1"
    }

    signingConfigs {
        if (hasKeystore) {
            create("release") {
                storeFile = keystoreFile
                storePassword = keystoreProps.getProperty("storePassword")
                    ?: throw GradleException("Missing storePassword in keystore.properties")
                keyAlias = keystoreProps.getProperty("keyAlias")
                    ?: throw GradleException("Missing keyAlias in keystore.properties")
                keyPassword = keystoreProps.getProperty("keyPassword")
                    ?: throw GradleException("Missing keyPassword in keystore.properties")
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
    implementation("com.appodeal.ads.sdk:core:4.4.1")

    // Appodeal mediation demand adapters
    // Bidon is a "required" (starred) adapter: without it Appodeal test ads
    // never load ("rewarded not loaded yet") even with setTesting(true).
    // AdMob adapter is also starred in the Mediation Wizard: test ads need
    // every starred adapter present, and it requires the APPLICATION_ID
    // meta-data now declared in AndroidManifest.xml (missing = startup crash).
    implementation("com.appodeal.ads.sdk.adapters:admob:25.2.0.0")
    implementation("com.appodeal.ads.sdk.adapters:bidon:0.14.0.0")
    implementation("com.appodeal.ads.sdk.adapters:applovin:13.6.3.0")
    implementation("com.appodeal.ads.sdk.adapters:bidmachine:3.7.1.0")
    implementation("com.appodeal.ads.sdk.adapters:dt_exchange:8.4.6.0")
    implementation("com.appodeal.ads.sdk.adapters:inmobi:11.3.0.0")
    implementation("com.appodeal.ads.sdk.adapters:mintegral:17.1.61.0")
    implementation("com.appodeal.ads.sdk.adapters:moloco:4.3.1.0")
    implementation("com.appodeal.ads.sdk.adapters:unity_ads:4.17.0.0")
    implementation("com.appodeal.ads.sdk.adapters:vungle:7.7.4.0")

    implementation("com.android.billingclient:billing:7.1.1")
}
