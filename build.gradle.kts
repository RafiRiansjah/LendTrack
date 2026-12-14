// Konfigurasi level project: hanya mendaftarkan plugin, dipakai di app/build.gradle.kts
// Catatan: AGP 9 sudah punya Kotlin bawaan, jadi plugin kotlin-android tidak dipakai lagi.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}
