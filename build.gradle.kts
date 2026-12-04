ext.apply {
    set("compileSdk", 35)
    set("targetSdk", 35)
    set("minSdk", 26)
    set("ndkVersion", "28.2.13676358")
    set("cmakeVersion", "3.22.1")
    set("ktx_version", "1.12.0")
    set("stdlib_version", "1.8.22")
    set("hiddenapibypass", "6.1")
    set("shadowhook", "2.0.1")
    set("googlematerial", "1.11.0")
}

buildscript {
    dependencies {
        classpath(libs.gradle)
    }
}

plugins {
    id("com.android.application") version "8.6.1" apply false
    id("org.jetbrains.kotlin.android") version "2.1.20" apply false
    id("com.android.library") version "8.6.1" apply false
    id("dev.rikka.tools.materialthemebuilder") version "1.4.1" apply false
}

tasks.register<Delete>("clean") {
    delete(rootProject.layout.buildDirectory)
}

subprojects {
    tasks.matching { it.name.startsWith("check") && it.name.endsWith("AarMetadata") }
        .configureEach { enabled = false }
}
