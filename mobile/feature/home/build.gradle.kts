plugins {
    alias(libs.plugins.musicmania.android.feature)
    // Robolectric for the easter egg frame's Compose test.
    alias(libs.plugins.musicmania.android.roborazzi)
}

dependencies {
    implementation(libs.coil.compose)
}

/*
 * Private easter eggs (personal photos and GIFs) live in src/private, ignored by git, so they only
 * exist in builds made on this machine: CI, the published APK and the repository never see them.
 * Without that folder, src/noPrivate provides an empty catalog. See src/noPrivate/README.md.
 */
val privateEasterEggs = layout.projectDirectory.dir("src/private").asFile.isDirectory
android {
    sourceSets.getByName("main") {
        kotlin.directories.add(if (privateEasterEggs) "src/private/kotlin" else "src/noPrivate/kotlin")
        if (privateEasterEggs) res.directories.add("src/private/res")
    }
}
