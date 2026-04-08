plugins {
    alias(libs.plugins.android.application)
    // alias(libs.plugins.kotlin.android)
    alias(libs.plugins.gitversion)
}

android {
    namespace = "com.octo4a"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.octo4a"
        minSdk = 26
        targetSdk = 36
        versionName = "2.1.0"
        versionCode = 2001000

        ndk {
            abiFilters.add("x86")
            abiFilters.add("x86_64")
            abiFilters.add("armeabi-v7a")
            abiFilters.add("arm64-v8a")
        }
    }

    buildFeatures {
        viewBinding = true
    }

    packaging {
        jniLibs {
            pickFirsts += setOf("**/*.so")
        }
        resources {
            pickFirsts += setOf("META-INF/INDEX.LIST", "META-INF/io.netty.versions.properties")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    /*kotlinOptions {
        jvmTarget = "17"
    }*/

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
        }
    }
}

dependencies {
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)

    // Android lifecycle components
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.livedata.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.savedstate)
    implementation(libs.androidx.lifecycle.service)

    // CameraX apis
    implementation(libs.androidx.camera.core) {
        version {
            strictly(libs.versions.cameraStrict.get())
        }
        because("Umidigi S2 Lite")
    }

    implementation(libs.androidx.camera.camera2) {
        version {
            strictly(libs.versions.cameraStrict.get())
        }
        because("Umidigi S2 Lite")
    }
    implementation (libs.androidx.camera.lifecycle) {
        version {
            strictly(libs.versions.cameraStrict.get())
        }
        because("Umidigi S2 Lite")
    }
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.camera.extensions)

    // Android-specific dependencies
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.preference)
    implementation(libs.androidx.preference.ktx)
    implementation(libs.material)

    // Serial driver
    implementation(libs.usb.serialForAndroid)

    // YAML parser
    implementation(libs.snake.yaml)

    // Koin dependency injection
    implementation(libs.koin.core)
    implementation(libs.koin.android)

    // Ktor server & client libraries
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.netty)
    implementation(libs.ktor.client.android)
    implementation(libs.ktor.client.contentNegotiation)
    implementation(libs.ktor.serialization.gson)
    implementation(libs.nanohttpd)
}
