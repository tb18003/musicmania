# Private easter eggs

Easter eggs that show **personal pictures** (photos, GIFs of friends…) must never reach the
repository, the CI or the published APK. They live in `mobile/feature/home/src/private/`, which is
ignored by git; when that folder exists the build uses it instead of this empty catalog.

```
src/private/
├── kotlin/io/github/tb18003/musicmania/feature/home/PrivateEasterEggs.kt
└── res/
    ├── drawable-nodpi/feature_home_private_<name>.jpg   (or raw/…gif for a GIF)
    ├── values/strings.xml                               (English texts)
    └── values-es/strings.xml                            (Spanish texts)
```

`PrivateEasterEggs.kt` declares the same object as the empty one here:

```kotlin
internal object PrivateEasterEggs {
    val catalog: List<EasterEgg> = listOf(EasterEgg("my_song", EasterEggTrigger.Track("Song title", artist = "Artist")))
    val contents: Map<String, EasterEggContent> = mapOf(
        "my_song" to EasterEggContent(
            emoji = "🌰",
            teaser = R.string.feature_home_easter_egg_teaser_song,
            message = R.string.feature_home_private_my_song,
            media = EasterEggMedia.Image(R.drawable.feature_home_private_my_song, R.string.feature_home_private_my_song_photo),
        ),
    )
}
```

Public easter eggs (in `EasterEggs.catalog` and `easterEggContents`) are text only: a test fails if one
carries a picture. The web app has the same mechanism in `web/src/features/home/private/`.
