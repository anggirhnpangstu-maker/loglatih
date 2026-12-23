// Konfigurasi tingkat proyek: hanya mendaftarkan plugin, versinya ada di gradle/libs.versions.toml.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
