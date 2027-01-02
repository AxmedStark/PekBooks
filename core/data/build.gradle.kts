plugins {
    alias(libs.plugins.pek.android.library)
    alias(libs.plugins.pek.android.desugaring)
    alias(libs.plugins.pek.android.hilt)
}

android {
    namespace = "az.pekstudios.pekbooks.core.data"
}

dependencies {
    api(projects.core.domain)
    implementation(projects.core.book)
    implementation(projects.core.database)
    implementation(projects.core.network)
    implementation(projects.platform.files)
    implementation(projects.platform.otherApps)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.timber)

    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
}
