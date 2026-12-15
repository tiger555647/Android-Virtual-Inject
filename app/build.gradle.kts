plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("dev.rikka.tools.materialthemebuilder")
}

android {
    namespace = "com.reveny.virtualinject"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.reveny.virtualinject"
        minSdk = 26
        targetSdk = 35
        versionCode = 102
        versionName = "1.0.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Two builds from the same code:
    //  * universal : the normal build (64-bit process, also contains the 32-bit libs)
    //  * x32       : ONLY 32-bit libs, so Android runs the whole app as a 32-bit process.
    //                That is what lets it install and run 32-bit-only games (a 64-bit box rejects them).
    //                It has its own package name (.x32), so it installs next to the normal app.
    flavorDimensions += "abi"
    productFlavors {
        create("universal") {
            dimension = "abi"
        }
        create("x32") {
            dimension = "abi"
            applicationIdSuffix = ".x32"
            versionNameSuffix = "-32bit"
            ndk {
                abiFilters.clear()
                abiFilters.add("armeabi-v7a")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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
        buildConfig = true
        viewBinding = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    buildFeatures {
        aidl = true
        prefab = true
        viewBinding = true
        buildConfig = true
    }

    ndkVersion = (rootProject.ext["ndkVersion"] as String)
}

materialThemeBuilder {
    themes {
        for ((name, color) in listOf(
            "Sakura" to "FF9CA8",
        )) {
            create("Material$name") {
                lightThemeFormat = "ThemeOverlay.Light.%s"
                darkThemeFormat = "ThemeOverlay.Dark.%s"
                primaryColor = "#$color"
            }
        }
    }
    generatePalette = true
}

dependencies {
    implementation(project(":Bcore"))

    implementation(libs.bundles.androidx)
    implementation(libs.bundles.rikkax)
}

configurations.all {
    exclude("org.jetbrains", "annotations")
    exclude("androidx.appcompat", "appcompat")
}