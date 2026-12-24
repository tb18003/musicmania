plugins {
    alias(libs.plugins.musicmania.android.feature)
    // Robolectric for the easter egg frame's Compose test.
    alias(libs.plugins.musicmania.android.roborazzi)
}

dependencies {
    implementation(libs.coil.compose)
}
