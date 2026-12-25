plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "com.qing.localai"
    compileSdk = 37
    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "com.qinai.localai"
        minSdk = 33
        targetSdk = 35
        versionCode = 7
        versionName = "1.4.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk {
            // Galaxy Z Flip 5 (Snapdragon 8 Gen 2) is pure arm64-v8a
            abiFilters += listOf("arm64-v8a")
        }

        externalNativeBuild {
            cmake {
                arguments += listOf(
                    "-DCMAKE_BUILD_TYPE=Release",
                    "-DBUILD_SHARED_LIBS=OFF",
                    "-DLLAMA_BUILD_COMMON=ON",
                    "-DLLAMA_BUILD_TESTS=OFF",
                    "-DLLAMA_BUILD_TOOLS=OFF",
                    "-DLLAMA_BUILD_EXAMPLES=OFF",
                    "-DLLAMA_BUILD_SERVER=OFF",
                    "-DLLAMA_CURL=OFF",
                    "-DLLAMA_OPENSSL=OFF",
                    "-DGGML_NATIVE=OFF",
                    "-DGGML_BACKEND_DL=OFF",
                    "-DGGML_CPU_ALL_VARIANTS=OFF",
                    "-DGGML_CPU_KLEIDIAI=OFF",
                    "-DGGML_OPENMP=ON",
                    "-DGGML_LLAMAFILE=OFF",
                )
                // Snapdragon 8 Gen 2 ARMv8.2-A + fp16 + dotprod + i8mm SIMD acceleration
                cFlags += "-march=armv8.2-a+fp16+dotprod+i8mm -O3"
                cppFlags += "-march=armv8.2-a+fp16+dotprod+i8mm -O3 -std=c++17"
            }
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val couiVersion = "2.3.0"

    // ColorOS 17 UI Library (https://github.com/suqi8/coui)
    implementation("io.github.suqi8.coui.kmp:coui-ui-android:$couiVersion")
    implementation("io.github.suqi8.coui.kmp:coui-preference-android:$couiVersion")
    implementation("io.github.suqi8.coui.kmp:coui-icons-android:$couiVersion")
    implementation("io.github.suqi8.coui.kmp:coui-blur-android:$couiVersion")
    implementation("io.github.suqi8.coui.kmp:coui-squircle-android:$couiVersion")

    // Compose & AndroidX core
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.window:window:1.3.0")

    // Coroutines & Serialization
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0")

    testImplementation("junit:junit:4.13.2")
}
