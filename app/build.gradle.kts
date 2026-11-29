plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "org.tvp.krkrsdl3"
    compileSdk = 35
    ndkVersion = "28.0.13004108"

    defaultConfig {
        applicationId = "com.fatevn.android"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "0.3.0-alpha"

        ndk {
            abiFilters += listOf("arm64-v8a")
        }

        externalNativeBuild {
            cmake {
                arguments += listOf(
                    "-DANDROID_PLATFORM=android-28",
                    "-DANDROID=true",
                    "-DUSE_RENDER_GL=ON",
                    "-DUSE_RENDER_VK=ON",
                    "-DUSE_FFMPEG=ON"
                )
            }
        }
    }

    sourceSets {
        getByName("main") {
            java.srcDirs(
                "src/main/java",
                "../engine/krkrsdl3/android/app/java",
                "../engine/krkrsdl3/cpp/environ/android"
            )
            res.srcDirs("src/main/res", "../engine/krkrsdl3/android/app/res")
            assets.srcDirs("../engine/krkrsdl3/Res")
        }
    }

    externalNativeBuild {
        cmake {
            path = file("../engine/krkrsdl3/CMakeLists.txt")
            version = "3.31.1"
        }
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("androidx.appcompat:appcompat:1.4.1")
    implementation("com.google.android.material:material:1.5.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.3")
}