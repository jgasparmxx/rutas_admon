plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.application")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
    
    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
    
    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation(compose.ui)
                implementation(compose.components.resources)
                implementation(compose.materialIconsExtended)
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.0")
                
                // Room KMP Runtime & SQLite driver
                implementation("androidx.room:room-runtime:2.7.0-alpha10")
                implementation("androidx.sqlite:sqlite-bundled:2.5.0-alpha10")

                // MapLibre Compose Multiplatform (Core)
                implementation("org.maplibre.compose:maplibre-compose:0.12.0")
                
                // Rich Editor Compose
                implementation("com.mohamedrejeb.richeditor:richeditor-compose:1.0.0-rc10")
            }
        }
        
        val androidMain by getting {
            dependencies {
                implementation("androidx.activity:activity-compose:1.8.2")
                implementation("androidx.appcompat:appcompat:1.6.1")
                implementation("androidx.core:core-ktx:1.12.0")
                
                // Cliente HTTP OkHttp & Cloudinary para Android (JVM runtime)
                implementation("com.squareup.okhttp3:okhttp:4.12.0")
                implementation("com.cloudinary:cloudinary-http44:1.36.0")
            }
        }
        
        val desktopMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
                
                // Cliente HTTP OkHttp, org.json & Cloudinary para Desktop (JVM)
                implementation("com.squareup.okhttp3:okhttp:4.12.0")
                implementation("org.json:json:20240303")
                implementation("com.cloudinary:cloudinary-http44:1.36.0")
                
                // iText para generación de PDF en Desktop
                implementation("com.itextpdf:itext7-core:7.2.5")

                // Requerido para Windows Desktop: Enlaces JNI de MapLibre Native Core con OpenGL
                runtimeOnly("org.maplibre.compose:maplibre-native-bindings-jni:0.12.0") {
                    capabilities {
                        requireCapability("org.maplibre.compose:maplibre-native-bindings-jni-windows-amd64-opengl")
                    }
                }
            }
        }
    }
}

android {
    namespace = "com.gaspar.rutas.admon"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.gaspar.rutas.admon"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
    
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources {
            excludes += "META-INF/DEPENDENCIES"
            excludes += "META-INF/LICENSE"
            excludes += "META-INF/LICENSE.txt"
            excludes += "META-INF/license.txt"
            excludes += "META-INF/NOTICE"
            excludes += "META-INF/NOTICE.txt"
            excludes += "META-INF/notice.txt"
            excludes += "META-INF/ASL2.0"
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

// Room schemas are disabled via exportSchema = false in Database

dependencies {
    // KSP procesador de Room para generar código compilado en Android y Windows Desktop
    add("kspAndroid", "androidx.room:room-compiler:2.7.0-alpha10")
    add("kspDesktop", "androidx.room:room-compiler:2.7.0-alpha10")
}

compose.desktop {
    application {
        mainClass = "com.gaspar.rutas.admon.MainKt"
        nativeDistributions {
            targetFormats(org.jetbrains.compose.desktop.application.dsl.TargetFormat.Msi, org.jetbrains.compose.desktop.application.dsl.TargetFormat.Exe)
            packageName = "TekinsRutasAdmon"
            packageVersion = "1.0.0"
        }
    }
}
