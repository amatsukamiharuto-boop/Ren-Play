plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.hitoya.renplay"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.hitoya.renplay"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        // librenpython.so tersedia untuk arm64-v8a, armeabi-v7a, x86_64; kita hanya kirim ARM.
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Library Python/SDL harus diekstrak ke nativeLibraryDir (dimuat lewat dlopen).
    packaging { jniLibs { useLegacyPackaging = true } }

    // Sama seperti build Android resmi Ren'Py: jangan kompres asset media (dibaca langsung).
    androidResources {
        noCompress += listOf(
            "mp3", "mp2", "ogg", "opus", "flac", "ogv", "avi", "mpg", "webm", "mkv", "mp4",
            "png", "jpg", "jpeg", "webp", "avif", "rpyc", "rpymc", "rpyb",
        )
    }
}

dependencies {
    // Modul Android resmi Ren'Py (SDL + PythonSDLActivity + librenpython.so), dibuat oleh tools/prepare_renpy.py
    implementation(project(":renpyandroid"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.documentfile)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)
}
