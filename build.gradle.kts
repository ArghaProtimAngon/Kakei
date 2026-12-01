// Top-level build file.
// AGP 9 compiles Kotlin by itself ("built-in Kotlin"), so there is no kotlin-android plugin here.
plugins {
    id("com.android.application") version "9.0.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10" apply false
    id("com.google.gms.google-services") version "4.4.4" apply false
}
