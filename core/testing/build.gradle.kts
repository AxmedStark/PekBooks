plugins {
    alias(libs.plugins.pek.android.library)
}

android {
    namespace = "az.pekstudios.pekbooks.core.testing"
}

dependencies {
    // api: a module under test only needs testImplementation(projects.core.testing).
    api(projects.core.domain)
    api(projects.platform.testing)

    implementation(projects.platform.pdf)
    implementation(libs.androidx.test.core)
    implementation(libs.robolectric)
}
