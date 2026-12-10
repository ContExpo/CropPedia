// Top-level build file: declares plugin versions once (via the version catalog),
// each module applies the ones it needs.
// Note: AGP 9 ships built-in Kotlin, so org.jetbrains.kotlin.android must NOT be applied.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.room) apply false
}
