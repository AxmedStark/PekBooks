plugins {
    alias(libs.plugins.pek.android.application)
    alias(libs.plugins.pek.android.application.compose)
    alias(libs.plugins.pek.android.desugaring)
    alias(libs.plugins.pek.android.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "az.pekstudios.pekbooks"
    defaultConfig.applicationId = "az.pekstudios.pekbooks"

    // The test starts the real app, with its manifest.
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.model)
    implementation(projects.feature.library)
    implementation(projects.feature.reader)
    implementation(projects.feature.search)
    implementation(projects.platform.ui)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.core)

    testImplementation(projects.core.testing)
    testImplementation(projects.platform.testing)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
}
