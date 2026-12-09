plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.widgethub.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.widgethub.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 11
        versionName = "2.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Stable debug signing key (2026-12-07): every GitHub Actions run
    // used to generate its own fresh debug keystore, so each APK had a
    // different signature — installing a new APK over the old one
    // failed and Jeetu had to uninstall first, and uninstalling wipes
    // the AOD device admin, so the timeout could never turn the screen
    // off and always fell back to the lock screen. This keystore is
    // committed to the repo so every build signs with the SAME key:
    // updates install over the old app and the device admin survives.
    // It is a DEBUG key only (the standard Android debug key is public
    // the same way) — never a release key, and the password below is
    // not a secret.
    signingConfigs {
        getByName("debug") {
            storeFile = file("widgethub-debug.keystore")
            storePassword = "widgethub"
            keyAlias = "widgethub"
            keyPassword = "widgethub"
        }
        // Release signing for the Play Store (added 2026-12-09).
        // The key itself is NEVER in the repo (public!) — it lives in
        // GitHub Secrets as RELEASE_KEYSTORE_BASE64 (base64 of
        // AuraWidgets-release.keystore) plus KEYSTORE_PASSWORD,
        // KEY_ALIAS and KEY_PASSWORD. The release workflow decodes the
        // keystore to a temp file and passes its path here. Local
        // release builds without those env vars fail at signing time
        // only; the debug build is unaffected.
        create("release") {
            storeFile = file(System.getenv("KEYSTORE_FILE") ?: "release.keystore")
            storeType = "PKCS12"
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS") ?: "aurawidgets"
            keyPassword = System.getenv("KEY_PASSWORD")
        }
    }

    buildTypes {
        debug {
            // Bind the stable debug key above explicitly. Relying on
            // the default debug signing config alone did not work —
            // run #206 still signed with a fresh ephemeral key, so the
            // explicit assignment is what makes the key stick.
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.5")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.5")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3:1.3.0")
    implementation("androidx.compose.material:material-icons-extended:1.7.0")

    // Weather refresh in the background (WorkManager) + weather HTTP (OkHttp).
    implementation("androidx.work:work-runtime-ktx:2.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    // Real scannable QR code generation (UPI / GPay / Wi-Fi / Link widgets).
    implementation("com.google.zxing:core:3.5.3")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
