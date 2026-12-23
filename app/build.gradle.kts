plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "qdvc.aliasqueue.android.app"
    // Android now ships minor API levels (37.1, 37.2, …), and Compose 1.13.x
    // declares in its AAR metadata that it must be compiled against 37.1 or later.
    // A plain `compileSdk = 37` means 37.0 and fails the AAR metadata check; a
    // minor level can only be set with the block form. This changes only the APIs
    // the code compiles against — targetSdk (runtime behaviour) stays at 37.
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "qdvc.aliasqueue.android.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
        vectorDrawables { useSupportLibrary = true }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        // What scripts/build-app.sh installs by default. Release code, not
        // debuggable, so GrapheneOS compiles it ahead of time. A debuggable build
        // gets no ahead-of-time code, and GrapheneOS has no JIT, so a debug build
        // runs interpreted there (Cursed Knowledge: "On GrapheneOS, debug builds
        // run interpreted"). Signed with this computer's automatic debug key, so it
        // installs over a debug build and keeps the app's data. For your own
        // phones only.
        create("personal") {
            initWith(getByName("release"))
            // Not shrunk: only being non-debuggable matters here, and R8 brings its
            // own risks (keep rules, unreadable crash logs).
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
    }

    // With built-in Kotlin, the Kotlin jvmTarget defaults to targetCompatibility,
    // so there is no kotlinOptions/compilerOptions block to keep in step.
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.androidx.datastore.preferences)

    testImplementation(libs.junit)
    testImplementation(libs.org.json)
}
