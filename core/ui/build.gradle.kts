plugins {
    alias(libs.plugins.pek.android.library)
    alias(libs.plugins.pek.android.library.compose)
}

android {
    namespace = "az.pekstudios.pekbooks.core.ui"
}

dependencies {
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.coil.compose)
}
