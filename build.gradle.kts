plugins {
    // Kotlin Multiplatform
    id("org.jetbrains.kotlin.multiplatform") version "2.1.0" apply false
    
    // Jetbrains Compose Multiplatform
    id("org.jetbrains.compose") version "1.9.2" apply false
    
    // Kotlin Compose Compiler Plugin (obligatorio para Compose 1.7.0+ en Kotlin 2.0+)
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10" apply false
    
    // Android Application
    id("com.android.application") version "9.2.1" apply false
    
    // Kotlin Symbol Processing (KSP) para procesar anotaciones de Room KMP
    id("com.google.devtools.ksp") version "2.3.2" apply false
    
    // Room KMP Gradle Plugin
    id("androidx.room") version "2.7.2" apply false
}
