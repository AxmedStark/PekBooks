plugins {
    alias(libs.plugins.pek.android.feature)
    alias(libs.plugins.pek.android.desugaring)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "az.pekstudios.pekbooks.feature.reader"
}

// The saved pictures the test compares with. After a change that is meant to be
// seen: ./gradlew :feature:reader:recordRoborazziDebug, then look at them in the diff.
roborazzi {
    outputDir.set(layout.projectDirectory.dir("src/test/pictures"))
}

dependencies {
    implementation(projects.core.book)
    implementation(projects.core.domain)

    implementation(libs.androidx.activity.compose)
    // api: the reader needs an activity that can hold fragments.
    api(libs.androidx.fragment.ktx)
    implementation(libs.readium.navigator)

    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
}
