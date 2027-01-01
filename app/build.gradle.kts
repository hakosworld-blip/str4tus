plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "app.str4tus"
    compileSdk = 37

    defaultConfig {
        applicationId = "app.str4tus"
        minSdk = 26
        // 28 on purpose: proot runs binaries from the app data directory,
        // and with targetSdk >= 29 Android forbids exec from app_data_file (same as Termux).
        // The APK is distributed as a file, not through Play.
        targetSdk = 28
        versionCode = 31
        versionName = "0.0.5 beta-3"
        // One universal APK: arm64-v8a (the full app with proot) and armeabi-v7a (32-bit phones,
        // they connect to a computer only). -Pabi=armeabi-v7a builds just the 32-bit one.
        ndk { abiFilters += (findProperty("abi") as String?)?.let { listOf(it) } ?: listOf("arm64-v8a", "armeabi-v7a") }
        buildConfigField("boolean", "DEMO", "false")
    }

    signingConfigs {
        getByName("debug") {
            // v1 + v2 + v3: old and new Android both accept the APK
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    // targetSdk 28: see above; not an error for an APK outside Play
    lint { disable += "ExpiredTargetSdkVersion" }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // No own key in the repo: CI puts the earlier release key (SIGNING_KEYSTORE_B64) at
            // ~/.android/debug.keystore; without that secret the debug key is used and the release
            // notes say so. The package stays app.str4tus, so it updates the old app.
            signingConfig = signingConfigs.getByName("debug")
        }
        // Ad build: installs next to the real app, filled with demo chats and memory, talks to promo-almost/demo-server
        create("demo") {
            initWith(getByName("release"))
            applicationIdSuffix = ".demo"
            // run-as works: the recording script puts drafts and settings straight into its prefs
            isDebuggable = true
            matchingFallbacks += "release"
            buildConfigField("boolean", "DEMO", "true")
        }
    }

    buildFeatures { compose = true; buildConfig = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    packaging {
        // proot and its libraries ship as lib*.so and must be extracted to disk,
        // otherwise they can't be run as executables.
        jniLibs.useLegacyPackaging = true
        jniLibs.keepDebugSymbols += "**/*.so"
        resources.excludes += listOf("/META-INF/{AL2.0,LGPL2.1}", "DebugProbesKt.bin")
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
        // the screen shots tests (Robolectric) draw with the app's own fonts and pictures
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)
    implementation(libs.coil.compose)
    implementation(libs.coil.network)
    implementation(libs.coil.svg)
    implementation(libs.gms.code.scanner)
    implementation(libs.androidx.fragment)
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)

    testImplementation(libs.junit)
    // pictures of screens without a phone: build/shots (TopBarShotsTest)
    testImplementation("org.robolectric:robolectric:4.17")
    testImplementation(platform(libs.compose.bom))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
