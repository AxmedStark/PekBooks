plugins {
    alias(libs.plugins.pek.android.library)
    alias(libs.plugins.pek.android.desugaring)
    alias(libs.plugins.pek.android.hilt)
}

android {
    namespace = "az.pekstudios.pekbooks.core.book"
}

dependencies {
    api(projects.platform.common)
    // api: an open book is a Publication of Readium.
    api(libs.readium.shared)

    implementation(projects.platform.files)
    implementation(libs.jsoup)
    implementation(libs.readium.streamer)

    testImplementation(projects.platform.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
}
